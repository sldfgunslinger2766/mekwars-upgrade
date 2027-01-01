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

package mekwars.dedicatedhost;

import java.nio.file.Path;
import java.util.List;

import megamek.client.bot.BotClient;
import megamek.client.bot.BotFactory;
import megamek.client.bot.princess.BehaviorSettings;
import megamek.client.bot.princess.BehaviorSettingsFactory;
import megamek.common.Player;
import megamek.common.enums.GamePhase;
import megamek.common.event.GameListenerAdapter;
import megamek.common.event.GamePhaseChangeEvent;
import megamek.common.event.PostGameResolution;
import megamek.common.game.Game;
import megamek.common.loaders.MULParser;
import megamek.common.loaders.MapSettings;
import megamek.common.options.OptionsConstants;
import megamek.common.units.Entity;
import megamek.logging.MMLogger;
import mekwars.common.campaign.bot.BotBattleSettings;
import mekwars.common.campaign.bot.PlayerBots;
import mekwars.common.campaign.clientutils.DeploymentZone;

/**
 * Lets MegaMek's bot fight one battle on this host, and then ends the program. The exit code tells the campaign server
 * how it went; see the constants of {@link BotBattleSettings}.
 */
class BotBattle implements Runnable {
    private static final MMLogger LOGGER = MMLogger.create(BotBattle.class);

    /** The team of all defenders; attackers are in team 1 */
    private static final int DEFENDER_TEAM = 2;
    private static final long CHECK_MILLISECONDS = 2_000;
    private static final long CONNECT_MILLISECONDS = 60_000;
    /** Time in which the player can look at the result */
    private static final long AFTERMATH_MILLISECONDS = 60_000;

    private final BotBattleSettings settings;
    private final List<Entity> garrison;
    private final Game game;
    private final Runnable reportSender;
    private BotClient bot;
    /** The game returns to the lounge as soon as the players leave the result, so the thread can miss it */
    private volatile boolean isDecided = false;
    /** MegaMek lets the host send its report only when all players have left the result */
    private volatile boolean isReported = false;

    /**
     * @param settings     the battle
     * @param garrison     the units of the bot, see {@link #loadGarrison(Path)}
     * @param game         the game on this host
     * @param reportSender sends the result to the campaign server
     */
    BotBattle(BotBattleSettings settings, List<Entity> garrison, Game game, Runnable reportSender) {
        this.settings = settings;
        this.garrison = garrison;
        this.game = game;
        this.reportSender = reportSender;
        game.addGameListener(new GameListenerAdapter() {
            @Override
            public void gamePhaseChange(GamePhaseChangeEvent event) {
                if (event.getNewPhase().isVictory()) {
                    isDecided = true;
                }
            }

            @Override
            public void gameVictory(PostGameResolution event) {
                isReported = true;
            }
        });
    }

    @Override
    public void run() {
        int exitCode = BotBattleSettings.EXIT_ERROR;
        try {
            connect();
            addGarrison(garrison);
            exitCode = waitForEnd();
        } catch (InterruptedException exception) {
            Thread.currentThread().interrupt();
        } catch (Exception exception) {
            LOGGER.error(exception, "The battle of the bot failed");
        }
        LOGGER.info("The battle of {} has ended with exit code {}.", settings.botName(), exitCode);
        System.exit(exitCode);
    }

    private void connect() throws InterruptedException {
        bot = BotFactory.createBot(PlayerBots.parseType(settings.botType()), settings.botName(), "127.0.0.1",
              settings.gamePort(), getBehavior(settings.behavior()));
        if (!bot.connect()) {
            throw new IllegalStateException("The bot cannot connect to its own host");
        }
        long end = System.currentTimeMillis() + CONNECT_MILLISECONDS;
        while (bot.getLocalPlayer() == null) {
            if (System.currentTimeMillis() > end) {
                throw new IllegalStateException("The host did not accept the bot");
            }
            Thread.sleep(CHECK_MILLISECONDS);
        }
    }

    private static BehaviorSettings getBehavior(String name) {
        BehaviorSettingsFactory factory = BehaviorSettingsFactory.getInstance();
        BehaviorSettings behavior = factory.getBehavior(name);
        if (behavior == null) {
            LOGGER.warn("MegaMek has no bot behavior \"{}\", so the bot uses the default. Change BotBehavior.", name);
            return factory.DEFAULT_BEHAVIOR;
        }
        return behavior;
    }

    /**
     * @param file a unit list of MegaMek
     *
     * @return its units, with the external IDs by which the campaign knows them
     *
     * @throws Exception if the file cannot be read
     */
    static List<Entity> loadGarrison(Path file) throws Exception {
        List<Entity> units = new MULParser(file.toFile(), null).getEntities();
        if (units.isEmpty()) {
            throw new IllegalStateException("There are no units in " + file);
        }
        return units;
    }

    private void addGarrison(List<Entity> units) {
        Player player = bot.getLocalPlayer();
        player.setTeam(DEFENDER_TEAM);
        // the attacker may not have sent the map yet, so moveAwayFromEdge() follows when the battle begins
        player.setStartingPos(DeploymentZone.getStartingPosition(settings.startingEdge()));
        player.setNbrMFConventional(settings.conventionalMines());
        player.setNbrMFVibra(settings.vibraMines());
        bot.sendPlayerInfo();
        for (Entity unit : units) {
            unit.setOwner(player);
        }
        bot.sendAddEntity(units);
        LOGGER.info("{} joined with {} units.", settings.botName(), units.size());
    }

    /**
     * Sets how far a deep deployment zone of the bot is away from the edge. This needs the final size of the map, so it
     * happens on the host when the battle begins. MegaMek sends the players to all clients before they deploy.
     */
    void moveAwayFromEdge() {
        if (bot != null) {
            moveAwayFromEdge(game.getPlayer(bot.getLocalPlayerNumber()));
        }
    }

    /** @param player the player of the bot in the game on this host */
    void moveAwayFromEdge(Player player) {
        if (DeploymentZone.isDeep(settings.startingEdge())) {
            player.setStartOffset(DeploymentZone.getOffset(settings.startingEdge(), game.getMapSettings()));
        }
    }

    /**
     * Hides units of the bot if the battle allows it. Doing this on the host when the battle begins keeps the hidden
     * units secret: the attacker could see them in the lounge.
     */
    void hideUnits() {
        boolean isHidingAllowed = game.getOptions().booleanOption(OptionsConstants.ADVANCED_HIDDEN_UNITS)
                                        && (game.getMapSettings().getMedium() == MapSettings.MEDIUM_GROUND);
        if (!isHidingAllowed || (settings.hiddenPercent() == 0)) {
            return;
        }
        List<Entity> units = game.getPlayerEntities(game.getPlayer(bot.getLocalPlayerNumber()), false);
        int hiddenCount = HiddenGarrison.hide(units, settings.hiddenPercent());
        LOGGER.info("{} hides {} of {} units.", settings.botName(), hiddenCount, units.size());
    }

    /**
     * Looks after the battle until it has ended.
     *
     * @return the exit code
     */
    private int waitForEnd() throws InterruptedException {
        long absentSince = System.currentTimeMillis();
        boolean isStarted = false;
        while (true) {
            Thread.sleep(CHECK_MILLISECONDS);
            GamePhase phase = game.getPhase();
            if (isDecided) {
                waitForAftermath();
                reportIfNecessary();
                return BotBattleSettings.EXIT_FINISHED;
            }

            boolean isLounge = phase.isLounge() || phase.isUnknown();
            if (isStarted && isLounge) {
                // the attacker reset the game, so that it has no result
                return BotBattleSettings.EXIT_ATTACKER_LEFT;
            }
            isStarted |= !isLounge;
            if (isLounge) {
                // changes in the lounge make all players undone
                if (hasAttackerUnits() && !bot.getLocalPlayer().isDone()) {
                    bot.sendDone(true);
                }
            }

            if (isAttackerPresent()) {
                absentSince = System.currentTimeMillis();
            } else if ((System.currentTimeMillis() - absentSince) > (settings.joinTimeout() * 1_000L)) {
                return isStarted ? BotBattleSettings.EXIT_ATTACKER_LEFT : BotBattleSettings.EXIT_NOT_JOINED;
            }
        }
    }

    private void waitForAftermath() throws InterruptedException {
        long end = System.currentTimeMillis() + AFTERMATH_MILLISECONDS;
        do {
            // the first pause also lets the host send its report
            Thread.sleep(CHECK_MILLISECONDS);
        } while (isAttackerPresent() && (System.currentTimeMillis() < end));
    }

    /**
     * Reports the result if the player is still looking at it, or has closed the game without leaving it. The campaign
     * would cancel the attack without a report.
     */
    void reportIfNecessary() {
        if (!isReported && game.getPhase().isVictory()) {
            isReported = true;
            LOGGER.info("The player has not left the result, so the host reports it now.");
            reportSender.run();
        }
    }

    private boolean isAttackerPresent() {
        for (Player player : game.getPlayersList()) {
            if (isAttacker(player) && !player.isGhost()) {
                return true;
            }
        }
        return false;
    }

    private boolean hasAttackerUnits() {
        for (Player player : game.getPlayersList()) {
            if (isAttacker(player) && (game.getEntitiesOwnedBy(player) > 0)) {
                return true;
            }
        }
        return false;
    }

    /** Players can have a prefix before their name, which ends with a tilde. */
    private boolean isAttacker(Player player) {
        String name = player.getName();
        return name.substring(name.lastIndexOf('~') + 1).trim().equalsIgnoreCase(settings.attackerName());
    }
}
