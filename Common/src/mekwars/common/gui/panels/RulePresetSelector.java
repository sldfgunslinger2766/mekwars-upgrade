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

import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.Desktop;
import java.awt.Dimension;
import java.io.IOException;
import java.text.MessageFormat;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.ResourceBundle;
import java.util.function.Consumer;
import java.util.function.UnaryOperator;
import javax.swing.DefaultListCellRenderer;
import javax.swing.DefaultListModel;
import javax.swing.JButton;
import javax.swing.JComboBox;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JTable;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.ListSelectionModel;
import javax.swing.table.DefaultTableModel;

import megamek.logging.MMLogger;
import mekwars.common.presets.RulePreset;
import mekwars.common.presets.RulePresetFolder;
import mekwars.common.presets.RulePresetFolder.Entry;
import mekwars.common.presets.RulePresetGroup;

/**
 * Lists the saved {@link RulePreset}s of a folder, and loads, saves and deletes them.
 *
 * <p>The panel does not know where it is shown, and no window, server or command: it asks one function for the present
 * values and hands the values of a loaded preset to another one. So it fits into any window.</p>
 */
public class RulePresetSelector extends JPanel {
    private static final MMLogger LOGGER = MMLogger.create(RulePresetSelector.class);
    private static final ResourceBundle MESSAGES =
          ResourceBundle.getBundle("mekwars.common.gui.panels.RulePresetSelector");

    private final RulePresetFolder folder;
    private final RulePresetGroup group;
    private final transient UnaryOperator<String> presentValues;
    private final transient Consumer<Map<String, String>> receiver;

    private final DefaultListModel<Entry> entries = new DefaultListModel<>();
    private final JList<Entry> list = new JList<>(entries);
    /** The part that is loaded; the empty text stands for everything. */
    private final JComboBox<String> part = new JComboBox<>();
    private final JTextArea details = new JTextArea(8, 40);
    private final JButton loadButton = createButton("load", this::load);
    private final JButton deleteButton = createButton("delete", this::delete);

    /**
     * One setting that a preset would change.
     *
     * @param setting  the name of the setting
     * @param oldValue the present value
     * @param newValue the value of the preset
     */
    public record Change(String setting, String oldValue, String newValue) {}

    /**
     * Creates the panel and reads the folder.
     *
     * @param folder        where the presets are
     * @param group         the settings that are saved and loaded
     * @param presentValues gives the present value of a setting, or {@code null} if it does not exist here
     * @param receiver      takes over the values that change when a preset is loaded
     */
    public RulePresetSelector(RulePresetFolder folder, RulePresetGroup group, UnaryOperator<String> presentValues,
          Consumer<Map<String, String>> receiver) {
        super(new BorderLayout(8, 8));
        this.folder = folder;
        this.group = group;
        this.presentValues = presentValues;
        this.receiver = receiver;

        list.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        list.setCellRenderer(new EntryRenderer());
        list.addListSelectionListener(event -> showSelected());
        details.setEditable(false);
        details.setLineWrap(true);
        details.setWrapStyleWord(true);

        JScrollPane listPane = new JScrollPane(list);
        listPane.setPreferredSize(new Dimension(220, 200));
        JPanel buttons = new JPanel();
        part.addItem("");
        group.getParts().forEach(part::addItem);
        part.setRenderer(new PartRenderer());
        part.setToolTipText(MESSAGES.getString("part.toolTip"));
        buttons.add(part);
        buttons.add(loadButton);
        buttons.add(createButton("saveAs", this::saveAs));
        buttons.add(deleteButton);
        buttons.add(createButton("refresh", this::refresh));
        buttons.add(createButton("openFolder", this::openFolder));

        add(new JLabel(MESSAGES.getString("introduction")), BorderLayout.NORTH);
        add(listPane, BorderLayout.WEST);
        add(new JScrollPane(details), BorderLayout.CENTER);
        add(buttons, BorderLayout.SOUTH);
        refresh();
    }

    private static JButton createButton(String key, Runnable action) {
        JButton button = new JButton(MESSAGES.getString(key));
        button.setToolTipText(MESSAGES.getString(key + ".toolTip"));
        button.addActionListener(event -> action.run());
        return button;
    }

    /** Reads the folder again. */
    public final void refresh() {
        entries.clear();
        try {
            folder.list(group).forEach(entries::addElement);
        } catch (IOException ex) {
            showError("folderUnreadable", ex);
        }
        showSelected();
    }

    /**
     * Selects a preset in the list.
     *
     * @param name the name that the list shows
     */
    public void select(String name) {
        for (int index = 0; index < entries.size(); index++) {
            if (entries.get(index).getName().equals(name)) {
                list.setSelectedIndex(index);
            }
        }
    }

    /**
     * Chooses what is loaded.
     *
     * @param name the name of a part, or an empty text for everything
     */
    public void selectPart(String name) {
        part.setSelectedItem(name);
    }

    private void showSelected() {
        Entry entry = list.getSelectedValue();
        loadButton.setEnabled((entry != null) && entry.isReadable());
        deleteButton.setEnabled(entry != null);
        details.setText((entry == null) ? MESSAGES.getString(entries.isEmpty() ? "empty" : "nothingSelected")
                              : describe(entry));
        details.setCaretPosition(0);
    }

    /** Describes a file with everything in it that will not be loaded. */
    String describe(Entry entry) {
        List<String> lines = new ArrayList<>();
        if (entry.isReadable()) {
            RulePreset preset = entry.content().preset();
            if (!preset.description().isBlank()) {
                lines.add(preset.description());
                lines.add("");
            }
            preset.values().forEach((setting, value) -> lines.add(setting + ": " + value));
            addNames(lines, "ignored", entry.content().ignored());
            addNames(lines, "missing", preset.getMissingSettings());
            addNames(lines, "notHere", preset.values().keySet().stream()
                                             .filter(setting -> presentValues.apply(setting) == null).toList());
        } else {
            lines.add(entry.problem());
        }
        lines.add("");
        lines.add(MessageFormat.format(MESSAGES.getString("file"), entry.file().getFileName().toString()));
        return String.join("\n", lines);
    }

    private static void addNames(List<String> lines, String key, List<String> settings) {
        if (!settings.isEmpty()) {
            lines.add("");
            lines.add(MessageFormat.format(MESSAGES.getString(key), String.join(", ", settings)));
        }
    }

    /**
     * Compares a preset with the present values. Settings that do not exist here, and those of other
     * parts than the chosen one, are left out.
     *
     * @param preset the preset
     *
     * @return the settings that would change
     */
    List<Change> getChanges(RulePreset preset) {
        String chosenPart = String.valueOf(part.getSelectedItem());
        List<Change> changes = new ArrayList<>();
        preset.values().forEach((setting, newValue) -> {
            String oldValue = presentValues.apply(setting);
            boolean isChosen = chosenPart.isEmpty() || group.getPart(setting).filter(chosenPart::equals).isPresent();
            if (isChosen && (oldValue != null) && !oldValue.equals(newValue)) {
                changes.add(new Change(setting, oldValue, newValue));
            }
        });
        return changes;
    }

    void load() {
        Entry entry = list.getSelectedValue();
        if ((entry == null) || !entry.isReadable()) {
            return;
        }
        List<Change> changes = getChanges(entry.content().preset());
        if (changes.isEmpty()) {
            showMessage(MESSAGES.getString("noChanges"));
        } else if (confirmChanges(entry.getName(), changes)) {
            Map<String, String> values = new LinkedHashMap<>();
            changes.forEach(change -> values.put(change.setting(), change.newValue()));
            receiver.accept(values);
        }
    }

    void saveAs() {
        Map<String, String> values = new LinkedHashMap<>();
        List<String> unusable = new ArrayList<>();
        for (String setting : group.getSettings()) {
            String value = presentValues.apply(setting);
            if (group.isValid(setting, value)) {
                values.put(setting, value);
            } else {
                unusable.add(setting);
            }
        }
        if (!unusable.isEmpty()) {
            showMessage(MessageFormat.format(MESSAGES.getString("unusable"), String.join(", ", unusable)));
            return;
        }
        Entry selected = list.getSelectedValue();
        RulePreset suggestion = ((selected != null) && selected.isReadable()) ? selected.content().preset() : null;
        String name = (suggestion == null) ? "" : suggestion.name();
        String description = (suggestion == null) ? "" : suggestion.description();
        RulePreset preset = askForName(new RulePreset(name, description, group, values));
        if (preset == null) {
            return;
        }
        try {
            if (!folder.exists(preset.name())
                      || confirm(MessageFormat.format(MESSAGES.getString("confirmReplace"), preset.name()))) {
                folder.save(preset);
                refresh();
                select(preset.name());
            }
        } catch (IOException ex) {
            showError("notSaved", ex);
        }
    }

    void delete() {
        Entry entry = list.getSelectedValue();
        if ((entry == null)
                  || !confirm(MessageFormat.format(MESSAGES.getString("confirmDelete"), entry.getName()))) {
            return;
        }
        try {
            folder.delete(entry);
        } catch (IOException ex) {
            showError("notDeleted", ex);
        }
        refresh();
    }

    private void openFolder() {
        try {
            Desktop.getDesktop().open(folder.open().toFile());
        } catch (IOException | UnsupportedOperationException ex) {
            showError("folderNotOpened", ex);
        }
    }

    /**
     * Asks for the name and description of a preset.
     *
     * @param preset the values to save, with a suggestion for the name and description
     *
     * @return the preset with the answers, or {@code null} if the operator does not want to save
     */
    RulePreset askForName(RulePreset preset) {
        JTextField name = new JTextField(preset.name(), 30);
        JTextArea description = new JTextArea(preset.description(), 4, 30);
        description.setLineWrap(true);
        description.setWrapStyleWord(true);
        Object[] content = { MESSAGES.getString("name"), name, MESSAGES.getString("description"),
                             new JScrollPane(description) };
        int answer = JOptionPane.showConfirmDialog(this, content, MESSAGES.getString("saveAs"),
              JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE);
        return (answer == JOptionPane.OK_OPTION)
                     ? new RulePreset(name.getText().strip(), description.getText().strip(), group, preset.values())
                     : null;
    }

    /** Shows what a preset changes, and asks whether to load it. */
    boolean confirmChanges(String name, List<Change> changes) {
        Object[] titles = { MESSAGES.getString("setting"), MESSAGES.getString("oldValue"),
                            MESSAGES.getString("newValue") };
        DefaultTableModel model = new DefaultTableModel(titles, 0) {
            @Override
            public boolean isCellEditable(int row, int column) {
                return false;
            }
        };
        changes.forEach(change -> model.addRow(
              new Object[] { change.setting(), change.oldValue(), change.newValue() }));
        JScrollPane table = new JScrollPane(new JTable(model));
        table.setPreferredSize(new Dimension(480, 200));
        Object[] content = { MessageFormat.format(MESSAGES.getString("confirmLoad"), name), table };
        return JOptionPane.showConfirmDialog(this, content, MESSAGES.getString("load"),
              JOptionPane.OK_CANCEL_OPTION, JOptionPane.PLAIN_MESSAGE) == JOptionPane.OK_OPTION;
    }

    /** Asks a question with yes or no. */
    boolean confirm(String question) {
        return JOptionPane.showConfirmDialog(this, question, MESSAGES.getString("title"), JOptionPane.YES_NO_OPTION)
                     == JOptionPane.YES_OPTION;
    }

    /** Shows a message. */
    void showMessage(String message) {
        JOptionPane.showMessageDialog(this, message, MESSAGES.getString("title"), JOptionPane.INFORMATION_MESSAGE);
    }

    private void showError(String key, Exception ex) {
        LOGGER.warn(ex, "Rule presets: {}", key);
        showMessage(MessageFormat.format(MESSAGES.getString(key), ex.getMessage()));
    }

    /** Shows the parts in the language of the program. */
    private static final class PartRenderer extends DefaultListCellRenderer {
        @Override
        public Component getListCellRendererComponent(JList<?> list, Object value, int index, boolean isSelected,
              boolean hasFocus) {
            return super.getListCellRendererComponent(list, MESSAGES.getString("part." + value), index, isSelected,
                  hasFocus);
        }
    }

    /** Shows the name of a preset, and marks files that cannot be read. */
    private static final class EntryRenderer extends DefaultListCellRenderer {
        @Override
        public Component getListCellRendererComponent(JList<?> list, Object value, int index, boolean isSelected,
              boolean hasFocus) {
            Entry entry = (Entry) value;
            // the name comes from a file, and must not be read as HTML
            putClientProperty("html.disable", Boolean.TRUE);
            String text = entry.isReadable() ? entry.getName()
                                : MessageFormat.format(MESSAGES.getString("unreadable"), entry.getName());
            return super.getListCellRendererComponent(list, text, index, isSelected, hasFocus);
        }
    }
}
