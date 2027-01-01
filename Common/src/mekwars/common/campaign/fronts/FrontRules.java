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
 * The rules for fronts that the operator can change.
 *
 * @param winsPerRegion   how many battles a side must win for a region: 1, or 2 for the best of three
 * @param regionLimit     after this number of regions the campaign is a draw; a repeated region counts again
 * @param hasMomentum     {@code true} if the side with the momentum attacks more often, {@code false} if both are equal
 * @param momentumChance  the side with the momentum attacks up to this result of 1D6
 * @param balancedChance  the invader attacks up to this result of 1D6 if no side has the momentum
 */
public record FrontRules(int winsPerRegion, int regionLimit, boolean hasMomentum, int momentumChance,
                         int balancedChance) {
    /** The rules of the book, with one battle for each region. */
    public static final FrontRules STANDARD = new FrontRules(1, 5, true, 4, 3);

    /** Refuses numbers with which a campaign would never end. */
    public FrontRules {
        boolean isChanceImpossible = (momentumChance < 0) || (momentumChance > FrontRegion.DIE) || (balancedChance < 0)
                                           || (balancedChance > FrontRegion.DIE);
        if ((winsPerRegion < 1) || (regionLimit < 1) || isChanceImpossible) {
            throw new IllegalArgumentException("Impossible rules for fronts");
        }
    }
}
