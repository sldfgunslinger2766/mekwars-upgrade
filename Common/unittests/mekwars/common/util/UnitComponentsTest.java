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

package mekwars.common.util;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.Hashtable;
import java.util.StringTokenizer;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

/** Tests the spare parts of a player and their text form. */
class UnitComponentsTest {
    private final UnitComponents parts = new UnitComponents();

    @Test
    void partsAreAddedAndTheSameAfterSaving() {
        parts.add(table("Medium Laser", 2));
        parts.add(table("Medium Laser", 3));
        parts.add(table("Heat Sink", 1));

        UnitComponents copy = new UnitComponents();
        copy.fromString(parts.toString("|"), "|");

        assertEquals(5, copy.getPartsCritCount("Medium Laser"));
        assertEquals(1, copy.getPartsCritCount("Heat Sink"));
    }

    @Test
    void usedUpPartsAreNotSaved() {
        parts.add(table("Heat Sink", 0));

        assertEquals("", parts.toString("|"));
    }

    @ParameterizedTest
    @ValueSource(strings = { "Heat Sink|4", "Heat Sink|4|Gyro" })
    void anIncompleteListKeepsTheCompleteParts(String text) {
        parts.add(table("Old", 1));

        parts.fromString(text, "|");

        assertEquals(4, parts.getPartsCritCount("Heat Sink"));
        assertEquals("Heat Sink|4|", parts.toString("|"));
    }

    @Test
    void theRestOfAMessageCanBeTheList() {
        parts.fromString(new StringTokenizer("Gyro|2|Heat Sink|3", "|"));

        assertEquals(2, parts.getPartsCritCount("Gyro"));
        assertEquals(3, parts.getPartsCritCount("Heat Sink"));
    }

    private Hashtable<String, Integer> table(String name, int amount) {
        Hashtable<String, Integer> table = new Hashtable<>();
        table.put(name, amount);
        return table;
    }
}
