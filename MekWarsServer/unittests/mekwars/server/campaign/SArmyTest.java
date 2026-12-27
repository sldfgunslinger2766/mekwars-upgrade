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
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.util.HashMap;
import java.util.Map;
import java.util.Properties;

import megamek.common.battleArmor.BattleArmor;
import megamek.common.units.BipedMek;
import megamek.common.units.Entity;
import megamek.common.units.Infantry;
import mekwars.common.Army;
import mekwars.common.Unit;
import mekwars.common.campaign.operations.DefaultOperation;
import mekwars.common.campaign.operations.Operation;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Disabled;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

/** Tests armies: their battle value, limits, opponents, descriptions, and saving. */
class SArmyTest {
    private final Map<Integer, SUnit> units = new HashMap<>();
    private TestCampaign campaign;
    private SPlayer hanse;
    private SArmy army;

    @BeforeEach
    void createArmy() {
        campaign = new TestCampaign().set("LowerLimitBuffer", 2).set("UpperLimitBuffer", 3);
        hanse = campaign.mockPlayer("Hanse", mock(SHouse.class));
        doAnswer(call -> units.get(call.<Integer>getArgument(0))).when(hanse).getUnit(anyInt());
        army = new SArmy(4, "Hanse");
    }

    @AfterEach
    void restoreCampaign() {
        campaign.close();
    }

    @Test
    void battleValueIsTheSumOfTheUnits() {
        army.addUnit(unit(11, Unit.MEK, 1000));
        army.addUnit(unit(12, Unit.VEHICLE, 500));
        assertEquals(1500, army.getBV());

        army.removeUnit(11);
        assertEquals(500, army.getBV());
        assertEquals(0, army.getUnitPosition(12));
        assertEquals(-1, army.getUnitPosition(11));
        assertFalse(army.isUnitInArmy(units.get(11)));
        assertTrue(army.isUnitInArmy(units.get(12)));
        assertFalse(army.isUnitInArmy(null));
    }

    @Test
    void largerArmyCountsMoreWithTheRuleForOperations() {
        for (int i = 0; i < 4; i++) {
            army.addUnit(unit(20 + i, Unit.MEK, 1000));
        }
        SArmy enemy = enemy(2, 2000);
        campaign.set("UseOperationsRule", false);
        assertEquals(4000, army.getOperationsBV(enemy));

        campaign.set("UseOperationsRule", true);
        assertEquals(4000, army.getOperationsBV(null));
        assertEquals(6000, army.getOperationsBV(enemy), "2/4 + 4/2 - 1 = 1.5");
        assertEquals(4000, enemy.getOperationsBV(army));

        campaign.set("MekOperationsBVMod", 0.5);
        army.addUnit(unit(30, Unit.INFANTRY, 0));
        assertEquals(3.0f, army.getRawForceSize());
        assertEquals(4, army.getAmountOfUnitsWithoutInfantry());
    }

    @ParameterizedTest(name = "difference {0}, limits {1} and {2}: {3}")
    @CsvSource({
          "100, 100, 0, true",
          "101, 100, 0, false",
          "200, 100, 0.2, true",
          "201, 100, 0.2, false",
          "100, 100, 0.05, true",
          "101, 100, 0.05, false"
    })
    void armiesMatchWithinTheLimits(int difference, int flat, double percent, boolean match) {
        campaign.set("UseOperationsRule", false);
        army.addUnit(unit(11, Unit.MEK, 1000));
        SArmy enemy = enemy(1, 1000 + difference);
        Properties values = new Properties();
        values.setProperty("MaxBVDifference", String.valueOf(flat));
        values.setProperty("MaxBVPercent", String.valueOf(percent));
        Operation operation = new Operation("Raid", new DefaultOperation(), values);

        assertEquals(match, army.matches(enemy, operation));
        assertEquals(match, enemy.matches(army, operation));
        assertFalse(army.matches(new SArmy(1, "Theodore"), operation), "the enemy has no units");
    }

    @Test
    void limitsHaveAMinimum() {
        army.setLowerLimiter(1);
        army.setUpperLimiter(1);
        assertEquals(2, army.getLowerLimiter());
        assertEquals(3, army.getUpperLimiter());

        army.setLowerLimiter(Army.NO_LIMIT);
        army.setUpperLimiter(9);
        assertEquals(Army.NO_LIMIT, army.getLowerLimiter());
        assertEquals(9, army.getUpperLimiter());
    }

    @Test
    void armyIsTheSameAfterSavingAndLoading() {
        army.setName("Guards");
        army.setLowerLimiter(5);
        army.setUpperLimiter(6);
        army.addUnit(unit(11, Unit.MEK, 1000));
        army.addUnit(unit(12, Unit.MEK, 1000));
        army.getC3Network().put(12, 11);
        army.addCommander(12);
        army.setOpForceSize(2.5f);
        army.playerLockArmy();
        army.disableArmy();

        SArmy loaded = new SArmy("Hanse");
        loaded.fromString(army.toString(false, "%"), "%", hanse);

        assertEquals(army, loaded);
        assertEquals("Guards", loaded.getName());
        assertEquals(5, loaded.getLowerLimiter());
        assertEquals(6, loaded.getUpperLimiter());
        assertEquals(army.getUnits(), loaded.getUnits());
        assertEquals(Map.of(12, 11), loaded.getC3Network());
        assertTrue(loaded.isCommander(12));
        assertEquals(2.5f, loaded.getOpForceSize());
        assertTrue(loaded.isPlayerLocked());
        assertTrue(loaded.isDisabled());
    }

    @Test
    void armiesOfOtherPlayersAreOthers() {
        assertEquals(new SArmy(4, "Hanse"), army);
        assertNotEquals(new SArmy(4, "Theodore"), army);
        assertNotEquals(new SArmy(5, "Hanse"), army);
    }

    @ParameterizedTest(name = "{0} Meks, {1} infantry, {2} vehicles: {3}")
    @CsvSource({ "2, 2, 2, Checks", "1, 2, 0, Infantry", "1, 0, 2, Vehicle", "0, 1, 0, Infantry", "0, 0, 0, Checks" })
    void ratiosAreChecked(int meks, int infantry, int vehicles, String answer) {
        campaign.set("AllowRatios", true).set("MekToInfantryRatio", 100).set("MekToVehicleRatio", 100);
        addUnits(meks, Unit.MEK);
        addUnits(infantry, Unit.INFANTRY);
        addUnits(vehicles, Unit.VEHICLE);

        army.checkLegalRatio("Hanse");

        assertEquals(1, campaign.messages().size());
        assertTrue(campaign.messages().getFirst().contains(answer), campaign.messages().toString());
    }

    @Test
    void enemyLearnsOnlyTheSize() {
        army.setName("Guards");
        army.addUnit(unit(11, Unit.MEK, 1000));
        when(units.get(11).getSmallDescription()).thenReturn("Atlas");

        assertEquals("(Units: 1 / BV: 1000)", army.getDescription(false));
        assertEquals("\"Guards\" - Atlas; BV: 1000", army.getDescription(true));
        assertEquals("#4 - \"Guards\" - Atlas; BV: 1000", army.getDescription(true, true, false));

        campaign.set("ShowUnitTypeCounts", true);
        setEntity(11, BipedMek.class);
        assertEquals("(Units: 1 Meks / BV: 1000)", army.getDescription(false));
    }

    // The next tests show errors in the program. They expect the right behavior and are to be enabled with the fix.

    @Test
    @Disabled("Bug: battle armor counts as infantry in the description")
    void battleArmorIsNotInfantry() {
        campaign.set("ShowUnitTypeCounts", true);
        army.addUnit(unit(11, Unit.BATTLEARMOR, 100));
        army.addUnit(unit(12, Unit.INFANTRY, 100));
        setEntity(11, BattleArmor.class);
        setEntity(12, Infantry.class);

        assertEquals("(Units: 1 Inf, 1 BA / BV: 200)", army.getDescription(false));
    }

    @Test
    @Disabled("Bug: the tags around the commander are <iterator> instead of <i>")
    void commanderIsInItalics() {
        army.addUnit(unit(11, Unit.MEK, 1000));
        when(units.get(11).getSmallDescription()).thenReturn("Atlas");
        army.addCommander(11);

        assertEquals("<i>Atlas</i>; BV: 1000", army.getDescription(true));
    }

    private void addUnits(int count, int type) {
        for (int i = 0; i < count; i++) {
            army.addUnit(unit((100 * (type + 1)) + i, type, 100));
        }
    }

    private SArmy enemy(int count, int battleValue) {
        SArmy enemy = new SArmy(1, "Theodore");
        for (int i = 0; i < count; i++) {
            enemy.addUnit(unit(50 + i, Unit.MEK, battleValue));
        }
        return enemy;
    }

    private void setEntity(int id, Class<? extends Entity> type) {
        Entity entity = mock(type);
        when(units.get(id).getEntity()).thenReturn(entity);
    }

    private SUnit unit(int id, int type, int battleValue) {
        SUnit unit = mock(SUnit.class);
        when(unit.getId()).thenReturn(id);
        when(unit.getType()).thenReturn(type);
        when(unit.getBVForMatch()).thenReturn(battleValue);
        units.put(id, unit);
        return unit;
    }
}
