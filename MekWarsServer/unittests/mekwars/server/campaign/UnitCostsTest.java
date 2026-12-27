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
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.when;

import megamek.common.loaders.MekSummary;
import megamek.common.loaders.MekSummaryCache;
import megamek.common.units.EntityWeightClass;
import mekwars.common.Unit;
import org.junit.jupiter.api.Disabled;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.mockito.MockedStatic;

/** Tests the lowest and highest cost of the units of each weight class and type. */
class UnitCostsTest {
    private final UnitCosts costs = new UnitCosts();

    private static MekSummary summary(String type, int weightClass, long cost) {
        MekSummary summary = mock(MekSummary.class);
        when(summary.getUnitType()).thenReturn(type);
        when(summary.getWeightClass()).thenReturn(weightClass);
        when(summary.getCost()).thenReturn(cost);
        return summary;
    }

    private void load(MekSummary... units) {
        MekSummaryCache cache = mock(MekSummaryCache.class);
        when(cache.getAllMeks()).thenReturn(units);
        try (MockedStatic<MekSummaryCache> statics = mockStatic(MekSummaryCache.class)) {
            statics.when(MekSummaryCache::getInstance).thenReturn(cache);
            costs.loadUnitCosts();
        }
    }

    @Test
    void lowestAndHighestCostAreFound() {
        load(summary("Mek", EntityWeightClass.WEIGHT_HEAVY, 500),
              summary("Mek", EntityWeightClass.WEIGHT_HEAVY, 200),
              summary("Mek", EntityWeightClass.WEIGHT_HEAVY, 900),
              summary("Mek", EntityWeightClass.WEIGHT_HEAVY, 0),
              summary("Mek", EntityWeightClass.WEIGHT_ASSAULT, 3000));

        assertEquals(200, costs.getMinCostValue(Unit.HEAVY, Unit.MEK));
        assertEquals(900, costs.getMaxCostValue(Unit.HEAVY, Unit.MEK));
        assertEquals(3000, costs.getMinCostValue(Unit.ASSAULT, Unit.MEK));
        assertEquals(0, costs.getMaxCostValue(Unit.LIGHT, Unit.MEK));
    }

    @ParameterizedTest
    @CsvSource({"Tank, " + Unit.VEHICLE, "VTOL, " + Unit.VEHICLE, "Naval, " + Unit.VEHICLE,
          "Gun Emplacement, " + Unit.VEHICLE, "BattleArmor, " + Unit.BATTLEARMOR, "Infantry, " + Unit.INFANTRY,
          "ProtoMek, " + Unit.PROTOMEK, "AeroSpaceFighter, " + Unit.AERO, "Conventional Fighter, " + Unit.AERO,
          "Dropship, " + Unit.AERO})
    void unitTypesAreCountedAsTheTypesOfTheCampaign(String unitType, int type) {
        load(summary(unitType, EntityWeightClass.WEIGHT_MEDIUM, 700));

        assertEquals(700, costs.getMaxCostValue(Unit.MEDIUM, type));
    }

    @Test
    @Disabled("Bug: super heavy units are counted as light ones and raise the highest cost of light units")
    void superHeavyUnitDoesNotCountAsLight() {
        load(summary("Mek", EntityWeightClass.WEIGHT_LIGHT, 100),
              summary("Mek", EntityWeightClass.WEIGHT_SUPER_HEAVY, 90000));

        assertEquals(100, costs.getMaxCostValue(Unit.LIGHT, Unit.MEK));
    }
}
