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
import java.awt.Color;
import java.awt.Component;
import java.awt.FlowLayout;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.ResourceBundle;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.DefaultCellEditor;
import javax.swing.DefaultListCellRenderer;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JList;
import javax.swing.JPanel;
import javax.swing.JTable;
import javax.swing.JTextField;
import javax.swing.UIManager;
import javax.swing.table.AbstractTableModel;
import javax.swing.table.DefaultTableCellRenderer;

import mekwars.common.chaos.ChaosSetting;
import mekwars.common.chaos.ChaosValue.Kind;

/**
 * Shows settings that are lists as a table with one value in each cell. Each setting has one column, or two if its entries
 * have two parts. It is a {@link Box}, so that the dialog only finds the text fields and not the cells.
 */
class SettingTable extends Box {
    private static final ResourceBundle MESSAGES =
          ResourceBundle.getBundle("mekwars.admin.dialog.serverConfigDialogs.ChaosCampaignPanel");
    private static final String NOT_POSSIBLE = "-";
    private static final int NAME_WIDTH = 115;

    private final List<SettingList> settings = new ArrayList<>();
    private final List<Column> columns = new ArrayList<>();
    private final RowNames rowNames;
    private final Model model = new Model();
    private final JTable table = new JTable(model);
    /** Rows that the operator added and that are still empty. */
    private int shownRows;

    /** The entries of one setting, each of them with one or two parts. */
    private final class SettingList {
        private final ChaosSetting setting;
        private final int parts;
        private final List<String[]> entries = new ArrayList<>();
        private final SettingText text;
        private boolean isValid = true;

        SettingList(ChaosSetting setting, JTextField field) {
            this.setting = setting;
            boolean isSupport = setting == ChaosSetting.CONTRACT_SUPPORT_STEPS;
            this.parts = (isSupport || (setting.getValue().kind() == Kind.LEVELS)) ? 2 : 1;
            this.text = new SettingText(field, this::read);
        }

        private boolean hasTerms() {
            return setting.getValue().kind() == Kind.TERMS;
        }

        private void read(String value) {
            entries.clear();
            if (!value.isEmpty()) {
                for (String entry : value.split(",", -1)) {
                    entries.add(Arrays.copyOf(entry.strip().split(":", parts), parts));
                }
            }
            isValid = setting.getValue().isValid(value);
            shownRows = 0;
            model.fireTableDataChanged();
        }

        private String get(int row, int part) {
            String value = (row < entries.size()) ? entries.get(row)[part] : null;
            if (value == null) {
                value = "";
            }
            return (value.isEmpty() && hasTerms() && (part == 0)) ? NOT_POSSIBLE : value;
        }

        private void set(int row, int part, String value) {
            while (entries.size() <= row) {
                entries.add(new String[parts]);
            }
            entries.get(row)[part] = value;
            write();
        }

        private void write() {
            while (!entries.isEmpty() && join(entries.size() - 1).matches("[-:]?")) {
                entries.removeLast();
            }
            List<String> texts = new ArrayList<>();
            for (int row = 0; row < entries.size(); row++) {
                texts.add(join(row));
            }
            String value = String.join(", ", texts);
            isValid = setting.getValue().isValid(value);
            text.write(value);
        }

        private String join(int row) {
            String first = get(row, 0);
            boolean isSingle = (parts == 1) || NOT_POSSIBLE.equals(first);
            return isSingle ? first : (first + ":" + get(row, 1));
        }
    }

    /** Gives the rows their names. */
    @FunctionalInterface
    interface RowNames {
        /**
         * @param row  the row, from 0 on
         * @param rows the number of rows
         *
         * @return its name
         */
        String getName(int row, int rows);
    }

    /** A column with a part of a setting. */
    private record Column(SettingList list, int part, String title) {}

    /**
     * @param rowNames   gives the name of a row, which begin with 0
     * @param nameTitle  the title above these names
     * @param isResizable {@code true} if the operator can add and remove rows
     */
    SettingTable(RowNames rowNames, String nameTitle, boolean isResizable) {
        super(BoxLayout.PAGE_AXIS);
        this.rowNames = rowNames;
        model.nameTitle = nameTitle;
        table.putClientProperty("terminateEditOnFocusLost", Boolean.TRUE);
        table.setDefaultRenderer(Object.class, new CellRenderer());
        table.getTableHeader().setReorderingAllowed(false);
        table.setShowGrid(true);
        JPanel content = new JPanel(new BorderLayout());
        content.add(table.getTableHeader(), BorderLayout.NORTH);
        content.add(table, BorderLayout.CENTER);
        add(content);
        if (isResizable) {
            JPanel buttons = new JPanel(new FlowLayout(FlowLayout.LEADING, 4, 4));
            buttons.add(createButton("addRow", this::addRow));
            buttons.add(createButton("removeRow", this::removeRow));
            add(buttons);
        }
    }

    private static JButton createButton(String key, Runnable action) {
        JButton button = new JButton(MESSAGES.getString(key));
        button.addActionListener(event -> action.run());
        return button;
    }

    /**
     * Adds a setting to the table.
     *
     * @param setting the setting
     * @param field   the text field with its value
     */
    void addSetting(ChaosSetting setting, JTextField field) {
        SettingList list = new SettingList(setting, field);
        settings.add(list);
        for (int part = 0; part < list.parts; part++) {
            columns.add(new Column(list, part, MESSAGES.getString(setting.getKey() + ".column" + part)));
        }
        model.fireTableStructureChanged();
        table.getColumnModel().getColumn(0).setPreferredWidth(NAME_WIDTH);
        for (int index = 0; index < columns.size(); index++) {
            Column column = columns.get(index);
            // a word with a colon stands for a number behind it, which has its own column
            List<String> words = column.list().setting.getValue().choices().stream()
                                       .map(word -> word.replace(":", "")).filter(word -> !word.isEmpty()).toList();
            if (column.list().hasTerms() && (column.part() == 0)) {
                boolean isNumberPossible = column.list().setting.getValue().choices().contains("");
                table.getColumnModel().getColumn(index + 1).setCellEditor(createChoice(words, isNumberPossible));
            }
            table.getColumnModel().getColumn(index + 1).setPreferredWidth(Math.max(75, 8 * column.title().length()));
        }
    }

    private static DefaultCellEditor createChoice(List<String> words, boolean isNumberPossible) {
        JComboBox<String> choices = new JComboBox<>();
        choices.addItem(NOT_POSSIBLE);
        words.forEach(choices::addItem);
        choices.setEditable(isNumberPossible);
        choices.setRenderer(new DefaultListCellRenderer() {
            @Override
            public Component getListCellRendererComponent(JList<?> list, Object value, int index, boolean isSelected,
                  boolean hasFocus) {
                return super.getListCellRendererComponent(list, translate(String.valueOf(value)), index, isSelected,
                      hasFocus);
            }
        });
        return new DefaultCellEditor(choices);
    }

    private static String translate(String value) {
        String key = "term." + value;
        return MESSAGES.containsKey(key) ? MESSAGES.getString(key) : value;
    }

    private void addRow() {
        finishEditing();
        int longest = settings.stream().mapToInt(list -> list.setting.getValue().longest()).max().orElse(0);
        // levels have no limit of their own
        int limit = (longest == 0) ? 30 : longest;
        shownRows = Math.min(limit, model.getRowCount() + 1);
        model.fireTableDataChanged();
    }

    private void removeRow() {
        finishEditing();
        int last = model.getRowCount() - 1;
        if (last > 0) {
            for (SettingList list : settings) {
                if (list.entries.size() > last) {
                    list.entries.removeLast();
                    list.write();
                }
            }
            shownRows = last;
            model.fireTableDataChanged();
        }
    }

    private void finishEditing() {
        if (table.isEditing()) {
            table.getCellEditor().stopCellEditing();
        }
    }

    /** @return the table, for tests */
    JTable getTable() {
        return table;
    }

    /** Gives the table the entries of all settings. */
    private final class Model extends AbstractTableModel {
        private String nameTitle;

        @Override
        public int getRowCount() {
            int rows = Math.max(1, shownRows);
            for (SettingList list : settings) {
                rows = Math.max(rows, list.entries.size());
            }
            return rows;
        }

        @Override
        public int getColumnCount() {
            return columns.size() + 1;
        }

        @Override
        public String getColumnName(int column) {
            return (column == 0) ? nameTitle : columns.get(column - 1).title();
        }

        @Override
        public Object getValueAt(int row, int column) {
            return (column == 0) ? rowNames.getName(row, getRowCount())
                         : columns.get(column - 1).list().get(row, columns.get(column - 1).part());
        }

        @Override
        public boolean isCellEditable(int row, int column) {
            if (column == 0) {
                return false;
            }
            Column edited = columns.get(column - 1);
            int longest = edited.list().setting.getValue().longest();
            boolean isPercentOfNothing = edited.list().hasTerms() && (edited.part() == 1)
                                               && NOT_POSSIBLE.equals(edited.list().get(row, 0));
            return ((longest == 0) || (row < longest)) && !isPercentOfNothing;
        }

        @Override
        public void setValueAt(Object value, int row, int column) {
            Column edited = columns.get(column - 1);
            // commas and colons separate the entries in the setting
            String text = (value == null) ? "" : value.toString().replaceAll("[%,:\\s]", "");
            int rows = getRowCount();
            edited.list().set(row, edited.part(), text);
            shownRows = rows;
            fireTableDataChanged();
        }
    }

    /** Shows words in the language of the program, and marks a setting that is not possible. */
    private final class CellRenderer extends DefaultTableCellRenderer {
        @Override
        public Component getTableCellRendererComponent(JTable table, Object value, boolean isSelected, boolean hasFocus,
              int row, int column) {
            super.getTableCellRendererComponent(table, translate(String.valueOf(value)), isSelected, hasFocus, row,
                  column);
            setHorizontalAlignment((column == 0) ? LEADING : CENTER);
            boolean isWrong = (column > 0) && !columns.get(column - 1).list().isValid;
            Color error = UIManager.getColor("Component.error.focusedBorderColor");
            setForeground((isWrong && (error != null)) ? error
                                : (isSelected ? table.getSelectionForeground() : table.getForeground()));
            return this;
        }
    }
}
