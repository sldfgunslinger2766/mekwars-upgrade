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
 * Says whether a player on a host may become the game master of MegaMek, who sees and can change everything in a
 * battle. The campaign server decides, and tells the host.
 *
 * @param playerName  the name of the player
 * @param isPermitted {@code true} if the player may take the role
 */
public record GameMasterPermission(String playerName, boolean isPermitted) {
    /** The start of the message that tells a host the permission */
    public static final String TOKEN = "GMP";

    private static final String SEPARATOR = "|";

    /**
     * @param message what {@link #toMessage()} returned, without the token
     *
     * @return the permission; nobody gets one from an invalid message
     */
    public static GameMasterPermission parse(String message) {
        int separator = message.lastIndexOf(SEPARATOR);
        if (separator < 0) {
            return new GameMasterPermission(message.trim(), false);
        }
        String value = message.substring(separator + 1).trim();
        return new GameMasterPermission(message.substring(0, separator).trim(), Boolean.parseBoolean(value));
    }

    /**
     * @return the message for the host
     */
    public String toMessage() {
        return TOKEN + SEPARATOR + playerName + SEPARATOR + isPermitted;
    }
}
