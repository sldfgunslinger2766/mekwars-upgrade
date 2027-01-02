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

package mekwars.common.gui.panels;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.List;
import java.util.Vector;
import javax.swing.JMenu;
import javax.swing.JMenuItem;
import javax.swing.JPopupMenu;

import mekwars.common.Unit;
import mekwars.common.campaign.CPersonalPilotQueues.QueuedPilot;
import mekwars.common.campaign.CPlayer;
import mekwars.common.campaign.CUnit;
import mekwars.common.campaign.clientutils.protocol.IClient;
import mekwars.common.campaign.pilot.Pilot;
import mekwars.common.gui.panels.PersonnelPanel.PilotRow;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/** Tests which orders a player can give to pilots and crews, and what the server gets. */
class PilotMenuTest {
    private final IClient client = mock(IClient.class);
    private final CUnit empty = PersonnelPanelTest.createUnit(18, Unit.MEK, "Vacant");
    private final CUnit piloted = PersonnelPanelTest.createUnit(17, Unit.MEK, "Cara");
    private final CUnit vehicle = PersonnelPanelTest.createUnit(19, Unit.VEHICLE, "Dan");
    private final QueuedPilot first = new QueuedPilot(Unit.MEK, Unit.ASSAULT, new Pilot("Ada", 3, 4));
    private final QueuedPilot second = new QueuedPilot(Unit.MEK, Unit.ASSAULT, new Pilot("Ben", 3, 4));

    @BeforeEach
    void allowEverything() {
        CPlayer player = mock(CPlayer.class);
        when(client.getPlayer()).thenReturn(player);
        when(player.getHangar()).thenReturn(new Vector<>(List.of(piloted, empty, vehicle)));
        when(client.getServerConfigs(anyString())).thenReturn("");
        when(client.getServerConfigs("AllowPersonalPilotQueues")).thenReturn("true");
        when(client.getServerConfigs("PlayersCanBuyPilotUpgrades")).thenReturn("true");
    }

    @Test
    void waitingPilotCanTakeOverUnitsOfTheSameKind() {
        JPopupMenu menu = open(1);
        JMenu assign = (JMenu) menu.getComponent(0);
        assertEquals(2, assign.getItemCount());
        assertTrue(assign.getItem(0).getText().contains("no pilot"), assign.getItem(0).getText());
        assertTrue(assign.getItem(1).getText().contains("replaces Cara 4/5"), assign.getItem(1).getText());

        assign.getItem(0).doClick();
        verify(client).sendChat(IClient.CAMPAIGN_PREFIX + "c EXP#18#1");
        assertFalse(menu.getComponent(1).isEnabled(), "Only pilots in units can train");
    }

    @Test
    void pilotOfUnitCanReturnToTheQueueAndTrain() {
        JPopupMenu menu = open(2);
        ((JMenu) menu.getComponent(0)).getItem(0).doClick();
        verify(client).sendChat(IClient.CAMPAIGN_PREFIX + "c EXP#17#-1");
        assertTrue(menu.getComponent(1).isEnabled());
    }

    @Test
    void crewStaysWithItsUnitButCanTrain() {
        JPopupMenu menu = open(3);
        assertFalse(menu.getComponent(0).isEnabled());
        assertEquals("Train Crew...", ((JMenuItem) menu.getComponent(1)).getText());
        assertTrue(menu.getComponent(1).isEnabled());
    }

    @Test
    void serverCanForbidBoth() {
        when(client.getServerConfigs(anyString())).thenReturn("false");
        JPopupMenu menu = open(2);
        assertFalse(menu.getComponent(0).isEnabled());
        assertFalse(menu.getComponent(1).isEnabled());
    }

    /** The rows are the two waiting pilots, the pilot of the piloted unit and the crew of the vehicle. */
    private JPopupMenu open(int row) {
        List<PilotRow> rows = PersonnelPanel.createRows(List.of(first, second), List.of(piloted, empty, vehicle));
        return new PilotMenu(client, rows.get(row)).create();
    }
}
