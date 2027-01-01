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

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Map;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

/** Tests the exchange of warchest points and support points. */
class WarchestConversionTest {
    @Test
    void aForceOfSizeFiveWithRatingBGetsSevenAndAHalfTimesThePoints() {
        WarchestConversion conversion = new WarchestConversion(5, 150);

        assertEquals(750, conversion.toSupportPoints(100));
        assertEquals(20, conversion.toWarchestPoints(157));
        assertEquals(150, conversion.getPrice(20));
    }

    @ParameterizedTest
    @CsvSource({ "13, 5, 3", "25, 5, 5", "12, 4, 3", "1, 6, 1", "0, 4, 1" })
    void aFormationThatIsNotFullCounts(int units, int unitsPerFormation, int size) {
        assertEquals(size, WarchestConversion.getForceSize(units, unitsPerFormation));
    }

    @ParameterizedTest
    @CsvSource({ "12, 6, 2, 83", "4, 0, 4, 100", "12, 0, 0, 0", "0, 0, 0, 0", "3, 1, 0, 33" })
    void clanUnitsCountTwice(int units, int advanced, int clan, int share) {
        assertEquals(share, WarchestConversion.getTechnologyShare(units, advanced, clan));
    }

    @ParameterizedTest
    @CsvSource({ "0, 50", "15, 50", "16, 100", "45, 100", "46, 125", "65, 125", "66, 150", "85, 150", "86, 200", "100, 200" })
    void theModifierFollowsTheShare(int share, int modifier) {
        assertEquals(modifier, ChaosRulesTest.rules(Map.of()).getWarchestRules().getTechnologyModifier(share));
    }

    @Test
    void exchangingBackAndForthNeverCreatesPoints() {
        for (int modifier : new int[] { 50, 100, 125, 150, 200, 300 }) {
            for (int size = 1; size <= 7; size++) {
                WarchestConversion conversion = new WarchestConversion(size, modifier);
                for (int points = 0; points <= 200; points++) {
                    assertTrue(conversion.toWarchestPoints(conversion.toSupportPoints(points)) <= points);
                    int warchestPoints = conversion.toWarchestPoints(points);
                    int price = conversion.getPrice(warchestPoints);
                    assertTrue(price <= points);
                    assertTrue(conversion.toSupportPoints(warchestPoints) <= price);
                }
            }
        }
    }

    @Test
    void impossibleValuesAreRefused() {
        WarchestConversion conversion = new WarchestConversion(1, 100);

        assertThrows(IllegalArgumentException.class, () -> new WarchestConversion(0, 100));
        assertThrows(IllegalArgumentException.class, () -> conversion.toSupportPoints(-1));
        assertThrows(ArithmeticException.class,
              () -> new WarchestConversion(100, 200).toSupportPoints(Integer.MAX_VALUE));
    }
}
