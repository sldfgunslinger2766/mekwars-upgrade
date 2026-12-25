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
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.Insets;
import java.nio.file.InvalidPathException;
import java.nio.file.Path;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ExecutionException;
import java.util.stream.IntStream;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JComboBox;
import javax.swing.JComponent;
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
import mekwars.common.Unit;

/**
 * The window of the build table generator. It asks what the tables are for, and shows the report.
 */
class BuildTableGeneratorFrame extends JFrame {
    private static final MMLogger LOGGER = MMLogger.create(BuildTableGeneratorFrame.class);
    private static final int DEFAULT_YEAR = 3025;
    private static final int FIRST_YEAR = 2398;
    private static final int LAST_YEAR = 3300;

    private final JSpinner yearSpinner;
    private final Map<Integer, JCheckBox> typeCheckBoxes = new LinkedHashMap<>();
    private final JCheckBox vtolCheckBox = new JCheckBox(FactionGeneratorMessages.get("unitTables.window.vtols"));
    private final JComboBox<String> qualityComboBox = createQualityComboBox(UnitSource.ANY_QUALITY);
    private final JComboBox<String> rewardQualityComboBox = createQualityComboBox(UnitSource.BEST_QUALITY);
    private final JTextField factionsField =
          new JTextField(BuildTableGeneratorMain.DEFAULT_FACTIONS.toString(), 40);
    private final JTextField outputField = new JTextField(BuildTableGeneratorMain.DEFAULT_OUTPUT.toString(), 40);
    private final JCheckBox removeCheckBox = new JCheckBox(FactionGeneratorMessages.get("unitTables.window.remove"));
    private final JButton generateButton = new JButton(FactionGeneratorMessages.get("window.generate"));
    private final JTextArea reportArea = new JTextArea(20, 80);

    BuildTableGeneratorFrame() {
        super(FactionGeneratorMessages.get("unitTables.window.title"));
        setDefaultCloseOperation(WindowConstants.EXIT_ON_CLOSE);

        Integer campaignYear = BuildTableGeneratorMain.readCampaignYear(Path.of("data", "campaignconfig.txt"));
        int year = (campaignYear == null) ? DEFAULT_YEAR : Math.clamp(campaignYear, FIRST_YEAR, LAST_YEAR);
        yearSpinner = new JSpinner(new SpinnerNumberModel(year, FIRST_YEAR, LAST_YEAR, 1));
        // a year without a thousands separator
        yearSpinner.setEditor(new JSpinner.NumberEditor(yearSpinner, "0"));

        JPanel typePanel = new JPanel(new FlowLayout(FlowLayout.LEADING, 0, 0));
        for (int type = Unit.MEK; type <= Unit.AERO; type++) {
            JCheckBox checkBox = new JCheckBox(Unit.getTypeClassDesc(type),
                  BuildTableGeneratorMain.DEFAULT_TYPES.contains(type));
            typeCheckBoxes.put(type, checkBox);
            typePanel.add(checkBox);
        }
        removeCheckBox.setToolTipText(FactionGeneratorMessages.get("unitTables.window.remove.tooltip"));
        generateButton.addActionListener(event -> generate());
        reportArea.setEditable(false);
        reportArea.setLineWrap(true);
        reportArea.setWrapStyleWord(true);
        reportArea.setFont(new Font(Font.MONOSPACED, Font.PLAIN, reportArea.getFont().getSize()));

        JPanel form = new JPanel(new GridBagLayout());
        addRow(form, 0, "window.year", yearSpinner);
        addRow(form, 1, "unitTables.window.types", typePanel);
        addRow(form, 2, null, vtolCheckBox);
        addRow(form, 3, "unitTables.window.quality", qualityComboBox);
        addRow(form, 4, "unitTables.window.rewardQuality", rewardQualityComboBox);
        addRow(form, 5, "unitTables.window.factions", factionsField);
        addRow(form, 6, "unitTables.window.output", outputField);
        addRow(form, 7, null, removeCheckBox);
        addRow(form, 8, null, generateButton);

        JPanel content = new JPanel(new BorderLayout(8, 8));
        content.setBorder(BorderFactory.createEmptyBorder(8, 8, 8, 8));
        content.add(form, BorderLayout.NORTH);
        content.add(new JScrollPane(reportArea), BorderLayout.CENTER);
        setContentPane(content);
        getRootPane().setDefaultButton(generateButton);
        pack();
        setLocationRelativeTo(null);
    }

    /** The place of an entry in the list is the quality that it stands for. */
    private static JComboBox<String> createQualityComboBox(int selectedQuality) {
        String[] names = IntStream.rangeClosed(UnitSource.ANY_QUALITY, UnitSource.BEST_QUALITY)
                               .mapToObj(quality -> FactionGeneratorMessages.get("unitTables.quality." + quality))
                               .toArray(String[]::new);
        JComboBox<String> comboBox = new JComboBox<>(names);
        comboBox.setSelectedIndex(selectedQuality);
        return comboBox;
    }

    private static void addRow(JPanel form, int row, String labelKey, JComponent component) {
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
    }

    private void generate() {
        List<Integer> types = typeCheckBoxes.entrySet().stream()
                                    .filter(entry -> entry.getValue().isSelected())
                                    .map(Map.Entry::getKey)
                                    .toList();
        if (types.isEmpty()) {
            showError(FactionGeneratorMessages.get("unitTables.noType"));
            return;
        }
        BuildTableGeneratorMain.Options options;
        try {
            options = new BuildTableGeneratorMain.Options(
                  new BuildTableGenerator.Settings((Integer) yearSpinner.getValue(), types,
                        qualityComboBox.getSelectedIndex(), rewardQualityComboBox.getSelectedIndex(),
                        BuildTableGeneratorMain.DEFAULT_TOTAL_WEIGHT),
                  vtolCheckBox.isSelected(), Path.of(factionsField.getText().trim()),
                  Path.of(outputField.getText().trim()), removeCheckBox.isSelected());
        } catch (InvalidPathException exception) {
            showError(FactionGeneratorMessages.get("error.path", exception.getInput()));
            return;
        }

        generateButton.setEnabled(false);
        reportArea.setText(FactionGeneratorMessages.get("unitTables.window.working"));
        new SwingWorker<String, Void>() {
            @Override
            protected String doInBackground() throws Exception {
                return BuildTableGeneratorMain.generate(options);
            }

            @Override
            protected void done() {
                generateButton.setEnabled(true);
                try {
                    reportArea.setText(get());
                    reportArea.setCaretPosition(reportArea.getDocument().getLength());
                } catch (ExecutionException exception) {
                    reportArea.setText("");
                    LOGGER.error(exception, "Could not generate the build tables");
                    showError(FactionGeneratorMessages.get("unitTables.failed", exception.getCause().getMessage()));
                } catch (InterruptedException exception) {
                    Thread.currentThread().interrupt();
                }
            }
        }.execute();
    }

    private void showError(String message) {
        JOptionPane.showMessageDialog(this, message, getTitle(), JOptionPane.ERROR_MESSAGE);
    }
}
