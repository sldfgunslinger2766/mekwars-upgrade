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
import java.awt.FlowLayout;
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
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;

import mekwars.common.VerticalLayout;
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
    }

    private static JPanel createSection(Section section) {
        JPanel panel = new JPanel(new SpringLayout());
        panel.setBorder(BorderFactory.createTitledBorder(MESSAGES.getString(section.name())));
        int rows = 0;
        for (ChaosSetting setting : ChaosSetting.values()) {
            if (setting.getSection() == section) {
                JComponent field = createField(setting);
                field.setName(setting.getKey());
                field.setToolTipText(MESSAGES.getString(setting.getKey() + ".toolTip"));
                JLabel label = new JLabel(MESSAGES.getString(setting.getKey() + ".label"));
                label.setLabelFor(field);
                label.setToolTipText(field.getToolTipText());
                panel.add(label);
                panel.add(field);
                rows++;
            }
        }
        SpringLayoutHelper.setupSpringGrid(panel, rows, 2);
        return panel;
    }

    private static JComponent createField(ChaosSetting setting) {
        Kind kind = setting.getValue().kind();
        if (kind == Kind.SWITCH) {
            return new JCheckBox();
        } else if (kind == Kind.CHOICE) {
            JComboBox<String> choices = new JComboBox<>(setting.getValue().choices().toArray(new String[0]));
            choices.setRenderer(new ChoiceRenderer());
            return choices;
        }
        int columns = switch (kind) {
            case NUMBERS, LEVELS -> 18;
            case TERMS -> 40;
            default -> 7;
        };
        JTextField field = new JTextField(columns);
        field.getDocument().addDocumentListener(new Check(field, setting));
        return field;
    }

    /** Marks a field while its text is not a possible value. */
    private record Check(JTextField field, ChaosSetting setting) implements DocumentListener {
        private void check() {
            boolean isValid = setting.getValue().isValid(field.getText().strip());
            // FlatLaf draws the field with a red outline
            field.putClientProperty("JComponent.outline", isValid ? null : "error");
        }

        @Override
        public void insertUpdate(DocumentEvent event) {
            check();
        }

        @Override
        public void removeUpdate(DocumentEvent event) {
            check();
        }

        @Override
        public void changedUpdate(DocumentEvent event) {
            check();
        }
    }

    /** Shows the name of a choice instead of the text that is saved. */
    private static final class ChoiceRenderer extends DefaultListCellRenderer {
        @Override
        public Component getListCellRendererComponent(JList<?> list, Object value, int index, boolean isSelected,
              boolean hasFocus) {
            String text = (value == null) ? "" : MESSAGES.getString("choice." + value);
            return super.getListCellRendererComponent(list, text, index, isSelected, hasFocus);
        }
    }
}
