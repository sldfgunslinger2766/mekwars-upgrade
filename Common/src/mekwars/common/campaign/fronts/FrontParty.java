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
package mekwars.common.campaign.fronts;

/**
 * Who fights on a side of a front.
 *
 * @param kind   what the number stands for
 * @param number the permanent number of the player, or of the faction; for a bot that of the faction whose units it has
 * @param name   the name for players. Only the number counts, because names can change
 */
public record FrontParty(Kind kind, int number, String name) {
    /** The kinds of sides. */
    public enum Kind {
        /** All members of a faction. */
        FACTION,
        /** One player. */
        PLAYER,
        /** The server itself, with the units of a faction. */
        BOT
    }

    /**
     * @param other another party
     *
     * @return {@code true} if both are the same, whatever their names are
     */
    public boolean isSame(FrontParty other) {
        return (kind == other.kind) && (number == other.number);
    }
}
