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
package mekwars.admin.dialog.serverConfigDialogs;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.awt.Component;
import java.awt.Container;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.TreeSet;
import javax.swing.JTextField;

import mekwars.common.campaign.clientutils.protocol.IClient;
import mekwars.common.campaign.pilot.skills.PilotAbility;
import org.junit.jupiter.api.Test;

/** Tests that the table has a field for every setting of the abilities. */
class PilotSkillChancesPanelTest {
    private static void collectFields(Container container, Map<String, JTextField> fields) {
        for (Component component : container.getComponents()) {
            if (component instanceof JTextField field) {
                fields.put(field.getName(), field);
            } else if (component instanceof Container child) {
                collectFields(child, fields);
            }
        }
    }

    private static Map<String, JTextField> createFields(String forSale) {
        IClient client = mock(IClient.class);
        when(client.getServerConfigs(anyString())).thenReturn(forSale);
        Map<String, JTextField> fields = new TreeMap<>();
        collectFields(new PilotSkillChancesPanel(client), fields);
        return fields;
    }

    @Test
    void everySettingHasAField() {
        Set<String> expected = new TreeSet<>();
        for (PilotAbility ability : PilotAbility.values()) {
            if (ability.hasFlatBattleValue()) {
                ability.getUnitTypes().forEach(type -> expected.add(ability.getChanceSetting(type)));
                expected.add(ability.getBattleValueSetting());
            }
        }

        assertEquals(expected, createFields("false").keySet());
    }

    @Test
    void toolTipSaysWhatTheNumberMeans() {
        String setting = "chanceforJJforMek";

        assertTrue(createFields("true").get(setting).getToolTipText().contains("pays for Jumping Jack"));
        assertTrue(createFields("false").get(setting).getToolTipText().contains("chance to gain Jumping Jack"));
    }
}
