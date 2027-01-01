/*
 * Copyright (C) 2026 The MegaMek Team. All Rights Reserved.
 *
 * This file is part of MekWars.
 *
 * MekWars is free software: you can redistribute it and/or modify
 * it under the terms of the GNU General Public License (GPL),
 * version 3 or (at your option) any later version,
 * as published by the Free Software Foundation.
 *
 * MekWars is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty
 * of MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.
 * See the GNU General Public License for more details.
 *
 * A copy of the GPL should have been included with this project;
 * if not, see <https://www.gnu.org/licenses/>.
 *
 * NOTICE: The MegaMek organization is a non-profit group of volunteers
 * creating free software for the BattleTech community.
 *
 * MechWarrior, BattleMech, `Mech and AeroTech are registered trademarks
 * of The Topps Company, Inc. All Rights Reserved.
 *
 * Catalyst Game Labs and the Catalyst Game Labs logo are trademarks of
 * InMediaRes Productions, LLC.
 *
 * MechWarrior Copyright Microsoft Corporation. MekWars was created under
 * Microsoft's "Game Content Usage Rules"
 * <https://www.xbox.com/en-US/developers/rules> and it is not endorsed by or
 * affiliated with Microsoft.
 */

package mekwars.server.campaign.bot;

import java.io.IOException;
import java.net.InetAddress;
import java.net.UnknownHostException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

import jakarta.annotation.Nullable;
import megamek.codeUtilities.MathUtility;
import megamek.common.units.Entity;
import megamek.logging.MMLogger;
import mekwars.common.Unit;
import mekwars.common.campaign.bot.BotBattleSettings;
import mekwars.common.campaign.operations.Operation;
import mekwars.common.util.UnitUtils;
import mekwars.server.campaign.CampaignMain;
import mekwars.server.campaign.SArmy;
import mekwars.server.campaign.SHouse;
import mekwars.server.campaign.SPlanet;
import mekwars.server.campaign.SPlayer;
import mekwars.server.campaign.SUnit;
import mekwars.server.campaign.operations.ShortOperation;
import mekwars.server.campaign.operations.newopmanager.I_OperationManager;

/**
 * Lets bot players defend their faction when no player does. It decides when a bot takes over, gives it a garrison,
 * starts the dedicated host of the battle, and cleans up when the battle has ended.
 * <p>
 * All of this happens in one thread of its own. The other threads of the server only plan it, because they can hold
 * locks that this needs.
 */
public class BotPlayerManager {
    private static final MMLogger LOGGER = MMLogger.create(BotPlayerManager.class);

    /** The team of all defenders */
    private static final int DEFENDER_TEAM = 2;
    /** The attack command still sets up the attacker after it created the operation */
    private static final int SHORTEST_DELAY = 2;
    /** Time until the next try if all bots or hosts are busy */
    private static final int RETRY_DELAY = 30;
    /** Time for the server to resolve a battle after its host reported it */
    private static final long REPORT_MILLISECONDS = 15_000;
    /** Time in which players can look at the end of a battle before its host is stopped */
    private static final long LONGEST_AFTERMATH_MILLISECONDS = 180_000;
    /** The resolver still uses the bot player for a moment after the operation is finished */
    private static final long RELEASE_MILLISECONDS = 5_000;

    private final CampaignMain campaign;
    private final BotSettings settings;
    private final BotHostManager hosts;
    private final GarrisonGenerator generator;
    private final ScheduledExecutorService executor;
    /** The operations that a bot will defend as soon as one can */
    private final Set<ShortOperation> requests = ConcurrentHashMap.newKeySet();
    private final Map<ShortOperation, Battle> battles = new ConcurrentHashMap<>();

    /** A battle that a bot fights */
    private static final class Battle {
        private final SPlayer bot;
        private final String attackerName;
        private final long startTime = System.currentTimeMillis();
        private @Nullable BotHost host;
        /** When the host was first seen to be connected to the campaign server; 0 before that */
        private long signOnTime = 0;
        private boolean isReady = false;
        private boolean isBotRemoved = false;
        /** The player went to fight another player, so the host has not failed */
        private volatile boolean isLeft = false;
        /** When the host or the operation was first seen to have ended; 0 before that */
        private long hostEndTime = 0;
        private long operationEndTime = 0;

        private Battle(SPlayer bot, String attackerName) {
            this.bot = bot;
            this.attackerName = attackerName;
        }
    }

    /**
     * @param campaign the campaign, whose configuration has to be loaded
     */
    public BotPlayerManager(CampaignMain campaign) {
        this.campaign = campaign;
        settings = new BotSettings(campaign::getConfig);
        hosts = new BotHostManager(settings, Path.of(""), Set.of(getServerPort(), getDataPort()));
        generator = new GarrisonGenerator(settings, new Random());
        executor = Executors.newSingleThreadScheduledExecutor(task -> {
            Thread thread = new Thread(task, "Bot Players");
            thread.setDaemon(true);
            return thread;
        });
    }

    /** Starts to look after the battles. */
    public void start() {
        Runtime.getRuntime().addShutdownHook(new Thread(hosts::stopAll, "Bot Hosts Shutdown"));
        executor.execute(() -> {
            hosts.removeLeftovers();
            if (settings.isEnabled()) {
                hosts.prepare();
            }
        });
        executor.scheduleWithFixedDelay(this::checkBattles, 1, 1, TimeUnit.SECONDS);
    }

    /**
     * @return the settings of the bots
     */
    public BotSettings getSettings() {
        return settings;
    }

    /**
     * @return the hosts of the bots
     */
    public BotHostManager getHosts() {
        return hosts;
    }

    private int getServerPort() {
        return MathUtility.parseInt(campaign.getServer().getConfigParam("SERVER_PORT"), 2350);
    }

    private int getDataPort() {
        return MathUtility.parseInt(campaign.getServer().getConfigParam("DATA_PORT"), 4867);
    }

    /**
     * @return the address under which players reach the hosts
     */
    public String getHostAddress() {
        String address = settings.getHostAddress();
        String homeAddress = hosts.getHomeAddress();
        if (address.isEmpty() && (homeAddress != null)) {
            return homeAddress;
        }
        try {
            return address.isEmpty() ? InetAddress.getLocalHost().getHostAddress()
                         : InetAddress.getByName(address).getHostAddress();
        } catch (UnknownHostException exception) {
            LOGGER.error("Players cannot join battles with bots, because the address {} is unknown. Change "
                               + "BotHostAddress.", exception.getMessage());
            return "127.0.0.1";
        }
    }

    // When a bot defends

    private boolean canDefend(Operation operation, SPlanet target, SHouse attacker) {
        return settings.isEnabled() && BotPlayers.isSuitable(operation)
                     && (BotPlayers.findDefender(target, attacker) != null);
    }

    /**
     * @param operation the kind of an attack
     * @param target    the planet
     * @param attacker  the attacking player
     *
     * @return {@code true} if the attack is possible without a player who can defend, because a bot does
     */
    public boolean isReplacingOpponents(Operation operation, SPlanet target, SPlayer attacker) {
        return (settings.isDefendingWithoutOpponents() || settings.isBotOnly(operation.getName()))
                     && canDefend(operation, target, attacker.getHouseFightingFor());
    }

    /**
     * @param operation the kind of an attack
     * @param target    the planet
     * @param attacker  the attacking player
     *
     * @return {@code true} if only a bot can defend, and no player
     */
    public boolean isBotOnly(Operation operation, SPlanet target, SPlayer attacker) {
        return settings.isBotOnly(operation.getName())
                     && canDefend(operation, target, attacker.getHouseFightingFor());
    }

    private @Nullable SHouse findDefender(ShortOperation operation) {
        SPlayer attacker = getAttacker(operation);
        boolean isPossible = (attacker != null) && !operation.isFromReserve()
                                   && canDefend(getKind(operation), operation.getTargetWorld(),
              attacker.getHouseFightingFor());
        return isPossible
                     ? BotPlayers.findDefender(operation.getTargetWorld(), attacker.getHouseFightingFor()) : null;
    }

    private @Nullable SPlayer getAttacker(ShortOperation operation) {
        // the attacker is gone if they log out before somebody defends
        List<String> attackers = new ArrayList<>(operation.getAttackers().keySet());
        return attackers.isEmpty() ? null : campaign.getPlayer(attackers.getFirst());
    }

    private Operation getKind(ShortOperation operation) {
        return campaign.getOpsManager().getOperation(operation.getName());
    }

    private static String getNumber(ShortOperation operation) {
        return Integer.toString(operation.getShortID());
    }

    private boolean isWaiting(ShortOperation operation) {
        return (operation.getStatus() == ShortOperation.STATUS_WAITING) && isListed(operation);
    }

    private boolean isListed(ShortOperation operation) {
        return campaign.getOpsManager().getRunningOps().get(operation.getShortID()) == operation;
    }

    /**
     * Plans the defense of a new attack, and tells the attacker about it.
     *
     * @param operation the attack, which waits for a defender
     */
    public void onAttack(ShortOperation operation) {
        SHouse house = findDefender(operation);
        if (house == null) {
            return;
        }

        String attackerName = operation.getInitiator().getName();
        if (operation.getChickenThreads().isEmpty()) {
            campaign.toUser(BotMessages.get("immediate", getNumber(operation), house.getName()), attackerName);
            request(operation);
            return;
        }
        if (settings.isDefendingAfterTimeout()) {
            int delay = settings.getDefenseDelay();
            campaign.toUser(BotMessages.get("timer", getNumber(operation), Integer.toString(delay), house.getName()),
                  attackerName);
            schedule(() -> request(operation), delay);
        }
        if (settings.isAttackerChoosing()) {
            campaign.toUser(BotMessages.get("choice", getNumber(operation), house.getName()), attackerName);
        }
    }

    /**
     * Called when no player is left who could defend against a waiting attack.
     *
     * @param operation the attack
     *
     * @return {@code true} if a bot will defend, so that the attack must not be cancelled
     */
    public boolean takeOver(ShortOperation operation) {
        if ((operation.getStatus() != ShortOperation.STATUS_WAITING) || (findDefender(operation) == null)) {
            return false;
        }
        if (settings.isDefendingWithoutOpponents() || settings.isBotOnly(operation.getName())) {
            request(operation);
            return true;
        }
        return settings.isDefendingAfterTimeout() || requests.contains(operation);
    }

    /**
     * Lets the attacker fight a bot instead of waiting for a player.
     *
     * @param operationId the number of the attack
     * @param playerName  who asks for it
     */
    public void choose(int operationId, String playerName) {
        ShortOperation operation = campaign.getOpsManager().getRunningOps().get(operationId);
        boolean isOwnAttack = (operation != null) && isWaiting(operation)
                                    && operation.getInitiator().getName().equalsIgnoreCase(playerName);
        if (!isOwnAttack) {
            campaign.toUser(BotMessages.get("notYourAttack"), playerName);
        } else if (!settings.isAttackerChoosing() || (findDefender(operation) == null)) {
            campaign.toUser(BotMessages.get("choiceDisabled"), playerName);
        } else {
            request(operation);
        }
    }

    private void request(ShortOperation operation) {
        if ((operation.getStatus() == ShortOperation.STATUS_WAITING) && requests.add(operation)) {
            schedule(() -> defend(operation, true), SHORTEST_DELAY);
        }
    }

    private void schedule(Runnable task, int seconds) {
        executor.schedule(() -> {
            try {
                task.run();
            } catch (Exception exception) {
                LOGGER.error(exception, "Error in the defense of a bot");
            }
        }, seconds, TimeUnit.SECONDS);
    }

    // How a bot defends

    private void defend(ShortOperation operation, boolean isFirstTry) {
        SHouse house = isWaiting(operation) ? findDefender(operation) : null;
        if (house == null) {
            requests.remove(operation);
            cancelIfUndefended(operation);
            return;
        }

        SPlayer attacker = getAttacker(operation);
        SArmy attackingArmy = attacker.getArmy(operation.getAttackers().get(attacker.getName().toLowerCase()));
        SPlayer bot = hosts.hasFreeSlot() ? BotPlayers.create(house, settings.getPlayersPerFaction()) : null;
        if (bot == null) {
            if (isFirstTry) {
                campaign.toUser(BotMessages.get("waiting", getNumber(operation)), attacker.getName());
            }
            schedule(() -> defend(operation, false), RETRY_DELAY);
            return;
        }

        requests.remove(operation);
        boolean isStarted = false;
        try {
            isStarted = startBattle(operation, bot, attacker, attackingArmy);
        } finally {
            if (!isStarted) {
                BotPlayers.remove(bot);
            }
        }
    }

    private boolean startBattle(ShortOperation operation, SPlayer bot, SPlayer attacker, SArmy attackingArmy) {
        Operation kind = getKind(operation);
        SArmy army = generator.createArmy(bot, kind, attackingArmy.getOperationsBV(null),
              candidate -> campaign.getOpsManager().getShortValidator().isValidDefender(candidate, kind));
        if (army == null) {
            LOGGER.warn("The build tables of {} have no garrison for {}. Check the defender limits of the operation, "
                              + "BotUnitTypes and BotForceBVPercent.", bot.getMyHouse().getName(), kind.getName());
            campaign.toUser(BotMessages.get("noGarrison", bot.getMyHouse().getName()), attacker.getName());
            cancelIfUndefended(operation);
            return false;
        }
        // making the army takes a while, so a player can have been faster
        if (!isWaiting(operation) || !operation.claimDefense()) {
            return false;
        }

        Battle battle = new Battle(bot, attacker.getName());
        battles.put(operation, battle);
        try {
            bot.setTeamNumber(DEFENDER_TEAM);
            operation.addDefender(bot, army, "");
            campaign.toUser(BotMessages.get("starting", bot.getName(), getNumber(operation), army.getAmountOfUnits(),
                  army.getBV()), attacker.getName());
            LOGGER.info("Defend: {}/{} with {} units", operation.getShortID(), bot.getName(),
                  army.getAmountOfUnits());
            battle.host = hosts.start(new BotHostManager.Battle(bot.getName(), attacker.getName(),
                  operation.getDefenderEdge(), operation.getDefenderConventionalMines(),
                  operation.getDefenderVibraMines(), getEntities(army)), getListeningAddress(), getServerPort(),
                  getDataPort(), campaign.getServer().getCertificate().getFingerprint());
        } catch (IOException | RuntimeException exception) {
            LOGGER.error(exception, "Unable to start the battle of {}", bot.getName());
            cancel(operation, battle, "hostFailed");
        }
        // from now on checkBattles removes the bot
        return true;
    }

    private static List<Entity> getEntities(SArmy army) {
        List<Entity> entities = new ArrayList<>();
        for (Unit unit : army.getUnits()) {
            Entity entity = ((SUnit) unit).getEntity();
            // the report of the battle has these numbers
            entity.setExternalId(unit.getId());
            entity.setCrew(UnitUtils.createEntityPilot((SUnit) unit));
            entity.setCommander(army.isCommander(unit.getId()));
            entities.add(entity);
        }
        return entities;
    }

    private String getListeningAddress() {
        String address = campaign.getServer().getConfigParam("SERVER_IP").trim();
        boolean isEverywhere = address.equals("-1") || address.equals("0.0.0.0");
        return isEverywhere ? "" : address;
    }

    private void cancelIfUndefended(ShortOperation operation) {
        if (isWaiting(operation) && operation.getChickenThreads().isEmpty()) {
            campaign.getOpsManager().terminateOperation(operation, I_OperationManager.TERM_NO_POSSIBLE_DEFENDERS,
                  null);
        }
    }

    // How a battle ends

    private void checkBattles() {
        for (Map.Entry<ShortOperation, Battle> entry : battles.entrySet()) {
            try {
                checkBattle(entry.getKey(), entry.getValue());
            } catch (Exception exception) {
                LOGGER.error(exception, "Error while looking after the battle of a bot");
            }
        }
    }

    private void checkBattle(ShortOperation operation, Battle battle) {
        boolean isOperationRunning = isListed(operation)
                                           && ((operation.getStatus() == ShortOperation.STATUS_IN_PROGRESS)
                                                     || (operation.getStatus() == ShortOperation.STATUS_REPORTING));
        if (isOperationRunning) {
            checkHost(operation, battle);
        } else {
            cleanUp(operation, battle);
        }
    }

    private void checkHost(ShortOperation operation, Battle battle) {
        long now = System.currentTimeMillis();
        if (battle.host == null) {
            cancel(operation, battle, "hostFailed");
        } else if (!battle.host.isRunning()) {
            onHostEnd(operation, battle, now);
        } else if (!battle.isReady) {
            String hostName = battle.host.battle().hostName();
            if (campaign.getServer().isHosting(hostName)) {
                battle.isReady = true;
                campaign.toUser(BotMessages.get("ready", hostName), battle.attackerName);
                return;
            }
            if ((battle.signOnTime == 0)
                      && hostName.equalsIgnoreCase(campaign.getServer().getUser(hostName).getName())) {
                battle.signOnTime = now;
            }
            if (isLate(now, battle.startTime, battle.signOnTime, settings.getStartTimeout())) {
                LOGGER.error("{} did not open the battle in time.", hostName);
                cancel(operation, battle, "hostFailed");
            }
        }
    }

    /**
     * A host first connects to the campaign server and then reads its units, which can take minutes on a busy computer.
     * It has the whole time for each of the two.
     *
     * @param now            the time in milliseconds
     * @param startTime      when the host was started
     * @param signOnTime     when it was connected to the campaign server, or 0 if it is not yet
     * @param timeoutSeconds the time for each step
     *
     * @return {@code true} if the host takes too long
     */
    static boolean isLate(long now, long startTime, long signOnTime, int timeoutSeconds) {
        return (now - Math.max(startTime, signOnTime)) > TimeUnit.SECONDS.toMillis(timeoutSeconds);
    }

    private void onHostEnd(ShortOperation operation, Battle battle, long now) {
        if (battle.hostEndTime == 0) {
            battle.hostEndTime = now;
        }
        if (waitForReport(operation, battle.hostEndTime, now)) {
            return;
        }
        switch (battle.host.getExitCode()) {
            case BotBattleSettings.EXIT_FINISHED -> {
                if ((now - battle.hostEndTime) > REPORT_MILLISECONDS) {
                    LOGGER.error("{} ended without a valid report.", battle.host.battle().hostName());
                    cancel(operation, battle, "hostFailed");
                }
            }
            case BotBattleSettings.EXIT_NOT_JOINED -> cancel(operation, battle, "notJoined");
            case BotBattleSettings.EXIT_ATTACKER_LEFT -> letBotWin(operation, battle);
            default -> cancel(operation, battle, "hostFailed");
        }
    }

    /**
     * Ends a battle whose result could not be booked because of an error. Otherwise it would stay in this state for good,
     * and its players with it.
     *
     * @param operation   the battle, whose host has ended
     * @param hostEndTime when the host ended, in milliseconds
     * @param now         the current time
     *
     * @return {@code true} if the server has begun to book the result, so that nothing else may be done
     */
    boolean waitForReport(ShortOperation operation, long hostEndTime, long now) {
        if (operation.getStatus() != ShortOperation.STATUS_REPORTING) {
            return false;
        }
        if ((now - hostEndTime) > REPORT_MILLISECONDS) {
            LOGGER.error("The result of attack #{} could not be booked; see the error before this. The attack is "
                               + "cancelled.", operation.getShortID());
            campaign.getOpsManager().terminateOperation(operation, I_OperationManager.TERM_REPORT_ING_ERROR, null,
                  true);
        }
        return true;
    }

    private void cancel(ShortOperation operation, Battle battle, String message) {
        // a report can arrive at any time
        boolean isResolved = (operation.getStatus() == ShortOperation.STATUS_REPORTING)
                                   || (operation.getStatus() == ShortOperation.STATUS_FINISHED);
        if (!isResolved) {
            campaign.toUser(BotMessages.get(message), battle.attackerName);
            campaign.getOpsManager().terminateOperation(operation, I_OperationManager.TERM_BOT_HOST_ENDED, null);
        }
    }

    /**
     * Ends the battle of a player with a bot at once, so that the player can fight another player. There is no result:
     * the player gets the costs of the attack back, and nothing happens to the units.
     *
     * @param player who accepts the attack of another player
     *
     * @return {@code false} if the player still fights, because the battle has just been decided
     */
    public boolean leaveBattle(SPlayer player) {
        ShortOperation operation = BotBattleGuests.findBattle(player);
        if (operation != null) {
            Battle battle = battles.get(operation);
            if (battle != null) {
                battle.isLeft = true;
            }
            campaign.getOpsManager().terminateOperation(operation, I_OperationManager.TERM_LEFT_BOT, null);
        }
        return player.getDutyStatus() == SPlayer.STATUS_ACTIVE;
    }

    private void letBotWin(ShortOperation operation, Battle battle) {
        campaign.toUser(BotMessages.get("attackerLeft", battle.bot.getName()), battle.attackerName);
        campaign.getOpsManager().resolveShortAttack(getKind(operation), operation, battle.bot.getName(),
              battle.attackerName);

        // the resolver treats the loser as offline, but they may only have left the battle
        SPlayer attacker = campaign.getPlayer(battle.attackerName);
        if ((attacker != null) && (attacker.getDutyStatus() == SPlayer.STATUS_FIGHTING)) {
            attacker.setFighting(false, true);
            campaign.sendPlayerStatusUpdate(attacker, true);
            campaign.toUser("PS|" + attacker.toClientText(), battle.attackerName, false);
        }
    }

    private void cleanUp(ShortOperation operation, Battle battle) {
        long now = System.currentTimeMillis();
        if (battle.operationEndTime == 0) {
            battle.operationEndTime = now;
            if (battle.isLeft && (battle.host != null)) {
                battle.host.stop();
            }
        }
        long passedTime = now - battle.operationEndTime;
        if (!battle.isBotRemoved && (passedTime > RELEASE_MILLISECONDS)) {
            BotPlayers.remove(battle.bot);
            battle.isBotRemoved = true;
        }

        boolean isFinished = operation.getStatus() == ShortOperation.STATUS_FINISHED;
        boolean isHostNeeded = (battle.host != null) && battle.host.isRunning() && isFinished
                                     && (passedTime < LONGEST_AFTERMATH_MILLISECONDS);
        if (battle.isBotRemoved && !isHostNeeded) {
            if (battle.host != null) {
                hosts.remove(battle.host, !isFinished && !battle.isLeft);
            }
            battles.remove(operation);
        }
    }

    /**
     * @param operation  an operation
     * @param reportedBy the user who sent a report about it
     *
     * @return {@code false} if it is a battle with a bot and the report is not from its host, or if the host of a bot
     *       reports about another battle, to which a player has gone
     */
    public boolean isReportAccepted(ShortOperation operation, String reportedBy) {
        if (!operation.isBotBattle()) {
            return !BotHostManager.isHostName(reportedBy);
        }
        Battle battle = battles.get(operation);
        return (battle != null) && (battle.host != null)
                     && battle.host.battle().hostName().equalsIgnoreCase(reportedBy);
    }
}
