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

package mekwars.admin.dialog;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.CALLS_REAL_METHODS;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.lang.reflect.Field;
import java.util.List;
import java.util.Map;
import javax.swing.JCheckBox;
import javax.swing.JPanel;
import javax.swing.JRadioButton;
import javax.swing.JScrollPane;
import javax.swing.JTextArea;
import javax.swing.JTextField;

import mekwars.admin.dialog.serverConfigDialogs.CampaignMonthsPanel;
import mekwars.admin.dialog.serverConfigDialogs.ChaosCampaignPanel;
import mekwars.admin.dialog.serverConfigDialogs.PilotsPanel;
import mekwars.common.campaign.clientutils.protocol.IClient;
import mekwars.common.chaos.ChaosSetting;
import mekwars.common.chaos.RepairTimeSetting;
import mekwars.common.presets.RulePresetGroup;
import org.jdatepicker.JDatePicker;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/** Tests how the server settings are filled into the fields and which changes are sent to the server. */
class ServerConfigurationDialogTest {
    private final IClient client = mock(IClient.class);
    private final ServerConfigurationDialog dialog = mock(ServerConfigurationDialog.class, CALLS_REAL_METHODS);
    private final JPanel panel = new JPanel();

    @BeforeEach
    void setUp() throws ReflectiveOperationException {
        Field field = ServerConfigurationDialog.class.getDeclaredField("client");
        field.setAccessible(true);
        field.set(dialog, client);
    }

    private <T extends javax.swing.JComponent> T add(T component, String name, String value) {
        component.setName(name);
        when(client.getServerConfigs(name)).thenReturn(value);
        JPanel nested = new JPanel();
        nested.add(component);
        panel.add(nested);
        return component;
    }

    private static String change(String key, String value) {
        return "/c AdminChangeServerConfig#" + key + "#" + value + "#CONFIRM";
    }

    @Test
    void settingsAreShownAndNothingIsSentIfNothingChanged() {
        JTextField text = add(new JTextField(), "Text", "12");
        JCheckBox box = add(new JCheckBox(), "Box", "true");
        JRadioButton radio = add(new JRadioButton(), "Radio", "false");

        dialog.findAndPopulateTextAndCheckBoxes(panel);
        dialog.findAndSaveConfigs(panel);

        assertEquals("12", text.getText());
        assertEquals(true, box.isSelected());
        assertEquals(false, radio.isSelected());
        verify(client, never()).sendChat(anyString());
    }

    @Test
    void changedSettingsAreSent() {
        JTextField text = add(new JTextField(), "Text", "12");
        JCheckBox box = add(new JCheckBox(), "Box", "true");
        dialog.findAndPopulateTextAndCheckBoxes(panel);

        text.setText("13");
        box.setSelected(false);
        dialog.findAndSaveConfigs(panel);

        verify(client).sendChat(change("Text", "13"));
        verify(client).sendChat(change("Box", "false"));
        verify(client, times(2)).sendChat(anyString());
    }

    @Test
    void linesOfATextAreaAreSentWithDollarSigns() {
        JTextArea area = new JTextArea();
        area.setName("Lines");
        when(client.getServerConfigs("Lines")).thenReturn("a$b");
        panel.add(new JScrollPane(area));
        dialog.findAndPopulateTextAndCheckBoxes(panel);
        assertEquals("a\nb", area.getText());

        area.setText("a\nc");
        dialog.findAndSaveConfigs(panel);

        verify(client).sendChat(change("Lines", "a$c"));
    }

    @Test
    void fieldsOfAScrollingPanelAreShownAndSent() {
        JTextField text = new JTextField();
        text.setName("Text");
        when(client.getServerConfigs("Text")).thenReturn("12");
        JPanel table = new JPanel();
        table.add(text);
        panel.add(new JScrollPane(table));
        dialog.findAndPopulateTextAndCheckBoxes(panel);
        assertEquals("12", text.getText());

        text.setText("13");
        dialog.findAndSaveConfigs(panel);

        verify(client).sendChat(change("Text", "13"));
    }

    @Test
    void anUnchangedTextAreaIsNotSent() {
        JTextArea area = new JTextArea();
        area.setName("Lines");
        when(client.getServerConfigs("Lines")).thenReturn("a$b");
        panel.add(new JScrollPane(area));
        dialog.findAndPopulateTextAndCheckBoxes(panel);

        dialog.findAndSaveConfigs(panel);

        verify(client, never()).sendChat(anyString());
    }

    @Test
    void theTimeOfTheLastBackupIsNeverSent() {
        JTextField text = add(new JTextField(), "LastAutomatedBackup", "not a number");

        dialog.findAndPopulateTextAndCheckBoxes(panel);
        assertEquals("N/A", text.getText());
        dialog.findAndSaveConfigs(panel);

        verify(client, never()).sendChat(anyString());
    }

    @Test
    void datesAreSentInTheFormOfTheServer() {
        JDatePicker picker = add(new JDatePicker(), "Date", "2026-03-05");
        dialog.findAndPopulateTextAndCheckBoxes(panel);
        dialog.findAndSaveConfigs(panel);
        verify(client, never()).sendChat(anyString());

        picker.getModel().setDay(9);
        dialog.findAndSaveConfigs(panel);

        verify(client).sendChat(change("Date", "2026-03-09"));
    }

    @Test
    void valuesOfAPresetFillInTheFieldsAndAreSentLikeTypedOnes() {
        add(new JTextField(), "Text", "12");
        add(new JCheckBox(), "Box", "true");
        dialog.findAndPopulateTextAndCheckBoxes(panel);
        assertEquals("12", ServerConfigurationDialog.getFieldValue(panel, "Text"));
        assertEquals("true", ServerConfigurationDialog.getFieldValue(panel, "Box"));
        assertNull(ServerConfigurationDialog.getFieldValue(panel, "Other"));

        ServerConfigurationDialog.setFieldValues(panel, Map.of("Text", "13", "Box", "false", "Other", "1"));
        verify(client, never()).sendChat(anyString());
        dialog.findAndSaveConfigs(panel);

        verify(client).sendChat(change("Text", "13"));
        verify(client).sendChat(change("Box", "false"));
        verify(client, times(2)).sendChat(anyString());
    }

    @Test
    void everySettingOfThePresetsHasAFieldThatTakesItsDefault() {
        JPanel pages = new JPanel();
        pages.add(new CampaignMonthsPanel());
        pages.add(new ChaosCampaignPanel(List.of(List.of(ChaosSetting.Section.values()))));
        PilotsPanel pilots = new PilotsPanel(client);
        List<String> pilotSettings = List.of("AllowPersonalPilotQueues", "PlayersCanBuyPilotUpgrades");
        for (String setting : RulePresetGroup.CHAOS_CAMPAIGN.getSettings()) {
            JPanel page = pilotSettings.contains(setting) ? pilots : pages;
            assertNotNull(ServerConfigurationDialog.getFieldValue(page, setting), setting);
        }

        for (ChaosSetting setting : ChaosSetting.values()) {
            when(client.getServerConfigs(setting.getKey())).thenReturn(setting.getDefaultValue());
        }
        when(client.getServerConfigs("UseCampaignMonths")).thenReturn("false");
        when(client.getServerConfigs("AllowSittingOut")).thenReturn("false");
        when(client.getServerConfigs("BattlesPerMonth")).thenReturn("2");
        for (RepairTimeSetting setting : RepairTimeSetting.values()) {
            when(client.getServerConfigs(setting.getKey())).thenReturn(setting.getDefaultValue());
        }
        dialog.findAndPopulateTextAndCheckBoxes(pages);
        for (ChaosSetting setting : ChaosSetting.values()) {
            assertEquals(setting.getDefaultValue(), ServerConfigurationDialog.getFieldValue(pages, setting.getKey()));
        }
        assertEquals("2", ServerConfigurationDialog.getFieldValue(pages, "BattlesPerMonth"));
        for (RepairTimeSetting setting : RepairTimeSetting.values()) {
            assertEquals(setting.getDefaultValue(), ServerConfigurationDialog.getFieldValue(pages, setting.getKey()));
        }
        dialog.findAndSaveConfigs(pages);
        verify(client, never()).sendChat(anyString());

        ServerConfigurationDialog.setFieldValues(pages, Map.of("CampaignSystem", "ChaosCampaign"));
        dialog.findAndSaveConfigs(pages);

        verify(client).sendChat(change("CampaignSystem", "ChaosCampaign"));
        verify(client, times(1)).sendChat(anyString());
    }
}
