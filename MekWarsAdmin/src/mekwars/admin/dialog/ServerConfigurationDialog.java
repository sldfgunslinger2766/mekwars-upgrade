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

/*
 * MekWars - Copyright (C) 2004
 *
 *
 * This program is free software; you can redistribute it and/or modify it under the terms of the GNU General Public License as published by the Free Software
 * Foundation; either version 2 of the License, or (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful, but WITHOUT ANY WARRANTY; without even the implied warranty of MERCHANTABILITY or FITNESS FOR
 * A PARTICULAR PURPOSE. See the GNU General Public License for more details.
 */

package mekwars.admin.dialog;

import java.awt.Component;
import java.awt.Container;
import java.awt.Dimension;
import java.awt.Toolkit;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.time.LocalDate;
import java.util.Calendar;
import java.util.Date;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.ResourceBundle;
import java.util.stream.Stream;
import javax.swing.*;

import megamek.logging.MMLogger;
import mekwars.admin.dialog.serverConfigDialogs.*;
import mekwars.common.campaign.clientutils.protocol.IClient;
import mekwars.common.chaos.ChaosSetting.Section;
import mekwars.common.gui.ScrollingPages;
import mekwars.common.gui.panels.RulePresetSelector;
import mekwars.common.presets.RulePresetFolder;
import mekwars.common.presets.RulePresetGroup;
import org.jdatepicker.DateModel;
import org.jdatepicker.JDatePicker;

/**
 * Window in which administrators change the settings of the campaign. Each tab is a panel of the package
 * {@code serverConfigDialogs}. The name of a control is the name of its setting.
 */
public final class ServerConfigurationDialog implements ActionListener {
    private static final ResourceBundle MESSAGES =
          ResourceBundle.getBundle("mekwars.admin.dialog.ServerConfigurationDialog");
    private static final MMLogger LOGGER = MMLogger.create(ServerConfigurationDialog.class);

    private final static String okayCommand = "okay";
    private final static String cancelCommand = "cancel";
    private final static String windowName = "MekWars Server Configuration";

    private final JButton okayButton = new JButton(MESSAGES.getString("ok"));
    private final JButton cancelButton = new JButton(MESSAGES.getString("cancel"));

    private final JDialog dialog;
    private final JOptionPane pane;

    JTabbedPane ConfigPane = new JTabbedPane(SwingConstants.TOP);

    IClient client;

    /**
     * @author jtighe Opens the server config page in the client.
     * @param client
     */

    /**
     * @author Torren (Jason Tighe) 12/29/2005 I've completely redone how the Server config dialog works There are
     *       2 basic fields now baseTextField which is a JTextField and baseCheckBox which is a JCheckBox. When you add
     *       a new server config add the labels to the tab then use the base fields to add the ver. make sure to set the
     *       base field's name method this is used to populate and save. ex:
     *       BaseTextField.setName("DefaultServerOptionsVariable"); Two recursive methods populate and save the data to
     *       the server findAndPopulateTextAndCheckBoxes(JPanel) findAndSaveConfigs(JPanel) This change to the code
     *       removes the tediousness of having to add a new var to 3 locations when it is use. Now only 1 location needs
     *       to added and that is the vars placement on the tab in the UI.
     * @author Spork - refactored this completely, breaking each panel into its own class. This file was well over
     *       5000 lines long, impossible to find anything in.
     */
    public ServerConfigurationDialog(IClient client) {

        this.client = client;

        // Get the screen dimensions - the Units tab is too tall for smaller than 1280 x 1024
        Toolkit toolkit = Toolkit.getDefaultToolkit();
        Dimension screenSize = toolkit.getScreenSize();

        // @salient adding tooltip settings
        ToolTipManager.sharedInstance().setDismissDelay(7000);
        ToolTipManager.sharedInstance().setInitialDelay(400);
        //ToolTipManager.sharedInstance().setReshowDelay(100);

        // TAB PANELS (these are added to the root pane as tabs)
        JPanel unitsPanel;
        JPanel pilotSkillsPanel;
        PathsPanel pathsPanel = new PathsPanel();// file paths
        InfluencePanel influencePanel = new InfluencePanel(client);// influence settings
        RePodPanel repodPanel = new RePodPanel(client);
        TechnicianPanel technicianPanel = new TechnicianPanel(client);
        if (screenSize.height >= 1024) {
            unitsPanel = new UnitsPanel();
            pilotSkillsPanel = new PilotSkillsPanel(client);
        } else {
            unitsPanel = new UnitsCardPanel();
            pilotSkillsPanel = new PilotSkillsCardPanel(client);
        }
        FactionPanel factionPanel = new FactionPanel(client);
        DirectSellPanel directSellPanel = new DirectSellPanel();
        NewbieHousePanel newbieHousePanel = new NewbieHousePanel();
        VotingPanel votingPanel = new VotingPanel();
        AutoProdPanel autoProdPanel = new AutoProdPanel(client); // Autoproduction
        CombatPanel combatPanel = new CombatPanel();// mm options, etc
        UnitLimitsPanel unitLimitsPanel = new UnitLimitsPanel(); // Set limits on units in a player's hangar
        ProductionPanel productionPanel = new ProductionPanel();// was factoryOptions
        BlackMarketPanel blackMarketPanel = new BlackMarketPanel(client);
        RewardPanel rewardPanel = new RewardPanel(client);
        FactoryPurchasePanel factoryPurchasePanel = new FactoryPurchasePanel(client); // Allow players to purchase new factories.
        DefectionPanel defectionPanel = new DefectionPanel();// control defection access, losses therefrom, etc.
        MiscOptionsPanel miscOptionsPanel = new MiscOptionsPanel();// things which can't be easily categorized
        UnitResearchPanel unitResearchPanel = new UnitResearchPanel(client); // Research Unit Panel
        ArtilleryPanel artilleryPanel = new ArtilleryPanel();
        TechnologyResearchPanel technologyResearchPanel = new TechnologyResearchPanel(client); // Technology Reseach Panel
        BotPlayerPanel botPlayerPanel = new BotPlayerPanel();
        CampaignMonthsPanel campaignMonthsPanel = new CampaignMonthsPanel();
        BattleValuePanel battleValuePanel = new BattleValuePanel();// mekwars BV adjustments
        SinglePlayerFactionPanel singlePlayerFactionPanel = new SinglePlayerFactionPanel(); // Single Player Faction Configs
        DisconnectionPanel disconnectionPanel = new DisconnectionPanel();
        DiscordAndDjangoPanel discordAndDjangoPanel = new DiscordAndDjangoPanel(); //@salient
        PilotsPanel pilotsPanel = new PilotsPanel(client);// allows SO's set up pilot options and personal pilot queue options
        NoPlayPanel noPlayPanel = new NoPlayPanel(client);
        AdvancedRepairPanel advancedRepairPanel = new AdvancedRepairPanel();// Advanced Repair
        LossCompensationPanel lossCompensationPanel = new LossCompensationPanel();// battle loss compensation
        PayoutModPanel payoutModPanel = new PayoutModPanel();
        ChristmasPanel christmasPanel = new ChristmasPanel();
        SchedulerPanel schedulerPanel = new SchedulerPanel();
        LinksPanel linksPanel = new LinksPanel(); // @salient
        FreeBuildPanel freebuildPanel = new FreeBuildPanel(); // @salient
        MiniCampaignPanel miniCampaignPanel = new MiniCampaignPanel(client); // @salient
        TrackerPanel trackerPanel = new TrackerPanel(client.getServerConfigs("TrackerUUID"));

        // Set the actions to generate
        okayButton.setActionCommand(okayCommand);
        cancelButton.setActionCommand(cancelCommand);
        okayButton.addActionListener(this);
        cancelButton.addActionListener(this);

        /*
         * NEW OPTIONS - need to be sorted into proper menus.
         */

        // Set tool tips (balloon help)
        okayButton.setToolTipText(MESSAGES.getString("saveOptions.toolTip"));
        cancelButton.setToolTipText(MESSAGES.getString("exitWithoutSavingOptions.toolTip"));

        ConfigPane.addTab(MESSAGES.getString("advancedRepairs"), null, advancedRepairPanel, MESSAGES.getString("forAllYourUnitCareNeeds"));
        ConfigPane.addTab(MESSAGES.getString("autoproduction"), null, autoProdPanel, MESSAGES.getString("setTypeAndDetailsOfFactory"));
        ConfigPane.addTab(MESSAGES.getString("blackMarket"), null, blackMarketPanel, MESSAGES.getString("blackMarketAccessControls"));
        ConfigPane.addTab(MESSAGES.getString("botPlayer"), null, botPlayerPanel, MESSAGES.getString("botsThatDefendTheirFaction"));
        ConfigPane.addTab(MESSAGES.getString("bvOptions"), null, battleValuePanel, MESSAGES.getString("battleValue"));
        ConfigPane.addTab(MESSAGES.getString("campaignMonths"), null, campaignMonthsPanel, MESSAGES.getString("campaignMonths.toolTip"));
        ConfigPane.addTab(MESSAGES.getString("chaosCampaign"), null, new ChaosCampaignPanel(List.of(
              List.of(Section.GENERAL, Section.CUSTOM, Section.WARCHEST, Section.WARCHEST_RATES),
              List.of(Section.WARCHEST_TRAINING, Section.WARCHEST_REPAIR, Section.WARCHEST_DEBT), List.of(Section.WARCHEST_BATTLES, Section.WARCHEST_PRICES, Section.WARCHEST_FORCE))),
              MESSAGES.getString("chaosCampaign.toolTip"));
        ConfigPane.addTab(MESSAGES.getString("chaosStartForce"), null, new ChaosCampaignPanel(List.of(
              List.of(Section.START_FORCE, Section.START_FORCE_UNIT, Section.START_FORCE_WEIGHT, Section.START_FORCE_TYPE))),
              MESSAGES.getString("chaosStartForce.toolTip"));
        ConfigPane.addTab(MESSAGES.getString("chaosMercenaries"), null, new ChaosCampaignPanel(List.of(
              List.of(Section.MERCENARY_CURRENCY, Section.FORCE_LIMITS, Section.CONTRACT_PAY),
              List.of(Section.NAMED_PILOTS, Section.MERCENARY_TRAINING), List.of(Section.REPUTATION))),
              MESSAGES.getString("chaosMercenaries.toolTip"));
        ConfigPane.addTab(MESSAGES.getString("chaosContracts"), null, new ChaosCampaignPanel(List.of(
              List.of(Section.CONTRACTS), List.of(Section.MERCENARY_REPAIR), List.of(Section.MERCENARY_PRICES))),
              MESSAGES.getString("chaosContracts.toolTip"));
        ConfigPane.addTab(MESSAGES.getString("chaosTracks"), null, new ChaosCampaignPanel(List.of(
              List.of(Section.TRACK_COUNTS, Section.TRACK_MONTHS))), MESSAGES.getString("chaosTracks.toolTip"));
        ConfigPane.addTab(MESSAGES.getString("christmasUnits"), null, christmasPanel, MESSAGES.getString("merryChristmas"));
        ConfigPane.addTab(MESSAGES.getString("combat"), null, combatPanel, MESSAGES.getString("combat"));
        ConfigPane.addTab(MESSAGES.getString("defection"), null, defectionPanel, MESSAGES.getString("defectionConfiguration"));
        ConfigPane.addTab(MESSAGES.getString("directSales"), null, directSellPanel, MESSAGES.getString("unitsTheLifebloodOfTheGame"));
        ConfigPane.addTab(MESSAGES.getString("disconnection"), null, disconnectionPanel, MESSAGES.getString("disconnectionAutoresolutionSettings"));
        ConfigPane.addTab(MESSAGES.getString("discordDjango"), null, discordAndDjangoPanel, MESSAGES.getString("discordDjango")); //@salient
        ConfigPane.addTab(MESSAGES.getString("faction"), null, factionPanel, MESSAGES.getString("houseStuff"));
        ConfigPane.addTab(MESSAGES.getString("factoryOptions"), null, productionPanel, MESSAGES.getString("factoriesThatCanDo"));
        ConfigPane.addTab(MESSAGES.getString("factoryPurchase"), null, factoryPurchasePanel, MESSAGES.getString("factoriesForSale"));
        ConfigPane.addTab(MESSAGES.getString("filePaths"), null, pathsPanel, MESSAGES.getString("paths"));
        ConfigPane.addTab(MESSAGES.getString("freeBuild"), null, freebuildPanel, MESSAGES.getString("freeBuild")); //@salient
        ConfigPane.addTab(MESSAGES.getString("influence"), null, influencePanel, MESSAGES.getString("influence"));
        ConfigPane.addTab(MESSAGES.getString("linksRules"), null, linksPanel, MESSAGES.getString("configureEnableLinksAreaAndRules")); //@salient
        ConfigPane.addTab(MESSAGES.getString("lossCompensation"),
              null,
              lossCompensationPanel,
              MESSAGES.getString("extraPaymentsForSalvagedDestroyedUnits"));
        ConfigPane.addTab(MESSAGES.getString("miniCampaigns"), null, miniCampaignPanel, MESSAGES.getString("miniCampaigns")); //@salient
        ConfigPane.addTab(MESSAGES.getString("miscOptions"), null, miscOptionsPanel, MESSAGES.getString("miscStuff"));
        ConfigPane.addTab(MESSAGES.getString("noPlay"), null, noPlayPanel, MESSAGES.getString("personalBlacklistExclusionOptions"));
        ConfigPane.addTab(MESSAGES.getString("payoutMods"), null, payoutModPanel, MESSAGES.getString("modificationsToOpsPayout"));
        ConfigPane.addTab(MESSAGES.getString("pilots"), null, pilotsPanel, MESSAGES.getString("pilotOptions"));
        ConfigPane.addTab(MESSAGES.getString("pilotSkills"), null, pilotSkillsPanel, MESSAGES.getString("serverConfigurablePilotSkills"));
        ConfigPane.addTab(MESSAGES.getString("pilotAbilities"), null, new PilotSkillChancesPanel(client),
              MESSAGES.getString("pilotAbilities.toolTip"));
        ConfigPane.addTab(MESSAGES.getString("repodding"), null, repodPanel, MESSAGES.getString("repod"));
        ConfigPane.addTab(MESSAGES.getString("rewards"), null, rewardPanel, MESSAGES.getString("rewardPoints"));
        ConfigPane.addTab(MESSAGES.getString("scheduler"), null, schedulerPanel, MESSAGES.getString("repeatingTasks"));
        ConfigPane.addTab(MESSAGES.getString("singlePlayer"), null, singlePlayerFactionPanel, MESSAGES.getString("singlePlayerFactionConfiguration"));
        ConfigPane.addTab(MESSAGES.getString("solUnits"), null, newbieHousePanel, MESSAGES.getString("solUnitsAndAttackLimits"));
        ConfigPane.addTab(MESSAGES.getString("supportUnits"), null, artilleryPanel, MESSAGES.getString("artilleryAndGunEmplacementsAndMines"));
        ConfigPane.addTab(MESSAGES.getString("techs"), null, technicianPanel, MESSAGES.getString("techs"));
        ConfigPane.addTab(MESSAGES.getString("techResearch"), null, technologyResearchPanel, MESSAGES.getString("technologyResearchConfiguration"));
        ConfigPane.addTab(MESSAGES.getString("tracker"),
              null,
              trackerPanel,
              MESSAGES.getString("comstarHpgnetEnablingInterServerCommuniation"));
        ConfigPane.addTab(MESSAGES.getString("voting"), null, votingPanel, MESSAGES.getString("votingStuff"));
        ConfigPane.addTab(MESSAGES.getString("unitLimits"), null, unitLimitsPanel, MESSAGES.getString("limitsToUnitOwnershipBasedOn"));
        ConfigPane.addTab(MESSAGES.getString("unitResearch"), null, unitResearchPanel, MESSAGES.getString("unitResearchConfiguration"));
        ConfigPane.addTab(MESSAGES.getString("units"), null, unitsPanel, MESSAGES.getString("consolidatedUnitInformation"));
        List<JPanel> settingPanels = Stream.of(ConfigPane.getComponents())
                                           .filter(JPanel.class::isInstance)
                                           .map(JPanel.class::cast)
                                           .toList();
        // not one of the setting panels, because its controls are no settings
        ConfigPane.addTab(MESSAGES.getString("rulePresets"), null, createRulePresetSelector(),
              MESSAGES.getString("rulePresets.toolTip"));
        ScrollingPages.makeScrollable(ConfigPane);

        // Create the panel that will hold the entire UI
        JPanel mainConfigPanel = new JPanel();

        // Set the user's options
        Object[] options = { okayButton, cancelButton };

        // Create the pane containing the buttons
        pane = new JOptionPane(ConfigPane, JOptionPane.PLAIN_MESSAGE, JOptionPane.DEFAULT_OPTION, null, options, null);

        // Create the main dialog and set the default button
        dialog = pane.createDialog(mainConfigPanel, windowName);
        dialog.getRootPane().setDefaultButton(cancelButton);

        // load any changes someone else might have made.
        client.getServerConfigData();

        settingPanels.forEach(this::findAndPopulateTextAndCheckBoxes);

        // Show the dialog and get the user's input
        dialog.setModal(true);
        ScrollingPages.pack(dialog, ConfigPane);
        dialog.setLocationRelativeTo(client.getMainFrame());
        dialog.setVisible(true);

        if (pane.getValue() == okayButton) {

            settingPanels.forEach(this::findAndSaveConfigs);
            client.sendChat(IClient.CAMPAIGN_PREFIX + "c AdminSaveServerConfigs");
            client.sendChat(IClient.CAMPAIGN_PREFIX + "c CampaignConfig");

            client.reloadData();

        } else {
            dialog.dispose();
        }
    }

    /**
     * The presets only fill in the fields of this window. The server gets the changes with the OK button, like those that
     * the operator types.
     */
    private RulePresetSelector createRulePresetSelector() {
        return new RulePresetSelector(new RulePresetFolder(RulePresetFolder.DEFAULT_PATH),
              RulePresetGroup.CHAOS_CAMPAIGN,
              setting -> getFieldValue(ConfigPane, setting),
              values -> setFieldValues(ConfigPane, values));
    }

    /**
     * Reads a setting from its text field, checkbox or choice.
     *
     * @param container the container with the fields, also in containers within it
     * @param setting   the name of the setting
     *
     * @return the value in the field, or {@code null} if there is no such field
     */
    static String getFieldValue(Container container, String setting) {
        return findField(container, setting).map(field -> switch (field) {
            case JCheckBox checkBox -> Boolean.toString(checkBox.isSelected());
            case JComboBox<?> comboBox -> String.valueOf(comboBox.getSelectedItem());
            default -> ((JTextField) field).getText().strip();
        }).orElse(null);
    }

    /**
     * Fills settings into their text fields, checkboxes and choices. Settings without a field are left out.
     *
     * @param container the container with the fields, also in containers within it
     * @param values    the values by the names of the settings
     */
    static void setFieldValues(Container container, Map<String, String> values) {
        values.forEach((setting, value) -> findField(container, setting).ifPresent(field -> {
            switch (field) {
                case JCheckBox checkBox -> checkBox.setSelected(Boolean.parseBoolean(value));
                case JComboBox<?> comboBox -> comboBox.setSelectedItem(value);
                default -> ((JTextField) field).setText(value);
            }
        }));
    }

    private static Optional<Component> findField(Container container, String setting) {
        for (Component component : container.getComponents()) {
            boolean isField = (component instanceof JCheckBox) || (component instanceof JTextField)
                                    || (component instanceof JComboBox<?>);
            if (isField && setting.equals(component.getName())) {
                return Optional.of(component);
            }
            if (component instanceof Container nested) {
                Optional<Component> field = findField(nested, setting);
                if (field.isPresent()) {
                    return field;
                }
            }
        }
        return Optional.empty();
    }

    /**
     * This Method tunnels through all of the panels to find the textfields and checkboxes. Once it find one it grabs
     * the Name() param of the object and uses that to find out what the setting should be from the
     * client.getServerConfigs() method.
     *
     * @param panel
     */
    public void findAndPopulateTextAndCheckBoxes(JPanel panel) {
        String key = null;

        for (int fieldPos = panel.getComponentCount() - 1; fieldPos >= 0; fieldPos--) {

            Object field = panel.getComponent(fieldPos);

            if (field instanceof JPanel && !(field instanceof JDatePicker)) {
                findAndPopulateTextAndCheckBoxes((JPanel) field);
            } else if (field instanceof JTextField textBox) {

                key = textBox.getName();
                if (key == null) {
                    continue;
                }

                textBox.setMaximumSize(new Dimension(100, 10));
                try {
                    // bad hack need to format the message for the last time the
                    // backup happened
                    if (key.equals("LastAutomatedBackup")) {
                        SimpleDateFormat sDF = new SimpleDateFormat("MM/dd/yy HH:mm:ss");
                        Date date = new Date(Long.parseLong(client.getServerConfigs(key)));
                        textBox.setText(sDF.format(date));
                    } else {
                        textBox.setText(client.getServerConfigs(key));
                    }
                } catch (Exception ex) {
                    textBox.setText("N/A");
                }
            } else if ((field instanceof JComboBox<?> comboBox) && (comboBox.getName() != null)) {
                comboBox.setSelectedItem(client.getServerConfigs(comboBox.getName()));
            } else if (field instanceof JCheckBox) {
                JCheckBox checkBox = (JCheckBox) field;

                key = checkBox.getName();
                if (key == null) {
                    LOGGER.error("Null Checkbox: " + checkBox.getToolTipText());
                    continue;
                }
                checkBox.setSelected(Boolean.parseBoolean(client.getServerConfigs(key)));

            } else if (field instanceof JRadioButton) {
                JRadioButton radioButton = (JRadioButton) field;

                key = radioButton.getName();
                if (key == null) {
                    LOGGER.error("Null RadioButton: " + radioButton.getToolTipText());
                    continue;
                }
                radioButton.setSelected(Boolean.parseBoolean(client.getServerConfigs(key)));

            } else if (field instanceof JDatePicker picker) {

                key = picker.getName();
                if (key == null) {
                    LOGGER.error("Null JDatePicker: " + picker.getToolTipText());
                    continue;
                }
                String s = client.getServerConfigs(key);
                SimpleDateFormat sdf = new SimpleDateFormat("yyyy-MM-dd");
                Date date = new Date();
                try {
                    date = sdf.parse(s);
                } catch (ParseException e) {
                    // TODO Auto-generated catch block
                    e.printStackTrace();
                }
                Calendar cal = Calendar.getInstance();
                cal.setTime(date);
                int year = cal.get(Calendar.YEAR);
                int month = cal.get(Calendar.MONTH);
                int day = cal.get(Calendar.DAY_OF_MONTH);

                picker.getModel().setYear(year);
                picker.getModel().setMonth(month);
                picker.getModel().setDay(day);
                picker.getModel().setSelected(true);

            } else if ((field instanceof JScrollPane scrollPane)
                             && (scrollPane.getViewport().getView() instanceof JPanel view)) {
                findAndPopulateTextAndCheckBoxes(view);
            } else if (field instanceof JScrollPane) {
                JScrollPane pane = (JScrollPane) field;
                JTextArea area = (JTextArea) pane.getViewport().getView();
                key = area.getName();
                if (key == null) {
                    continue;
                }
                String s = client.getServerConfigs(key);
                String text = s.replace('$', '\n');
                area.setText(text);
            } // else continue
        }
    }

    /**
     * This method will tunnel through all of the panels of the config UI to find any changed text fields or checkboxes.
     * Then it will send the new configs to the server.
     *
     * @param panel
     */
    public void findAndSaveConfigs(JPanel panel) {
        String key = null;
        String value = null;
        for (int fieldPos = panel.getComponentCount() - 1; fieldPos >= 0; fieldPos--) {

            Object field = panel.getComponent(fieldPos);

            // found another JPanel keep digging!
            if (field instanceof JPanel && !(field instanceof JDatePicker)) {
                findAndSaveConfigs((JPanel) field);
            } else if (field instanceof JTextField) {
                JTextField textBox = (JTextField) field;

                value = textBox.getText();
                key = textBox.getName();

                if (key == null || value == null) {
                    continue;
                }

                // don't need to save this the system does it on its own
                // --Torren.
                if (key.equals("LastAutomatedBackup")) {
                    continue;
                }

                // reduce bandwidth only send things that have changed.
                if (!client.getServerConfigs(key).equalsIgnoreCase(value)) {
                    client.sendChat(IClient.CAMPAIGN_PREFIX +
                                          "c AdminChangeServerConfig#" +
                                          key +
                                          "#" +
                                          value +
                                          "#CONFIRM");
                }
            } else if ((field instanceof JComboBox<?> comboBox) && (comboBox.getName() != null)) {
                key = comboBox.getName();
                value = String.valueOf(comboBox.getSelectedItem());
                if (!client.getServerConfigs(key).equals(value)) {
                    client.sendChat(IClient.CAMPAIGN_PREFIX + "c AdminChangeServerConfig#" + key + "#" + value
                                          + "#CONFIRM");
                }
            } else if (field instanceof JCheckBox) {
                JCheckBox checkBox = (JCheckBox) field;

                value = Boolean.toString(checkBox.isSelected());
                key = checkBox.getName();

                if (key == null || value == null) {
                    continue;
                }
                // reduce bandwidth only send things that have changed.
                if (!client.getServerConfigs(key).equalsIgnoreCase(value)) {
                    client.sendChat(IClient.CAMPAIGN_PREFIX +
                                          "c AdminChangeServerConfig#" +
                                          key +
                                          "#" +
                                          value +
                                          "#CONFIRM");
                }
            } else if (field instanceof JRadioButton) {
                JRadioButton radioButton = (JRadioButton) field;

                value = Boolean.toString(radioButton.isSelected());
                key = radioButton.getName();

                if (key == null || value == null) {
                    continue;
                }
                // reduce bandwidth only send things that have changed.
                if (!client.getServerConfigs(key).equalsIgnoreCase(value)) {
                    client.sendChat(IClient.CAMPAIGN_PREFIX +
                                          "c AdminChangeServerConfig#" +
                                          key +
                                          "#" +
                                          value +
                                          "#CONFIRM");
                }
            } else if (field instanceof JDatePicker picker) {
                key = picker.getName();
                value = getIsoDate(picker);

                if ((key == null) || (value == null)) {
                    continue;
                }
                // reduce bandwidth only send things that have changed.
                if (!client.getServerConfigs(key).equalsIgnoreCase(value)) {
                    client.sendChat(IClient.CAMPAIGN_PREFIX +
                                          "c AdminChangeServerConfig#" +
                                          key +
                                          "#" +
                                          value +
                                          "#CONFIRM");
                }
            } else if ((field instanceof JScrollPane scrollPane)
                             && (scrollPane.getViewport().getView() instanceof JPanel view)) {
                findAndSaveConfigs(view);
            } else if (field instanceof JScrollPane) {
                JScrollPane pane = (JScrollPane) field;
                JTextArea area = (JTextArea) pane.getViewport().getView();
                // the server stores the lines in this way
                value = area.getText().replace('\n', '$');
                key = area.getName();
                if (!client.getServerConfigs(key).equalsIgnoreCase(value)) {
                    client.sendChat(IClient.CAMPAIGN_PREFIX +
                                          "c AdminChangeServerConfig#" +
                                          key +
                                          "#" +
                                          value +
                                          "#CONFIRM");
                }
            } // else continue
        }
    }

    @Override
    public void actionPerformed(ActionEvent e) {
        String command = e.getActionCommand();
        if (command.equals(okayCommand)) {
            pane.setValue(okayButton);
            dialog.dispose();
        } else if (command.equals(cancelCommand)) {
            pane.setValue(cancelButton);
            dialog.dispose();
        }
    }

    /**
     * Reads the selected date in the {@code yyyy-MM-dd} form that the server parses. The picker's own text cannot be
     * used because it is formatted for display.
     *
     * @param picker the date picker to read
     *
     * @return the selected date, or {@code null} if no date is selected
     */
    private static String getIsoDate(JDatePicker picker) {
        DateModel<?> model = picker.getModel();
        if (!model.isSelected()) {
            return null;
        }
        // DateModel months are zero-based, like Calendar's
        return LocalDate.of(model.getYear(), model.getMonth() + 1, model.getDay()).toString();
    }
}
