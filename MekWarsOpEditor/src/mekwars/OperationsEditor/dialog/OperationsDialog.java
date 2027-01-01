/*
 * Copyright (C) 2004 MekWars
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

/**
 * @author jtighe
 *       <p>
 *       Server Configuration Page. All new Server Options need to be added To this page as well.
 */

package mekwars.OperationsEditor.dialog;

import java.awt.BorderLayout;
import java.awt.Dimension;
import java.awt.FileDialog;
import java.awt.Frame;
import java.awt.GridLayout;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.awt.event.KeyEvent;
import java.awt.event.KeyListener;
import java.awt.event.MouseEvent;
import java.awt.event.MouseListener;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.io.BufferedOutputStream;
import java.io.BufferedReader;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.PrintStream;
import java.io.Serial;
import java.util.ResourceBundle;
import java.util.StringTokenizer;
import javax.swing.*;

import megamek.logging.MMLogger;
import mekwars.common.VerticalLayout;
import mekwars.common.campaign.clientutils.protocol.IClient;
import mekwars.common.campaign.operations.DefaultOperation;
import mekwars.common.flags.FlagSet;
import mekwars.common.gui.ClientTheme;
import mekwars.common.util.SpringLayoutHelper;


/**
 * The main window of the operation editor, in which operators create and edit the files of operations.
 */
public class OperationsDialog extends JFrame implements ActionListener, KeyListener, MouseListener {
    public final static int OP_VERSION = 2;
    private final static MMLogger LOGGER = MMLogger.create(OperationsDialog.class);
    private static final ResourceBundle MESSAGES =
          ResourceBundle.getBundle("mekwars.OperationsEditor.dialog.OperationsDialog");
    private static final int MAP_NAME_WIDTH = 400;
    @Serial
    private static final long serialVersionUID = -238767483230471330L;
    private final static String windowName = "MekWars Operations Editor";
    private final static int SHORT_OP = 0;
    private final static int LONG_OP = 0;
    private final static int SPECIAL_OP = 0;
    JPanel contentPane;
    JTabbedPane ConfigPane = new JTabbedPane(SwingConstants.TOP);
    FlagTable afTable;
    FlagTable dfTable;
    FlagTable wfTable;
    FlagTable lfTable;
    private int currentOpType = SHORT_OP;
    private boolean shortOpScreenCreated = false;
    private String taskName = "";
    private DefaultOperation defaultOperationInfo = new DefaultOperation();
    private BackedTreeMap opValues;
    private JTextField BaseTextField = new JTextField(10);
    private JCheckBox BaseCheckBox = new JCheckBox();
    private JComboBox BaseComboBox = new JComboBox();
    private String filePathName = "./data/operations";
    private JOptionPane pane;
    private JScrollPane scrollPane;
    private IClient mwclient = null;
    private boolean changesMade = false;
    private Dimension textBoxSize = new Dimension(70, 22);

    /**
     * @author Torren (Jason Tighe) 01/04/2006
     *       <p>
     *       I've completely redone how the Operations dialog works There are 2 basic fields now baseTextField which is
     *       a JTextField and baseCheckBox which is a JCheckBox.
     *       <p>
     *       When you add a new config add the labels to the tab then use the base fields to add the ver. make sure to
     *       set the base field's name method this is used to populate and save.
     *       <p>
     *       ex: BaseTextField.setName("DefaultOperationsOptionsVariable");
     *       <p>
     *       Three recursive methods populate, load, and save the data to file
     *       <p>
     *       findAndPopulateTextAndCheckBoxes(JPanel) findAndPopulateTextAndCheckBoxes(JPanel, BackedTreeMap)
     *       findAndSaveConfigs(JPanel, PrintStream)
     *       <p>
     *       This change to the code removes the tediousness of having to add a new var to 3 locations when it is used.
     *       Now only 1 location needs to be added and that is the vars placement on the tab in the UI.
     */
    public OperationsDialog(Object o) {
        if (o instanceof IClient icLient) {
            mwclient = icLient;
        }

        String logFileName = "./logs/opeditorlog.txt";
        try {
            PrintStream ps = new PrintStream(new BufferedOutputStream(new FileOutputStream(logFileName), 64));
            System.setOut(ps);
            System.setErr(ps);
        } catch (Exception ex) {
            LOGGER.error(ex, "Print Stream {}", ex.getLocalizedMessage());
        }

        JMenuBar menuBar = new JMenuBar();
        JMenu fileMenu = new JMenu();
        JMenu createMenu = new JMenu();
        JMenu loadMenu = new JMenu();

        fileMenu.setText(MESSAGES.getString("file"));
        fileMenu.setMnemonic('F');

        createMenu.setText(MESSAGES.getString("new"));
        createMenu.setMnemonic('N');

        loadMenu.setText(MESSAGES.getString("load"));
        loadMenu.setMnemonic('L');

        fileMenu.add(createMenu);
        fileMenu.add(loadMenu);

        menuBar.add(fileMenu);
        menuBar.setVisible(true);

        JMenuItem item = new JMenuItem(MESSAGES.getString("shortOperation"));
        item.setMnemonic('S');
        item.addActionListener(this::jMenuLoadShortOp_actionPerformed);
        loadMenu.add(item);

        item = new JMenuItem(MESSAGES.getString("longOperation"));
        item.setMnemonic('L');
        item.setEnabled(false);
        item.addActionListener(this::jMenuLoadLongOp_actionPerformed);
        loadMenu.add(item);

        item = new JMenuItem(MESSAGES.getString("specialOperation"));
        item.setMnemonic('p');
        item.setEnabled(false);
        item.addActionListener(this::jMenuLoadSpecialOp_actionPerformed);
        loadMenu.add(item);

        item = new JMenuItem(MESSAGES.getString("shortOperation"));
        item.setMnemonic('S');
        item.setEnabled(true);
        item.addActionListener(this::jMenuCreateShortOp_actionPerformed);
        createMenu.add(item);

        item = new JMenuItem(MESSAGES.getString("longOperation"));
        item.setMnemonic('L');
        item.setEnabled(false);
        item.addActionListener(this::jMenuCreateLongOp_actionPerformed);
        createMenu.add(item);

        item = new JMenuItem(MESSAGES.getString("specialOperation"));
        item.setMnemonic('p');
        item.setEnabled(false);
        item.addActionListener(this::jMenuCreateSpecialOp_actionPerformed);
        createMenu.add(item);

        item = new JMenuItem(MESSAGES.getString("save"));
        item.setMnemonic('S');
        item.addActionListener(event -> {
            if (currentOpType == OperationsDialog.SHORT_OP) {
                saveShortOperations();
            }
        });
        fileMenu.add(item);

        item = new JMenuItem(MESSAGES.getString("saveAs"));
        item.setMnemonic('A');
        item.addActionListener(this::jMenuSaveAsOp_actionPerformed);
        fileMenu.add(item);

        fileMenu.addSeparator();
        item = new JMenuItem(MESSAGES.getString("exit"));
        item.setMnemonic('X');
        item.addActionListener(event -> {
            if (changesMade) {
                int result = JOptionPane.showConfirmDialog(null,
                      MESSAGES.getString("changesHaveBeenMadeDoYou"),
                      MESSAGES.getString("exitWithoutSaving"),
                      JOptionPane.YES_NO_OPTION);
                if (result == JOptionPane.YES_OPTION) {
                    if (mwclient == null) {
                        System.exit(0);
                    } else {
                        dispose();
                    }
                }
            } else {
                if (mwclient == null) {
                    System.exit(0);
                } else {
                    dispose();
                }
            }
        });
        fileMenu.add(item);

        if (mwclient != null) {
            menuBar.add(createEditMenu());
        }

        setResizable(true);
        setSize(new Dimension(640, 480));
        setExtendedState(Frame.NORMAL);
        if (mwclient != null) {
            setTitle(String.format("%s(Integrated)", windowName));
        } else {
            setTitle(windowName);
        }

        /*
         * Check for the operations directories.
         * If they're missing, create them.
         */
        File shortDir = new File("./data/operations/short/");
        File longDir = new File("./data/operations/long/");
        File modDir = new File("./data/operations/modifiers/");
        try {
            if (!shortDir.exists() && shortDir.mkdirs()) {
                LOGGER.info("Made Short Dir...");
            }
            if (!longDir.exists() && longDir.mkdirs()) {
                LOGGER.info("Made Long Dir...");
            }
            if (!modDir.exists() && modDir.mkdirs()) {
                LOGGER.info("Made Mods Dir...");
            }
        } catch (Exception e) {
            LOGGER.error(e, "Error while creating operations directories.");
            System.exit(1);
        }

        // Set the actions to generate
        setJMenuBar(menuBar);

        // don't want any buttons have everything menu bar driven.
        Object[] options = {};

        // Create the pane containing the buttons
        pane = new JOptionPane(ConfigPane, JOptionPane.PLAIN_MESSAGE, JOptionPane.DEFAULT_OPTION, null, options, null);

        pane.setVisible(false);
        scrollPane = new JScrollPane(pane,
              ScrollPaneConstants.VERTICAL_SCROLLBAR_AS_NEEDED,
              ScrollPaneConstants.HORIZONTAL_SCROLLBAR_AS_NEEDED);
        contentPane = (JPanel) getContentPane();
        contentPane.setLayout(new BorderLayout());
        contentPane.add(scrollPane, BorderLayout.CENTER);
        repaint();
        setLocation(getLocation().x + 10, getLocation().y);
        addWindowListener(new WindowAdapter() {
            @Override
            public void windowClosing(WindowEvent evt) {
                boolean closeit = true;

                if (changesMade) {
                    int result = JOptionPane.showConfirmDialog(null,
                          MESSAGES.getString("changesWereBeenMadeDoYou"),
                          MESSAGES.getString("exitWithoutSaving"),
                          JOptionPane.YES_NO_OPTION);
                    closeit = result == JOptionPane.YES_OPTION;
                }

                if (closeit) {
                    if (mwclient != null) {
                        dispose();
                    } else {
                        System.exit(0);
                    }
                }
            }
        });

        // this.pack();
        setVisible(true);
    }

    @Override
    public void actionPerformed(ActionEvent e) {
        changesMade = true;
        if (!getTitle().contains("*")) {
            setTitle(String.format("%s*", getTitle()));
        }
    }

    public void jMenuLoadShortOp_actionPerformed(ActionEvent e) {
        currentOpType = OperationsDialog.SHORT_OP;

        if (!shortOpScreenCreated) {
            createShortOpPanel();
        }

        initShortOpVars();
        loadShortOp();
    }

    public void jMenuLoadLongOp_actionPerformed(ActionEvent e) {
        currentOpType = OperationsDialog.LONG_OP;
    }

    public void jMenuLoadSpecialOp_actionPerformed(ActionEvent e) {
        currentOpType = OperationsDialog.SPECIAL_OP;
    }

    public void jMenuCreateShortOp_actionPerformed(ActionEvent e) {
        taskName = JOptionPane.showInputDialog(null,
              MESSAGES.getString("operationName"),
              MESSAGES.getString("newOperationName"),
              JOptionPane.WARNING_MESSAGE);

        if ((taskName == null) || (taskName.isEmpty())) {
            return;
        }

        if (!shortOpScreenCreated) {
            createShortOpPanel();
        }

        defaultOperationInfo = new DefaultOperation();
        initShortOpVars();
        currentOpType = OperationsDialog.SHORT_OP;
        setTitle(String.format("%s (%s)", windowName, taskName));
        filePathName = String.format("./data/operations/short/%s.txt", taskName);

    }

    public void jMenuCreateLongOp_actionPerformed(ActionEvent e) {
        currentOpType = OperationsDialog.LONG_OP;
    }

    public void jMenuCreateSpecialOp_actionPerformed(ActionEvent e) {
        currentOpType = OperationsDialog.SPECIAL_OP;
    }

    public void jMenuSaveAsOp_actionPerformed(ActionEvent e) {
        FileDialog fDialog = new FileDialog(this, "Save Short Op As", FileDialog.SAVE);

        fDialog.setDirectory(filePathName);
        fDialog.setVisible(true);

        if (fDialog.getFile() != null) {
            filePathName = fDialog.getDirectory() + fDialog.getFile();
            taskName = fDialog.getFile().substring(0, fDialog.getFile().indexOf(".txt"));

            if (currentOpType == OperationsDialog.SHORT_OP) {
                saveShortOperations();
            }

            setTitle(String.format("%s (%s)", windowName, taskName));
            changesMade = false;
        }
    }

    public void createShortOpPanel() {

        // TAB PANELS (these are added to the root pane as tabs)
        JPanel rangePanel = new JPanel();// Ranges for the Op
        JPanel factionPanel = new JPanel();// Faction exclusions
        JPanel unitsPanel = new JPanel();// Unit mins and maxes for the op
        JPanel costsPanel = new JPanel();// Cost to attack or defend an op
        JPanel flagsPanel = new JPanel(); // Player flags
        JPanel unitRatiosPanel = new JPanel();

        JPanel playerPropertiesPanel = new JPanel();// mins/maxes for players if they can attack/defend an op
        JPanel scenarioPanel = new JPanel();// Arty/mines anything given to an attacker/defender besides their own units
        JPanel opResultsPanel = new JPanel();// who gets payed what and how much
        JPanel salvagePanel = new JPanel();// how the units are divide up
        JPanel newbieOpsPanel = new JPanel();// how to treat the new player in your life
        JPanel metaSetupPanel = new JPanel();// Set what your faction gets for this op. Land Units Components
        JPanel chickenLeechPanel = new JPanel();// Set up what happens to those that flee and those that don't pay attention to an attack.
        JPanel pilotExpPanel = new JPanel();// Set up how unit pilots will be reward for surviving.
        JPanel buildingsPanel = new JPanel();// Set up buildings for specific ops.
        JPanel victoryPanel = new JPanel();// Set up Victory Conditions.
        JPanel teamPanel = new JPanel();// Set up for Team games.
        JPanel deploymentPanel = new JPanel();// Set up game deployments.

        ConfigPane = new JTabbedPane();

        shortOpScreenCreated = true;

        /*
         * Operations Range
         *
         * Set up the Operations Range panel, which sets the max range for this operation
         */

        // give the path panel a box layout. its going to be smaller than some, so
        // we dont need flow-nested boxes
        JPanel rangesBox = new JPanel(new SpringLayout());
        JPanel rangesBox2 = new JPanel(new SpringLayout());
        JPanel rangesMasterBox = new JPanel();
        rangesMasterBox.setLayout(new BoxLayout(rangesMasterBox, BoxLayout.Y_AXIS));

        BaseTextField = new JTextField(5);
        rangesBox.add(new JLabel(MESSAGES.getString("operationColor"), SwingConstants.TRAILING));
        BaseTextField.setToolTipText(MESSAGES.getString("htmlOrHexColorForAn.toolTip"));
        BaseTextField.setName("OperationColor");
        rangesBox.add(BaseTextField);

        BaseTextField = new JTextField(5);
        rangesBox.add(new JLabel(MESSAGES.getString("operationRange"), SwingConstants.TRAILING));
        BaseTextField.setToolTipText(MESSAGES.getString("oneJump.toolTip"));
        BaseTextField.setName("OperationRange");
        rangesBox.add(BaseTextField);

        BaseTextField = new JTextField(5);
        rangesBox.add(new JLabel(MESSAGES.getString("toAttackOnWorld"), SwingConstants.TRAILING));
        BaseTextField.setToolTipText(
              MESSAGES.getString("minPercentNeededByAFaction.toolTip"));
        BaseTextField.setName("PercentageToAttackOnWorld");
        rangesBox.add(BaseTextField);

        BaseTextField = new JTextField(5);
        rangesBox.add(new JLabel(MESSAGES.getString("toAttackOffWorld"), SwingConstants.TRAILING));
        BaseTextField.setToolTipText(
              MESSAGES.getString("minPercentNeededByAFaction.toolTip2"));
        BaseTextField.setName("PercentageToAttackOffWorld");
        rangesBox.add(BaseTextField);

        BaseTextField = new JTextField(5);
        rangesBox.add(new JLabel(MESSAGES.getString("minOwned"), SwingConstants.TRAILING));
        BaseTextField.setToolTipText(MESSAGES.getString("minOwnedToUseAttackOn.toolTip"));
        BaseTextField.setName("MinPlanetOwnership");
        rangesBox.add(BaseTextField);

        BaseTextField = new JTextField(5);
        rangesBox.add(new JLabel(MESSAGES.getString("maxOwned"), SwingConstants.TRAILING));
        BaseTextField.setToolTipText(MESSAGES.getString("maxOwnedToUseAttackOn.toolTip"));
        BaseTextField.setName("MaxPlanetOwnership");
        rangesBox.add(BaseTextField);

        BaseTextField = new JTextField(5);
        rangesBox.add(new JLabel(MESSAGES.getString("allowedPlanetFlags"), SwingConstants.TRAILING));
        BaseTextField.setToolTipText(
              MESSAGES.getString("flagsThePlanetMustHaveTo.toolTip"));
        BaseTextField.setName("AllowPlanetFlags");
        rangesBox.add(BaseTextField);

        BaseTextField = new JTextField(5);
        rangesBox.add(new JLabel(MESSAGES.getString("disallowedPlanetFlags"), SwingConstants.TRAILING));
        BaseTextField.setToolTipText(
              MESSAGES.getString("flagsThePlanetCannotHaveFor.toolTip"));
        BaseTextField.setName("DisallowPlanetFlags");
        rangesBox.add(BaseTextField);

        BaseTextField = new JTextField(5);
        rangesBox.add(new JLabel(MESSAGES.getString("maxEloDifference"), SwingConstants.TRAILING));
        BaseTextField.setToolTipText(MESSAGES.getString("theMaxDifferenceInEloBetween.toolTip"));
        BaseTextField.setName("MaxELODifference");
        rangesBox.add(BaseTextField);

        BaseTextField = new JTextField(5);
        rangesBox.add(new JLabel(MESSAGES.getString("minSubfactionAccessLevel"), SwingConstants.TRAILING));
        BaseTextField.setToolTipText(MESSAGES.getString("yourSubfactionaccesslevelMustBeThisHigh.toolTip"));
        BaseTextField.setName("MinSubFactionAccessLevel");
        rangesBox.add(BaseTextField);

        BaseTextField = new JTextField(5);
        rangesBox.add(new JLabel(MESSAGES.getString("maxBvDifference"), SwingConstants.TRAILING));
        BaseTextField.setToolTipText(MESSAGES.getString("maxBvDifferenceBetweenAttackerAnd.toolTip"));
        BaseTextField.setName("MaxBVDifference");
        rangesBox.add(BaseTextField);

        BaseTextField = new JTextField(5);
        rangesBox.add(new JLabel(MESSAGES.getString("maxBvDifference2"), SwingConstants.TRAILING));
        BaseTextField.setToolTipText(
              MESSAGES.getString("doubleFieldMaxBvDifferenceBetween.toolTip"));
        BaseTextField.setName("MaxBVPercent");
        rangesBox.add(BaseTextField);

        BaseTextField = new JTextField(5);
        rangesBox.add(new JLabel(MESSAGES.getString("nightChance"), SwingConstants.TRAILING));
        BaseTextField.setToolTipText(MESSAGES.getString("chanceOperationWillOccurAtNight.toolTip"));
        BaseTextField.setName("NightChance");
        rangesBox.add(BaseTextField);

        BaseTextField = new JTextField(5);
        rangesBox.add(new JLabel(MESSAGES.getString("duskChance"), SwingConstants.TRAILING));
        BaseTextField.setToolTipText(MESSAGES.getString("chanceOperationWillOccurAtDusk.toolTip"));
        BaseTextField.setName("DuskChance");
        rangesBox.add(BaseTextField);

        BaseTextField = new JTextField(5);
        rangesBox.add(new JLabel(MESSAGES.getString("attackerBriefing"), SwingConstants.TRAILING));
        BaseTextField.setToolTipText(MESSAGES.getString("messageAttackerReceivesAfterLaunching.toolTip"));
        BaseTextField.setName("AttackerBriefing");
        rangesBox.add(BaseTextField);

        BaseTextField = new JTextField(5);
        rangesBox.add(new JLabel(MESSAGES.getString("defenderBriefing"), SwingConstants.TRAILING));
        BaseTextField.setToolTipText(MESSAGES.getString("messageDefenderReceivesAfterLaunching.toolTip"));
        BaseTextField.setName("DefenderBriefing");
        rangesBox.add(BaseTextField);

        BaseCheckBox = new JCheckBox(MESSAGES.getString("mustHaveFac"));
        BaseCheckBox.setToolTipText(
              MESSAGES.getString("ifCheckedAttackTypeMayOnly.toolTip"));
        BaseCheckBox.setName("OnlyAgainstFactoryWorlds");
        rangesBox2.add(BaseCheckBox);

        BaseCheckBox = new JCheckBox(MESSAGES.getString("mayNotHaveFac"));
        BaseCheckBox.setToolTipText(
              MESSAGES.getString("ifCheckedAttackTypeMayOnly.toolTip2"));
        BaseCheckBox.setName("OnlyAgainstNonFactoryWorlds");
        rangesBox2.add(BaseCheckBox);

        BaseCheckBox = new JCheckBox(MESSAGES.getString("mustHaveHome"));
        BaseCheckBox.setToolTipText(
              MESSAGES.getString("ifCheckedAttackTypeMayOnly.toolTip3"));
        BaseCheckBox.setName("OnlyAgainstHomeWorlds");
        rangesBox2.add(BaseCheckBox);

        BaseCheckBox = new JCheckBox(MESSAGES.getString("mayNotHaveHome"));
        BaseCheckBox.setToolTipText(
              MESSAGES.getString("ifCheckedAttackTypeMayOnly.toolTip4"));
        BaseCheckBox.setName("OnlyAgainstNonHomeWorlds");
        rangesBox2.add(BaseCheckBox);

        BaseCheckBox = new JCheckBox(MESSAGES.getString("realBlindDrop"));
        BaseCheckBox.setToolTipText(
              MESSAGES.getString("ifCheckedTheOperationWillPlay.toolTip"));
        BaseCheckBox.setName("RealBlindDrop");
        rangesBox2.add(BaseCheckBox);

        BaseCheckBox = new JCheckBox(MESSAGES.getString("reportOpToNewsFeed"));
        BaseCheckBox.setToolTipText(MESSAGES.getString("thisWillSendTheOpInfo.toolTip"));
        BaseCheckBox.setName("ReportOpToNewsFeed");
        rangesBox2.add(BaseCheckBox);

        BaseCheckBox = new JCheckBox(MESSAGES.getString("doesnTCountTowardPp"));
        BaseCheckBox.setToolTipText(MESSAGES.getString("armiesThatAreOnlyLegalFor.toolTip"));
        BaseCheckBox.setName("DoesNotCountForPP");
        rangesBox2.add(BaseCheckBox);

        BaseCheckBox = new JCheckBox(MESSAGES.getString("forbidCounterattacks"));
        BaseCheckBox.setToolTipText(
              MESSAGES.getString("checkToStopPlayersFromUsing.toolTip"));
        BaseCheckBox.setName("ForbidCounterAttacks");
        rangesBox2.add(BaseCheckBox);

        BaseCheckBox = new JCheckBox(MESSAGES.getString("afrOnly"));
        BaseCheckBox.setToolTipText(MESSAGES.getString("checkToStopPlayersOnActive.toolTip"));
        BaseCheckBox.setName("OnlyAllowedFromReserve");
        rangesBox2.add(BaseCheckBox);

        BaseCheckBox = new JCheckBox(MESSAGES.getString("activeOnly"));
        BaseCheckBox.setToolTipText(MESSAGES.getString("checkToStopPlayersOnReserve.toolTip"));
        BaseCheckBox.setName("OnlyAllowedFromActive");
        rangesBox2.add(BaseCheckBox);

        BaseCheckBox = new JCheckBox(MESSAGES.getString("debugOp"));
        BaseCheckBox.setToolTipText(
              MESSAGES.getString("thisWillHelpSendDebugMessage.toolTip"));
        BaseCheckBox.setName("DebugOp");
        rangesBox2.add(BaseCheckBox);

        BaseCheckBox = new JCheckBox(MESSAGES.getString("individualInitiative"));
        BaseCheckBox.setToolTipText(MESSAGES.getString("setIndividualInitiativeForMegamekGames.toolTip"));
        BaseCheckBox.setName("IndividualInit");
        rangesBox2.add(BaseCheckBox);

        //Baruk Khazad! - 20151003 - a new checkbox
        BaseCheckBox = new JCheckBox(MESSAGES.getString("defenderIgnoresMinOwned"));
        BaseCheckBox.setToolTipText(
              MESSAGES.getString("ifDefenderOwnsSomeOfThe.toolTip"));
        BaseCheckBox.setName("MinPlanetOwnershipIgnoredByDefender");
        rangesBox2.add(BaseCheckBox);

        // finalize layout.
        SpringLayoutHelper.setupSpringGrid(rangesBox, 4);
        SpringLayoutHelper.setupSpringGrid(rangesBox2, 3);

        rangesMasterBox.add(rangesBox);
        rangesMasterBox.add(rangesBox2);
        rangePanel.add(rangesMasterBox);

        /*
         * Operations FACTIONS
         *
         * Faction panel, which allows Admins to limit which
         * factions have access to certain attack and defense
         * types.
         */
        JPanel factionsBox = new JPanel(new SpringLayout());

        JPanel factionsMasterBox = new JPanel();
        factionsMasterBox.setLayout(new BoxLayout(factionsMasterBox, BoxLayout.Y_AXIS));

        BaseTextField = new JTextField(5);
        factionsBox.add(new JLabel(MESSAGES.getString("legalAttackFactions"), SwingConstants.TRAILING));
        BaseTextField.setToolTipText(
              MESSAGES.getString("factionsWhichMayUseThisAttack.toolTip"));
        BaseTextField.setName("LegalAttackFactions");
        factionsBox.add(BaseTextField);

        BaseTextField = new JTextField(5);
        factionsBox.add(new JLabel(MESSAGES.getString("illegalAttackFactions"), SwingConstants.TRAILING));
        BaseTextField.setToolTipText(
              MESSAGES.getString("factionsWhichMayNotUseThis.toolTip"));
        BaseTextField.setName("IllegalAttackFactions");
        factionsBox.add(BaseTextField);

        BaseTextField = new JTextField(5);
        factionsBox.add(new JLabel(MESSAGES.getString("legalDefenseFactions"), SwingConstants.TRAILING));
        BaseTextField.setToolTipText(
              MESSAGES.getString("factionsWhichMayDefendAgainstThis.toolTip"));
        BaseTextField.setName("LegalDefendFactions");
        factionsBox.add(BaseTextField);

        BaseTextField = new JTextField(5);
        factionsBox.add(new JLabel(MESSAGES.getString("illegalDefenseFactions"), SwingConstants.TRAILING));
        BaseTextField.setToolTipText(
              MESSAGES.getString("factionsWhichMayNotDefendThis.toolTip"));
        BaseTextField.setName("IllegalDefendFactions");
        factionsBox.add(BaseTextField);

        // finalize layout. 2 label/box pairs - 2 rows
        SpringLayoutHelper.setupSpringGrid(factionsBox, 4);

        factionsMasterBox.add(factionsBox);
        factionPanel.add(factionsMasterBox);

        /*
         * Operations Units
         *
         * Set up the Operations Unit panel, Sets the min/max BV speed Movement and
         * other types for the Units allow in an operation.
         *
         */

        // give the path panel a box layout. its going to be smaller than some, so
        // we dont need flow-nested boxes
        JPanel unitBox = new JPanel();
        JPanel masterBox = new JPanel();

        unitBox.setLayout(new BoxLayout(unitBox, BoxLayout.X_AXIS));
        masterBox.setLayout(new BoxLayout(masterBox, BoxLayout.Y_AXIS));

        JPanel attackerBox = new JPanel();
        attackerBox.setLayout(new BoxLayout(attackerBox, BoxLayout.Y_AXIS));
        JPanel defenderBox = new JPanel();
        defenderBox.setLayout(new BoxLayout(defenderBox, BoxLayout.Y_AXIS));

        JPanel spreadPanel = new JPanel(new SpringLayout());

        JPanel attackerPanel = new JPanel(new SpringLayout());
        JPanel attackerCBoxPanel = new JPanel(new SpringLayout());

        JPanel defenderPanel = new JPanel(new SpringLayout());
        JPanel defenderCBoxPanel = new JPanel(new SpringLayout());

        // universal options
        BaseCheckBox = new JCheckBox(MESSAGES.getString("protoGrouping"));
        BaseCheckBox.setToolTipText(
              MESSAGES.getString("ifEnabledProtomeksMustBeMoved.toolTip"));
        BaseCheckBox.setName("ProtosMustbeGrouped");
        spreadPanel.add(BaseCheckBox);

        BaseCheckBox = new JCheckBox(MESSAGES.getString("mulArmiesOnly"));
        BaseCheckBox.setToolTipText(
              MESSAGES.getString("ifEnabledPlayersCanGoActive.toolTip"));
        BaseCheckBox.setName("MULArmiesOnly");
        spreadPanel.add(BaseCheckBox);

        BaseCheckBox = new JCheckBox(MESSAGES.getString("countVehiclesInSpread"));
        BaseCheckBox.setToolTipText(MESSAGES.getString("ifTrueVehiclesAreIncludedWhen.toolTip"));
        BaseCheckBox.setName("CountVehsForSpread");
        spreadPanel.add(BaseCheckBox);

        BaseCheckBox = new JCheckBox(MESSAGES.getString("countAerospaceInSpread"));
        BaseCheckBox.setToolTipText(MESSAGES.getString("ifTrueAerospaceAreIncludedWhen.toolTip"));
        BaseCheckBox.setName("CountAerosForSpread");
        spreadPanel.add(BaseCheckBox);

        BaseCheckBox = new JCheckBox(MESSAGES.getString("countProtomeksInSpread"));
        BaseCheckBox.setToolTipText(MESSAGES.getString("ifTrueProtomeksAreIncludedWhen.toolTip"));
        BaseCheckBox.setName("CountProtosForSpread");
        spreadPanel.add(BaseCheckBox);

        BaseCheckBox = new JCheckBox(MESSAGES.getString("countInfInSpread"));
        BaseCheckBox.setToolTipText(
              MESSAGES.getString("ifTrueInfantryAndBaAre.toolTip"));
        BaseCheckBox.setName("CountInfForSpread");
        spreadPanel.add(BaseCheckBox);

        BaseCheckBox = new JCheckBox(MESSAGES.getString("ignorePilotForBvSpread"));
        BaseCheckBox.setToolTipText(MESSAGES.getString("ifTruePilotLevelsWillBe.toolTip"));
        BaseCheckBox.setName("IgnorePilotsForBVSpread");
        spreadPanel.add(BaseCheckBox);

        BaseCheckBox = new JCheckBox(MESSAGES.getString("enforceTechBaseRatios"));
        BaseCheckBox.setToolTipText(MESSAGES.getString("ifTrueLimitedClanTechPer.toolTip"));
        BaseCheckBox.setName("UseClanEquipmentRatios");
        spreadPanel.add(BaseCheckBox);

        BaseCheckBox = new JCheckBox(MESSAGES.getString("ignoreSupportUnitDesignation"));
        BaseCheckBox.setToolTipText(
              MESSAGES.getString("ifTrueSupportUnitsWillBe.toolTip"));
        BaseCheckBox.setName("CountSupportUnits");
        spreadPanel.add(BaseCheckBox);

        BaseCheckBox = new JCheckBox(MESSAGES.getString("countSupportUnitsInSpread"));
        BaseCheckBox.setToolTipText(MESSAGES.getString("ifTrueProtomeksAreIncludedWhen.toolTip"));
        BaseCheckBox.setName("CountSupportUnitsForSpread");
        spreadPanel.add(BaseCheckBox);

        //spreadPanel.add(new JLabel(" "));


        BaseTextField = new JTextField(5);
        spreadPanel.add(new JLabel(MESSAGES.getString("rePodOmniToBase"), SwingConstants.TRAILING));
        BaseTextField.setToolTipText(
              MESSAGES.getString("stringOmniSThatWhereUsed.toolTip"));
        BaseTextField.setName("RepodOmniUnitsToBase");
        spreadPanel.add(BaseTextField);

        SpringLayoutHelper.setupSpringGrid(spreadPanel, 2);

        // attacker box stuff
        BaseCheckBox = new JCheckBox(MESSAGES.getString("allowMeks"));
        BaseCheckBox.setToolTipText(MESSAGES.getString("allowMeksInThisOperationFor.toolTip"));
        BaseCheckBox.setName("AttackerAllowedMeks");
        attackerCBoxPanel.add(BaseCheckBox);

        BaseCheckBox = new JCheckBox(MESSAGES.getString("allowVehicles"));
        BaseCheckBox.setToolTipText(MESSAGES.getString("allowVehiclesInThisOperationFor.toolTip"));
        BaseCheckBox.setName("AttackerAllowedVehs");
        attackerCBoxPanel.add(BaseCheckBox);

        BaseCheckBox = new JCheckBox(MESSAGES.getString("allowAero"));
        BaseCheckBox.setToolTipText(MESSAGES.getString("allowAerospaceInThisOperationFor.toolTip"));
        BaseCheckBox.setName("AttackerAllowedAeros");
        attackerCBoxPanel.add(BaseCheckBox);

        BaseCheckBox = new JCheckBox(MESSAGES.getString("allowInf"));
        BaseCheckBox.setToolTipText(MESSAGES.getString("allowInfantryInThisOperationFor.toolTip"));
        BaseCheckBox.setName("AttackerAllowedInf");
        attackerCBoxPanel.add(BaseCheckBox);

        BaseCheckBox = new JCheckBox(MESSAGES.getString("poweredInf"));
        BaseCheckBox.setToolTipText(
              MESSAGES.getString("overridesAllowInfantryAndAllowsBa.toolTip"));
        BaseCheckBox.setName("AttackerPoweredInfAllowed");
        attackerCBoxPanel.add(BaseCheckBox);

        BaseCheckBox = new JCheckBox(MESSAGES.getString("standardInf"));
        BaseCheckBox.setToolTipText(
              MESSAGES.getString("overridesAllowInfantryAndAllowsFoot.toolTip"));
        BaseCheckBox.setName("AttackerStandardInfAllowed");
        attackerCBoxPanel.add(BaseCheckBox);

        BaseCheckBox = new JCheckBox(MESSAGES.getString("omnimeksOnly"));
        BaseCheckBox.setToolTipText(MESSAGES.getString("attackersMeksMustBeOmnimeks.toolTip"));
        BaseCheckBox.setName("AttackerOmniMeksOnly");
        attackerCBoxPanel.add(BaseCheckBox);

        SpringLayoutHelper.setupSpringGrid(attackerCBoxPanel, 2);

        BaseTextField = new JTextField(5);
        attackerPanel.add(new JLabel(MESSAGES.getString("maxBv"), SwingConstants.TRAILING));
        BaseTextField.setToolTipText(MESSAGES.getString("maxBvForTheAttackersArmy.toolTip"));
        BaseTextField.setName("MaxAttackerBV");
        attackerPanel.add(BaseTextField);

        BaseTextField = new JTextField(5);
        attackerPanel.add(new JLabel(MESSAGES.getString("minBv"), SwingConstants.TRAILING));
        BaseTextField.setToolTipText(MESSAGES.getString("minBvForTheAttackersArmy.toolTip"));
        BaseTextField.setName("MinAttackerBV");
        attackerPanel.add(BaseTextField);

        BaseTextField = new JTextField(5);
        attackerPanel.add(new JLabel(MESSAGES.getString("maxMeks"), SwingConstants.TRAILING));
        BaseTextField.setToolTipText(MESSAGES.getString("maxNumberOfMeksInThe.toolTip"));
        BaseTextField.setName("MaxAttackerMeks");
        attackerPanel.add(BaseTextField);

        BaseTextField = new JTextField(5);
        attackerPanel.add(new JLabel(MESSAGES.getString("minMeks"), SwingConstants.TRAILING));
        BaseTextField.setToolTipText(MESSAGES.getString("minNumberOfMeksInThe.toolTip"));
        BaseTextField.setName("MinAttackerMeks");
        attackerPanel.add(BaseTextField);

        BaseTextField = new JTextField(5);
        attackerPanel.add(new JLabel(MESSAGES.getString("maxVehicles"), SwingConstants.TRAILING));
        BaseTextField.setToolTipText(MESSAGES.getString("maxNumberOfVehiclesInThe.toolTip"));
        BaseTextField.setName("MaxAttackerVehicles");
        attackerPanel.add(BaseTextField);

        BaseTextField = new JTextField(5);
        attackerPanel.add(new JLabel(MESSAGES.getString("minVehicles"), SwingConstants.TRAILING));
        BaseTextField.setToolTipText(MESSAGES.getString("minNumberOfVehiclesInThe.toolTip"));
        BaseTextField.setName("MinAttackerVehicles");
        attackerPanel.add(BaseTextField);

        BaseTextField = new JTextField(5);
        attackerPanel.add(new JLabel(MESSAGES.getString("maxAero"), SwingConstants.TRAILING));
        BaseTextField.setToolTipText(MESSAGES.getString("maxNumberOfAeroInThe.toolTip"));
        BaseTextField.setName("MaxAttackerAero");
        attackerPanel.add(BaseTextField);

        BaseTextField = new JTextField(5);
        attackerPanel.add(new JLabel(MESSAGES.getString("minAero"), SwingConstants.TRAILING));
        BaseTextField.setToolTipText(MESSAGES.getString("minNumberOfAeroInThe.toolTip"));
        BaseTextField.setName("MinAttackerAero");
        attackerPanel.add(BaseTextField);

        BaseTextField = new JTextField(5);
        attackerPanel.add(new JLabel(MESSAGES.getString("maxNonInfantry"), SwingConstants.TRAILING));
        BaseTextField.setToolTipText(
              MESSAGES.getString("maxNumberOfNonInfantryIn.toolTip"));
        BaseTextField.setName("MaxAttackerNonInfantry");
        attackerPanel.add(BaseTextField);

        BaseTextField = new JTextField(5);
        attackerPanel.add(new JLabel(MESSAGES.getString("minNonInfantry"), SwingConstants.TRAILING));
        BaseTextField.setToolTipText(
              MESSAGES.getString("minNumberOfNonInfantryIn.toolTip"));
        BaseTextField.setName("MinAttackerNonInfantry");
        attackerPanel.add(BaseTextField);

        BaseTextField = new JTextField(5);
        attackerPanel.add(new JLabel(MESSAGES.getString("maxInfantry"), SwingConstants.TRAILING));
        BaseTextField.setToolTipText(
              MESSAGES.getString("maxNumberOfInfantryInThe.toolTip"));
        BaseTextField.setName("MaxAttackerInfantry");
        attackerPanel.add(BaseTextField);

        BaseTextField = new JTextField(5);
        attackerPanel.add(new JLabel(MESSAGES.getString("minInfantry"), SwingConstants.TRAILING));
        BaseTextField.setToolTipText(
              MESSAGES.getString("minNumberOfInfantryInThe.toolTip"));
        BaseTextField.setName("MinAttackerInfantry");
        attackerPanel.add(BaseTextField);

        BaseTextField = new JTextField(5);
        attackerPanel.add(new JLabel(MESSAGES.getString("minWalk"), SwingConstants.TRAILING));
        BaseTextField.setToolTipText(
              MESSAGES.getString("minNumberOfMovementPointsI.toolTip"));
        BaseTextField.setName("MinAttackerWalk");
        attackerPanel.add(BaseTextField);

        /* padding to get both jump fields on the same line. Can be replaced with content */
        attackerPanel.add(new JLabel(" "));
        attackerPanel.add(new JLabel(" "));

        BaseTextField = new JTextField(5);
        attackerPanel.add(new JLabel(MESSAGES.getString("minJump"), SwingConstants.TRAILING));
        BaseTextField.setToolTipText(
              MESSAGES.getString("minNumberOfJumpPointsThat.toolTip"));
        BaseTextField.setName("MinAttackerJump");
        attackerPanel.add(BaseTextField);

        BaseTextField = new JTextField(5);
        attackerPanel.add(new JLabel(MESSAGES.getString("maxJump"), SwingConstants.TRAILING));
        BaseTextField.setToolTipText(
              MESSAGES.getString("maxNumberOfJumpPointsThat.toolTip"));
        BaseTextField.setName("MaxAttackerJump");
        attackerPanel.add(BaseTextField);

        BaseTextField = new JTextField(5);
        attackerPanel.add(new JLabel(MESSAGES.getString("maxUnitTons"), SwingConstants.TRAILING));
        BaseTextField.setToolTipText(MESSAGES.getString("maxTonsAnyUnitInThe.toolTip"));
        BaseTextField.setName("MaxAttackerUnitTonnage");
        attackerPanel.add(BaseTextField);

        BaseTextField = new JTextField(5);
        attackerPanel.add(new JLabel(MESSAGES.getString("minUnitTons"), SwingConstants.TRAILING));
        BaseTextField.setToolTipText(MESSAGES.getString("minTonsAnyUnitInThe.toolTip"));
        BaseTextField.setName("MinAttackerUnitTonnage");
        attackerPanel.add(BaseTextField);

        BaseTextField = new JTextField(5);
        attackerPanel.add(new JLabel(MESSAGES.getString("maxTotalTons"), SwingConstants.TRAILING));
        BaseTextField.setToolTipText(MESSAGES.getString("maxTotalTonnageForAnArmy.toolTip"));
        BaseTextField.setName("MaxTotalAttackerTonnage");
        attackerPanel.add(BaseTextField);

        BaseTextField = new JTextField(5);
        attackerPanel.add(new JLabel(MESSAGES.getString("minTotalTons"), SwingConstants.TRAILING));
        BaseTextField.setToolTipText(MESSAGES.getString("minTotalTonnageForAnArmy.toolTip"));
        BaseTextField.setName("MinTotalAttackerTonnage");
        attackerPanel.add(BaseTextField);

        BaseTextField = new JTextField(5);
        attackerPanel.add(new JLabel(MESSAGES.getString("maxUnitBv"), SwingConstants.TRAILING));
        BaseTextField.setToolTipText(MESSAGES.getString("minTonsAnyUnitInThe.toolTip"));
        BaseTextField.setName("MaxAttackerUnitBV");
        attackerPanel.add(BaseTextField);

        BaseTextField = new JTextField(5);
        attackerPanel.add(new JLabel(MESSAGES.getString("minUnitBv"), SwingConstants.TRAILING));
        BaseTextField.setToolTipText(MESSAGES.getString("minTonsAnyUnitInThe.toolTip"));
        BaseTextField.setName("MinAttackerUnitBV");
        attackerPanel.add(BaseTextField);

        BaseTextField = new JTextField(5);
        attackerPanel.add(new JLabel(MESSAGES.getString("maxBvSpread"), SwingConstants.TRAILING));
        BaseTextField.setToolTipText(
              MESSAGES.getString("maxBvDifferenceBetweenTheHighest.toolTip"));
        BaseTextField.setName("MaxAttackerUnitBVSpread");
        attackerPanel.add(BaseTextField);

        BaseTextField = new JTextField(5);
        attackerPanel.add(new JLabel(MESSAGES.getString("minBvSpread"), SwingConstants.TRAILING));
        BaseTextField.setToolTipText(MESSAGES.getString("minBvDifferenceBetweenTheHighest.toolTip"));
        BaseTextField.setName("MinAttackerUnitBVSpread");
        attackerPanel.add(BaseTextField);

        attackerPanel.add(new JLabel(MESSAGES.getString("useBvSpread"), SwingConstants.TRAILING));
        BaseCheckBox = new JCheckBox();
        BaseCheckBox.setToolTipText(MESSAGES.getString("bvSpreadWillBeAOf.toolTip"));
        BaseCheckBox.setName("AttackerUsePercentageBVSpread");
        attackerPanel.add(BaseCheckBox);

        BaseTextField = new JTextField(5);
        attackerPanel.add(new JLabel(MESSAGES.getString("bvSpread"), SwingConstants.TRAILING));
        BaseTextField.setToolTipText(MESSAGES.getString("ofArmySBvAllowed.toolTip"));
        BaseTextField.setName("AttackerBVSpreadPercent");
        attackerPanel.add(BaseTextField);

        BaseTextField = new JTextField(5);
        attackerPanel.add(new JLabel(MESSAGES.getString("highestPilotSkill"), SwingConstants.TRAILING));
        BaseTextField.setToolTipText(
              MESSAGES.getString("highestTotalSkillGunneryPilotingThat.toolTip"));
        BaseTextField.setName("HighestAttackerPilotSkillTotal");
        attackerPanel.add(BaseTextField);

        BaseTextField = new JTextField(5);
        attackerPanel.add(new JLabel(MESSAGES.getString("lowestPilotSkill"), SwingConstants.TRAILING));
        BaseTextField.setToolTipText(
              MESSAGES.getString("lowestTotalSkillGunneryPilotingThat.toolTip"));
        BaseTextField.setName("LowestAttackerPilotSkillTotal");
        attackerPanel.add(BaseTextField);

        BaseTextField = new JTextField(5);
        attackerPanel.add(new JLabel(MESSAGES.getString("highestPiloting"), SwingConstants.TRAILING));
        BaseTextField.setToolTipText(
              MESSAGES.getString("highestPilotingThatAnAttackingUnits.toolTip"));
        BaseTextField.setName("HighestAttackerPiloting");
        attackerPanel.add(BaseTextField);

        BaseTextField = new JTextField(5);
        attackerPanel.add(new JLabel(MESSAGES.getString("lowestPiloting"), SwingConstants.TRAILING));
        BaseTextField.setToolTipText(
              MESSAGES.getString("lowestPilotingThatAnAttackingUnits.toolTip"));
        BaseTextField.setName("LowestAttackerPiloting");
        attackerPanel.add(BaseTextField);

        BaseTextField = new JTextField(5);
        attackerPanel.add(new JLabel(MESSAGES.getString("highestGunnery"), SwingConstants.TRAILING));
        BaseTextField.setToolTipText(
              MESSAGES.getString("highestGunneryThatAnAttackingUnits.toolTip"));
        BaseTextField.setName("HighestAttackerGunnery");
        attackerPanel.add(BaseTextField);

        BaseTextField = new JTextField(5);
        attackerPanel.add(new JLabel(MESSAGES.getString("lowestGunnery"), SwingConstants.TRAILING));
        BaseTextField.setToolTipText(
              MESSAGES.getString("lowestGunneryThatAnAttackingUnits.toolTip"));
        BaseTextField.setName("LowestAttackerGunnery");
        attackerPanel.add(BaseTextField);

        BaseTextField = new JTextField(5);
        attackerPanel.add(new JLabel(MESSAGES.getString("averageArmySkillMax"), SwingConstants.TRAILING));
        BaseTextField.setToolTipText(
              MESSAGES.getString("maxAveragePilotingSkillsAAttacking.toolTip"));
        BaseTextField.setName("AttackerAverageArmySkillMax");
        attackerPanel.add(BaseTextField);

        BaseTextField = new JTextField(5);
        attackerPanel.add(new JLabel(MESSAGES.getString("averageArmySkillMin"), SwingConstants.TRAILING));
        BaseTextField.setToolTipText(
              MESSAGES.getString("minAveragePilotingSkillsAAttacking.toolTip"));
        BaseTextField.setName("AttackerAverageArmySkillMin");
        attackerPanel.add(BaseTextField);

        BaseTextField = new JTextField(5);
        attackerPanel.add(new JLabel(MESSAGES.getString("minClanTechPercent"), SwingConstants.TRAILING));
        BaseTextField.setToolTipText(MESSAGES.getString("minimumPercentOfAnArmyThat.toolTip"));
        BaseTextField.setName("AttackerMinClanEquipmentPercent");
        attackerPanel.add(BaseTextField);

        BaseTextField = new JTextField(5);
        attackerPanel.add(new JLabel(MESSAGES.getString("maxClanTechPercent"), SwingConstants.TRAILING));
        BaseTextField.setToolTipText(MESSAGES.getString("maximumPercentOfAnArmyThat.toolTip"));
        BaseTextField.setName("AttackerMaxClanEquipmentPercent");
        attackerPanel.add(BaseTextField);

        BaseTextField = new JTextField(5);
        attackerPanel.add(new JLabel(MESSAGES.getString("minSupportUnits"), SwingConstants.TRAILING));
        BaseTextField.setToolTipText(MESSAGES.getString("minimumNumberOfSupportUnits.toolTip"));
        BaseTextField.setName("MinAttackerSupportUnits");
        attackerPanel.add(BaseTextField);

        BaseTextField = new JTextField(5);
        attackerPanel.add(new JLabel(MESSAGES.getString("maxSupportUnits"), SwingConstants.TRAILING));
        BaseTextField.setToolTipText(MESSAGES.getString("maximumNumberOfSupportUnits.toolTip"));
        BaseTextField.setName("MaxAttackerSupportUnits");
        attackerPanel.add(BaseTextField);

        BaseTextField = new JTextField(5);
        attackerPanel.add(new JLabel(MESSAGES.getString("minNonSupportUnits"), SwingConstants.TRAILING));
        BaseTextField.setToolTipText(MESSAGES.getString("minimumNumberOfNonSupportUnits.toolTip"));
        BaseTextField.setName("MinAttackerNonSupportUnits");
        attackerPanel.add(BaseTextField);

        BaseTextField = new JTextField(5);
        attackerPanel.add(new JLabel(MESSAGES.getString("maxNonSupportUnits"), SwingConstants.TRAILING));
        BaseTextField.setToolTipText(MESSAGES.getString("maximumNumberOfNonSupportUnits.toolTip"));
        BaseTextField.setName("MaxAttackerNonSupportUnits");
        attackerPanel.add(BaseTextField);

        SpringLayoutHelper.setupSpringGrid(attackerPanel, 4);

        BaseCheckBox = new JCheckBox(MESSAGES.getString("allowMeks"));
        BaseCheckBox.setToolTipText(MESSAGES.getString("allowDefenderToUseMeksIn.toolTip"));
        BaseCheckBox.setName("DefenderAllowedMeks");
        defenderCBoxPanel.add(BaseCheckBox);

        BaseCheckBox = new JCheckBox(MESSAGES.getString("allowVehicles"));
        BaseCheckBox.setToolTipText(MESSAGES.getString("allowDefenderToUseVehiclesIn.toolTip"));
        BaseCheckBox.setName("DefenderAllowedVehs");
        defenderCBoxPanel.add(BaseCheckBox);

        BaseCheckBox = new JCheckBox(MESSAGES.getString("allowAero"));
        BaseCheckBox.setToolTipText(MESSAGES.getString("allowDefenderToUseAerospaceIn.toolTip"));
        BaseCheckBox.setName("DefenderAllowedAeros");
        defenderCBoxPanel.add(BaseCheckBox);

        BaseCheckBox = new JCheckBox(MESSAGES.getString("allowInf"));
        BaseCheckBox.setToolTipText(MESSAGES.getString("allowDefenderToUseInfantryIn.toolTip"));
        BaseCheckBox.setName("DefenderAllowedInf");
        defenderCBoxPanel.add(BaseCheckBox);

        BaseCheckBox = new JCheckBox(MESSAGES.getString("poweredInf"));
        BaseCheckBox.setToolTipText(
              MESSAGES.getString("overridesAllowInfantryAndAllowsBa.toolTip"));
        BaseCheckBox.setName("DefenderPoweredInfAllowed");
        defenderCBoxPanel.add(BaseCheckBox);

        BaseCheckBox = new JCheckBox(MESSAGES.getString("standardInf"));
        BaseCheckBox.setToolTipText(
              MESSAGES.getString("overridesAllowInfantryAndAllowsFoot.toolTip"));
        BaseCheckBox.setName("DefenderStandardInfAllowed");
        defenderCBoxPanel.add(BaseCheckBox);

        BaseCheckBox = new JCheckBox(MESSAGES.getString("omnimeksOnly"));
        BaseCheckBox.setToolTipText(MESSAGES.getString("defendersMeksMustBeOmnimeks.toolTip"));
        BaseCheckBox.setName("DefenderOmniMeksOnly");
        defenderCBoxPanel.add(BaseCheckBox);

        SpringLayoutHelper.setupSpringGrid(defenderCBoxPanel, 2);

        BaseTextField = new JTextField(5);
        defenderPanel.add(new JLabel(MESSAGES.getString("maxBv"), SwingConstants.TRAILING));
        BaseTextField.setToolTipText(MESSAGES.getString("maxBvTheDefendersArmyCan.toolTip"));
        BaseTextField.setName("MaxDefenderBV");
        defenderPanel.add(BaseTextField);

        BaseTextField = new JTextField(5);
        defenderPanel.add(new JLabel(MESSAGES.getString("minBv"), SwingConstants.TRAILING));
        BaseTextField.setToolTipText(MESSAGES.getString("minBvTheDefendersArmyCan.toolTip"));
        BaseTextField.setName("MinDefenderBV");
        defenderPanel.add(BaseTextField);

        BaseTextField = new JTextField(5);
        defenderPanel.add(new JLabel(MESSAGES.getString("maxMeks"), SwingConstants.TRAILING));
        BaseTextField.setToolTipText(MESSAGES.getString("maxNumberOfMeksADefender.toolTip"));
        BaseTextField.setName("MaxDefenderMeks");
        defenderPanel.add(BaseTextField);

        BaseTextField = new JTextField(5);
        defenderPanel.add(new JLabel(MESSAGES.getString("minMeks"), SwingConstants.TRAILING));
        BaseTextField.setToolTipText(MESSAGES.getString("minNumberOfMeksADefender.toolTip"));
        BaseTextField.setName("MinDefenderMeks");
        defenderPanel.add(BaseTextField);

        BaseTextField = new JTextField(5);
        defenderPanel.add(new JLabel(MESSAGES.getString("maxVehicles"), SwingConstants.TRAILING));
        BaseTextField.setToolTipText(MESSAGES.getString("maxNumberOfVehiclesADefender.toolTip"));
        BaseTextField.setName("MaxDefenderVehicles");
        defenderPanel.add(BaseTextField);

        BaseTextField = new JTextField(5);
        defenderPanel.add(new JLabel(MESSAGES.getString("minVehicles"), SwingConstants.TRAILING));
        BaseTextField.setToolTipText(MESSAGES.getString("minNumberOfVehiclesADefender.toolTip"));
        BaseTextField.setName("MinDefenderVehicles");
        defenderPanel.add(BaseTextField);

        BaseTextField = new JTextField(5);
        defenderPanel.add(new JLabel(MESSAGES.getString("maxAero"), SwingConstants.TRAILING));
        BaseTextField.setToolTipText(MESSAGES.getString("maxNumberOfAeroADefender.toolTip"));
        BaseTextField.setName("MaxDefenderAero");
        defenderPanel.add(BaseTextField);

        BaseTextField = new JTextField(5);
        defenderPanel.add(new JLabel(MESSAGES.getString("minAero"), SwingConstants.TRAILING));
        BaseTextField.setToolTipText(MESSAGES.getString("minNumberOfAeroADefender.toolTip"));
        BaseTextField.setName("MinDefenderAero");
        defenderPanel.add(BaseTextField);

        BaseTextField = new JTextField(5);
        defenderPanel.add(new JLabel(MESSAGES.getString("maxNonInfantry"), SwingConstants.TRAILING));
        BaseTextField.setToolTipText(
              MESSAGES.getString("maxNumberOfNonInfantryA.toolTip"));
        BaseTextField.setName("MaxDefenderNonInfantry");
        defenderPanel.add(BaseTextField);

        BaseTextField = new JTextField(5);
        defenderPanel.add(new JLabel(MESSAGES.getString("minNonInfantry"), SwingConstants.TRAILING));
        BaseTextField.setToolTipText(
              MESSAGES.getString("minNumberOfNonInfantryA.toolTip"));
        BaseTextField.setName("MinDefenderNonInfantry");
        defenderPanel.add(BaseTextField);

        BaseTextField = new JTextField(5);
        defenderPanel.add(new JLabel(MESSAGES.getString("maxInfantry"), SwingConstants.TRAILING));
        BaseTextField.setToolTipText(
              MESSAGES.getString("maxNumberOfInfantryADefender.toolTip"));
        BaseTextField.setName("MaxDefenderInfantry");
        defenderPanel.add(BaseTextField);

        BaseTextField = new JTextField(5);
        defenderPanel.add(new JLabel(MESSAGES.getString("minInfantry"), SwingConstants.TRAILING));
        BaseTextField.setToolTipText(
              MESSAGES.getString("minNumberOfInfantryADefender.toolTip"));
        BaseTextField.setName("MinDefenderInfantry");
        defenderPanel.add(BaseTextField);

        BaseTextField = new JTextField(5);
        defenderPanel.add(new JLabel(MESSAGES.getString("minWalk"), SwingConstants.TRAILING));
        BaseTextField.setToolTipText(
              MESSAGES.getString("minNumberOfMovementPointsI.toolTip2"));
        BaseTextField.setName("MinDefenderWalk");
        defenderPanel.add(BaseTextField);

        /* padding to get both jump fields on the same line. Can be replaced with content */
        defenderPanel.add(new JLabel(" "));
        defenderPanel.add(new JLabel(" "));

        BaseTextField = new JTextField(5);
        defenderPanel.add(new JLabel(MESSAGES.getString("minJump"), SwingConstants.TRAILING));
        BaseTextField.setToolTipText(
              MESSAGES.getString("minNumberOfJumpPointsThat.toolTip2"));
        BaseTextField.setName("MinDefenderJump");
        defenderPanel.add(BaseTextField);

        BaseTextField = new JTextField(5);
        defenderPanel.add(new JLabel(MESSAGES.getString("maxJump"), SwingConstants.TRAILING));
        BaseTextField.setToolTipText(
              MESSAGES.getString("maxNumberOfJumpPointsThat.toolTip2"));
        BaseTextField.setName("MaxDefenderJump");
        defenderPanel.add(BaseTextField);

        BaseTextField = new JTextField(5);
        defenderPanel.add(new JLabel(MESSAGES.getString("maxUnitTons"), SwingConstants.TRAILING));
        BaseTextField.setToolTipText(MESSAGES.getString("maxTonnageAnyUnitInThe.toolTip"));
        BaseTextField.setName("MaxDefenderUnitTonnage");
        defenderPanel.add(BaseTextField);

        BaseTextField = new JTextField(5);
        defenderPanel.add(new JLabel(MESSAGES.getString("minUnitTons2"), SwingConstants.TRAILING));
        BaseTextField.setToolTipText(MESSAGES.getString("minTonnageAnyUnitInThe.toolTip"));
        BaseTextField.setName("MinDefenderUnitTonnage");
        defenderPanel.add(BaseTextField);

        BaseTextField = new JTextField(5);
        defenderPanel.add(new JLabel(MESSAGES.getString("maxTotalTons2"), SwingConstants.TRAILING));
        BaseTextField.setToolTipText(MESSAGES.getString("maxTonnageForTheDefendersArmy.toolTip"));
        BaseTextField.setName("MaxTotalDefenderTonnage");
        defenderPanel.add(BaseTextField);

        BaseTextField = new JTextField(5);
        defenderPanel.add(new JLabel(MESSAGES.getString("minTotalTons2"), SwingConstants.TRAILING));
        BaseTextField.setToolTipText(MESSAGES.getString("minTotalTheDefendersArmyMay.toolTip"));
        BaseTextField.setName("MinTotalDefenderTonnage");
        defenderPanel.add(BaseTextField);

        BaseTextField = new JTextField(5);
        defenderPanel.add(new JLabel(MESSAGES.getString("maxUnitBv"), SwingConstants.TRAILING));
        BaseTextField.setToolTipText(MESSAGES.getString("minTonsAnyUnitInThe.toolTip"));
        BaseTextField.setName("MaxDefenderUnitBV");
        defenderPanel.add(BaseTextField);

        BaseTextField = new JTextField(5);
        defenderPanel.add(new JLabel(MESSAGES.getString("minUnitBv"), SwingConstants.TRAILING));
        BaseTextField.setToolTipText(MESSAGES.getString("minTonsAnyUnitInThe.toolTip"));
        BaseTextField.setName("MinDefenderUnitBV");
        defenderPanel.add(BaseTextField);

        BaseTextField = new JTextField(5);
        defenderPanel.add(new JLabel(MESSAGES.getString("maxBvSpread"), SwingConstants.TRAILING));
        BaseTextField.setToolTipText(
              MESSAGES.getString("maxBvDifferenceBetweenTheHighest.toolTip"));
        BaseTextField.setName("MaxDefenderUnitBVSpread");
        defenderPanel.add(BaseTextField);

        BaseTextField = new JTextField(5);
        defenderPanel.add(new JLabel(MESSAGES.getString("minBvSpread"), SwingConstants.TRAILING));
        BaseTextField.setToolTipText(MESSAGES.getString("minBvDifferenceBetweenTheHighest.toolTip"));
        BaseTextField.setName("MinDefenderUnitBVSpread");
        defenderPanel.add(BaseTextField);

        defenderPanel.add(new JLabel(MESSAGES.getString("useBvSpread"), SwingConstants.TRAILING));
        BaseCheckBox = new JCheckBox();
        BaseCheckBox.setToolTipText(MESSAGES.getString("bvSpreadWillBeAOf.toolTip2"));
        BaseCheckBox.setName("DefenderUsePercentageBVSpread");
        defenderPanel.add(BaseCheckBox);

        BaseTextField = new JTextField(5);
        defenderPanel.add(new JLabel(MESSAGES.getString("bvSpread"), SwingConstants.TRAILING));
        BaseTextField.setToolTipText(MESSAGES.getString("ofArmySBvAllowedFloat.toolTip"));
        BaseTextField.setName("DefenderBVSpreadPercent");
        defenderPanel.add(BaseTextField);

        BaseTextField = new JTextField(5);
        defenderPanel.add(new JLabel(MESSAGES.getString("highestPilotSkill"), SwingConstants.TRAILING));
        BaseTextField.setToolTipText(
              MESSAGES.getString("highestTotalSkillGunneryPilotingThat.toolTip2"));
        BaseTextField.setName("HighestDefenderPilotSkillTotal");
        defenderPanel.add(BaseTextField);

        BaseTextField = new JTextField(5);
        defenderPanel.add(new JLabel(MESSAGES.getString("lowestPilotSkill"), SwingConstants.TRAILING));
        BaseTextField.setToolTipText(
              MESSAGES.getString("lowestTotalSkillGunneryPilotingThat.toolTip2"));
        BaseTextField.setName("LowestDefenderPilotSkillTotal");
        defenderPanel.add(BaseTextField);

        BaseTextField = new JTextField(5);
        defenderPanel.add(new JLabel(MESSAGES.getString("highestPiloting"), SwingConstants.TRAILING));
        BaseTextField.setToolTipText(
              MESSAGES.getString("highestPilotingThatADefendingUnits.toolTip"));
        BaseTextField.setName("HighestDefenderPiloting");
        defenderPanel.add(BaseTextField);

        BaseTextField = new JTextField(5);
        defenderPanel.add(new JLabel(MESSAGES.getString("lowestPiloting"), SwingConstants.TRAILING));
        BaseTextField.setToolTipText(
              MESSAGES.getString("lowestPilotingThatADefendingUnits.toolTip"));
        BaseTextField.setName("LowestDefenderPiloting");
        defenderPanel.add(BaseTextField);

        BaseTextField = new JTextField(5);
        defenderPanel.add(new JLabel(MESSAGES.getString("highestGunnery"), SwingConstants.TRAILING));
        BaseTextField.setToolTipText(
              MESSAGES.getString("highestGunneryThatADefendingUnits.toolTip"));
        BaseTextField.setName("HighestDefenderGunnery");
        defenderPanel.add(BaseTextField);

        BaseTextField = new JTextField(5);
        defenderPanel.add(new JLabel(MESSAGES.getString("lowestGunnery"), SwingConstants.TRAILING));
        BaseTextField.setToolTipText(
              MESSAGES.getString("lowestGunneryThatADefendingUnits.toolTip"));
        BaseTextField.setName("LowestDefenderGunnery");
        defenderPanel.add(BaseTextField);

        BaseTextField = new JTextField(5);
        defenderPanel.add(new JLabel(MESSAGES.getString("averageArmySkillMax"), SwingConstants.TRAILING));
        BaseTextField.setToolTipText(
              MESSAGES.getString("maxAveragePilotingSkillsADefending.toolTip"));
        BaseTextField.setName("DefenderAverageArmySkillMax");
        defenderPanel.add(BaseTextField);

        BaseTextField = new JTextField(5);
        defenderPanel.add(new JLabel(MESSAGES.getString("averageArmySkillMin"), SwingConstants.TRAILING));
        BaseTextField.setToolTipText(
              MESSAGES.getString("minAveragePilotingSkillsADefending.toolTip"));
        BaseTextField.setName("DefenderAverageArmySkillMin");
        defenderPanel.add(BaseTextField);

        BaseTextField = new JTextField(5);
        defenderPanel.add(new JLabel(MESSAGES.getString("minClanTechPercent"), SwingConstants.TRAILING));
        BaseTextField.setToolTipText(MESSAGES.getString("minimumPercentOfAnArmyThat.toolTip"));
        BaseTextField.setName("DefenderMinClanEquipmentPercent");
        defenderPanel.add(BaseTextField);

        BaseTextField = new JTextField(5);
        defenderPanel.add(new JLabel(MESSAGES.getString("maxClanTechPercent"), SwingConstants.TRAILING));
        BaseTextField.setToolTipText(MESSAGES.getString("maximumPercentOfAnArmyThat.toolTip"));
        BaseTextField.setName("DefenderMaxClanEquipmentPercent");
        defenderPanel.add(BaseTextField);

        BaseTextField = new JTextField(5);
        defenderPanel.add(new JLabel(MESSAGES.getString("minSupportUnits"), SwingConstants.TRAILING));
        BaseTextField.setToolTipText(MESSAGES.getString("minimumNumberOfSupportUnits.toolTip"));
        BaseTextField.setName("MinDefenderSupportUnits");
        defenderPanel.add(BaseTextField);

        BaseTextField = new JTextField(5);
        defenderPanel.add(new JLabel(MESSAGES.getString("maxSupportUnits"), SwingConstants.TRAILING));
        BaseTextField.setToolTipText(MESSAGES.getString("maximumNumberOfSupportUnits.toolTip"));
        BaseTextField.setName("MaxDefenderSupportUnits");
        defenderPanel.add(BaseTextField);

        BaseTextField = new JTextField(5);
        defenderPanel.add(new JLabel(MESSAGES.getString("minNonSupportUnits"), SwingConstants.TRAILING));
        BaseTextField.setToolTipText(MESSAGES.getString("minimumNumberOfNonSupportUnits.toolTip"));
        BaseTextField.setName("MinDefenderNonSupportUnits");
        defenderPanel.add(BaseTextField);

        BaseTextField = new JTextField(5);
        defenderPanel.add(new JLabel(MESSAGES.getString("maxNonSupportUnits"), SwingConstants.TRAILING));
        BaseTextField.setToolTipText(MESSAGES.getString("maximumNumberOfNonSupportUnits.toolTip"));
        BaseTextField.setName("MaxDefenderNonSupportUnits");
        defenderPanel.add(BaseTextField);

        SpringLayoutHelper.setupSpringGrid(defenderPanel, 4);

        attackerBox.add(new JLabel(MESSAGES.getString("attacker")));
        attackerBox.add(attackerCBoxPanel);
        attackerBox.add(attackerPanel);

        attackerBox.setBorder(ClientTheme.createLineBorder());

        defenderBox.add(new JLabel(MESSAGES.getString("defender")));
        defenderBox.add(defenderCBoxPanel);
        defenderBox.add(defenderPanel);

        defenderBox.setBorder(ClientTheme.createLineBorder());

        unitBox.add(attackerBox);
        unitBox.add(defenderBox);

        masterBox.add(spreadPanel);
        masterBox.add(unitBox);

        unitsPanel.add(masterBox);

        /*
         * Operations Cost
         *
         * Set up the Operations Cost panel,Set what it costs to attack or defend an op
         * in Money Flu and/or RP
         *
         */

        JPanel costBox = new JPanel();
        costBox.setLayout(new BoxLayout(costBox, BoxLayout.X_AXIS));

        attackerBox = new JPanel();
        attackerBox.setLayout(new BoxLayout(attackerBox, BoxLayout.Y_AXIS));
        defenderBox = new JPanel();
        defenderBox.setLayout(new BoxLayout(defenderBox, BoxLayout.Y_AXIS));

        attackerPanel = new JPanel(new SpringLayout());
        defenderPanel = new JPanel(new SpringLayout());

        BaseTextField = new JTextField(5);
        attackerPanel.add(new JLabel(MESSAGES.getString("costMoney"), SwingConstants.TRAILING));
        BaseTextField.setToolTipText(MESSAGES.getString("whatItCostsTheAttackerIn.toolTip"));
        BaseTextField.setName("AttackerCostMoney");
        attackerPanel.add(BaseTextField);

        BaseTextField = new JTextField(5);
        attackerPanel.add(new JLabel(MESSAGES.getString("costFlu"), SwingConstants.TRAILING));
        BaseTextField.setToolTipText(MESSAGES.getString("whatItCostsTheAttackerIn.toolTip2"));
        BaseTextField.setName("AttackerCostInfluence");
        attackerPanel.add(BaseTextField);

        BaseTextField = new JTextField(5);
        attackerPanel.add(new JLabel(MESSAGES.getString("costRewards"), SwingConstants.TRAILING));
        BaseTextField.setToolTipText(MESSAGES.getString("whatItCostsTheAttackerIn.toolTip3"));
        BaseTextField.setName("AttackerCostReward");
        attackerPanel.add(BaseTextField);

        BaseTextField = new JTextField(5);
        attackerPanel.add(new JLabel(MESSAGES.getString("costWarchest"), SwingConstants.TRAILING));
        BaseTextField.setToolTipText(MESSAGES.getString("warchestCost.toolTip"));
        BaseTextField.setName("AttackerCostWarchest");
        attackerPanel.add(BaseTextField);

        SpringLayoutHelper.setupSpringGrid(attackerPanel, 4, 2);

        BaseTextField = new JTextField(5);
        defenderPanel.add(new JLabel(MESSAGES.getString("costMoney"), SwingConstants.TRAILING));
        BaseTextField.setToolTipText(MESSAGES.getString("whatItCostsTheDefenderIn.toolTip"));
        BaseTextField.setName("DefenderCostMoney");
        defenderPanel.add(BaseTextField);

        BaseTextField = new JTextField(5);
        defenderPanel.add(new JLabel(MESSAGES.getString("costFlu"), SwingConstants.TRAILING));
        BaseTextField.setToolTipText(MESSAGES.getString("whatItCostsTheDefenderIn.toolTip2"));
        BaseTextField.setName("DefenderCostInfluence");
        defenderPanel.add(BaseTextField);

        BaseTextField = new JTextField(5);
        defenderPanel.add(new JLabel(MESSAGES.getString("costRewards"), SwingConstants.TRAILING));
        BaseTextField.setToolTipText(MESSAGES.getString("whatItCostsTheDefenderIn.toolTip3"));
        BaseTextField.setName("DefenderCostReward");
        defenderPanel.add(BaseTextField);

        BaseTextField = new JTextField(5);
        defenderPanel.add(new JLabel(MESSAGES.getString("costWarchest"), SwingConstants.TRAILING));
        BaseTextField.setToolTipText(MESSAGES.getString("warchestCost.toolTip"));
        BaseTextField.setName("DefenderCostWarchest");
        defenderPanel.add(BaseTextField);

        SpringLayoutHelper.setupSpringGrid(defenderPanel, 4, 2);

        attackerBox.add(new JLabel(MESSAGES.getString("attacker")));
        attackerBox.add(attackerPanel);

        attackerBox.setBorder(ClientTheme.createLineBorder());

        defenderBox.add(new JLabel(MESSAGES.getString("defender")));
        defenderBox.add(defenderPanel);

        defenderBox.setBorder(ClientTheme.createLineBorder());

        costBox.add(attackerBox);
        costBox.add(defenderBox);

        costsPanel.add(costBox);

        JPanel warchestPanel = new JPanel(new SpringLayout());
        warchestPanel.setBorder(BorderFactory.createTitledBorder(MESSAGES.getString("warchestRewards")));

        BaseTextField = new JTextField(5);
        warchestPanel.add(new JLabel(MESSAGES.getString("warchestWinReward"), SwingConstants.TRAILING));
        BaseTextField.setToolTipText(MESSAGES.getString("warchestWinReward.toolTip"));
        BaseTextField.setName("WarchestWinReward");
        warchestPanel.add(BaseTextField);

        BaseTextField = new JTextField(5);
        warchestPanel.add(new JLabel(MESSAGES.getString("warchestLossReward"), SwingConstants.TRAILING));
        BaseTextField.setToolTipText(MESSAGES.getString("warchestLossReward.toolTip"));
        BaseTextField.setName("WarchestLossReward");
        warchestPanel.add(BaseTextField);

        BaseTextField = new JTextField(5);
        warchestPanel.add(new JLabel(MESSAGES.getString("warchestDestroyReward"), SwingConstants.TRAILING));
        BaseTextField.setToolTipText(MESSAGES.getString("warchestDestroyReward.toolTip"));
        BaseTextField.setName("WarchestDestroyReward");
        warchestPanel.add(BaseTextField);

        BaseTextField = new JTextField(5);
        warchestPanel.add(new JLabel(MESSAGES.getString("warchestDestroyPercent"), SwingConstants.TRAILING));
        BaseTextField.setToolTipText(MESSAGES.getString("warchestDestroyPercent.toolTip"));
        BaseTextField.setName("WarchestDestroyPercent");
        warchestPanel.add(BaseTextField);

        BaseTextField = new JTextField(5);
        warchestPanel.add(new JLabel(MESSAGES.getString("warchestKeepReward"), SwingConstants.TRAILING));
        BaseTextField.setToolTipText(MESSAGES.getString("warchestKeepReward.toolTip"));
        BaseTextField.setName("WarchestKeepReward");
        warchestPanel.add(BaseTextField);

        BaseTextField = new JTextField(5);
        warchestPanel.add(new JLabel(MESSAGES.getString("warchestKeepPercent"), SwingConstants.TRAILING));
        BaseTextField.setToolTipText(MESSAGES.getString("warchestKeepPercent.toolTip"));
        BaseTextField.setName("WarchestKeepPercent");
        warchestPanel.add(BaseTextField);

        BaseTextField = new JTextField(5);
        warchestPanel.add(new JLabel(MESSAGES.getString("warchestBuildingsReward"), SwingConstants.TRAILING));
        BaseTextField.setToolTipText(MESSAGES.getString("warchestBuildingsReward.toolTip"));
        BaseTextField.setName("WarchestBuildingsReward");
        warchestPanel.add(BaseTextField);

        SpringLayoutHelper.setupSpringGrid(warchestPanel, 7, 2);
        costsPanel.add(warchestPanel);

        /*
         * Player Properties
         *
         * Set up the Player Properties panel,mins/maxes for players if
         * they can attack/defend an op
         *
         */

        JPanel playerPropertiesBox = new JPanel();
        playerPropertiesBox.setLayout(new BoxLayout(playerPropertiesBox, BoxLayout.X_AXIS));

        attackerBox = new JPanel();
        attackerBox.setLayout(new BoxLayout(attackerBox, BoxLayout.Y_AXIS));
        defenderBox = new JPanel();
        defenderBox.setLayout(new BoxLayout(defenderBox, BoxLayout.Y_AXIS));

        attackerPanel = new JPanel(new SpringLayout());
        defenderPanel = new JPanel(new SpringLayout());

        BaseTextField = new JTextField(5);
        attackerPanel.add(new JLabel(MESSAGES.getString("minRating"), SwingConstants.TRAILING));
        BaseTextField.setToolTipText(MESSAGES.getString("minRatingAttackerMustHaveFor.toolTip"));
        BaseTextField.setName("MinAttackerRating");
        attackerPanel.add(BaseTextField);

        BaseTextField = new JTextField(5);
        attackerPanel.add(new JLabel(MESSAGES.getString("maxRating"), SwingConstants.TRAILING));
        BaseTextField.setToolTipText(MESSAGES.getString("maxRatingAttackerMustHaveFor.toolTip"));
        BaseTextField.setName("MaxAttackerRating");
        attackerPanel.add(BaseTextField);

        BaseTextField = new JTextField(5);
        attackerPanel.add(new JLabel(MESSAGES.getString("minExp"), SwingConstants.TRAILING));
        BaseTextField.setToolTipText(MESSAGES.getString("minExpAttackerMustHaveFor.toolTip"));
        BaseTextField.setName("MinAttackerXP");
        attackerPanel.add(BaseTextField);

        BaseTextField = new JTextField(5);
        attackerPanel.add(new JLabel(MESSAGES.getString("maxExp"), SwingConstants.TRAILING));
        BaseTextField.setToolTipText(MESSAGES.getString("maxExpAttackerMustHaveFor.toolTip"));
        BaseTextField.setName("MaxAttackerXP");
        attackerPanel.add(BaseTextField);

        BaseTextField = new JTextField(5);
        attackerPanel.add(new JLabel(MESSAGES.getString("minGames"), SwingConstants.TRAILING));
        BaseTextField.setToolTipText(MESSAGES.getString("minGamesAttackerMustHavePlayed.toolTip"));
        BaseTextField.setName("MinAttackerGamesPlayed");
        attackerPanel.add(BaseTextField);

        BaseTextField = new JTextField(5);
        attackerPanel.add(new JLabel(MESSAGES.getString("maxGames"), SwingConstants.TRAILING));
        BaseTextField.setToolTipText(MESSAGES.getString("maxGamesAttackerMustHavePlayed.toolTip"));
        BaseTextField.setName("MaxAttackerGamesPlayed");
        attackerPanel.add(BaseTextField);

        SpringLayoutHelper.setupSpringGrid(attackerPanel, 6, 2);

        BaseTextField = new JTextField(5);
        defenderPanel.add(new JLabel(MESSAGES.getString("minRating"), SwingConstants.TRAILING));
        BaseTextField.setToolTipText(MESSAGES.getString("minRatingDefenderMustHaveFor.toolTip"));
        BaseTextField.setName("MinDefenderRating");
        defenderPanel.add(BaseTextField);

        BaseTextField = new JTextField(5);
        defenderPanel.add(new JLabel(MESSAGES.getString("maxRating"), SwingConstants.TRAILING));
        BaseTextField.setToolTipText(MESSAGES.getString("maxRatingDefenderMustHaveFor.toolTip"));
        BaseTextField.setName("MaxDefenderRating");
        defenderPanel.add(BaseTextField);

        BaseTextField = new JTextField(5);
        defenderPanel.add(new JLabel(MESSAGES.getString("minExp"), SwingConstants.TRAILING));
        BaseTextField.setToolTipText(MESSAGES.getString("minExpDefenderMustHaveFor.toolTip"));
        BaseTextField.setName("MinDefenderXP");
        defenderPanel.add(BaseTextField);

        BaseTextField = new JTextField(5);
        defenderPanel.add(new JLabel(MESSAGES.getString("maxExp"), SwingConstants.TRAILING));
        BaseTextField.setToolTipText(MESSAGES.getString("maxExpDefenderMustHaveFor.toolTip"));
        BaseTextField.setName("MaxDefenderXP");
        defenderPanel.add(BaseTextField);

        BaseTextField = new JTextField(5);
        defenderPanel.add(new JLabel(MESSAGES.getString("minGames"), SwingConstants.TRAILING));
        BaseTextField.setToolTipText(MESSAGES.getString("minGamesDefenderMustHavePlayed.toolTip"));
        BaseTextField.setName("MinDefenderGamesPlayed");
        defenderPanel.add(BaseTextField);

        BaseTextField = new JTextField(5);
        defenderPanel.add(new JLabel(MESSAGES.getString("maxGames"), SwingConstants.TRAILING));
        BaseTextField.setToolTipText(MESSAGES.getString("maxGamesDefenderMustHavePlayed.toolTip"));
        BaseTextField.setName("MaxDefenderGamesPlayed");
        defenderPanel.add(BaseTextField);

        SpringLayoutHelper.setupSpringGrid(defenderPanel, 6, 2);

        attackerBox.add(new JLabel(MESSAGES.getString("attacker")));
        attackerBox.add(attackerPanel);

        attackerBox.setBorder(ClientTheme.createLineBorder());

        defenderBox.add(new JLabel(MESSAGES.getString("defender")));
        defenderBox.add(defenderPanel);

        defenderBox.setBorder(ClientTheme.createLineBorder());

        playerPropertiesBox.add(attackerBox);
        playerPropertiesBox.add(defenderBox);

        playerPropertiesPanel.add(playerPropertiesBox);

        /*
         * Scenario Addons
         *
         * Set up the Scenario Addons panel,Arty/mines anything given to an
         * attacker/defender besides their own units
         *
         */

        Dimension boxSize = new Dimension(199, 110);
        masterBox = new JPanel();
        masterBox.setLayout(new BoxLayout(masterBox, BoxLayout.Y_AXIS));

        JPanel scenarioBox = new JPanel();
        scenarioBox.setLayout(new BoxLayout(scenarioBox, BoxLayout.X_AXIS));

        JPanel scenarioBox2 = new JPanel();
        scenarioBox2.setLayout(new BoxLayout(scenarioBox2, BoxLayout.X_AXIS));

        JPanel scenarioBox3 = new JPanel();
        scenarioBox3.setLayout(new BoxLayout(scenarioBox3, BoxLayout.X_AXIS));

        JPanel scenarioBox4 = new JPanel();
        scenarioBox4.setLayout(new BoxLayout(scenarioBox4, BoxLayout.X_AXIS));

        JPanel scenarioBox5 = new JPanel();
        scenarioBox5.setLayout(new BoxLayout(scenarioBox5, BoxLayout.X_AXIS));

        attackerBox = new JPanel();
        attackerBox.setLayout(new BoxLayout(attackerBox, BoxLayout.Y_AXIS));
        defenderBox = new JPanel();
        defenderBox.setLayout(new BoxLayout(defenderBox, BoxLayout.Y_AXIS));
        attackerPanel = new JPanel(new SpringLayout());
        defenderPanel = new JPanel(new SpringLayout());
        attackerPanel.setPreferredSize(boxSize);
        attackerPanel.setMaximumSize(boxSize);
        attackerPanel.setMinimumSize(boxSize);
        defenderPanel.setPreferredSize(boxSize);
        defenderPanel.setMaximumSize(boxSize);
        defenderPanel.setMinimumSize(boxSize);

        JPanel attackerTurretBox = new JPanel();
        attackerTurretBox.setLayout(new BoxLayout(attackerTurretBox, BoxLayout.Y_AXIS));
        JPanel defenderTurretBox = new JPanel();
        defenderTurretBox.setLayout(new BoxLayout(defenderTurretBox, BoxLayout.Y_AXIS));

        JPanel attackerTurretPanel = new JPanel(new SpringLayout());
        JPanel defenderTurretPanel = new JPanel(new SpringLayout());
        attackerTurretPanel.setPreferredSize(boxSize);
        attackerTurretPanel.setMaximumSize(boxSize);
        attackerTurretPanel.setMinimumSize(boxSize);
        defenderTurretPanel.setPreferredSize(boxSize);
        defenderTurretPanel.setMaximumSize(boxSize);
        defenderTurretPanel.setMinimumSize(boxSize);

        JPanel attackerMineBox = new JPanel();

        attackerMineBox.setLayout(new BoxLayout(attackerMineBox, BoxLayout.Y_AXIS));
        JPanel defenderMineBox = new JPanel();

        defenderMineBox.setLayout(new BoxLayout(defenderMineBox, BoxLayout.Y_AXIS));

        JPanel BotsBox = new JPanel();
        BotsBox.setLayout(new BoxLayout(BotsBox, BoxLayout.Y_AXIS));
        JPanel BotsPanel = new JPanel(new SpringLayout());

        JPanel attackerMinePanel = new JPanel(new SpringLayout());
        JPanel defenderMinePanel = new JPanel(new SpringLayout());
        attackerMinePanel.setPreferredSize(boxSize);
        attackerMinePanel.setMaximumSize(boxSize);
        attackerMinePanel.setMinimumSize(boxSize);
        defenderMinePanel.setPreferredSize(boxSize);
        defenderMinePanel.setMaximumSize(boxSize);
        defenderMinePanel.setMinimumSize(boxSize);

        JPanel attackerMULBox = new JPanel();
        attackerMULBox.setLayout(new BoxLayout(attackerMULBox, BoxLayout.Y_AXIS));

        JPanel defenderMULBox = new JPanel();
        defenderMULBox.setLayout(new BoxLayout(defenderMULBox, BoxLayout.Y_AXIS));

        JPanel attackerMULPanel = new JPanel(new SpringLayout());
        JPanel defenderMULPanel = new JPanel(new SpringLayout());

        BaseTextField = new JTextField(5);
        attackerPanel.add(new JLabel(MESSAGES.getString("flatArtillery"), SwingConstants.TRAILING));
        BaseTextField.setToolTipText(MESSAGES.getString("amountOfBvToShiftAttacker.toolTip"));
        BaseTextField.setName("AttackerFlatArtilleryModifier");
        attackerPanel.add(BaseTextField);

        BaseTextField = new JTextField(5);
        attackerPanel.add(new JLabel(MESSAGES.getString("percentArtillery"), SwingConstants.TRAILING));
        BaseTextField.setToolTipText(
              MESSAGES.getString("adjustmentToRelativeAssignmentBvNote.toolTip"));
        BaseTextField.setName("AttackerPercentArtilleryModifier");
        attackerPanel.add(BaseTextField);

        BaseTextField = new JTextField(5);
        attackerPanel.add(new JLabel(MESSAGES.getString("minBvArtillery"), SwingConstants.TRAILING));
        BaseTextField.setToolTipText(
              MESSAGES.getString("minBvToBePresumedFor.toolTip"));
        BaseTextField.setName("MinAttackerArtilleryBV");
        attackerPanel.add(BaseTextField);

        BaseTextField = new JTextField(5);
        attackerPanel.add(new JLabel(MESSAGES.getString("maxBvArtillery"), SwingConstants.TRAILING));
        BaseTextField.setToolTipText(
              MESSAGES.getString("maxBvToBePresumedFor.toolTip"));
        BaseTextField.setName("MaxAttackerArtilleryBV");
        attackerPanel.add(BaseTextField);

        SpringLayoutHelper.setupSpringGrid(attackerPanel, 4, 2);

        BaseTextField = new JTextField(5);
        defenderPanel.add(new JLabel(MESSAGES.getString("flatArtillery"), SwingConstants.TRAILING));
        BaseTextField.setToolTipText(MESSAGES.getString("amountOfBvToShiftDefender.toolTip"));
        BaseTextField.setName("DefenderFlatArtilleryModifier");
        defenderPanel.add(BaseTextField);

        BaseTextField = new JTextField(5);
        defenderPanel.add(new JLabel(MESSAGES.getString("percentArtillery"), SwingConstants.TRAILING));
        BaseTextField.setToolTipText(MESSAGES.getString("adjustmentToRelativeAssignmentBv.toolTip"));
        BaseTextField.setName("DefenderPercentArtilleryModifier");
        defenderPanel.add(BaseTextField);

        BaseTextField = new JTextField(5);
        defenderPanel.add(new JLabel(MESSAGES.getString("minBvArtillery"), SwingConstants.TRAILING));
        BaseTextField.setToolTipText(
              MESSAGES.getString("minBvToBePresumedFor.toolTip2"));
        BaseTextField.setName("MinDefenderArtilleryBV");
        defenderPanel.add(BaseTextField);

        BaseTextField = new JTextField(5);
        defenderPanel.add(new JLabel(MESSAGES.getString("maxBvArtillery"), SwingConstants.TRAILING));
        BaseTextField.setToolTipText(
              MESSAGES.getString("maxBvToBePresumedFor.toolTip2"));
        BaseTextField.setName("MaxDefenderArtilleryBV");
        defenderPanel.add(BaseTextField);

        SpringLayoutHelper.setupSpringGrid(defenderPanel, 4, 2);

        attackerBox.add(new JLabel(MESSAGES.getString("attacker")));

        BaseCheckBox = new JCheckBox(MESSAGES.getString("artillery"));
        BaseCheckBox.setToolTipText(
              MESSAGES.getString("ifTrueAttackPlayersWillReceive.toolTip"));
        BaseCheckBox.setName("AttackerReceivesAutoArtillery");
        attackerBox.add(BaseCheckBox);
        attackerBox.add(attackerPanel);

        attackerBox.setBorder(ClientTheme.createLineBorder());

        defenderBox.add(new JLabel(MESSAGES.getString("defender")));

        BaseCheckBox = new JCheckBox(MESSAGES.getString("artillery"));
        BaseCheckBox.setToolTipText(
              MESSAGES.getString("ifTrueDefendPlayersWillReceive.toolTip"));
        BaseCheckBox.setName("DefenderReceivesAutoArtillery");
        defenderBox.add(BaseCheckBox);
        defenderBox.add(defenderPanel);

        defenderBox.setBorder(ClientTheme.createLineBorder());

        scenarioBox.add(attackerBox);
        scenarioBox.add(defenderBox);

        BaseTextField = new JTextField(5);
        attackerTurretPanel.add(new JLabel(MESSAGES.getString("flatTurret"), SwingConstants.TRAILING));
        BaseTextField.setToolTipText(MESSAGES.getString("amountOfBvToShiftAttacker.toolTip"));
        BaseTextField.setName("AttackerFlatGunEmplacementModifier");
        attackerTurretPanel.add(BaseTextField);

        BaseTextField = new JTextField(5);
        attackerTurretPanel.add(new JLabel(MESSAGES.getString("percentTurret"), SwingConstants.TRAILING));
        BaseTextField.setToolTipText(MESSAGES.getString("adjustmentToRelativeAssignmentBv.toolTip"));
        BaseTextField.setName("AttackerPercentGunEmplacementModifier");
        attackerTurretPanel.add(BaseTextField);

        BaseTextField = new JTextField(5);
        attackerTurretPanel.add(new JLabel(MESSAGES.getString("minBvTurret"), SwingConstants.TRAILING));
        BaseTextField.setToolTipText(
              MESSAGES.getString("minBvToBePresumedFor.toolTip3"));
        BaseTextField.setName("MinAttackerGunEmplacementBV");
        attackerTurretPanel.add(BaseTextField);

        BaseTextField = new JTextField(5);
        attackerTurretPanel.add(new JLabel(MESSAGES.getString("maxBvTurret"), SwingConstants.TRAILING));
        BaseTextField.setToolTipText(
              MESSAGES.getString("maxBvToBePresumedFor.toolTip3"));
        BaseTextField.setName("MaxAttackerGunEmplacementBV");
        attackerTurretPanel.add(BaseTextField);

        SpringLayoutHelper.setupSpringGrid(attackerTurretPanel, 4, 2);

        BaseTextField = new JTextField(5);
        defenderTurretPanel.add(new JLabel(MESSAGES.getString("flatTurret"), SwingConstants.TRAILING));
        BaseTextField.setToolTipText(MESSAGES.getString("amountOfBvToShiftDefender.toolTip"));
        BaseTextField.setName("DefenderFlatGunEmplacementModifier");
        defenderTurretPanel.add(BaseTextField);

        BaseTextField = new JTextField(5);
        defenderTurretPanel.add(new JLabel(MESSAGES.getString("percentTurret"), SwingConstants.TRAILING));
        BaseTextField.setToolTipText(
              MESSAGES.getString("adjustmentToRelativeAssignmentBvNote.toolTip"));
        BaseTextField.setName("DefenderPercentGunEmplacementModifier");
        defenderTurretPanel.add(BaseTextField);

        BaseTextField = new JTextField(5);
        defenderTurretPanel.add(new JLabel(MESSAGES.getString("minBvTurret"), SwingConstants.TRAILING));
        BaseTextField.setToolTipText(
              MESSAGES.getString("minBvToBePresumedFor.toolTip4"));
        BaseTextField.setName("MinDefenderGunEmplacementBV");
        defenderTurretPanel.add(BaseTextField);

        BaseTextField = new JTextField(5);
        defenderTurretPanel.add(new JLabel(MESSAGES.getString("maxBvTurret"), SwingConstants.TRAILING));
        BaseTextField.setToolTipText(
              MESSAGES.getString("maxBvToBePresumedFor.toolTip4"));
        BaseTextField.setName("MaxDefenderGunEmplacementBV");
        defenderTurretPanel.add(BaseTextField);

        SpringLayoutHelper.setupSpringGrid(defenderTurretPanel, 4, 2);

        attackerTurretBox.add(new JLabel(MESSAGES.getString("attacker")));

        BaseCheckBox = new JCheckBox(MESSAGES.getString("turret"));
        BaseCheckBox.setToolTipText(
              MESSAGES.getString("ifTrueAttackPlayersWillReceive.toolTip2"));
        BaseCheckBox.setName("AttackerReceivesGunEmplacement");
        attackerTurretBox.add(BaseCheckBox);
        attackerTurretBox.add(attackerTurretPanel);

        attackerTurretBox.setBorder(ClientTheme.createLineBorder());

        defenderTurretBox.add(new JLabel(MESSAGES.getString("defender")));

        BaseCheckBox = new JCheckBox(MESSAGES.getString("turret"));
        BaseCheckBox.setToolTipText(
              MESSAGES.getString("ifTrueDefendPlayersWillReceive.toolTip2"));
        BaseCheckBox.setName("DefenderReceivesGunEmplacement");
        defenderTurretBox.add(BaseCheckBox);
        defenderTurretBox.add(defenderTurretPanel);

        defenderTurretBox.setBorder(ClientTheme.createLineBorder());

        scenarioBox2.add(attackerTurretBox);
        scenarioBox2.add(defenderTurretBox);

        BaseTextField = new JTextField(5);
        attackerMinePanel.add(new JLabel(MESSAGES.getString("bvPerConventional"), SwingConstants.TRAILING));
        BaseTextField.setToolTipText(
              MESSAGES.getString("setTheBvAmountFor1.toolTip"));
        BaseTextField.setName("AttackerBVPerConventional");
        attackerMinePanel.add(BaseTextField);

        BaseTextField = new JTextField(5);
        attackerMinePanel.add(new JLabel(MESSAGES.getString("tonPerConventional"), SwingConstants.TRAILING));
        BaseTextField.setToolTipText(
              MESSAGES.getString("setTheTonAmountFor1.toolTip"));
        BaseTextField.setName("AttackerTonPerConventional");
        attackerMinePanel.add(BaseTextField);

        BaseTextField = new JTextField(5);
        attackerMinePanel.add(new JLabel(MESSAGES.getString("bvPerVibra"), SwingConstants.TRAILING));
        BaseTextField.setToolTipText(
              MESSAGES.getString("setTheBvAmountFor1.toolTip2"));
        BaseTextField.setName("AttackerBVPerVibra");
        attackerMinePanel.add(BaseTextField);

        BaseTextField = new JTextField(5);
        attackerMinePanel.add(new JLabel(MESSAGES.getString("tonPerVibra"), SwingConstants.TRAILING));
        BaseTextField.setToolTipText(
              MESSAGES.getString("setTheTonAmountFor1.toolTip2"));
        BaseTextField.setName("AttackerTonPerVibra");
        attackerMinePanel.add(BaseTextField);

        SpringLayoutHelper.setupSpringGrid(attackerMinePanel, 4, 2);

        BaseTextField = new JTextField(5);
        defenderMinePanel.add(new JLabel(MESSAGES.getString("bvPerConventional"), SwingConstants.TRAILING));
        BaseTextField.setToolTipText(
              MESSAGES.getString("setTheBvAmountFor1.toolTip"));
        BaseTextField.setName("DefenderBVPerConventional");
        defenderMinePanel.add(BaseTextField);

        BaseTextField = new JTextField(5);
        defenderMinePanel.add(new JLabel(MESSAGES.getString("tonPerConventional"), SwingConstants.TRAILING));
        BaseTextField.setToolTipText(
              MESSAGES.getString("setTheTonAmountFor1.toolTip"));
        BaseTextField.setName("DefenderTonPerConventional");
        defenderMinePanel.add(BaseTextField);

        BaseTextField = new JTextField(5);
        defenderMinePanel.add(new JLabel(MESSAGES.getString("bvPerVibra"), SwingConstants.TRAILING));
        BaseTextField.setToolTipText(
              MESSAGES.getString("setTheBvAmountFor1.toolTip2"));
        BaseTextField.setName("DefenderBVPerVibra");
        defenderMinePanel.add(BaseTextField);

        BaseTextField = new JTextField(5);
        defenderMinePanel.add(new JLabel(MESSAGES.getString("tonPerVibra"), SwingConstants.TRAILING));
        BaseTextField.setToolTipText(
              MESSAGES.getString("setTheTonAmountFor1.toolTip2"));
        BaseTextField.setName("DefenderTonPerVibra");
        defenderMinePanel.add(BaseTextField);

        SpringLayoutHelper.setupSpringGrid(defenderMinePanel, 4, 2);

        attackerMineBox.add(new JLabel(MESSAGES.getString("attacker")));

        BaseCheckBox = new JCheckBox(MESSAGES.getString("mine"));
        BaseCheckBox.setToolTipText(
              MESSAGES.getString("ifTrueAttackingPlayersWillReceive.toolTip"));
        BaseCheckBox.setName("AttackerReceivesMines");
        attackerMineBox.add(BaseCheckBox);
        attackerMineBox.add(attackerMinePanel);

        attackerMineBox.setBorder(ClientTheme.createLineBorder());

        defenderMineBox.add(new JLabel(MESSAGES.getString("defender")));

        BaseCheckBox = new JCheckBox(MESSAGES.getString("mine"));
        BaseCheckBox.setToolTipText(
              MESSAGES.getString("ifTrueDefendingPlayersWillReceive.toolTip"));
        BaseCheckBox.setName("DefenderReceivesMines");
        defenderMineBox.add(BaseCheckBox);
        defenderMineBox.add(defenderMinePanel);

        defenderMineBox.setBorder(ClientTheme.createLineBorder());

        scenarioBox3.add(attackerMineBox);
        scenarioBox3.add(defenderMineBox);

        BotsBox.add(new JLabel(MESSAGES.getString("bots")));
        BotsBox.setBorder(ClientTheme.createLineBorder());

        BaseCheckBox = new JCheckBox(MESSAGES.getString("botsControlAllSupportUnits"));
        BaseCheckBox.setToolTipText(MESSAGES.getString("ifTrueAnySupportUnitsGiving.toolTip"));
        BaseCheckBox.setName("BotControlsAll");
        BotsPanel.add(BaseCheckBox);

        BaseCheckBox = new JCheckBox(MESSAGES.getString("botsAreAllOnTheSame"));
        BaseCheckBox.setToolTipText(MESSAGES.getString("ifSetAllBotsWillBe.toolTip"));
        BaseCheckBox.setName("BotsAllOnSameTeam");
        BotsPanel.add(BaseCheckBox);

        SpringLayoutHelper.setupSpringGrid(BotsPanel, 2);

        BotsBox.add(BotsPanel);

        scenarioBox4.add(BotsBox);

        BaseTextField = new JTextField(5);
        defenderMULPanel.add(new JLabel(MESSAGES.getString("minArmies"), SwingConstants.TRAILING));
        BaseTextField.setToolTipText(MESSAGES.getString("minNumberOfMulArmiesA.toolTip"));
        BaseTextField.setName("MinDefenderMulArmies");
        defenderMULPanel.add(BaseTextField);

        BaseTextField = new JTextField(5);
        defenderMULPanel.add(new JLabel(MESSAGES.getString("maxArmies"), SwingConstants.TRAILING));
        BaseTextField.setToolTipText(MESSAGES.getString("maxNumberOfMulArmiesA.toolTip"));
        BaseTextField.setName("MaxDefenderMulArmies");
        defenderMULPanel.add(BaseTextField);

        BaseTextField = new JTextField(5);
        defenderMULPanel.add(new JLabel(MESSAGES.getString("mulArmyList"), SwingConstants.TRAILING));
        BaseTextField.setToolTipText(
              MESSAGES.getString("listOfTheMulFilesTo.toolTip"));
        BaseTextField.setName("DefenderMulArmyList");
        defenderMULPanel.add(BaseTextField);

        BaseTextField = new JTextField(5);
        defenderMULPanel.add(new JLabel(MESSAGES.getString("minMeks"), SwingConstants.TRAILING));
        BaseTextField.setToolTipText(MESSAGES.getString("minNumberOfMulMeksA.toolTip"));
        BaseTextField.setName("MinDefenderMulMeks");
        defenderMULPanel.add(BaseTextField);

        BaseTextField = new JTextField(5);
        defenderMULPanel.add(new JLabel(MESSAGES.getString("maxMeks"), SwingConstants.TRAILING));
        BaseTextField.setToolTipText(MESSAGES.getString("maxNumberOfMulMeksA.toolTip"));
        BaseTextField.setName("MaxDefenderMulMeks");
        defenderMULPanel.add(BaseTextField);

        BaseTextField = new JTextField(5);
        defenderMULPanel.add(new JLabel(MESSAGES.getString("mulMekList"), SwingConstants.TRAILING));
        BaseTextField.setToolTipText(
              MESSAGES.getString("listOfTheMulFilesTo.toolTip"));
        BaseTextField.setName("DefenderMulMekList");
        defenderMULPanel.add(BaseTextField);

        BaseTextField = new JTextField(5);
        defenderMULPanel.add(new JLabel(MESSAGES.getString("minVee"), SwingConstants.TRAILING));
        BaseTextField.setToolTipText(MESSAGES.getString("minNumberOfMulVeeA.toolTip"));
        BaseTextField.setName("MinDefenderMulVehicles");
        defenderMULPanel.add(BaseTextField);

        BaseTextField = new JTextField(5);
        defenderMULPanel.add(new JLabel(MESSAGES.getString("maxVee"), SwingConstants.TRAILING));
        BaseTextField.setToolTipText(MESSAGES.getString("maxNumberOfMulVeeA.toolTip"));
        BaseTextField.setName("MaxDefenderMulVehicles");
        defenderMULPanel.add(BaseTextField);

        BaseTextField = new JTextField(5);
        defenderMULPanel.add(new JLabel(MESSAGES.getString("mulVeeList"), SwingConstants.TRAILING));
        BaseTextField.setToolTipText(
              MESSAGES.getString("listOfTheMulFilesTo.toolTip"));
        BaseTextField.setName("DefenderMulVehicleList");
        defenderMULPanel.add(BaseTextField);

        BaseTextField = new JTextField(5);
        defenderMULPanel.add(new JLabel(MESSAGES.getString("minInf"), SwingConstants.TRAILING));
        BaseTextField.setToolTipText(MESSAGES.getString("minNumberOfMulInfantryA.toolTip"));
        BaseTextField.setName("MinDefenderMulInf");
        defenderMULPanel.add(BaseTextField);

        BaseTextField = new JTextField(5);
        defenderMULPanel.add(new JLabel(MESSAGES.getString("maxInf"), SwingConstants.TRAILING));
        BaseTextField.setToolTipText(MESSAGES.getString("maxNumberOfMulInfantryA.toolTip"));
        BaseTextField.setName("MaxDefenderMulInf");
        defenderMULPanel.add(BaseTextField);

        BaseTextField = new JTextField(5);
        defenderMULPanel.add(new JLabel(MESSAGES.getString("mulInfList"), SwingConstants.TRAILING));
        BaseTextField.setToolTipText(
              MESSAGES.getString("listOfTheMulFilesTo.toolTip2"));
        BaseTextField.setName("DefenderMulInfList");
        defenderMULPanel.add(BaseTextField);

        BaseTextField = new JTextField(5);
        defenderMULPanel.add(new JLabel(MESSAGES.getString("minBa"), SwingConstants.TRAILING));
        BaseTextField.setToolTipText(MESSAGES.getString("minNumberOfMulBaA.toolTip"));
        BaseTextField.setName("MinDefenderMulBA");
        defenderMULPanel.add(BaseTextField);

        BaseTextField = new JTextField(5);
        defenderMULPanel.add(new JLabel(MESSAGES.getString("maxBa"), SwingConstants.TRAILING));
        BaseTextField.setToolTipText(MESSAGES.getString("maxNumberOfMulBaA.toolTip"));
        BaseTextField.setName("MaxDefenderMulBA");
        defenderMULPanel.add(BaseTextField);

        BaseTextField = new JTextField(5);
        defenderMULPanel.add(new JLabel(MESSAGES.getString("mulBaList"), SwingConstants.TRAILING));
        BaseTextField.setToolTipText(
              MESSAGES.getString("listOfTheMulFilesTo.toolTip2"));
        BaseTextField.setName("DefenderMulBAList");
        defenderMULPanel.add(BaseTextField);

        BaseTextField = new JTextField(5);
        defenderMULPanel.add(new JLabel(MESSAGES.getString("minAero"), SwingConstants.TRAILING));
        BaseTextField.setToolTipText(MESSAGES.getString("minNumberOfMulAeroA.toolTip"));
        BaseTextField.setName("MinDefenderMulAero");
        defenderMULPanel.add(BaseTextField);

        BaseTextField = new JTextField(5);
        defenderMULPanel.add(new JLabel(MESSAGES.getString("maxAero"), SwingConstants.TRAILING));
        BaseTextField.setToolTipText(MESSAGES.getString("maxNumberOfMulAeroA.toolTip"));
        BaseTextField.setName("MaxDefenderMulAero");
        defenderMULPanel.add(BaseTextField);

        BaseTextField = new JTextField(5);
        defenderMULPanel.add(new JLabel(MESSAGES.getString("mulArmyList"), SwingConstants.TRAILING));
        BaseTextField.setToolTipText(
              MESSAGES.getString("listOfTheMulFilesTo.toolTip2"));
        BaseTextField.setName("DefenderMulAeroList");
        defenderMULPanel.add(BaseTextField);

        BaseTextField = new JTextField(5);
        defenderMULPanel.add(new JLabel(MESSAGES.getString("minProto"), SwingConstants.TRAILING));
        BaseTextField.setToolTipText(MESSAGES.getString("minNumberOfMulProtoA.toolTip"));
        BaseTextField.setName("MinDefenderMulProto");
        defenderMULPanel.add(BaseTextField);

        BaseTextField = new JTextField(5);
        defenderMULPanel.add(new JLabel(MESSAGES.getString("maxProto"), SwingConstants.TRAILING));
        BaseTextField.setToolTipText(MESSAGES.getString("maxNumberOfMulProtoA.toolTip"));
        BaseTextField.setName("MaxDefenderMulProto");
        defenderMULPanel.add(BaseTextField);

        BaseTextField = new JTextField(5);
        defenderMULPanel.add(new JLabel(MESSAGES.getString("mulProtoList"), SwingConstants.TRAILING));
        BaseTextField.setToolTipText(
              MESSAGES.getString("listOfTheMulFilesTo.toolTip2"));
        BaseTextField.setName("DefenderMulProtoList");
        defenderMULPanel.add(BaseTextField);

        SpringLayoutHelper.setupSpringGrid(defenderMULPanel, 6);

        BaseTextField = new JTextField(5);
        attackerMULPanel.add(new JLabel(MESSAGES.getString("minArmies"), SwingConstants.TRAILING));
        BaseTextField.setToolTipText(MESSAGES.getString("minNumberOfMulArmiesA.toolTip2"));
        BaseTextField.setName("MinAttackerMulArmies");
        attackerMULPanel.add(BaseTextField);

        BaseTextField = new JTextField(5);
        attackerMULPanel.add(new JLabel(MESSAGES.getString("maxArmies"), SwingConstants.TRAILING));
        BaseTextField.setToolTipText(MESSAGES.getString("maxNumberOfMulArmiesA.toolTip2"));
        BaseTextField.setName("MaxAttackerMulArmies");
        attackerMULPanel.add(BaseTextField);

        BaseTextField = new JTextField(5);
        attackerMULPanel.add(new JLabel(MESSAGES.getString("mulArmyList"), SwingConstants.TRAILING));
        BaseTextField.setToolTipText(
              MESSAGES.getString("listOfTheMulFilesTo.toolTip2"));
        BaseTextField.setName("AttackerMulArmyList");
        attackerMULPanel.add(BaseTextField);

        BaseTextField = new JTextField(5);
        attackerMULPanel.add(new JLabel(MESSAGES.getString("minMeks"), SwingConstants.TRAILING));
        BaseTextField.setToolTipText(MESSAGES.getString("minNumberOfMulMeksA.toolTip2"));
        BaseTextField.setName("MinAttackerMulMeks");
        attackerMULPanel.add(BaseTextField);

        BaseTextField = new JTextField(5);
        attackerMULPanel.add(new JLabel(MESSAGES.getString("maxMeks"), SwingConstants.TRAILING));
        BaseTextField.setToolTipText(MESSAGES.getString("maxNumberOfMulMeksA.toolTip2"));
        BaseTextField.setName("MaxAttackerMulMeks");
        attackerMULPanel.add(BaseTextField);

        BaseTextField = new JTextField(5);
        attackerMULPanel.add(new JLabel(MESSAGES.getString("mulMekList"), SwingConstants.TRAILING));
        BaseTextField.setToolTipText(
              MESSAGES.getString("listOfTheMulFilesTo.toolTip2"));
        BaseTextField.setName("AttackerMulMekList");
        attackerMULPanel.add(BaseTextField);

        BaseTextField = new JTextField(5);
        attackerMULPanel.add(new JLabel(MESSAGES.getString("minVee"), SwingConstants.TRAILING));
        BaseTextField.setToolTipText(MESSAGES.getString("minNumberOfMulVeeA.toolTip2"));
        BaseTextField.setName("MinAttackerMulVehicles");
        attackerMULPanel.add(BaseTextField);

        BaseTextField = new JTextField(5);
        attackerMULPanel.add(new JLabel(MESSAGES.getString("maxVee"), SwingConstants.TRAILING));
        BaseTextField.setToolTipText(MESSAGES.getString("maxNumberOfMulVeeA.toolTip2"));
        BaseTextField.setName("MaxAttackerMulVehicles");
        attackerMULPanel.add(BaseTextField);

        BaseTextField = new JTextField(5);
        attackerMULPanel.add(new JLabel(MESSAGES.getString("mulVeeList"), SwingConstants.TRAILING));
        BaseTextField.setToolTipText(
              MESSAGES.getString("listOfTheMulFilesTo.toolTip2"));
        BaseTextField.setName("AttackerMulVehicleList");
        attackerMULPanel.add(BaseTextField);

        BaseTextField = new JTextField(5);
        attackerMULPanel.add(new JLabel(MESSAGES.getString("minInf"), SwingConstants.TRAILING));
        BaseTextField.setToolTipText(MESSAGES.getString("minNumberOfMulInfantryA.toolTip2"));
        BaseTextField.setName("MinAttackerMulInf");
        attackerMULPanel.add(BaseTextField);

        BaseTextField = new JTextField(5);
        attackerMULPanel.add(new JLabel(MESSAGES.getString("maxInf"), SwingConstants.TRAILING));
        BaseTextField.setToolTipText(MESSAGES.getString("maxNumberOfMulInfantryA.toolTip2"));
        BaseTextField.setName("MaxAttackerMulInf");
        attackerMULPanel.add(BaseTextField);

        BaseTextField = new JTextField(5);
        attackerMULPanel.add(new JLabel(MESSAGES.getString("mulInfList"), SwingConstants.TRAILING));
        BaseTextField.setToolTipText(
              MESSAGES.getString("listOfTheMulFilesTo.toolTip2"));
        BaseTextField.setName("AttackerMulInfList");
        attackerMULPanel.add(BaseTextField);

        BaseTextField = new JTextField(5);
        attackerMULPanel.add(new JLabel(MESSAGES.getString("minBa"), SwingConstants.TRAILING));
        BaseTextField.setToolTipText(MESSAGES.getString("minNumberOfMulBaA.toolTip2"));
        BaseTextField.setName("MinAttackerMulBA");
        attackerMULPanel.add(BaseTextField);

        BaseTextField = new JTextField(5);
        attackerMULPanel.add(new JLabel(MESSAGES.getString("maxBa"), SwingConstants.TRAILING));
        BaseTextField.setToolTipText(MESSAGES.getString("maxNumberOfMulBaA.toolTip2"));
        BaseTextField.setName("MaxAttackerMulBA");
        attackerMULPanel.add(BaseTextField);

        BaseTextField = new JTextField(5);
        attackerMULPanel.add(new JLabel(MESSAGES.getString("mulBaList"), SwingConstants.TRAILING));
        BaseTextField.setToolTipText(
              MESSAGES.getString("listOfTheMulFilesTo.toolTip2"));
        BaseTextField.setName("AttackerMulBAList");
        attackerMULPanel.add(BaseTextField);

        BaseTextField = new JTextField(5);
        attackerMULPanel.add(new JLabel(MESSAGES.getString("minAero"), SwingConstants.TRAILING));
        BaseTextField.setToolTipText(MESSAGES.getString("minNumberOfMulAeroA.toolTip2"));
        BaseTextField.setName("MinAttackerMulAero");
        attackerMULPanel.add(BaseTextField);

        BaseTextField = new JTextField(5);
        attackerMULPanel.add(new JLabel(MESSAGES.getString("maxAero"), SwingConstants.TRAILING));
        BaseTextField.setToolTipText(MESSAGES.getString("maxNumberOfMulAeroA.toolTip2"));
        BaseTextField.setName("MaxAttackerMulAero");
        attackerMULPanel.add(BaseTextField);

        BaseTextField = new JTextField(5);
        attackerMULPanel.add(new JLabel(MESSAGES.getString("mulArmyList"), SwingConstants.TRAILING));
        BaseTextField.setToolTipText(
              MESSAGES.getString("listOfTheMulFilesTo.toolTip2"));
        BaseTextField.setName("AttackerMulAeroList");
        attackerMULPanel.add(BaseTextField);

        BaseTextField = new JTextField(5);
        attackerMULPanel.add(new JLabel(MESSAGES.getString("minProto"), SwingConstants.TRAILING));
        BaseTextField.setToolTipText(MESSAGES.getString("minNumberOfMulProtoA.toolTip2"));
        BaseTextField.setName("MinAttackerMulProto");
        attackerMULPanel.add(BaseTextField);

        BaseTextField = new JTextField(5);
        attackerMULPanel.add(new JLabel(MESSAGES.getString("maxProto"), SwingConstants.TRAILING));
        BaseTextField.setToolTipText(MESSAGES.getString("maxNumberOfMulProtoA.toolTip2"));
        BaseTextField.setName("MaxAttackerMulProto");
        attackerMULPanel.add(BaseTextField);

        BaseTextField = new JTextField(5);
        attackerMULPanel.add(new JLabel(MESSAGES.getString("mulProtoList"), SwingConstants.TRAILING));
        BaseTextField.setToolTipText(
              MESSAGES.getString("listOfTheMulFilesTo.toolTip2"));
        BaseTextField.setName("AttackerMulProtoList");
        attackerMULPanel.add(BaseTextField);

        SpringLayoutHelper.setupSpringGrid(attackerMULPanel, 6);

        attackerMULBox.add(new JLabel(MESSAGES.getString("attacker")));

        BaseCheckBox = new JCheckBox(MESSAGES.getString("mulArmies"));
        BaseCheckBox.setToolTipText(MESSAGES.getString("ifTrueAttackingPlayersWillReceive.toolTip2"));
        BaseCheckBox.setName("AttackerReceivesMULArmy");
        attackerMULBox.add(BaseCheckBox);
        attackerMULBox.add(attackerMULPanel);

        attackerMULBox.setBorder(ClientTheme.createLineBorder());

        defenderMULBox.add(new JLabel(MESSAGES.getString("defender")));

        BaseCheckBox = new JCheckBox(MESSAGES.getString("mulArmies"));
        BaseCheckBox.setToolTipText(MESSAGES.getString("ifTrueDefendingPlayersWillReceive.toolTip2"));
        BaseCheckBox.setName("DefenderReceivesMULArmy");
        defenderMULBox.add(BaseCheckBox);
        defenderMULBox.add(defenderMULPanel);

        defenderMULBox.setBorder(ClientTheme.createLineBorder());

        scenarioBox5.add(attackerMULBox);
        scenarioBox5.add(defenderMULBox);

        JPanel groupBox1 = new JPanel();
        groupBox1.setLayout(new BoxLayout(groupBox1, BoxLayout.X_AXIS));

        JPanel groupBox2 = new JPanel();
        groupBox2.setLayout(new BoxLayout(groupBox2, BoxLayout.X_AXIS));

        JPanel groupBox3 = new JPanel();
        groupBox3.setLayout(new BoxLayout(groupBox3, BoxLayout.X_AXIS));

        groupBox1.add(scenarioBox);
        groupBox1.add(scenarioBox2);
        groupBox2.add(scenarioBox3);
        groupBox3.add(scenarioBox5);

        masterBox.add(groupBox1);
        masterBox.add(groupBox2);
        masterBox.add(groupBox3);
        masterBox.add(scenarioBox4);

        scenarioPanel.add(masterBox);

        /*
         * Operations Results
         *
         * Set up the Operations results panel,who gets payed what and how much
         *
         */

        JPanel opResultsBox = new JPanel();
        opResultsBox.setLayout(new BoxLayout(opResultsBox, BoxLayout.X_AXIS));

        masterBox = new JPanel();
        masterBox.setLayout(new BoxLayout(masterBox, BoxLayout.Y_AXIS));

        attackerBox = new JPanel();
        attackerBox.setLayout(new BoxLayout(attackerBox, BoxLayout.Y_AXIS));
        attackerBox.setMinimumSize(new Dimension(350, 260));

        defenderBox = new JPanel();
        defenderBox.setLayout(new BoxLayout(defenderBox, BoxLayout.Y_AXIS));
        defenderBox.setMinimumSize(new Dimension(350, 260));

        JPanel outcomeBox = new JPanel();
        outcomeBox.setLayout(new BoxLayout(outcomeBox, BoxLayout.Y_AXIS));
        outcomeBox.setMinimumSize(new Dimension(697, 100));

        JPanel penaltyBox = new JPanel();
        penaltyBox.setLayout(new BoxLayout(penaltyBox, BoxLayout.Y_AXIS));
        penaltyBox.setPreferredSize(new Dimension(700, 50));
        penaltyBox.setMinimumSize(new Dimension(700, 50));

        JPanel fleeingBox = new JPanel();
        Dimension dim = new Dimension(700, 170);
        fleeingBox.setLayout(new BoxLayout(fleeingBox, BoxLayout.Y_AXIS));
        fleeingBox.setPreferredSize(dim);
        fleeingBox.setMinimumSize(dim);

        attackerPanel = new JPanel(new SpringLayout());
        defenderPanel = new JPanel(new SpringLayout());

        JPanel outcomePanel = new JPanel(new SpringLayout());
        JPanel penaltyPanel = new JPanel(new SpringLayout());
        JPanel fleeingPanel = new JPanel(new SpringLayout());

        BaseTextField = new JTextField(5);
        attackerPanel.add(new JLabel(MESSAGES.getString("moneyPaid"), SwingConstants.TRAILING));
        BaseTextField.setToolTipText(MESSAGES.getString("flatAmountAttackerIsPaidFor.toolTip"));
        BaseTextField.setName("BaseAttackerPayCBills");
        attackerPanel.add(BaseTextField);

        BaseTextField = new JTextField(5);
        attackerPanel.add(new JLabel(MESSAGES.getString("fluPaid"), SwingConstants.TRAILING));
        BaseTextField.setToolTipText(MESSAGES.getString("flatAmountAttackerIsPaidFor.toolTip"));
        BaseTextField.setName("BaseAttackerPayInfluence");
        attackerPanel.add(BaseTextField);

        BaseTextField = new JTextField(5);
        attackerPanel.add(new JLabel(MESSAGES.getString("expPaid"), SwingConstants.TRAILING));
        BaseTextField.setToolTipText(MESSAGES.getString("flatAmountAttackerIsPaidFor.toolTip"));
        BaseTextField.setName("BaseAttackerPayExperience");
        attackerPanel.add(BaseTextField);

        BaseTextField = new JTextField(5);
        attackerPanel.add(new JLabel(MESSAGES.getString("moneyPerBv"), SwingConstants.TRAILING));
        BaseTextField.setToolTipText(
              MESSAGES.getString("1CbillAddedToBasePay.toolTip"));
        BaseTextField.setName("AttackerPayBVforCBill");
        attackerPanel.add(BaseTextField);

        BaseTextField = new JTextField(5);
        attackerPanel.add(new JLabel(MESSAGES.getString("fluPerBv"), SwingConstants.TRAILING));
        BaseTextField.setToolTipText(
              MESSAGES.getString("1FluAddedToBasePay.toolTip"));
        BaseTextField.setName("AttackerPayBVforInfluence");
        attackerPanel.add(BaseTextField);

        BaseTextField = new JTextField(5);
        attackerPanel.add(new JLabel(MESSAGES.getString("expPerBv"), SwingConstants.TRAILING));
        BaseTextField.setToolTipText(
              MESSAGES.getString("1ExpAddedToBasePay.toolTip"));
        BaseTextField.setName("AttackerPayBVforExperience");
        attackerPanel.add(BaseTextField);

        BaseTextField = new JTextField(5);
        attackerPanel.add(new JLabel(MESSAGES.getString("rpPerBv"), SwingConstants.TRAILING));
        BaseTextField.setToolTipText(
              MESSAGES.getString("1RpAddedToBasePay.toolTip"));
        BaseTextField.setName("AttackerPayBVforRP");
        attackerPanel.add(BaseTextField);

        BaseTextField = new JTextField(5);
        attackerPanel.add(new JLabel(MESSAGES.getString("winMoney"), SwingConstants.TRAILING));
        BaseTextField.setToolTipText(MESSAGES.getString("flatBoostToPayForWinning.toolTip"));
        BaseTextField.setName("AttackerWinModifierCBillsFlat");
        attackerPanel.add(BaseTextField);

        BaseTextField = new JTextField(5);
        attackerPanel.add(new JLabel(MESSAGES.getString("lossMoney"), SwingConstants.TRAILING));
        BaseTextField.setToolTipText(MESSAGES.getString("flatDropInPayForLosing.toolTip"));
        BaseTextField.setName("AttackerLossModifierCBillsFlat");
        attackerPanel.add(BaseTextField);

        BaseTextField = new JTextField(5);
        attackerPanel.add(new JLabel(MESSAGES.getString("winModMoney"), SwingConstants.TRAILING));
        BaseTextField.setToolTipText(
              MESSAGES.getString("doubleValueTheBaseAmountsBv.toolTip"));
        BaseTextField.setName("AttackerWinModifierCBillsPercent");
        attackerPanel.add(BaseTextField);

        BaseTextField = new JTextField(5);
        attackerPanel.add(new JLabel(MESSAGES.getString("lossModMoney"), SwingConstants.TRAILING));
        BaseTextField.setToolTipText(
              MESSAGES.getString("doubleValueTheBaseAmountsBv.toolTip2"));
        BaseTextField.setName("AttackerLossModifierCBillsPercent");
        attackerPanel.add(BaseTextField);

        BaseTextField = new JTextField(5);
        attackerPanel.add(new JLabel(MESSAGES.getString("winFlu"), SwingConstants.TRAILING));
        BaseTextField.setToolTipText(MESSAGES.getString("flatBoostToPayForWinning.toolTip"));
        BaseTextField.setName("AttackerWinModifierInfluenceFlat");
        attackerPanel.add(BaseTextField);

        BaseTextField = new JTextField(5);
        attackerPanel.add(new JLabel(MESSAGES.getString("lossFlu"), SwingConstants.TRAILING));
        BaseTextField.setToolTipText(MESSAGES.getString("flatDropInPayForLosing.toolTip"));
        BaseTextField.setName("AttackerLossModifierInfluenceFlat");
        attackerPanel.add(BaseTextField);

        BaseTextField = new JTextField(5);
        attackerPanel.add(new JLabel(MESSAGES.getString("winModFlu"), SwingConstants.TRAILING));
        BaseTextField.setToolTipText(
              MESSAGES.getString("doubleValueTheBaseAmountsBv.toolTip"));
        BaseTextField.setName("AttackerWinModifierInfluencePercent");
        attackerPanel.add(BaseTextField);

        BaseTextField = new JTextField(5);
        attackerPanel.add(new JLabel(MESSAGES.getString("lossModFlu"), SwingConstants.TRAILING));
        BaseTextField.setToolTipText(
              MESSAGES.getString("doubleValueTheBaseAmountsBv.toolTip2"));
        BaseTextField.setName("AttackerLossModifierInfluencePercent");
        attackerPanel.add(BaseTextField);

        BaseTextField = new JTextField(5);
        attackerPanel.add(new JLabel(MESSAGES.getString("winExp"), SwingConstants.TRAILING));
        BaseTextField.setToolTipText(MESSAGES.getString("flatBoostToPayForWinning.toolTip"));
        BaseTextField.setName("AttackerWinModifierExperienceFlat");
        attackerPanel.add(BaseTextField);

        BaseTextField = new JTextField(5);
        attackerPanel.add(new JLabel(MESSAGES.getString("lossExp"), SwingConstants.TRAILING));
        BaseTextField.setToolTipText(MESSAGES.getString("flatDropInPayForLosing.toolTip"));
        BaseTextField.setName("AttackerLossModifierExperienceFlat");
        attackerPanel.add(BaseTextField);

        BaseTextField = new JTextField(5);
        attackerPanel.add(new JLabel(MESSAGES.getString("winModExp"), SwingConstants.TRAILING));
        BaseTextField.setToolTipText(
              MESSAGES.getString("doubleValueTheBaseAmountsBv.toolTip"));
        BaseTextField.setName("AttackerWinModifierExperiencePercent");
        attackerPanel.add(BaseTextField);

        BaseTextField = new JTextField(5);
        attackerPanel.add(new JLabel(MESSAGES.getString("lossModExp"), SwingConstants.TRAILING));
        BaseTextField.setToolTipText(
              MESSAGES.getString("doubleValueTheBaseAmountsBv.toolTip2"));
        BaseTextField.setName("AttackerLossModifierExperiencePercent");
        attackerPanel.add(BaseTextField);

        SpringLayoutHelper.setupSpringGrid(attackerPanel, 10, 4);

        BaseTextField = new JTextField(5);
        defenderPanel.add(new JLabel(MESSAGES.getString("moneyPaid"), SwingConstants.TRAILING));
        BaseTextField.setToolTipText(MESSAGES.getString("flatAmountDefenderIsPaidFor.toolTip"));
        BaseTextField.setName("BaseDefenderPayCBills");
        defenderPanel.add(BaseTextField);

        BaseTextField = new JTextField(5);
        defenderPanel.add(new JLabel(MESSAGES.getString("fluPaid"), SwingConstants.TRAILING));
        BaseTextField.setToolTipText(MESSAGES.getString("flatAmountDefenderIsPaidFor.toolTip"));
        BaseTextField.setName("BaseDefenderPayInfluence");
        defenderPanel.add(BaseTextField);

        BaseTextField = new JTextField(5);
        defenderPanel.add(new JLabel(MESSAGES.getString("expPaid"), SwingConstants.TRAILING));
        BaseTextField.setToolTipText(MESSAGES.getString("flatAmountDefenderIsPaidFor.toolTip"));
        BaseTextField.setName("BaseDefenderPayExperience");
        defenderPanel.add(BaseTextField);

        BaseTextField = new JTextField(5);
        defenderPanel.add(new JLabel(MESSAGES.getString("moneyPerBv"), SwingConstants.TRAILING));
        BaseTextField.setToolTipText(
              MESSAGES.getString("1CbillAddedToBasePay.toolTip"));
        BaseTextField.setName("DefenderPayBVforCBill");
        defenderPanel.add(BaseTextField);

        BaseTextField = new JTextField(5);
        defenderPanel.add(new JLabel(MESSAGES.getString("fluPerBv"), SwingConstants.TRAILING));
        BaseTextField.setToolTipText(
              MESSAGES.getString("1FluAddedToBasePay.toolTip"));
        BaseTextField.setName("DefenderPayBVforInfluence");
        defenderPanel.add(BaseTextField);

        BaseTextField = new JTextField(5);
        defenderPanel.add(new JLabel(MESSAGES.getString("expPerBv"), SwingConstants.TRAILING));
        BaseTextField.setToolTipText(
              MESSAGES.getString("1ExpAddedToBasePay.toolTip"));
        BaseTextField.setName("DefenderPayBVforExperience");
        defenderPanel.add(BaseTextField);

        BaseTextField = new JTextField(5);
        defenderPanel.add(new JLabel(MESSAGES.getString("rpPerBv"), SwingConstants.TRAILING));
        BaseTextField.setToolTipText(
              MESSAGES.getString("1RpAddedToBasePay.toolTip"));
        BaseTextField.setName("DefenderPayBVforRP");
        defenderPanel.add(BaseTextField);

        BaseTextField = new JTextField(5);
        defenderPanel.add(new JLabel(MESSAGES.getString("winMoney"), SwingConstants.TRAILING));
        BaseTextField.setToolTipText(MESSAGES.getString("flatBoostToPayForWinning.toolTip2"));
        BaseTextField.setName("DefenderWinModifierCBillsFlat");
        defenderPanel.add(BaseTextField);

        BaseTextField = new JTextField(5);
        defenderPanel.add(new JLabel(MESSAGES.getString("lossMoney"), SwingConstants.TRAILING));
        BaseTextField.setToolTipText(MESSAGES.getString("flatDropInPayForLosing.toolTip2"));
        BaseTextField.setName("DefenderLossModifierCBillsFlat");
        defenderPanel.add(BaseTextField);

        BaseTextField = new JTextField(5);
        defenderPanel.add(new JLabel(MESSAGES.getString("winModMoney"), SwingConstants.TRAILING));
        BaseTextField.setToolTipText(
              MESSAGES.getString("doubleValueTheBaseAmountsBv.toolTip"));
        BaseTextField.setName("DefenderWinModifierCBillsPercent");
        defenderPanel.add(BaseTextField);

        BaseTextField = new JTextField(5);
        defenderPanel.add(new JLabel(MESSAGES.getString("lossModMoney"), SwingConstants.TRAILING));
        BaseTextField.setToolTipText(
              MESSAGES.getString("doubleValueTheBaseAmountsBv.toolTip2"));
        BaseTextField.setName("DefenderLossModifierCBillsPercent");
        defenderPanel.add(BaseTextField);

        BaseTextField = new JTextField(5);
        defenderPanel.add(new JLabel(MESSAGES.getString("winFlu"), SwingConstants.TRAILING));
        BaseTextField.setToolTipText(MESSAGES.getString("flatBoostToPayForWinning.toolTip2"));
        BaseTextField.setName("DefenderWinModifierInfluenceFlat");
        defenderPanel.add(BaseTextField);

        BaseTextField = new JTextField(5);
        defenderPanel.add(new JLabel(MESSAGES.getString("lossFlu"), SwingConstants.TRAILING));
        BaseTextField.setToolTipText(MESSAGES.getString("flatDropInPayForLosing.toolTip2"));
        BaseTextField.setName("DefenderLossModifierInfluenceFlat");
        defenderPanel.add(BaseTextField);

        BaseTextField = new JTextField(5);
        defenderPanel.add(new JLabel(MESSAGES.getString("winModFlu"), SwingConstants.TRAILING));
        BaseTextField.setToolTipText(
              MESSAGES.getString("doubleValueTheBaseAmountsBv.toolTip"));
        BaseTextField.setName("DefenderWinModifierInfluencePercent");
        defenderPanel.add(BaseTextField);

        BaseTextField = new JTextField(5);
        defenderPanel.add(new JLabel(MESSAGES.getString("lossModFlu"), SwingConstants.TRAILING));
        BaseTextField.setToolTipText(
              MESSAGES.getString("doubleValueTheBaseAmountsBv.toolTip2"));
        BaseTextField.setName("DefenderLossModifierInfluencePercent");
        defenderPanel.add(BaseTextField);

        BaseTextField = new JTextField(5);
        defenderPanel.add(new JLabel(MESSAGES.getString("winExp"), SwingConstants.TRAILING));
        BaseTextField.setToolTipText(MESSAGES.getString("flatBoostToPayForWinning.toolTip2"));
        BaseTextField.setName("DefenderWinModifierExperienceFlat");
        defenderPanel.add(BaseTextField);

        BaseTextField = new JTextField(5);
        defenderPanel.add(new JLabel(MESSAGES.getString("lossExp"), SwingConstants.TRAILING));
        BaseTextField.setToolTipText(MESSAGES.getString("flatDropInPayForLosing.toolTip2"));
        BaseTextField.setName("DefenderLossModifierExperienceFlat");
        defenderPanel.add(BaseTextField);

        BaseTextField = new JTextField(5);
        defenderPanel.add(new JLabel(MESSAGES.getString("winModExp"), SwingConstants.TRAILING));
        BaseTextField.setToolTipText(
              MESSAGES.getString("doubleValueTheBaseAmountsBv.toolTip"));
        BaseTextField.setName("DefenderWinModifierExperiencePercent");
        defenderPanel.add(BaseTextField);

        BaseTextField = new JTextField(5);
        defenderPanel.add(new JLabel(MESSAGES.getString("lossModExp"), SwingConstants.TRAILING));
        BaseTextField.setToolTipText(
              MESSAGES.getString("doubleValueTheBaseAmountsBv.toolTip2"));
        BaseTextField.setName("DefenderLossModifierExperiencePercent");
        defenderPanel.add(BaseTextField);

        SpringLayoutHelper.setupSpringGrid(defenderPanel, 10, 4);

        BaseTextField = new JTextField(5);
        outcomePanel.add(new JLabel(MESSAGES.getString("attackerRp"), SwingConstants.TRAILING));
        BaseTextField.setToolTipText(MESSAGES.getString("numberOfRpToGiveAttacker.toolTip"));
        BaseTextField.setName("RPForAttacker");
        outcomePanel.add(BaseTextField);

        BaseTextField = new JTextField(5);
        outcomePanel.add(new JLabel(MESSAGES.getString("defenderRp"), SwingConstants.TRAILING));
        BaseTextField.setToolTipText(MESSAGES.getString("numRpToGiveDefenderS.toolTip"));
        BaseTextField.setName("RPForDefender");
        outcomePanel.add(BaseTextField);

        BaseTextField = new JTextField(5);
        outcomePanel.add(new JLabel(MESSAGES.getString("winnerRp"), SwingConstants.TRAILING));
        BaseTextField.setToolTipText(MESSAGES.getString("numRpToGiveWinner.toolTip"));
        BaseTextField.setName("RPForWinner");
        outcomePanel.add(BaseTextField);

        BaseTextField = new JTextField(5);
        outcomePanel.add(new JLabel(MESSAGES.getString("loserRp"), SwingConstants.TRAILING));
        BaseTextField.setToolTipText(MESSAGES.getString("numRpToGiveLoser.toolTip"));
        BaseTextField.setName("RPForLoser");
        outcomePanel.add(BaseTextField);

        SpringLayoutHelper.setupSpringGrid(outcomePanel, 2, 4);

        outcomeBox.add(new JLabel(MESSAGES.getString("rewardPoints")));

        BaseCheckBox = new JCheckBox(MESSAGES.getString("winnerOnlyGetsRp"));
        BaseCheckBox.setToolTipText(MESSAGES.getString("useToRestrictAttackDefRp.toolTip"));
        BaseCheckBox.setName("OnlyGiveRPtoWinners");
        outcomeBox.add(BaseCheckBox);

        outcomeBox.add(outcomePanel);
        outcomeBox.setBorder(ClientTheme.createLineBorder());

        BaseTextField = new JTextField(5);
        penaltyPanel.add(new JLabel(MESSAGES.getString("minBvDifference"), SwingConstants.TRAILING));
        BaseTextField.setToolTipText(
              MESSAGES.getString("noteThisIsADoubleField.toolTip"));
        BaseTextField.setName("MinBVDifferenceForFullPay");
        penaltyPanel.add(BaseTextField);

        BaseTextField = new JTextField(5);
        penaltyPanel.add(new JLabel(MESSAGES.getString("bvFailurePaymentMod"), SwingConstants.TRAILING));
        BaseTextField.setToolTipText(
              MESSAGES.getString("noteThisIsAnIntegerField.toolTip"));
        BaseTextField.setName("BVFailurePaymentModifier");
        penaltyPanel.add(BaseTextField);

        SpringLayoutHelper.setupSpringGrid(penaltyPanel, 4);
        penaltyBox.add(new JLabel(MESSAGES.getString("bvPaymentPenalties")));
        penaltyBox.add(penaltyPanel);
        penaltyBox.setBorder(ClientTheme.createLineBorder());

        BaseTextField = new JTextField(5);
        fleeingPanel.add(new JLabel(MESSAGES.getString("fledSalvageChance"), SwingConstants.TRAILING));
        BaseTextField.setToolTipText(
              MESSAGES.getString("noteThisIsAnIntegerField.toolTip2"));
        BaseTextField.setName("FledUnitSalvageChance");
        fleeingPanel.add(BaseTextField);

        BaseTextField = new JTextField(5);
        fleeingPanel.add(new JLabel(MESSAGES.getString("fledScrappedChance"), SwingConstants.TRAILING));
        BaseTextField.setToolTipText(
              MESSAGES.getString("noteThisIsAnIntegerField.toolTip3"));
        BaseTextField.setName("FledUnitScrappedChance");
        fleeingPanel.add(BaseTextField);

        BaseTextField = new JTextField(5);
        fleeingPanel.add(new JLabel(MESSAGES.getString("pushedSalvageChance"), SwingConstants.TRAILING));
        BaseTextField.setToolTipText(
              MESSAGES.getString("noteThisIsAnIntegerField.toolTip4"));
        BaseTextField.setName("PushedUnitSalvageChance");
        fleeingPanel.add(BaseTextField);

        BaseTextField = new JTextField(5);
        fleeingPanel.add(new JLabel(MESSAGES.getString("pushedScrappedChance"), SwingConstants.TRAILING));
        BaseTextField.setToolTipText(
              MESSAGES.getString("noteThisIsAnIntegerField.toolTip5"));
        BaseTextField.setName("PushedUnitScrappedChance");
        fleeingPanel.add(BaseTextField);

        BaseTextField = new JTextField(5);
        fleeingPanel.add(new JLabel(MESSAGES.getString("enginedUnitsScrapped"), SwingConstants.TRAILING));
        BaseTextField.setToolTipText(
              MESSAGES.getString("noteThisIsAnIntegerField.toolTip6"));
        BaseTextField.setName("EnginedUnitsScrappedChance");
        fleeingPanel.add(BaseTextField);

        BaseTextField = new JTextField(5);
        fleeingPanel.add(new JLabel(MESSAGES.getString("forcedSalvagedUnitsScrapped"), SwingConstants.TRAILING));
        BaseTextField.setToolTipText(
              MESSAGES.getString("noteThisIsAnIntegerField.toolTip7"));
        BaseTextField.setName("ForcedSalvageUnitsScrappedChance");
        fleeingPanel.add(BaseTextField);

        JPanel separateSalvagePanel = new JPanel();
        separateSalvagePanel.setLayout(new BoxLayout(separateSalvagePanel, BoxLayout.Y_AXIS));
        JPanel checkBoxPanel = new JPanel();
        JPanel salvageOptionsPanel = new JPanel();

        BaseCheckBox = new JCheckBox(MESSAGES.getString("useSeparateLeggedGyroedSalvageChance"));
        BaseCheckBox.setName("UseSeparateLegAndGyroScrappedChance");
        checkBoxPanel.add(BaseCheckBox);

        BaseTextField = new JTextField(5);
        salvageOptionsPanel.add(new JLabel(MESSAGES.getString("gyroDUnitsScrapped"), SwingConstants.TRAILING));
        BaseTextField.setToolTipText(
              MESSAGES.getString("noteThisIsAnIntegerField.toolTip8"));
        BaseTextField.setName("GyroedUnitsScrappedChance");
        salvageOptionsPanel.add(BaseTextField);

        salvageOptionsPanel.add(new JLabel("    "));

        BaseTextField = new JTextField(5);
        salvageOptionsPanel.add(new JLabel(MESSAGES.getString("leggedUnitsScrapped"), SwingConstants.TRAILING));
        BaseTextField.setToolTipText(
              MESSAGES.getString("noteThisIsAnIntegerField.toolTip9"));
        BaseTextField.setName("LeggedUnitsScrappedChance");
        salvageOptionsPanel.add(BaseTextField);

        separateSalvagePanel.add(checkBoxPanel);
        separateSalvagePanel.add(salvageOptionsPanel);

        SpringLayoutHelper.setupSpringGrid(fleeingPanel, 4);
        fleeingBox.add(new JLabel(MESSAGES.getString("fleeingPenalties")));
        fleeingBox.add(fleeingPanel);
        fleeingBox.add(separateSalvagePanel);
        fleeingBox.setBorder(ClientTheme.createLineBorder());

        attackerBox.add(new JLabel(MESSAGES.getString("attacker")));
        attackerBox.add(attackerPanel);

        attackerBox.setBorder(ClientTheme.createLineBorder());

        defenderBox.add(new JLabel(MESSAGES.getString("defender")));
        defenderBox.add(defenderPanel);

        defenderBox.setBorder(ClientTheme.createLineBorder());

        opResultsBox.add(attackerBox);
        opResultsBox.add(defenderBox);
        masterBox.add(opResultsBox);
        masterBox.add(outcomeBox);
        masterBox.add(penaltyBox);
        masterBox.add(fleeingBox);

        opResultsPanel.add(masterBox);

        /*
         * Salvage
         *
         * Set up the Salvage panel,who gets payed what and how much
         *
         */

        JPanel salvageBox = new JPanel();
        salvageBox.setLayout(new BoxLayout(salvageBox, BoxLayout.X_AXIS));

        masterBox = new JPanel();
        masterBox.setLayout(new SpringLayout());

        attackerBox = new JPanel();
        attackerBox.setLayout(new BoxLayout(attackerBox, BoxLayout.Y_AXIS));
        defenderBox = new JPanel();
        defenderBox.setLayout(new BoxLayout(defenderBox, BoxLayout.Y_AXIS));

        attackerPanel = new JPanel(new SpringLayout());
        defenderPanel = new JPanel(new SpringLayout());

        BaseTextField = new JTextField();
        attackerPanel.add(new JLabel(MESSAGES.getString("baseSalvage"), SwingConstants.TRAILING));
        BaseTextField.setToolTipText(MESSAGES.getString("attackerStartingSalvageRateIfHe.toolTip"));
        BaseTextField.setName("BaseAttackerSalvagePercent");
        attackerPanel.add(BaseTextField);

        BaseTextField = new JTextField();
        attackerPanel.add(new JLabel(MESSAGES.getString("salvageAdjustment"), SwingConstants.TRAILING));
        BaseTextField.setToolTipText(
              MESSAGES.getString("adjustmentAfterEachSalvageAttemptIe.toolTip"));
        BaseTextField.setName("AttackerSalvageAdjustment");
        attackerPanel.add(BaseTextField);

        BaseTextField = new JTextField();
        attackerPanel.add(new JLabel(MESSAGES.getString("bvToBoostSalvage"), SwingConstants.TRAILING));
        BaseTextField.setToolTipText(
              MESSAGES.getString("unitbvBvtoboostIsTheStartingCost.toolTip"));
        BaseTextField.setName("BVToBoostAttackerSalvageCost");
        attackerPanel.add(BaseTextField);

        BaseTextField = new JTextField();
        attackerPanel.add(new JLabel(MESSAGES.getString("salvageCostMod"), SwingConstants.TRAILING));
        BaseTextField.setToolTipText(
              MESSAGES.getString("salvageCostMultiplierIsADouble.toolTip"));
        BaseTextField.setName("AttackerSalvageCostModifier");
        attackerPanel.add(BaseTextField);

        SpringLayoutHelper.setupSpringGrid(attackerPanel, 4, 2);

        BaseTextField = new JTextField();
        defenderPanel.add(new JLabel(MESSAGES.getString("baseSalvage"), SwingConstants.TRAILING));
        BaseTextField.setToolTipText(MESSAGES.getString("defenderStartingSalvageRateIfHe.toolTip"));
        BaseTextField.setName("BaseDefenderSalvagePercent");
        defenderPanel.add(BaseTextField);

        BaseTextField = new JTextField();
        defenderPanel.add(new JLabel(MESSAGES.getString("salvageAdjustment"), SwingConstants.TRAILING));
        BaseTextField.setToolTipText(
              MESSAGES.getString("adjustmentAfterEachSalvageAttemptIe.toolTip"));
        BaseTextField.setName("DefenderSalvageAdjustment");
        defenderPanel.add(BaseTextField);

        BaseTextField = new JTextField();
        defenderPanel.add(new JLabel(MESSAGES.getString("bvToBoostSalvage"), SwingConstants.TRAILING));
        BaseTextField.setToolTipText(
              MESSAGES.getString("unitbvBvtoboostIsTheStartingCost.toolTip"));
        BaseTextField.setName("BVToBoostDefenderSalvageCost");
        defenderPanel.add(BaseTextField);

        BaseTextField = new JTextField();
        defenderPanel.add(new JLabel(MESSAGES.getString("salvageCostMod"), SwingConstants.TRAILING));
        BaseTextField.setToolTipText(
              MESSAGES.getString("salvageCostMultiplierIsADouble.toolTip"));
        BaseTextField.setName("DefenderSalvageCostModifier");
        defenderPanel.add(BaseTextField);

        SpringLayoutHelper.setupSpringGrid(defenderPanel, 4, 2);

        attackerBox.add(new JLabel(MESSAGES.getString("attacker")));
        attackerBox.add(attackerPanel);

        attackerBox.setBorder(ClientTheme.createLineBorder());

        defenderBox.add(new JLabel(MESSAGES.getString("defender")));
        defenderBox.add(defenderPanel);

        defenderBox.setBorder(ClientTheme.createLineBorder());

        salvageBox.add(attackerBox);
        salvageBox.add(defenderBox);
        //masterBox.add(salvageBox);

        BaseCheckBox = new JCheckBox(MESSAGES.getString("attackerSalvagesOwnUnits"));
        BaseCheckBox.setToolTipText(MESSAGES.getString("ifTrueAttackerGetsAllHis.toolTip"));
        BaseCheckBox.setName("AttackerAlwaysSalvagesOwnUnits");
        masterBox.add(BaseCheckBox);

        BaseCheckBox = new JCheckBox(MESSAGES.getString("meksLostOnlyWithoutCenterTorso"));
        BaseCheckBox.setToolTipText(MESSAGES.getString("meksLostOnlyWithoutCenterTorso.toolTip"));
        BaseCheckBox.setName("MeksLostOnlyWithoutCenterTorso");
        masterBox.add(BaseCheckBox);


        BaseCheckBox = new JCheckBox(MESSAGES.getString("winnerSalvagesOwnUnits"));
        BaseCheckBox.setToolTipText(MESSAGES.getString("ifTrueWinnerGetsAllHis.toolTip"));
        BaseCheckBox.setName("WinnerAlwaysSalvagesOwnUnits");
        masterBox.add(BaseCheckBox);
        //masterBox.add(salvageBox);

        BaseCheckBox = new JCheckBox(MESSAGES.getString("defenderSalvagesOwnUnits"));
        BaseCheckBox.setToolTipText(MESSAGES.getString("ifTrueDefenderGetsAllHis.toolTip"));
        BaseCheckBox.setName("DefenderAlwaysSalvagesOwnUnits");
        masterBox.add(BaseCheckBox);
        //masterBox.add(salvageBox);

        BaseCheckBox = new JCheckBox(MESSAGES.getString("supportUnitsGoToSalvagePool"));
        BaseCheckBox.setToolTipText(
              MESSAGES.getString("ifTrueSupportUnitsArtyMul.toolTip"));
        BaseCheckBox.setName("SupportUnitsAreSalvageable");
        masterBox.add(BaseCheckBox);
        //masterBox.add(salvageBox);

        BaseCheckBox = new JCheckBox(MESSAGES.getString("destroyAllSalvage"));
        BaseCheckBox.setToolTipText(
              MESSAGES.getString("moveSalvageListToTheDestroyed.toolTip"));
        BaseCheckBox.setName("DestroyAllSalvage");
        masterBox.add(BaseCheckBox);
        //masterBox.add(salvageBox);

        SpringLayoutHelper.setupSpringGrid(masterBox, 2);
        salvagePanel.setLayout(new VerticalLayout(5, VerticalLayout.CENTER, VerticalLayout.TOP));
        salvagePanel.add(masterBox);
        salvagePanel.add(salvageBox);

        /*
         * Newbie Operations
         *
         * Set up the Newbie Operations panel,How you want to let the noobs play
         *
         */

        JPanel newbieBox = new JPanel();
        newbieBox.setLayout(new BoxLayout(newbieBox, BoxLayout.Y_AXIS));

        JPanel newbiePanel1 = new JPanel(new SpringLayout());
        JPanel newbiePanel2 = new JPanel(new SpringLayout());
        JPanel newbiePanel3 = new JPanel(new SpringLayout());
        JPanel newbiePanel4 = new JPanel(new SpringLayout());

        BaseCheckBox = new JCheckBox(MESSAGES.getString("allowSolToUse"));
        BaseCheckBox.setToolTipText(MESSAGES.getString("setTrueToAllowANewbie.toolTip"));
        BaseCheckBox.setName("AllowSOLToUse");
        newbiePanel1.add(BaseCheckBox);

        BaseCheckBox = new JCheckBox(MESSAGES.getString("allowAgainstSol"));
        BaseCheckBox.setToolTipText(MESSAGES.getString("setTrueToAllowAPlayer.toolTip"));
        BaseCheckBox.setName("AllowAgainstSOL");
        newbiePanel1.add(BaseCheckBox);

        BaseCheckBox = new JCheckBox(MESSAGES.getString("allowForNonconquer"));
        BaseCheckBox.setToolTipText(MESSAGES.getString("setFalseToForbidNonConquer.toolTip"));
        BaseCheckBox.setName("AllowNonConqToUse");
        newbiePanel1.add(BaseCheckBox);

        BaseCheckBox = new JCheckBox(MESSAGES.getString("allowAgainstNonconquer"));
        BaseCheckBox.setToolTipText(MESSAGES.getString("setFalseToForbidPlayersFrom.toolTip"));
        BaseCheckBox.setName("AllowAgainstNonConq");
        newbiePanel1.add(BaseCheckBox);

        SpringLayoutHelper.setupSpringGrid(newbiePanel1, 1, 4);

        BaseCheckBox = new JCheckBox(MESSAGES.getString("solPilotsGainXp"));
        BaseCheckBox.setToolTipText(MESSAGES.getString("setTrueToAllowSolPlayer.toolTip"));
        BaseCheckBox.setName("SOLPilotsGainXP");
        newbiePanel2.add(BaseCheckBox);

        BaseCheckBox = new JCheckBox(MESSAGES.getString("housePilotsGainXp"));
        BaseCheckBox.setToolTipText(MESSAGES.getString("setTrueToAllowFactionUnits.toolTip"));
        BaseCheckBox.setName("HousePilotsGainXP");
        newbiePanel2.add(BaseCheckBox);

        BaseCheckBox = new JCheckBox(MESSAGES.getString("solPilotsCanLevel"));
        BaseCheckBox.setToolTipText(MESSAGES.getString("setTrueToAllowSolPlayer.toolTip2"));
        BaseCheckBox.setName("SOLPilotsCheckLevelUp");
        newbiePanel2.add(BaseCheckBox);

        BaseCheckBox = new JCheckBox(MESSAGES.getString("housePilotsCanLevel"));
        BaseCheckBox.setToolTipText(MESSAGES.getString("setTrueToAllowFactionUnits.toolTip2"));
        BaseCheckBox.setName("HousePilotsCheckLevelUp");
        newbiePanel2.add(BaseCheckBox);

        SpringLayoutHelper.setupSpringGrid(newbiePanel2, 1, 4);

        BaseCheckBox = new JCheckBox(MESSAGES.getString("payAllAsWinners"));
        BaseCheckBox.setToolTipText(
              MESSAGES.getString("enableToPlayAllPlayersIn.toolTip"));
        BaseCheckBox.setName("PayAllAsWinners");
        newbiePanel3.add(BaseCheckBox);

        BaseCheckBox = new JCheckBox(MESSAGES.getString("countGameForRanking"));
        BaseCheckBox.setToolTipText(MESSAGES.getString("setToTrueInOrderTo.toolTip"));
        BaseCheckBox.setName("CountGameForRanking");
        newbiePanel3.add(BaseCheckBox);

        BaseCheckBox = new JCheckBox(MESSAGES.getString("noStatisticsMode"));
        BaseCheckBox.setToolTipText(
              MESSAGES.getString("ifEnabledStatsWillNotBe.toolTip"));
        BaseCheckBox.setName("NoStatisticsMode");
        newbiePanel3.add(BaseCheckBox);

        BaseCheckBox = new JCheckBox(MESSAGES.getString("noDestructionMode"));
        BaseCheckBox.setToolTipText(
              MESSAGES.getString("ifEnabledNoUnitsWillBe.toolTip"));
        BaseCheckBox.setName("NoDestructionMode");
        newbiePanel3.add(BaseCheckBox);

        BaseCheckBox = new JCheckBox(MESSAGES.getString("payTechs"));
        BaseCheckBox.setToolTipText(MESSAGES.getString("setFalseToTurnOffTechnician.toolTip"));
        BaseCheckBox.setName("PayTechsForGame");
        newbiePanel3.add(BaseCheckBox);

        BaseCheckBox = new JCheckBox(MESSAGES.getString("allowInFaction"));
        BaseCheckBox.setToolTipText(
              MESSAGES.getString("ifEnabledThenPlayersInThe.toolTip"));
        BaseCheckBox.setName("AllowInFaction");
        newbiePanel3.add(BaseCheckBox);

        BaseCheckBox = new JCheckBox(MESSAGES.getString("onlyForFronts"));
        BaseCheckBox.setToolTipText(MESSAGES.getString("onlyForFronts.toolTip"));
        BaseCheckBox.setName("OnlyForFronts");
        newbiePanel3.add(BaseCheckBox);

        SpringLayoutHelper.setupSpringGrid(newbiePanel3, 4);

        newbiePanel4.add(new JLabel(MESSAGES.getString("countGameForProduction"), SwingConstants.TRAILING));

        BaseTextField = new JTextField(5);
        BaseTextField.setToolTipText(
              MESSAGES.getString("doubleControlsAmountOfProductionPlayers.toolTip"));
        BaseTextField.setName("CountGameForProduction");
        newbiePanel4.add(BaseTextField);
        SpringLayoutHelper.setupSpringGrid(newbiePanel4, 1, 2);

        newbieBox.add(newbiePanel1);
        newbieBox.add(newbiePanel2);
        newbieBox.add(newbiePanel3);
        newbieBox.add(newbiePanel4);

        newbieOpsPanel.add(newbieBox);

        /*
         * Meta Awards
         *
         * Set up the Meta Awards panel,Set what your faction gets for this op.
         * Land, Units, Components
         *
         */

        JPanel metaBox = new JPanel();
        metaBox.setLayout(new BoxLayout(metaBox, BoxLayout.X_AXIS));

        JPanel capsBox = new JPanel();
        capsBox.setLayout(new BoxLayout(capsBox, BoxLayout.Y_AXIS));

        masterBox = new JPanel();
        masterBox.setLayout(new BoxLayout(masterBox, BoxLayout.Y_AXIS));

        JPanel destructionBox = new JPanel();
        destructionBox.setLayout(new BoxLayout(destructionBox, BoxLayout.Y_AXIS));
        destructionBox.setPreferredSize(new Dimension(746, 104));
        destructionBox.setMaximumSize(new Dimension(746, 104));
        destructionBox.setMinimumSize(new Dimension(746, 104));

        attackerBox = new JPanel();
        attackerBox.setLayout(new BoxLayout(attackerBox, BoxLayout.Y_AXIS));
        defenderBox = new JPanel();
        defenderBox.setLayout(new BoxLayout(defenderBox, BoxLayout.Y_AXIS));
        defenderBox.setPreferredSize(new Dimension(372, 204));
        defenderBox.setMaximumSize(new Dimension(372, 204));
        defenderBox.setMinimumSize(new Dimension(372, 204));

        JPanel capsPanel = new JPanel(new SpringLayout());
        JPanel destructionPanel = new JPanel(new SpringLayout());
        JPanel destructionCapPanel = new JPanel(new SpringLayout());
        attackerPanel = new JPanel(new SpringLayout());
        defenderPanel = new JPanel(new SpringLayout());

        BaseTextField = new JTextField(5);
        attackerPanel.add(new JLabel(MESSAGES.getString("baseConquer"), SwingConstants.TRAILING));
        BaseTextField.setToolTipText(MESSAGES.getString("basePointsOfAPlanetTaken.toolTip"));
        BaseTextField.setName("AttackerBaseConquestAmount");
        attackerPanel.add(BaseTextField);

        BaseTextField = new JTextField(5);
        attackerPanel.add(new JLabel(MESSAGES.getString("conquerBvMod"), SwingConstants.TRAILING));
        BaseTextField.setToolTipText(MESSAGES.getString("amountOfBvNeededForExtra.toolTip"));
        BaseTextField.setName("AttackerConquestBVAdjustment");
        attackerPanel.add(BaseTextField);

        BaseTextField = new JTextField(5);
        attackerPanel.add(new JLabel(MESSAGES.getString("conquerUnitMod"), SwingConstants.TRAILING));
        BaseTextField.setToolTipText(MESSAGES.getString("numberOfUnitsNeededForExtra.toolTip"));
        BaseTextField.setName("AttackerConquestUnitAdjustment");
        attackerPanel.add(BaseTextField);

        BaseTextField = new JTextField(5);
        attackerPanel.add(new JLabel(MESSAGES.getString("baseDelayAmount"), SwingConstants.TRAILING));
        BaseTextField.setToolTipText(MESSAGES.getString("baseMiniTicksDelayCausedBy.toolTip"));
        BaseTextField.setName("AttackerBaseDelayAmount");
        attackerPanel.add(BaseTextField);

        BaseTextField = new JTextField(5);
        attackerPanel.add(new JLabel(MESSAGES.getString("delayBvMod"), SwingConstants.TRAILING));
        BaseTextField.setToolTipText(MESSAGES.getString("amountOfBvNeededForExtra.toolTip2"));
        BaseTextField.setName("AttackerDelayBVAdjustment");
        attackerPanel.add(BaseTextField);

        BaseTextField = new JTextField(5);
        attackerPanel.add(new JLabel(MESSAGES.getString("delayUnitMod"), SwingConstants.TRAILING));
        BaseTextField.setToolTipText(MESSAGES.getString("numberOfUnitsNeededForExtra.toolTip2"));
        BaseTextField.setName("AttackerDelayUnitAdjustment");
        attackerPanel.add(BaseTextField);

        BaseTextField = new JTextField(5);
        attackerPanel.add(new JLabel(MESSAGES.getString("baseComponents"), SwingConstants.TRAILING));
        BaseTextField.setToolTipText(MESSAGES.getString("baseComponentsTakenByWinningAttacker.toolTip"));
        BaseTextField.setName("AttackerBasePPAmount");
        attackerPanel.add(BaseTextField);

        BaseTextField = new JTextField(5);
        attackerPanel.add(new JLabel(MESSAGES.getString("componentBvMod"), SwingConstants.TRAILING));
        BaseTextField.setToolTipText(MESSAGES.getString("amountOfBvNeededForExtra.toolTip3"));
        BaseTextField.setName("AttackerPPBVAdjustment");
        attackerPanel.add(BaseTextField);

        BaseTextField = new JTextField(5);
        attackerPanel.add(new JLabel(MESSAGES.getString("componentUnitMod"), SwingConstants.TRAILING));
        BaseTextField.setToolTipText(MESSAGES.getString("numberOfUnitsNeededForExtra.toolTip3"));
        BaseTextField.setName("AttackerPPUnitAdjustment");
        attackerPanel.add(BaseTextField);

        BaseTextField = new JTextField(5);
        attackerPanel.add(new JLabel(MESSAGES.getString("unitsTaken"), SwingConstants.TRAILING));
        BaseTextField.setToolTipText(MESSAGES.getString("baseNumberOfUnitsTakenBy.toolTip"));
        BaseTextField.setName("AttackerBaseUnitsTaken");
        attackerPanel.add(BaseTextField);

        BaseTextField = new JTextField(5);
        attackerPanel.add(new JLabel(MESSAGES.getString("unitsBvMod"), SwingConstants.TRAILING));
        BaseTextField.setToolTipText(MESSAGES.getString("bvToTakeAnAdditionalUnit.toolTip"));
        BaseTextField.setName("AttackerUnitsBVAdjustment");
        attackerPanel.add(BaseTextField);

        BaseTextField = new JTextField(5);
        attackerPanel.add(new JLabel(MESSAGES.getString("unitsUnitMod"), SwingConstants.TRAILING));
        BaseTextField.setToolTipText(MESSAGES.getString("unitsToTakeAnAdditionalUnit.toolTip"));
        BaseTextField.setName("AttackerUnitsUnitAdjustment");
        attackerPanel.add(BaseTextField);

        BaseTextField = new JTextField(5);
        attackerPanel.add(new JLabel(MESSAGES.getString("factoryUnitsTaken"), SwingConstants.TRAILING));
        BaseTextField.setToolTipText(
              MESSAGES.getString("baseNumberOfUnitsTakenBy.toolTip2"));
        BaseTextField.setName("AttackerBaseFactoryUnitsTaken");
        attackerPanel.add(BaseTextField);

        BaseTextField = new JTextField(5);
        attackerPanel.add(new JLabel(MESSAGES.getString("factoryUnitsBvMod"), SwingConstants.TRAILING));
        BaseTextField.setToolTipText(MESSAGES.getString("bvToTakeAnAdditionalFactory.toolTip"));
        BaseTextField.setName("AttackerFactoryUnitsBVAdjustment");
        attackerPanel.add(BaseTextField);

        BaseTextField = new JTextField(5);
        attackerPanel.add(new JLabel(MESSAGES.getString("factoryUnitsUnitMod"), SwingConstants.TRAILING));
        BaseTextField.setToolTipText(MESSAGES.getString("unitsToTakeAnAdditionalFactory.toolTip"));
        BaseTextField.setName("AttackerFactoryUnitsUnitAdjustment");
        attackerPanel.add(BaseTextField);

        BaseTextField = new JTextField(5);
        attackerPanel.add(new JLabel(MESSAGES.getString("targetOpMod"), SwingConstants.TRAILING));
        BaseTextField.setToolTipText(
              MESSAGES.getString("opAdjustmentsAreUsedToIncrease.toolTip"));
        BaseTextField.setName("AttackerTargetOpAdjustment");
        attackerPanel.add(BaseTextField);

        BaseTextField = new JTextField(5);
        attackerPanel.add(new JLabel(MESSAGES.getString("factoryUnitsToPlayerMax"), SwingConstants.TRAILING));
        BaseTextField.setToolTipText(
              MESSAGES.getString("maximumNumberOfUnitsToAward.toolTip"));
        BaseTextField.setName("AttackerAwardFactoryUnitsTakenToPlayerMax");
        attackerPanel.add(BaseTextField);

        BaseTextField = new JTextField(5);
        attackerPanel.add(new JLabel(MESSAGES.getString("maxAwardBvPercent"), SwingConstants.TRAILING));
        BaseTextField.setToolTipText(
              MESSAGES.getString("maximumBvOfSingleUnitTo.toolTip"));
        BaseTextField.setName("AttackerAwardFactoryUnitsTakenToPlayerBVPercent");
        attackerPanel.add(BaseTextField);

        BaseTextField = new JTextField(5);
        attackerPanel.add(new JLabel(MESSAGES.getString("maxTotalAwardBvPercent"), SwingConstants.TRAILING));
        BaseTextField.setToolTipText(
              MESSAGES.getString("maximumTotalBvOfUnitsTo.toolTip"));
        BaseTextField.setName("AttackerAwardFactoryUnitsTakenToPlayerMaxBVPercent");
        attackerPanel.add(BaseTextField);

        SpringLayoutHelper.setupSpringGrid(attackerPanel, 4);
        // *** START new valid factory panel
        JPanel validAttackerFactoryPanel = new JPanel(new SpringLayout());

        validAttackerFactoryPanel.add(new JLabel(MESSAGES.getString("validFactoryTypesToCaptureFrom")));
        BaseCheckBox = new JCheckBox(MESSAGES.getString("mekFactories"));
        BaseCheckBox.setToolTipText(MESSAGES.getString("onlyCaptureComponentsAndForceProduce.toolTip"));
        BaseCheckBox.setName("ForceProduceAndCaptureMeks");
        validAttackerFactoryPanel.add(BaseCheckBox);

        BaseCheckBox = new JCheckBox(MESSAGES.getString("veeFactories"));
        BaseCheckBox.setToolTipText(MESSAGES.getString("onlyCaptureComponentsAndForceProduce.toolTip2"));
        BaseCheckBox.setName("ForceProduceAndCaptureVees");
        validAttackerFactoryPanel.add(BaseCheckBox);

        BaseCheckBox = new JCheckBox(MESSAGES.getString("infFactories"));
        BaseCheckBox.setToolTipText(MESSAGES.getString("onlyCaptureComponentsAndForceProduce.toolTip3"));
        BaseCheckBox.setName("ForceProduceAndCaptureInfs");
        validAttackerFactoryPanel.add(BaseCheckBox);

        BaseCheckBox = new JCheckBox(MESSAGES.getString("baFactories"));
        BaseCheckBox.setToolTipText(MESSAGES.getString("onlyCaptureComponentsAndForceProduce.toolTip4"));
        BaseCheckBox.setName("ForceProduceAndCaptureBAs");
        validAttackerFactoryPanel.add(BaseCheckBox);

        BaseCheckBox = new JCheckBox(MESSAGES.getString("aeroFactories"));
        BaseCheckBox.setToolTipText(MESSAGES.getString("onlyCaptureComponentsAndForceProduce.toolTip5"));
        BaseCheckBox.setName("ForceProduceAndCaptureAeros");
        validAttackerFactoryPanel.add(BaseCheckBox);

        BaseCheckBox = new JCheckBox(MESSAGES.getString("protoFactories"));
        BaseCheckBox.setToolTipText(MESSAGES.getString("onlyCaptureComponentsAndForceProduce.toolTip6"));
        BaseCheckBox.setName("ForceProduceAndCaptureProtos");
        validAttackerFactoryPanel.add(BaseCheckBox);

        SpringLayoutHelper.setupSpringGrid(validAttackerFactoryPanel, 1);
        // *** END new valid factory panel

        BaseTextField = new JTextField(5);
        defenderPanel.add(new JLabel(MESSAGES.getString("baseConquer"), SwingConstants.TRAILING));
        BaseTextField.setToolTipText(MESSAGES.getString("basePointsOfAPlanetTaken.toolTip2"));
        BaseTextField.setName("DefenderBaseConquestAmount");
        defenderPanel.add(BaseTextField);

        BaseTextField = new JTextField(5);
        defenderPanel.add(new JLabel(MESSAGES.getString("conquerBvMod"), SwingConstants.TRAILING));
        BaseTextField.setToolTipText(MESSAGES.getString("amountOfBvNeededForExtra.toolTip"));
        BaseTextField.setName("DefenderConquestBVAdjustment");
        defenderPanel.add(BaseTextField);

        BaseTextField = new JTextField(5);
        defenderPanel.add(new JLabel(MESSAGES.getString("conquerUnitMod"), SwingConstants.TRAILING));
        BaseTextField.setToolTipText(MESSAGES.getString("numberOfUnitsNeededForExtra.toolTip"));
        BaseTextField.setName("DefenderConquestUnitAdjustment");
        defenderPanel.add(BaseTextField);

        BaseTextField = new JTextField(5);
        defenderPanel.add(new JLabel(MESSAGES.getString("baseDelayAmount"), SwingConstants.TRAILING));
        BaseTextField.setToolTipText(MESSAGES.getString("baseMiniTicksRepairCausedBy.toolTip"));
        BaseTextField.setName("DefenderBaseDelayAmount");
        defenderPanel.add(BaseTextField);

        BaseTextField = new JTextField(5);
        defenderPanel.add(new JLabel(MESSAGES.getString("delayBvMod"), SwingConstants.TRAILING));
        BaseTextField.setToolTipText(MESSAGES.getString("amountOfBvNeededForExtra.toolTip4"));
        BaseTextField.setName("DefenderDelayBVAdjustment");
        defenderPanel.add(BaseTextField);

        BaseTextField = new JTextField(5);
        defenderPanel.add(new JLabel(MESSAGES.getString("delayUnitMod"), SwingConstants.TRAILING));
        BaseTextField.setToolTipText(MESSAGES.getString("numberOfUnitsNeededForExtra.toolTip4"));
        BaseTextField.setName("DefenderDelayUnitAdjustment");
        defenderPanel.add(BaseTextField);

        BaseTextField = new JTextField(5);
        defenderPanel.add(new JLabel(MESSAGES.getString("baseComponents"), SwingConstants.TRAILING));
        BaseTextField.setToolTipText(MESSAGES.getString("baseComponentsTakenByWinningDefender.toolTip"));
        BaseTextField.setName("DefenderBasePPAmount");
        defenderPanel.add(BaseTextField);

        BaseTextField = new JTextField(5);
        defenderPanel.add(new JLabel(MESSAGES.getString("componentBvMod"), SwingConstants.TRAILING));
        BaseTextField.setToolTipText(MESSAGES.getString("amountOfBvNeededForExtra.toolTip3"));
        BaseTextField.setName("DefenderPPBVAdjustment");
        defenderPanel.add(BaseTextField);

        BaseTextField = new JTextField(5);
        defenderPanel.add(new JLabel(MESSAGES.getString("componentUnitMod"), SwingConstants.TRAILING));
        BaseTextField.setToolTipText(MESSAGES.getString("numberOfUnitsNeededForExtra.toolTip3"));
        BaseTextField.setName("DefenderPPUnitAdjustment");
        defenderPanel.add(BaseTextField);

        BaseTextField = new JTextField(5);
        defenderPanel.add(new JLabel(MESSAGES.getString("targetOpMod"), SwingConstants.TRAILING));
        BaseTextField.setToolTipText(
              MESSAGES.getString("opAdjustmentsAreUsedToIncrease.toolTip2"));
        BaseTextField.setName("DefenderTargetOpAdjustment");
        defenderPanel.add(BaseTextField);

        SpringLayoutHelper.setupSpringGrid(defenderPanel, 4);

        BaseTextField = new JTextField(5);
        capsPanel.add(new JLabel(MESSAGES.getString("conquerCap"), SwingConstants.TRAILING));
        BaseTextField.setToolTipText(MESSAGES.getString("maxAmountOfToTakeRegardless.toolTip"));
        BaseTextField.setName("ConquestAmountCap");
        capsPanel.add(BaseTextField);

        BaseTextField = new JTextField(5);
        capsPanel.add(new JLabel(MESSAGES.getString("delayCap"), SwingConstants.TRAILING));
        BaseTextField.setToolTipText(MESSAGES.getString("maxAmountOfDelayToApply.toolTip"));
        BaseTextField.setName("DelayAmountCap");
        capsPanel.add(BaseTextField);

        BaseTextField = new JTextField(5);
        capsPanel.add(new JLabel(MESSAGES.getString("componentCap"), SwingConstants.TRAILING));
        BaseTextField.setToolTipText(MESSAGES.getString("maxOfPpToTakeGenerate.toolTip"));
        BaseTextField.setName("PPCapptureCap");
        capsPanel.add(BaseTextField);

        BaseTextField = new JTextField(5);
        capsPanel.add(new JLabel(MESSAGES.getString("unitCap"), SwingConstants.TRAILING));
        BaseTextField.setToolTipText(MESSAGES.getString("ceilingOnNumberOfUnitsWhich.toolTip"));
        BaseTextField.setName("UnitCaptureCap");
        capsPanel.add(BaseTextField);

        SpringLayoutHelper.setupSpringGrid(capsPanel, 1, 8);

        BaseTextField = new JTextField(5);
        destructionCapPanel.add(new JLabel(MESSAGES.getString("componentCap"), SwingConstants.TRAILING));
        BaseTextField.setToolTipText(MESSAGES.getString("ceilingOnNumberOfComponentsWhich.toolTip"));
        BaseTextField.setName("PPDestructionCap");
        destructionCapPanel.add(BaseTextField);

        BaseTextField = new JTextField(5);
        destructionCapPanel.add(new JLabel(MESSAGES.getString("unitCap"), SwingConstants.TRAILING));
        BaseTextField.setToolTipText(MESSAGES.getString("ceilingOnNumberOfUnitsWhich.toolTip2"));
        BaseTextField.setName("UnitDestructionCap");
        destructionCapPanel.add(BaseTextField);

        BaseTextField = new JTextField(5);
        destructionPanel.add(new JLabel(MESSAGES.getString("baseUnits"), SwingConstants.TRAILING));
        BaseTextField.setToolTipText(MESSAGES.getString("baseNumberOfUnitsToDestroy.toolTip"));
        BaseTextField.setName("BaseUnitsDestroyed");
        destructionPanel.add(BaseTextField);

        BaseTextField = new JTextField(5);
        destructionPanel.add(new JLabel(MESSAGES.getString("unitsBvAdjust"), SwingConstants.TRAILING));
        BaseTextField.setToolTipText(MESSAGES.getString("numberOfUnitsToDestroyBased.toolTip"));
        BaseTextField.setName("DestroyedUnitsBVAdjustment");
        destructionPanel.add(BaseTextField);

        BaseTextField = new JTextField(5);
        destructionPanel.add(new JLabel(MESSAGES.getString("unitUnitAdjust"), SwingConstants.TRAILING));
        BaseTextField.setToolTipText(MESSAGES.getString("numberOfUnitsToDestroyBased.toolTip2"));
        BaseTextField.setName("DestroyedUnitsUnitAdjustment");
        destructionPanel.add(BaseTextField);

        BaseTextField = new JTextField(5);
        destructionPanel.add(new JLabel(MESSAGES.getString("baseComponents"), SwingConstants.TRAILING));
        BaseTextField.setToolTipText(MESSAGES.getString("baseNumberOfComponentsToDestroy.toolTip"));
        BaseTextField.setName("BasePPDestroyed");
        destructionPanel.add(BaseTextField);

        BaseTextField = new JTextField(5);
        destructionPanel.add(new JLabel(MESSAGES.getString("componentBvAdjust"), SwingConstants.TRAILING));
        BaseTextField.setToolTipText(MESSAGES.getString("numberOfComponentsToDestroyBased.toolTip"));
        BaseTextField.setName("DestroyedPPBVAdjustment");
        destructionPanel.add(BaseTextField);

        BaseTextField = new JTextField(5);
        destructionPanel.add(new JLabel(MESSAGES.getString("unitComponentAdjust"), SwingConstants.TRAILING));
        BaseTextField.setToolTipText(MESSAGES.getString("numberOfComponentsToDestroyBased.toolTip2"));
        BaseTextField.setName("DestroyedPPUnitAdjustment");
        destructionPanel.add(BaseTextField);

        SpringLayoutHelper.setupSpringGrid(destructionPanel, 6);
        SpringLayoutHelper.setupSpringGrid(destructionCapPanel, 4);

        destructionBox.add(new JLabel(MESSAGES.getString("destruction")));
        destructionBox.add(destructionCapPanel);
        destructionBox.add(destructionPanel);
        destructionBox.setBorder(ClientTheme.createLineBorder());

        attackerBox.add(new JLabel(MESSAGES.getString("attacker")));
        BaseCheckBox = new JCheckBox(MESSAGES.getString("unitsTakenFirst"));
        BaseCheckBox.setToolTipText(
              MESSAGES.getString("ifEnabledThenTheAttackerWill.toolTip"));
        BaseCheckBox.setName("AttackerUnitsTakenBeforeFightStarts");
        attackerBox.add(BaseCheckBox);

        BaseCheckBox = new JCheckBox(MESSAGES.getString("unclaimedLand"));
        BaseCheckBox.setToolTipText(
              MESSAGES.getString("ifEnabledThenTheAttackerCan.toolTip"));
        BaseCheckBox.setName("AttackerAllowAgainstUnclaimedLand");
        attackerBox.add(BaseCheckBox);

        attackerBox.add(attackerPanel);

        attackerBox.setBorder(ClientTheme.createLineBorder());

        defenderBox.add(new JLabel(MESSAGES.getString("defender")));
        defenderBox.add(defenderPanel);

        defenderBox.setBorder(ClientTheme.createLineBorder());

        capsBox.add(new JLabel(MESSAGES.getString("maxOperationWinnings")));
        capsBox.add(capsPanel);

        attackerBox.add(validAttackerFactoryPanel);

        metaBox.add(attackerBox);
        metaBox.add(defenderBox);

        masterBox.add(capsBox);
        masterBox.add(metaBox);
        masterBox.add(destructionBox);

        metaSetupPanel.add(masterBox);

        /*
         * Chicken/Leech
         *
         * Set up the Chicken/Leech panel,Set up what happens to those that flee and
         * those that don't pay attention to an attack.
         *
         */

        JPanel chickenLeechBox = new JPanel();
        chickenLeechBox.setLayout(new BoxLayout(metaBox, BoxLayout.X_AXIS));

        JPanel leechBox1 = new JPanel();
        leechBox1.setLayout(new BoxLayout(leechBox1, BoxLayout.Y_AXIS));

        JPanel leechPanel1 = new JPanel(new SpringLayout());
        JPanel leechPanel2 = new JPanel(new SpringLayout());
        JPanel leechPanel3 = new JPanel(new SpringLayout());
        JPanel leechPanel4 = new JPanel(new SpringLayout());

        BaseTextField = new JTextField(5);
        leechPanel1.add(new JLabel(MESSAGES.getString("chickenTime"), SwingConstants.TRAILING));
        BaseTextField.setToolTipText(MESSAGES.getString("timeInSecondsFromAttackInit.toolTip"));
        BaseTextField.setName("TimeToNondefensePenalty");
        leechPanel1.add(BaseTextField);

        BaseTextField = new JTextField(5);
        leechPanel1.add(new JLabel(MESSAGES.getString("totalAllowedLeeches"), SwingConstants.TRAILING));
        BaseTextField.setToolTipText(MESSAGES.getString("numLeechesBeforeAPlayerIs.toolTip"));
        BaseTextField.setName("LeechesToDeactivate");
        leechPanel1.add(BaseTextField);

        SpringLayoutHelper.setupSpringGrid(leechPanel1, 1, 4);

        BaseTextField = new JTextField(5);
        leechPanel2.add(new JLabel(MESSAGES.getString("rpPenalty"), SwingConstants.TRAILING));
        BaseTextField.setToolTipText(MESSAGES.getString("ofRpToTake.toolTip"));
        BaseTextField.setName("FlatRPChickenPenalty");
        leechPanel2.add(BaseTextField);

        BaseTextField = new JTextField(5);
        leechPanel2.add(new JLabel(MESSAGES.getString("expPenalty"), SwingConstants.TRAILING));
        BaseTextField.setToolTipText(MESSAGES.getString("ofExpToTake.toolTip"));
        BaseTextField.setName("FlatExpChickenPenalty");
        leechPanel2.add(BaseTextField);

        BaseTextField = new JTextField(5);
        leechPanel2.add(new JLabel(MESSAGES.getString("fluPenalty"), SwingConstants.TRAILING));
        BaseTextField.setToolTipText(MESSAGES.getString("ofInfToTake.toolTip"));
        BaseTextField.setName("FlatInfluenceChickenPenalty");
        leechPanel2.add(BaseTextField);

        BaseTextField = new JTextField(5);
        leechPanel2.add(new JLabel(MESSAGES.getString("moneyPenalty"), SwingConstants.TRAILING));
        BaseTextField.setToolTipText(MESSAGES.getString("ofCbillsToTake.toolTip"));
        BaseTextField.setName("FlatCBillChickenPenalty");
        leechPanel2.add(BaseTextField);

        SpringLayoutHelper.setupSpringGrid(leechPanel2, 2, 4);

        BaseTextField = new JTextField(5);
        leechPanel3.add(new JLabel(MESSAGES.getString("rpPenalty2"), SwingConstants.TRAILING));
        BaseTextField.setToolTipText(MESSAGES.getString("ofRpToTakeIE.toolTip"));
        BaseTextField.setName("PercentRPChickenPenalty");
        leechPanel3.add(BaseTextField);

        BaseTextField = new JTextField(5);
        leechPanel3.add(new JLabel(MESSAGES.getString("expPenalty2"), SwingConstants.TRAILING));
        BaseTextField.setToolTipText(MESSAGES.getString("ofExpToTakeIE.toolTip"));
        BaseTextField.setName("PercentExpChickenPenalty");
        leechPanel3.add(BaseTextField);

        BaseTextField = new JTextField(5);
        leechPanel3.add(new JLabel(MESSAGES.getString("fluPenalty2"), SwingConstants.TRAILING));
        BaseTextField.setToolTipText(MESSAGES.getString("ofFluToTakeIE.toolTip"));
        BaseTextField.setName("PercentInfluenceChickenPenalty");
        leechPanel3.add(BaseTextField);

        BaseTextField = new JTextField(5);
        leechPanel3.add(new JLabel(MESSAGES.getString("moneyPenalty2"), SwingConstants.TRAILING));
        BaseTextField.setToolTipText(MESSAGES.getString("ofMoneyToTakeIE.toolTip"));
        BaseTextField.setName("PercentCBillChickenPenalty");
        leechPanel3.add(BaseTextField);

        SpringLayoutHelper.setupSpringGrid(leechPanel3, 2, 4);

        BaseTextField = new JTextField(5);
        leechPanel4.add(new JLabel(MESSAGES.getString("landTaken"), SwingConstants.TRAILING));
        BaseTextField.setToolTipText(MESSAGES.getString("controlTransferredOnEachLeech.toolTip"));
        BaseTextField.setName("ConquestPerLeech");
        leechPanel4.add(BaseTextField);

        BaseTextField = new JTextField(5);
        leechPanel4.add(new JLabel(MESSAGES.getString("factoryDelaysTicks"), SwingConstants.TRAILING));
        BaseTextField.setToolTipText(MESSAGES.getString("delayToOnTargetFacilitiesW.toolTip"));
        BaseTextField.setName("DelayPerLeech");
        leechPanel4.add(BaseTextField);

        BaseTextField = new JTextField(5);
        leechPanel4.add(new JLabel(MESSAGES.getString("componentsTaken"), SwingConstants.TRAILING));
        BaseTextField.setToolTipText(MESSAGES.getString("componentsTakenWithEachLeech.toolTip"));
        BaseTextField.setName("ProdPointsPerLeech");
        leechPanel4.add(BaseTextField);

        BaseTextField = new JTextField(5);
        leechPanel4.add(new JLabel(MESSAGES.getString("unitsTaken"), SwingConstants.TRAILING));
        BaseTextField.setToolTipText(MESSAGES.getString("unitsTakenWithEachLeech.toolTip"));
        BaseTextField.setName("UnitsPerLeech");
        leechPanel4.add(BaseTextField);

        BaseTextField = new JTextField(5);
        leechPanel4.add(new JLabel(MESSAGES.getString("failurePenalty"), SwingConstants.TRAILING));
        BaseTextField.setToolTipText(
              MESSAGES.getString("componentsTakenIfNoOtherPenalty.toolTip"));
        BaseTextField.setName("FailurePenalty");
        leechPanel4.add(BaseTextField);

        SpringLayoutHelper.setupSpringGrid(leechPanel4, 4);

        leechBox1.add(leechPanel1);
        leechBox1.add(leechPanel2);
        leechBox1.add(leechPanel3);
        leechBox1.add(leechPanel4);

        chickenLeechPanel.add(leechBox1);

        /*
         * Pilot Panel
         *
         * Set up the Pilot Panel,Exp and leveling for pilots
         *
         */

        JPanel pilotExpBox = new JPanel();
        pilotExpBox.setLayout(new BoxLayout(pilotExpBox, BoxLayout.X_AXIS));

        JPanel pilotPanel = new JPanel(new SpringLayout());

        BaseTextField = new JTextField(5);
        pilotPanel.add(new JLabel(MESSAGES.getString("baseUnitExp"), SwingConstants.TRAILING));
        BaseTextField.setToolTipText(MESSAGES.getString("xpEarnedByAllSurvivingUnits.toolTip"));
        BaseTextField.setName("BaseUnitXP");
        pilotPanel.add(BaseTextField);

        BaseTextField = new JTextField(5);
        pilotPanel.add(new JLabel(MESSAGES.getString("survivingUnitAdjustment"), SwingConstants.TRAILING));
        BaseTextField.setToolTipText(
              MESSAGES.getString("bonusXpGivenToAllSurviving.toolTip"));
        BaseTextField.setName("UnitXPUnitsAdjustment");
        pilotPanel.add(BaseTextField);

        BaseTextField = new JTextField(5);
        pilotPanel.add(new JLabel(MESSAGES.getString("bvAdjustment"), SwingConstants.TRAILING));
        BaseTextField.setToolTipText(
              MESSAGES.getString("bonusXpGivenToAllSurviving.toolTip2"));
        BaseTextField.setName("UnitXPBVAdjustment");
        pilotPanel.add(BaseTextField);

        BaseTextField = new JTextField(5);
        pilotPanel.add(new JLabel(MESSAGES.getString("winnerBonus"), SwingConstants.TRAILING));
        BaseTextField.setToolTipText(MESSAGES.getString("bonuxXpGivenToAllSurviving.toolTip"));
        BaseTextField.setName("WinnerBonusUnitXP");
        pilotPanel.add(BaseTextField);

        BaseTextField = new JTextField(5);
        pilotPanel.add(new JLabel(MESSAGES.getString("defenderBonus"), SwingConstants.TRAILING));
        BaseTextField.setToolTipText(MESSAGES.getString("bonusXpGivenToAllSurviving.toolTip3"));
        BaseTextField.setName("DefenderBonusUnitXP");
        pilotPanel.add(BaseTextField);

        BaseTextField = new JTextField(5);
        pilotPanel.add(new JLabel(MESSAGES.getString("unitsKilledBonus"), SwingConstants.TRAILING));
        BaseTextField.setToolTipText(
              MESSAGES.getString("flatAmountOfXpGivenTo.toolTip"));
        BaseTextField.setName("KillBonusUnitXP");
        pilotPanel.add(BaseTextField);

        BaseTextField = new JTextField(5);
        pilotPanel.add(new JLabel(MESSAGES.getString("bvKilledBonus"), SwingConstants.TRAILING));
        BaseTextField.setToolTipText(
              MESSAGES.getString("killedunitsbvKillbonusxpforbvBonusXpBasedOn.toolTip"));
        BaseTextField.setName("KillBonusXPforBV");
        pilotPanel.add(BaseTextField);

        SpringLayoutHelper.setupSpringGrid(pilotPanel, 7, 2);

        pilotExpBox.add(pilotPanel);

        pilotExpPanel.add(pilotExpBox);

        /*
         * Building Panel
         *
         * Set up the Building Panel, Buildings for building raids and ops
         *
         */

        JPanel buildingsBox = new JPanel();
        buildingsBox.setLayout(new BoxLayout(buildingsBox, BoxLayout.X_AXIS));

        JPanel constructionPanel = new JPanel(new SpringLayout());

        masterBox = new JPanel();
        masterBox.setLayout(new BoxLayout(masterBox, BoxLayout.Y_AXIS));

        attackerBox = new JPanel();
        attackerBox.setLayout(new BoxLayout(attackerBox, BoxLayout.Y_AXIS));

        defenderBox = new JPanel();
        defenderBox.setLayout(new BoxLayout(defenderBox, BoxLayout.Y_AXIS));
        defenderBox.setPreferredSize(new Dimension(210, 178));
        defenderBox.setMaximumSize(new Dimension(210, 178));
        defenderBox.setMinimumSize(new Dimension(210, 178));

        attackerPanel = new JPanel(new SpringLayout());

        defenderPanel = new JPanel(new SpringLayout());

        BaseTextField = new JTextField(5);
        constructionPanel.add(new JLabel(MESSAGES.getString("totalBuildings"), SwingConstants.TRAILING));
        BaseTextField.setToolTipText(MESSAGES.getString("totalNumberOfBuildingsToPlace.toolTip"));
        BaseTextField.setName("TotalBuildings");
        constructionPanel.add(BaseTextField);

        BaseTextField = new JTextField(5);
        constructionPanel.add(new JLabel(MESSAGES.getString("minBuildings"), SwingConstants.TRAILING));
        BaseTextField.setToolTipText(
              MESSAGES.getString("minimumNumberOfBuildingsTheAttack.toolTip"));
        BaseTextField.setName("MinBuildingsForOp");
        constructionPanel.add(BaseTextField);

        BaseTextField = new JTextField(5);
        constructionPanel.add(new JLabel(MESSAGES.getString("minFloors"), SwingConstants.TRAILING));
        BaseTextField.setToolTipText(MESSAGES.getString("minimumNumberOfFloorsInEach.toolTip"));
        BaseTextField.setName("MinFloors");
        constructionPanel.add(BaseTextField);

        BaseTextField = new JTextField(5);
        constructionPanel.add(new JLabel(MESSAGES.getString("maxFloors"), SwingConstants.TRAILING));
        BaseTextField.setToolTipText(MESSAGES.getString("maximumNumberOfFloorsInEach.toolTip"));
        BaseTextField.setName("MaxFloors");
        constructionPanel.add(BaseTextField);

        BaseTextField = new JTextField(5);
        constructionPanel.add(new JLabel(MESSAGES.getString("minCf"), SwingConstants.TRAILING));
        BaseTextField.setToolTipText(
              MESSAGES.getString("minimumConstructionFactorEachBuildingCan.toolTip"));
        BaseTextField.setName("MinCF");
        constructionPanel.add(BaseTextField);

        BaseTextField = new JTextField(5);
        constructionPanel.add(new JLabel(MESSAGES.getString("maxCf"), SwingConstants.TRAILING));
        BaseTextField.setToolTipText(
              MESSAGES.getString("maximumConstructionFactorEachBuildingCan.toolTip"));
        BaseTextField.setName("MaxCF");
        constructionPanel.add(BaseTextField);

        BaseTextField = new JTextField(5);
        constructionPanel.add(new JLabel(MESSAGES.getString("buildingType"), SwingConstants.TRAILING));
        BaseTextField.setToolTipText(MESSAGES.getString("1Light2Medium3Heavy.toolTip"));
        BaseTextField.setName("BuildingType");
        constructionPanel.add(BaseTextField);

        BaseCheckBox = new JCheckBox(MESSAGES.getString("buildingsStartOnMapEdge"));
        BaseCheckBox.setToolTipText(
              MESSAGES.getString("defaultsToTrueIfSelectedA.toolTip"));
        BaseCheckBox.setName("BuildingsStartOnMapEdge");
        constructionPanel.add(BaseCheckBox);

        SpringLayoutHelper.setupSpringGrid(constructionPanel, 4);

        BaseTextField = new JTextField(5);
        attackerPanel.add(new JLabel(MESSAGES.getString("minBuildingsIfAttackerWins"), SwingConstants.TRAILING));
        BaseTextField.setToolTipText(
              MESSAGES.getString("ifTheAttackerWinsTheOps.toolTip"));
        BaseTextField.setName("AttackerMinBuildingsIfAttackerWins");
        attackerPanel.add(BaseTextField);

        BaseTextField = new JTextField(5);
        attackerPanel.add(new JLabel(MESSAGES.getString("delayPerBuilding"), SwingConstants.TRAILING));
        BaseTextField.setToolTipText(
              MESSAGES.getString("numberOfDelayTicksSetTo.toolTip"));
        BaseTextField.setName("DelayPerBuilding");
        attackerPanel.add(BaseTextField);

        BaseTextField = new JTextField(5);
        attackerPanel.add(new JLabel(MESSAGES.getString("moneyPerBuilding"), SwingConstants.TRAILING));
        BaseTextField.setToolTipText(
              MESSAGES.getString("amountOfMoneyTheAttackerGets.toolTip"));
        BaseTextField.setName("AttackerMoneyPerBuilding");
        attackerPanel.add(BaseTextField);

        BaseTextField = new JTextField(5);
        attackerPanel.add(new JLabel(MESSAGES.getString("expPerBuilding"), SwingConstants.TRAILING));
        BaseTextField.setToolTipText(
              MESSAGES.getString("amountOfExpTheAttackerGets.toolTip"));
        BaseTextField.setName("AttackerExpPerBuilding");
        attackerPanel.add(BaseTextField);

        BaseTextField = new JTextField(5);
        attackerPanel.add(new JLabel(MESSAGES.getString("fluPerBuilding"), SwingConstants.TRAILING));
        BaseTextField.setToolTipText(
              MESSAGES.getString("amountOfFluTheAttackerGets.toolTip"));
        BaseTextField.setName("AttackerFluPerBuilding");
        attackerPanel.add(BaseTextField);

        BaseTextField = new JTextField(5);
        attackerPanel.add(new JLabel(MESSAGES.getString("rpPerBuilding"), SwingConstants.TRAILING));
        BaseTextField.setToolTipText(
              MESSAGES.getString("amountOfRpTheAttackerGets.toolTip"));
        BaseTextField.setName("AttackerRPPerBuilding");
        attackerPanel.add(BaseTextField);

        SpringLayoutHelper.setupSpringGrid(attackerPanel, 6, 2);

        defenderPanel.add(new JLabel("  ", SwingConstants.TRAILING));
        defenderPanel.add(new JLabel("  ", SwingConstants.TRAILING));

        defenderPanel.add(new JLabel("  ", SwingConstants.TRAILING));
        defenderPanel.add(new JLabel("  ", SwingConstants.TRAILING));

        BaseTextField = new JTextField(5);
        defenderPanel.add(new JLabel(MESSAGES.getString("moneyPerBuilding"), SwingConstants.TRAILING));
        BaseTextField.setToolTipText(MESSAGES.getString("amountOfMoneyTheDefenderGets.toolTip"));
        BaseTextField.setName("DefenderMoneyPerBuilding");
        defenderPanel.add(BaseTextField);

        BaseTextField = new JTextField(5);
        defenderPanel.add(new JLabel(MESSAGES.getString("expPerBuilding"), SwingConstants.TRAILING));
        BaseTextField.setToolTipText(MESSAGES.getString("amountOfExpTheDefenderGets.toolTip"));
        BaseTextField.setName("DefenderExpPerBuilding");
        defenderPanel.add(BaseTextField);

        BaseTextField = new JTextField(5);
        defenderPanel.add(new JLabel(MESSAGES.getString("fluPerBuilding"), SwingConstants.TRAILING));
        BaseTextField.setToolTipText(MESSAGES.getString("amountOfFluTheDefenderGets.toolTip"));
        BaseTextField.setName("DefenderFluPerBuilding");
        defenderPanel.add(BaseTextField);

        BaseTextField = new JTextField(5);
        defenderPanel.add(new JLabel(MESSAGES.getString("rpPerBuilding"), SwingConstants.TRAILING));
        BaseTextField.setToolTipText(MESSAGES.getString("amountOfRpTheDefenderGets.toolTip"));
        BaseTextField.setName("DefenderRPPerBuilding");
        defenderPanel.add(BaseTextField);

        SpringLayoutHelper.setupSpringGrid(defenderPanel, 6, 2);

        attackerBox.add(new JLabel(MESSAGES.getString("attacker")));
        attackerBox.add(attackerPanel);

        attackerBox.setBorder(ClientTheme.createLineBorder());

        defenderBox.add(new JLabel(MESSAGES.getString("defender")));
        defenderBox.add(defenderPanel);

        defenderBox.setBorder(ClientTheme.createLineBorder());

        buildingsBox.add(attackerBox);
        buildingsBox.add(defenderBox);

        masterBox.add(constructionPanel);
        masterBox.add(buildingsBox);

        /*
         * City Panel
         *
         * Set up the City Panel,City Generator Configs.
         *
         */

        JPanel checkBoxBox = new JPanel(new SpringLayout());

        JPanel cityParamsPanel = new JPanel(new SpringLayout());

        BaseCheckBox = new JCheckBox(MESSAGES.getString("useCityGeneratorForThisOp"));
        BaseCheckBox.setToolTipText(
              MESSAGES.getString("checkIfYouWantMmTo.toolTip"));
        BaseCheckBox.setName("RCGUseCityGenerator");
        checkBoxBox.add(BaseCheckBox);

        SpringLayoutHelper.setupSpringGrid(checkBoxBox, 1);

        BaseTextField = new JTextField(5);
        cityParamsPanel.add(new JLabel(MESSAGES.getString("cityType"), SwingConstants.TRAILING));
        BaseTextField.setToolTipText(MESSAGES.getString("setACityTypeGridMetro.toolTip"));
        BaseTextField.setName("RCGCityType");
        cityParamsPanel.add(BaseTextField);

        BaseTextField = new JTextField(5);
        cityParamsPanel.add(new JLabel(MESSAGES.getString("cityBlocks"), SwingConstants.TRAILING));
        BaseTextField.setToolTipText(MESSAGES.getString("numberOfCityBlocksForThis.toolTip"));
        BaseTextField.setName("RCGCityBlocks");
        cityParamsPanel.add(BaseTextField);

        BaseTextField = new JTextField(5);
        cityParamsPanel.add(new JLabel(MESSAGES.getString("minCf"), SwingConstants.TRAILING));
        BaseTextField.setToolTipText(
              MESSAGES.getString("minimumConstructionFactorEachBuildingCan.toolTip"));
        BaseTextField.setName("RCGMinCF");
        cityParamsPanel.add(BaseTextField);

        BaseTextField = new JTextField(5);
        cityParamsPanel.add(new JLabel(MESSAGES.getString("maxCf"), SwingConstants.TRAILING));
        BaseTextField.setToolTipText(
              MESSAGES.getString("maximumConstructionFactorEachBuildingCan.toolTip"));
        BaseTextField.setName("RCGMaxCF");
        cityParamsPanel.add(BaseTextField);

        BaseTextField = new JTextField(5);
        cityParamsPanel.add(new JLabel(MESSAGES.getString("minFloors"), SwingConstants.TRAILING));
        BaseTextField.setToolTipText(MESSAGES.getString("minimumNumberOfFloorsInEach.toolTip"));
        BaseTextField.setName("RCGMinFloors");
        cityParamsPanel.add(BaseTextField);

        BaseTextField = new JTextField(5);
        cityParamsPanel.add(new JLabel(MESSAGES.getString("maxFloors"), SwingConstants.TRAILING));
        BaseTextField.setToolTipText(MESSAGES.getString("maximumNumberOfFloorsInEach.toolTip"));
        BaseTextField.setName("RCGMaxFloors");
        cityParamsPanel.add(BaseTextField);

        BaseTextField = new JTextField(5);
        cityParamsPanel.add(new JLabel(MESSAGES.getString("cityDensity"), SwingConstants.TRAILING));
        BaseTextField.setToolTipText(
              MESSAGES.getString("1100ThisIsTheChance.toolTip"));
        BaseTextField.setName("RCGCityDensity");
        cityParamsPanel.add(BaseTextField);

        SpringLayoutHelper.setupSpringGrid(cityParamsPanel, 4);

        masterBox.add(checkBoxBox);
        masterBox.add(cityParamsPanel);

        buildingsPanel.add(masterBox);

        /*
         * Victory Conditions Panel
         *
         * Set up the Victory Conditions that will be sent to MegaMek
         *
         */

        JPanel victoryParamsPanel = new JPanel(new SpringLayout());
        checkBoxBox = new JPanel(new SpringLayout());

        masterBox = new JPanel();
        masterBox.setLayout(new BoxLayout(masterBox, BoxLayout.Y_AXIS));

        BaseCheckBox = new JCheckBox(MESSAGES.getString("useDestroyEnemyBv"));
        BaseCheckBox.setToolTipText(MESSAGES.getString("ifThisIsTurnedOnDestroyenemybv.toolTip"));
        BaseCheckBox.setName("UseDestroyEnemyBV");
        checkBoxBox.add(BaseCheckBox);

        BaseCheckBox = new JCheckBox(MESSAGES.getString("useBvRatioPercent"));
        BaseCheckBox.setToolTipText(MESSAGES.getString("ifThisIsTurnedOnUsebvratiopercent.toolTip"));
        BaseCheckBox.setName("UseBVRatioPercent");
        checkBoxBox.add(BaseCheckBox);

        BaseCheckBox = new JCheckBox(MESSAGES.getString("useGameTurnLimit"));
        BaseCheckBox.setToolTipText(MESSAGES.getString("ifThisIsTurnedOnUsegameturnlimit.toolTip"));
        BaseCheckBox.setName("UseGameTurnLimit");
        checkBoxBox.add(BaseCheckBox);

        BaseCheckBox = new JCheckBox(MESSAGES.getString("useKillCount"));
        BaseCheckBox.setToolTipText(MESSAGES.getString("ifThisIsTurnedOnUsekillcount.toolTip"));
        BaseCheckBox.setName("UseKillCount");
        checkBoxBox.add(BaseCheckBox);


        BaseCheckBox = new JCheckBox(MESSAGES.getString("useUnitCommanders"));
        BaseCheckBox.setToolTipText(MESSAGES.getString("ifThisIsTurnedOnUseunitcommanders.toolTip"));
        BaseCheckBox.setName("UseUnitCommander");
        checkBoxBox.add(BaseCheckBox);

        BaseTextField = new JTextField(5);
        victoryParamsPanel.add(new JLabel(MESSAGES.getString("victoryConditions"), SwingConstants.TRAILING));
        BaseTextField.setToolTipText(
              MESSAGES.getString("theNumberOfVictoryConditionsThat.toolTip"));
        BaseTextField.setName("NumberOfVictoryConditions");
        victoryParamsPanel.add(BaseTextField);

        BaseTextField = new JTextField(5);
        victoryParamsPanel.add(new JLabel(MESSAGES.getString("destroyEnemyBv"), SwingConstants.TRAILING));
        BaseTextField.setToolTipText(
              MESSAGES.getString("destroyDamageACertainPercentageOf.toolTip"));
        BaseTextField.setName("DestroyEnemyBV");
        victoryParamsPanel.add(BaseTextField);

        BaseTextField = new JTextField(5);
        victoryParamsPanel.add(new JLabel(MESSAGES.getString("bvRatioPercent"), SwingConstants.TRAILING));
        BaseTextField.setToolTipText(
              MESSAGES.getString("friendlyForcesOutnumberEnemyForcesBy.toolTip"));
        BaseTextField.setName("BVRatioPercent");
        victoryParamsPanel.add(BaseTextField);

        BaseTextField = new JTextField(5);
        victoryParamsPanel.add(new JLabel(MESSAGES.getString("gameTurnLimit"), SwingConstants.TRAILING));
        BaseTextField.setToolTipText(MESSAGES.getString("limitOfGameTurns.toolTip"));
        BaseTextField.setName("GameTurnLimit");
        victoryParamsPanel.add(BaseTextField);

        BaseTextField = new JTextField(5);
        victoryParamsPanel.add(new JLabel(MESSAGES.getString("gameKillCount"), SwingConstants.TRAILING));
        BaseTextField.setToolTipText(MESSAGES.getString("numberOfKillsNeededToAchieve.toolTip"));
        BaseTextField.setName("KillCount");
        victoryParamsPanel.add(BaseTextField);

        BaseTextField = new JTextField(5);
        victoryParamsPanel.add(new JLabel(MESSAGES.getString("minimumCommanders"), SwingConstants.TRAILING));
        BaseTextField.setToolTipText(
              MESSAGES.getString("minimumNumberOfUnitCommandersThis.toolTip"));
        BaseTextField.setName("MinimumUnitCommanders");
        victoryParamsPanel.add(BaseTextField);

        BaseTextField = new JTextField(5);
        victoryParamsPanel.add(new JLabel(MESSAGES.getString("maximumCommanders"), SwingConstants.TRAILING));
        BaseTextField.setToolTipText(
              MESSAGES.getString("maximumNumberOfUnitCommandersThis.toolTip"));
        BaseTextField.setName("MaximumUnitCommanders");
        victoryParamsPanel.add(BaseTextField);

        SpringLayoutHelper.setupSpringGrid(checkBoxBox, 3);
        SpringLayoutHelper.setupSpringGrid(victoryParamsPanel, 2);

        masterBox.add(checkBoxBox);
        masterBox.add(victoryParamsPanel);
        masterBox.add(new BotOptionsPanel());

        victoryPanel.add(masterBox);

        /*
         * Team Panel
         *
         * Set up the Team settings that will be sent to MegaMek
         *
         */

        JPanel teamParamsPanel = new JPanel(new SpringLayout());
        checkBoxBox = new JPanel(new SpringLayout());

        masterBox = new JPanel();
        masterBox.setLayout(new BoxLayout(masterBox, BoxLayout.Y_AXIS));

        BaseCheckBox = new JCheckBox(MESSAGES.getString("freeForAllOp"));
        BaseCheckBox.setToolTipText(
              MESSAGES.getString("ifCheckedThisOpBecomeA.toolTip"));
        BaseCheckBox.setName("FreeForAllOperation");
        checkBoxBox.add(BaseCheckBox);

        BaseCheckBox = new JCheckBox(MESSAGES.getString("teamOperation"));
        BaseCheckBox.setToolTipText(MESSAGES.getString("ifCheckedThisOperationIsSet.toolTip"));
        BaseCheckBox.setName("TeamOperation");
        checkBoxBox.add(BaseCheckBox);

        BaseCheckBox = new JCheckBox(MESSAGES.getString("randomTeams"));
        BaseCheckBox.setToolTipText(MESSAGES.getString("ifCheckedPlayersAreRandomlyPlaced.toolTip"));
        BaseCheckBox.setName("RandomTeamDetermination");
        checkBoxBox.add(BaseCheckBox);

        BaseCheckBox = new JCheckBox(MESSAGES.getString("sameFactions"));
        BaseCheckBox.setToolTipText(MESSAGES.getString("ifCheckedPlayersAreDividedUp.toolTip"));
        BaseCheckBox.setName("TeamsMustBeSameFaction");
        checkBoxBox.add(BaseCheckBox);

        SpringLayoutHelper.setupSpringGrid(checkBoxBox, 3);

        BaseTextField = new JTextField(5);
        teamParamsPanel.add(new JLabel(MESSAGES.getString("minNumberOfPlayers"), SwingConstants.TRAILING));
        BaseTextField.setToolTipText(MESSAGES.getString("minimumNumberOfPlayersNeededFor.toolTip"));
        BaseTextField.setName("MinNumberOfPlayers");
        teamParamsPanel.add(BaseTextField);

        BaseTextField = new JTextField(5);
        teamParamsPanel.add(new JLabel(MESSAGES.getString("teamSize"), SwingConstants.TRAILING));
        BaseTextField.setToolTipText(MESSAGES.getString("maximumNumberOfPlayersPerTeam.toolTip"));
        BaseTextField.setName("TeamSize");
        teamParamsPanel.add(BaseTextField);

        BaseTextField = new JTextField(5);
        teamParamsPanel.add(new JLabel(MESSAGES.getString("teamNumbers"), SwingConstants.TRAILING));
        BaseTextField.setToolTipText(MESSAGES.getString("maximumNumberTeams.toolTip"));
        BaseTextField.setName("NumberOfTeams");
        teamParamsPanel.add(BaseTextField);

        SpringLayoutHelper.setupSpringGrid(teamParamsPanel, 4);

        masterBox.add(checkBoxBox);
        masterBox.add(teamParamsPanel);
        teamPanel.add(masterBox);

        /*
         * Deployment Panel
         *
         * Set up the Deployment settings that will be sent to MegaMek
         *
         */

        JPanel deploymentParamsPanel = new JPanel(new SpringLayout());
        JPanel deploymentParamsPanel2 = new JPanel(new SpringLayout());
        checkBoxBox = new JPanel(new SpringLayout());

        masterBox = new JPanel();
        masterBox.setLayout(new BoxLayout(masterBox, BoxLayout.Y_AXIS));
        JPanel deploymentBox = new JPanel();
        deploymentBox.setLayout(new BoxLayout(deploymentBox, BoxLayout.X_AXIS));

        BaseCheckBox = new JCheckBox(MESSAGES.getString("randomDeployment"));
        BaseCheckBox.setToolTipText(
              MESSAGES.getString("ifCheckedTheOperationPicksWhat.toolTip"));
        BaseCheckBox.setName("RandomDeployment");
        checkBoxBox.add(BaseCheckBox);

        SpringLayoutHelper.setupSpringGrid(checkBoxBox, 3);

        BaseTextField = new JTextField(5);
        deploymentParamsPanel.add(new JLabel(MESSAGES.getString("northwest"), SwingConstants.TRAILING));
        BaseTextField.setToolTipText(MESSAGES.getString("chancesForTheAttackerToDeploy.toolTip"));
        BaseTextField.setName("DeployNorthwest");
        deploymentParamsPanel.add(BaseTextField);

        BaseTextField = new JTextField(5);
        deploymentParamsPanel.add(new JLabel(MESSAGES.getString("north"), SwingConstants.TRAILING));
        BaseTextField.setToolTipText(MESSAGES.getString("chancesForTheAttackerToDeploy.toolTip2"));
        BaseTextField.setName("DeployNorth");
        deploymentParamsPanel.add(BaseTextField);

        BaseTextField = new JTextField(5);
        deploymentParamsPanel.add(new JLabel(MESSAGES.getString("northeast"), SwingConstants.TRAILING));
        BaseTextField.setToolTipText(MESSAGES.getString("chancesForTheAttackerToDeploy.toolTip3"));
        BaseTextField.setName("DeployNortheast");
        deploymentParamsPanel.add(BaseTextField);

        BaseTextField = new JTextField(5);
        deploymentParamsPanel.add(new JLabel(MESSAGES.getString("east"), SwingConstants.TRAILING));
        BaseTextField.setToolTipText(MESSAGES.getString("chancesForTheAttackerToDeploy.toolTip4"));
        BaseTextField.setName("DeployEast");
        deploymentParamsPanel.add(BaseTextField);

        BaseTextField = new JTextField(5);
        deploymentParamsPanel.add(new JLabel(MESSAGES.getString("southeast"), SwingConstants.TRAILING));
        BaseTextField.setToolTipText(MESSAGES.getString("chancesForTheAttackerToDeploy.toolTip5"));
        BaseTextField.setName("DeploySoutheast");
        deploymentParamsPanel.add(BaseTextField);

        BaseTextField = new JTextField(5);
        deploymentParamsPanel.add(new JLabel(MESSAGES.getString("south"), SwingConstants.TRAILING));
        BaseTextField.setToolTipText(MESSAGES.getString("chancesForTheAttackerToDeploy.toolTip6"));
        BaseTextField.setName("DeploySouth");
        deploymentParamsPanel.add(BaseTextField);

        BaseTextField = new JTextField(5);
        deploymentParamsPanel.add(new JLabel(MESSAGES.getString("southwest"), SwingConstants.TRAILING));
        BaseTextField.setToolTipText(MESSAGES.getString("chancesForTheAttackerToDeploy.toolTip7"));
        BaseTextField.setName("DeploySouthwest");
        deploymentParamsPanel.add(BaseTextField);

        BaseTextField = new JTextField(5);
        deploymentParamsPanel.add(new JLabel(MESSAGES.getString("west"), SwingConstants.TRAILING));
        BaseTextField.setToolTipText(MESSAGES.getString("chancesForTheAttackerToDeploy.toolTip8"));
        BaseTextField.setName("DeployWest");
        deploymentParamsPanel.add(BaseTextField);

        BaseTextField = new JTextField(5);
        deploymentParamsPanel.add(new JLabel(MESSAGES.getString("edge"), SwingConstants.TRAILING));
        BaseTextField.setToolTipText(MESSAGES.getString("chancesForTheAttackerToDeploy.toolTip9"));
        BaseTextField.setName("DeployEdge");
        deploymentParamsPanel.add(BaseTextField);

        SpringLayoutHelper.setupSpringGrid(deploymentParamsPanel, 2);

        BaseTextField = new JTextField(5);
        deploymentParamsPanel2.add(new JLabel(MESSAGES.getString("northwestDeep"), SwingConstants.TRAILING));
        BaseTextField.setToolTipText(MESSAGES.getString("chancesForTheAttackerToDeploy.toolTip10"));
        BaseTextField.setName("DeployNorthwestdeep");
        deploymentParamsPanel2.add(BaseTextField);

        BaseTextField = new JTextField(5);
        deploymentParamsPanel2.add(new JLabel(MESSAGES.getString("northDeep"), SwingConstants.TRAILING));
        BaseTextField.setToolTipText(MESSAGES.getString("chancesForTheAttackerToDeploy.toolTip11"));
        BaseTextField.setName("DeployNorthdeep");
        deploymentParamsPanel2.add(BaseTextField);

        BaseTextField = new JTextField(5);
        deploymentParamsPanel2.add(new JLabel(MESSAGES.getString("northeastDeep"), SwingConstants.TRAILING));
        BaseTextField.setToolTipText(MESSAGES.getString("chancesForTheAttackerToDeploy.toolTip12"));
        BaseTextField.setName("DeployNortheastdeep");
        deploymentParamsPanel2.add(BaseTextField);

        BaseTextField = new JTextField(5);
        deploymentParamsPanel2.add(new JLabel(MESSAGES.getString("eastDeep"), SwingConstants.TRAILING));
        BaseTextField.setToolTipText(MESSAGES.getString("chancesForTheAttackerToDeploy.toolTip13"));
        BaseTextField.setName("DeployEastdeep");
        deploymentParamsPanel2.add(BaseTextField);

        BaseTextField = new JTextField(5);
        deploymentParamsPanel2.add(new JLabel(MESSAGES.getString("southeastDeep"), SwingConstants.TRAILING));
        BaseTextField.setToolTipText(MESSAGES.getString("chancesForTheAttackerToDeploy.toolTip14"));
        BaseTextField.setName("DeploySoutheastdeep");
        deploymentParamsPanel2.add(BaseTextField);

        BaseTextField = new JTextField(5);
        deploymentParamsPanel2.add(new JLabel(MESSAGES.getString("southDeep"), SwingConstants.TRAILING));
        BaseTextField.setToolTipText(MESSAGES.getString("chancesForTheAttackerToDeploy.toolTip15"));
        BaseTextField.setName("DeploySouthdeep");
        deploymentParamsPanel2.add(BaseTextField);

        BaseTextField = new JTextField(5);
        deploymentParamsPanel2.add(new JLabel(MESSAGES.getString("southwestDeep"), SwingConstants.TRAILING));
        BaseTextField.setToolTipText(MESSAGES.getString("chancesForTheAttackerToDeploy.toolTip16"));
        BaseTextField.setName("DeploySouthwestdeep");
        deploymentParamsPanel2.add(BaseTextField);

        BaseTextField = new JTextField(5);
        deploymentParamsPanel2.add(new JLabel(MESSAGES.getString("westDeep"), SwingConstants.TRAILING));
        BaseTextField.setToolTipText(MESSAGES.getString("chancesForTheAttackerToDeploy.toolTip17"));
        BaseTextField.setName("DeployWestdeep");
        deploymentParamsPanel2.add(BaseTextField);

        BaseTextField = new JTextField(5);
        deploymentParamsPanel2.add(new JLabel(MESSAGES.getString("center"), SwingConstants.TRAILING));
        BaseTextField.setToolTipText(MESSAGES.getString("chancesForTheAttackerToDeploy.toolTip18"));
        BaseTextField.setName("DeployCenter");
        deploymentParamsPanel2.add(BaseTextField);

        SpringLayoutHelper.setupSpringGrid(deploymentParamsPanel2, 2);

        deploymentBox.add(deploymentParamsPanel);
        deploymentBox.add(deploymentParamsPanel2);
        masterBox.add(checkBoxBox);
        masterBox.add(deploymentBox);

        /*
         * Map Settings Panel
         *
         * Set up the map settings that will be sent to MegaMek
         *
         */

        JPanel mapParamsPanel = new JPanel(new SpringLayout());
        JPanel mapParamsPanel2 = new JPanel(new SpringLayout());
        checkBoxBox = new JPanel(new SpringLayout());

        BaseCheckBox = new JCheckBox(MESSAGES.getString("useOperationMap"));
        BaseCheckBox.setToolTipText(MESSAGES.getString("UseOperationMap.toolTipText"));
        BaseCheckBox.setName("UseOperationMap");
        checkBoxBox.add(BaseCheckBox);

        SpringLayoutHelper.setupSpringGrid(checkBoxBox, 1);

        BaseTextField = new JTextField(5);
        mapParamsPanel.add(new JLabel(MESSAGES.getString("mapName"), SwingConstants.TRAILING));
        BaseTextField.setToolTipText(MESSAGES.getString("MapName.toolTipText"));
        BaseTextField.setName("MapName");
        // All text fields get the same small size when an operation is loaded, but the names of boards are long
        JPanel mapNameHolder = new JPanel(new BorderLayout());
        mapNameHolder.setPreferredSize(new Dimension(MAP_NAME_WIDTH, BaseTextField.getPreferredSize().height));
        mapNameHolder.add(BaseTextField);
        mapParamsPanel.add(mapNameHolder);
        mapParamsPanel.add(new OperationMapButton(mwclient, BaseCheckBox, BaseTextField));

        SpringLayoutHelper.setupSpringGrid(mapParamsPanel, 3);

        BaseTextField = new JTextField(5);
        mapParamsPanel2.add(new JLabel(MESSAGES.getString("boardSizeX"), SwingConstants.TRAILING));
        BaseTextField.setToolTipText(MESSAGES.getString("BoardSizeX.toolTipText"));
        BaseTextField.setName("BoardSizeX");
        mapParamsPanel2.add(BaseTextField);

        BaseTextField = new JTextField(5);
        mapParamsPanel2.add(new JLabel(MESSAGES.getString("boardSizeY"), SwingConstants.TRAILING));
        BaseTextField.setToolTipText(MESSAGES.getString("BoardSizeY.toolTipText"));
        BaseTextField.setName("BoardSizeY");
        mapParamsPanel2.add(BaseTextField);

        BaseTextField = new JTextField(5);
        mapParamsPanel2.add(new JLabel(MESSAGES.getString("mapSizeX"), SwingConstants.TRAILING));
        BaseTextField.setToolTipText(MESSAGES.getString("MapSizeX.toolTipText"));
        BaseTextField.setName("MapSizeX");
        mapParamsPanel2.add(BaseTextField);

        BaseTextField = new JTextField(5);
        mapParamsPanel2.add(new JLabel(MESSAGES.getString("mapSizeY"), SwingConstants.TRAILING));
        BaseTextField.setToolTipText(MESSAGES.getString("MapSizeY.toolTipText"));
        BaseTextField.setName("MapSizeY");
        mapParamsPanel2.add(BaseTextField);

        String[] mediumNames = { "Ground", "Atmosphere", "Space" };
        BaseComboBox = new JComboBox<>(mediumNames);
        mapParamsPanel2.add(new JLabel(MESSAGES.getString("mapMedium"), SwingConstants.TRAILING));
        BaseComboBox.setToolTipText(MESSAGES.getString("groundSpaceAtmosphere.toolTip"));
        BaseComboBox.setName("MapMedium");
        mapParamsPanel2.add(BaseComboBox);

        SpringLayoutHelper.setupSpringGrid(mapParamsPanel2, 4);

        masterBox.add(checkBoxBox);
        masterBox.add(mapParamsPanel);
        masterBox.add(mapParamsPanel2);
        masterBox.add(new DeploymentOptionsPanel());
        deploymentPanel.add(masterBox);

        /*
         * Set up Player Flag panel
         */
        // We're going to use 4 JTables for this

        JPanel afPanel = new JPanel(new VerticalLayout());
        JPanel dfPanel = new JPanel(new VerticalLayout());
        JPanel wfPanel = new JPanel(new VerticalLayout());
        JPanel lfPanel = new JPanel(new VerticalLayout());

        afTable = new FlagTable(this, FlagSet.FLAG_TYPE_PLAYER);
        afTable.setName("AttackerFlags");
        dfTable = new FlagTable(this, FlagSet.FLAG_TYPE_PLAYER);
        dfTable.setName("DefenderFlags");
        wfTable = new FlagTable(this, FlagSet.FLAG_TYPE_RESULTS);
        wfTable.setName("WinnerFlags");
        lfTable = new FlagTable(this, FlagSet.FLAG_TYPE_RESULTS);
        lfTable.setName("LoserFlags");

        afPanel.add(new JLabel(MESSAGES.getString("requiredAttackerFlags")));
        afPanel.add(afTable.getTableHeader());
        afPanel.add(afTable);
        dfPanel.add(new JLabel(MESSAGES.getString("requiredDefenderFlags")));
        dfPanel.add(dfTable.getTableHeader());
        dfPanel.add(dfTable);
        wfPanel.add(new JLabel(MESSAGES.getString("winnerFlagsToSet")));
        wfPanel.add(wfTable.getTableHeader());
        wfPanel.add(wfTable);
        lfPanel.add(new JLabel(MESSAGES.getString("loserFlagsToSet")));
        lfPanel.add(lfTable.getTableHeader());
        lfPanel.add(lfTable);

        JPanel mainFlagPanel = new JPanel();

        //mainFlagPanel.setLayout(new VerticalLayout());
        mainFlagPanel.setLayout(new GridLayout(2, 2, 10, 10));

        //mainFlagPanel.setBorder(BorderFactory.createBevelBorder(BevelBorder.RAISED));
        mainFlagPanel.add(afPanel);
        mainFlagPanel.add(dfPanel);
        mainFlagPanel.add(wfPanel);
        mainFlagPanel.add(lfPanel);

        flagsPanel.add(mainFlagPanel);

        // Unit Ratios Tab
        unitRatiosPanel.setLayout(new VerticalLayout());
        JPanel aeroRatioPanel = new JPanel();
        JPanel supportRatioPanel = new JPanel();
        JPanel attackerRatioPanel = new JPanel();
        JPanel defenderRatioPanel = new JPanel();

        BaseCheckBox = new JCheckBox(MESSAGES.getString("countSupportAero"));
        BaseCheckBox.setName("CountSupportUnitsInAeroRatio");
        BaseCheckBox.setToolTipText(
              MESSAGES.getString("ifCheckedSupportAeroWillCount.toolTip"));
        supportRatioPanel.add(BaseCheckBox);

        attackerRatioPanel.setLayout(new VerticalLayout());
        attackerRatioPanel.setBorder(BorderFactory.createTitledBorder(BorderFactory.createEtchedBorder(), "Attacker"));
        BaseCheckBox = new JCheckBox(MESSAGES.getString("enforceAttackerRatio"));
        BaseCheckBox.setName("EnforceAttackerAeroRatio");
        BaseCheckBox.setToolTipText(MESSAGES.getString("ifCheckedRatiosWillBeEnforced.toolTip"));
        attackerRatioPanel.add(BaseCheckBox);
        BaseTextField = new JTextField(5);
        BaseTextField.setName("MaxAttackerAeroPercent");
        JPanel maxPanel = new JPanel();
        maxPanel.add(new JLabel(MESSAGES.getString("maxAeroPercent")));
        maxPanel.add(BaseTextField);
        attackerRatioPanel.add(maxPanel);
        BaseTextField = new JTextField(5);
        BaseTextField.setName("MinAttackerAeroPercent");
        JPanel minPanel = new JPanel();
        minPanel.add(new JLabel(MESSAGES.getString("minAeroPercent")));
        minPanel.add(BaseTextField);
        attackerRatioPanel.add(minPanel);

        defenderRatioPanel.setLayout(new VerticalLayout());
        defenderRatioPanel.setBorder(BorderFactory.createTitledBorder(BorderFactory.createEtchedBorder(), "Defender"));
        BaseCheckBox = new JCheckBox(MESSAGES.getString("enforceDefenderRatio"));
        BaseCheckBox.setName("EnforceDefenderAeroRatio");
        BaseCheckBox.setToolTipText(MESSAGES.getString("ifCheckedRatiosWillBeEnforced.toolTip2"));
        defenderRatioPanel.add(BaseCheckBox);
        BaseTextField = new JTextField(5);
        BaseTextField.setName("MaxDefenderAeroPercent");
        maxPanel = new JPanel();
        maxPanel.add(new JLabel(MESSAGES.getString("maxAeroPercent")));
        maxPanel.add(BaseTextField);
        defenderRatioPanel.add(maxPanel);
        BaseTextField = new JTextField(5);
        BaseTextField.setName("MinDefenderAeroPercent");
        minPanel = new JPanel();
        minPanel.add(new JLabel(MESSAGES.getString("minAeroPercent")));
        minPanel.add(BaseTextField);
        defenderRatioPanel.add(minPanel);


        aeroRatioPanel.add(supportRatioPanel);
        aeroRatioPanel.add(attackerRatioPanel);
        aeroRatioPanel.add(defenderRatioPanel);

        aeroRatioPanel.setBorder(BorderFactory.createTitledBorder(BorderFactory.createEtchedBorder(), "Aero Ratios"));

        unitRatiosPanel.add(aeroRatioPanel);

        ConfigPane.addTab(MESSAGES.getString("buildings"), null, buildingsPanel, MESSAGES.getString("setUpBuildingsForOperations"));
        ConfigPane.addTab(MESSAGES.getString("chickenLeech"),
              null,
              chickenLeechPanel,
              MESSAGES.getString("setUpWhatHappensToThose"));
        ConfigPane.addTab(MESSAGES.getString("deployment"), null, deploymentPanel, MESSAGES.getString("setArmyDeploymentChances"));
        ConfigPane.addTab(MESSAGES.getString("factionLimits"), null, factionPanel, MESSAGES.getString("excludeFactionsFromUsingOrDefending"));
        ConfigPane.addTab(MESSAGES.getString("metaAwards"),
              null,
              metaSetupPanel,
              MESSAGES.getString("setWhatYourFactionGetsFor"));
        ConfigPane.addTab(MESSAGES.getString("newbieOps"), null, newbieOpsPanel, MESSAGES.getString("howToTreatTheNewPlayer"));
        ConfigPane.addTab(MESSAGES.getString("operationCosts"), null, costsPanel, MESSAGES.getString("costToAttackOrDefendAn"));
        ConfigPane.addTab(MESSAGES.getString("operationResults"), null, opResultsPanel, MESSAGES.getString("whoGetsPayedWhatAndHow"));
        ConfigPane.addTab(MESSAGES.getString("playerProperties"),
              null,
              playerPropertiesPanel,
              MESSAGES.getString("minsMaxesForPlayersIfThey"));
        ConfigPane.addTab(MESSAGES.getString("pilotExp"), null, pilotExpPanel, MESSAGES.getString("setUpHowUnitPilotsWill"));
        ConfigPane.addTab(MESSAGES.getString("rangesMisc"),
              null,
              rangePanel,
              MESSAGES.getString("rangesTargetsForTheOpIncludes"));
        ConfigPane.addTab(MESSAGES.getString("salvage"), null, salvagePanel, MESSAGES.getString("howTheUnitsAreDivideUp"));
        ConfigPane.addTab(MESSAGES.getString("scenarioAddons"),
              null,
              scenarioPanel,
              MESSAGES.getString("artyMinesAnythingGivenToAn"));
        ConfigPane.addTab(MESSAGES.getString("teams"), null, teamPanel, MESSAGES.getString("teamSettingsForMegamek"));
        ConfigPane.addTab(TurnTimerPanel.getTitle(), null, new TurnTimerPanel(), TurnTimerPanel.getDescription());
        ConfigPane.addTab(MESSAGES.getString("units"), null, unitsPanel, MESSAGES.getString("unitMinsAndMaxesForThe"));
        ConfigPane.addTab(MESSAGES.getString("victoryConditions2"), null, victoryPanel, MESSAGES.getString("victoryConditionsForMegamek"));
        ConfigPane.addTab(MESSAGES.getString("playerFlags"), null, flagsPanel, MESSAGES.getString("playerFlagSettings"));
        ConfigPane.addTab(MESSAGES.getString("unitRatios"), null, unitRatiosPanel, MESSAGES.getString("limitAccessToOpByUnit"));


        // Remove the old config pane and add the newly created one!
        pane.remove(0);
        pane.add(ConfigPane, 0);
        pane.setVisible(true);
        repaint();

    }

    public void initShortOpVars() {

        for (int pos = ConfigPane.getComponentCount() - 1; pos >= 0; pos--) {
            JPanel panel = (JPanel) ConfigPane.getComponent(pos);
            findAndPopulateTextAndCheckBoxes(panel);

        }

    }

    public void saveShortOperations() {

        try {
            FileOutputStream out = new FileOutputStream(filePathName);
            PrintStream p = new PrintStream(out);

            for (int pos = ConfigPane.getComponentCount() - 1; pos >= 0; pos--) {
                JPanel panel = (JPanel) ConfigPane.getComponent(pos);
                findAndSaveConfigs(panel, p);
            }

            p.close();
            out.close();

            JOptionPane.showMessageDialog(null,
                  String.format("%s saved to %s", taskName, filePathName),
                  MESSAGES.getString("fileSaved"),
                  JOptionPane.INFORMATION_MESSAGE);
            changesMade = false;
            setTitle(String.format("%s (%s)", windowName, taskName));
        } catch (Exception ex) {
            LOGGER.error(ex, "Unable to save file. {}", ex.getLocalizedMessage());
        }

    }

    public void loadShortOp() {

        opValues = new BackedTreeMap(defaultOperationInfo);
        FileDialog fDialog = new FileDialog(this, "Load Short Op File", FileDialog.LOAD);

        fDialog.setDirectory(String.format("%s/data/operations/short", System.getProperty("user.dir")));
        fDialog.setVisible(true);

        if (fDialog.getFile() == null) {
            return;
        }

        File shortOP = new File(fDialog.getDirectory(), fDialog.getFile());

        filePathName = fDialog.getDirectory() + fDialog.getFile();
        taskName = fDialog.getFile().substring(0, fDialog.getFile().indexOf(".txt"));

        setTitle(String.format("%s (%s)", windowName, taskName));

        // clear out the Flag Tables, just in case
        afTable.clear();
        dfTable.clear();
        wfTable.clear();
        lfTable.clear();
        BufferedReader dis = null;
        try {
            FileInputStream fis = new FileInputStream(shortOP);
            dis = new BufferedReader(new InputStreamReader(fis));
            while (dis.ready()) {
                String values = "";
                try {
                    values = dis.readLine();
                    StringTokenizer OperationOption = new StringTokenizer(values, "=");
                    String opVar = OperationOption.nextToken();
                    String value = OperationOption.nextToken();
                    opValues.put(opVar, value);
                } catch (Exception ex) {
                    LOGGER.error(ex, "Error reading file: {} - Bad Value: {}", filePathName, values);
                }
            }
        } catch (Exception ex) {
            LOGGER.error(ex, "Error loading file {}", filePathName);
        } finally {
            try {
                if (dis != null) {
                    dis.close();
                }
            } catch (IOException e) {
                LOGGER.error(e, "Unable to close file: {}", e.getLocalizedMessage());
            }
        }

        for (int pos = ConfigPane.getComponentCount() - 1; pos >= 0; pos--) {
            JPanel panel = (JPanel) ConfigPane.getComponent(pos);
            findAndPopulateTextAndCheckBoxes(panel, opValues);

        }


    }

    @Override
    public void keyTyped(KeyEvent arg0) {

        if ((arg0.getKeyCode() >= 32) && (arg0.getKeyCode() <= 126)) {
            changesMade = true;
            if (!getTitle().contains("*")) {
                setTitle(String.format("%s*", getTitle()));
            }
        }
    }

    @Override
    public void keyPressed(KeyEvent arg0) {
        if ((arg0.getKeyCode() >= 32) && (arg0.getKeyCode() <= 126)) {
            changesMade = true;
            if (!getTitle().contains("*")) {
                setTitle(String.format("%s*", getTitle()));
            }
        }
    }

    @Override
    public void keyReleased(KeyEvent arg0) {
        if ((arg0.getKeyCode() >= 32) && (arg0.getKeyCode() <= 126)) {
            changesMade = true;
            if (!getTitle().contains("*")) {
                setTitle(String.format("%s*", getTitle()));
            }
        }
    }

    /**
     * This Method tunnels through all of the panels to find the textfields and checkboxes. Once it find one it grabs
     * the Name() param of the object and uses that to find out what the setting should be from the
     * client.getserverConfigs() method.
     *
     * @param panel
     */
    public void findAndPopulateTextAndCheckBoxes(JPanel panel) {
        String key;

        for (int fieldPos = panel.getComponentCount() - 1; fieldPos >= 0; fieldPos--) {
            Object field = panel.getComponent(fieldPos);

            if (field instanceof JPanel) {
                findAndPopulateTextAndCheckBoxes((JPanel) field);
            } else if (field instanceof JTextField textBox) {

                key = textBox.getName();
                if (key == null) {
                    continue;
                }

                // bad hack need to format the message for the last time the backup happened
                textBox.setText(defaultOperationInfo.getDefault(key));
                textBox.addKeyListener(this);
                textBox.setPreferredSize(textBoxSize);
                textBox.setMaximumSize(textBoxSize);
                textBox.setMinimumSize(textBoxSize);
                textBox.removeMouseListener(this);
                textBox.addMouseListener(this);
            } else if (field instanceof JCheckBox checkBox) {

                key = checkBox.getName();
                if (key == null) {
                    System.err.println(String.format("Null Checkbox: %s", checkBox.getToolTipText()));
                    continue;
                }
                checkBox.setSelected(Boolean.parseBoolean(defaultOperationInfo.getDefault(key)));
                checkBox.addKeyListener(this);
            } else if (field instanceof JComboBox combo) {
                key = combo.getName();

                if (key == null) {
                    System.err.println(String.format("Null Checkbox: %s", combo.getToolTipText()));
                    continue;
                }
                combo.setSelectedIndex(Integer.parseInt(defaultOperationInfo.getDefault(key)));

            } else if (field instanceof FlagTable table) {

                key = table.getName();
                table.importFlagString(defaultOperationInfo.getDefault(key));
            }// else continue
        }
    }

    /**
     * This Method tunnels through all of the panels to find the textfields and checkboxes. Once it find one it grabs
     * the Name() param of the object and uses that to find out what the setting should be from the
     * client.getserverConfigs() method.
     *
     * @param panel
     */
    public void findAndPopulateTextAndCheckBoxes(JPanel panel, BackedTreeMap OperationInfo) {
        String key;

        for (int fieldPos = panel.getComponentCount() - 1; fieldPos >= 0; fieldPos--) {

            Object field = panel.getComponent(fieldPos);

            if (field instanceof JPanel) {
                findAndPopulateTextAndCheckBoxes((JPanel) field, OperationInfo);
            } else if (field instanceof JTextField textBox) {

                key = textBox.getName();

                if (key == null) {
                    continue;
                }

                textBox.setText(OperationInfo.getV(key));
                textBox.setPreferredSize(textBoxSize);
                textBox.setMaximumSize(textBoxSize);
                textBox.setMinimumSize(textBoxSize);
            } else if (field instanceof JCheckBox checkBox) {

                key = checkBox.getName();

                if (key == null) {
                    System.err.println(String.format("Null Checkbox: %s", checkBox.getToolTipText()));
                    continue;
                }
                checkBox.setSelected(Boolean.parseBoolean(OperationInfo.getV(key)));

            } else if (field instanceof JComboBox combo) {
                key = combo.getName();

                if (key == null) {
                    System.err.println(String.format("Null Checkbox: %s", combo.getToolTipText()));
                    continue;
                }
                combo.setSelectedIndex(Integer.parseInt(OperationInfo.getV(key)));

            } else if (field instanceof FlagTable table) {
                key = table.getName();

                if (key == null) {
                    System.err.println("Null FlagTable");
                    continue;
                }
                table.importFlagString(OperationInfo.getV(key));

            } // else continue
        }
    }

    /**
     * This method will tunnel through all of the panels of the config UI to find any changed text fields or checkboxes.
     * Then it will send the new configs to the server.
     *
     * @param panel
     */
    public void findAndSaveConfigs(JPanel panel, PrintStream p) {
        String key;
        String value;
        for (int fieldPos = panel.getComponentCount() - 1; fieldPos >= 0; fieldPos--) {

            Object field = panel.getComponent(fieldPos);

            // found another JPanel keep digging!
            if (field instanceof JPanel) {
                findAndSaveConfigs((JPanel) field, p);
            } else if (field instanceof JTextField textBox) {

                value = textBox.getText();
                key = textBox.getName();

                if ((key == null) || (value == null)) {
                    continue;
                }

                // only save to file if the key does not match default.
                if (!value.equals(defaultOperationInfo.getDefault(key)) && (!value.isEmpty())) {
                    p.println(String.format("%s=%s", key, value));
                }
            } else if (field instanceof JCheckBox checkBox) {

                value = Boolean.toString(checkBox.isSelected());
                key = checkBox.getName();

                if (key == null) {
                    continue;
                }
                if (Boolean.parseBoolean(value) != Boolean.parseBoolean(defaultOperationInfo.getDefault(key))) {
                    p.println(String.format("%s=%s", key, value));
                }
            } else if (field instanceof JComboBox combo) {
                value = Integer.toString(combo.getSelectedIndex());
                key = combo.getName();

                if (key == null) {
                    continue;
                }
                if (Integer.parseInt(value) != Integer.parseInt(defaultOperationInfo.getDefault(key))) {
                    p.println(String.format("%s=%s", key, value));
                }
            } else if (field instanceof FlagTable table) {
                value = table.exportFlagString();
                key = table.getName();
                if (!value.equalsIgnoreCase(defaultOperationInfo.getDefault(key))) {
                    p.println(String.format("%s=%s", key, value));
                }
            }// else continue
        }

    }

    private JMenu createEditMenu() {
        JMenu jMenuOperations = new JMenu();

        jMenuOperations.setText(MESSAGES.getString("edit"));

        JMenuItem jMenuSendCurrentOperationFile = new JMenuItem();
        JMenuItem jMenuRetrieveOperationFile = new JMenuItem();
        JMenuItem jMenuSetOperationFile = new JMenuItem();
        JMenuItem jMenuSetNewOperationFile = new JMenuItem();
        JMenuItem jMenuSendAllOperationFiles = new JMenuItem();
        JMenuItem jMenuUpdateOperations = new JMenuItem();

        jMenuSendCurrentOperationFile.setText(MESSAGES.getString("sendCurrentFile"));
        jMenuSendCurrentOperationFile.addActionListener(this::jMenuSendCurrentFile_actionPerformed);

        jMenuRetrieveOperationFile.setText(MESSAGES.getString("retrieveOperationFile"));
        jMenuRetrieveOperationFile.addActionListener(e -> mwclient.getMainFrame()
                                                                .jMenuRetrieveOperationFile_actionPerformed(e));

        jMenuSetOperationFile.setText(MESSAGES.getString("setOperationFile"));
        jMenuSetOperationFile.addActionListener(e -> mwclient.getMainFrame().jMenuSetOperationFile_actionPerformed(e));

        jMenuSetNewOperationFile.setText(MESSAGES.getString("setNewOperationFile"));
        jMenuSetNewOperationFile.addActionListener(e -> mwclient.getMainFrame()
                                                              .jMenuSetNewOperationFile_actionPerformed(e));

        jMenuSendAllOperationFiles.setText(MESSAGES.getString("sendAllLocalOpFiles"));
        jMenuSendAllOperationFiles.addActionListener(actionEvent -> mwclient.getMainFrame()
                                                                          .jMenuSendAllOperationFiles_actionPerformed(
                                                                                actionEvent));

        jMenuUpdateOperations.setText(MESSAGES.getString("updateOperations"));
        jMenuUpdateOperations.addActionListener(e -> mwclient.getMainFrame().jMenuUpdateOperations_actionPerformed(e));

        int userLevel = mwclient.getUser(mwclient.getUsername()).getUserLevel();
        if (userLevel >= mwclient.getData().getAccessLevel("RetrieveOperation")) {
            jMenuOperations.add(jMenuRetrieveOperationFile);
        }
        if (userLevel >= mwclient.getData().getAccessLevel("SetOperation")) {
            jMenuOperations.add(jMenuSendCurrentOperationFile);
            jMenuOperations.add(jMenuSetOperationFile);
            jMenuOperations.add(jMenuSetNewOperationFile);
            jMenuOperations.add(jMenuSendAllOperationFiles);
        }
        if (userLevel >= mwclient.getData().getAccessLevel("UpdateOperations")) {
            jMenuOperations.add(jMenuUpdateOperations);
        }

        return jMenuOperations;

    }

    private void jMenuSendCurrentFile_actionPerformed(ActionEvent e) {

        if (changesMade) {
            saveShortOperations();
        }

        File opFile = new File(String.format("./data/operations/short/%s.txt", taskName));
        if (!opFile.exists()) {
            return;
        }

        StringBuilder opData = new StringBuilder();

        try {
            FileInputStream fis = new FileInputStream(opFile);
            BufferedReader dis = new BufferedReader(new InputStreamReader(fis));
            opData.append(taskName).append("#");
            while (dis.ready()) {
                opData.append(dis.readLine().replace("#", "(pound)")).append("#");
            }
            dis.close();
            fis.close();

        } catch (Exception ex) {
            LOGGER.error(ex, "Unable to read: {}", opFile);
            return;
        }

        mwclient.sendChat(String.format("%sc setoperation#short#%s", IClient.CAMPAIGN_PREFIX, opData.toString()));
    }

    @Override
    public void mouseClicked(MouseEvent arg0) {

        if (arg0.getButton() == MouseEvent.BUTTON3) {
            JTextField text = (JTextField) arg0.getSource();
            new TextEditorDialog(this, text);
        }

    }

    @Override
    public void mousePressed(MouseEvent arg0) {
        // TODO Auto-generated method stub

    }

    @Override
    public void mouseReleased(MouseEvent arg0) {
        // TODO Auto-generated method stub

    }

    @Override
    public void mouseEntered(MouseEvent arg0) {
        // TODO Auto-generated method stub

    }

    @Override
    public void mouseExited(MouseEvent arg0) {
        // TODO Auto-generated method stub

    }

}
