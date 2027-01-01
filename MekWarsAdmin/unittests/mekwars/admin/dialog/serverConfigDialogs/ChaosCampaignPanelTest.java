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
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.awt.Component;
import java.awt.Container;
import java.util.ArrayList;
import java.util.List;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JSpinner;
import javax.swing.JTable;
import javax.swing.JTextField;

import mekwars.common.chaos.ChaosSetting;
import mekwars.common.chaos.ChaosSetting.Section;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

/** Tests that the controls and the fields with the settings always show the same. */
class ChaosCampaignPanelTest {
    private static <T extends Component> List<T> find(Container container, Class<T> type) {
        List<T> found = new ArrayList<>();
        for (Component component : container.getComponents()) {
            if (type.isInstance(component)) {
                found.add(type.cast(component));
            } else if (component instanceof Container inner) {
                found.addAll(find(inner, type));
            }
        }
        return found;
    }

    private static ChaosCampaignPanel createPanel(Section section) {
        ChaosCampaignPanel panel = new ChaosCampaignPanel(List.of(List.of(section)));
        for (ChaosSetting setting : ChaosSetting.values()) {
            for (JTextField field : find(panel, JTextField.class)) {
                if (setting.getKey().equals(field.getName())) {
                    field.setText(setting.getDefaultValue());
                }
            }
        }
        return panel;
    }

    private static JTextField getField(Container panel, ChaosSetting setting) {
        return find(panel, JTextField.class).stream().filter(field -> setting.getKey().equals(field.getName()))
                     .findFirst().orElseThrow();
    }

    @Test
    void numbersGoBothWays() {
        ChaosCampaignPanel panel = createPanel(Section.MERCENARY_CURRENCY);
        JSpinner startPoints = find(panel, JSpinner.class).getFirst();
        JTextField field = getField(panel, ChaosSetting.MERCENARY_START_SUPPORT_POINTS);

        startPoints.setValue(3100);
        assertEquals("3100", field.getText());

        field.setText("250");
        assertEquals(250, startPoints.getValue());
    }

    @Test
    void partsCanOnlyBeChosenForCustom() {
        ChaosCampaignPanel panel = new ChaosCampaignPanel(List.of(List.of(Section.GENERAL, Section.CUSTOM)));
        List<JComboBox> choices = find(panel, JComboBox.class);
        JComboBox<?> system = choices.getFirst();
        assertFalse(choices.getLast().isEnabled());

        system.setSelectedItem("Custom");
        assertTrue(choices.getLast().isEnabled());

        system.setSelectedItem("ChaosCampaign");
        assertFalse(choices.getLast().isEnabled());
        assertTrue(system.isEnabled());
    }

    @Test
    void aShareIsShownInPercent() {
        ChaosCampaignPanel panel = createPanel(Section.REPUTATION);
        JTextField field = getField(panel, ChaosSetting.REPUTATION_ESCAPE_SHARE);
        JSpinner share = find(panel, JSpinner.class).stream()
                               .filter(spinner -> spinner.getValue().equals(66.6666)).findFirst().orElseThrow();
        assertEquals("0.666666", field.getText());

        share.setValue(75.0);

        assertEquals("0.75", field.getText());
    }

    @ParameterizedTest
    @CsvSource(delimiter = '|', nullValues = "null", value = {
          // section, setting, row, column, entered value, entries from the changed row on
          "NAMED_PILOTS | NAMED_PILOT_GUNNERY_LEVELS | 3 | 1 | 2500 | 2500:88",
          "NAMED_PILOTS | NAMED_PILOT_GUNNERY_LEVELS | 3 | 2 | 90 | 2200:90",
          "CONTRACTS | CONTRACT_COMMAND_STEPS | 10 | 2 | House | House",
          "CONTRACTS | CONTRACT_SALVAGE_STEPS | 12 | 3 | 95 % | 95",
          "CONTRACTS | CONTRACT_SUPPORT_STEPS | 14 | 4 | Straight | Straight:100",
          "CONTRACTS | CONTRACT_SUPPORT_STEPS | 14 | 5 | 90 | Battle:90",
          "CONTRACTS | CONTRACT_TRANSPORT_STEPS | 10 | 6 | 120 | -, 120",
          "TRACK_COUNTS | CONTRACT_TRACKS_INVASION | 10 | 3 | 7 | 7",
          "TRACK_MONTHS | CONTRACT_MONTHS_SHORT_2 | 5 | 2 | 1-1-0 | 1-1-0",
          "TRACK_MONTHS | CONTRACT_MONTHS_LONG_1 | 5 | 4 | 1-0-0-0-0-0 | 1-0-0-0-0-0",
          "WARCHEST_RATES | CHAOS_OTHER_EXCHANGE_RATES | 2 | 2 | 25 | 25",
          "WARCHEST_FORCE | CHAOS_FREE_SUPPORT | 1 | 2 | 20 | 20, 36",
          "WARCHEST | CHAOS_TECHNOLOGY_MODIFIERS | 4 | 2 | 300 | 300" })
    void aCellChangesItsEntry(Section section, ChaosSetting setting, int row, int column, String entered, String end) {
        ChaosCampaignPanel panel = createPanel(section);
        JTable table = find(panel, JTable.class).getFirst();
        String[] before = setting.getDefaultValue().split(", ");

        table.setValueAt(entered, row, column);

        int kept = Math.min(row, before.length);
        String start = String.join(", ", List.of(before).subList(0, kept));
        assertEquals(start + ", " + end, getField(panel, setting).getText());
    }

    @Test
    void emptyingTheLastCellsShortensTheList() {
        ChaosCampaignPanel panel = createPanel(Section.NAMED_PILOTS);
        JTable table = find(panel, JTable.class).getFirst();

        table.setValueAt("", 3, 3);
        table.setValueAt("", 3, 4);

        assertEquals("100:4, 200:8, 700:28", getField(panel, ChaosSetting.NAMED_PILOT_PILOTING_LEVELS).getText());
    }

    @Test
    void rowsAreAddedAndRemoved() {
        ChaosCampaignPanel panel = createPanel(Section.WARCHEST_TRAINING);
        JTable table = find(panel, JTable.class).getFirst();
        List<JButton> buttons = find(panel, JButton.class).stream().filter(button -> button.getText() != null)
                                      .filter(button -> button.getText().contains("row")).toList();
        JTextField gunnery = getField(panel, ChaosSetting.CHAOS_GUNNERY_PRICES);

        assertEquals("Every step", table.getValueAt(0, 0));
        buttons.getFirst().doClick();
        assertEquals(2, table.getRowCount());
        assertEquals("200", gunnery.getText());
        assertEquals("1 to 0", table.getValueAt(0, 0));
        assertEquals("2 to 1 and worse", table.getValueAt(1, 0));
        table.setValueAt("80", 1, 1);
        assertEquals("200, 80", gunnery.getText());

        buttons.getLast().doClick();
        buttons.getLast().doClick();

        assertEquals(1, table.getRowCount());
        assertEquals("200", gunnery.getText());
    }

    @Test
    void cellsWithoutMeaningCannotBeChanged() {
        JTable ratings = find(createPanel(Section.WARCHEST), JTable.class).getFirst();
        JTable contracts = find(createPanel(Section.CONTRACTS), JTable.class).getFirst();

        assertFalse(ratings.isCellEditable(0, 0));
        assertFalse(ratings.isCellEditable(4, 1));
        assertFalse(contracts.isCellEditable(16, 5));
    }
}
