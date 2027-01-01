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

package mekwars.common.chaos;

/** How well a player did in a battle (track) of a contract. It decides the combat pay. */
public enum TrackResult {
    /** No objective was reached and nothing was risked: no combat pay. */
    NOTHING_DONE,
    /** Fewer points than the opponent, or as many. */
    UNSUCCESSFUL,
    /** More points than the opponent. */
    SUCCESSFUL,
    /** All objectives were reached. */
    ALL_OBJECTIVES;

    /** @return {@code true} if the player was successful */
    public boolean isSuccess() {
        return (this == SUCCESSFUL) || (this == ALL_OBJECTIVES);
    }

    /**
     * What one side reached in a battle.
     *
     * @param points     the victory points of the objectives that it reached
     * @param reached    the number of these objectives
     * @param objectives the number of objectives that it had
     * @param losses     its units that are crippled or destroyed
     */
    public record Side(int points, int reached, int objectives, int losses) {}

    /**
     * Compares both sides.
     *
     * @param own      the side of the player
     * @param opponent the other side
     *
     * @return the result of the player
     */
    public static TrackResult of(Side own, Side opponent) {
        boolean hasReachedAll = (own.objectives() > 0) && (own.reached() >= own.objectives());
        // a single objective is easy to reach for both, so then the opponent must not have reached any
        boolean isBonusAllowed = (own.objectives() > 1) || (opponent.reached() == 0);
        if (hasReachedAll && isBonusAllowed) {
            return ALL_OBJECTIVES;
        } else if ((own.reached() > 0) && (own.points() > opponent.points())) {
            return SUCCESSFUL;
        }
        return ((own.reached() == 0) && (own.losses() == 0)) ? NOTHING_DONE : UNSUCCESSFUL;
    }
}
