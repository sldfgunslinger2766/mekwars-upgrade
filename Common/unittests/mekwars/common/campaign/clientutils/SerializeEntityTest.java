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

package mekwars.common.campaign.clientutils;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.RETURNS_DEEP_STUBS;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.Collections;
import java.util.List;

import megamek.common.loaders.MekSummaryCache;
import megamek.common.units.AeroSpaceFighter;
import megamek.common.units.BipedMek;
import megamek.common.units.EjectedCrew;
import megamek.common.units.Entity;
import megamek.common.units.Infantry;
import megamek.common.units.Mek;
import megamek.common.units.Tank;
import mekwars.common.Unit;
import org.junit.jupiter.api.Test;
import org.mockito.MockedStatic;

/** Tests the line of one unit in the report of a battle; the server reads it by the position of its fields. */
class SerializeEntityTest {
    @Test
    void theFullLineOfAVehicleHasItsFieldsInOrder() {
        Tank tank = mock(Tank.class, RETURNS_DEEP_STUBS);
        prepare(tank, 7);
        Entity first = mock(Tank.class);
        Entity second = mock(Tank.class);
        when(first.getExternalId()).thenReturn(21);
        when(second.getExternalId()).thenReturn(22);
        when(tank.getKills()).thenReturn(Collections.enumeration(List.of(first, second)));
        when(tank.getCrew().getHits()).thenReturn(2);
        when(tank.getRemovalCondition()).thenReturn(512);
        when(tank.isRepairable()).thenReturn(true);

        String[] fields = SerializeEntity.serializeEntity(tank, true, false, false).split("\\*");

        assertArrayEquals(new String[] { "7", "Ann", "2", "512", String.valueOf(Unit.VEHICLE), "21~22", "true",
                                         "false", "false" },
              java.util.Arrays.copyOf(fields, 9));
    }

    @Test
    void aReportDoesNotWaitForTheListOfUnits() {
        MekSummaryCache units = mock(MekSummaryCache.class);
        Tank tank = mock(Tank.class, RETURNS_DEEP_STUBS);
        prepare(tank, 7);
        when(tank.getKills()).thenReturn(Collections.emptyEnumeration());
        when(tank.getShortNameRaw()).thenReturn("Vedette *Special#");
        try (MockedStatic<MekSummaryCache> cache = mockStatic(MekSummaryCache.class)) {
            cache.when(MekSummaryCache::getInstance).thenReturn(units);

            assertTrue(SerializeEntity.serializeEntity(tank, true, false, false).contains("*Vedette Special"));

            when(tank.getShortNameRaw()).thenReturn(null);
            assertTrue(SerializeEntity.serializeEntity(tank, true, false, false).contains("*Vedette"));
        }
        verify(units, never()).getMek(any());
        verify(units, never()).getAllMeks();
    }

    @Test
    void theShortLineOfAMekNamesTorsoAndHead() {
        BipedMek mek = mock(BipedMek.class, RETURNS_DEEP_STUBS);
        prepare(mek, 9);
        when(mek.getRemovalCondition()).thenReturn(1);
        when(mek.getInternal(Mek.LOC_CENTER_TORSO)).thenReturn(31);
        when(mek.getInternal(Mek.LOC_HEAD)).thenReturn(3);

        assertEquals("Ann*9*1*31*3*false*", SerializeEntity.serializeEntity(mek, false, false, false));
    }

    private void prepare(Entity entity, int id) {
        when(entity.getExternalId()).thenReturn(id);
        when(entity.getOwner().getName()).thenReturn("Ann");
        when(entity.getChassis()).thenReturn("Vedette");
        when(entity.getModel()).thenReturn("");
    }

    /** The server tells the damage from the range of artillery by the percent sign. Crews on foot are not repaired. */
    @Test
    void allUnitsReportTheirDamageIfTheyKeepIt() {
        assertTrue(line(Infantry.class, true).endsWith("*%%-%%-%%-%%-*"));
        assertFalse(line(Infantry.class, false).contains("%"));
        assertTrue(line(AeroSpaceFighter.class, true).contains("*%%-%%-%%-%%-"));
        assertFalse(line(AeroSpaceFighter.class, false).contains("%"));
        assertFalse(line(EjectedCrew.class, true).contains("%"));
    }

    private String line(Class<? extends Entity> type, boolean isKeepingDamage) {
        Entity unit = mock(type, RETURNS_DEEP_STUBS);
        prepare(unit, 7);
        when(unit.getKills()).thenReturn(Collections.emptyEnumeration());
        when(unit.getEquipment()).thenReturn(List.of());
        when(unit.getAmmo()).thenReturn(List.of());
        return SerializeEntity.serializeEntity(unit, true, false, isKeepingDamage);
    }
}
