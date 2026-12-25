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

package mekwars.server.tools;

import java.awt.BorderLayout;
import java.awt.Font;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.io.File;
import java.nio.file.Files;
import java.nio.file.InvalidPathException;
import java.nio.file.Path;
import java.util.List;
import java.util.concurrent.ExecutionException;
import java.util.stream.Collectors;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JFileChooser;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JScrollPane;
import javax.swing.JSpinner;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.SpinnerNumberModel;
import javax.swing.SwingWorker;
import javax.swing.WindowConstants;

import megamek.logging.MMLogger;

/**
 * The window of the faction generator. It asks for the year, the kind of factions, the map and the files, and shows the result.
 */
class FactionGeneratorFrame extends JFrame {
    private static final MMLogger LOGGER = MMLogger.create(FactionGeneratorFrame.class);

    private static final int DEFAULT_YEAR = 3025;
    private static final int FIRST_YEAR = 2005;
    private static final int LAST_YEAR = 3300;

    private final JSpinner yearSpinner =
          new JSpinner(new SpinnerNumberModel(DEFAULT_YEAR, FIRST_YEAR, LAST_YEAR, 1));
    private final JComboBox<String> selectionBox = createSelectionBox();
    private final JCheckBox mapCheckBox = new JCheckBox(FactionGeneratorMessages.get("window.map"), true);
    private final JCheckBox hiddenCheckBox = new JCheckBox(FactionGeneratorMessages.get("window.hidden"), false);
    private final JTextField dataField = new JTextField(FactionGeneratorMain.DEFAULT_DATA.toString(), 40);
    private final JTextField outputField = new JTextField(FactionGeneratorMain.DEFAULT_OUTPUT.toString(), 40);
    private final JButton generateButton = new JButton(FactionGeneratorMessages.get("window.generate"));
    private final JTextArea reportArea = new JTextArea(22, 80);

    FactionGeneratorFrame() {
        super(FactionGeneratorMessages.get("window.title"));
        setDefaultCloseOperation(WindowConstants.EXIT_ON_CLOSE);

        // a year without a thousands separator
        yearSpinner.setEditor(new JSpinner.NumberEditor(yearSpinner, "0"));
        hiddenCheckBox.setToolTipText(FactionGeneratorMessages.get("window.hidden.tooltip"));
        selectionBox.addActionListener(event -> updateHiddenCheckBox());
        mapCheckBox.addActionListener(event -> updateHiddenCheckBox());
        updateHiddenCheckBox();
        mapCheckBox.setToolTipText(FactionGeneratorMessages.get("window.map.tooltip"));
        generateButton.addActionListener(event -> generate());
        reportArea.setEditable(false);
        reportArea.setLineWrap(true);
        reportArea.setWrapStyleWord(true);
        reportArea.setFont(new Font(Font.MONOSPACED, Font.PLAIN, reportArea.getFont().getSize()));

        JPanel form = new JPanel(new GridBagLayout());
        addRow(form, 0, "window.year", yearSpinner, null);
        addRow(form, 1, "window.factions", selectionBox, null);
        addRow(form, 2, null, mapCheckBox, null);
        addRow(form, 3, null, hiddenCheckBox, null);
        addRow(form, 4, "window.data", dataField, createBrowseButton(dataField, JFileChooser.DIRECTORIES_ONLY));
        addRow(form, 5, "window.output", outputField, createBrowseButton(outputField, JFileChooser.FILES_ONLY));
        addRow(form, 6, null, generateButton, null);

        JPanel content = new JPanel(new BorderLayout(8, 8));
        content.setBorder(BorderFactory.createEmptyBorder(8, 8, 8, 8));
        content.add(form, BorderLayout.NORTH);
        content.add(new JScrollPane(reportArea), BorderLayout.CENTER);
        setContentPane(content);
        getRootPane().setDefaultButton(generateButton);
        pack();
        setLocationRelativeTo(null);
    }

    private static void addRow(JPanel form, int row, String labelKey, JComponent component, JButton button) {
        GridBagConstraints constraints = new GridBagConstraints();
        constraints.gridy = row;
        constraints.anchor = GridBagConstraints.LINE_START;
        constraints.insets = new Insets(3, 3, 3, 3);
        if (labelKey != null) {
            JLabel label = new JLabel(FactionGeneratorMessages.get(labelKey));
            label.setLabelFor(component);
            constraints.gridx = 0;
            form.add(label, constraints);
        }
        constraints.gridx = 1;
        constraints.weightx = 1;
        if (component instanceof JTextField) {
            constraints.fill = GridBagConstraints.HORIZONTAL;
        }
        form.add(component, constraints);
        if (button != null) {
            constraints.gridx = 2;
            constraints.weightx = 0;
            form.add(button, constraints);
        }
    }

    private JButton createBrowseButton(JTextField field, int selectionMode) {
        JButton button = new JButton(FactionGeneratorMessages.get("window.browse"));
        button.addActionListener(event -> {
            JFileChooser chooser = new JFileChooser();
            chooser.setFileSelectionMode(selectionMode);
            chooser.setSelectedFile(new File(field.getText()).getAbsoluteFile());
            if (chooser.showDialog(this, FactionGeneratorMessages.get("window.select"))
                  == JFileChooser.APPROVE_OPTION) {
                field.setText(chooser.getSelectedFile().getPath());
            }
        });
        return button;
    }

    /**
     * @return a list to choose the factions from
     *
     * @see #getSelection(JComboBox)
     */
    static JComboBox<String> createSelectionBox() {
        JComboBox<String> box = new JComboBox<>(new String[] {
              FactionGeneratorMessages.get("window.factions.mul"),
              FactionGeneratorMessages.get("window.factions.all") });
        box.setToolTipText(FactionGeneratorMessages.get("window.factions.tooltip"));
        return box;
    }

    /**
     * @param box a list from {@link #createSelectionBox()}
     *
     * @return the choice of the user
     */
    static FactionSelection getSelection(JComboBox<String> box) {
        return (box.getSelectedIndex() == 1) ? FactionSelection.ALL : FactionSelection.MASTER_UNIT_LIST;
    }

    /** Worlds without an owner exist only if the map is limited to the worlds of its factions. */
    private void updateHiddenCheckBox() {
        hiddenCheckBox.setEnabled(mapCheckBox.isSelected() && getSelection(selectionBox).hasOnlyOwnWorlds());
    }

    private void generate() {
        FactionGeneratorMain.MapSettings map = mapCheckBox.isSelected()
              ? new FactionGeneratorMain.MapSettings(FactionGeneratorMain.DEFAULT_MAX_DISTANCE, 1, null,
                    hiddenCheckBox.isEnabled() && hiddenCheckBox.isSelected())
              : null;
        FactionGeneratorMain.Options options;
        try {
            options = new FactionGeneratorMain.Options((Integer) yearSpinner.getValue(), getSelection(selectionBox),
                  Path.of(dataField.getText().trim()), Path.of(outputField.getText().trim()), true, map);
        } catch (InvalidPathException exception) {
            showError(FactionGeneratorMessages.get("error.path", exception.getInput()));
            return;
        }
        if (Files.isDirectory(options.output())) {
            showError(FactionGeneratorMessages.get("error.path", options.output()));
            return;
        }
        if (!options.existingFiles().isEmpty() && !confirmReplacing(options.existingFiles())) {
            return;
        }

        generateButton.setEnabled(false);
        reportArea.setText(FactionGeneratorMessages.get("window.working"));
        new SwingWorker<String, Void>() {
            @Override
            protected String doInBackground() throws Exception {
                return FactionGeneratorMain.generate(options);
            }

            @Override
            protected void done() {
                generateButton.setEnabled(true);
                try {
                    reportArea.setText(get());
                    reportArea.setCaretPosition(reportArea.getDocument().getLength());
                } catch (ExecutionException exception) {
                    reportArea.setText("");
                    LOGGER.error(exception, "Could not generate the factions");
                    showError(FactionGeneratorMessages.get("error.failed", exception.getCause().getMessage()));
                } catch (InterruptedException exception) {
                    Thread.currentThread().interrupt();
                }
            }
        }.execute();
    }

    private boolean confirmReplacing(List<Path> files) {
        int answer = JOptionPane.showConfirmDialog(this,
              FactionGeneratorMessages.get("window.replace", files.stream().map(Path::toString).collect(Collectors.joining("\n"))), getTitle(),
              JOptionPane.OK_CANCEL_OPTION, JOptionPane.WARNING_MESSAGE);
        return answer == JOptionPane.OK_OPTION;
    }

    private void showError(String message) {
        JOptionPane.showMessageDialog(this, message, getTitle(), JOptionPane.ERROR_MESSAGE);
    }
}
