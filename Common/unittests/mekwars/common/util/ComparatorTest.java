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
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.util.ArrayList;
import java.util.List;

import mekwars.common.campaign.CArmy;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

/** Tests the sort orders of the armies. */
class ComparatorTest {
    @ParameterizedTest(name = "order {0}: {1} first")
    @CsvSource({ "0, Alpha", "1, Bravo", "2, Bravo", "7, Bravo" })
    void armiesAreSorted(int order, String first) {
        List<CArmy> armies = new ArrayList<>();
        armies.add(army("Bravo", 100, 1));
        armies.add(army("Alpha", 200, 2));

        armies.sort(new CArmyComparator(order));

        assertEquals(first, armies.getFirst().getName());
    }

    @Test
    void equalArmiesCompareAsEqual() {
        assertEquals(0, new CArmyComparator(CArmyComparator.ARMY_SORT_BV).compare(army("a", 5, 1), army("b", 5, 2)));
    }

    private CArmy army(String name, int battleValue, int id) {
        CArmy army = mock(CArmy.class);
        when(army.getName()).thenReturn(name);
        when(army.getBV()).thenReturn(battleValue);
        when(army.getID()).thenReturn(id);
        return army;
    }
}
