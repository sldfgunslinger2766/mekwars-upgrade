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

package mekwars.server.campaign;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

/** Tests the order, equality and rounded rating of the short records of players. */
class SmallPlayerTest {
    private static SmallPlayer player(String name, double rating) {
        return new SmallPlayer(0, 0, rating, name, "", null);
    }

    @ParameterizedTest
    @CsvSource({"1500.004, 1500.0", "1500.006, 1500.01", "1499.999, 1500.0"})
    void shownRatingHasTwoDecimals(double rating, double expected) {
        assertEquals(expected, player("a", rating).getRatingRounded());
    }

    @Test
    void playersAreOrderedByRatingAndKeptApartByName() {
        assertTrue(player("a", 1600).compareTo(player("b", 1500)) > 0);
        assertTrue(player("a", 1500).compareTo(player("b", 1600)) < 0);
        assertNotEquals(0, player("a", 1500).compareTo(player("b", 1500)));
    }

    @Test
    void recordsWithTheSameNameAreTheSamePlayer() {
        assertEquals(player("a", 1), player("a", 2));
        assertNotEquals(player("a", 1), player("b", 1));
        assertNotEquals(player("a", 1), "a");
    }
}
