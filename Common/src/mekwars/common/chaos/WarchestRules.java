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

import java.util.List;

/**
 * The currencies of the Chaos Campaign. The operator can change all values.
 *
 * @param startWarchestPoints    the warchest points (WP) of a new player
 * @param startSupportPoints     the support points (SP) of a new player
 * @param warchestPointsPerMonth how many WP a player can exchange for SP in a month
 * @param unitsPerFormation      the units of a lance, Star or Level II; their number decides how many SP a WP gives
 * @param allowsSupportToWarchest {@code true} if players can also exchange SP for WP
 * @param technologyLimits       the highest share of advanced units in percent for each equipment rating except the last
 * @param technologyModifiers    the modifier of each equipment rating in percent, one more than the limits
 * @param clanRate               the SP for a WP of a Clan, or 0 if the rate comes from the units of the player
 * @param otherRate              the same for all other factions
 * @param doSupportPointsExpire  {@code true} if the SP that are left at a battle turn back into WP
 */
public record WarchestRules(int startWarchestPoints, int startSupportPoints, int warchestPointsPerMonth,
                            int unitsPerFormation,
                            boolean allowsSupportToWarchest, List<Integer> technologyLimits,
                            List<Integer> technologyModifiers, int clanRate, int otherRate,
                            boolean doSupportPointsExpire) {

    /** Refuses lists that do not fit together, and copies them. */
    public WarchestRules {
        technologyLimits = List.copyOf(technologyLimits);
        technologyModifiers = List.copyOf(technologyModifiers);
        if (technologyModifiers.size() != (technologyLimits.size() + 1)) {
            throw new IllegalArgumentException("Each rating needs a modifier");
        }
    }

    /**
     * @param isClan {@code true} for a player of a Clan
     *
     * @return the fixed number of SP for a WP, or 0 if the rate comes from the units of the player
     */
    public int getFixedRate(boolean isClan) {
        return isClan ? clanRate : otherRate;
    }

    /**
     * @param share the share of advanced technology in percent, see {@link WarchestConversion#getTechnologyShare}
     *
     * @return the modifier of the equipment rating for this share, in percent
     */
    public int getTechnologyModifier(int share) {
        int rating = 0;
        while ((rating < technologyLimits.size()) && (share > technologyLimits.get(rating))) {
            rating++;
        }
        return technologyModifiers.get(rating);
    }
}
