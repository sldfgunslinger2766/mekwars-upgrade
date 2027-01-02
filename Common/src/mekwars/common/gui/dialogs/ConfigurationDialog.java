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

/*
 * MekWars - Copyright (C) 2004
 *
 * Derived from MegaMekNET (http://www.sourceforge.net/projects/megameknet)
 * Original author Helge Richter (McWizard)
 *
 * This program is free software; you can redistribute it and/or modify it under
 * the terms of the GNU General Public License as published by the Free Software
 * Foundation; either version 2 of the License, or (at your option) any later
 * version.
 *
 * This program is distributed in the hope that it will be useful, but WITHOUT
 * ANY WARRANTY; without even the implied warranty of MERCHANTABILITY or FITNESS
 * FOR A PARTICULAR PURPOSE. See the GNU General Public License for more
 * details.
 */

package mekwars.common.gui.dialogs;


import megamek.client.ui.clientGUI.UITheme;
import megamek.codeUtilities.MathUtility;
import mekwars.common.I18N.I18NMessages;
import mekwars.common.VerticalLayout;
import mekwars.common.campaign.clientutils.protocol.IClient;
import mekwars.common.chaos.ChaosRules;
import mekwars.common.gui.CMainFrame;
import mekwars.common.gui.ClientTheme;
import mekwars.common.gui.ScrollingPages;
import mekwars.common.gui.StatusColors;
import mekwars.common.gui.ToolTipTime;
import mekwars.common.gui.WindowColor;
import mekwars.common.gui.WindowStyle;
import mekwars.common.gui.models.DamageScars;
import mekwars.common.gui.models.Renderer;
import mekwars.common.util.SpringLayoutHelper;

/**
 * The MekWars client "Configuration" dialog — the main preferences/settings screen a player uses to change how their
 * client looks and behaves (chat colors, sounds, tab names/visibility, function-key binds, HUD layout, dedicated
 * host setup, etc).
 * <p>
 * Unlike most dialogs in this package, {@code ConfigurationDialog} does essentially all of its work inside its
 * constructor: it builds every tab of Swing widgets, pre-populates them from the current {@link IClient}'s
 * {@code GUIClientConfig} (via {@code client.getConfig()}), shows the dialog modally, blocks until the user presses
 * OK or Cancel, and — if OK was pressed — writes every field back into the config, saves it, and triggers whatever
 * UI refreshes (look and feel, HQ layout, map repaint, etc.) are needed for the changed settings to take effect.
 * There is no separate "load" or "save" method; reading this class means reading the constructor from top to
 * bottom.
 * <p>
 * Usage: {@code new ConfigurationDialog(client);} — the dialog is shown and fully processed as a side effect of
 * construction, so simply constructing the object is enough to display it and (on OK) persist the user's changes.
 */
public final class ConfigurationDialog implements java.awt.event.ActionListener {
    private static final I18NMessages MESSAGES = new I18NMessages(ConfigurationDialog.class);


    // Action-command strings used to identify which button/combo box fired an ActionEvent in actionPerformed().
    private final static String okayCommand = "Okay";
    private final static String cancelCommand = "Cancel";
    private final static String camoCommand = "Camo";
    private final static String windowName = "MekWars Configuration";
    // store the client backlink for other things to use
    private final IClient client;
    // BUTTONS
    private final javax.swing.JButton okayButton = new javax.swing.JButton("OK");
    private final javax.swing.JButton cancelButton = new javax.swing.JButton("Cancel");
    private final javax.swing.JButton camoButton = new javax.swing.JButton("Select Camo");

    // TEXT FIELDS
    // tab names -- user-customizable display names shown on each tab of the main client window
    private final javax.swing.JTextField hqTabNameField = new javax.swing.JTextField(10);
    private final javax.swing.JTextField rulesTabNameField = new javax.swing.JTextField(10); //@salient
    private final javax.swing.JTextField personnelTabNameField = new javax.swing.JTextField(10);
    private final javax.swing.JTextField bmTabNameField = new javax.swing.JTextField(10);
    private final javax.swing.JTextField bmeTabNameField = new javax.swing.JTextField(10);
    private final javax.swing.JTextField hsTabNameField = new javax.swing.JTextField(10);
    private final javax.swing.JTextField batTabNameField = new javax.swing.JTextField(10);
    private final javax.swing.JTextField mapTabNameField = new javax.swing.JTextField(10);
    private final javax.swing.JTextField mcTabNameField = new javax.swing.JTextField(10);
    private final javax.swing.JTextField hmTabNameField = new javax.swing.JTextField(10);
    private final javax.swing.JTextField pmTabNameField = new javax.swing.JTextField(10);
    private final javax.swing.JTextField pLogTabNameField = new javax.swing.JTextField(10);
    private final javax.swing.JTextField sysLogTabNameField = new javax.swing.JTextField(10);
    private final javax.swing.JTextField miscTabNameField = new javax.swing.JTextField(10);
    private final javax.swing.JTextField RPGTabNameField = new javax.swing.JTextField(10);

    // tab mnemonic -- single-character keyboard-shortcut letter (Alt+letter) for jumping to each tab
    private final javax.swing.JTextField hqTabMnemonicField = new javax.swing.JTextField(1);
    private final javax.swing.JTextField rulesTabMnemonicField = new javax.swing.JTextField(1); //@salient
    private final javax.swing.JTextField personnelTabMnemonicField = new javax.swing.JTextField(1);
    private final javax.swing.JTextField bmTabMnemonicField = new javax.swing.JTextField(1);
    private final javax.swing.JTextField bmeTabMnemonicField = new javax.swing.JTextField(1);
    private final javax.swing.JTextField hsTabMnemonicField = new javax.swing.JTextField(1);
    private final javax.swing.JTextField batTabMnemonicField = new javax.swing.JTextField(1);
    private final javax.swing.JTextField mapTabMnemonicField = new javax.swing.JTextField(1);
    private final javax.swing.JTextField mcTabMnemonicField = new javax.swing.JTextField(1);
    private final javax.swing.JTextField hmTabMnemonicField = new javax.swing.JTextField(1);
    private final javax.swing.JTextField pmTabMnemonicField = new javax.swing.JTextField(1);
    private final javax.swing.JTextField pLogTabMnemonicField = new javax.swing.JTextField(1);
    private final javax.swing.JTextField sysLogTabMnemonicField = new javax.swing.JTextField(1);
    private final javax.swing.JTextField miscTabMnemonicField = new javax.swing.JTextField(1);
    private final javax.swing.JTextField RPGTabMnemonicField = new javax.swing.JTextField(1);

    // user config pane text fields -- account/chat display settings on the "User" tab
    private final javax.swing.JTextField uNameField = new javax.swing.JTextField(11);
    private final javax.swing.JPasswordField passwordField = new javax.swing.JPasswordField();
    private final javax.swing.JTextField chatNameColorField = new javax.swing.JTextField();
    private final javax.swing.JTextField foregroundColorField = new javax.swing.JTextField();
    private final javax.swing.JTextField backgroundColorField = new javax.swing.JTextField();
    private final javax.swing.JTextField chatFontField = new javax.swing.JTextField();
    private final javax.swing.JTextField defaultArmyNameField = new javax.swing.JTextField();
    private final javax.swing.JTextField mapOverLayField = new javax.swing.JTextField(3);

    // non-campaign GUI options (divider, etc);
    private final javax.swing.JSpinner toolTipSpinner = new javax.swing.JSpinner(
          new javax.swing.SpinnerNumberModel(ToolTipTime.DEFAULT_SECONDS, 1, ToolTipTime.MOST_SECONDS, 5));
    private final javax.swing.JTextField hqColumnsField = new javax.swing.JTextField(3);
    private final javax.swing.JCheckBox showUnitTechBaseCheckBox = new javax.swing.JCheckBox();
    private final javax.swing.JCheckBox showUnitBaseBVCheckBox = new javax.swing.JCheckBox();
    // keywords -- comma-delimited words/phrases that trigger a "keyword" ping/sound when seen in chat
    private final javax.swing.JTextField keywordsField = new javax.swing.JTextField();

    // ignore list fields, etc. -- comma-delimited names/patterns to suppress in each chat scope, plus related chat text options
    private final javax.swing.JTextField ignorePublicField = new javax.swing.JTextField();
    private final javax.swing.JTextField ignoreHouseField = new javax.swing.JTextField();
    private final javax.swing.JTextField ignorePrivateField = new javax.swing.JTextField();
    private final javax.swing.JTextField challengeStringField = new javax.swing.JTextField();
    private final javax.swing.JTextField maxMailTabStringField = new javax.swing.JTextField();
    private final javax.swing.JTextField maxNumberOfMailTabsField = new javax.swing.JTextField();

    // paths to sound files
    private final javax.swing.JTextField soundOnCallField = new javax.swing.JTextField();
    private final javax.swing.JTextField soundOnKeywordField = new javax.swing.JTextField();
    private final javax.swing.JTextField soundOnMessageField = new javax.swing.JTextField();
    private final javax.swing.JTextField soundOnAttackField = new javax.swing.JTextField();
    private final javax.swing.JTextField soundOnBMWinField = new javax.swing.JTextField();
    private final javax.swing.JTextField soundOnActivateField = new javax.swing.JTextField();
    private final javax.swing.JTextField soundOnDeactivateField = new javax.swing.JTextField();
    private final javax.swing.JTextField soundOnEnemyDetectedField = new javax.swing.JTextField();
    private final javax.swing.JTextField soundOnExitClientField = new javax.swing.JTextField();
    private final javax.swing.JTextField soundOnMenuPopupField = new javax.swing.JTextField();
    private final javax.swing.JTextField soundOnMenuField = new javax.swing.JTextField();

    // host options -- shown on the "Host Setup" tab whether or not this client is running as a dedicated host
    private final javax.swing.JTextField maxPlayersField = new javax.swing.JTextField(11);
    private final javax.swing.JTextField hostCommentsField = new javax.swing.JTextField(11);

    // function keys -- command strings bound to F1-F5; "/client" is prepended when the key is pressed
    private final javax.swing.JTextField f1Field = new javax.swing.JTextField(30);
    private final javax.swing.JTextField f2Field = new javax.swing.JTextField(30);
    private final javax.swing.JTextField f3Field = new javax.swing.JTextField(30);
    private final javax.swing.JTextField f4Field = new javax.swing.JTextField(30);
    private final javax.swing.JTextField f5Field = new javax.swing.JTextField(30);

    // COMBO BOXES
    // Index of the selected item in each of these boxes is translated to/from a config string value by hand
    // (via if/else chains further down in the constructor) -- there is no enum backing these, just position.
    private final javax.swing.JComboBox<StatusColors> statusColorsComboBox =
          new javax.swing.JComboBox<>(StatusColors.values());

    private final javax.swing.JComboBox<UITheme> themeComboBox =
          new javax.swing.JComboBox<>(ClientTheme.getThemes().toArray(new UITheme[0]));
    private final javax.swing.JComboBox<WindowStyle> styleComboBox = new javax.swing.JComboBox<>(WindowStyle.values());
    private final javax.swing.JComboBox<WindowColor> colorComboBox = new javax.swing.JComboBox<>(WindowColor.values());

    private final String[] playerChatColorChoices = { "Player Defined", "Faction Colors", "Mixed (Faction Tag)",
                                                      "Mixed (Faction Name)" };
    private final javax.swing.JComboBox playerChatColorComboBox = new javax.swing.JComboBox(playerChatColorChoices);

    private final String[] sysMessageColorChoices = { "Dark Green", "Gold", "Indigo", "Navy", "Orange", "Red", "Teal",
                                                      "Black" };
    private final javax.swing.JComboBox sysMessageColorComboBox = new javax.swing.JComboBox(sysMessageColorChoices);

    private final String[] playerMessageTabChoices = { "Main", "Misc", "System", "Personal" };
    private final javax.swing.JComboBox playerMessageTabComboBox = new javax.swing.JComboBox(playerMessageTabChoices);
    // CHECK BOXEN
    // tab visibility -- whether each tab is shown at all in the main window
    private final javax.swing.JCheckBox hqTabVisBox = new javax.swing.JCheckBox();
    private final javax.swing.JCheckBox personnelTabVisBox = new javax.swing.JCheckBox();
    private final javax.swing.JCheckBox rulesTabVisBox = new javax.swing.JCheckBox(); //@salient , top only?
    private final javax.swing.JCheckBox bmTabVisBox = new javax.swing.JCheckBox();
    private final javax.swing.JCheckBox bmeTabVisBox = new javax.swing.JCheckBox();
    private final javax.swing.JCheckBox hsTabVisBox = new javax.swing.JCheckBox();
    private final javax.swing.JCheckBox batTabVisBox = new javax.swing.JCheckBox();
    private final javax.swing.JCheckBox mapTabVisBox = new javax.swing.JCheckBox();
    /** The main channel is always visible. */
    private final javax.swing.JCheckBox mcTabVisBox = new javax.swing.JCheckBox("", true);
    private final javax.swing.JCheckBox mcTabOnTopBox = new javax.swing.JCheckBox();
    private final javax.swing.JCheckBox hmTabVisBox = new javax.swing.JCheckBox();
    private final javax.swing.JCheckBox hmTabOnTopBox = new javax.swing.JCheckBox();
    private final javax.swing.JCheckBox pmTabVisBox = new javax.swing.JCheckBox();
    private final javax.swing.JCheckBox pmTabOnTopBox = new javax.swing.JCheckBox();
    private final javax.swing.JCheckBox pLogTabVisBox = new javax.swing.JCheckBox();
    private final javax.swing.JCheckBox pLogTabOnTopBox = new javax.swing.JCheckBox();
    private final javax.swing.JCheckBox sysLogTabVisBox = new javax.swing.JCheckBox();
    private final javax.swing.JCheckBox sysLogTabOnTopBox = new javax.swing.JCheckBox();
    private final javax.swing.JCheckBox miscTabVisBox = new javax.swing.JCheckBox();
    private final javax.swing.JCheckBox miscTabOnTopBox = new javax.swing.JCheckBox();
    private final javax.swing.JCheckBox RPGTabVisBox = new javax.swing.JCheckBox();
    private final javax.swing.JCheckBox RPGTabOnTopBox = new javax.swing.JCheckBox();
    // tab location -- checked means the tab is grouped in the top row rather than the bottom row of tabs
    private final javax.swing.JCheckBox hqTabonTopBox = new javax.swing.JCheckBox();
    private final javax.swing.JCheckBox personnelTabOnTopBox = new javax.swing.JCheckBox();
    private final javax.swing.JCheckBox rulesTabonTopBox = new javax.swing.JCheckBox();
    private final javax.swing.JCheckBox bmTabonTopBox = new javax.swing.JCheckBox();
    private final javax.swing.JCheckBox bmeTabonTopBox = new javax.swing.JCheckBox();
    private final javax.swing.JCheckBox hsTabonTopBox = new javax.swing.JCheckBox();
    private final javax.swing.JCheckBox batTabonTopBox = new javax.swing.JCheckBox();
    private final javax.swing.JCheckBox mapTabonTopBox = new javax.swing.JCheckBox();
    // user options
    private final javax.swing.JCheckBox timeStampBox = new javax.swing.JCheckBox();
    private final javax.swing.JCheckBox showHexinHQBox = new javax.swing.JCheckBox();
    private final javax.swing.JCheckBox useStatusForIconBox = new javax.swing.JCheckBox();
    private final javax.swing.JCheckBox darkenMapBox = new javax.swing.JCheckBox();
    private final javax.swing.JCheckBox bmPreviewImageBox = new javax.swing.JCheckBox();
    private final javax.swing.JCheckBox autoConnectBox = new javax.swing.JCheckBox();
    private final javax.swing.JCheckBox viewUnitFluffBox = new javax.swing.JCheckBox();
    private final javax.swing.JCheckBox viewLogoBox = new javax.swing.JCheckBox();
    private final javax.swing.JCheckBox showChatBox = new javax.swing.JCheckBox();
    private final javax.swing.JCheckBox showPlayerListBox = new javax.swing.JCheckBox();
    private final javax.swing.JCheckBox largeUnitBoxesBox = new javax.swing.JCheckBox();
    private final javax.swing.JCheckBox damageGaugeBox = new javax.swing.JCheckBox();
    private final javax.swing.JCheckBox autoScrollBox = new javax.swing.JCheckBox();
    private final javax.swing.JCheckBox muteBox = new javax.swing.JCheckBox();
    private final javax.swing.JCheckBox logoBackgroundBox = new javax.swing.JCheckBox();
    private final javax.swing.JCheckBox damageScarsBox = new javax.swing.JCheckBox();
    private final javax.swing.JCheckBox pilotPortraitBox = new javax.swing.JCheckBox();
    private final javax.swing.JCheckBox showExperienceBox = new javax.swing.JCheckBox();
    private final javax.swing.JCheckBox showReputationBox = new javax.swing.JCheckBox();
    private final javax.swing.JCheckBox showRatingBox = new javax.swing.JCheckBox();
    private final javax.swing.JCheckBox showVersionBox = new javax.swing.JCheckBox();
    private final javax.swing.JCheckBox armyPopUpBox = new javax.swing.JCheckBox();
    private final javax.swing.JCheckBox autoReOrder = new javax.swing.JCheckBox();
    private final javax.swing.JCheckBox testBuildTableBox = new javax.swing.JCheckBox();
    private final javax.swing.JCheckBox expandedUnitToolTipBox = new javax.swing.JCheckBox();
    // chat options
    private final javax.swing.JCheckBox hmInMainBox = new javax.swing.JCheckBox();
    private final javax.swing.JCheckBox pmInMainBox = new javax.swing.JCheckBox();
    private final javax.swing.JCheckBox miscInMainBox = new javax.swing.JCheckBox();
    private final javax.swing.JCheckBox RPGInMainBox = new javax.swing.JCheckBox();
    private final javax.swing.JCheckBox sysLogInMainBox = new javax.swing.JCheckBox();
    private final javax.swing.JCheckBox pmReplyToSender = new javax.swing.JCheckBox();
    private final javax.swing.JCheckBox pmReplyToReciever = new javax.swing.JCheckBox();
    private final javax.swing.JCheckBox pmUseMultipleTabs = new javax.swing.JCheckBox();
    private final javax.swing.JCheckBox colorEmotesBox = new javax.swing.JCheckBox();
    private final javax.swing.JCheckBox showEnterExitBox = new javax.swing.JCheckBox();
    private final javax.swing.JCheckBox blockImagesBox = new javax.swing.JCheckBox();
    private final javax.swing.JCheckBox mapOnClickBox = new javax.swing.JCheckBox();
    private final javax.swing.JCheckBox enableSoundOnCall = new javax.swing.JCheckBox();
    private final javax.swing.JCheckBox enableSoundOnMessage = new javax.swing.JCheckBox();
    private final javax.swing.JCheckBox enableSoundOnAttack = new javax.swing.JCheckBox();
    private final javax.swing.JCheckBox enableSoundOnKeyword = new javax.swing.JCheckBox();
    private final javax.swing.JCheckBox enableSoundOnBMWin = new javax.swing.JCheckBox();
    private final javax.swing.JCheckBox enableSoundOnActivate = new javax.swing.JCheckBox();
    private final javax.swing.JCheckBox enableSoundOnDeactivate = new javax.swing.JCheckBox();
    private final javax.swing.JCheckBox enableSoundOnEnemyDetected = new javax.swing.JCheckBox();
    private final javax.swing.JCheckBox enableSoundOnExitClient = new javax.swing.JCheckBox();
    private final javax.swing.JCheckBox enableSoundOnMenuPopup = new javax.swing.JCheckBox();
    private final javax.swing.JCheckBox enableSoundOnMenu = new javax.swing.JCheckBox();
    private final javax.swing.JCheckBox systemMessageKeyword = new javax.swing.JCheckBox();
    private final javax.swing.JCheckBox invertChatColors = new javax.swing.JCheckBox("Invert Chat Colors");
    // Dedicated Setup Tab -- converts/configures this client to run as an unattended dedicated game host
    private final javax.swing.JCheckBox enableDedicatedServerCB = new javax.swing.JCheckBox();
    private final javax.swing.JTextField portField = new javax.swing.JTextField();
    private final javax.swing.JCheckBox routerPortCB = new javax.swing.JCheckBox();
    private final javax.swing.JTextField nameField = new javax.swing.JTextField();
    private final javax.swing.JTextField restartField = new javax.swing.JTextField();
    private final javax.swing.JTextField ownersField = new javax.swing.JTextField();
    private final javax.swing.JTextField memoryField = new javax.swing.JTextField();
    private final javax.swing.JTextField socketTimeOutField = new javax.swing.JTextField();
    // Unit Status Icons -- which status indicator icons appear in the left/right HUD columns of the unit display
    private final javax.swing.JCheckBox leftColumnDynamicCB = new javax.swing.JCheckBox();
    private final javax.swing.JCheckBox leftPilotEjectCB = new javax.swing.JCheckBox();
    private final javax.swing.JCheckBox leftRepairCB = new javax.swing.JCheckBox();
    private final javax.swing.JCheckBox leftEngineCB = new javax.swing.JCheckBox();
    private final javax.swing.JCheckBox leftEquipmentCB = new javax.swing.JCheckBox();
    private final javax.swing.JCheckBox leftArmorCB = new javax.swing.JCheckBox();
    private final javax.swing.JCheckBox leftAmmoCB = new javax.swing.JCheckBox();
    private final javax.swing.JCheckBox leftCommanderCB = new javax.swing.JCheckBox();
    private final javax.swing.JCheckBox rightColumnDynamicCB = new javax.swing.JCheckBox();
    private final javax.swing.JCheckBox rightPilotEjectCB = new javax.swing.JCheckBox();
    private final javax.swing.JCheckBox rightRepairCB = new javax.swing.JCheckBox();
    private final javax.swing.JCheckBox rightEngineCB = new javax.swing.JCheckBox();
    private final javax.swing.JCheckBox rightEquipmentCB = new javax.swing.JCheckBox();
    private final javax.swing.JCheckBox rightArmorCB = new javax.swing.JCheckBox();
    private final javax.swing.JCheckBox rightAmmoCB = new javax.swing.JCheckBox();
    private final javax.swing.JCheckBox rightCommanderCB = new javax.swing.JCheckBox();
    // package-visible (not private) tabbed pane holding one tab per settings category built in the constructor
    javax.swing.JTabbedPane ConfigPane = new javax.swing.JTabbedPane(javax.swing.SwingConstants.TOP);
    // STOCK DIALOG AND PANE
    private javax.swing.JDialog dialog;
    private javax.swing.JOptionPane pane;

    /**
     * Builds the entire Configuration dialog, populates every field from the client's current configuration, and
     * shows it modally -- all as part of construction. Execution does not return from this constructor until the
     * user has closed the dialog (either OK or Cancel).
     * <p>
     * Flow:
     * <ol>
     *   <li>Snapshot a handful of "before" values (column count, unit-hex flag, status colors, look and feel,
     *       BM preview flag) so that, after the dialog closes, it can tell whether anything requiring a UI refresh
     *       actually changed.</li>
     *   <li>Build each settings tab (Player/User, Chat, Sounds, HUD Layout, Tab Visibility, Tab Naming, Function
     *       Keys, Host Setup, Miscellaneous, Developer Options) as a Swing panel and add it to {@link #ConfigPane}.
     *       Several tabs/fields are only added when the corresponding server feature or tab is enabled (e.g. the
     *       "Parts Market" fields only appear if the server config reports {@code UsePartsBlackMarket}).</li>
     *   <li>Copy every current config value from {@code client.getConfig()} into the newly built widgets.</li>
     *   <li>Show the dialog modally via a {@link javax.swing.JOptionPane}.</li>
     *   <li>If the user pressed OK, write every widget's value back into the config, save it, and ask the main
     *       client window to refresh whichever parts of the UI depend on settings that actually changed. If the
     *       user pressed Cancel, simply dispose the dialog and discard all edits.</li>
     * </ol>
     *
     * @param client the connected client instance whose {@code GUIClientConfig} is read from and written to, and
     *               whose main window/panels are refreshed after a successful save
     */
    public ConfigurationDialog(IClient client) {

        // save the client
        this.client = client;

        // stored "before" values, used at the end of the constructor to decide which parts of the main UI need to
        // be refreshed after a successful save (see the "columnsChanged"/"statusColorsChanged"/etc. checks below).
        int originalColumns = Integer.parseInt(this.client.getConfigParam("UNITAMOUNT"));
        String originalUnitHex = this.client.getConfigParam("UNITHEX");
        StatusColors originalStatusColors = StatusColors.parse(this.client.getConfigParam(StatusColors.SETTING));
        String originalTheme = ClientTheme.getTheme(this.client.getConfig());
        String originalMapBrightness = this.client.getConfigParam("DARKERMAP");
        String originalBMPreview = this.client.getConfigParam("BMPREVIEWIMAGE").toLowerCase();

        // Set the tooltips and actions for dialouge buttons
        okayButton.setActionCommand(okayCommand);
        cancelButton.setActionCommand(cancelCommand);
        camoButton.setActionCommand(camoCommand);
        okayButton.addActionListener(this);
        cancelButton.addActionListener(this);
        camoButton.addActionListener(this);
        okayButton.setToolTipText(MESSAGES.getString("saveOptions.toolTip"));
        cancelButton.setToolTipText(MESSAGES.getString("exitWithoutSavingChanges.toolTip"));
        camoButton.setToolTipText(MESSAGES.getString("selectCamoToBePreloadedIn.toolTip"));

        // CREATE THE PANELS
        javax.swing.JPanel playerPanel = new javax.swing.JPanel();// player name, etc
        javax.swing.JPanel chatPanel = new javax.swing.JPanel();// ignore options, into main options
        javax.swing.JPanel soundPanel = new javax.swing.JPanel();// sound options
        javax.swing.JPanel tabVisibilityPanel = new javax.swing.JPanel();// tab visibility and redirects
        javax.swing.JPanel tabNamingPanel = new javax.swing.JPanel();// naming and mnemonics
        javax.swing.JPanel keyBindPanel = new javax.swing.JPanel();// Funtion key binds
        javax.swing.JPanel dedicatedHostPanel = new javax.swing.JPanel();// Dedicated Host Panel
        javax.swing.JPanel unitHUDLayoutPanel = new javax.swing.JPanel();// Unit Status Panel
        javax.swing.JPanel devPanel = new javax.swing.JPanel(); // Dev options
        javax.swing.JPanel miscPanel = new javax.swing.JPanel(); // @salient - misc options

        /*
         * Format the PLAYER panel. Spring layout.
         */
        playerPanel.setLayout(new javax.swing.BoxLayout(playerPanel, javax.swing.BoxLayout.Y_AXIS));

        javax.swing.JPanel playerFieldsPanel = new javax.swing.JPanel(new javax.swing.SpringLayout());
        javax.swing.JPanel playerFieldsWrapper = new javax.swing.JPanel();
        playerFieldsWrapper.add(playerFieldsPanel);
        javax.swing.JPanel playerLowerCBoxesPanel = new javax.swing.JPanel(new java.awt.GridLayout(0, 2, 5, 5));
        javax.swing.JPanel playerUpperCBoxesPanel = new javax.swing.JPanel(new javax.swing.SpringLayout());

        // Make a dimension which sets the max vertical size same
        // as min vertical size.
        java.awt.Dimension newDim = new java.awt.Dimension();
        newDim.setSize(uNameField.getMaximumSize().getWidth(), uNameField.getMaximumSize().getHeight());
        // newDim.setSize(90,100);

        playerFieldsPanel.add(new javax.swing.JLabel("User Name:", javax.swing.SwingConstants.TRAILING));
        uNameField.setMaximumSize(newDim);
        uNameField.setToolTipText(
              MESSAGES.getString("userNameLeaveBlankToBe.toolTip"));
        playerFieldsPanel.add(uNameField);

        playerFieldsPanel.add(new javax.swing.JLabel("Password:", javax.swing.SwingConstants.TRAILING));
        passwordField.setMaximumSize(newDim);
        passwordField.setToolTipText(MESSAGES.getString("accountPassword.toolTip"));
        playerFieldsPanel.add(passwordField);

        playerFieldsPanel.add(new javax.swing.JLabel("Name Color:", javax.swing.SwingConstants.TRAILING));
        chatNameColorField.setMaximumSize(newDim);
        chatNameColorField.setToolTipText(
              MESSAGES.getString("chatNameColourCanBeAny.toolTip"));
        playerFieldsPanel.add(chatNameColorField);

        playerFieldsPanel.add(new javax.swing.JLabel("Text Color:", javax.swing.SwingConstants.TRAILING));
        foregroundColorField.setMaximumSize(newDim);
        foregroundColorField.setToolTipText(MESSAGES.getString("chatFontColor.tooltip"));
        playerFieldsPanel.add(foregroundColorField);

        playerFieldsPanel.add(new javax.swing.JLabel("Back Ground:", javax.swing.SwingConstants.TRAILING));
        backgroundColorField.setMaximumSize(newDim);
        backgroundColorField.setToolTipText(MESSAGES.getString("chatBackgroundColor.tooltip"));
        playerFieldsPanel.add(backgroundColorField);

        playerFieldsPanel.add(new javax.swing.JLabel("Chat Font:", javax.swing.SwingConstants.TRAILING));
        chatFontField.setMaximumSize(newDim);
        chatFontField.setToolTipText(MESSAGES.getString("chatFontSizeUse1010.toolTip"));
        playerFieldsPanel.add(chatFontField);

        playerFieldsPanel.add(new javax.swing.JLabel(MESSAGES.getString("toolTipTime"), javax.swing.SwingConstants.TRAILING));
        toolTipSpinner.setToolTipText(MESSAGES.getString("toolTipTime.tooltip"));
        playerFieldsPanel.add(toolTipSpinner);

        if (this.client.getConfig().isParam("HQTABVISIBLE")) {
            playerFieldsPanel.add(new javax.swing.JLabel("HQ Columns:", javax.swing.SwingConstants.TRAILING));
            hqColumnsField.setMaximumSize(newDim);
            hqColumnsField.setToolTipText(MESSAGES.getString("numberOfColumnsInHeadquarters.toolTip"));
            playerFieldsPanel.add(hqColumnsField);

            playerFieldsPanel.add(new javax.swing.JLabel("New Army Name:", javax.swing.SwingConstants.TRAILING));
            defaultArmyNameField.setMaximumSize(newDim);
            defaultArmyNameField.setToolTipText(MESSAGES.getString("nameGivenToEachNewlyCreated.toolTip"));
            playerFieldsPanel.add(defaultArmyNameField);

        }

        if (new java.io.File("./data/mapoverlay.txt").exists()) {
            playerFieldsPanel.add(new javax.swing.JLabel("Map Overlay Color:", javax.swing.SwingConstants.TRAILING));
            mapOverLayField.setToolTipText(MESSAGES.getString("setTheColorOfTheStar.toolTip"));
            playerFieldsPanel.add(mapOverLayField);
        }

        // run the spring layout
        SpringLayoutHelper.setupSpringGrid(playerFieldsPanel, 2);

        // add CBoxes, if relevant. keep a counter and determine how to format
        // at end.
        int upperCBoxesCounter = 0;

        if (this.client.getConfig().isParam("HQTABVISIBLE")) {
            showHexinHQBox.setText("Hexes in HQ");
            showHexinHQBox.setToolTipText(MESSAGES.getString("ifEnabledHexesWillBeShows.toolTip"));
            playerUpperCBoxesPanel.add(showHexinHQBox);
            upperCBoxesCounter++;
        }

        if (this.client.getConfig().isParam("BMTABVISIBLE")) {
            bmPreviewImageBox.setText("BM Preview");
            bmPreviewImageBox.setToolTipText(MESSAGES.getString("checkToShowAUnitPreview.toolTip"));
            playerUpperCBoxesPanel.add(bmPreviewImageBox);
            upperCBoxesCounter++;
        }

        if (this.client.getConfig().isParam("MAPTABVISIBLE")) {
            darkenMapBox.setText("Darken Map");
            darkenMapBox.setToolTipText(MESSAGES.getString("checkToReduceBrightnessOfPlanets.toolTip"));
            playerUpperCBoxesPanel.add(darkenMapBox);
            upperCBoxesCounter++;
        }

        // only show the status bit if map, bm or something else is visible.
        // if all are turned off, we're probably on a non-campaign server and
        // status is irrelevant
        if (upperCBoxesCounter != 0) {
            useStatusForIconBox.setText("Status For Icon");
            useStatusForIconBox.setToolTipText(MESSAGES.getString("ifCheckedTheServerIconWill.toolTip"));
            playerUpperCBoxesPanel.add(useStatusForIconBox);
            upperCBoxesCounter++;
        }

        showUnitTechBaseCheckBox.setText(MESSAGES.getString("showUnitTechBase"));
        showUnitTechBaseCheckBox.setToolTipText(
              MESSAGES.getString("whenCheckedUnitToolTipWill.toolTip"));
        playerUpperCBoxesPanel.add(showUnitTechBaseCheckBox);

        showUnitBaseBVCheckBox.setText(MESSAGES.getString("showBaseBv"));
        showUnitBaseBVCheckBox.setToolTipText(
              MESSAGES.getString("ifSelectedBvWithoutPilotSkills.toolTip"));
        playerUpperCBoxesPanel.add(showUnitBaseBVCheckBox);

        SpringLayoutHelper.setupSpringGrid(playerUpperCBoxesPanel, 2);

        // set up the colors of states
        javax.swing.JPanel statusColorsWrapper = new javax.swing.JPanel();
        statusColorsWrapper.setLayout(new javax.swing.BoxLayout(statusColorsWrapper, javax.swing.BoxLayout.Y_AXIS));

        java.awt.Dimension comboDim = getComboBoxSize(themeComboBox);

        javax.swing.JLabel statusColorsHeader = new javax.swing.JLabel(MESSAGES.getString("statusColors.label"));
        statusColorsHeader.setAlignmentX(java.awt.Component.CENTER_ALIGNMENT);
        statusColorsWrapper.add(statusColorsHeader);
        statusColorsWrapper.add(statusColorsComboBox);
        statusColorsComboBox.setAlignmentX(java.awt.Component.CENTER_ALIGNMENT);
        statusColorsComboBox.setMaximumSize(comboDim);
        statusColorsComboBox.setToolTipText(MESSAGES.getString("statusColors.tooltip"));

        javax.swing.JPanel statusWrapper = new javax.swing.JPanel();
        statusWrapper.setLayout(new javax.swing.BoxLayout(statusWrapper, javax.swing.BoxLayout.Y_AXIS));

        // set up the system skin combo box
        javax.swing.JPanel skinWrapper = new javax.swing.JPanel();
        skinWrapper.setLayout(new javax.swing.BoxLayout(skinWrapper, javax.swing.BoxLayout.Y_AXIS));

        javax.swing.JLabel styleHeader = new javax.swing.JLabel(MESSAGES.getString("windowStyle.label"));
        styleHeader.setAlignmentX(java.awt.Component.CENTER_ALIGNMENT);
        skinWrapper.add(styleHeader);
        skinWrapper.add(styleComboBox);
        styleComboBox.setAlignmentX(java.awt.Component.CENTER_ALIGNMENT);
        styleComboBox.setMaximumSize(comboDim);
        styleComboBox.setToolTipText(MESSAGES.getString("windowStyle.tooltip"));
        // one style uses the color, the other one the theme
        styleComboBox.addActionListener(event -> {
            boolean isClassic = styleComboBox.getSelectedItem() == WindowStyle.CLASSIC;
            themeComboBox.setEnabled(isClassic);
            colorComboBox.setEnabled(!isClassic);
        });

        javax.swing.JLabel colorHeader = new javax.swing.JLabel(MESSAGES.getString("windowColor.label"));
        colorHeader.setAlignmentX(java.awt.Component.CENTER_ALIGNMENT);
        skinWrapper.add(colorHeader);
        skinWrapper.add(colorComboBox);
        colorComboBox.setAlignmentX(java.awt.Component.CENTER_ALIGNMENT);
        colorComboBox.setMaximumSize(comboDim);
        colorComboBox.setToolTipText(MESSAGES.getString("windowColor.tooltip"));

        javax.swing.JLabel skinHeader = new javax.swing.JLabel(MESSAGES.getString("theme.label"));
        skinHeader.setAlignmentX(java.awt.Component.CENTER_ALIGNMENT);
        skinWrapper.add(skinHeader);
        skinWrapper.add(themeComboBox);
        themeComboBox.setAlignmentX(java.awt.Component.CENTER_ALIGNMENT);
        themeComboBox.setMaximumSize(comboDim);
        themeComboBox.setToolTipText(MESSAGES.getString("theme.tooltip"));

        // sys message combo box
        javax.swing.JPanel sysMessageWrapper = new javax.swing.JPanel();
        sysMessageWrapper.setLayout(new javax.swing.BoxLayout(sysMessageWrapper, javax.swing.BoxLayout.Y_AXIS));

        javax.swing.JLabel sysMesHeader = new javax.swing.JLabel("System Message Color:");
        sysMesHeader.setAlignmentX(java.awt.Component.CENTER_ALIGNMENT);
        sysMessageWrapper.add(sysMesHeader);
        sysMessageWrapper.add(sysMessageColorComboBox);
        sysMessageColorComboBox.setAlignmentX(java.awt.Component.CENTER_ALIGNMENT);
        sysMessageColorComboBox.setMaximumSize(comboDim);

        // set the checkboxes up
        autoConnectBox.setText("Autoconnect");
        autoConnectBox.setToolTipText(MESSAGES.getString("checkToSendUsernameAndPassword.toolTip"));

        timeStampBox.setText("Timestamps");
        timeStampBox.setToolTipText(MESSAGES.getString("ifEnabledTimestampsWillBeShown.toolTip"));

        viewUnitFluffBox.setText("View Unit Fluff");
        viewUnitFluffBox.setToolTipText(
              MESSAGES.getString("viewTheTroTestOfUnits.toolTip"));

        viewLogoBox.setText("View Logo");
        viewLogoBox.setToolTipText(
              MESSAGES.getString("whenCheckedThisWillShowYour.toolTip"));

        showChatBox.setText(MESSAGES.getString("showChat"));
        showChatBox.setToolTipText(MESSAGES.getString("showChat.tooltip"));
        largeUnitBoxesBox.setText(MESSAGES.getString("largeUnitBoxes"));
        largeUnitBoxesBox.setToolTipText(MESSAGES.getString("largeUnitBoxes.tooltip"));
        autoScrollBox.setText(MESSAGES.getString("autoScroll"));
        autoScrollBox.setToolTipText(MESSAGES.getString("autoScroll.tooltip"));
        muteBox.setText(MESSAGES.getString("mute"));
        muteBox.setToolTipText(MESSAGES.getString("mute.tooltip"));
        logoBackgroundBox.setText(MESSAGES.getString("logoBackground"));
        logoBackgroundBox.setToolTipText(MESSAGES.getString("logoBackground.tooltip"));
        damageScarsBox.setText(MESSAGES.getString("damageScars"));
        damageScarsBox.setToolTipText(MESSAGES.getString("damageScars.tooltip"));
        pilotPortraitBox.setText(MESSAGES.getString("pilotPortrait"));
        pilotPortraitBox.setToolTipText(MESSAGES.getString("pilotPortrait.tooltip"));
        showExperienceBox.setText(MESSAGES.getString("showExperience"));
        showExperienceBox.setToolTipText(MESSAGES.getString("showExperience.tooltip"));
        showReputationBox.setText(MESSAGES.getString("showReputation"));
        showReputationBox.setToolTipText(MESSAGES.getString("showReputation.tooltip"));
        showRatingBox.setText(MESSAGES.getString("showRating"));
        showRatingBox.setToolTipText(MESSAGES.getString("showRating.tooltip"));
        showVersionBox.setText(MESSAGES.getString("showVersion"));
        showVersionBox.setToolTipText(MESSAGES.getString("showVersion.tooltip"));
        damageGaugeBox.setText(MESSAGES.getString("damageGauge"));
        damageGaugeBox.setToolTipText(MESSAGES.getString("damageGauge.tooltip"));
        showPlayerListBox.setText(MESSAGES.getString("showPlayerList"));
        showPlayerListBox.setToolTipText(MESSAGES.getString("showPlayerList.tooltip"));

        armyPopUpBox.setText("Army Dialog");
        armyPopUpBox.setToolTipText(MESSAGES.getString("ifCheckedAnArmyDialogSelection.toolTip"));

        autoReOrder.setText("Auto ReOrder");
        autoReOrder.setToolTipText(
              MESSAGES.getString("ifCheckedTheSystemWillContinue.toolTip"));

        playerLowerCBoxesPanel.add(autoConnectBox);
        playerLowerCBoxesPanel.add(timeStampBox);
        playerLowerCBoxesPanel.add(viewUnitFluffBox);
        playerLowerCBoxesPanel.add(viewLogoBox);
        playerLowerCBoxesPanel.add(logoBackgroundBox);
        playerLowerCBoxesPanel.add(showChatBox);
        playerLowerCBoxesPanel.add(showPlayerListBox);
        playerLowerCBoxesPanel.add(largeUnitBoxesBox);
        playerLowerCBoxesPanel.add(damageGaugeBox);
        playerLowerCBoxesPanel.add(damageScarsBox);
        playerLowerCBoxesPanel.add(pilotPortraitBox);
        playerLowerCBoxesPanel.add(showExperienceBox);
        if (new ChaosRules(this.client::getServerConfigs).getParts().usesSupportPoints()) {
            playerLowerCBoxesPanel.add(showReputationBox);
        }
        playerLowerCBoxesPanel.add(showRatingBox);
        playerLowerCBoxesPanel.add(showVersionBox);
        playerLowerCBoxesPanel.add(autoScrollBox);
        playerLowerCBoxesPanel.add(muteBox);
        playerLowerCBoxesPanel.add(armyPopUpBox);
        playerLowerCBoxesPanel.add(autoReOrder);

        // lay out the main player panel
        playerPanel.add(playerFieldsWrapper);
        playerPanel.add(playerUpperCBoxesPanel);
        if (this.client.getConfig().isParam("HQTABVISIBLE")) {
            playerPanel.add(statusColorsWrapper);
            playerPanel.add(statusWrapper);
        } else {
            playerPanel.add(new javax.swing.JLabel("\n"));
            playerPanel.add(camoButton);
            camoButton.setAlignmentX(java.awt.Component.CENTER_ALIGNMENT);
            camoButton.setAlignmentY(java.awt.Component.CENTER_ALIGNMENT);
            playerPanel.add(new javax.swing.JLabel("\n"));
        }
        playerPanel.add(sysMessageWrapper);
        playerPanel.add(skinWrapper);
        if (!this.client.getConfig().isParam("HQTABVISIBLE")) {
            playerPanel.add(new javax.swing.JLabel("\n"));
        }
        playerPanel.add(playerLowerCBoxesPanel);

        /*
         * Lay out the Host Setup Panel @ Torren
         */
        javax.swing.JPanel hostPanelWrapper = new javax.swing.JPanel();
        hostPanelWrapper.setLayout(new javax.swing.BoxLayout(hostPanelWrapper, javax.swing.BoxLayout.Y_AXIS));
        javax.swing.JPanel dedInfoPanel = new javax.swing.JPanel(new javax.swing.SpringLayout());

        // fist, the options which are always avaliable. size and comment.
        javax.swing.JLabel genOptHeader = new javax.swing.JLabel("General Options:");
        genOptHeader.setAlignmentX(java.awt.Component.CENTER_ALIGNMENT);

        javax.swing.JPanel genOptSpring = new javax.swing.JPanel(new javax.swing.SpringLayout());

        genOptSpring.add(new javax.swing.JLabel("Max Players:", javax.swing.SwingConstants.TRAILING));
        maxPlayersField.setMaximumSize(newDim);
        maxPlayersField.setToolTipText(MESSAGES.getString("numberOfPlayersAllowedToJoin.toolTip"));
        genOptSpring.add(maxPlayersField);

        genOptSpring.add(new javax.swing.JLabel("Comment:", javax.swing.SwingConstants.TRAILING));
        hostCommentsField.setMaximumSize(newDim);
        hostCommentsField.setToolTipText(MESSAGES.getString("hostComment.toolTip"));
        genOptSpring.add(hostCommentsField);

        /*
         * NOTE: If we were to include GAMEPASSWORD support on the config
         * dialog, this would the the appropriate place to do it. As of July
         * 2006, no server allows players to password protect theis hosts, so
         * inclusion in the GUI would be counter productive. @urgru 7/11/06
         */

        genOptSpring.add(new javax.swing.JLabel("Port:", javax.swing.SwingConstants.TRAILING));
        portField.setMaximumSize(newDim);
        portField.setToolTipText(MESSAGES.getString("thePortWhichWillBeUsed.toolTip"));
        genOptSpring.add(portField);

        javax.swing.JLabel routerPortLabel = new javax.swing.JLabel(MESSAGES.getString("openPortInRouter"),
              javax.swing.SwingConstants.TRAILING);
        routerPortLabel.setLabelFor(routerPortCB);
        genOptSpring.add(routerPortLabel);
        routerPortCB.setToolTipText(MESSAGES.getString("openPortInRouter.toolTip"));
        genOptSpring.add(routerPortCB);

        genOptSpring.add(new javax.swing.JLabel("Socket Timeout:", javax.swing.SwingConstants.TRAILING));
        socketTimeOutField.setMaximumSize(newDim);
        socketTimeOutField.setToolTipText(MESSAGES.getString("thisIsHowLongInMiliseconds.toolTip"));
        genOptSpring.add(socketTimeOutField);

        SpringLayoutHelper.setupSpringGrid(genOptSpring, 2);

        hostPanelWrapper.add(new javax.swing.JLabel("\n"));
        hostPanelWrapper.add(genOptHeader);
        hostPanelWrapper.add(genOptSpring);
        hostPanelWrapper.add(new javax.swing.JLabel("\n"));

        // now, dedicated only options
        javax.swing.JLabel dedicatedServiceHeader = new javax.swing.JLabel("<HTML><body><CENTER><b>" +
                                                                                 "Warning: Do not set or change the options<br>" +
                                                                                 "below unless you want to use this client as<br>" +
                                                                                 "a dedicated host. Options above are general<br>" +
                                                                                 "and may be set any time.</b></CENTER></body></HTML>");
        dedicatedServiceHeader.setForeground(ClientTheme.readable(java.awt.Color.RED, ClientTheme.getBackgroundColor()));
        dedicatedServiceHeader.setAlignmentX(java.awt.Component.CENTER_ALIGNMENT);
        dedicatedServiceHeader.setBorder(javax.swing.BorderFactory.createCompoundBorder(
              ClientTheme.createLineBorder(),
              javax.swing.BorderFactory.createEmptyBorder(4, 5, 4, 5)));
        hostPanelWrapper.add(dedicatedServiceHeader);
        hostPanelWrapper.add(new javax.swing.JLabel("\n"));

        enableDedicatedServerCB.setText("Convert client To Dedicated Host");
        enableDedicatedServerCB.setToolTipText(
              MESSAGES.getString("warningOnlyCheckThisBoxIf.toolTip"));
        enableDedicatedServerCB.setAlignmentX(java.awt.Component.CENTER_ALIGNMENT);

        dedInfoPanel.add(new javax.swing.JLabel("Dedicated Name:", javax.swing.SwingConstants.TRAILING));
        nameField.setMaximumSize(newDim);
        nameField.setToolTipText(MESSAGES.getString("nameOfYourDedicatedHost.toolTip"));
        dedInfoPanel.add(nameField);

        dedInfoPanel.add(new javax.swing.JLabel("Restart Games:", javax.swing.SwingConstants.TRAILING));
        restartField.setMaximumSize(newDim);
        restartField.setToolTipText(MESSAGES.getString("numberOfGamesToBePlayed.toolTip"));
        dedInfoPanel.add(restartField);

        dedInfoPanel.add(new javax.swing.JLabel("Ded Owners:", javax.swing.SwingConstants.TRAILING));
        ownersField.setMaximumSize(newDim);
        ownersField.setToolTipText(
              MESSAGES.getString("listOfPeopleSperatedByThat.toolTip"));
        dedInfoPanel.add(ownersField);

        dedInfoPanel.add(new javax.swing.JLabel("Memory:", javax.swing.SwingConstants.TRAILING));
        memoryField.setMaximumSize(newDim);
        memoryField.setToolTipText(
              MESSAGES.getString("theMaximumAmountOfMemoryIn.toolTip"));
        dedInfoPanel.add(memoryField);

        // run the spring layout
        SpringLayoutHelper.setupSpringGrid(dedInfoPanel, 2);
        hostPanelWrapper.add(enableDedicatedServerCB);
        hostPanelWrapper.add(dedInfoPanel);
        dedicatedHostPanel.add(hostPanelWrapper);

        /*
         * Format the CHAT panel. Box Layout w/ 3 sections. Top pane handles
         * ignores. Middle pane hadles "Include in Main" options. Mail options
         * (last sender, last receiver) added direct to the box layout as radio
         * buttons.
         */
        // set up the box layout
        // chatPanel.setLayout(new BoxLayout(chatPanel,BoxLayout.Y_AXIS));
        javax.swing.JPanel chatPanelWrapper = new javax.swing.JPanel();
        chatPanelWrapper.setLayout(new javax.swing.BoxLayout(chatPanelWrapper, javax.swing.BoxLayout.Y_AXIS));

        // make the sub panels.
        javax.swing.JPanel ignorePanel = new javax.swing.JPanel(new javax.swing.SpringLayout());
        javax.swing.JPanel inMainPanel = new javax.swing.JPanel();// put check boxes in a grid
        javax.swing.JPanel mailDirectionPanel = new javax.swing.JPanel();
        javax.swing.JPanel miscChatBoxesPanel = new javax.swing.JPanel();

        // the ignore boxes, spring layout
        ignorePanel.add(new javax.swing.JLabel("Ignore in Main:", javax.swing.SwingConstants.TRAILING));
        ignorePanel.add(ignorePublicField);

        ignorePanel.add(new javax.swing.JLabel("Ignore in House:", javax.swing.SwingConstants.TRAILING));
        ignorePanel.add(ignoreHouseField);

        ignorePanel.add(new javax.swing.JLabel("Ignore in Private:", javax.swing.SwingConstants.TRAILING));
        ignorePanel.add(ignorePrivateField);

        ignorePanel.add(new javax.swing.JLabel("Keywords:", javax.swing.SwingConstants.TRAILING));
        ignorePanel.add(keywordsField);
        keywordsField.setToolTipText(
              MESSAGES.getString("enterWordsOrPhrasesYouWant.toolTip"));

        ignorePanel.add(new javax.swing.JLabel("Challenge Text:", javax.swing.SwingConstants.TRAILING));
        ignorePanel.add(challengeStringField);
        challengeStringField.setToolTipText(MESSAGES.getString("theStringTextWhichPrecedesAuto.toolTip"));

        ignorePanel.add(new javax.swing.JLabel("Max Mail Text:", javax.swing.SwingConstants.TRAILING));
        ignorePanel.add(maxMailTabStringField);
        maxMailTabStringField.setToolTipText(
              MESSAGES.getString("ifSomeoneTriesToMailYou.toolTip"));

        ignorePanel.add(new javax.swing.JLabel("Max Mail Tabs:", javax.swing.SwingConstants.TRAILING));
        ignorePanel.add(maxNumberOfMailTabsField);
        maxNumberOfMailTabsField.setToolTipText(
              MESSAGES.getString("thisIsTheMaximumNumberOf.toolTip"));

        // run the spring layout
        SpringLayoutHelper.setupSpringGrid(ignorePanel, 2);

        javax.swing.JLabel intoMainHeader = new javax.swing.JLabel("Content from selected tabs shows in Main Channel:");
        intoMainHeader.setAlignmentX(java.awt.Component.CENTER_ALIGNMENT);

        // the in-main-and-tab options
        hmInMainBox.setText("House");
        pmInMainBox.setText("Private");
        sysLogInMainBox.setText("System");
        miscInMainBox.setText("Misc.");
        RPGInMainBox.setText("RP");
        inMainPanel.add(hmInMainBox);
        inMainPanel.add(pmInMainBox);
        inMainPanel.add(sysLogInMainBox);
        inMainPanel.add(miscInMainBox);
        inMainPanel.add(RPGInMainBox);

        // private message options
        javax.swing.JLabel mailDirectionHeader = new javax.swing.JLabel("Private Message Options:");
        mailDirectionHeader.setAlignmentX(java.awt.Component.CENTER_ALIGNMENT);
        pmReplyToSender.setText("To Last Sender");
        pmReplyToReciever.setText("To Last Recipient");
        pmUseMultipleTabs.setText("Use Multiple Mail Tabs");
        pmUseMultipleTabs.setToolTipText(MESSAGES.getString("checkThisToHaveAMail.toolTip"));

        mailDirectionPanel.add(pmReplyToSender);
        mailDirectionPanel.add(pmReplyToReciever);
        mailDirectionPanel.add(pmUseMultipleTabs);

        // set up the chat color combo box
        comboDim.setSize(getComboBoxSize(playerChatColorComboBox));

        javax.swing.JLabel chatNameColorHeader = new javax.swing.JLabel("Chat Name Color Modes:");
        chatNameColorHeader.setAlignmentX(java.awt.Component.CENTER_ALIGNMENT);
        playerChatColorComboBox.setAlignmentX(java.awt.Component.CENTER_ALIGNMENT);
        playerChatColorComboBox.setMaximumSize(comboDim);

        // emote option
        colorEmotesBox.setText("Color Emotes");
        colorEmotesBox.setToolTipText(MESSAGES.getString("ifCheckedNamesInMeS.toolTip"));

        showEnterExitBox.setText("Enter & Exit");
        showEnterExitBox.setToolTipText(MESSAGES.getString("uncheckToSuppressEnterAndExit.toolTip"));

        blockImagesBox.setText("Block Images");
        blockImagesBox.setToolTipText(MESSAGES.getString("ifCheckedImagesInFactionPrivate.toolTip"));

        mapOnClickBox.setText("Click to Map");
        mapOnClickBox.setToolTipText(MESSAGES.getString("ifCheckedClickingPlanetNameLinks.toolTip"));

        // set up the chat tab combo box
        comboDim.setSize(getComboBoxSize(playerMessageTabComboBox));

        javax.swing.JLabel playerMessageTabHeader = new javax.swing.JLabel("Tick Info Tab:");
        playerMessageTabHeader.setAlignmentX(java.awt.Component.CENTER_ALIGNMENT);
        playerMessageTabComboBox.setAlignmentX(java.awt.Component.CENTER_ALIGNMENT);
        playerMessageTabComboBox.setMaximumSize(comboDim);

        miscChatBoxesPanel.add(colorEmotesBox);
        miscChatBoxesPanel.add(showEnterExitBox);
        miscChatBoxesPanel.add(blockImagesBox);
        miscChatBoxesPanel.add(mapOnClickBox);

        // add to the primary panel
        chatPanelWrapper.add(ignorePanel);
        chatPanelWrapper.add(new javax.swing.JLabel("\n"));
        chatPanelWrapper.add(intoMainHeader);
        chatPanelWrapper.add(inMainPanel);
        chatPanelWrapper.add(new javax.swing.JLabel("\n"));
        chatPanelWrapper.add(mailDirectionHeader);
        chatPanelWrapper.add(mailDirectionPanel);
        chatPanelWrapper.add(new javax.swing.JLabel("\n"));
        chatPanelWrapper.add(chatNameColorHeader);
        chatPanelWrapper.add(playerChatColorComboBox);
        chatPanelWrapper.add(new javax.swing.JLabel("\n"));
        chatPanelWrapper.add(invertChatColors);
        chatPanelWrapper.add(new javax.swing.JLabel("\n"));
        chatPanelWrapper.add(miscChatBoxesPanel);
        chatPanelWrapper.add(playerMessageTabHeader);
        chatPanelWrapper.add(playerMessageTabComboBox);

        chatPanel.add(chatPanelWrapper);

        /*
         * Format the SOUND panel. File paths and Enable/Disable options for all
         * sounds.
         */
        javax.swing.JPanel soundPanelWrapper = new javax.swing.JPanel();
        soundPanelWrapper.setLayout(new javax.swing.BoxLayout(soundPanelWrapper, javax.swing.BoxLayout.Y_AXIS));
        javax.swing.JPanel soundFieldsPanel = new javax.swing.JPanel(new javax.swing.SpringLayout());
        javax.swing.JPanel soundCBoxPanel = new javax.swing.JPanel(new javax.swing.SpringLayout());

        // sound paths
        soundFieldsPanel.add(new javax.swing.JLabel(""));
        soundFieldsPanel.add(new javax.swing.JLabel("Sound Files:", javax.swing.SwingConstants.CENTER));
        soundFieldsPanel.add(new javax.swing.JLabel("Enabled:", javax.swing.SwingConstants.CENTER));

        soundFieldsPanel.add(new javax.swing.JLabel("Attacked:", javax.swing.SwingConstants.TRAILING));
        soundFieldsPanel.add(soundOnAttackField);
        enableSoundOnAttack.setHorizontalAlignment(javax.swing.SwingConstants.CENTER);
        soundFieldsPanel.add(enableSoundOnAttack);

        soundFieldsPanel.add(new javax.swing.JLabel("Called:", javax.swing.SwingConstants.TRAILING));
        soundFieldsPanel.add(soundOnCallField);
        enableSoundOnCall.setHorizontalAlignment(javax.swing.SwingConstants.CENTER);
        soundFieldsPanel.add(enableSoundOnCall);

        soundFieldsPanel.add(new javax.swing.JLabel("Keyword:", javax.swing.SwingConstants.TRAILING));
        soundFieldsPanel.add(soundOnKeywordField);
        enableSoundOnKeyword.setHorizontalAlignment(javax.swing.SwingConstants.CENTER);
        soundFieldsPanel.add(enableSoundOnKeyword);

        soundFieldsPanel.add(new javax.swing.JLabel("Message:", javax.swing.SwingConstants.TRAILING));
        soundFieldsPanel.add(soundOnMessageField);
        enableSoundOnMessage.setHorizontalAlignment(javax.swing.SwingConstants.CENTER);
        soundFieldsPanel.add(enableSoundOnMessage);

        soundFieldsPanel.add(new javax.swing.JLabel("BM Win:", javax.swing.SwingConstants.TRAILING));
        soundFieldsPanel.add(soundOnBMWinField);
        enableSoundOnBMWin.setHorizontalAlignment(javax.swing.SwingConstants.CENTER);
        soundFieldsPanel.add(enableSoundOnBMWin);

        soundFieldsPanel.add(new javax.swing.JLabel("Activate:", javax.swing.SwingConstants.TRAILING));
        soundFieldsPanel.add(soundOnActivateField);
        enableSoundOnActivate.setHorizontalAlignment(javax.swing.SwingConstants.CENTER);
        soundFieldsPanel.add(enableSoundOnActivate);

        soundFieldsPanel.add(new javax.swing.JLabel("Deactivate:", javax.swing.SwingConstants.TRAILING));
        soundFieldsPanel.add(soundOnDeactivateField);
        enableSoundOnDeactivate.setHorizontalAlignment(javax.swing.SwingConstants.CENTER);
        soundFieldsPanel.add(enableSoundOnDeactivate);

        soundFieldsPanel.add(new javax.swing.JLabel("Enemy Detected:", javax.swing.SwingConstants.TRAILING));
        soundFieldsPanel.add(soundOnEnemyDetectedField);
        enableSoundOnEnemyDetected.setHorizontalAlignment(javax.swing.SwingConstants.CENTER);
        soundFieldsPanel.add(enableSoundOnEnemyDetected);

        soundFieldsPanel.add(new javax.swing.JLabel("Exit client:", javax.swing.SwingConstants.TRAILING));
        soundFieldsPanel.add(soundOnExitClientField);
        enableSoundOnExitClient.setHorizontalAlignment(javax.swing.SwingConstants.CENTER);
        soundFieldsPanel.add(enableSoundOnExitClient);

        soundFieldsPanel.add(new javax.swing.JLabel("Menu Popup:", javax.swing.SwingConstants.TRAILING));
        soundFieldsPanel.add(soundOnMenuPopupField);
        enableSoundOnMenuPopup.setHorizontalAlignment(javax.swing.SwingConstants.CENTER);
        soundFieldsPanel.add(enableSoundOnMenuPopup);

        soundFieldsPanel.add(new javax.swing.JLabel("Menu:", javax.swing.SwingConstants.TRAILING));
        soundFieldsPanel.add(soundOnMenuField);
        enableSoundOnMenu.setHorizontalAlignment(javax.swing.SwingConstants.CENTER);
        soundFieldsPanel.add(enableSoundOnMenu);

        // run the spring layout
        SpringLayoutHelper.setupSpringGrid(soundFieldsPanel, 3);

        // set up additional checkboxes
        systemMessageKeyword.setText("Check System Messages for Keywords");
        systemMessageKeyword.setToolTipText(MESSAGES.getString("ifEnabledAllTextInAll.toolTip"));
        soundCBoxPanel.add(systemMessageKeyword);

        SpringLayoutHelper.setupSpringGrid(soundCBoxPanel, 1, 1);

        // add to primary panel
        soundPanelWrapper.add(soundFieldsPanel);
        soundPanelWrapper.add(soundCBoxPanel);
        soundPanel.add(soundPanelWrapper);

        /*
         * HUD Panel Check boxes are used to display everything.
         */
        javax.swing.JPanel mainHUDSpring = new javax.swing.JPanel(new javax.swing.SpringLayout());

        mainHUDSpring.add(new javax.swing.JLabel(" "));
        mainHUDSpring.add(new javax.swing.JLabel("<html>Left<br>Column:</html>"));
        mainHUDSpring.add(new javax.swing.JLabel("<html>Right<br>Column:</html>"));

        mainHUDSpring.add(new javax.swing.JLabel("Dynamic"));
        mainHUDSpring.add(leftColumnDynamicCB);
        mainHUDSpring.add(rightColumnDynamicCB);

        mainHUDSpring.add(new javax.swing.JLabel("<html><u>Status Groups</u></html>"));
        mainHUDSpring.add(new javax.swing.JLabel(" "));
        mainHUDSpring.add(new javax.swing.JLabel(" "));

        mainHUDSpring.add(new javax.swing.JLabel("Pilot & Eject"));
        mainHUDSpring.add(leftPilotEjectCB);
        mainHUDSpring.add(rightPilotEjectCB);

        mainHUDSpring.add(new javax.swing.JLabel("Repair / Maintanence"));
        mainHUDSpring.add(leftRepairCB);
        mainHUDSpring.add(rightRepairCB);

        mainHUDSpring.add(new javax.swing.JLabel("Engine"));
        mainHUDSpring.add(leftEngineCB);
        mainHUDSpring.add(rightEngineCB);

        mainHUDSpring.add(new javax.swing.JLabel("Equipment"));
        mainHUDSpring.add(leftEquipmentCB);
        mainHUDSpring.add(rightEquipmentCB);

        mainHUDSpring.add(new javax.swing.JLabel("Armor & Structure"));
        mainHUDSpring.add(leftArmorCB);
        mainHUDSpring.add(rightArmorCB);

        mainHUDSpring.add(new javax.swing.JLabel("Ammunition"));
        mainHUDSpring.add(leftAmmoCB);
        mainHUDSpring.add(rightAmmoCB);

        mainHUDSpring.add(new javax.swing.JLabel("Commander"));
        mainHUDSpring.add(leftCommanderCB);
        mainHUDSpring.add(rightCommanderCB);

        // Set up the springs
        SpringLayoutHelper.setupSpringGrid(mainHUDSpring, 3);

        unitHUDLayoutPanel.add(mainHUDSpring);

        /*
         * Format the TAB VISIBILITY panel. Uses Spring Layout for the
         * Top/Bottom and Vis/Invis options. Box Layout w/ embedded flow layouts
         * for the to-main options. Dummy check boxes are created in the Top
         * column for the chat tabs which are only avaliable in the lower pane.
         * A NEW dummy must be created for each, as the formatter blows up if
         * the same dummy is used multiple times. Example of the layout:
         * Visible: Top Panel: Headquarters [] []
         */
        javax.swing.JPanel tabVisibilitySpring = new javax.swing.JPanel(new javax.swing.SpringLayout());

        tabVisibilitySpring.add(new javax.swing.JLabel(""));
        tabVisibilitySpring.add(new javax.swing.JLabel(" Visible:  ", javax.swing.SwingConstants.CENTER));// extra
        // spaces
        // are
        // for
        // formatting.
        tabVisibilitySpring.add(new javax.swing.JLabel("Top Panel:", javax.swing.SwingConstants.CENTER));

        tabVisibilitySpring.add(new javax.swing.JLabel("Headquarters:", javax.swing.SwingConstants.TRAILING));
        hqTabVisBox.setHorizontalAlignment(javax.swing.SwingConstants.CENTER);
        hqTabonTopBox.setHorizontalAlignment(javax.swing.SwingConstants.CENTER);
        tabVisibilitySpring.add(hqTabVisBox);
        tabVisibilitySpring.add(hqTabonTopBox);

        tabVisibilitySpring.add(new javax.swing.JLabel(MESSAGES.getString("personnelTab.label"), javax.swing.SwingConstants.TRAILING));
        personnelTabVisBox.setHorizontalAlignment(javax.swing.SwingConstants.CENTER);
        personnelTabOnTopBox.setHorizontalAlignment(javax.swing.SwingConstants.CENTER);
        tabVisibilitySpring.add(personnelTabVisBox);
        tabVisibilitySpring.add(personnelTabOnTopBox);

        tabVisibilitySpring.add(new javax.swing.JLabel("Black Market:", javax.swing.SwingConstants.TRAILING));
        bmTabVisBox.setHorizontalAlignment(javax.swing.SwingConstants.CENTER);
        bmTabonTopBox.setHorizontalAlignment(javax.swing.SwingConstants.CENTER);
        tabVisibilitySpring.add(bmTabVisBox);
        tabVisibilitySpring.add(bmTabonTopBox);

        if (Boolean.parseBoolean(this.client.getServerConfigs("UsePartsBlackMarket"))) {
            tabVisibilitySpring.add(new javax.swing.JLabel("Parts Market:", javax.swing.SwingConstants.TRAILING));
            bmeTabVisBox.setHorizontalAlignment(javax.swing.SwingConstants.CENTER);
            bmeTabonTopBox.setHorizontalAlignment(javax.swing.SwingConstants.CENTER);
            tabVisibilitySpring.add(bmeTabVisBox);
            tabVisibilitySpring.add(bmeTabonTopBox);
        }

        tabVisibilitySpring.add(new javax.swing.JLabel("House Status:", javax.swing.SwingConstants.TRAILING));
        hsTabVisBox.setHorizontalAlignment(javax.swing.SwingConstants.CENTER);
        hsTabonTopBox.setHorizontalAlignment(javax.swing.SwingConstants.CENTER);
        tabVisibilitySpring.add(hsTabVisBox);
        tabVisibilitySpring.add(hsTabonTopBox);

        tabVisibilitySpring.add(new javax.swing.JLabel("Battles:", javax.swing.SwingConstants.TRAILING));
        batTabVisBox.setHorizontalAlignment(javax.swing.SwingConstants.CENTER);
        batTabonTopBox.setHorizontalAlignment(javax.swing.SwingConstants.CENTER);
        tabVisibilitySpring.add(batTabVisBox);
        tabVisibilitySpring.add(batTabonTopBox);

        tabVisibilitySpring.add(new javax.swing.JLabel("Map:", javax.swing.SwingConstants.TRAILING));
        mapTabVisBox.setHorizontalAlignment(javax.swing.SwingConstants.CENTER);
        mapTabonTopBox.setHorizontalAlignment(javax.swing.SwingConstants.CENTER);
        tabVisibilitySpring.add(mapTabVisBox);
        tabVisibilitySpring.add(mapTabonTopBox);

        tabVisibilitySpring.add(new javax.swing.JLabel(MESSAGES.getString("mainChannelTab.label"), javax.swing.SwingConstants.TRAILING));
        mcTabVisBox.setEnabled(false);
        mcTabVisBox.setHorizontalAlignment(javax.swing.SwingConstants.CENTER);
        mcTabOnTopBox.setHorizontalAlignment(javax.swing.SwingConstants.CENTER);
        tabVisibilitySpring.add(mcTabVisBox);
        tabVisibilitySpring.add(mcTabOnTopBox);

        tabVisibilitySpring.add(new javax.swing.JLabel("House Channel:", javax.swing.SwingConstants.TRAILING));
        hmTabVisBox.setHorizontalAlignment(javax.swing.SwingConstants.CENTER);
        tabVisibilitySpring.add(hmTabVisBox);
        hmTabOnTopBox.setHorizontalAlignment(javax.swing.SwingConstants.CENTER);
        tabVisibilitySpring.add(hmTabOnTopBox);

        tabVisibilitySpring.add(new javax.swing.JLabel("Role Play:", javax.swing.SwingConstants.TRAILING));
        RPGTabVisBox.setHorizontalAlignment(javax.swing.SwingConstants.CENTER);
        tabVisibilitySpring.add(RPGTabVisBox);
        RPGTabOnTopBox.setHorizontalAlignment(javax.swing.SwingConstants.CENTER);
        tabVisibilitySpring.add(RPGTabOnTopBox);

        tabVisibilitySpring.add(new javax.swing.JLabel("Private Channel:", javax.swing.SwingConstants.TRAILING));
        pmTabVisBox.setHorizontalAlignment(javax.swing.SwingConstants.CENTER);
        tabVisibilitySpring.add(pmTabVisBox);
        pmTabOnTopBox.setHorizontalAlignment(javax.swing.SwingConstants.CENTER);
        tabVisibilitySpring.add(pmTabOnTopBox);

        tabVisibilitySpring.add(new javax.swing.JLabel("Personal Log:", javax.swing.SwingConstants.TRAILING));
        pLogTabVisBox.setHorizontalAlignment(javax.swing.SwingConstants.CENTER);
        tabVisibilitySpring.add(pLogTabVisBox);
        pLogTabOnTopBox.setHorizontalAlignment(javax.swing.SwingConstants.CENTER);
        tabVisibilitySpring.add(pLogTabOnTopBox);

        tabVisibilitySpring.add(new javax.swing.JLabel("System Log:", javax.swing.SwingConstants.TRAILING));
        sysLogTabVisBox.setHorizontalAlignment(javax.swing.SwingConstants.CENTER);
        tabVisibilitySpring.add(sysLogTabVisBox);
        sysLogTabOnTopBox.setHorizontalAlignment(javax.swing.SwingConstants.CENTER);
        tabVisibilitySpring.add(sysLogTabOnTopBox);

        tabVisibilitySpring.add(new javax.swing.JLabel("Miscellaneous:", javax.swing.SwingConstants.TRAILING));
        miscTabVisBox.setHorizontalAlignment(javax.swing.SwingConstants.CENTER);
        tabVisibilitySpring.add(miscTabVisBox);
        miscTabOnTopBox.setHorizontalAlignment(javax.swing.SwingConstants.CENTER);
        tabVisibilitySpring.add(miscTabOnTopBox);

        tabVisibilitySpring.add(new javax.swing.JLabel("Rules:", javax.swing.SwingConstants.TRAILING)); //@salient
        rulesTabVisBox.setHorizontalAlignment(javax.swing.SwingConstants.CENTER);
        rulesTabonTopBox.setHorizontalAlignment(javax.swing.SwingConstants.CENTER);
        tabVisibilitySpring.add(rulesTabVisBox);
        tabVisibilitySpring.add(rulesTabonTopBox);

        // Set up the springs
        SpringLayoutHelper.setupSpringGrid(tabVisibilitySpring, 3);

        // assemble final layout
        javax.swing.JPanel tabVisBox = new javax.swing.JPanel();
        tabVisBox.setLayout(new javax.swing.BoxLayout(tabVisBox, javax.swing.BoxLayout.Y_AXIS));
        tabVisBox.add(tabVisibilitySpring);
        tabVisBox.add(new javax.swing.JLabel("\n"));
        tabVisibilityPanel.add(tabVisBox);

        /*
         * Format the TABNAMING panel. Example of the layout: Name Displayed:
         * Shortcut: Headquarters: Headquarters H
         */

        // add the header
        javax.swing.JPanel tabNamingSpring = new javax.swing.JPanel(new javax.swing.SpringLayout());
        javax.swing.JPanel tabNamingBox = new javax.swing.JPanel();
        tabNamingBox.setLayout(new javax.swing.BoxLayout(tabNamingBox, javax.swing.BoxLayout.Y_AXIS));
        tabNamingBox.add(tabNamingSpring);
        tabNamingPanel.add(tabNamingBox);

        tabNamingSpring.add(new javax.swing.JLabel(""));
        tabNamingSpring.add(new javax.swing.JLabel("Name Displayed:", javax.swing.SwingConstants.CENTER));
        tabNamingSpring.add(new javax.swing.JLabel("Key:", javax.swing.SwingConstants.CENTER));

        tabNamingSpring.add(new javax.swing.JLabel("Headquarters:", javax.swing.SwingConstants.TRAILING));
        // hqTabNameField.setMaximumSize(newDim);
        // hqTabNameField.setMaximumSize(newDim);
        tabNamingSpring.add(hqTabNameField);
        tabNamingSpring.add(hqTabMnemonicField);

        tabNamingSpring.add(new javax.swing.JLabel(MESSAGES.getString("personnelTab.label"), javax.swing.SwingConstants.TRAILING));
        tabNamingSpring.add(personnelTabNameField);
        tabNamingSpring.add(personnelTabMnemonicField);

        tabNamingSpring.add(new javax.swing.JLabel("Black Market:", javax.swing.SwingConstants.TRAILING));
        // bmTabNameField.setMaximumSize(newDim);
        // bmTabMnemonicField.setMaximumSize(newDim);
        tabNamingSpring.add(bmTabNameField);
        tabNamingSpring.add(bmTabMnemonicField);

        tabNamingSpring.add(new javax.swing.JLabel("House Status:", javax.swing.SwingConstants.TRAILING));
        // hsTabNameField.setMaximumSize(newDim);
        // hsTabMnemonicField.setMaximumSize(newDim);
        tabNamingSpring.add(hsTabNameField);
        tabNamingSpring.add(hsTabMnemonicField);

        tabNamingSpring.add(new javax.swing.JLabel("Battles:", javax.swing.SwingConstants.TRAILING));
        // batTabNameField.setMaximumSize(newDim);
        // batTabMnemonicField.setMaximumSize(newDim);
        tabNamingSpring.add(batTabNameField);
        tabNamingSpring.add(batTabMnemonicField);

        tabNamingSpring.add(new javax.swing.JLabel("Map:", javax.swing.SwingConstants.TRAILING));
        // mapTabNameField.setMaximumSize(newDim);
        // mapTabMnemonicField.setMaximumSize(newDim);
        tabNamingSpring.add(mapTabNameField);
        tabNamingSpring.add(mapTabMnemonicField);

        tabNamingSpring.add(new javax.swing.JLabel("Main Channel:", javax.swing.SwingConstants.TRAILING));
        // mcTabNameField.setMaximumSize(newDim);
        // mcTabMnemonicField.setMaximumSize(newDim);
        tabNamingSpring.add(mcTabNameField);
        tabNamingSpring.add(mcTabMnemonicField);

        tabNamingSpring.add(new javax.swing.JLabel("House Channel:", javax.swing.SwingConstants.TRAILING));
        // hmTabNameField.setMaximumSize(newDim);
        // hmTabMnemonicField.setMaximumSize(newDim);
        tabNamingSpring.add(hmTabNameField);
        tabNamingSpring.add(hmTabMnemonicField);

        tabNamingSpring.add(new javax.swing.JLabel("Private Channel:", javax.swing.SwingConstants.TRAILING));
        // pmTabNameField.setMaximumSize(newDim);
        // pmTabMnemonicField.setMaximumSize(newDim);
        tabNamingSpring.add(pmTabNameField);
        tabNamingSpring.add(pmTabMnemonicField);

        tabNamingSpring.add(new javax.swing.JLabel("Personal Log:", javax.swing.SwingConstants.TRAILING));
        // pLogTabNameField.setMaximumSize(newDim);
        // pLogTabMnemonicField.setMaximumSize(newDim);
        tabNamingSpring.add(pLogTabNameField);
        tabNamingSpring.add(pLogTabMnemonicField);

        tabNamingSpring.add(new javax.swing.JLabel("System Log:", javax.swing.SwingConstants.TRAILING));
        // sysLogTabNameField.setMaximumSize(newDim);
        // sysLogTabMnemonicField.setMaximumSize(newDim);
        tabNamingSpring.add(sysLogTabNameField);
        tabNamingSpring.add(sysLogTabMnemonicField);

        tabNamingSpring.add(new javax.swing.JLabel("Miscellaneous:", javax.swing.SwingConstants.TRAILING));
        tabNamingSpring.add(miscTabNameField);
        tabNamingSpring.add(miscTabMnemonicField);

        tabNamingSpring.add(new javax.swing.JLabel("Role Play:", javax.swing.SwingConstants.TRAILING));
        tabNamingSpring.add(RPGTabNameField);
        tabNamingSpring.add(RPGTabMnemonicField);

        if (Boolean.parseBoolean(this.client.getServerConfigs("UsePartsBlackMarket"))) {
            tabNamingSpring.add(new javax.swing.JLabel("Parts Market:", javax.swing.SwingConstants.TRAILING));
            tabNamingSpring.add(bmeTabNameField);
            tabNamingSpring.add(bmeTabMnemonicField);
        }

        tabNamingSpring.add(new javax.swing.JLabel("Rules:", javax.swing.SwingConstants.TRAILING)); //@salient
        tabNamingSpring.add(rulesTabNameField);
        tabNamingSpring.add(rulesTabMnemonicField);

        // Set up the actual layout
        SpringLayoutHelper.setupSpringGrid(tabNamingSpring, 3);

        /*
         * Construct a function key binding panel. Least complex panel. Woo =)
         */
        keyBindPanel.setLayout(new javax.swing.BoxLayout(keyBindPanel, javax.swing.BoxLayout.Y_AXIS));
        javax.swing.JPanel keySpringPanel = new javax.swing.JPanel(new javax.swing.SpringLayout());

        // contruct a brief note explaining how the binds work.
        javax.swing.JLabel keyBindHeader1 = new javax.swing.JLabel("Function keys can be configured to run");
        javax.swing.JLabel keyBindHeader2 = new javax.swing.JLabel("commands. /client is prepended to the strings.");
        keyBindHeader1.setAlignmentX(java.awt.Component.CENTER_ALIGNMENT);
        keyBindHeader2.setAlignmentX(java.awt.Component.CENTER_ALIGNMENT);

        keySpringPanel.add(new javax.swing.JLabel("F1:", javax.swing.SwingConstants.TRAILING));
        f1Field.setMaximumSize(newDim);
        keySpringPanel.add(f1Field);

        keySpringPanel.add(new javax.swing.JLabel("F2:", javax.swing.SwingConstants.TRAILING));
        f2Field.setMaximumSize(newDim);
        keySpringPanel.add(f2Field);

        keySpringPanel.add(new javax.swing.JLabel("F3:", javax.swing.SwingConstants.TRAILING));
        f3Field.setMaximumSize(newDim);
        keySpringPanel.add(f3Field);

        keySpringPanel.add(new javax.swing.JLabel("F4:", javax.swing.SwingConstants.TRAILING));
        f4Field.setMaximumSize(newDim);
        keySpringPanel.add(f4Field);

        keySpringPanel.add(new javax.swing.JLabel("F5:", javax.swing.SwingConstants.TRAILING));
        f5Field.setMaximumSize(newDim);
        keySpringPanel.add(f5Field);

        // Set up the actual layout
        SpringLayoutHelper.setupSpringGrid(keySpringPanel, 5, 2);
        keyBindPanel.add(keyBindHeader1);
        keyBindPanel.add(keyBindHeader2);
        keyBindPanel.add(keySpringPanel);

        /*
         * ADD THE NEWLY FORMATTED PANELS AS TABS Because I'm a dolt, some of
         * the tabs formatted above are embedded within JPanels with flow
         * layouts. This makes them center, instead of aligning left.
         */
        javax.swing.JPanel tabVisWrapper = new javax.swing.JPanel();
        tabVisWrapper.add(tabVisibilityPanel);

        /*
         * Developer options panel.  First, a warning.
         */
        devPanel.setLayout(new VerticalLayout(5));

        javax.swing.JPanel panel = new javax.swing.JPanel();
        javax.swing.JLabel warning = new javax.swing.JLabel();
        warning.setText("Please don't check these unless you know what you are doing.");
        panel.setBorder(javax.swing.BorderFactory.createTitledBorder(MESSAGES.getString("warning.title")));
        panel.add(warning);
        devPanel.add(panel);

        panel = new javax.swing.JPanel();
        panel.setLayout(new javax.swing.SpringLayout());
        panel.setBorder(javax.swing.BorderFactory.createTitledBorder(MESSAGES.getString("testOptions.title")));
        panel.add(new javax.swing.JLabel("Test Build Table Viewer", javax.swing.SwingConstants.TRAILING));
        panel.add(testBuildTableBox);

        SpringLayoutHelper.setupSpringGrid(panel, 2);
        devPanel.add(panel);

        /*
         * Developer options panel.  First, a warning.
         */
        miscPanel.setLayout(new VerticalLayout(5));

        panel = new javax.swing.JPanel();
        warning = new javax.swing.JLabel();
        warning.setText("The place lazy devs cram in their options!");
        panel.setBorder(javax.swing.BorderFactory.createTitledBorder(MESSAGES.getString("miscellaneousOptions.title")));
        panel.add(warning);
        miscPanel.add(panel);

        panel = new javax.swing.JPanel();
        panel.setLayout(new javax.swing.SpringLayout());
        panel.setBorder(javax.swing.BorderFactory.createTitledBorder(MESSAGES.getString("hangar.title")));
        panel.add(new javax.swing.JLabel("Expanded Unit Tool Tips", javax.swing.SwingConstants.TRAILING));
        panel.add(expandedUnitToolTipBox);

        SpringLayoutHelper.setupSpringGrid(panel, 2);
        miscPanel.add(panel);

        ConfigPane.addTab(MESSAGES.getString("user"), null, playerPanel, MESSAGES.getString("playerAndFormattingOptions"));
        ConfigPane.addTab(MESSAGES.getString("chat"), null, chatPanel, MESSAGES.getString("chatAndMessagingOptions"));
        ConfigPane.addTab(MESSAGES.getString("sounds"), null, soundPanel, MESSAGES.getString("soundOptions"));
        ConfigPane.addTab(MESSAGES.getString("hudLayout"), null, unitHUDLayoutPanel, MESSAGES.getString("headsUpDisplayLayout"));
        ConfigPane.addTab(MESSAGES.getString("tabLayout"), null, tabVisWrapper, MESSAGES.getString("tabVisibilityConfigurtion"));
        ConfigPane.addTab(MESSAGES.getString("tabNaming"), null, tabNamingPanel, MESSAGES.getString("tabNameConfiguration"));
        ConfigPane.addTab(MESSAGES.getString("fkeys"), null, keyBindPanel, MESSAGES.getString("functionKeyConfiguration"));
        ConfigPane.addTab(MESSAGES.getString("hostSetup"), null, dedicatedHostPanel, MESSAGES.getString("hostConfiguration"));
        ConfigPane.addTab(MESSAGES.getString("miscellaneous"), null, miscPanel, MESSAGES.getString("miscellaneousOptions.title"));
        ConfigPane.addTab(MESSAGES.getString("developerOptions"), null, devPanel, MESSAGES.getString("developerOptions"));
        ScrollingPages.makeScrollable(ConfigPane);


        // Create the panel that will hold the entire UI
        javax.swing.JPanel mainConfigPanel = new javax.swing.JPanel();

        // Set the user's options
        Object[] options = { okayButton, cancelButton };

        // Create the pane containing the buttons
        pane = new javax.swing.JOptionPane(ConfigPane,
              javax.swing.JOptionPane.PLAIN_MESSAGE,
              javax.swing.JOptionPane.DEFAULT_OPTION,
              null,
              options,
              uNameField);

        // Create the main dialog and set the default button
        dialog = pane.createDialog(mainConfigPanel, windowName);
        dialog.getRootPane().setDefaultButton(okayButton);

        showHexinHQBox.setSelected(this.client.getConfig().isParam("UNITHEX"));
        darkenMapBox.setSelected(this.client.getConfig().isParam("DARKERMAP"));
        bmPreviewImageBox.setSelected(this.client.getConfig().isParam("BMPREVIEWIMAGE"));
        useStatusForIconBox.setSelected(this.client.getConfig().isParam("STATUSINTRAYICON"));
        showUnitTechBaseCheckBox.setSelected(this.client.getConfig().isParam("ShowUnitTechBase"));
        showUnitBaseBVCheckBox.setSelected(this.client.getConfig().isParam("ShowUnitBaseBV"));
        toolTipSpinner.setValue(ToolTipTime.parse(this.client.getConfig().getParam(ToolTipTime.SETTING)));
        hqColumnsField.setText(this.client.getConfig().getParam("UNITAMOUNT"));
        defaultArmyNameField.setText(this.client.getConfig().getParam("DEFAULTARMYNAME"));
        mapOverLayField.setText(this.client.getConfig().getParam("MAPOVERLAYCOLOR"));
        uNameField.setText(this.client.getConfig().getParam("NAME"));
        passwordField.setText(this.client.getConfig().getParam("NAMEPASSWORD"));
        ignorePrivateField.setText(this.client.getConfig().getParam("IGNOREPRIVATE"));
        ignoreHouseField.setText(this.client.getConfig().getParam("IGNOREHOUSE"));
        ignorePublicField.setText(this.client.getConfig().getParam("IGNOREPUBLIC"));
        challengeStringField.setText(this.client.getConfig().getParam("CHALLENGESTRING"));

        maxMailTabStringField.setText(this.client.getConfig().getParam("MAXPMMESSAGE"));
        maxNumberOfMailTabsField.setText(this.client.getConfig().getParam("MAXPMTABS"));

        timeStampBox.setSelected(this.client.getConfig().isParam("TIMESTAMP"));
        viewUnitFluffBox.setSelected(this.client.getConfig().isParam("VIEWFLUFF"));
        viewLogoBox.setSelected(this.client.getConfig().isParam("LOGO"));
        showChatBox.setSelected(this.client.getConfig().isParam("SHOW_CHAT"));
        boolean isOriginallyLarge = this.client.getConfig().isParam(Renderer.LARGE_BOXES_SETTING);
        boolean isGaugeOriginallyVisible = this.client.getConfig().isParam(Renderer.GAUGE_SETTING);
        boolean isScarsOriginallyVisible = this.client.getConfig().isParam(DamageScars.SETTING);
        largeUnitBoxesBox.setSelected(isOriginallyLarge);
        damageGaugeBox.setSelected(isGaugeOriginallyVisible);
        autoScrollBox.setSelected(this.client.getConfig().isParam("AUTOSCROLL"));
        muteBox.setSelected(this.client.getConfig().isParam("DISABLEALLSOUND"));
        logoBackgroundBox.setSelected(this.client.getConfig().isParam("LOGO_BACKGROUND"));
        damageScarsBox.setSelected(this.client.getConfig().isParam(DamageScars.SETTING));
        pilotPortraitBox.setSelected(this.client.getConfig().isParam("SHOW_PILOT_PORTRAIT"));
        showExperienceBox.setSelected(this.client.getConfig().isParam("SHOW_EXPERIENCE"));
        showReputationBox.setSelected(this.client.getConfig().isParam("SHOW_REPUTATION"));
        showRatingBox.setSelected(this.client.getConfig().isParam("SHOW_RATING"));
        showVersionBox.setSelected(this.client.getConfig().isParam(CMainFrame.VERSION_SETTING));
        showPlayerListBox.setSelected(this.client.getConfig().isParam("SHOW_PLAYER_LIST"));
        armyPopUpBox.setSelected(this.client.getConfig().isParam("POPUPONATTACK"));
        autoReOrder.setSelected(this.client.getPlayer().getAutoReorder());
        autoConnectBox.setSelected(this.client.getConfig().isParam("AUTOCONNECT"));
        soundOnCallField.setText(this.client.getConfig().getParam("SOUNDONCALL"));
        soundOnKeywordField.setText(this.client.getConfig().getParam("SOUNDONKEYWORD"));
        soundOnMessageField.setText(this.client.getConfig().getParam("SOUNDONMESSAGE"));
        soundOnAttackField.setText(this.client.getConfig().getParam("SOUNDONATTACK"));
        soundOnBMWinField.setText(this.client.getConfig().getParam("SOUNDONBMWIN"));
        soundOnActivateField.setText(this.client.getConfig().getParam("SOUNDONACTIVATE"));
        soundOnDeactivateField.setText(this.client.getConfig().getParam("SOUNDONDEACTIVATE"));
        soundOnEnemyDetectedField.setText(this.client.getConfig().getParam("SOUNDONENEMYDETECTED"));
        soundOnExitClientField.setText(this.client.getConfig().getParam("SOUNDONEXITCLIENT"));
        soundOnMenuPopupField.setText(this.client.getConfig().getParam("SOUNDONMENUPOPUP"));
        soundOnMenuField.setText(this.client.getConfig().getParam("SOUNDONMENU"));
        keywordsField.setText(this.client.getConfig().getParam("KEYWORDS"));

        statusColorsComboBox.setSelectedItem(originalStatusColors);

        // set the selected Sys Message color scheme
        // sysMessageColorChoices = {"DarkGreen", "Gold", "Indigo", "Navy",
        // "Orange", "Red", "Teal"};
        String sysColor = this.client.getConfigParam("SYSMESSAGECOLOR");
        if (sysColor.equals("#006400")) {// dark green
            sysMessageColorComboBox.setSelectedIndex(0);
        } else if (sysColor.equals("#FFD700")) {// gold
            sysMessageColorComboBox.setSelectedIndex(1);
        } else if (sysColor.equals("#4B0082")) {// indigo
            sysMessageColorComboBox.setSelectedIndex(2);
        } else if (sysColor.equals("navy")) {
            sysMessageColorComboBox.setSelectedIndex(3);
        } else if (sysColor.equals("#FFA500")) {// orange
            sysMessageColorComboBox.setSelectedIndex(4);
        } else if (sysColor.equals("red")) {// red
            sysMessageColorComboBox.setSelectedIndex(5);
        } else if (sysColor.equals("teal")) {
            sysMessageColorComboBox.setSelectedIndex(6);
        } else {
            sysMessageColorComboBox.setSelectedIndex(7);
        }

        // Set the selected theme
        themeComboBox.setSelectedItem(new UITheme(this.client.getConfigParam("LOOKANDFEEL")));
        colorComboBox.setSelectedItem(WindowColor.parse(this.client.getConfigParam(WindowColor.SETTING)));
        styleComboBox.setSelectedItem(WindowStyle.parse(this.client.getConfigParam(WindowStyle.SETTING)));

        // set the chat name color button
        String chatNameColorMode = this.client.getConfigParam("PLAYERCHATCOLORMODE").toLowerCase();
        if (chatNameColorMode.equals("factionname")) {
            playerChatColorComboBox.setSelectedIndex(3);
        } else if (chatNameColorMode.equals("factionadd")) {
            playerChatColorComboBox.setSelectedIndex(2);
        } else if (chatNameColorMode.equals("factionall")) {
            playerChatColorComboBox.setSelectedIndex(1);
        } else {// use the default, player choice
            playerChatColorComboBox.setSelectedIndex(0);
        }

        // set the chat tab mode
        int playerTabMode = Integer.parseInt(this.client.getConfigParam("USERDEFINDMESSAGETAB"));
        switch (playerTabMode) {
            case 3:
                playerMessageTabComboBox.setSelectedIndex(3);
                break;
            case 4:
                playerMessageTabComboBox.setSelectedIndex(2);
                break;
            case 5:
                playerMessageTabComboBox.setSelectedIndex(1);
                break;
            default:
                playerMessageTabComboBox.setSelectedIndex(0);
                break;
        }

        enableSoundOnCall.setSelected(this.client.getConfig().isParam("ENABLECALLSOUND"));
        enableSoundOnMessage.setSelected(this.client.getConfig().isParam("ENABLEMESSAGESOUND"));
        enableSoundOnAttack.setSelected(this.client.getConfig().isParam("ENABLEATTACKSOUND"));
        enableSoundOnKeyword.setSelected(this.client.getConfig().isParam("ENABLEKEYWORDSOUND"));
        enableSoundOnBMWin.setSelected(this.client.getConfig().isParam("ENABLEBMSOUND"));
        enableSoundOnActivate.setSelected(this.client.getConfig().isParam("ENABLEACTIVATESOUND"));
        enableSoundOnDeactivate.setSelected(this.client.getConfig().isParam("ENABLEDEACTIVATESOUND"));
        enableSoundOnEnemyDetected.setSelected(this.client.getConfig().isParam("ENABLEENEMYDETECTEDSOUND"));
        enableSoundOnExitClient.setSelected(this.client.getConfig().isParam("ENABLEEXITCLIENTSOUND"));
        enableSoundOnMenuPopup.setSelected(this.client.getConfig().isParam("ENABLEMENUPOPUPSOUND"));
        enableSoundOnMenu.setSelected(this.client.getConfig().isParam("ENABLEMENUSOUND"));

        systemMessageKeyword.setSelected(this.client.getConfig().isParam("SOUNDSFROMSYSMESSAGES"));
        colorEmotesBox.setSelected(this.client.getConfig().isParam("COLOREDEMOTES"));
        showEnterExitBox.setSelected(this.client.getConfig().isParam("SHOWENTERANDEXIT"));
        blockImagesBox.setSelected(this.client.getConfig().isParam("NOIMGINCHAT"));
        mapOnClickBox.setSelected(this.client.getConfig().isParam("MAPTABONCLICK"));

        invertChatColors.setSelected(this.client.getConfig().isParam("INVERTCHATCOLOR"));

        maxPlayersField.setText(this.client.getConfig().getParam("MAXPLAYERS"));
        hostCommentsField.setText(this.client.getConfig().getParam("COMMENT"));

        hqTabNameField.setText(this.client.getConfig().getParam("HQTABNAME"));
        hqTabMnemonicField.setText(this.client.getConfig().getParam("HQMNEMONIC"));
        hqTabonTopBox.setSelected(this.client.getConfig().isParam("HQINTOPROW"));
        hqTabVisBox.setSelected(this.client.getConfig().isParam("HQTABVISIBLE"));

        personnelTabNameField.setText(this.client.getConfig().getParam("PERSONNELTABNAME"));
        personnelTabMnemonicField.setText(this.client.getConfig().getParam("PERSONNELMNEMONIC"));
        personnelTabOnTopBox.setSelected(this.client.getConfig().isParam("PERSONNELINTOPROW"));
        personnelTabVisBox.setSelected(this.client.getConfig().isParam("PERSONNELTABVISIBLE"));

        rulesTabNameField.setText(this.client.getConfig().getParam("RULESTABNAME")); //@salient
        rulesTabMnemonicField.setText(this.client.getConfig().getParam("RULESMNEMONIC"));
        rulesTabonTopBox.setSelected(this.client.getConfig().isParam("RULESINTOPROW"));
        rulesTabVisBox.setSelected(this.client.getConfig().isParam("RULESTABVISIBLE"));

        hsTabNameField.setText(this.client.getConfig().getParam("HSTATUSTABNAME"));
        hsTabMnemonicField.setText(this.client.getConfig().getParam("HSTATUSMNEMONIC"));
        hsTabonTopBox.setSelected(this.client.getConfig().isParam("HSTATUSINTOPROW"));
        hsTabVisBox.setSelected(this.client.getConfig().isParam("HSTATUSTABVISIBLE"));

        batTabNameField.setText(this.client.getConfig().getParam("BATTLETABNAME"));
        batTabMnemonicField.setText(this.client.getConfig().getParam("BATTLEMNEMONIC"));
        batTabonTopBox.setSelected(this.client.getConfig().isParam("BATTLEINTOPROW"));
        batTabVisBox.setSelected(this.client.getConfig().isParam("BATTLETABVISIBLE"));

        bmTabNameField.setText(this.client.getConfig().getParam("BMTABNAME"));
        bmTabMnemonicField.setText(this.client.getConfig().getParam("BMMNEMONIC"));
        bmTabonTopBox.setSelected(this.client.getConfig().isParam("BMINTOPROW"));
        bmTabVisBox.setSelected(this.client.getConfig().isParam("BMTABVISIBLE"));

        bmeTabNameField.setText(this.client.getConfig().getParam("BMETABNAME"));
        bmeTabMnemonicField.setText(this.client.getConfig().getParam("BMEMNEMONIC"));
        bmeTabonTopBox.setSelected(this.client.getConfig().isParam("BMEINTOPROW"));
        bmeTabVisBox.setSelected(this.client.getConfig().isParam("BMETABVISIBLE"));

        mapTabNameField.setText(this.client.getConfig().getParam("MAPTABNAME"));
        mapTabMnemonicField.setText(this.client.getConfig().getParam("MAPMNEMONIC"));
        mapTabonTopBox.setSelected(this.client.getConfig().isParam("MAPINTOPROW"));
        mapTabVisBox.setSelected(this.client.getConfig().isParam("MAPTABVISIBLE"));

        mcTabOnTopBox.setSelected(this.client.getConfig().isParam("MAINCHANNELINTOPROW"));
        mcTabNameField.setText(this.client.getConfig().getParam("MAINCHANNELTABNAME"));
        mcTabMnemonicField.setText(this.client.getConfig().getParam("MAINCHANNELMNEMONIC"));

        hmTabNameField.setText(this.client.getConfig().getParam("HOUSEMAILTABNAME"));
        hmTabVisBox.setSelected(this.client.getConfig().isParam("HOUSEMAILVISIBLE"));
        hmTabOnTopBox.setSelected(this.client.getConfig().isParam("HOUSEMAILINTOPROW"));
        hmTabMnemonicField.setText(this.client.getConfig().getParam("HOUSEMAILMNEMONIC"));

        pmTabNameField.setText(this.client.getConfig().getParam("PRIVATEMAILTABNAME"));
        pmTabVisBox.setSelected(this.client.getConfig().isParam("PRIVATEMAILVISIBLE"));
        pmTabOnTopBox.setSelected(this.client.getConfig().isParam("PRIVATEMAILINTOPROW"));
        pmTabMnemonicField.setText(this.client.getConfig().getParam("PRIVATEMAILMNEMONIC"));

        pLogTabNameField.setText(this.client.getConfig().getParam("PERSONALLOGTABNAME"));
        pLogTabVisBox.setSelected(this.client.getConfig().isParam("PERSONALLOGVISIBLE"));
        pLogTabOnTopBox.setSelected(this.client.getConfig().isParam("PERSONALLOGINTOPROW"));
        // NOTE: apparent bug -- this loads the Private Mail tab's mnemonic ("PRIVATEMAILMNEMONIC") into the
        // Personal Log mnemonic field, rather than "PERSONALLOGMNEMONIC" (which is what the save logic below
        // writes this field's value back out to). The field displays the wrong initial value on open, though
        // it saves under the correct key.
        pLogTabMnemonicField.setText(this.client.getConfig().getParam("PRIVATEMAILMNEMONIC"));

        sysLogTabNameField.setText(this.client.getConfig().getParam("SYSTEMLOGTABNAME"));
        sysLogTabVisBox.setSelected(this.client.getConfig().isParam("SYSTEMLOGVISIBLE"));
        sysLogTabOnTopBox.setSelected(this.client.getConfig().isParam("SYSTEMLOGINTOPROW"));
        sysLogTabMnemonicField.setText(this.client.getConfig().getParam("SYSTEMLOGMNEMONIC"));

        miscTabNameField.setText(this.client.getConfig().getParam("MISCELLANEOUSTABNAME"));
        miscTabVisBox.setSelected(this.client.getConfig().isParam("MISCELLANEOUSVISIBLE"));
        miscTabOnTopBox.setSelected(this.client.getConfig().isParam("MISCELLANEOUSINTOPROW"));
        miscTabMnemonicField.setText(this.client.getConfig().getParam("MISCELLANEOUSMNEMONIC"));

        RPGTabNameField.setText(this.client.getConfig().getParam("RPGTABNAME"));
        RPGTabVisBox.setSelected(this.client.getConfig().isParam("RPGVISIBLE"));
        RPGTabOnTopBox.setSelected(this.client.getConfig().isParam("RPGINTOPROW"));
        RPGTabMnemonicField.setText(this.client.getConfig().getParam("RPGMNEMONIC"));

        hmInMainBox.setSelected(this.client.getConfig().isParam("MAINCHANNELHM"));
        pmInMainBox.setSelected(this.client.getConfig().isParam("MAINCHANNELPM"));
        sysLogInMainBox.setSelected(this.client.getConfig().isParam("MAINCHANNELSM"));
        miscInMainBox.setSelected(this.client.getConfig().isParam("MAINCHANNELMISC"));
        RPGInMainBox.setSelected(this.client.getConfig().isParam("MAINCHANNELRPG"));

        pmReplyToSender.setSelected(this.client.getConfig().isParam("REPLYTOSENDER"));
        pmReplyToReciever.setSelected(this.client.getConfig().isParam("REPLYTORECEIVER"));
        pmUseMultipleTabs.setSelected(this.client.getConfig().isParam("USEMULTIPLEPM"));

        chatNameColorField.setText(this.client.getConfig().getParam("COLOR"));
        foregroundColorField.setText(this.client.getConfig().getParam("CHATFONTCOLOR"));
        backgroundColorField.setText(this.client.getConfig().getParam("BACKGROUNDCOLOR"));
        chatFontField.setText(this.client.getConfig().getParam("CHATFONTSIZE"));

        f1Field.setText(this.client.getConfig().getParam("F1BIND"));
        f2Field.setText(this.client.getConfig().getParam("F2BIND"));
        f3Field.setText(this.client.getConfig().getParam("F3BIND"));
        f4Field.setText(this.client.getConfig().getParam("F4BIND"));
        f5Field.setText(this.client.getConfig().getParam("F5BIND"));

        // Dedicated Host Tab
        enableDedicatedServerCB.setSelected(this.client.isDedicated());
        portField.setText(this.client.getConfig().getParam("PORT").trim());
        routerPortCB.setSelected(this.client.getConfig().isParam("UPNP"));
        nameField.setText(this.client.getConfig().getParam("NAME").trim());
        restartField.setText(this.client.getConfig().getParam("DEDAUTORESTART").trim());
        ownersField.setText(this.client.getConfig().getParam("DEDICATEDOWNERNAME").trim());
        socketTimeOutField.setText(this.client.getConfig().getParam("SOCKETTIMEOUTDELAY").trim());
        memoryField.setText(this.client.getConfig().getParam("DEDMEMORY").trim());

        pmReplyToSender.setSelected(this.client.getConfig().isParam("REPLYTOSENDER"));

        rightColumnDynamicCB.setSelected(this.client.getConfig().isParam("RIGHTCOLUMNDYNAMIC"));
        rightPilotEjectCB.setSelected(this.client.getConfig().isParam("RIGHTPILOTEJECT"));
        rightRepairCB.setSelected(this.client.getConfig().isParam("RIGHTREPAIR"));
        rightEngineCB.setSelected(this.client.getConfig().isParam("RIGHTENGINE"));
        rightEquipmentCB.setSelected(this.client.getConfig().isParam("RIGHTEQUIPMENT"));
        rightArmorCB.setSelected(this.client.getConfig().isParam("RIGHTARMOR"));
        rightAmmoCB.setSelected(this.client.getConfig().isParam("RIGHTAMMO"));
        rightCommanderCB.setSelected(this.client.getConfig().isParam("RIGHTCOMMANDER"));
        // Left Column
        leftColumnDynamicCB.setSelected(this.client.getConfig().isParam("LEFTCOLUMNDYNAMIC"));
        leftPilotEjectCB.setSelected(this.client.getConfig().isParam("LEFTPILOTEJECT"));
        leftRepairCB.setSelected(this.client.getConfig().isParam("LEFTREPAIR"));
        leftEngineCB.setSelected(this.client.getConfig().isParam("LEFTENGINE"));
        leftEquipmentCB.setSelected(this.client.getConfig().isParam("LEFTEQUIPMENT"));
        leftArmorCB.setSelected(this.client.getConfig().isParam("LEFTARMOR"));
        leftAmmoCB.setSelected(this.client.getConfig().isParam("LEFTAMMO"));
        leftCommanderCB.setSelected(this.client.getConfig().isParam("LEFTCOMMANDER"));

        testBuildTableBox.setSelected(this.client.getConfig().isParam("USETESTBUILDTABLEVIEWER"));
        expandedUnitToolTipBox.setSelected(this.client.getConfig().isParam("EXPANDEDUNITTOOLTIP"));

        // Show the dialog and get the user's input
        dialog.setModal(true);
        ScrollingPages.pack(dialog, ConfigPane);
        dialog.setLocationRelativeTo(this.client.getMainFrame());
        dialog.setVisible(true);

        // The dialog has now closed. pane.getValue() is only set to okayButton/cancelButton by actionPerformed()
        // below; if the user closed the window via the OS close box instead, pane.getValue() remains whatever
        // JOptionPane's default is, which is treated the same as Cancel (falls through to the else branch).
        if (pane.getValue() == okayButton) {

            // OK was pressed: copy every widget's current value back into the client's GUIClientConfig.
            this.client.getConfig().setParam("UNITHEX", Boolean.toString(showHexinHQBox.isSelected()));
            this.client.getConfig().setParam("STATUSINTRAYICON", Boolean.toString(useStatusForIconBox.isSelected()));
            this.client.getConfig()
                  .setParam("ShowUnitTechBase", Boolean.toString(showUnitTechBaseCheckBox.isSelected()));
            this.client.getConfig().setParam("ShowUnitBaseBV", Boolean.toString(showUnitBaseBVCheckBox.isSelected()));
            this.client.getConfig().setParam("DARKERMAP", Boolean.toString(darkenMapBox.isSelected()));
            this.client.getConfig().setParam("BMPREVIEWIMAGE", Boolean.toString(bmPreviewImageBox.isSelected()));

            // don't let people do stupid things with the Columns and crash the
            // client.
            if (MathUtility.parseInt(hqColumnsField.getText().trim(), 0) < 1) {
                hqColumnsField.setText("8");// no negatives or 0's allowed
            }

            this.client.getConfig().setParam("UNITAMOUNT", hqColumnsField.getText());
            this.client.getConfig().setParam(ToolTipTime.SETTING, toolTipSpinner.getValue().toString());
            this.client.getConfig().setParam("DEFAULTARMYNAME", defaultArmyNameField.getText());
            this.client.getConfig().setParam("MAPOVERLAYCOLOR", mapOverLayField.getText());
            this.client.getConfig().setParam("NAME", uNameField.getText());
            this.client.getConfig().setParam("NAMEPASSWORD", new String(passwordField.getPassword()));
            this.client.setUsername(uNameField.getText());
            this.client.setPassword(new String(passwordField.getPassword()));
            this.client.getConfig().setParam("IGNOREPRIVATE", ignorePrivateField.getText());
            this.client.getConfig().setParam("IGNOREHOUSE", ignoreHouseField.getText());
            this.client.getConfig().setParam("IGNOREPUBLIC", ignorePublicField.getText());
            this.client.getConfig().setParam("CHALLENGESTRING", challengeStringField.getText());
            this.client.getConfig().setParam("TIMESTAMP", Boolean.toString(timeStampBox.isSelected()));
            this.client.getConfig().setParam("VIEWFLUFF", Boolean.toString(viewUnitFluffBox.isSelected()));
            this.client.getConfig().setParam("LOGO", Boolean.toString(viewLogoBox.isSelected()));
            this.client.getConfig().setParam("SHOW_CHAT", Boolean.toString(showChatBox.isSelected()));
            this.client.getConfig().setParam(Renderer.LARGE_BOXES_SETTING, Boolean.toString(largeUnitBoxesBox.isSelected()));
            this.client.getConfig().setParam("AUTOSCROLL", Boolean.toString(autoScrollBox.isSelected()));
            this.client.getMainFrame().getMainPanel().getCommPanel().setAutoTextUpdate(autoScrollBox.isSelected());
            this.client.setSoundMuted(muteBox.isSelected());
            this.client.getConfig().setParam("LOGO_BACKGROUND", Boolean.toString(logoBackgroundBox.isSelected()));
            this.client.getConfig().setParam(DamageScars.SETTING, Boolean.toString(damageScarsBox.isSelected()));
            this.client.getConfig().setParam("SHOW_PILOT_PORTRAIT", Boolean.toString(pilotPortraitBox.isSelected()));
            this.client.getConfig().setParam("SHOW_EXPERIENCE", Boolean.toString(showExperienceBox.isSelected()));
            this.client.getConfig().setParam("SHOW_REPUTATION", Boolean.toString(showReputationBox.isSelected()));
            this.client.getConfig().setParam("SHOW_RATING", Boolean.toString(showRatingBox.isSelected()));
            this.client.getConfig().setParam(CMainFrame.VERSION_SETTING, Boolean.toString(showVersionBox.isSelected()));
            this.client.getConfig().setParam(Renderer.GAUGE_SETTING, Boolean.toString(damageGaugeBox.isSelected()));
            this.client.getConfig().setParam("SHOW_PLAYER_LIST", Boolean.toString(showPlayerListBox.isSelected()));
            this.client.getConfig().setParam("POPUPONATTACK", Boolean.toString(armyPopUpBox.isSelected()));
            this.client.getConfig().setParam("AUTOCONNECT", Boolean.toString(autoConnectBox.isSelected()));
            this.client.getConfig().setParam("SOUNDONCALL", soundOnCallField.getText());
            this.client.getConfig().setParam("SOUNDONKEYWORD", soundOnKeywordField.getText());
            this.client.getConfig().setParam("SOUNDONMESSAGE", soundOnMessageField.getText());
            this.client.getConfig().setParam("SOUNDONATTACK", soundOnAttackField.getText());
            this.client.getConfig().setParam("SOUNDONBMWIN", soundOnBMWinField.getText());
            this.client.getConfig().setParam("SOUNDONACTIVATE", soundOnActivateField.getText());
            this.client.getConfig().setParam("SOUNDONDEACTIVATE", soundOnDeactivateField.getText());
            this.client.getConfig().setParam("SOUNDONENEMYDETECTED", soundOnEnemyDetectedField.getText());
            this.client.getConfig().setParam("SOUNDONEXITCLIENT", soundOnExitClientField.getText());
            this.client.getConfig().setParam("SOUNDONMENUPOPUP", soundOnMenuPopupField.getText());
            this.client.getConfig().setParam("SOUNDONMENU", soundOnMenuField.getText());
            // a host does not start without a number
            this.client.getConfig().setParam("MAXPLAYERS",
                  getNumberOfPlayers(maxPlayersField.getText(), this.client.getConfig().getParam("MAXPLAYERS")));
            this.client.getConfig().setParam("COMMENT", hostCommentsField.getText());
            this.client.getConfig().setParam("KEYWORDS", keywordsField.getText());

            this.client.getConfig().setParam("MAXPMMESSAGE", maxMailTabStringField.getText());
            this.client.getConfig().setParam("MAXPMTABS", maxNumberOfMailTabsField.getText());

            this.client.getConfig()
                  .setParam("USETESTBUILDTABLEVIEWER", Boolean.toString(testBuildTableBox.isSelected()));
            this.client.getConfig()
                  .setParam("EXPANDEDUNITTOOLTIP", Boolean.toString(expandedUnitToolTipBox.isSelected()));

            StatusColors statusColors = (StatusColors) statusColorsComboBox.getSelectedItem();
            if (statusColors != null) {
                this.client.getConfig().setParam(StatusColors.SETTING, statusColors.getSettingValue());
            }

            // set the LOOKANDFEEL based on the selected theme.
            UITheme theme = (UITheme) themeComboBox.getSelectedItem();
            if (theme != null) {
                this.client.getConfig().setParam("LOOKANDFEEL", theme.getClassName());
            }
            WindowStyle style = (WindowStyle) styleComboBox.getSelectedItem();
            if (style != null) {
                this.client.getConfig().setParam(WindowStyle.SETTING, style.getSettingValue());
            }
            WindowColor color = (WindowColor) colorComboBox.getSelectedItem();
            if (color != null) {
                this.client.getConfig().setParam(WindowColor.SETTING, color.getSettingValue());
            }

            // set the SYSMESSAGECOLOR based on selected button
            // sysMessageColorChoices = {"Dark Green", "Gold", "Indigo", "Navy",
            // "Orange", "Red", "Teal"};
            if (sysMessageColorComboBox.getSelectedIndex() == 0) {
                this.client.getConfig().setParam("SYSMESSAGECOLOR", "#006400");// dark
                // green
            } else if (sysMessageColorComboBox.getSelectedIndex() == 1) {
                this.client.getConfig().setParam("SYSMESSAGECOLOR", "#FFD700");// gold
            } else if (sysMessageColorComboBox.getSelectedIndex() == 2) {
                this.client.getConfig().setParam("SYSMESSAGECOLOR", "#4B0082");// indigo
            } else if (sysMessageColorComboBox.getSelectedIndex() == 3) {
                this.client.getConfig().setParam("SYSMESSAGECOLOR", "navy");
            } else if (sysMessageColorComboBox.getSelectedIndex() == 4) {
                this.client.getConfig().setParam("SYSMESSAGECOLOR", "#FFA500");// orange
            } else if (sysMessageColorComboBox.getSelectedIndex() == 6) {
                this.client.getConfig().setParam("SYSMESSAGECOLOR", "teal");
            } else if (sysMessageColorComboBox.getSelectedIndex() == 5) {// colour
                // is
                // red
                this.client.getConfig().setParam("SYSMESSAGECOLOR", "red");
            } else {
                this.client.getConfig().setParam("SYSMESSAGECOLOR", "black");
            }

            // set the PLAYERCHATCOLORMODE based on selected button.
            // private final String[] playerChatColorChoices =
            // {"Player Defined", "Faction Colors", "Mixed (Faction Tag)",
            // "Mixed (Faction Name)"};
            if (playerChatColorComboBox.getSelectedIndex() == 2) {
                this.client.getConfig().setParam("PLAYERCHATCOLORMODE", "factionadd");
            } else if (playerChatColorComboBox.getSelectedIndex() == 1) {
                this.client.getConfig().setParam("PLAYERCHATCOLORMODE", "factionall");
            } else if (playerChatColorComboBox.getSelectedIndex() == 3) {
                this.client.getConfig().setParam("PLAYERCHATCOLORMODE", "factionname");
            } else {// skin is system
                this.client.getConfig().setParam("PLAYERCHATCOLORMODE", "playercolors");
            }

            switch (playerMessageTabComboBox.getSelectedIndex()) {
                case 1:
                    this.client.getConfig().setParam("USERDEFINDMESSAGETAB", "5");
                    break;
                case 2:
                    this.client.getConfig().setParam("USERDEFINDMESSAGETAB", "4");
                    break;
                case 3:
                    this.client.getConfig().setParam("USERDEFINDMESSAGETAB", "3");
                    break;
                default:
                    this.client.getConfig().setParam("USERDEFINDMESSAGETAB", "0");

            }

            this.client.getConfig().setParam("ENABLECALLSOUND", Boolean.toString(enableSoundOnCall.isSelected()));
            this.client.getConfig().setParam("ENABLEMESSAGESOUND", Boolean.toString(enableSoundOnMessage.isSelected()));
            this.client.getConfig().setParam("ENABLEATTACKSOUND", Boolean.toString(enableSoundOnAttack.isSelected()));
            this.client.getConfig().setParam("ENABLEKEYWORDSOUND", Boolean.toString(enableSoundOnKeyword.isSelected()));
            this.client.getConfig().setParam("ENABLEBMSOUND", Boolean.toString(enableSoundOnBMWin.isSelected()));
            this.client.getConfig()
                  .setParam("ENABLEACTIVATESOUND", Boolean.toString(enableSoundOnActivate.isSelected()));
            this.client.getConfig()
                  .setParam("ENABLEDEACTIVATESOUND", Boolean.toString(enableSoundOnDeactivate.isSelected()));
            this.client.getConfig()
                  .setParam("ENABLEENEMYDETECTEDSOUND", Boolean.toString(enableSoundOnEnemyDetected.isSelected()));
            this.client.getConfig()
                  .setParam("ENABLEEXITCLIENTSOUND", Boolean.toString(enableSoundOnExitClient.isSelected()));
            this.client.getConfig().setParam("ENABLEMENUSOUND", Boolean.toString(enableSoundOnMenu.isSelected()));
            this.client.getConfig()
                  .setParam("ENABLEMENUPOPUPSOUND", Boolean.toString(enableSoundOnMenuPopup.isSelected()));
            this.client.getConfig()
                  .setParam("SOUNDSFROMSYSMESSAGES", Boolean.toString(systemMessageKeyword.isSelected()));
            this.client.getConfig().setParam("COLOREDEMOTES", Boolean.toString(colorEmotesBox.isSelected()));
            this.client.getConfig().setParam("SHOWENTERANDEXIT", Boolean.toString(showEnterExitBox.isSelected()));
            this.client.getConfig().setParam("NOIMGINCHAT", Boolean.toString(blockImagesBox.isSelected()));
            this.client.getConfig().setParam("MAPTABONCLICK", Boolean.toString(mapOnClickBox.isSelected()));

            this.client.getConfig().setParam("INVERTCHATCOLOR", Boolean.toString(invertChatColors.isSelected()));

            this.client.getConfig().setParam("HQTABNAME", hqTabNameField.getText());
            this.client.getConfig().setParam("HQMNEMONIC", hqTabMnemonicField.getText());
            this.client.getConfig().setParam("HQINTOPROW", Boolean.toString(hqTabonTopBox.isSelected()));
            this.client.getConfig().setParam("HQTABVISIBLE", Boolean.toString(hqTabVisBox.isSelected()));

            this.client.getConfig().setParam("PERSONNELTABNAME", personnelTabNameField.getText());
            this.client.getConfig().setParam("PERSONNELMNEMONIC", personnelTabMnemonicField.getText());
            this.client.getConfig().setParam("PERSONNELINTOPROW",
                  Boolean.toString(personnelTabOnTopBox.isSelected()));
            this.client.getConfig().setParam("PERSONNELTABVISIBLE",
                  Boolean.toString(personnelTabVisBox.isSelected()));

            this.client.getConfig().setParam("RULESTABNAME", rulesTabNameField.getText()); //@salient
            this.client.getConfig().setParam("RULESMNEMONIC", rulesTabMnemonicField.getText());
            this.client.getConfig().setParam("RULESINTOPROW", Boolean.toString(rulesTabonTopBox.isSelected()));
            this.client.getConfig().setParam("RULESTABVISIBLE", Boolean.toString(rulesTabVisBox.isSelected()));

            this.client.getConfig().setParam("BMTABNAME", bmTabNameField.getText());
            this.client.getConfig().setParam("BMMNEMONIC", bmTabMnemonicField.getText());
            this.client.getConfig().setParam("BMINTOPROW", Boolean.toString(bmTabonTopBox.isSelected()));
            this.client.getConfig().setParam("BMTABVISIBLE", Boolean.toString(bmTabVisBox.isSelected()));

            this.client.getConfig().setParam("BMETABNAME", bmeTabNameField.getText());
            this.client.getConfig().setParam("BMEMNEMONIC", bmeTabMnemonicField.getText());
            this.client.getConfig().setParam("BMEINTOPROW", Boolean.toString(bmeTabonTopBox.isSelected()));
            this.client.getConfig().setParam("BMETABVISIBLE", Boolean.toString(bmeTabVisBox.isSelected()));

            this.client.getConfig().setParam("HSTATUSTABNAME", hsTabNameField.getText());
            this.client.getConfig().setParam("HSTATUSMNEMONIC", hsTabMnemonicField.getText());
            this.client.getConfig().setParam("HSTATUSINTOPROW", Boolean.toString(hsTabonTopBox.isSelected()));
            this.client.getConfig().setParam("HSTATUSTABVISIBLE", Boolean.toString(hsTabVisBox.isSelected()));

            this.client.getConfig().setParam("BATTLETABNAME", batTabNameField.getText());
            this.client.getConfig().setParam("BATTLEMNEMONIC", batTabMnemonicField.getText());
            this.client.getConfig().setParam("BATTLEINTOPROW", Boolean.toString(batTabonTopBox.isSelected()));
            this.client.getConfig().setParam("BATTLETABVISIBLE", Boolean.toString(batTabVisBox.isSelected()));

            this.client.getConfig().setParam("MAPTABNAME", mapTabNameField.getText());
            this.client.getConfig().setParam("MAPMNEMONIC", mapTabMnemonicField.getText());
            this.client.getConfig().setParam("MAPINTOPROW", Boolean.toString(mapTabonTopBox.isSelected()));
            this.client.getConfig().setParam("MAPTABVISIBLE", Boolean.toString(mapTabVisBox.isSelected()));

            this.client.getConfig().setParam("MAINCHANNELINTOPROW", Boolean.toString(mcTabOnTopBox.isSelected()));
            this.client.getConfig().setParam("MAINCHANNELTABNAME", mcTabNameField.getText());
            this.client.getConfig().setParam("MAINCHANNELMNEMONIC", mcTabMnemonicField.getText());

            this.client.getConfig().setParam("HOUSEMAILTABNAME", hmTabNameField.getText());
            this.client.getConfig().setParam("HOUSEMAILMNEMONIC", hmTabMnemonicField.getText());
            this.client.getConfig().setParam("HOUSEMAILVISIBLE", Boolean.toString(hmTabVisBox.isSelected()));
            this.client.getConfig().setParam("HOUSEMAILINTOPROW", Boolean.toString(hmTabOnTopBox.isSelected()));

            this.client.getConfig().setParam("PRIVATEMAILTABNAME", pmTabNameField.getText());
            this.client.getConfig().setParam("PRIVATEMAILMNEMONIC", pmTabMnemonicField.getText());
            this.client.getConfig().setParam("PRIVATEMAILVISIBLE", Boolean.toString(pmTabVisBox.isSelected()));
            this.client.getConfig().setParam("PRIVATEMAILINTOPROW", Boolean.toString(pmTabOnTopBox.isSelected()));

            this.client.getConfig().setParam("PERSONALLOGTABNAME", pLogTabNameField.getText());
            this.client.getConfig().setParam("PERSONALLOGMNEMONIC", pLogTabMnemonicField.getText());
            this.client.getConfig().setParam("PERSONALLOGVISIBLE", Boolean.toString(pLogTabVisBox.isSelected()));
            this.client.getConfig().setParam("PERSONALLOGINTOPROW", Boolean.toString(pLogTabOnTopBox.isSelected()));

            this.client.getConfig().setParam("SYSTEMLOGTABNAME", sysLogTabNameField.getText());
            this.client.getConfig().setParam("SYSTEMLOGMNEMONIC", sysLogTabMnemonicField.getText());
            this.client.getConfig().setParam("SYSTEMLOGVISIBLE", Boolean.toString(sysLogTabVisBox.isSelected()));
            this.client.getConfig().setParam("SYSTEMLOGINTOPROW", Boolean.toString(sysLogTabOnTopBox.isSelected()));

            this.client.getConfig().setParam("MISCELLANEOUSTABNAME", miscTabNameField.getText());
            this.client.getConfig().setParam("MISCELLANEOUSMNEMONIC", miscTabMnemonicField.getText());
            this.client.getConfig().setParam("MISCELLANEOUSVISIBLE", Boolean.toString(miscTabVisBox.isSelected()));
            this.client.getConfig().setParam("MISCELLANEOUSINTOPROW", Boolean.toString(miscTabOnTopBox.isSelected()));

            this.client.getConfig().setParam("RPGTABNAME", RPGTabNameField.getText());
            this.client.getConfig().setParam("RPGMNEMONIC", RPGTabMnemonicField.getText());
            this.client.getConfig().setParam("RPGVISIBLE", Boolean.toString(RPGTabVisBox.isSelected()));
            this.client.getConfig().setParam("RPGINTOPROW", Boolean.toString(RPGTabOnTopBox.isSelected()));

            this.client.getConfig().setParam("MAINCHANNELHM", Boolean.toString(hmInMainBox.isSelected()));
            this.client.getConfig().setParam("MAINCHANNELPM", Boolean.toString(pmInMainBox.isSelected()));
            this.client.getConfig().setParam("MAINCHANNELSM", Boolean.toString(sysLogInMainBox.isSelected()));
            this.client.getConfig().setParam("MAINCHANNELMISC", Boolean.toString(miscInMainBox.isSelected()));
            this.client.getConfig().setParam("MAINCHANNELRPG", Boolean.toString(RPGInMainBox.isSelected()));

            this.client.getConfig().setParam("REPLYTOSENDER", Boolean.toString(pmReplyToSender.isSelected()));
            this.client.getConfig().setParam("REPLYTORECEIVER", Boolean.toString(pmReplyToReciever.isSelected()));
            this.client.getConfig().setParam("USEMULTIPLEPM", Boolean.toString(pmUseMultipleTabs.isSelected()));
            this.client.getConfig().setParam("COLOR", chatNameColorField.getText());
            this.client.getConfig().setParam("CHATFONTCOLOR", foregroundColorField.getText());
            this.client.getConfig().setParam("BACKGROUNDCOLOR", backgroundColorField.getText());
            this.client.getConfig().setParam("CHATFONTSIZE", chatFontField.getText());

            this.client.getConfig().setParam("F1BIND", f1Field.getText());
            this.client.getConfig().setParam("F2BIND", f2Field.getText());
            this.client.getConfig().setParam("F3BIND", f3Field.getText());
            this.client.getConfig().setParam("F4BIND", f4Field.getText());
            this.client.getConfig().setParam("F5BIND", f5Field.getText());

            // Dedicated Host
            this.client.getConfig().setParam("DEDICATED", Boolean.toString(enableDedicatedServerCB.isSelected()));
            this.client.getConfig().setParam("PORT", portField.getText().trim());
            this.client.getConfig().setParam("UPNP", Boolean.toString(routerPortCB.isSelected()));
            this.client.getConfig().setParam("SOCKETTIMEOUTDELAY", socketTimeOutField.getText().trim());

            // only save a new host name if Dedicated is in use
            if (enableDedicatedServerCB.isSelected()) {
                this.client.getConfig().setParam("NAME", nameField.getText().trim());
            }

            this.client.getConfig().setParam("DEDAUTORESTART", restartField.getText().trim());
            this.client.getConfig().setParam("DEDICATEDOWNERNAME", ownersField.getText().trim());
            this.client.getConfig().setParam("DEDMEMORY", memoryField.getText().trim());

            // Right Column
            this.client.getConfig().setParam("RIGHTCOLUMNDYNAMIC", Boolean.toString(rightColumnDynamicCB.isSelected()));
            this.client.getConfig().setParam("RIGHTPILOTEJECT", Boolean.toString(rightPilotEjectCB.isSelected()));
            this.client.getConfig().setParam("RIGHTREPAIR", Boolean.toString(rightRepairCB.isSelected()));
            this.client.getConfig().setParam("RIGHTENGINE", Boolean.toString(rightEngineCB.isSelected()));
            this.client.getConfig().setParam("RIGHTEQUIPMENT", Boolean.toString(rightEquipmentCB.isSelected()));
            this.client.getConfig().setParam("RIGHTARMOR", Boolean.toString(rightArmorCB.isSelected()));
            this.client.getConfig().setParam("RIGHTAMMO", Boolean.toString(rightAmmoCB.isSelected()));
            this.client.getConfig().setParam("RIGHTCOMMANDER", Boolean.toString(rightCommanderCB.isSelected()));
            // Left Column
            this.client.getConfig().setParam("LEFTCOLUMNDYNAMIC", Boolean.toString(leftColumnDynamicCB.isSelected()));
            this.client.getConfig().setParam("LEFTPILOTEJECT", Boolean.toString(leftPilotEjectCB.isSelected()));
            this.client.getConfig().setParam("LEFTREPAIR", Boolean.toString(leftRepairCB.isSelected()));
            this.client.getConfig().setParam("LEFTENGINE", Boolean.toString(leftEngineCB.isSelected()));
            this.client.getConfig().setParam("LEFTEQUIPMENT", Boolean.toString(leftEquipmentCB.isSelected()));
            this.client.getConfig().setParam("LEFTARMOR", Boolean.toString(leftArmorCB.isSelected()));
            this.client.getConfig().setParam("LEFTAMMO", Boolean.toString(leftAmmoCB.isSelected()));
            this.client.getConfig().setParam("LEFTCOMMANDER", Boolean.toString(leftCommanderCB.isSelected()));

            this.client.setIgnoreHouse();
            this.client.setIgnorePrivate();
            this.client.setIgnorePublic();
            this.client.setKeyWords();
            this.client.getConfig().saveConfig();
            this.client.setConfig();
            this.client.sendChat(IClient.CAMPAIGN_PREFIX + "color " + chatNameColorField.getText());

            if (this.client.getPlayer().getAutoReorder() != autoReOrder.isSelected()) {
                this.client.sendChat(IClient.CAMPAIGN_PREFIX + "setautoreorder " + autoReOrder.isSelected());
            }

            ToolTipTime.apply(this.client.getConfig());
            this.client.getMainFrame().getMainPanel().recreateMainTPane(this.client.getMainFrame());
            this.client.getMainFrame().getMainPanel().getPlayerPanel().refresh();

            /*
             * Last but not least, figure out which (if any) components need to
             * be redrawn and reinitialized. Checking is a pain, but redrawing
             * complex tables from scratch for no reason is even more wasteful,
             * so...
             */
            boolean columnsChanged = false;
            boolean statusColorsChanged = false;
            boolean unitHexChanged = false;
            boolean mapBrightnessChanged = false;

            if (!ClientTheme.getTheme(this.client.getConfig()).equals(originalTheme)) {
                this.client.setLookAndFeel(true);
            } else {
                // The chat colors may have changed.
                this.client.getMainFrame().refreshTheme();
            }

            if (!this.client.getConfigParam("UNITHEX").equals(originalUnitHex)) {
                unitHexChanged = true;
            }

            if (statusColors != originalStatusColors) {
                statusColorsChanged = true;
            }

            if (!this.client.getConfigParam("DARKERMAP").equalsIgnoreCase(originalMapBrightness)) {
                mapBrightnessChanged = true;
            }

            int currColumns = Integer.parseInt(this.client.getConfigParam("UNITAMOUNT"));
            if (currColumns != originalColumns) {
                columnsChanged = true;
            }

            boolean areBoxesChanged = (largeUnitBoxesBox.isSelected() != isOriginallyLarge)
                  || (damageGaugeBox.isSelected() != isGaugeOriginallyVisible)
                  || (damageScarsBox.isSelected() != isScarsOriginallyVisible);
            if (columnsChanged || statusColorsChanged || unitHexChanged || areBoxesChanged) {
                // only reinit. no image loading.
                this.client.getMainFrame().getMainPanel().selectFirstTab();
                this.client.getMainFrame().getMainPanel().getCommPanel().selectFirstTab();
                this.client.getMainFrame().getMainPanel().getHQPanel().reinitialize();
            }

            if (mapBrightnessChanged) {
                this.client.getMainFrame().getMainPanel().getMapPanel().repaint();
            }

            if ((this.client.getMainFrame().getMainPanel().getBMPanel() != null)
                      && !this.client.getConfigParam("BMPREVIEWIMAGE").equalsIgnoreCase(originalBMPreview)) {
                this.client.getMainFrame().getMainPanel().getBMPanel().resetButtonBar();
            }
        } else {
            // Cancel (or window closed without pressing OK): discard all edits, nothing is written to config.
            dialog.dispose();
        }
    }

    /** Returns a size with enough room for the longest choice, because themes add different amounts of space around it. */
    private static java.awt.Dimension getComboBoxSize(javax.swing.JComboBox<?> comboBox) {
        java.awt.Dimension size = comboBox.getPreferredSize();
        return new java.awt.Dimension(size.width + (2 * size.height), size.height);
    }

    /**
     * Handles button/combo-box events fired from inside this dialog while it is on screen. Because the actual
     * save/discard logic lives in the constructor (gated on {@code pane.getValue()}), this method's job is just
     * to record which button was pressed and close the dialog window, or to react immediately to the camo button,
     * which doesn't require closing the dialog.
     *
     * @param e the event fired by the OK button, Cancel button, or Camo button
     */
    @Override
    public void actionPerformed(java.awt.event.ActionEvent e) {
        String command = e.getActionCommand();
        if (command.equals(okayCommand)) {
            // Record that the user chose OK; the constructor's blocking dialog.setVisible(true) call will then
            // return and proceed to save the settings.
            pane.setValue(okayButton);
            dialog.dispose();
        } else if (command.equals(cancelCommand)) {
            // Record that the user chose Cancel; the constructor will then discard all edits.
            pane.setValue(cancelButton);
            dialog.dispose();
        } else if (command.equals(camoCommand)) {
            // Opens the separate Camo selection dialog on top of this one; does not close this dialog.
            CamoSelectionDialog camoDialog = new CamoSelectionDialog(client.getMainFrame(), client);
            camoDialog.setVisible(true);
        }
    }

    /**
     * Checks the number of players that somebody entered for the own host.
     *
     * @param entered  the entered text
     * @param previous the setting until now
     *
     * @return the entered number, or the previous setting if that is not a number above 0
     */
    static String getNumberOfPlayers(String entered, String previous) {
        int players = MathUtility.parseInt(entered.trim(), 0);
        return (players > 0) ? Integer.toString(players) : previous;
    }
}// end ConfigPage.java
