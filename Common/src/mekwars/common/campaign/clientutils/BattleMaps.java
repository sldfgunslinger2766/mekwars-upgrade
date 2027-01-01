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

import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.ResourceBundle;
import java.util.concurrent.ConcurrentHashMap;

import megamek.common.Player;
import megamek.common.board.Board;
import megamek.common.game.Game;
import megamek.common.loaders.MapSettings;
import megamek.common.net.enums.PacketCommand;
import megamek.common.net.packets.InvalidPacketDataException;
import megamek.common.net.packets.Packet;
import megamek.common.options.IBasicOption;
import megamek.common.options.IOption;
import megamek.common.options.OptionsConstants;
import megamek.logging.MMLogger;
import mekwars.common.campaign.operations.MapAllowance;

/**
 * Limits how often players have the map of a battle generated again. MegaMek builds the map in the lounge if a player
 * asks for it, and another one each time. Here the first map is free, and each player may ask for a few new ones. As soon
 * as there is a map, players can no longer change what it is made from, because that would give them another one.
 */
class BattleMaps {
    private static final MMLogger LOGGER = MMLogger.create(BattleMaps.class);
    private static final ResourceBundle MESSAGES =
          ResourceBundle.getBundle("mekwars.common.campaign.clientutils.GameHost");
    /** MegaMek puts these options into the map when it builds it */
    private static final List<String> MAP_OPTIONS =
          List.of(OptionsConstants.BASE_BRIDGE_CF, OptionsConstants.BASE_RANDOM_BASEMENTS);

    private final CampaignGameManager manager;
    /** By the name of the player in lower case */
    private final Map<String, MapAllowance> allowances = new ConcurrentHashMap<>();
    /** How many new maps the players have had in their operation, by their name in lower case */
    private final Map<String, Integer> regenerations = new ConcurrentHashMap<>();
    /** The map that was built in the lounge, or {@code null} */
    private Board builtMap;
    /** The operation that has had its free map, or {@code null} */
    private Integer servedOperation;

    BattleMaps(CampaignGameManager manager) {
        this.manager = manager;
    }

    void setAllowance(MapAllowance allowance) {
        String key = getKey(allowance.playerName());
        MapAllowance previous = allowances.put(key, allowance);
        if ((previous == null) || (previous.operationId() != allowance.operationId())) {
            regenerations.remove(key);
        }
    }

    private static String getKey(String playerName) {
        return playerName.toLowerCase(Locale.ROOT);
    }

    private Game getGame() {
        return manager.getGame();
    }

    private int getLimit(Player player) {
        MapAllowance allowance = allowances.get(getKey(player.getName()));
        return (allowance == null) ? 0 : allowance.limit();
    }

    private int getRemaining(Player player) {
        return getLimit(player) - regenerations.getOrDefault(getKey(player.getName()), 0);
    }

    private Integer getOperation(Player player) {
        MapAllowance allowance = allowances.get(getKey(player.getName()));
        return (allowance == null) ? null : allowance.operationId();
    }

    /** Forgets the map, but not how many the players have had: a reset must not give them more. */
    void clearMap() {
        builtMap = null;
    }

    private boolean isBuilt() {
        return getGame().getPhase().isLounge() && (builtMap != null) && (getGame().getBoard() == builtMap);
    }

    /**
     * @return {@code true} if building the map again gives another one
     */
    private boolean isRandom() {
        List<String> boards = getGame().getMapSettings().getBoardsSelectedVector();
        boolean isRandom = false;
        for (String board : boards) {
            if ((board == null) || board.startsWith(MapSettings.BOARD_SURPRISE)) {
                return false;
            }
            isRandom |= board.startsWith(MapSettings.BOARD_GENERATED) || board.startsWith(MapSettings.BOARD_RANDOM);
        }
        return isRandom;
    }

    /**
     * Builds a map for a player who asks for it, if the player may.
     *
     * @param player the player; the game master has no limit
     */
    void request(Player player) {
        if (!getGame().getPhase().isLounge() || player.isBot()) {
            return;
        }
        Integer operation = getOperation(player);
        boolean isFree = player.isGameMaster()
                               || (!isBuilt() && ((operation == null) || !operation.equals(servedOperation)));
        if (!isFree) {
            String refusal = null;
            if (isBuilt() && !isRandom()) {
                refusal = MESSAGES.getString("map.fixed");
            } else if (getRemaining(player) <= 0) {
                refusal = String.format(MESSAGES.getString("map.noneLeft"), getLimit(player));
            }
            if (refusal != null) {
                manager.sendServerChat(player.getId(), refusal);
                return;
            }
        }
        if (build(player) && !isFree) {
            regenerations.merge(getKey(player.getName()), 1, Integer::sum);
            LOGGER.info("{} has had a new map, {} left", player.getName(), getRemaining(player));
            manager.sendServerChat(String.format(MESSAGES.getString("map.regenerated"), player.getName(),
                  getRemaining(player)));
        }
    }

    private boolean build(Player player) {
        Board previous = getGame().getBoard();
        List<Player> readyBots = getGame().getPlayersList().stream()
                                       .filter(candidate -> candidate.isBot() && candidate.isDone()).toList();
        manager.buildMap(player.getId());
        Board board = getGame().getBoard();
        if (board == previous) {
            return false;
        }
        builtMap = board;
        servedOperation = getOperation(player);
        // a new map makes everyone look again, but a bot would not come back to it
        for (Player bot : readyBots) {
            bot.setDone(true);
            manager.send(manager.getPacketHelper().createPlayerDonePacket(bot.getId()));
        }
        return true;
    }

    /**
     * Shows the players the map before the battle begins, if they could still ask for another one. Without it they would
     * see the map only when it is too late.
     *
     * @return {@code true} if the battle must wait, because the players have not seen the map yet
     */
    boolean showBeforeStart() {
        if (!getGame().getPhase().isLounge() || isBuilt() || !isRandom()) {
            return false;
        }
        Player requester = null;
        for (Player player : getGame().getPlayersList()) {
            boolean isActive = !player.isGhost() && !player.isObserver();
            if (isActive && !player.isDone()) {
                return false;
            }
            if (isActive && !player.isBot() && (getLimit(player) > 0)) {
                requester = player;
            }
        }
        if ((requester == null) || !build(requester)) {
            return false;
        }
        manager.sendServerChat(MESSAGES.getString("map.shown"));
        return true;
    }

    /**
     * @param player who sends the packet
     * @param packet a change that a player wants
     *
     * @return {@code true} if it would replace the map that the players have already seen
     */
    boolean isForbidden(Player player, Packet packet) {
        if (!isBuilt() || player.isGameMaster()) {
            return false;
        }
        return switch (packet.command()) {
            case SENDING_MAP_SETTINGS, SENDING_MAP_DIMENSIONS, SENDING_PLANETARY_CONDITIONS -> true;
            case SENDING_GAME_SETTINGS -> changesMapOptions(packet);
            default -> false;
        };
    }

    private boolean changesMapOptions(Packet packet) {
        try {
            for (IBasicOption option : packet.getIBasicOptionVector(1)) {
                IOption current = getGame().getOptions().getOption(option.getName());
                if (MAP_OPTIONS.contains(option.getName()) && (current != null)
                          && !current.getValue().toString().equals(String.valueOf(option.getValue()))) {
                    return true;
                }
            }
        } catch (InvalidPacketDataException exception) {
            LOGGER.warn("Refused invalid game options");
            return true;
        }
        return false;
    }

    /**
     * Tells a player that the change was refused. The client of a player who joins later sends the settings of the
     * operation on its own; the same map again needs no message.
     *
     * @param player who wanted the change
     * @param packet the change
     */
    void refuse(Player player, Packet packet) {
        MapSettings settings = getGame().getMapSettings();
        boolean isSameMap = (packet.command() == PacketCommand.SENDING_MAP_SETTINGS)
                                  && (packet.getObject(0) instanceof MapSettings wanted)
                                  && settings.equalMapGenParameters(wanted);
        if (!isSameMap) {
            manager.sendServerChat(player.getId(), MESSAGES.getString("map.settled"));
        }
        // the window of the player shows the wanted values already
        manager.send(player.getId(), new Packet(PacketCommand.SENDING_MAP_SETTINGS, settings));
        manager.send(player.getId(), manager.getPacketHelper().createPlanetaryConditionsPacket());
        manager.send(player.getId(), manager.getPacketHelper().createGameSettingsPacket());
    }
}
