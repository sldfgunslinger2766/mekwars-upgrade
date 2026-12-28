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

package mekwars.common;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import megamek.common.units.Entity;
import megamek.common.units.EntityWeightClass;
import mekwars.common.campaign.pilot.Pilot;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

/** Tests units and armies: names of types, limits, and C3 networks. */
class UnitAndArmyTest {
    private final Army army = new Army();

    @ParameterizedTest
    @ValueSource(ints = { Unit.MEK, Unit.VEHICLE, Unit.INFANTRY, Unit.PROTOMEK, Unit.BATTLEARMOR, Unit.AERO })
    void typeNamesAreReadBack(int type) {
        assertEquals(type, Unit.getTypeIDForName(Unit.getTypeClassDesc(type)));
    }

    @ParameterizedTest
    @ValueSource(ints = { Unit.LIGHT, Unit.MEDIUM, Unit.HEAVY, Unit.ASSAULT })
    void weightNamesAreReadBack(int weight) {
        assertEquals(weight, Unit.getWeightIDForName(Unit.getWeightClassDesc(weight)));
    }

    @ParameterizedTest(name = "{0} becomes {1}")
    @CsvSource({ "-1, 0", "0, 0", "55, 55", "100, 100", "101, 100" })
    void maintenanceIsAPercentage(int level, int expected) {
        Unit unit = new Unit();
        unit.setMaintenanceLevel(level);

        assertEquals(expected, unit.getMaintenanceLevel());
    }

    @Test
    void repairCostsAreAlsoCountedForLife() {
        Unit unit = new Unit();
        unit.addRepairCost(30);
        unit.addRepairCost(20);
        unit.addRepairCost(-1);

        assertEquals(50, unit.getLifeTimeRepairCost());
    }

    @Test
    void unitWithoutPilotIsVacant() {
        Unit unit = new Unit();
        assertTrue(unit.hasVacantPilot());
        unit.setPilot(new Pilot("vacant", 4, 5));
        assertTrue(unit.hasVacantPilot());
        unit.setPilot(new Pilot("Kai", 4, 5));
        assertFalse(unit.hasVacantPilot());
    }

    @Test
    void aMasterTakesThreeSlaves() {
        Unit master = unit(1, Unit.C3_MASTER);
        for (int id = 2; id <= 4; id++) {
            assertEquals(1, unit(id, Unit.C3_SLAVE).linkToC3Network(army, master));
        }

        assertEquals(-1, unit(5, Unit.C3_SLAVE).linkToC3Network(army, master));
        assertEquals(3, army.getC3Network().size());
    }

    @Test
    void threeSlavesOfOneMasterAreOneNetwork() {
        Unit master = unit(1, Unit.C3_MASTER);
        for (int id = 2; id <= 4; id++) {
            unit(id, Unit.C3_SLAVE).linkToC3Network(army, master);
        }

        assertEquals(1, army.getNumberOfNetworks());
    }

    @Test
    void improvedNetworkHasSixUnits() {
        Unit hub = unit(1, Unit.C3_IMPROVED);
        for (int id = 2; id <= 6; id++) {
            assertEquals(1, unit(id, Unit.C3_IMPROVED).linkToC3Network(army, hub));
        }

        assertEquals(-1, unit(7, Unit.C3_IMPROVED).linkToC3Network(army, hub));
    }

    @Test
    void wrongLinksAreRefused() {
        Unit master = unit(1, Unit.C3_MASTER);
        Unit slave = unit(2, Unit.C3_SLAVE);
        Unit plain = unit(3, Unit.C3_NONE);
        Unit stranger = new Unit();
        stranger.setId(9);
        stranger.setC3Level(Unit.C3_SLAVE);

        assertEquals(-1, plain.linkToC3Network(army, master));
        assertEquals(-1, slave.linkToC3Network(army, plain));
        assertEquals(-1, master.linkToC3Network(army, slave));
        assertEquals(-1, stranger.linkToC3Network(army, master));
        assertEquals(-1, slave.linkToC3Network(army, null));
        assertTrue(army.getC3Network().isEmpty());
    }

    @Test
    void unitsOfOneNetworkAreRemovedTogether() {
        army.getC3Network().put(2, 1);
        army.getC3Network().put(3, 1);
        army.getC3Network().put(5, 4);

        assertTrue(army.isSameC3Network(1, 2));
        assertTrue(army.isSameC3Network(2, 3));
        assertFalse(army.isSameC3Network(2, 5));
        assertFalse(army.isSameC3Network(8, 9));

        army.removeUnitFromC3Network(3);
        assertEquals(2, army.getC3Network().size());
        army.removeUnitFromC3Network(1);
        assertEquals(1, army.getC3Network().size());
        assertEquals(4, army.getC3Network().get(5));
    }

    @Test
    void supportUnitsCanBeLeftOutOfTheCount() {
        unit(1, Unit.C3_NONE).setSupportUnit(true);
        unit(2, Unit.C3_NONE);
        army.addCommander(2);
        army.addCommander(2);
        army.removeCommander(2);

        assertEquals(1, army.getTotalSupportUnits());
        assertEquals(2, army.getNumberOfUnitTypes(Unit.MEK, true));
        assertEquals(1, army.getNumberOfUnitTypes(Unit.MEK, false));
        assertFalse(army.isCommander(2));
        army.setBV(-5);
        assertEquals(0, army.getBV());
    }

    private Unit unit(int id, int level) {
        Unit unit = new Unit();
        unit.setId(id);
        unit.setType(Unit.MEK);
        unit.setC3Level(level);
        army.addUnit(unit);
        return unit;
    }

    @ParameterizedTest
    @CsvSource({ EntityWeightClass.WEIGHT_LIGHT + ", " + Unit.LIGHT, EntityWeightClass.WEIGHT_MEDIUM + ", " + Unit.MEDIUM,
          EntityWeightClass.WEIGHT_HEAVY + ", " + Unit.HEAVY, EntityWeightClass.WEIGHT_ASSAULT + ", " + Unit.ASSAULT,
          EntityWeightClass.WEIGHT_SUPER_HEAVY + ", " + Unit.ASSAULT })
    void weightClassesOfMegaMekAreTranslated(int megaMekClass, int weight) {
        Entity entity = mock(Entity.class);
        when(entity.getWeightClass()).thenReturn(megaMekClass);

        assertEquals(weight, Unit.getEntityWeight(entity));
    }

    @Test
    void everyMasterHasANetworkOfItsOwn() {
        Unit first = unit(1, Unit.C3_MASTER);
        Unit second = unit(2, Unit.C3_MASTER);
        unit(3, Unit.C3_SLAVE).linkToC3Network(army, first);
        unit(4, Unit.C3_SLAVE).linkToC3Network(army, second);
        unit(5, Unit.C3_SLAVE).linkToC3Network(army, second);

        assertEquals(2, army.getNumberOfNetworks());
    }
}
