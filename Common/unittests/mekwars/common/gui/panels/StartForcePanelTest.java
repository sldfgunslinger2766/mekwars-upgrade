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
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.awt.Component;
import java.awt.Container;
import java.util.ArrayList;
import java.util.List;
import java.util.Vector;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.stream.Stream;
import javax.swing.JList;
import javax.swing.JTable;

import megamek.common.units.BipedMek;
import megamek.common.units.Entity;
import mekwars.common.House;
import mekwars.common.campaign.CPlayer;
import mekwars.common.campaign.CUnit;
import mekwars.common.campaign.clientutils.protocol.IClient;
import mekwars.common.chaos.ChaosSetting;
import mekwars.common.chaos.StartForceState;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/** Tests what a player sees of the force for the start of the campaign. */
class StartForcePanelTest {
    private final IClient client = mock(IClient.class);
    private final CPlayer player = mock(CPlayer.class);
    private final Vector<CUnit> hangar = new Vector<>();
    private final AtomicInteger closings = new AtomicInteger();

    @BeforeEach
    void openTheChoice() {
        for (ChaosSetting setting : ChaosSetting.values()) {
            when(client.getServerConfigs(setting.getKey())).thenReturn(setting.getDefaultValue());
        }
        when(client.getServerConfigs("CampaignSystem")).thenReturn("ChaosCampaign");
        when(client.getServerConfigs("StartForceLeastInnerSphere")).thenReturn("0, 0, 1, 0");
        when(client.getPlayer()).thenReturn(player);
        when(player.getMyHouse()).thenReturn(mock(House.class));
        when(player.getHangar()).thenAnswer(call -> hangar);
        when(player.getStartForce()).thenReturn(StartForceState.open());
    }

    private void addUnit(int id, String chassis, double tons) {
        Entity entity = new BipedMek();
        entity.setChassis(chassis);
        entity.setModel("X");
        entity.setWeight(tons);
        CUnit unit = mock(CUnit.class);
        when(unit.getId()).thenReturn(id);
        when(unit.getEntity()).thenReturn(entity);
        hangar.add(unit);
    }

    private static <T extends Component> T find(Container parent, Class<T> type) {
        return Stream.of(parent.getComponents())
                     .map(child -> type.isInstance(child) ? type.cast(child)
                                         : ((child instanceof Container container) ? find(container, type) : null))
                     .filter(found -> found != null)
                     .findFirst()
                     .orElse(null);
    }

    private static List<String> getLimits(StartForcePanel panel) {
        JTable table = find(panel, JTable.class);
        List<String> texts = new ArrayList<>();
        for (int row = 0; row < table.getRowCount(); row++) {
            texts.add(table.getValueAt(row, 0) + ": " + table.getValueAt(row, 1));
        }
        return texts;
    }

    @Test
    void limitsFollowTheUnits() {
        StartForcePanel panel = new StartForcePanel(client, closings::incrementAndGet);
        assertEquals(List.of("Units: 0 of at most 12", "Units of other factions: 0 of at most 0",
              "Heavy units needed: 0 of at least 1"), getLimits(panel));

        addUnit(4, "Archer", 70);
        panel.update();

        assertEquals("Units: 1 of at most 12", getLimits(panel).getFirst());
        assertEquals("Heavy units needed: 1 of at least 1", getLimits(panel).getLast());
        assertEquals(1, find(panel, JList.class).getModel().getSize());
    }

    @Test
    void theWindowClosesAfterTheChoice() {
        StartForcePanel panel = new StartForcePanel(client, closings::incrementAndGet);
        panel.update();
        assertEquals(0, closings.get());

        when(player.getStartForce()).thenReturn(StartForceState.CLOSED);
        panel.update();

        assertEquals(1, closings.get());
    }
}
