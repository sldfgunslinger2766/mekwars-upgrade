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

package mekwars.common.gui.panels;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;
import java.util.StringTokenizer;

import megamek.common.units.BipedMek;
import megamek.common.units.Entity;
import mekwars.common.Unit;
import mekwars.common.campaign.CPersonalPilotQueues;
import mekwars.common.campaign.CUnit;
import mekwars.common.campaign.pilot.Pilot;
import mekwars.common.gui.panels.PersonnelPanel.Column;
import mekwars.common.gui.panels.PersonnelPanel.PilotTableModel;
import org.junit.jupiter.api.Test;

/** Tests the table of the pilots in the player's queue with messages as the server sends them. */
class PersonnelPanelTest {
    private static final String NO_PILOTS = "0$0$0$0$";
    private static final String LIGHT_MEK_PILOT = "Ada#120#3#4#2#15#Trait#-1#TN#Marksman*10#4#Dodge#-1#DM#7#0";
    private static final String HEAVY_AERO_PILOT = "Ben#0#4#5#1#8#Weapon Specialist#-1#WS#PPC#0#0";

    private final CPersonalPilotQueues queues = new CPersonalPilotQueues();
    private final PilotTableModel model = new PilotTableModel();

    @Test
    void showsAllPilotsWithSkillsAbilitiesAndExperience() {
        queues.fromString("1$" + LIGHT_MEK_PILOT + "$0$0$0$" + NO_PILOTS + "0$0$1$" + HEAVY_AERO_PILOT + "$0");
        model.setPilots(PersonnelPanel.createRows(queues.getAllPilots(), List.of()));

        assertEquals(2, model.getRowCount());
        assertEquals(List.of("Ada", "Unassigned", "Mek", Unit.LIGHT, 3, 4, "Marksman, Dodge", 120, 0), getRow(0));
        assertEquals(List.of("Ben", "Unassigned", "Aero", Unit.HEAVY, 4, 5, "Weapon Specialist PPC", 0, 0), getRow(1));
    }

    @Test
    void followsChangesOfTheQueue() {
        queues.addPilot(new StringTokenizer(Unit.PROTOMEK + "|" + Unit.MEDIUM + "|" + LIGHT_MEK_PILOT, "|"));
        model.setPilots(PersonnelPanel.createRows(queues.getAllPilots(), List.of()));
        assertEquals("ProtoMek", model.getValueAt(0, Column.UNIT_TYPE.ordinal()));

        queues.removePilot(new StringTokenizer(Unit.PROTOMEK + "|" + Unit.MEDIUM + "|0", "|"));
        model.setPilots(PersonnelPanel.createRows(queues.getAllPilots(), List.of()));
        assertEquals(0, model.getRowCount());
    }

    @Test
    void showsTheUnitsOfAssignedPilots() {
        CUnit piloted = createUnit(17, Unit.MEK, "Cara");
        CUnit vacant = createUnit(18, Unit.MEK, "Vacant");
        CUnit vehicle = createUnit(19, Unit.VEHICLE, "Dan");
        model.setPilots(PersonnelPanel.createRows(List.of(), List.of(piloted, vacant, vehicle)));

        assertEquals(2, model.getRowCount(), "A unit without a pilot has no row");
        assertEquals("Dan", model.getValueAt(1, Column.NAME.ordinal()));
        assertEquals(List.of("Cara", "Atlas AS7-D (#17)", "Mek", Unit.ASSAULT, 4, 5, "", 0, 0), getRow(0));
    }

    static CUnit createUnit(int id, int type, String pilotName) {
        Entity entity = new BipedMek();
        entity.setChassis("Atlas");
        entity.setModel("AS7-D");
        CUnit unit = new CUnit() {
            @Override
            public Entity getEntity() {
                return entity;
            }
        };
        unit.setId(id);
        unit.setType(type);
        unit.setWeightClass(Unit.ASSAULT);
        unit.setPilot(new Pilot(pilotName, 4, 5));
        return unit;
    }

    @Test
    void theCommandForHealingFindsThePilot() {
        queues.fromString("2$" + LIGHT_MEK_PILOT + "$" + LIGHT_MEK_PILOT + "$0$1$" + LIGHT_MEK_PILOT + "$0$" + NO_PILOTS
                                + NO_PILOTS);
        List<String> places = PersonnelPanel.createRows(queues.getAllPilots(), List.of(createUnit(17, Unit.MEK, "Cara")))
                                    .stream().map(PersonnelPanel.PilotRow::place).toList();

        assertEquals(List.of("barracks#0#0#0", "barracks#0#0#1", "barracks#0#2#0", "unit#17"), places);
    }

    @Test
    void columnsHaveTitles() {
        assertEquals("Name", model.getColumnName(Column.NAME.ordinal()));
        assertEquals("Experience", model.getColumnName(Column.EXPERIENCE.ordinal()));
    }

    private List<Object> getRow(int row) {
        return List.of(Column.values()).stream().map(column -> model.getValueAt(row, column.ordinal())).toList();
    }
}
