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
import java.nio.file.InvalidPathException;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.concurrent.ExecutionException;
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

import jakarta.annotation.Nullable;
import megamek.logging.MMLogger;

/**
 * The window of the factory creator. It asks for the year and the files, and shows the report.
 */
class FactoryCreatorFrame extends JFrame {
    private static final MMLogger LOGGER = MMLogger.create(FactoryCreatorFrame.class);
    private static final int DEFAULT_YEAR = 3025;
    private static final int FIRST_YEAR = 2398;
    private static final int LAST_YEAR = 3300;

    private final JSpinner yearSpinner;
    private final JTextField unitsField = new JTextField(FactoryCreatorMain.DEFAULT_UNITS.toString(), 40);
    private final JTextField factionsField =
          new JTextField(BuildTableGeneratorMain.DEFAULT_FACTIONS.toString(), 40);
    private final JTextField planetsField = new JTextField(FactoryCreatorMain.DEFAULT_PLANETS.toString(), 40);
    private final JCheckBox introducedCheckBox =
          new JCheckBox(FactionGeneratorMessages.get("factories.window.introduced"), true);
    private final JComboBox<String> infantryComboBox = createInfantryComboBox();
    private final JCheckBox removeCheckBox = new JCheckBox(FactionGeneratorMessages.get("factories.window.remove"));
    private final JButton createButton = new JButton(FactionGeneratorMessages.get("factories.window.create"));
    private final JTextArea reportArea = new JTextArea(20, 80);

    FactoryCreatorFrame() {
        super(FactionGeneratorMessages.get("factories.window.title"));
        setDefaultCloseOperation(WindowConstants.EXIT_ON_CLOSE);

        Integer campaignYear = BuildTableGeneratorMain.readCampaignYear(BuildTableGeneratorMain.SERVER_SETTINGS);
        int year = (campaignYear == null) ? DEFAULT_YEAR : Math.clamp(campaignYear, FIRST_YEAR, LAST_YEAR);
        yearSpinner = new JSpinner(new SpinnerNumberModel(year, FIRST_YEAR, LAST_YEAR, 1));
        // a year without a thousands separator
        yearSpinner.setEditor(new JSpinner.NumberEditor(yearSpinner, "0"));
        createButton.addActionListener(event -> create());
        reportArea.setEditable(false);
        reportArea.setLineWrap(true);
        reportArea.setWrapStyleWord(true);
        reportArea.setFont(new Font(Font.MONOSPACED, Font.PLAIN, reportArea.getFont().getSize()));

        JPanel form = new JPanel(new GridBagLayout());
        addRow(form, 0, "window.year", yearSpinner);
        addRow(form, 1, "factories.window.units", unitsField);
        addRow(form, 2, "unitTables.window.factions", factionsField);
        addRow(form, 3, "factories.window.planets", planetsField);
        addRow(form, 4, null, introducedCheckBox);
        addRow(form, 5, "factories.window.infantry", infantryComboBox);
        addRow(form, 6, null, removeCheckBox);
        addRow(form, 7, null, createButton);

        JPanel content = new JPanel(new BorderLayout(8, 8));
        content.setBorder(BorderFactory.createEmptyBorder(8, 8, 8, 8));
        content.add(form, BorderLayout.NORTH);
        content.add(new JScrollPane(reportArea), BorderLayout.CENTER);
        setContentPane(content);
        getRootPane().setDefaultButton(createButton);
        pack();
        setLocationRelativeTo(null);
    }

    /**
     * Creates the list of the worlds for infantry. The entries have the order of {@link InfantryWorlds.Choice}.
     *
     * @return the list
     *
     * @see #getInfantry(JComboBox)
     */
    static JComboBox<String> createInfantryComboBox() {
        JComboBox<String> comboBox = new JComboBox<>(Arrays.stream(InfantryWorlds.Choice.values())
              .map(choice -> FactionGeneratorMessages.get("factories.window.infantry." + choice))
              .toArray(String[]::new));
        comboBox.setToolTipText(FactionGeneratorMessages.get("factories.window.infantry.tooltip"));
        return comboBox;
    }

    /**
     * @param comboBox a list of {@link #createInfantryComboBox()}
     *
     * @return the selected worlds
     */
    static InfantryWorlds.Choice getInfantry(JComboBox<String> comboBox) {
        return InfantryWorlds.Choice.values()[comboBox.getSelectedIndex()];
    }

    private static void addRow(JPanel form, int row, @Nullable String labelKey, JComponent component) {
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

    private void create() {
        FactoryCreatorMain.Options options;
        try {
            Path planets = Path.of(planetsField.getText().trim());
            options = new FactoryCreatorMain.Options((Integer) yearSpinner.getValue(),
                  Path.of(unitsField.getText().trim()), Path.of(factionsField.getText().trim()), planets, planets,
                  !introducedCheckBox.isSelected(), getInfantry(infantryComboBox), removeCheckBox.isSelected());
        } catch (InvalidPathException exception) {
            showError(FactionGeneratorMessages.get("error.path", exception.getInput()));
            return;
        }

        createButton.setEnabled(false);
        reportArea.setText(FactionGeneratorMessages.get("factories.window.working"));
        new SwingWorker<String, Void>() {
            @Override
            protected String doInBackground() throws Exception {
                return FactoryCreatorMain.create(options);
            }

            @Override
            protected void done() {
                createButton.setEnabled(true);
                try {
                    reportArea.setText(get());
                    reportArea.setCaretPosition(0);
                } catch (ExecutionException exception) {
                    reportArea.setText("");
                    LOGGER.error(exception, "Could not create the factories");
                    showError(FactionGeneratorMessages.get("factories.failed", exception.getCause().getMessage()));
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
