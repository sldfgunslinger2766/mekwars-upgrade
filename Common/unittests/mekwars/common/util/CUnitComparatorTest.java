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

import java.util.stream.Stream;

import megamek.common.units.Entity;
import mekwars.common.campaign.CUnit;
import mekwars.common.campaign.pilot.Pilot;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

/** Tests the orders of the units in the headquarters of a player. */
class CUnitComparatorTest {
    private final CUnit small = unit("Atlas", 1);
    private final CUnit large = unit("Locust", 2);

    /** Makes a unit with the same number for everything. */
    private static CUnit unit(String file, int value) {
        CUnit unit = mock(CUnit.class);
        Entity entity = mock(Entity.class);
        Pilot pilot = mock(Pilot.class);
        when(unit.getUnitFilename()).thenReturn(file);
        when(unit.getEntity()).thenReturn(entity);
        when(unit.getPilot()).thenReturn(pilot);
        when(unit.getBVForMatch()).thenReturn(value);
        when(unit.getId()).thenReturn(value);
        when(unit.getType()).thenReturn(value);
        when(unit.getWeightClass()).thenReturn(value);
        when(pilot.getGunnery()).thenReturn(value);
        when(pilot.getKills()).thenReturn(value);
        when(entity.getJumpMP()).thenReturn(value);
        when(entity.getWalkMP()).thenReturn(value);
        when(entity.getWeight()).thenReturn((double) value);
        return unit;
    }

    @ParameterizedTest
    @ValueSource(ints = { CUnitComparator.HQ_SORT_NAME, CUnitComparator.HQ_SORT_BV, CUnitComparator.HQ_SORT_GUNNERY,
                          CUnitComparator.HQ_SORT_ID, CUnitComparator.HQ_SORT_JUMP_MP, CUnitComparator.HQ_SORT_WALK_MP,
                          CUnitComparator.HQ_SORT_PILOT_KILLS, CUnitComparator.HQ_SORT_TYPE,
                          CUnitComparator.HQ_SORT_WEIGHT_CLASS, CUnitComparator.HQ_SORT_WEIGHT_TONS })
    void smallestUnitIsFirst(int order) {
        CUnitComparator comparator = new CUnitComparator(order);

        assertEquals(small, Stream.of(large, small).sorted(comparator).findFirst().orElseThrow());
        assertEquals(0, comparator.compare(small, small));
    }

    @Test
    void withoutOrderNothingMoves() {
        CUnitComparator comparator = new CUnitComparator(CUnitComparator.HQ_SORT_NONE);

        assertEquals(large, Stream.of(large, small).sorted(comparator).findFirst().orElseThrow());
    }

    @Test
    void settingsOfTheHangarAreFoundInAnyCase() {
        assertEquals(CUnitComparator.HQ_SORT_NAME, CUnitComparator.findHangarSort("name"));
        assertEquals(CUnitComparator.HQ_SORT_WEIGHT_CLASS, CUnitComparator.findHangarSort("Weight (Class)"));
        assertEquals(CUnitComparator.HQ_SORT_NONE, CUnitComparator.findHangarSort("none"));
        assertEquals(CUnitComparator.HQ_SORT_NONE + 1, CUnitComparator.HQ_SORT_NAMES.size());
    }
}
