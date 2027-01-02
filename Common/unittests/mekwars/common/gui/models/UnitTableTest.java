/*
 * Copyright (C) 2027 The MegaMek Team. All Rights Reserved.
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

package mekwars.common.gui.models;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.when;

import java.awt.Point;
import java.awt.event.MouseEvent;
import java.util.Vector;

import megamek.common.units.Entity;
import mekwars.common.Army;
import mekwars.common.Unit;
import mekwars.common.campaign.CArmy;
import mekwars.common.campaign.CPlayer;
import mekwars.common.campaign.CUnit;
import mekwars.common.campaign.clientutils.protocol.IClient;
import mekwars.common.chaos.RepairRules.Condition;
import mekwars.common.chaos.RepairRules.DamagedUnit;
import mekwars.common.chaos.RepairRules.UnitKind;
import mekwars.common.gui.panels.CHQPanel;
import mekwars.common.util.unitdamage.UnitAssessment;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.mockito.MockedStatic;

/** Tests which unit, army or hangar belongs to a point of the headquarters, as menus and dragging need it. */
class UnitTableTest {
    private static final int BOX_DISTANCE = 174;
    private static final int WIDTH_FOR_THREE = 8 + (3 * BOX_DISTANCE);
    private static final int FIRST_BOX = 20;
    private static final int SECOND_BOX = FIRST_BOX + BOX_DISTANCE;
    private static final int THIRD_BOX = SECOND_BOX + BOX_DISTANCE;
    private static final int HEADING = 10;
    private static final int FIRST_ROW = 50;
    private static final int SECOND_ROW = FIRST_ROW + 62;
    private static final int HANGAR_HEADING = 28 + (2 * 62) + 10;
    private static final int HANGAR_ROW = HANGAR_HEADING + 40;

    private final CHQPanel headquarters = mock(CHQPanel.class);
    private final CPlayer player = mock(CPlayer.class);
    private final CArmy army = mock(CArmy.class);
    private final Vector<Unit> armyUnits = new Vector<>();
    private final Vector<CUnit> hangar = new Vector<>();
    private MekTableModel model;
    private UnitTable table;

    @BeforeEach
    void showArmyWithFourUnits() {
        IClient client = mock(IClient.class);
        when(client.getConfigParam("UNIT_AMOUNT")).thenReturn("10");
        when(headquarters.getClient()).thenReturn(client);
        when(headquarters.getPlayer()).thenReturn(player);
        when(army.getID()).thenReturn(7);
        when(army.getName()).thenReturn("First Lance");
        when(army.getUnits()).thenReturn(armyUnits);
        when(army.getAmountOfUnits()).thenAnswer(call -> armyUnits.size());
        Vector<CArmy> armies = new Vector<>();
        armies.add(army);
        when(player.getArmies()).thenReturn(armies);
        when(player.getHangar()).thenReturn(hangar);
        for (int i = 0; i < 4; i++) {
            armyUnits.add(mock(CUnit.class));
        }
        hangar.add(mock(CUnit.class));
        model = new MekTableModel(headquarters);
        table = new UnitTable(model);
        table.setSize(WIDTH_FOR_THREE, 600);
    }

    private CUnit unitAt(int x, int y) {
        Point point = new Point(x, y);
        return model.getMekAt(table.rowAtPoint(point), table.columnAtPoint(point));
    }

    private CArmy armyAt(int x, int y) {
        return model.getArmyAt(table.rowAtPoint(new Point(x, y)));
    }

    @Test
    void boxesBelongToTheirUnits() {
        assertSame(armyUnits.get(0), unitAt(FIRST_BOX, FIRST_ROW));
        assertSame(armyUnits.get(2), unitAt(THIRD_BOX, FIRST_ROW));
        assertSame(armyUnits.get(3), unitAt(FIRST_BOX, SECOND_ROW));
        assertSame(hangar.get(0), unitAt(FIRST_BOX, HANGAR_ROW));
    }

    @Test
    void headingBelongsToTheWholeArmy() {
        assertSame(army, armyAt(FIRST_BOX, HEADING));
        assertEquals(0, table.columnAtPoint(new Point(FIRST_BOX, HEADING)));
        assertNull(unitAt(FIRST_BOX, HEADING));
        assertNull(armyAt(FIRST_BOX, HANGAR_HEADING));
        assertEquals(0, table.columnAtPoint(new Point(FIRST_BOX, HANGAR_HEADING)));
    }

    @Test
    void spaceBelowTheUnitsBelongsToTheHangar() {
        Point point = new Point(FIRST_BOX, 590);

        assertNull(armyAt(point.x, point.y));
        assertEquals(0, table.columnAtPoint(point));
        assertTrue(table.rowAtPoint(point) >= model.getRowsForArmies());
    }

    @Test
    void spaceBesideTheUnitsBelongsToTheArmy() {
        table.setSize(WIDTH_FOR_THREE + 100, 600);

        assertSame(army, armyAt(WIDTH_FOR_THREE + 50, FIRST_ROW));
        assertEquals(0, table.columnAtPoint(new Point(WIDTH_FOR_THREE + 50, FIRST_ROW)));
    }

    @Test
    void wideWindowsShowMoreUnitsInARow() {
        assertEquals(3, model.getRowCount());

        table.setSize(WIDTH_FOR_THREE + BOX_DISTANCE, 600);

        assertEquals(2, model.getRowCount());
        assertEquals(5, table.getColumnCount());
    }

    @Test
    void playerLimitsTheUnitsInARow() {
        when(headquarters.getClient().getConfigParam("UNIT_AMOUNT")).thenReturn("2");

        assertEquals(3, model.getColumnCount());
    }

    @Test
    void nextPlaceOfAnArmyIsFree() {
        assertTrue(model.isFreePlace(1, 2));
        assertFalse(model.isFreePlace(1, 1));
        assertFalse(model.isFreePlace(1, 3));
        assertFalse(model.isFreePlace(2, 2), "The hangar");

        when(army.isPlayerLocked()).thenReturn(true);

        assertFalse(model.isFreePlace(1, 2), "A locked army");
    }

    @Test
    void headingHasTheTooltipOfTheArmy() {
        when(army.getSkillInfoForDisplay()).thenReturn("Skills");

        assertEquals("Skills", table.getToolTipText(new MouseEvent(table, MouseEvent.MOUSE_MOVED, 0, 0, FIRST_BOX,
              HEADING, 0, false)));
    }

    @Test
    void emptyHangarIsStillShown() {
        hangar.clear();

        assertEquals(1, model.getRowsForHangar());
        assertEquals("Hangar", model.getHeading(2));
    }

    @Test
    void headingHasNumberNameAndState() {
        assertEquals("Army 7: First Lance", model.getHeading(0));

        when(army.getName()).thenReturn(" ");
        when(army.isLocked()).thenReturn(true);

        assertEquals("Army 7 (in battle)", model.getHeading(0));
    }

    @Test
    void noteHasBattleValueAndLimits() {
        when(army.getBV()).thenReturn(4946);
        when(army.getTotalTonnage()).thenReturn(245.0);
        when(army.getLowerLimiter()).thenReturn(1);
        when(headquarters.getClient().getServerConfigs("AllowLimiters")).thenReturn("true");
        when(army.getUpperLimiter()).thenReturn(Army.NO_LIMIT);

        assertEquals(String.format("4 units   BV %,d   245 tons   limits 3 - no upper", 4946), model.getNote(0));
    }

    @Test
    void forSaleComesBeforeOtherStates() {
        CUnit unit = hangar.get(0);
        when(unit.getStatus()).thenReturn(Unit.STATUS_FOR_SALE);
        when(unit.hasVacantPilot()).thenReturn(true);

        assertSame(UnitState.FOR_SALE, UnitState.find(unit, headquarters, true));

        when(unit.getStatus()).thenReturn(Unit.STATUS_OK);

        assertSame(UnitState.NO_PILOT, UnitState.find(unit, headquarters, true));
    }

    @Test
    void hangarShowsUnitsThatAnArmyHasAlready() {
        when(player.getAmountOfTimesUnitExistsInArmies(anyInt())).thenReturn(1);

        assertSame(UnitState.IN_ARMY, UnitState.find(hangar.get(0), headquarters, true));
        assertSame(UnitState.READY, UnitState.find(hangar.get(0), headquarters, false));
    }

    @Test
    void playerCanChooseLargeBoxes() {
        when(headquarters.getClient().getConfigParam(Renderer.LARGE_BOXES_SETTING)).thenReturn("true");
        int smallHeight = table.getPreferredSize().height;

        UnitTable largeTable = new UnitTable(new MekTableModel(headquarters));
        largeTable.setSize(8 + (3 * (122 + 8)), 600);

        assertEquals(smallHeight + (3 * (112 - 54)), largeTable.getPreferredSize().height);
    }

    @ParameterizedTest
    @EnumSource(Condition.class)
    void stateAndGaugeShowTheDamage(Condition condition) {
        Entity entity = mock(Entity.class);
        CUnit unit = hangar.get(0);
        when(unit.getEntity()).thenReturn(entity);
        when(headquarters.isKeepingDamage()).thenReturn(true);
        try (MockedStatic<UnitAssessment> assessment = mockStatic(UnitAssessment.class)) {
            assessment.when(() -> UnitAssessment.isDamaged(entity)).thenReturn(true);
            assessment.when(() -> UnitAssessment.assess(entity))
                  .thenReturn(new DamagedUnit(UnitKind.MEK, 50, 0, false, true, condition));
            UnitState state = UnitState.find(unit, headquarters, true);
            int steps = DamageLevel.find(entity).getFullSteps();

            assertEquals(switch (condition) {
                case INTACT -> UnitState.ARMOR_DAMAGE;
                case DAMAGED -> UnitState.STRUCTURE_DAMAGE;
                case CRIPPLED -> UnitState.CRIPPLED;
                case DESTROYED -> UnitState.DESTROYED;
            }, state);
            assertEquals(3 - condition.ordinal(), steps);
        }
        assertEquals(DamageLevel.STEPS, DamageLevel.find(null).getFullSteps());
    }
}
