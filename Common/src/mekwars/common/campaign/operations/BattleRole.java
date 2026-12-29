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
 * What a player may do in the battle on a host. The campaign server decides it, and the host obeys.
 *
 * @param playerName the name of the player
 * @param role       what the player may do
 * @param ticket     the secret that the player must show to the host, so that nobody else can use the name
 */
public record BattleRole(String playerName, Role role, String ticket) {
    /** What a player can be in a battle */
    public enum Role {
        /** Takes part in an operation. */
        FIGHTER,
        /** May watch, but not run commands. */
        OBSERVER,
        /** May not join. */
        NONE
    }

    /** The start of the message that tells a host the role */
    public static final String TOKEN = "BTR";

    private static final String SEPARATOR = "|";
    private static final int PARTS = 3;

    /**
     * @param message what {@link #toMessage()} returned, without the token
     *
     * @return the role; nobody may join because of an invalid message
     */
    public static BattleRole parse(String message) {
        String[] parts = message.split("\\" + SEPARATOR, -1);
        String playerName = parts[0].trim();
        if (parts.length != PARTS) {
            return new BattleRole(playerName, Role.NONE, "");
        }
        String value = parts[1].trim();
        Role role = Role.NONE;
        for (Role candidate : Role.values()) {
            if (candidate.name().equals(value)) {
                role = candidate;
            }
        }
        return new BattleRole(playerName, role, parts[2].trim());
    }

    /**
     * @return the message for the host
     */
    public String toMessage() {
        return TOKEN + SEPARATOR + playerName + SEPARATOR + role + SEPARATOR + ticket;
    }
}
