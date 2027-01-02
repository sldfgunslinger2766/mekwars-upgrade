/*
 * Copyright (C) 2026-2027 The MegaMek Team. All Rights Reserved.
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
import java.awt.CardLayout;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.GridBagConstraints;
import java.awt.GridBagLayout;
import java.awt.GridLayout;
import java.awt.Insets;
import java.awt.event.FocusAdapter;
import java.awt.event.FocusEvent;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.InvalidPathException;
import java.nio.file.Path;
import java.text.ParseException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CancellationException;
import java.util.concurrent.ExecutionException;
import java.util.function.Consumer;
import java.util.stream.IntStream;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.ButtonGroup;
import javax.swing.DefaultListCellRenderer;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JFileChooser;
import javax.swing.JFormattedTextField;
import javax.swing.JFrame;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.JPasswordField;
import javax.swing.JProgressBar;
import javax.swing.JRadioButton;
import javax.swing.JScrollPane;
import javax.swing.JSpinner;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.SpinnerNumberModel;
import javax.swing.SwingUtilities;
import javax.swing.SwingWorker;
import javax.swing.UIManager;
import javax.swing.WindowConstants;

import jakarta.annotation.Nullable;
import megamek.common.preference.PreferenceManager;
import megamek.logging.MMLogger;
import mekwars.common.Unit;
import mekwars.common.chaos.CampaignSystem;
import mekwars.common.chaos.ChaosRules;
import mekwars.server.util.FirstAdministrator;

/**
 * The window of the server creation wizard. It asks for the settings of a new server page by page, and shows what
 * {@link ServerWizard} does with them.
 */
class ServerWizardFrame extends JFrame {
    private static final MMLogger LOGGER = MMLogger.create(ServerWizardFrame.class);
    private static final int TEXT_COLUMNS = 62;
    private static final int LAST_PORT = 65535;
    private static final int NEAR_DISTANCE = 800;
    private static final int MOST_WORLDS = 100;
    private static final int MOST_HOURS = 8760;
    private static final int MOST_POINTS = 1_000_000;
    /** The server has no more names for factories of the same kind. */
    private static final int MOST_FACTORIES = 24;

    /** The pages. The options page depends on how the campaign starts. */
    private enum Page { SERVER, START, ADMINISTRATOR, GENERATE, OLD_SERVER, BLANK, SANDBOX, UNITS, SUMMARY, WORK }

    /** What the button on the right does after the work. */
    private enum WorkState { ASKING, WORKING }

    private final ServerWizard wizard;
    private final Consumer<Boolean> onClose;

    private final CardLayout cards = new CardLayout();
    private final JPanel pages = new JPanel(cards);
    private final JLabel titleLabel = new JLabel();
    private final JButton backButton = new JButton(FactionGeneratorMessages.get("wizard.back"));
    private final JButton nextButton = new JButton();
    private final JButton cancelButton = new JButton(FactionGeneratorMessages.get("wizard.cancel"));

    private final JTextField nameField = new JTextField(30);
    private final JTextField administratorField = new JTextField(20);
    private final JPasswordField passwordField = new JPasswordField(20);
    private final JPasswordField repeatedPasswordField = new JPasswordField(20);
    private final JSpinner serverPortSpinner = createSpinner(1, 1, LAST_PORT);
    private final JSpinner dataPortSpinner = createSpinner(1, 1, LAST_PORT);
    private final SplashPicturePanel splashPanel = new SplashPicturePanel();
    private final JCheckBox routerCheckBox = new JCheckBox(FactionGeneratorMessages.get("wizard.server.router"));
    private final JSpinner yearSpinner = createSpinner(ServerWizard.DEFAULT_YEAR, ServerWizard.FIRST_YEAR,
          ServerWizard.LAST_YEAR);

    /** The systems that the operator can choose; "Custom" only if the server has it already. */
    private final JComboBox<CampaignSystem> systemComboBox = new JComboBox<>(
          new CampaignSystem[] { CampaignSystem.CLASSIC, CampaignSystem.CHAOS_CAMPAIGN, CampaignSystem.MERCENARIES });
    private final JSpinner warchestPointsSpinner = createSpinner(0, 0, MOST_POINTS);
    private final JSpinner supportPointsSpinner = createSpinner(0, 0, MOST_POINTS);
    /** The rules of the server before the wizard changes them, for the first values of the fields. */
    private final ChaosRules chaosRules;

    private final JRadioButton generateButton = new JRadioButton(FactionGeneratorMessages.get("wizard.start.generate"),
          true);
    private final JRadioButton oldServerButton = new JRadioButton(FactionGeneratorMessages.get("wizard.start.old"));
    private final JRadioButton blankButton = new JRadioButton(FactionGeneratorMessages.get("wizard.start.blank"));

    private final JRadioButton sandboxButton = new JRadioButton(FactionGeneratorMessages.get("wizard.start.sandbox"));

    // the first two are the defaults of the server
    private final JSpinner replacementSpinner = createSpinner(24, -1, MOST_HOURS);
    private final JSpinner protectionSpinner = createSpinner(72, 0, MOST_HOURS);
    private final JSpinner freePlanetsSpinner = createSpinner(10, 0, SandboxMap.MOST_PLANETS);
    private final JSpinner resourcesSpinner = createSpinner(50, 0, 100);
    private final JSpinner warehousesSpinner = createSpinner(20, 0, 9999);
    private final JCheckBox startFactoriesCheckBox =
          new JCheckBox(FactionGeneratorMessages.get("wizard.sandbox.factories"));
    /** By the settings of the server; each has one factory by default. */
    private final Map<String, JSpinner> startFactorySpinners = new LinkedHashMap<>();

    private final JCheckBox factionsCheckBox = createStepCheckBox("wizard.step.factions");
    private final JComboBox<String> selectionComboBox = FactionGeneratorFrame.createSelectionBox();
    private final JCheckBox tablesCheckBox = createStepCheckBox("wizard.step.tables");
    private final Map<Integer, JCheckBox> typeCheckBoxes = new LinkedHashMap<>();
    private final JCheckBox vtolCheckBox = new JCheckBox(FactionGeneratorMessages.get("unitTables.window.vtols"));
    private final JComboBox<String> qualityComboBox = createQualityComboBox(UnitSource.ANY_QUALITY);
    private final JComboBox<String> rewardQualityComboBox = createQualityComboBox(UnitSource.BEST_QUALITY);
    private final JCheckBox planetsCheckBox = createStepCheckBox("wizard.step.planets");
    private final JCheckBox distanceCheckBox = new JCheckBox(FactionGeneratorMessages.get("wizard.planets.distance"));
    private final JSpinner distanceSpinner = createSpinner(NEAR_DISTANCE, 1, 9999);
    private final JLabel minWorldsLabel = new JLabel(FactionGeneratorMessages.get("wizard.planets.minWorlds"));
    private final JSpinner minWorldsSpinner = createSpinner(1, 1, MOST_WORLDS);
    private final JCheckBox hiddenCheckBox = new JCheckBox(FactionGeneratorMessages.get("window.hidden"));
    private final JCheckBox factoriesCheckBox = createStepCheckBox("wizard.step.factories");
    private final JCheckBox introducedCheckBox =
          new JCheckBox(FactionGeneratorMessages.get("factories.window.introduced"), true);
    private final JComboBox<String> infantryComboBox = FactoryCreatorFrame.createInfantryComboBox();
    private final JCheckBox removeCheckBox = new JCheckBox(FactionGeneratorMessages.get("factories.window.remove"));

    private final JTextField oldFolderField = new JTextField(40);
    private final JCheckBox keepSettingsCheckBox =
          new JCheckBox(FactionGeneratorMessages.get("wizard.old.keepSettings"), true);

    private final JCheckBox unitsCheckBox = new JCheckBox(FactionGeneratorMessages.get("wizard.units.import"));
    private final JTextField unitFolderField = new JTextField(40);
    private final JButton unitFolderButton = new JButton(FactionGeneratorMessages.get("window.browse"));
    private final JCheckBox convertCheckBox = new JCheckBox(FactionGeneratorMessages.get("wizard.units.convert"), true);
    /** The old server for which the page with the units has its defaults. */
    private String unitDefaultsFor = "";

    private final JTextArea summaryArea = createTextArea();
    private final JTextArea reportArea = createTextArea();
    private final JProgressBar progressBar = new JProgressBar();

    private Page page = Page.SERVER;
    private WorkState state = WorkState.ASKING;
    private volatile boolean isCancelled;
    /** Shown instead of this window while the wizard works */
    private transient ServerProgressWindow progressWindow;

    /**
     * @param wizard  does the work
     * @param onClose is called when the window is closed, with {@code true} if the server is to be started
     *
     * @throws IOException if the current settings of the server cannot be read
     */
    ServerWizardFrame(ServerWizard wizard, Consumer<Boolean> onClose) throws IOException {
        super(FactionGeneratorMessages.get("wizard.title"));
        this.wizard = wizard;
        this.onClose = onClose;
        setDefaultCloseOperation(WindowConstants.DO_NOTHING_ON_CLOSE);
        addWindowListener(new WindowAdapter() {
            @Override
            public void windowClosing(WindowEvent event) {
                cancel();
            }
        });

        ServerWizard.Settings settings = wizard.readSettings();
        nameField.setText(settings.name());
        serverPortSpinner.setValue(settings.serverPort());
        dataPortSpinner.setValue(settings.dataPort());
        yearSpinner.setValue(settings.year());
        routerCheckBox.setSelected(settings.opensPorts());
        chaosRules = wizard.readChaosRules();

        pages.add(createServerPage(), Page.SERVER.name());
        pages.add(createStartPage(), Page.START.name());
        pages.add(createAdministratorPage(), Page.ADMINISTRATOR.name());
        pages.add(createGeneratePage(), Page.GENERATE.name());
        pages.add(createOldServerPage(), Page.OLD_SERVER.name());
        pages.add(toTop(createText("wizard.blank.text")), Page.BLANK.name());
        pages.add(createSandboxPage(), Page.SANDBOX.name());
        pages.add(createUnitsPage(), Page.UNITS.name());
        pages.add(new JScrollPane(summaryArea), Page.SUMMARY.name());
        JPanel workPage = new JPanel(new BorderLayout(8, 8));
        progressBar.setStringPainted(true);
        workPage.add(progressBar, BorderLayout.NORTH);
        workPage.add(new JScrollPane(reportArea), BorderLayout.CENTER);
        pages.add(workPage, Page.WORK.name());

        titleLabel.setFont(titleLabel.getFont().deriveFont(Font.BOLD, titleLabel.getFont().getSize2D() * 1.3f));
        backButton.addActionListener(event -> goBack());
        nextButton.addActionListener(event -> goOn());
        cancelButton.addActionListener(event -> cancel());
        JPanel buttons = new JPanel(new FlowLayout(FlowLayout.TRAILING));
        buttons.add(cancelButton);
        buttons.add(Box.createHorizontalStrut(16));
        buttons.add(backButton);
        buttons.add(nextButton);

        JPanel content = new JPanel(new BorderLayout(8, 12));
        content.setBorder(BorderFactory.createEmptyBorder(12, 12, 8, 12));
        content.add(titleLabel, BorderLayout.NORTH);
        content.add(pages, BorderLayout.CENTER);
        content.add(buttons, BorderLayout.SOUTH);
        setContentPane(content);
        getRootPane().setDefaultButton(nextButton);
        showPage(Page.SERVER);
        updateOptions();
        pack();
        setMinimumSize(new Dimension(500, 400));
        setLocationRelativeTo(null);
    }

    private JComponent createServerPage() {
        JPanel form = new JPanel(new GridBagLayout());
        addWide(form, 0, createText("wizard.server.text"));
        addRow(form, 1, "wizard.server.name", nameField);
        addRow(form, 2, "wizard.server.port", serverPortSpinner);
        addRow(form, 3, "wizard.server.dataPort", dataPortSpinner);
        addRow(form, 4, "window.year", yearSpinner);
        addRow(form, 5, "wizard.server.system", systemComboBox);
        addRow(form, 6, "wizard.server.warchestPoints", warchestPointsSpinner);
        addRow(form, 7, "wizard.server.supportPoints", supportPointsSpinner);
        addWide(form, 8, createText("wizard.server.system.text"));
        addWide(form, 9, routerCheckBox);
        addWide(form, 10, indent(createText("wizard.server.router.text")));
        addRow(form, 11, "wizard.splash", splashPanel);

        systemComboBox.setRenderer(new DefaultListCellRenderer() {
            @Override
            public Component getListCellRendererComponent(JList<?> list, Object value, int index, boolean isSelected,
                  boolean hasFocus) {
                return super.getListCellRendererComponent(list, ((CampaignSystem) value).getDisplayName(), index,
                      isSelected, hasFocus);
            }
        });
        if (chaosRules.getSystem() == CampaignSystem.CUSTOM) {
            systemComboBox.addItem(CampaignSystem.CUSTOM);
        }
        systemComboBox.setSelectedItem(chaosRules.getSystem());
        systemComboBox.addActionListener(event -> showStartPoints());
        showStartPoints();
        return toTop(form);
    }

    private CampaignSystem getCampaignSystem() {
        return (CampaignSystem) systemComboBox.getSelectedItem();
    }

    /** Shows the points of a new player for the chosen system, and only enables those that it has. */
    private void showStartPoints() {
        boolean isChaosCampaign = getCampaignSystem() == CampaignSystem.CHAOS_CAMPAIGN;
        boolean isMercenaries = getCampaignSystem() == CampaignSystem.MERCENARIES;
        int supportPoints = isMercenaries ? chaosRules.getMercenaryStartSupportPoints() : 0;
        if (isChaosCampaign) {
            supportPoints = chaosRules.getWarchestRules().startSupportPoints();
        }
        warchestPointsSpinner.setValue(isChaosCampaign ? chaosRules.getWarchestRules().startWarchestPoints() : 0);
        supportPointsSpinner.setValue(supportPoints);
        warchestPointsSpinner.setEnabled(isChaosCampaign);
        supportPointsSpinner.setEnabled(isChaosCampaign || isMercenaries);
    }

    /** @return the choice of the operator, or {@code null} to leave the settings for a system of their own alone */
    private @Nullable ServerWizard.Economy getEconomy() {
        return (getCampaignSystem() == CampaignSystem.CUSTOM) ? null
              : new ServerWizard.Economy(getCampaignSystem(), (Integer) warchestPointsSpinner.getValue(),
                    (Integer) supportPointsSpinner.getValue());
    }

    private JComponent createAdministratorPage() {
        JPanel form = new JPanel(new GridBagLayout());
        addWide(form, 0, createText("wizard.administrator.text"));
        addRow(form, 1, "wizard.administrator.name", administratorField);
        addRow(form, 2, "wizard.administrator.password", passwordField);
        addRow(form, 3, "wizard.administrator.passwordAgain", repeatedPasswordField);
        return toTop(form);
    }

    private JComponent createStartPage() {
        JPanel form = new JPanel(new GridBagLayout());
        ButtonGroup group = new ButtonGroup();
        addChoice(form, group, 0, generateButton, "wizard.start.generate.text");
        addChoice(form, group, 2, sandboxButton, "wizard.start.sandbox.text");
        JLabel otherLabel = new JLabel(FactionGeneratorMessages.get("wizard.start.other"));
        otherLabel.setFont(otherLabel.getFont().deriveFont(Font.BOLD));
        otherLabel.setBorder(BorderFactory.createEmptyBorder(12, 0, 0, 0));
        addWide(form, 4, otherLabel);
        addChoice(form, group, 5, oldServerButton, "wizard.start.old.text");
        addChoice(form, group, 7, blankButton, "wizard.start.blank.text");
        return toTop(form);
    }

    /** Adds a choice and its explanation, which take two rows. */
    private static void addChoice(JPanel form, ButtonGroup group, int row, JRadioButton button, String textKey) {
        group.add(button);
        addWide(form, row, button);
        addWide(form, row + 1, indent(createText(textKey)));
    }

    private JComponent createGeneratePage() {
        for (int type : ServerWizard.ALL_TYPES) {
            typeCheckBoxes.put(type, new JCheckBox(Unit.getTypeClassDesc(type), true));
        }
        hiddenCheckBox.setToolTipText(FactionGeneratorMessages.get("window.hidden.tooltip"));
        minWorldsSpinner.setToolTipText(FactionGeneratorMessages.get("wizard.planets.minWorlds.tooltip"));

        JPanel form = new JPanel(new GridBagLayout());
        addWide(form, 0, createText("wizard.generate.text"));
        addWide(form, 1, factionsCheckBox);
        addWide(form, 2, indent(createLine(selectionComboBox)));
        addWide(form, 3, tablesCheckBox);
        addWide(form, 4, indent(createLine(typeCheckBoxes.values().toArray(JComponent[]::new))));
        addWide(form, 5, indent(createLine(vtolCheckBox)));
        addWide(form, 6, indent(createLine(new JLabel(FactionGeneratorMessages.get("unitTables.window.quality")),
              qualityComboBox)));
        addWide(form, 7, indent(createLine(
              new JLabel(FactionGeneratorMessages.get("unitTables.window.rewardQuality")), rewardQualityComboBox)));
        addWide(form, 8, planetsCheckBox);
        addWide(form, 9, indent(createLine(distanceCheckBox, distanceSpinner)));
        addWide(form, 10, indent(createLine(minWorldsLabel, minWorldsSpinner)));
        addWide(form, 11, indent(createLine(hiddenCheckBox)));
        addWide(form, 12, factoriesCheckBox);
        addWide(form, 13, indent(createLine(introducedCheckBox)));
        addWide(form, 14, indent(createLine(new JLabel(FactionGeneratorMessages.get("factories.window.infantry")),
              infantryComboBox)));
        addWide(form, 15, indent(createLine(removeCheckBox)));

        for (JCheckBox checkBox : List.of(factionsCheckBox, tablesCheckBox, planetsCheckBox, distanceCheckBox)) {
            checkBox.addActionListener(event -> updateOptions());
        }
        selectionComboBox.addActionListener(event -> updateOptions());
        factoriesCheckBox.addActionListener(event -> {
            if (factoriesCheckBox.isSelected()) {
                // factories need tables for all types that they make
                typeCheckBoxes.values().forEach(checkBox -> checkBox.setSelected(true));
            }
            updateOptions();
        });
        return toTop(form);
    }

    private JComponent createOldServerPage() {
        JButton browseButton = new JButton(FactionGeneratorMessages.get("window.browse"));
        browseButton.addActionListener(event -> chooseFolder(oldFolderField, "wizard.old.chooser.title"));
        JPanel form = new JPanel(new GridBagLayout());
        addWide(form, 0, createText("wizard.old.text"));
        JLabel label = new JLabel(FactionGeneratorMessages.get("wizard.old.folder"));
        label.setLabelFor(oldFolderField);
        addWide(form, 1, label);
        addWide(form, 2, createLine(oldFolderField, browseButton));
        addWide(form, 3, keepSettingsCheckBox);
        return toTop(form);
    }

    private JComponent createSandboxPage() {
        JPanel form = new JPanel(new GridBagLayout());
        addWide(form, 0, createText("wizard.sandbox.text"));
        addRow(form, 1, "wizard.sandbox.replacement", replacementSpinner);
        addRow(form, 2, "wizard.sandbox.protection", protectionSpinner);
        addRow(form, 3, "wizard.sandbox.planets", freePlanetsSpinner);
        addRow(form, 4, "wizard.sandbox.resources", resourcesSpinner);
        addRow(form, 5, "wizard.sandbox.warehouses", warehousesSpinner);
        startFactoriesCheckBox.addActionListener(event -> updateOptions());
        addWide(form, 6, startFactoriesCheckBox);
        addWide(form, 7, indent(createLine(createFactoryTable())));
        return toTop(form);
    }

    /** One line for each type of unit, and one column for each weight class. */
    private JPanel createFactoryTable() {
        JPanel table = new JPanel(new GridLayout(0, Unit.ASSAULT + 2, 8, 3));
        table.add(new JLabel());
        for (int weight = Unit.LIGHT; weight <= Unit.ASSAULT; weight++) {
            table.add(new JLabel(Unit.getWeightClassDesc(weight)));
        }
        for (int type : ServerWizard.ALL_TYPES) {
            table.add(new JLabel(Unit.getTypeClassDesc(type)));
            for (int weight = Unit.LIGHT; weight <= Unit.ASSAULT; weight++) {
                JSpinner spinner = createSpinner(1, 0, MOST_FACTORIES);
                setAccessibleName(spinner, Unit.getWeightClassDesc(weight) + " " + Unit.getTypeClassDesc(type));
                startFactorySpinners.put(ServerWizard.getFactorySetting(weight, type), spinner);
                table.add(spinner);
            }
        }
        return table;
    }

    /** For screen readers: the headings of a table do not belong to its fields. */
    private static void setAccessibleName(JSpinner spinner, String name) {
        spinner.getAccessibleContext().setAccessibleName(name);
        if (spinner.getEditor() instanceof JSpinner.DefaultEditor editor) {
            editor.getTextField().getAccessibleContext().setAccessibleName(name);
        }
    }

    /** @return the numbers of the table, or nothing if the operator does not want to choose them */
    private Map<String, Integer> getStartFactories() {
        Map<String, Integer> numbers = new LinkedHashMap<>();
        if (startFactoriesCheckBox.isSelected()) {
            startFactorySpinners.forEach((setting, spinner) -> numbers.put(setting, (Integer) spinner.getValue()));
        }
        return numbers;
    }

    private JComponent createUnitsPage() {
        unitFolderButton.addActionListener(event -> chooseFolder(unitFolderField, "wizard.units.chooser.title"));
        unitsCheckBox.addActionListener(event -> updateOptions());
        JPanel form = new JPanel(new GridBagLayout());
        addWide(form, 0, createText("wizard.units.text"));
        addWide(form, 1, unitsCheckBox);
        JLabel label = new JLabel(FactionGeneratorMessages.get("wizard.units.folder"));
        label.setLabelFor(unitFolderField);
        addWide(form, 2, indent(label));
        addWide(form, 3, indent(createLine(unitFolderField, unitFolderButton)));
        addWide(form, 4, indent(convertCheckBox));
        return toTop(form);
    }

    /** Lets the operator select a folder, in the same way as MegaMek does for its user folder. */
    private void chooseFolder(JTextField field, String titleKey) {
        JFileChooser chooser = new JFileChooser(field.getText().isBlank() ? findFirstFolder() : field.getText());
        chooser.setDialogTitle(FactionGeneratorMessages.get(titleKey));
        chooser.setFileSelectionMode(JFileChooser.DIRECTORIES_ONLY);
        if ((chooser.showOpenDialog(this) == JFileChooser.APPROVE_OPTION)
              && (chooser.getSelectedFile() != null) && chooser.getSelectedFile().isDirectory()) {
            field.setText(chooser.getSelectedFile().toString());
        }
    }

    /** @return the user folder of MegaMek if there is one, or else the folder in which this server is */
    private static String findFirstFolder() {
        String userFolder = PreferenceManager.getClientPreferences().getUserDir();
        return ((userFolder != null) && !userFolder.isBlank() && Files.isDirectory(Path.of(userFolder))) ? userFolder
              : Path.of("").toAbsolutePath().getParent().toString();
    }

    /** Only shows the options that have an effect as enabled. */
    private void updateOptions() {
        boolean hasFactions = factionsCheckBox.isSelected();
        boolean hasPlanets = planetsCheckBox.isSelected();
        selectionComboBox.setEnabled(hasFactions);
        List<JComponent> tableOptions = new ArrayList<>(typeCheckBoxes.values());
        tableOptions.addAll(List.of(vtolCheckBox, qualityComboBox, rewardQualityComboBox));
        tableOptions.forEach(option -> option.setEnabled(tablesCheckBox.isSelected()));
        distanceCheckBox.setEnabled(hasPlanets);
        distanceSpinner.setEnabled(hasPlanets && distanceCheckBox.isSelected());
        // the factions of the server are not changed for the map
        minWorldsLabel.setEnabled(hasPlanets && hasFactions);
        minWorldsSpinner.setEnabled(hasPlanets && hasFactions);
        hiddenCheckBox.setEnabled(hasPlanets && (!hasFactions || getSelection().hasOnlyOwnWorlds()));
        introducedCheckBox.setEnabled(factoriesCheckBox.isSelected());
        infantryComboBox.setEnabled(factoriesCheckBox.isSelected());
        removeCheckBox.setEnabled(factoriesCheckBox.isSelected());
        startFactorySpinners.values().forEach(spinner -> spinner.setEnabled(startFactoriesCheckBox.isSelected()));
        List.of(unitFolderField, unitFolderButton, convertCheckBox)
              .forEach(option -> option.setEnabled(unitsCheckBox.isSelected()));
    }

    private FactionSelection getSelection() {
        return FactionGeneratorFrame.getSelection(selectionComboBox);
    }

    private void showPage(Page newPage) {
        page = newPage;
        cards.show(pages, page.name());
        titleLabel.setText(FactionGeneratorMessages.get("wizard.page." + page.name()));
        updateButtons();
        if (page != Page.SERVER) {
            // otherwise it goes to the button that cancels
            nextButton.requestFocusInWindow();
        }
    }

    private void updateButtons() {
        backButton.setEnabled((state == WorkState.ASKING) && (page != Page.SERVER));
        nextButton.setEnabled(state != WorkState.WORKING);
        nextButton.setText(FactionGeneratorMessages.get((page == Page.SUMMARY) ? "wizard.create" : "wizard.next"));
    }

    private Page getOptionsPage() {
        if (oldServerButton.isSelected()) {
            return Page.OLD_SERVER;
        }
        if (sandboxButton.isSelected()) {
            return Page.SANDBOX;
        }
        return blankButton.isSelected() ? Page.BLANK : Page.GENERATE;
    }

    private void goBack() {
        showPage(switch (page) {
            case SERVER, START -> Page.SERVER;
            case ADMINISTRATOR -> Page.START;
            case GENERATE, OLD_SERVER, BLANK, SANDBOX -> Page.ADMINISTRATOR;
            case UNITS -> getOptionsPage();
            case SUMMARY -> Page.UNITS;
            case WORK -> Page.SUMMARY;
        });
    }

    private void goOn() {
        switch (page) {
            case SERVER -> {
                String problem = findSpinnerProblem(serverPortSpinner, dataPortSpinner, yearSpinner,
                      warchestPointsSpinner, supportPointsSpinner);
                if (problem == null) {
                    problem = getSettings().findProblem();
                }
                if (problem == null) {
                    showPage(Page.START);
                } else {
                    showError(problem);
                }
            }
            case START -> {
                showPage(Page.ADMINISTRATOR);
                administratorField.requestFocusInWindow();
            }
            case ADMINISTRATOR -> {
                String problem = findAdministratorProblem();
                if (problem == null) {
                    showPage(getOptionsPage());
                } else {
                    showError(problem);
                }
            }
            case GENERATE -> {
                String problem = planetsCheckBox.isSelected()
                      ? findSpinnerProblem(distanceSpinner, minWorldsSpinner) : null;
                if (problem == null) {
                    showUnits();
                } else {
                    showError(problem);
                }
            }
            case SANDBOX -> {
                List<JSpinner> spinners = new ArrayList<>(List.of(replacementSpinner, protectionSpinner,
                      freePlanetsSpinner, resourcesSpinner, warehousesSpinner));
                // the operator cannot correct them while they are off
                if (startFactoriesCheckBox.isSelected()) {
                    spinners.addAll(startFactorySpinners.values());
                }
                String problem = findSpinnerProblem(spinners.toArray(JSpinner[]::new));
                if (problem == null) {
                    showUnits();
                } else {
                    showError(problem);
                }
            }
            case OLD_SERVER, BLANK -> showUnits();
            case UNITS -> showSummary();
            case SUMMARY, WORK -> work();
        }
    }

    private boolean hasAdministrator() {
        return !administratorField.getText().isBlank() || (passwordField.getPassword().length > 0)
                     || (repeatedPasswordField.getPassword().length > 0);
    }

    private @Nullable String findAdministratorProblem() {
        if (!hasAdministrator()) {
            // only an old server has players, and so perhaps an administrator
            return (getOptionsPage() == Page.OLD_SERVER) ? null
                         : FactionGeneratorMessages.get("wizard.error.administrator.missing");
        }
        if (!Arrays.equals(passwordField.getPassword(), repeatedPasswordField.getPassword())) {
            return FactionGeneratorMessages.get("wizard.error.administrator.repeat");
        }
        FirstAdministrator.Problem problem = FirstAdministrator.findProblem(administratorField.getText().trim(),
              String.valueOf(passwordField.getPassword()));
        if (problem == null) {
            return null;
        }
        return switch (problem) {
            case NAME -> FactionGeneratorMessages.get("wizard.error.administrator.name",
                  FirstAdministrator.LONGEST_NAME);
            case PASSWORD -> FactionGeneratorMessages.get("wizard.error.administrator.password",
                  FirstAdministrator.SHORTEST_PASSWORD, FirstAdministrator.LONGEST_PASSWORD);
        };
    }

    private @Nullable FirstAdministrator getAdministrator() {
        return hasAdministrator() ? FirstAdministrator.create(administratorField.getText().trim(),
              String.valueOf(passwordField.getPassword())) : null;
    }

    private ServerWizard.Settings getSettings() {
        return new ServerWizard.Settings(nameField.getText().trim(), (Integer) serverPortSpinner.getValue(),
              (Integer) dataPortSpinner.getValue(), (Integer) yearSpinner.getValue(), getEconomy(),
              routerCheckBox.isSelected());
    }

    /**
     * Reads the choices of the operator.
     *
     * @return what the campaign starts with
     *
     * @throws IllegalArgumentException if something is missing or wrong, with a message for the operator
     */
    private ServerWizard.Start getStart() {
        if (blankButton.isSelected()) {
            return new ServerWizard.BlankSlate();
        }
        if (sandboxButton.isSelected()) {
            return new ServerWizard.Sandbox((Integer) replacementSpinner.getValue(),
                  (Integer) protectionSpinner.getValue(), (Integer) freePlanetsSpinner.getValue(),
                  (Integer) resourcesSpinner.getValue(), (Integer) warehousesSpinner.getValue(), getStartFactories());
        }
        if (oldServerButton.isSelected()) {
            Path folder = readFolder(oldFolderField);
            String problem = oldFolderField.getText().isBlank() ? FactionGeneratorMessages.get("wizard.old.noFolder")
                  : new OldServerImport(folder).findProblem(Path.of(""));
            if (problem != null) {
                throw new IllegalArgumentException(problem);
            }
            return new ServerWizard.OldServer(folder, keepSettingsCheckBox.isSelected());
        }

        ServerWizard.Tables tables = null;
        if (tablesCheckBox.isSelected()) {
            List<Integer> types = typeCheckBoxes.entrySet().stream()
                                        .filter(entry -> entry.getValue().isSelected())
                                        .map(Map.Entry::getKey)
                                        .toList();
            if (types.isEmpty()) {
                throw new IllegalArgumentException(FactionGeneratorMessages.get("unitTables.noType"));
            }
            tables = new ServerWizard.Tables(types, vtolCheckBox.isSelected(), qualityComboBox.getSelectedIndex(),
                  rewardQualityComboBox.getSelectedIndex());
        }
        ServerWizard.Planets planets = null;
        if (planetsCheckBox.isSelected()) {
            planets = new ServerWizard.Planets(
                  distanceCheckBox.isSelected() ? (Integer) distanceSpinner.getValue()
                        : FactionGeneratorMain.DEFAULT_MAX_DISTANCE,
                  (Integer) minWorldsSpinner.getValue(), hiddenCheckBox.isEnabled() && hiddenCheckBox.isSelected());
        }
        ServerWizard.Factories factories = factoriesCheckBox.isSelected()
              ? new ServerWizard.Factories(!introducedCheckBox.isSelected(),
                    FactoryCreatorFrame.getInfantry(infantryComboBox), removeCheckBox.isSelected()) : null;
        return new ServerWizard.Generated(factionsCheckBox.isSelected() ? getSelection() : null, tables, planets,
              factories);
    }

    /** Suggests the units of the old server. The operator can change that, also after going back. */
    private void showUnits() {
        try {
            String oldServer = (getStart() instanceof ServerWizard.OldServer old) ? old.folder().toString() : "";
            if (!oldServer.equals(unitDefaultsFor)) {
                unitDefaultsFor = oldServer;
                unitFolderField.setText(oldServer);
                unitsCheckBox.setSelected(!oldServer.isEmpty());
                updateOptions();
            }
            showPage(Page.UNITS);
        } catch (IllegalArgumentException exception) {
            showError(exception.getMessage());
        }
    }

    /**
     * Reads the choices for custom units.
     *
     * @return the units to import, or {@code null} for none
     *
     * @throws IllegalArgumentException if the folder is missing or wrong, with a message for the operator
     */
    private @Nullable ServerWizard.CustomUnits getUnits() {
        if (!unitsCheckBox.isSelected()) {
            return null;
        }
        if (unitFolderField.getText().isBlank()) {
            throw new IllegalArgumentException(FactionGeneratorMessages.get("wizard.units.noFolder"));
        }
        Path folder = readFolder(unitFolderField);
        String problem = UnitImport.findProblem(folder, Path.of(""));
        if (problem != null) {
            throw new IllegalArgumentException(problem);
        }
        return new ServerWizard.CustomUnits(folder, convertCheckBox.isSelected());
    }

    private static Path readFolder(JTextField field) {
        try {
            return Path.of(field.getText().trim());
        } catch (InvalidPathException exception) {
            throw new IllegalArgumentException(
                  FactionGeneratorMessages.get("error.path", exception.getInput()), exception);
        }
    }

    private void showSummary() {
        try {
            ServerWizard.Start start = getStart();
            summaryArea.setText(describe(start, getUnits()));
            summaryArea.setCaretPosition(0);
            showPage(Page.SUMMARY);
        } catch (IllegalArgumentException exception) {
            showError(exception.getMessage());
        } catch (IOException exception) {
            LOGGER.error(exception, "Could not read the settings of a server");
            showError(exception.toString());
        }
    }

    private String describe(ServerWizard.Start start, @Nullable ServerWizard.CustomUnits units) throws IOException {
        ServerWizard.Settings settings = getSettings();
        List<String> lines = new ArrayList<>();
        if (start instanceof ServerWizard.OldServer old) {
            if (old.keepSettings()) {
                settings = ServerWizard.readSettings(new OldServerImport(old.folder()), settings);
                String problem = settings.findProblem();
                if (problem != null) {
                    throw new IllegalArgumentException(problem);
                }
            }
            lines.add(FactionGeneratorMessages.get("wizard.summary.old", old.folder().toAbsolutePath()));
        } else if (start instanceof ServerWizard.Generated generated) {
            lines.add(FactionGeneratorMessages.get("wizard.summary.standard"));
            addStep(lines, "wizard.step.factions", generated.factions());
            addStep(lines, "wizard.step.tables", generated.tables());
            addStep(lines, "wizard.step.planets", generated.planets());
            addStep(lines, "wizard.step.factories", generated.factories());
        } else if (start instanceof ServerWizard.Sandbox sandbox) {
            lines.add(FactionGeneratorMessages.get("wizard.summary.sandbox", sandbox.planets()));
        } else {
            lines.add(FactionGeneratorMessages.get("wizard.summary.blank"));
        }
        if (units != null) {
            lines.add(FactionGeneratorMessages.get(
                  units.isConverting() ? "wizard.summary.unitsConverted" : "wizard.summary.units",
                  units.folder().toAbsolutePath()));
        }
        lines.addFirst(FactionGeneratorMessages.get("wizard.report.settings", settings.name(),
              String.valueOf(settings.serverPort()), String.valueOf(settings.dataPort()),
              String.valueOf(settings.year())) + "\n"
                    + FactionGeneratorMessages.get(settings.getRouterTextKey()) + "\n");
        if (settings.economy() != null) {
            ServerWizard.Economy economy = settings.economy();
            lines.add(1, FactionGeneratorMessages.get("wizard.summary.system." + economy.system().getKey(),
                  economy.system().getDisplayName(), String.valueOf(economy.warchestPoints()),
                  String.valueOf(economy.supportPoints())) + "\n");
        }
        if (hasAdministrator()) {
            lines.add("\n" + FactionGeneratorMessages.get("wizard.report.administrator",
                  administratorField.getText().trim()));
        }
        for (String warning : wizard.findWarnings(settings, start, units)) {
            lines.add("\n" + warning);
        }
        lines.add("\n" + FactionGeneratorMessages.get("wizard.summary.time"));
        return String.join("\n", lines);
    }

    private static void addStep(List<String> lines, String nameKey, @Nullable Object step) {
        lines.add(FactionGeneratorMessages.get((step == null) ? "wizard.summary.keep" : "wizard.summary.generate",
              FactionGeneratorMessages.get(nameKey)));
    }

    private void work() {
        ServerWizard.Settings settings = getSettings();
        ServerWizard.Start start;
        ServerWizard.CustomUnits units;
        try {
            start = getStart();
            units = getUnits();
        } catch (IllegalArgumentException exception) {
            showError(exception.getMessage());
            return;
        }
        wizard.setAdministrator(getAdministrator());
        BufferedImage splashPicture = splashPanel.getPicture();
        state = WorkState.WORKING;
        isCancelled = false;
        cancelButton.setEnabled(true);
        reportArea.setText("");
        progressBar.setIndeterminate(true);
        showPage(Page.WORK);
        progressWindow = new ServerProgressWindow(settings.name(), splashPicture, this::cancel);
        progressWindow.setVisible(true);
        setVisible(false);
        // the system can put another program in front when the wizard disappears
        progressWindow.toFront();
        new SwingWorker<String, String>() {
            @Override
            protected String doInBackground() throws Exception {
                String report = wizard.run(settings, start, units, new ServerWizard.Progress() {
                    @Override
                    public void start(String text) {
                        publish(text);
                    }

                    @Override
                    public boolean isCancelled() {
                        return isCancelled;
                    }
                });
                return (splashPicture == null) ? report : report + "\n\n" + wizard.saveSplashPicture(splashPicture);
            }

            @Override
            protected void process(List<String> texts) {
                for (String text : texts) {
                    progressBar.setString(text);
                    reportArea.append(text + "\n");
                    if (!isCancelled) {
                        progressWindow.showStep(text);
                    }
                }
            }

            @Override
            protected void done() {
                progressBar.setIndeterminate(false);
                try {
                    ServerWizardLauncher.showStart(progressWindow, get());
                    close(true);
                    return;
                } catch (ExecutionException exception) {
                    progressWindow.dispose();
                    state = WorkState.ASKING;
                    if (exception.getCause() instanceof CancellationException) {
                        close(false);
                        return;
                    }
                    LOGGER.error(exception, "Could not set up the server");
                    progressBar.setString(FactionGeneratorMessages.get("wizard.failed"));
                    reportArea.setText(FactionGeneratorMessages.get("wizard.error.failed",
                          getMessage(exception.getCause())));
                } catch (InterruptedException exception) {
                    Thread.currentThread().interrupt();
                }
                cancelButton.setEnabled(true);
                updateButtons();
                setVisible(true);
            }
        }.execute();
    }

    private static String getMessage(Throwable problem) {
        // the message of some exceptions about files is only the name of the file
        boolean isExplained = (problem.getClass() == IOException.class) && (problem.getMessage() != null);
        return isExplained ? problem.getMessage() : problem.toString();
    }

    private void cancel() {
        if (isCancelled) {
            return;
        }
        int answer = JOptionPane.showConfirmDialog((state == WorkState.WORKING) ? progressWindow : this, FactionGeneratorMessages.get("wizard.cancel.question"),
              getTitle(), JOptionPane.YES_NO_OPTION);
        if (answer != JOptionPane.YES_OPTION) {
            return;
        }
        if (state == WorkState.WORKING) {
            // the work stops after the current step
            isCancelled = true;
            cancelButton.setEnabled(false);
            reportArea.append(FactionGeneratorMessages.get("wizard.cancel.waiting") + "\n");
            progressWindow.showCancelling();
        } else if (state == WorkState.ASKING) {
            close(false);
        }
    }

    private void close(boolean isServerWanted) {
        dispose();
        onClose.accept(isServerWanted);
    }

    private void showError(String message) {
        JOptionPane.showMessageDialog(this, message, getTitle(), JOptionPane.ERROR_MESSAGE);
    }

    /**
     * Makes a field for a number that can be typed, or changed with the arrows. A click selects the old number, so that the
     * new one replaces it. An invalid number stays visible until {@link #findSpinnerProblem} reports it.
     *
     * @param value   the first value
     * @param lowest  the lowest valid value
     * @param highest the highest valid value
     *
     * @return the field
     */
    static JSpinner createSpinner(int value, int lowest, int highest) {
        JSpinner spinner = new JSpinner(new SpinnerNumberModel(value, lowest, highest, 1));
        // no thousands separator
        JSpinner.NumberEditor editor = new JSpinner.NumberEditor(spinner, "0");
        spinner.setEditor(editor);
        JFormattedTextField field = editor.getTextField();
        field.setFocusLostBehavior(JFormattedTextField.COMMIT);
        field.addFocusListener(new FocusAdapter() {
            @Override
            public void focusGained(FocusEvent event) {
                // the field and the mouse set the cursor first
                SwingUtilities.invokeLater(field::selectAll);
            }
        });
        return spinner;
    }

    /**
     * Takes over the typed numbers.
     *
     * @param spinners the fields to check
     *
     * @return what is wrong with the first invalid field, which gets the focus, or {@code null} if all are valid
     */
    static @Nullable String findSpinnerProblem(JSpinner... spinners) {
        for (JSpinner spinner : spinners) {
            try {
                spinner.commitEdit();
            } catch (ParseException exception) {
                JTextField field = ((JSpinner.NumberEditor) spinner.getEditor()).getTextField();
                SpinnerNumberModel model = (SpinnerNumberModel) spinner.getModel();
                field.requestFocusInWindow();
                return FactionGeneratorMessages.get("wizard.error.number", field.getText(),
                      String.valueOf(model.getMinimum()), String.valueOf(model.getMaximum()));
            }
        }
        return null;
    }

    private static JCheckBox createStepCheckBox(String key) {
        JCheckBox checkBox = new JCheckBox(FactionGeneratorMessages.get(key), true);
        checkBox.setFont(checkBox.getFont().deriveFont(Font.BOLD));
        return checkBox;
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

    private static JTextArea createTextArea() {
        JTextArea area = new JTextArea(20, TEXT_COLUMNS);
        area.setEditable(false);
        area.setLineWrap(true);
        area.setWrapStyleWord(true);
        return area;
    }

    /** @return a text that looks like a label, but has several lines */
    private static JTextArea createText(String key) {
        JTextArea area = new JTextArea(FactionGeneratorMessages.get(key));
        area.setColumns(TEXT_COLUMNS);
        area.setEditable(false);
        area.setFocusable(false);
        area.setLineWrap(true);
        area.setWrapStyleWord(true);
        area.setOpaque(false);
        area.setBorder(null);
        area.setFont(UIManager.getFont("Label.font"));
        // an area with wrapped lines only knows its height when it has a width
        area.setSize(area.getPreferredSize().width, Short.MAX_VALUE);
        return area;
    }

    private static JPanel createLine(JComponent... components) {
        JPanel line = new JPanel(new FlowLayout(FlowLayout.LEADING, 4, 0));
        for (JComponent component : components) {
            line.add(component);
        }
        return line;
    }

    private static JComponent indent(JComponent component) {
        JPanel panel = new JPanel(new BorderLayout());
        panel.setBorder(BorderFactory.createEmptyBorder(0, 20, 4, 0));
        panel.add(component, BorderLayout.CENTER);
        return panel;
    }

    private static JComponent toTop(Component component) {
        JPanel panel = new JPanel(new BorderLayout());
        panel.add(component, BorderLayout.NORTH);
        return panel;
    }

    private static void addWide(JPanel form, int row, JComponent component) {
        GridBagConstraints constraints = new GridBagConstraints();
        constraints.gridy = row;
        constraints.gridwidth = 2;
        constraints.weightx = 1;
        constraints.fill = GridBagConstraints.HORIZONTAL;
        constraints.anchor = GridBagConstraints.LINE_START;
        constraints.insets = new Insets(3, 3, 3, 3);
        form.add(component, constraints);
    }

    private static void addRow(JPanel form, int row, String labelKey, JComponent component) {
        GridBagConstraints constraints = new GridBagConstraints();
        constraints.gridy = row;
        constraints.anchor = GridBagConstraints.LINE_START;
        constraints.insets = new Insets(3, 3, 3, 3);
        JLabel label = new JLabel(FactionGeneratorMessages.get(labelKey));
        label.setLabelFor(component);
        form.add(label, constraints);
        constraints.gridx = 1;
        constraints.weightx = 1;
        form.add(component, constraints);
    }
}
