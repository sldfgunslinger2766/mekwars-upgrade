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

package mekwars.common.campaign;

import mekwars.common.chaos.WarchestConversion;

/**
 * The warchest points (WP) of a player, and how they can be exchanged for support points (SP) now. The server sends it to
 * the client, which shows it; only the server decides what an exchange gives.
 *
 * @param warchestPoints    the WP of the player
 * @param ratePercent       the SP for 100 WP, or 0 if the player has no units yet
 * @param returnRatePercent the SP that 100 WP cost when they are bought back, or 0 if that is not possible
 * @param left              how many WP the player can still exchange for SP in this month
 */
public record WarchestInfo(int warchestPoints, int ratePercent, int returnRatePercent, int left) {
    /** The campaign has no WP, or the server has not sent them yet. */
    public static final WarchestInfo NONE = new WarchestInfo(0, 0, 0, 0);
    private static final String SEPARATOR = "#";
    private static final int VALUES = 4;

    /**
     * Reads the message of the server.
     *
     * @param text the result of {@link #toText()}
     *
     * @return the values, or {@link #NONE} if the text is not valid
     */
    public static WarchestInfo parse(String text) {
        String[] values = text.split(SEPARATOR);
        if (values.length < VALUES) {
            return NONE;
        }
        try {
            return new WarchestInfo(Integer.parseInt(values[0]), Integer.parseInt(values[1]),
                  Integer.parseInt(values[2]), Integer.parseInt(values[3]));
        } catch (NumberFormatException exception) {
            return NONE;
        }
    }

    /** @return the text for {@link #parse} */
    public String toText() {
        return warchestPoints + SEPARATOR + ratePercent + SEPARATOR + returnRatePercent + SEPARATOR + left;
    }

    /** @return how many WP the player can exchange for SP now */
    public int getMostToSupport() {
        return (ratePercent > 0) ? Math.max(0, Math.min(warchestPoints, left)) : 0;
    }

    /**
     * @param supportPoints the SP of the player
     *
     * @return how many WP the player can buy back with them
     */
    public int getMostToWarchest(int supportPoints) {
        return (returnRatePercent > 0) ?
                     new WarchestConversion(1, returnRatePercent).toWarchestPoints(Math.max(0, supportPoints)) :
                     0;
    }

    /**
     * @param points the WP that the player gives
     *
     * @return the SP for them
     */
    public int toSupportPoints(int points) {
        return (ratePercent > 0) ? new WarchestConversion(1, ratePercent).toSupportPoints(points) : 0;
    }

    /**
     * @param points the WP that the player buys back
     *
     * @return the SP that they cost
     */
    public int getReturnPrice(int points) {
        return (returnRatePercent > 0) ? new WarchestConversion(1, returnRatePercent).getPrice(points) : 0;
    }
}
