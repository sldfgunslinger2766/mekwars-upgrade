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

package mekwars.common.campaign.operations;

/**
 * The secret with which a player joins the battle on a host. The campaign server gives it only to the player and to the
 * host, so that nobody else can join under the name of the player.
 *
 * @param hostName the name of the host
 * @param ticket   the secret; it is worthless on other hosts
 */
public record BattleTicket(String hostName, String ticket) {
    /** The start of the message that brings a player the ticket */
    public static final String TOKEN = "BTK";

    private static final String SEPARATOR = "|";

    /**
     * @param message what {@link #toMessage()} returned, without the token
     *
     * @return the ticket; an empty one, which no host accepts, if the message is invalid
     */
    public static BattleTicket parse(String message) {
        int separator = message.lastIndexOf(SEPARATOR);
        if (separator < 0) {
            return new BattleTicket(message.trim(), "");
        }
        return new BattleTicket(message.substring(0, separator).trim(), message.substring(separator + 1).trim());
    }

    /**
     * Hides the secret of a ticket, because players send their logs to others.
     *
     * @param message a message of the campaign server
     *
     * @return the message as it may stand in a log
     */
    public static String hideIn(String message) {
        if (message.startsWith(TOKEN + SEPARATOR) || message.startsWith(BattleRole.TOKEN + SEPARATOR)) {
            return message.substring(0, message.lastIndexOf(SEPARATOR) + 1) + "<hidden>";
        }
        return message;
    }

    /**
     * @return the message for the player
     */
    public String toMessage() {
        return TOKEN + SEPARATOR + hostName + SEPARATOR + ticket;
    }
}
