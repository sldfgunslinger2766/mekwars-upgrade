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

package mekwars.common.campaign.clientutils;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Objects;
import java.util.ResourceBundle;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.regex.Pattern;

import megamek.common.Player;
import megamek.common.game.Game;
import megamek.common.net.enums.PacketCommand;
import megamek.common.net.packets.Packet;
import megamek.server.Server;
import megamek.server.commands.DefeatCommand;
import megamek.server.totalWarfare.TWGameManager;
import mekwars.common.campaign.operations.BattleRole;
import mekwars.common.campaign.operations.BotSurrenderRule;
import mekwars.common.campaign.operations.GameMasterPermission;
import mekwars.common.campaign.operations.MapAllowance;

/**
 * Runs a battle of the campaign. It differs from MegaMek's own game manager in who can be the game master: only players
 * with a permission of the campaign server get the role, and not if they have units in the battle. They get it at once,
 * without a vote of the others.
 */
public class CampaignGameManager extends TWGameManager {
    private static final ResourceBundle MESSAGES =
          ResourceBundle.getBundle("mekwars.common.campaign.clientutils.GameHost");

    /** Learns who gets or loses the role of the game master. */
    @FunctionalInterface
    public interface GameMasterListener {
        /**
         * @param playerName   the name of the player
         * @param isGameMaster {@code true} if the player has the role now
         */
        void gameMasterChanged(String playerName, boolean isGameMaster);
    }

    private final GameMasterListener listener;
    /** Commands that replace the battle by another one */
    private static final Set<String> FORBIDDEN_COMMANDS = Set.of("load", "localload");
    /** Commands that end the battle or remove a player without asking anyone */
    private static final Set<String> GAME_MASTER_COMMANDS = Set.of("reset", "kick");
    /** Commands with the name of a file on the host */
    private static final Set<String> SAVE_COMMANDS = Set.of("save", "localsave");
    private static final String BECOME_GAME_MASTER = "gm";
    private static final Pattern FILE_NAME = Pattern.compile("[\\w.()-]+");

    /** What the players may do, by their name in lower case. Others may not join. */
    private final Map<String, BattleRole> roles = new ConcurrentHashMap<>();
    /** The addresses from which bots have joined, by the name of the bot */
    private final Map<String, String> botAddresses = new ConcurrentHashMap<>();
    private final BattleMaps maps = new BattleMaps(this);
    /** Whether this thread sends a player the state of the game; loading a game does it in another thread than joining */
    private final ThreadLocal<Boolean> isSendingCurrentInfo = ThreadLocal.withInitial(() -> false);
    /** The names of the players who may become the game master, in lower case */
    private final Set<String> permittedPlayers = ConcurrentHashMap.newKeySet();

    private final BotSurrender surrender = new BotSurrender(this::isObserver);

    /**
     * @param listener learns who gets or loses the role of the game master
     */
    public CampaignGameManager(GameMasterListener listener) {
        this.listener = Objects.requireNonNull(listener);
    }

    /**
     * Permits a player to become the game master, or takes the permission away, and with it the role.
     *
     * @param permission what the campaign server decided
     */
    public void setGameMasterPermission(GameMasterPermission permission) {
        if (permission.isPermitted()) {
            permittedPlayers.add(getKey(permission.playerName()));
        } else {
            permittedPlayers.remove(getKey(permission.playerName()));
            revokeInvalidGameMaster();
        }
    }

    /**
     * @param role what the campaign server lets a player do in this battle
     */
    public void setBattleRole(BattleRole role) {
        roles.put(getKey(role.playerName()), role);
    }

    /**
     * @param allowance how many new maps a player may ask for
     */
    public void setMapAllowance(MapAllowance allowance) {
        maps.setAllowance(allowance);
    }

    private BattleRole.Role getRole(String playerName) {
        BattleRole role = roles.get(getKey(playerName));
        return (role == null) ? BattleRole.Role.NONE : role.role();
    }

    /**
     * @param playerName the name of somebody who is not a bot
     * @param ticket     the secret that proves the name
     *
     * @return {@code true} if the campaign server lets the player join, and this is the player
     */
    public boolean mayJoin(String playerName, String ticket) {
        BattleRole role = roles.get(getKey(playerName));
        return (role != null) && (role.role() != BattleRole.Role.NONE) && !role.ticket().isEmpty()
                     && MessageDigest.isEqual(role.ticket().getBytes(StandardCharsets.UTF_8),
              ticket.getBytes(StandardCharsets.UTF_8));
    }

    /**
     * Decides whether a bot can have a name. MegaMek gives everyone the seat of a disconnected player with the same name,
     * so a bot gets only the seat of a bot from the same computer, and never one of a player.
     *
     * @param botName the name of the bot
     * @param address the address of its computer
     *
     * @return {@code true} if the name is free, or the bot comes back
     */
    public boolean mayBotUse(String botName, String address) {
        if (getRole(botName) != BattleRole.Role.NONE) {
            return false;
        }
        for (Player player : getGame().getPlayersList()) {
            if (player.isGhost() && player.getName().equalsIgnoreCase(botName)) {
                return player.isBot() && address.equals(botAddresses.get(botName));
            }
        }
        return true;
    }

    /**
     * @param botName the name of a bot that joins
     * @param address the address of its computer
     */
    public void rememberBot(String botName, String address) {
        botAddresses.put(botName, address);
    }

    /**
     * @param player a player in the battle
     *
     * @return {@code true} if the player neither takes part in an operation nor is a bot
     */
    public boolean isObserver(Player player) {
        return !player.isBot() && (getRole(player.getName()) != BattleRole.Role.FIGHTER);
    }

    /**
     * @param player a player in the battle
     *
     * @return {@code true} if the player may only watch: an observer who is not the game master
     */
    public boolean mayOnlyWatch(Player player) {
        return isObserver(player) && !player.isGameMaster();
    }

    @Override
    public void handlePacket(int connectionId, Packet packet) {
        Player player = getGame().getPlayer(connectionId);
        if ((player != null) && (packet.command() == PacketCommand.LOBBY_GENERATE_BOARD)) {
            maps.request(player);
        } else if ((player != null) && maps.isForbidden(player, packet)) {
            maps.refuse(player, packet);
        } else {
            super.handlePacket(connectionId, packet);
        }
    }

    /** Lets MegaMek build the map in the lounge, without a limit. */
    void buildMap(int playerId) {
        super.handlePacket(playerId, new Packet(PacketCommand.LOBBY_GENERATE_BOARD));
    }

    /** Ignores answers of players who may only watch: the questions of MegaMek are for the fighters. */
    @Override
    public void handleCfrPacket(Server.ReceivedPacket receivedPacket) {
        Player player = getGame().getPlayer(receivedPacket.getConnectionId());
        if ((player != null) && !mayOnlyWatch(player)) {
            super.handleCfrPacket(receivedPacket);
        }
    }

    /** Marks observers in the lounge, because MegaMek waits there for everyone who is not marked. */
    private void updateObserver(Player player) {
        boolean isWatching = mayOnlyWatch(player);
        if (!player.isBot() && (player.isObserver() != isWatching)) {
            player.setObserver(isWatching);
            transmitPlayerUpdate(player);
        }
    }

    /**
     * @param player a player in the battle
     *
     * @return {@code true} if nobody waits for the player, so that it does not matter whether the player is ready
     */
    public boolean isNeverAwaited(Player player) {
        if (!mayOnlyWatch(player)) {
            return false;
        }
        // MegaMek has no observers while it shows the result; whoever had units there must still be able to close it
        return getGame().getPhase().isVictory() ? !hasFought(player) : player.isObserver();
    }

    private boolean hasFought(Player player) {
        return (player.getInitialEntityCount() > 0) || (getGame().getEntitiesOwnedBy(player) > 0);
    }

    /** Sends a player who joins the state of the game, without ending the report that the others are reading. */
    @Override
    public void sendCurrentInfo(int connectionId) {
        Player player = getGame().getPlayer(connectionId);
        if ((player != null) && getGame().getPhase().isLounge()) {
            updateObserver(player);
        }
        isSendingCurrentInfo.set(true);
        try {
            super.sendCurrentInfo(connectionId);
        } finally {
            isSendingCurrentInfo.remove();
        }
    }

    /**
     * MegaMek ends every phase without turns when somebody joins, because a loaded game would stop there otherwise.
     * Reports, and the result of the battle, end when all players are done, so they need no help.
     */
    @Override
    protected void endCurrentPhase() {
        if (isSendingCurrentInfo.get() && getGame().getPhase().isReport()) {
            return;
        }
        super.endCurrentPhase();
    }

    /** Does not wait for observers, and shows the players the map before the battle begins. */
    @Override
    protected void checkReady() {
        if (getGame().getPhase().isLounge()) {
            getGame().getPlayersList().forEach(this::updateObserver);
            if (!isEmptyLobby() && maps.showBeforeStart()) {
                return;
            }
        } else if (getGame().getPhase().isVictory()) {
            for (Player player : getGame().getPlayersList()) {
                if (isNeverAwaited(player)) {
                    player.setDone(true);
                }
            }
        }
        super.checkReady();
    }

    @Override
    public void resetGame() {
        maps.clearMap();
        super.resetGame();
    }

    /**
     * @param player who has entered the text
     * @param text   a line of the chat, which is a command if it starts with a slash
     *
     * @return the key of the message that says why the player may not run the command, or {@code null}
     */
    public String findCommandRefusal(Player player, String text) {
        if (!text.startsWith("/")) {
            return null;
        }
        // the same way in which MegaMek reads it
        String[] words = text.split("\\s+");
        String command = words[0].substring(1).toLowerCase(Locale.ROOT);
        if (FORBIDDEN_COMMANDS.contains(command)) {
            return "command.forbidden";
        }
        if (!player.isGameMaster()) {
            boolean canBecomeGameMaster = command.equals(BECOME_GAME_MASTER)
                                                && permittedPlayers.contains(getKey(player.getName()));
            if (isObserver(player) && !canBecomeGameMaster) {
                return "command.observer";
            }
            if (GAME_MASTER_COMMANDS.contains(command)) {
                return "command.gameMaster";
            }
        }
        boolean hasFileName = SAVE_COMMANDS.contains(command) && (words.length > 1);
        return (hasFileName && !FILE_NAME.matcher(words[1]).matches()) ? "command.fileName" : null;
    }

    /** Takes the role from a game master who may not have it, for example one who has got units since. */
    public void revokeInvalidGameMaster() {
        Player gameMaster = getGameMaster();
        if ((gameMaster != null) && (findRefusal(gameMaster) != null)) {
            setGameMaster(gameMaster, false);
        }
    }

    /**
     * Makes the player the game master at once if the campaign server permits it, and refuses it otherwise. There is no
     * vote.
     */
    @Override
    public void startGameMasterVote(Player requester) {
        setGameMaster(requester, true);
    }

    /** Does the same as MegaMek, but refuses the role to players who may not have it. */
    @Override
    public void setGameMaster(Player player, boolean gameMaster) {
        String refusal = gameMaster ? findRefusal(player) : null;
        if (refusal != null) {
            sendServerChat(player.getId(), MESSAGES.getString(refusal));
            return;
        }
        boolean isChanged = player.getGameMaster() != gameMaster;
        super.setGameMaster(player, gameMaster);
        if (isChanged) {
            listener.gameMasterChanged(player.getName(), gameMaster);
        }
    }

    /**
     * @return the key of the message that says why the player may not be the game master, or {@code null}
     */
    private String findRefusal(Player player) {
        if (!permittedPlayers.contains(getKey(player.getName()))) {
            return "gameMaster.notPermitted";
        }
        return (getGame().getEntitiesOwnedBy(player) > 0) ? "gameMaster.hasUnits" : null;
    }

    /**
     * @param rule when bots may give up this battle
     */
    public void setBotSurrenderRule(BotSurrenderRule rule) {
        surrender.setRule(rule);
    }

    /**
     * @param bot     a bot in this battle
     * @param unitIds the units that it withdraws
     */
    void setWithdrawingUnits(Player bot, Set<Integer> unitIds) {
        surrender.setWithdrawingUnits(bot.getId(), unitIds);
    }

    /** Lets the bots decide whether they give up, before MegaMek looks for a winner at the end of a round. */
    @Override
    public boolean victory() {
        letBotsVote();
        return super.victory();
    }

    private void letBotsVote() {
        Game game = getGame();
        Set<Player> beatenBots = surrender.findBeatenBots(game);
        List<Player> others = surrender.getFighters(game).stream().filter(player -> !beatenBots.contains(player))
                                    .toList();
        if (!beatenBots.isEmpty() && BotSurrender.isOneSide(others)) {
            claimVictory(others.getFirst());
        }
        if (!game.isForceVictory()) {
            return;
        }
        for (Player bot : surrender.getFighters(game)) {
            if (bot.isBot() && !bot.admitsDefeat() && !isClaimedFor(bot)) {
                List<Player> leaders = surrender.getLeaders(game, bot);
                boolean isGivingUp = leaders.isEmpty() ? beatenBots.contains(bot) :
                                           leaders.stream().allMatch(Player::admitsDefeat);
                if (isGivingUp) {
                    bot.setAdmitsDefeat(true);
                    sendServerChat(DefeatCommand.getAdmitsDefeat(bot.getName()));
                }
            }
        }
    }

    private boolean isClaimedFor(Player player) {
        Game game = getGame();
        boolean isInTeam = player.getTeam() != Player.TEAM_NONE;
        return game.isForceVictory() && (isInTeam ? (game.getVictoryTeam() == player.getTeam()) :
                                               (game.getVictoryPlayerId() == player.getId()));
    }

    /** A new claim takes back what the players have said, so there must be only one. */
    private void claimVictory(Player winner) {
        if (!isClaimedFor(winner)) {
            forceVictory(winner, false, false);
        }
    }

    /**
     * Handles the command with which a player or a bot admits defeat, as far as bots are concerned.
     *
     * @param player who admits defeat
     * @param text   a line of the chat
     *
     * @return {@code true} if MegaMek must not get the command
     */
    boolean handleDefeat(Player player, String text) {
        Game game = getGame();
        if (!text.trim().toLowerCase(Locale.ROOT).equals("/" + DefeatCommand.commandName)
                  || game.getPhase().isLounge() || isObserver(player)) {
            return false;
        }
        if (player.isBot()) {
            // bots always say this when a player claims the victory; letBotsVote decides about it
            announceRefusal(player);
            return true;
        }
        List<Player> enemies = surrender.getFighters(game).stream().filter(player::isEnemyOf).toList();
        boolean isAgainstBots = BotSurrender.isOneSide(enemies) && enemies.stream().allMatch(Player::isBot);
        if (isAgainstBots) {
            // nobody has to confirm it
            claimVictory(enemies.getFirst());
            player.setAdmitsDefeat(true);
            sendServerChat(DefeatCommand.getAdmitsDefeat(player.getName()));
        }
        return isAgainstBots;
    }

    private void announceRefusal(Player bot) {
        boolean isLed = !surrender.getLeaders(getGame(), bot).isEmpty();
        BotSurrender.Refusal refusal = isLed ? null : surrender.findRefusal(getGame(), bot);
        if (refusal != null) {
            sendServerChat(String.format(MESSAGES.getString(refusal.messageKey()), bot.getName(),
                  surrender.getRule().minimumRounds()));
        }
    }

    private static String getKey(String playerName) {
        return playerName.toLowerCase(Locale.ROOT);
    }
}
