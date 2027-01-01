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

import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.Container;
import java.awt.FlowLayout;
import java.text.MessageFormat;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.ResourceBundle;
import javax.swing.BorderFactory;
import javax.swing.BoxLayout;
import javax.swing.DefaultListCellRenderer;
import javax.swing.JCheckBox;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JPanel;
import javax.swing.JTextField;
import javax.swing.SpringLayout;

import mekwars.common.Unit;
import mekwars.common.VerticalLayout;
import mekwars.common.chaos.CampaignSystem;
import mekwars.common.chaos.ChaosSetting;
import mekwars.common.chaos.ChaosSetting.Section;
import mekwars.common.chaos.ChaosValue.Kind;
import mekwars.common.util.SpringLayoutHelper;

/**
 * Shows settings of the Chaos Campaign. The controls are made from the list in {@link ChaosSetting}, so a new setting
 * appears here by itself.
 */
public class ChaosCampaignPanel extends JPanel {
    private static final ResourceBundle MESSAGES =
          ResourceBundle.getBundle("mekwars.admin.dialog.serverConfigDialogs.ChaosCampaignPanel");

    /**
     * Creates the page. The dialog fills in the settings by the names of the fields.
     *
     * @param columns the groups of settings in each column, from left to right
     */
    public ChaosCampaignPanel(List<List<Section>> columns) {
        super(new BorderLayout());
        add(new JLabel(MESSAGES.getString("inDevelopment")), BorderLayout.NORTH);
        // only panels: the dialog does not look for fields in other containers
        JPanel content = new JPanel();
        content.setLayout(new BoxLayout(content, BoxLayout.LINE_AXIS));
        for (List<Section> sections : columns) {
            JPanel column = new JPanel(new VerticalLayout());
            sections.forEach(section -> column.add(createSection(section)));
            column.setAlignmentY(TOP_ALIGNMENT);
            content.add(column);
        }
        JPanel corner = new JPanel(new FlowLayout(FlowLayout.LEADING));
        corner.add(content);
        add(corner, BorderLayout.CENTER);
        enableCustomChoices(content);
    }

    /** The choices for each part only count for {@link CampaignSystem#CUSTOM}, so they are gray with other systems. */
    private static void enableCustomChoices(JPanel content) {
        List<JComponent> settings = new ArrayList<>();
        findNamed(content, settings);
        List<JComponent> parts = new ArrayList<>();
        JComboBox<?> system = null;
        for (JComponent component : settings) {
            boolean isPart = Arrays.stream(ChaosSetting.values())
                                   .anyMatch(setting -> (setting.getSection() == Section.CUSTOM)
                                                              && setting.getKey().equals(component.getName()));
            if (isPart) {
                parts.add(component);
            } else if (ChaosSetting.CAMPAIGN_SYSTEM.getKey().equals(component.getName())) {
                system = (JComboBox<?>) component;
            }
        }
        if (system != null) {
            JComboBox<?> choice = system;
            Runnable update = () -> parts.forEach(
                  part -> part.setEnabled(CampaignSystem.CUSTOM.getKey().equals(choice.getSelectedItem())));
            choice.addActionListener(event -> update.run());
            update.run();
        }
    }

    private static void findNamed(Container container, List<JComponent> found) {
        for (Component component : container.getComponents()) {
            if ((component instanceof JComponent control) && (component.getName() != null)) {
                found.add(control);
            } else if (component instanceof JPanel panel) {
                findNamed(panel, found);
            }
        }
    }

    private static JPanel createSection(Section section) {
        JPanel panel = new JPanel(new BorderLayout());
        panel.setBorder(BorderFactory.createTitledBorder(MESSAGES.getString(section.name())));
        JPanel grid = new JPanel(new SpringLayout());
        SettingTable table = createTable(section);
        // the dialog reads and fills the settings here; the visible controls change these fields
        JPanel fields = new JPanel();
        fields.setVisible(false);
        int rows = 0;
        for (ChaosSetting setting : ChaosSetting.values()) {
            if (setting.getSection() == section) {
                Kind kind = setting.getValue().kind();
                if ((kind == Kind.NUMBERS) || (kind == Kind.LEVELS) || (kind == Kind.TERMS)
                          || (kind == Kind.MONTHS)) {
                    table.addSetting(setting, createHiddenField(setting, fields));
                } else {
                    addRow(grid, setting, createControl(setting, fields));
                    rows++;
                }
            }
        }
        SpringLayoutHelper.setupSpringGrid(grid, rows, 2);
        panel.add(grid, BorderLayout.NORTH);
        if (table != null) {
            panel.add(table, BorderLayout.CENTER);
        }
        panel.add(fields, BorderLayout.SOUTH);
        return panel;
    }

    private static void addRow(JPanel grid, ChaosSetting setting, JComponent control) {
        control.setToolTipText(MESSAGES.getString(setting.getKey() + ".toolTip"));
        JLabel label = new JLabel(MESSAGES.getString(setting.getKey() + ".label"));
        label.setLabelFor(control);
        label.setToolTipText(control.getToolTipText());
        grid.add(label);
        grid.add(control);
    }

    private static JTextField createHiddenField(ChaosSetting setting, JPanel fields) {
        JTextField field = new JTextField();
        field.setName(setting.getKey());
        fields.add(field);
        return field;
    }

    private static JComponent createControl(ChaosSetting setting, JPanel fields) {
        Kind kind = setting.getValue().kind();
        if (kind == Kind.SWITCH) {
            JCheckBox checkBox = new JCheckBox();
            checkBox.setName(setting.getKey());
            return checkBox;
        } else if (kind == Kind.CHOICE) {
            JComboBox<String> choices = new JComboBox<>(setting.getValue().choices().toArray(new String[0]));
            choices.setRenderer(new ChoiceRenderer(setting.getKey()));
            choices.setName(setting.getKey());
            return choices;
        }
        return new SettingSpinner(setting, createHiddenField(setting, fields),
              MESSAGES.getString(setting.getKey() + ".unit"));
    }

    /** The price of the last row also counts for all worse skills. */
    private static String getSkillStep(int row, int rows) {
        if (rows == 1) {
            return MESSAGES.getString("everyStep");
        }
        String key = (row == (rows - 1)) ? "lastSkillStep" : "skillStep";
        return MessageFormat.format(MESSAGES.getString(key), row + 1, row);
    }

    /** @return the table for the lists of a section, or {@code null} if it has none */
    private static SettingTable createTable(Section section) {
        return switch (section) {
            case START_FORCE, START_FORCE_UNIT -> new SettingTable(
                  (row, rows) -> MESSAGES.getString((row == 0) ? "innerSphere" : "clan"), MESSAGES.getString("side"), false);
            case START_FORCE_WEIGHT -> new SettingTable((row, rows) -> Unit.getWeightClassDesc(row),
                  MESSAGES.getString("weightClass"), false);
            case START_FORCE_TYPE -> new SettingTable((row, rows) -> Unit.getTypeClassDesc(row),
                  MESSAGES.getString("unitType"), false);
            case WARCHEST -> new SettingTable((row, rows) -> "FDCBA".substring(row, row + 1), MESSAGES.getString("rating"), false);
            case WARCHEST_RATES, WARCHEST_FORCE -> new SettingTable(
                  (row, rows) -> MESSAGES.getString("choice." + ChaosSetting.CHAOS_FORCE_SIZE.getValue().choices().get(row)),
                  MESSAGES.getString("forceSize"), false);
            case WARCHEST_TRAINING, MERCENARY_TRAINING -> new SettingTable(
                  ChaosCampaignPanel::getSkillStep,
                  MESSAGES.getString("skill"), true);
            case WARCHEST_PRICES, MERCENARY_PRICES -> new SettingTable(
                  (row, rows) -> MESSAGES.getString((row == 0) ? "gunnery" : "piloting"),
                  MESSAGES.getString("newPersonnel"), false);
            case NAMED_PILOTS -> new SettingTable((row, rows) -> Integer.toString(row + 1), MESSAGES.getString("improvement"), true);
            case CONTRACTS -> new SettingTable((row, rows) -> Integer.toString(row + 1), MESSAGES.getString("step"), true);
            case TRACK_COUNTS -> new SettingTable((row, rows) -> Integer.toString(row + 2), MESSAGES.getString("twoDice"), false);
            case TRACK_MONTHS -> new SettingTable((row, rows) -> Integer.toString(row + 1), MESSAGES.getString("oneDie"), false);
            default -> null;
        };
    }

    /** Shows the name of a choice instead of the text that is saved. */
    private static final class ChoiceRenderer extends DefaultListCellRenderer {
        private final String setting;

        ChoiceRenderer(String setting) {
            this.setting = setting;
        }

        @Override
        public Component getListCellRendererComponent(JList<?> list, Object value, int index, boolean isSelected,
              boolean hasFocus) {
            // a setting can describe its choices in its own words
            String ownKey = "choice." + setting + "." + value;
            String key = MESSAGES.containsKey(ownKey) ? ownKey : ("choice." + value);
            String text = (value == null) ? "" : MESSAGES.getString(key);
            return super.getListCellRendererComponent(list, text, index, isSelected, hasFocus);
        }
    }
}
