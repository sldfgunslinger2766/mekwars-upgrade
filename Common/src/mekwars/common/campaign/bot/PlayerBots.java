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

package mekwars.common.campaign.bot;

import megamek.client.bot.AIType;
import megamek.client.bot.BotClient;
import megamek.client.bot.caspar.Caspar;
import megamek.client.bot.princess.Princess;
import megamek.common.Player;
import megamek.common.net.packets.Packet;
import megamek.logging.MMLogger;
import mekwars.common.campaign.clientutils.BattleClient;

/**
 * The bots of MegaMek in battles of the campaign. There are two kinds: a bot player of the campaign, which defends its
 * faction and has units of its own, and the bot of a player, which only commands the support units of that player. The
 * campaign does not know the bots of players.
 */
public final class PlayerBots {
    private static final MMLogger LOGGER = MMLogger.create(PlayerBots.class);

    /** The setting of the campaign that chooses between Princess and Caspar */
    public static final String TYPE_KEY = "BotType";
    /** The names of the bot players of the campaign begin with this. Nobody can sign on with such a name. */
    public static final String CAMPAIGN_BOT_PREFIX = "[Bot]";

    private PlayerBots() {}

    /**
     * @param name the name of a bot of MegaMek, in upper or lower case
     *
     * @return the bot; Princess if there is none with this name, because MegaMek calls Caspar experimental
     */
    public static AIType parseType(String name) {
        AIType type = AIType.fromString(name);
        if (type == null) {
            LOGGER.warn("MegaMek has no bot \"{}\", so Princess plays. Set BotType to Princess or Caspar.", name);
            return AIType.PRINCESS;
        }
        return type;
    }

    /**
     * @param player a player in a battle
     *
     * @return {@code true} if this is the bot of a player, whose units the campaign does not know
     */
    public static boolean isBotOfPlayer(Player player) {
        return player.isBot() && !player.getName().startsWith(CAMPAIGN_BOT_PREFIX);
    }

    /**
     * Makes the bot of a player. Unlike the bots that MegaMek makes, it does not obey a host that wants to write files
     * on the computer of the player.
     *
     * @param type the kind of the bot
     * @param name the name of the bot
     * @param host the address of the host
     * @param port the port of the host
     *
     * @return the bot, which is not connected yet
     */
    public static BotClient create(AIType type, String name, String host, int port) {
        Princess bot = switch (type) {
            case PRINCESS -> new Princess(name, host, port) {
                @Override
                protected boolean handleGameSpecificPacket(Packet packet) {
                    return BattleClient.isFileRequest(packet.command()) || super.handleGameSpecificPacket(packet);
                }
            };
            case CASPAR -> new Caspar(name, host, port) {
                @Override
                protected boolean handleGameSpecificPacket(Packet packet) {
                    return BattleClient.isFileRequest(packet.command()) || super.handleGameSpecificPacket(packet);
                }
            };
        };
        // without it, the bot waits forever when a unit walks onto the map
        bot.startPrecognition();
        return bot;
    }
}
