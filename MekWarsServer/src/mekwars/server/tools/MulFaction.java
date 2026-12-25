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

package mekwars.server.tools;

/**
 * One faction of the Master Unit List.
 *
 * @param page         the last part of the address of its page, for example {@code federated-suns}; it identifies the
 *                     faction, because some abbreviations stand for two factions
 * @param name         the name
 * @param abbreviation the abbreviation of the Master Unit List, which often differs from MegaMek's key
 * @param firstYear    the year in which the faction begins
 * @param lastYear     the year in which it ends, or {@link #NO_END}
 */
record MulFaction(String page, String name, String abbreviation, int firstYear, int lastYear) {
    /** The last year of a faction that still exists. */
    static final int NO_END = Integer.MAX_VALUE;
    /** What the Master Unit List writes instead of the last year of a faction that still exists. */
    private static final String PRESENT = "present";

    /**
     * @param text the last year as the Master Unit List writes it
     *
     * @return the year, or {@link #NO_END}
     *
     * @throws NumberFormatException if it is something else
     */
    static int parseLastYear(String text) {
        return PRESENT.equals(text) ? NO_END : Integer.parseInt(text);
    }

    /**
     * @param year a game year
     *
     * @return {@code true} if the faction exists in this year; the first and the last year count
     */
    boolean isActiveInYear(int year) {
        return (firstYear <= year) && (year <= lastYear);
    }
}
