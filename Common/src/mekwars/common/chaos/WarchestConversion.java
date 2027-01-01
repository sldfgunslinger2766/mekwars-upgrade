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

/**
 * Exchanges warchest points (WP) and support points (SP) of one player in the Chaos Campaign. It never favors the player
 * by rounding, so that exchanging back and forth cannot create points.
 *
 * @param forceSize           the number of lances, Stars or Level IIs when the player started
 * @param technologyInPercent the modifier for the technology of the force; 150 means 1.5
 */
public record WarchestConversion(int forceSize, int technologyInPercent) {

    /** Refuses values with which points would be lost or come from nothing. */
    public WarchestConversion {
        if ((forceSize < 1) || (technologyInPercent < 1)) {
            throw new IllegalArgumentException("Impossible rate: " + forceSize + " x " + technologyInPercent + "%");
        }
    }

    /**
     * @param units             the units of the force
     * @param unitsPerFormation 4 for lances, 5 for Stars, 6 for Level IIs
     *
     * @return the number of formations, where one that is not full counts; at least 1
     */
    public static int getForceSize(int units, int unitsPerFormation) {
        return Math.max(1, Math.ceilDiv(units, unitsPerFormation));
    }

    /**
     * Calculates the share of advanced technology in a force. Conventional infantry is not counted.
     *
     * @param units         all units that count
     * @param advancedUnits the units with more than introductory equipment, without those of the Clans
     * @param clanUnits     the units with Clan technology, which count twice
     *
     * @return the share in percent, at most 100
     */
    public static int getTechnologyShare(int units, int advancedUnits, int clanUnits) {
        if (units <= 0) {
            return 0;
        }
        long share = Math.round((100.0 * (advancedUnits + (2L * clanUnits))) / units);
        return (int) Math.min(100, share);
    }

    private long getRate() {
        return (long) forceSize * technologyInPercent;
    }

    /**
     * @param warchestPoints the WP that the player gives
     *
     * @return the SP for them
     */
    public int toSupportPoints(int warchestPoints) {
        return Math.toIntExact(Math.floorDiv(requirePositive(warchestPoints) * getRate(), 100L));
    }

    /**
     * @param supportPoints the SP that the player offers
     *
     * @return the WP for them, only whole ones; see {@link #getPrice} for the SP that they really cost
     */
    public int toWarchestPoints(int supportPoints) {
        return Math.toIntExact((requirePositive(supportPoints) * 100L) / getRate());
    }

    /**
     * @param warchestPoints the WP that the player gets
     *
     * @return the SP that they cost
     */
    public int getPrice(int warchestPoints) {
        return Math.toIntExact(Math.ceilDiv(requirePositive(warchestPoints) * getRate(), 100L));
    }

    private static long requirePositive(int points) {
        if (points < 0) {
            throw new IllegalArgumentException("Negative points: " + points);
        }
        return points;
    }
}
