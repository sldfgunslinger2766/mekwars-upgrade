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

import megamek.codeUtilities.MathUtility;

/**
 * How many new maps a player may ask for in the battle of an operation. The operator sets the number, and the host
 * counts.
 *
 * @param playerName  the name of the player
 * @param operationId the number of the operation; the host counts from the start again for another one
 * @param limit       how many times the player may have the map generated again
 */
public record MapAllowance(String playerName, int operationId, int limit) {
    /** The start of the message that tells a host the number */
    public static final String TOKEN = "MRA";
    /** The setting of the campaign server for the number */
    public static final String LIMIT_KEY = "MapRegenerationsPerPlayer";

    private static final String SEPARATOR = "|";
    private static final int PARTS = 3;

    /** Makes a negative limit 0. */
    public MapAllowance {
        limit = Math.max(0, limit);
    }

    /**
     * @param message what {@link #toMessage()} returned, without the token
     *
     * @return the allowance; no new maps if the message is invalid
     */
    public static MapAllowance parse(String message) {
        String[] parts = message.split("\\" + SEPARATOR, -1);
        if (parts.length != PARTS) {
            return new MapAllowance(parts[0].trim(), 0, 0);
        }
        return new MapAllowance(parts[0].trim(), MathUtility.parseInt(parts[1].trim(), 0),
              MathUtility.parseInt(parts[2].trim(), 0));
    }

    /**
     * @return the message for the host
     */
    public String toMessage() {
        return TOKEN + SEPARATOR + playerName + SEPARATOR + operationId + SEPARATOR + limit;
    }
}
