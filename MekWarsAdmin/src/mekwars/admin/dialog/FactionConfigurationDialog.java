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
 * MekWars - Copyright (C) 2007
 *
 *
 * This program is free software; you can redistribute it and/or modify it
 * under the terms of the GNU General Public License as published by the Free
 * Software Foundation; either version 2 of the License, or (at your option)
 * any later version.
 *
 * This program is distributed in the hope that it will be useful, but
 * WITHOUT ANY WARRANTY; without even the implied warranty of MERCHANTABILITY
 * or FITNESS FOR A PARTICULAR PURPOSE. See the GNU General Public License
 * for more details.
 */

/**
 * @author jtighe
 *       <p>
 *       Server Configuration Page. All new Server Options need to be added To this page as well.
 */

package mekwars.admin.dialog;

import java.awt.Component;
import java.awt.Dimension;
import java.awt.GridLayout;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.ResourceBundle;
import javax.swing.*;
import javax.swing.border.EtchedBorder;

import megamek.logging.MMLogger;
import mekwars.admin.dialog.serverConfigDialogs.PilotSkillChancesPanel;
import mekwars.common.BuildingWithoutFactory;
import mekwars.common.Unit;
import mekwars.common.VerticalLayout;
import mekwars.common.campaign.clientutils.protocol.IClient;
import mekwars.common.util.SpringLayoutHelper;

/**
 * Window in which administrators change the settings of one faction, which take precedence over those of the server.
 */
public final class FactionConfigurationDialog implements ActionListener {
    private static final ResourceBundle MESSAGES =
          ResourceBundle.getBundle("mekwars.admin.dialog.FactionConfigurationDialog");
    private static final MMLogger LOGGER = MMLogger.create(FactionConfigurationDialog.class);

    private final static String okayCommand = "okay";
    private final static String cancelCommand = "cancel";
    private final String windowName;

    private final JButton okayButton = new JButton(MESSAGES.getString("ok"));
    private final JButton cancelButton = new JButton(MESSAGES.getString("cancel"));

    private final JDialog dialog;
    private final JOptionPane pane;
    JTabbedPane ConfigPane = new JTabbedPane(SwingConstants.TOP);
    IClient client;
    private String houseName;
    /**
     * @author jtighe
     *
     * Opens the server config page in the client.
     * @param client
     */

    /**
     * @author Torren (Jason Tighe) 12/29/2005
     *       <p>
     *       I've completely redone how the Server config dialog works There are 2 basic fields now baseTextField which
     *       is a JTextField and baseCheckBox which is a JCheckBox.
     *       <p>
     *       When you add a new server config add the labels to the tab then use the base fields to add the ver. make
     *       sure to set the base field's name method this is used to populate and save.
     *       <p>
     *       ex: BaseTextField.setName("DefaultServerOptionsVariable");
     *       <p>
     *       Two recursive methods populate and save the data to the server
     *       <p>
     *       findAndPopulateTextAndCheckBoxes(JPanel) findAndSaveConfigs(JPanel)
     *       <p>
     *       This change to the code removes the tediousness of having to add a new var to 3 locations when it is use.
     *       Now only 1 location needs to added and that is the vars placement on the tab in the UI.
     */
    public FactionConfigurationDialog(IClient client, String houseName) {

        this.client = client;
        this.houseName = houseName;
        this.windowName = "MekWars " + houseName + " Configuration";

        //TAB PANELS (these are added to the root pane as tabs)
        JPanel repodPanel = new JPanel();
        JPanel influencePanel = new JPanel();// influence settings
        JPanel technicianPanel = new JPanel();
        JPanel unitPanel = new JPanel();
        JPanel unit2Panel = new JPanel();
        JPanel factionPanel = new JPanel();
        JPanel directSellPanel = new JPanel();
        JPanel productionPanel = new JPanel();//was factoryOptions
        JPanel rewardPanel = new JPanel();
        JPanel pilotsPanel = new JPanel();//allows SO's set up pilot options and personal pilot queue options
        JPanel pilotSkillsModPanel = new JPanel();//Allows the SO's to set the mods for each skill type that affects the MM game.
        JPanel pilotSkillsPanel = new JPanel();// allows SO's to select what pilot skills they want for non-Mek unit types.
        JPanel mekPilotSkillsPanel = new JPanel();// allows SO's to select what pilot skills they want for Meks
        JPanel unitLimitsPanel = new JPanel(); // Set limits on units in a player's hangar
        JPanel autoProdPanel = new JPanel(); // Autoproduction
        JPanel freeBuildPanel = new JPanel(); // @salient

        /*
         * INFLUENCE PANEL CONSTRUCTION
         *
         * Influence panel, where admins set influence gain controls (bv limits,
         * etc) and action costs (bm bid, attack, and so on).
         *
         * Use nested layouts. A Box containing a Flow, which in turn contains
         * two Springs
         */
        JPanel influenceBoxPanel = new JPanel();
        JPanel influenceFlowPanel = new JPanel();
        JPanel influenceSpring1 = new JPanel(new SpringLayout());// 7 items
        JPanel influenceSpring2 = new JPanel(new SpringLayout());// 7 items
        JPanel influenceSpring3 = new JPanel(new SpringLayout());
        influenceBoxPanel.setLayout(new BoxLayout(influenceBoxPanel, BoxLayout.Y_AXIS));
        influenceBoxPanel.add(influenceFlowPanel);
        influenceFlowPanel.add(influenceSpring1);
        influenceFlowPanel.add(influenceSpring2);
        influenceFlowPanel.add(influenceSpring3);

        // load spring1 first
        JTextField baseTextField = new JTextField(5);
        influenceSpring1.add(new JLabel("Max Player " + client.moneyOrFluMessage(false, false, -1) + ":",
              SwingConstants.TRAILING));
        baseTextField.setToolTipText(client.moneyOrFluMessage(false, false, -1) + " ceiling");
        baseTextField.setName("InfluenceCeiling");
        influenceSpring1.add(baseTextField);

        baseTextField = new JTextField(5);
        influenceSpring1.add(new JLabel(MESSAGES.getString("xpRollover"), SwingConstants.TRAILING));
        baseTextField.setToolTipText(MESSAGES.getString("amountOfXpThatWillTrigger.toolTip"));
        baseTextField.setName("FluXPRollOverCap");
        influenceSpring1.add(baseTextField);

        baseTextField = new JTextField(5); //@salient
        influenceSpring1.add(new JLabel(client.moneyOrFluMessage(true, true, -1) +
                                              " per " +
                                              client.moneyOrFluMessage(false, true, -1), SwingConstants.TRAILING));
        baseTextField.setToolTipText(
              MESSAGES.getString("theAbilityToConvertFluTo.toolTip"));
        baseTextField.setName("Cbills_Per_Flu");
        influenceSpring1.add(baseTextField);

        baseTextField = new JTextField(5); //@salient
        influenceSpring1.add(new JLabel(client.moneyOrFluMessage(false, true, -1) + " to refresh",
              SwingConstants.TRAILING));
        baseTextField.setToolTipText("The amount of " +
                                           client.moneyOrFluMessage(false, true, -1) +
                                           " needed to refresh a factory");
        baseTextField.setName("FluToRefreshFactory");
        influenceSpring1.add(baseTextField);


        SpringLayoutHelper.setupSpringGrid(influenceSpring1, 2);

        // then set up spring2
        baseTextField = new JTextField(5);
        influenceSpring2.add(new JLabel("Min Time for " + client.moneyOrFluMessage(false, true, -1) + ":",
              SwingConstants.TRAILING));
        baseTextField.setToolTipText(MESSAGES.getString("minimumActiveTimeToReceiveFlu.toolTip"));
        baseTextField.setName("InfluenceTimeMin");
        influenceSpring2.add(baseTextField);

        baseTextField = new JTextField(5);
        influenceSpring2.add(new JLabel(MESSAGES.getString("ceilingPenalty"), SwingConstants.TRAILING));
        baseTextField.setToolTipText(MESSAGES.getString("amountRemovedFromTotalarmiesWhenAn.toolTip"));
        baseTextField.setName("CeilingPenalty");
        influenceSpring2.add(baseTextField);

        baseTextField = new JTextField(5);
        influenceSpring2.add(new JLabel(MESSAGES.getString("floorPenalty"), SwingConstants.TRAILING));
        baseTextField.setToolTipText(MESSAGES.getString("amountRemovedFromTotalarmiesWhenAn.toolTip2"));
        baseTextField.setName("FloorPenalty");
        influenceSpring2.add(baseTextField);

        baseTextField = new JTextField(5);
        influenceSpring2.add(new JLabel(MESSAGES.getString("overlapPenalty"), SwingConstants.TRAILING));
        baseTextField.setToolTipText(MESSAGES.getString("amountRemovedFromTotalarmiesWhen2.toolTip"));
        baseTextField.setName("OverlapPenalty");
        influenceSpring2.add(baseTextField);

        baseTextField = new JTextField(5);
        influenceSpring2.add(new JLabel(client.moneyOrFluMessage(false, true, -1) + " Per Army:",
              SwingConstants.TRAILING));
        baseTextField.setToolTipText("Base amount of " +
                                           client.moneyOrFluMessage(false, false, -1) +
                                           " given for each army");
        baseTextField.setName("BaseInfluence");
        influenceSpring2.add(baseTextField);

        SpringLayoutHelper.setupSpringGrid(influenceSpring2, 2);

        //        influenceSpring3.setBorder(BorderFactory.createTitledBorder("REPOD"));
        //
        //		baseTextField = new JTextField(5); //@salient
        //		influenceSpring3.add(new JLabel("Repod Cost:", SwingConstants.TRAILING));
        //		baseTextField.setToolTipText("<html>Set to 0 to disable.<br>How much flu needed to repod OmniMek<br>Random repods costs 1/2 this value</html>");
        //		baseTextField.setName("FluToRepod");
        //		influenceSpring3.add(baseTextField);
        //
        //		influenceSpring3.add(new JLabel("Rewards Repod Folder: ", SwingConstants.TRAILING));
        //		influenceSpring3.add(new JLabel("**Use the one in Rewards Tab**", SwingConstants.TRAILING));
        //
        //        SpringLayoutHelper.setupSpringGrid(influenceSpring3, 2);

        // springs are it for now. if CBoxes come later, stick them in the box
        // =)
        influencePanel.add(influenceBoxPanel);


        /*
         * REPOD PANEL CONSTRUCTION
         *
         * Repod contols. Costs, factory usage, table options, etc.
         *
         * Use nested layouts. A Box containing a Flow and 3 Springs.
         */
        JPanel repodBoxPanel = new JPanel();
        JPanel repodCBoxGridPanel = new JPanel(new GridLayout(2, 3));
        JPanel repodSpringGrid = new JPanel(new GridLayout(2, 2));
        JPanel refreshSpring = new JPanel(new SpringLayout());
        JPanel cbillSpring = new JPanel(new SpringLayout());
        JPanel componentSpring = new JPanel(new SpringLayout());
        JPanel fluSpring = new JPanel(new SpringLayout());
        repodBoxPanel.setLayout(new BoxLayout(repodBoxPanel, BoxLayout.Y_AXIS));
        repodSpringGrid.add(cbillSpring);
        repodSpringGrid.add(fluSpring);
        repodSpringGrid.add(componentSpring);
        repodSpringGrid.add(refreshSpring);
        repodBoxPanel.add(repodCBoxGridPanel);
        repodBoxPanel.add(repodSpringGrid);

        //set up the flow panel
        JCheckBox baseCheckBox = new JCheckBox("Cost " + client.moneyOrFluMessage(true, true, -1));

        baseCheckBox.setToolTipText("Check to enable " +
                                          client.moneyOrFluMessage(true, true, -1) +
                                          " charges for repods");
        baseCheckBox.setName("DoesRepodCost");
        repodCBoxGridPanel.add(baseCheckBox);

        baseCheckBox = new JCheckBox(MESSAGES.getString("useFactory"));

        baseCheckBox.setToolTipText(MESSAGES.getString("checkToHaveRepoddingUseA.toolTip"));
        baseCheckBox.setName("RepodUsesFactory");
        repodCBoxGridPanel.add(baseCheckBox);

        baseCheckBox = new JCheckBox(MESSAGES.getString("usesComps"));

        baseCheckBox.setToolTipText(MESSAGES.getString("checkToHaveRepoddingConsumeComponents.toolTip"));
        baseCheckBox.setName("RepodUsesComp");
        repodCBoxGridPanel.add(baseCheckBox);

        baseCheckBox = new JCheckBox(MESSAGES.getString("commonTable"));

        baseCheckBox.setToolTipText(MESSAGES.getString("checkToAllowAllFactionsTo.toolTip"));
        baseCheckBox.setName("UseCommonTableForRepod");
        repodCBoxGridPanel.add(baseCheckBox);

        baseCheckBox = new JCheckBox(MESSAGES.getString("allowRandom"));

        baseCheckBox.setToolTipText(MESSAGES.getString("checkToAllowRandomRepods.toolTip"));
        baseCheckBox.setName("RandomRepodAllowed");
        repodCBoxGridPanel.add(baseCheckBox);

        baseCheckBox = new JCheckBox(MESSAGES.getString("randomOnly"));

        baseCheckBox.setToolTipText(MESSAGES.getString("ifCheckedOnlyRandomRepodsAre.toolTip"));
        baseCheckBox.setName("RandomRepodOnly");
        repodCBoxGridPanel.add(baseCheckBox);

        //and then the various springs. MU first.
        baseTextField = new JTextField(5);
        cbillSpring.add(new JLabel("Light " + client.moneyOrFluMessage(true, true, -1) + ":",
              SwingConstants.TRAILING));
        baseTextField.setToolTipText(client.moneyOrFluMessage(true, true, -1) + " required to repod a light unit");
        baseTextField.setName("RepodCostLight");
        cbillSpring.add(baseTextField);

        baseTextField = new JTextField(5);
        cbillSpring.add(new JLabel("Medium " + client.moneyOrFluMessage(true, true, -1) + ":",
              SwingConstants.TRAILING));
        baseTextField.setToolTipText(client.moneyOrFluMessage(true, true, -1) + " required to repod a medium unit");
        baseTextField.setName("RepodCostMedium");
        cbillSpring.add(baseTextField);

        baseTextField = new JTextField(5);
        cbillSpring.add(new JLabel("Heavy " + client.moneyOrFluMessage(true, true, -1) + ":",
              SwingConstants.TRAILING));
        baseTextField.setToolTipText(client.moneyOrFluMessage(true, true, -1) + " required to repod a heavy unit");
        baseTextField.setName("RepodCostHeavy");
        cbillSpring.add(baseTextField);

        baseTextField = new JTextField(5);
        cbillSpring.add(new JLabel("Assault " + client.moneyOrFluMessage(true, true, -1) + ":",
              SwingConstants.TRAILING));
        baseTextField.setToolTipText(client.moneyOrFluMessage(true, true, -1) + " required to repod an assault unit");
        baseTextField.setName("RepodCostAssault");
        cbillSpring.add(baseTextField);

        //now the flu spring
        baseTextField = new JTextField(5);
        fluSpring.add(new JLabel("Light " + client.moneyOrFluMessage(false, true, -1) + ":",
              SwingConstants.TRAILING));
        baseTextField.setToolTipText(client.moneyOrFluMessage(false, true, -1) + " required to repod a light unit");
        baseTextField.setName("RepodFluLight");
        fluSpring.add(baseTextField);

        baseTextField = new JTextField(5);
        fluSpring.add(new JLabel("Medium " + client.moneyOrFluMessage(false, true, -1) + ":",
              SwingConstants.TRAILING));
        baseTextField.setToolTipText(client.moneyOrFluMessage(false, true, -1) + " required to repod a medium unit");
        baseTextField.setName("RepodFluMedium");
        fluSpring.add(baseTextField);

        baseTextField = new JTextField(5);
        fluSpring.add(new JLabel("Heavy " + client.moneyOrFluMessage(false, true, -1) + ":",
              SwingConstants.TRAILING));
        baseTextField.setToolTipText(client.moneyOrFluMessage(false, true, -1) + " required to repod a heavy unit");
        baseTextField.setName("RepodFluHeavy");
        fluSpring.add(baseTextField);

        baseTextField = new JTextField(5);
        fluSpring.add(new JLabel("Assault " + client.moneyOrFluMessage(false, true, -1) + ":",
              SwingConstants.TRAILING));
        baseTextField.setToolTipText(client.moneyOrFluMessage(false, true, -1) +
                                           " required to repod an assault unit");
        baseTextField.setName("RepodFluAssault");
        fluSpring.add(baseTextField);

        //then the component spring ...
        baseTextField = new JTextField(5);
        componentSpring.add(new JLabel(MESSAGES.getString("lightComponents"), SwingConstants.TRAILING));
        baseTextField.setToolTipText(MESSAGES.getString("componentsRequiredToRepodALight.toolTip"));
        baseTextField.setName("RepodCompLight");
        componentSpring.add(baseTextField);

        baseTextField = new JTextField(5);
        componentSpring.add(new JLabel(MESSAGES.getString("mediumComponents"), SwingConstants.TRAILING));
        baseTextField.setToolTipText(MESSAGES.getString("componentsRequiredToRepodAMedium.toolTip"));
        baseTextField.setName("RepodCompMedium");
        componentSpring.add(baseTextField);

        baseTextField = new JTextField(5);
        componentSpring.add(new JLabel(MESSAGES.getString("heavyComponents"), SwingConstants.TRAILING));
        baseTextField.setToolTipText(MESSAGES.getString("componentsRequiredToRepodAHeavy.toolTip"));
        baseTextField.setName("RepodCompHeavy");
        componentSpring.add(baseTextField);

        baseTextField = new JTextField(5);
        componentSpring.add(new JLabel(MESSAGES.getString("assaultComponents"), SwingConstants.TRAILING));
        baseTextField.setToolTipText(MESSAGES.getString("componentsRequiredToRepodAnAssault.toolTip"));
        baseTextField.setName("RepodCompAssault");
        componentSpring.add(baseTextField);

        //then, the refresh times
        baseTextField = new JTextField(5);
        refreshSpring.add(new JLabel(MESSAGES.getString("lightRefresh"), SwingConstants.TRAILING));
        baseTextField.setToolTipText(MESSAGES.getString("numMiniticksRequiresToRefreshA.toolTip"));
        baseTextField.setName("RepodRefreshTimeLight");
        refreshSpring.add(baseTextField);

        baseTextField = new JTextField(5);
        refreshSpring.add(new JLabel(MESSAGES.getString("mediumRefresh"), SwingConstants.TRAILING));
        baseTextField.setToolTipText(MESSAGES.getString("numMiniticksRequiresToRefreshA.toolTip2"));
        baseTextField.setName("RepodRefreshTimeMedium");
        refreshSpring.add(baseTextField);

        baseTextField = new JTextField(5);
        refreshSpring.add(new JLabel(MESSAGES.getString("heavyRefresh"), SwingConstants.TRAILING));
        baseTextField.setToolTipText(MESSAGES.getString("numMiniticksRequiresToRefreshA.toolTip3"));
        baseTextField.setName("RepodRefreshTimeHeavy");
        refreshSpring.add(baseTextField);

        baseTextField = new JTextField(5);
        refreshSpring.add(new JLabel(MESSAGES.getString("assaultRefresh"), SwingConstants.TRAILING));
        baseTextField.setToolTipText(MESSAGES.getString("numMiniticksRequiresToRefreshA.toolTip4"));
        baseTextField.setName("RepodRefreshTimeAssault");
        refreshSpring.add(baseTextField);

        //and last, the random modifier
        JPanel repodRandomFlowTemp = new JPanel(new SpringLayout());
        baseTextField = new JTextField(5);
        repodRandomFlowTemp.add(new JLabel(MESSAGES.getString("percentOfCostForRandom"), SwingConstants.TRAILING));
        baseTextField.setToolTipText(
              MESSAGES.getString("amountToReduceRepodCostsWhen.toolTip"));
        baseTextField.setName("RepodRandomMod");
        repodRandomFlowTemp.add(baseTextField);

        baseTextField = new JTextField(5);
        repodRandomFlowTemp.add(new JLabel(MESSAGES.getString("noFactoryRepodFolder"), SwingConstants.TRAILING));
        baseTextField.setToolTipText(
              MESSAGES.getString("ifRepodingDoesNotUseFactories.toolTip"));
        baseTextField.setName("NoFactoryRepodFolder");
        repodRandomFlowTemp.add(baseTextField);

        //finalize the layout.
        SpringLayoutHelper.setupSpringGrid(cbillSpring, 4, 2);
        SpringLayoutHelper.setupSpringGrid(fluSpring, 4, 2);
        SpringLayoutHelper.setupSpringGrid(refreshSpring, 4, 2);
        SpringLayoutHelper.setupSpringGrid(componentSpring, 4, 2);
        SpringLayoutHelper.setupSpringGrid(repodRandomFlowTemp, 1, 4);
        repodBoxPanel.add(repodRandomFlowTemp);//add the temp panel for the mod. this needs to be rewritten.
        repodPanel.add(repodBoxPanel);

        /*
         * TECH PANEL CONSTRUCTION
         *
         * Technician (and bays from XP) options.
         */
        JPanel techsBox = new JPanel();
        techsBox.setLayout(new BoxLayout(techsBox, BoxLayout.Y_AXIS));
        JPanel techsCBoxFlow = new JPanel();
        JPanel techsSendRecPayFlow = new JPanel();
        JPanel techSpring = new JPanel(new SpringLayout());
        techsBox.add(techsCBoxFlow);
        techsBox.add(techsSendRecPayFlow);
        techsBox.add(techSpring);

        //the basic CBox flow
        baseCheckBox = new JCheckBox(MESSAGES.getString("useTechs"));
        baseCheckBox.setToolTipText(MESSAGES.getString("uncheckingDisablesTechniciansNotAdvised.toolTip"));

        baseCheckBox.setName("UseTechnicians");
        techsCBoxFlow.add(baseCheckBox);

        baseCheckBox = new JCheckBox(MESSAGES.getString("useXp"));

        baseCheckBox.setToolTipText(MESSAGES.getString("checkGrantsAdditionalTechniciansWXp.toolTip"));
        baseCheckBox.setName("UseExperience");
        techsCBoxFlow.add(baseCheckBox);

        baseCheckBox = new JCheckBox(MESSAGES.getString("decreasingCost"));

        baseCheckBox.setToolTipText(MESSAGES.getString("checkingLowersTechHiringCostsW.toolTip"));
        baseCheckBox.setName("DecreasingTechCost");
        techsCBoxFlow.add(baseCheckBox);

        //the sendRecPay flow.
        baseCheckBox = new JCheckBox(MESSAGES.getString("senderPays"));

        baseCheckBox.setToolTipText(MESSAGES.getString("ifCheckedAPlayerSendingA.toolTip"));
        baseCheckBox.setName("SenderPaysOnTransfer");
        techsSendRecPayFlow.add(baseCheckBox);

        baseCheckBox = new JCheckBox(MESSAGES.getString("recipientPays"));

        baseCheckBox.setToolTipText(MESSAGES.getString("ifCheckedAPlayerReceivingA.toolTip"));
        baseCheckBox.setName("ReceiverPaysOnTransfer");
        techsSendRecPayFlow.add(baseCheckBox);

        //set up the spring
        baseTextField = new JTextField(5);
        techSpring.add(new JLabel(MESSAGES.getString("baseTechCost"), SwingConstants.TRAILING));
        baseTextField.setToolTipText(MESSAGES.getString("startingCostToHireATechnician.toolTip"));
        baseTextField.setName("BaseTechCost");
        techSpring.add(baseTextField);

        baseTextField = new JTextField(5);
        techSpring.add(new JLabel(MESSAGES.getString("xpForDecrease"), SwingConstants.TRAILING));
        baseTextField.setToolTipText("Amount of XP required to reduce hiring cost by 1 " +
                                           client.moneyOrFluMessage(true, true, -1));
        baseTextField.setName("XPForDecrease");
        techSpring.add(baseTextField);

        baseTextField = new JTextField(5);
        techSpring.add(new JLabel(MESSAGES.getString("minimumTechCost"), SwingConstants.TRAILING));
        baseTextField.setToolTipText(MESSAGES.getString("lowestHiringPriceXpCannotReduce.toolTip"));
        baseTextField.setName("MinimumTechCost");
        techSpring.add(baseTextField);

        baseTextField = new JTextField(5);
        techSpring.add(new JLabel(MESSAGES.getString("additivePerTech"), SwingConstants.TRAILING));
        baseTextField.setToolTipText("<HTML>" +
                                           "Use additive costs -- each tech costs as much as the last one, plus the additive. EG -<br>" +
                                           "with .05 set, the first tech would cost .05, the second .10, the third .15, the fourth .20,<br>" +
                                           "such that your first 4 techs cost haf a Cbill (total) to maintain, while the 10th tech costs<br>" +
                                           "half a " +
                                           client.moneyOrFluMessage(true, true, -1) +
                                           " all by himself. A cap on this price can be set, after which there is no further<br>" +
                                           "increase. The ceiling ABSOLUTELY MUST be a multiple of the additive.</HTML>");
        baseTextField.setName("AdditivePerTech");
        techSpring.add(baseTextField);

        baseTextField = new JTextField(5);
        techSpring.add(new JLabel(MESSAGES.getString("additiveCeiling"), SwingConstants.TRAILING));
        baseTextField.setToolTipText(MESSAGES.getString("additiveCeilingPostGamePerTech.toolTip"));
        baseTextField.setName("AdditiveCostCeiling");
        techSpring.add(baseTextField);

        baseTextField = new JTextField(5);
        techSpring.add(new JLabel(MESSAGES.getString("transferPayment"), SwingConstants.TRAILING));
        baseTextField.setToolTipText(MESSAGES.getString("percentageOfUsualPostGameCost.toolTip"));
        baseTextField.setName("TransferPayment");
        techSpring.add(baseTextField);

        baseTextField = new JTextField(5);
        techSpring.add(new JLabel(MESSAGES.getString("maintIncrease"), SwingConstants.TRAILING));
        baseTextField.setToolTipText(MESSAGES.getString("amountMaintainanceLevelIsIncreasedEach.toolTip"));
        baseTextField.setName("MaintainanceIncrease");
        techSpring.add(baseTextField);

        baseTextField = new JTextField(5);
        techSpring.add(new JLabel(MESSAGES.getString("maintDecrease"), SwingConstants.TRAILING));
        baseTextField.setToolTipText(MESSAGES.getString("amountMaintainanceLevelIsLoweredEach.toolTip"));
        baseTextField.setName("MaintainanceDecrease");
        techSpring.add(baseTextField);

        baseTextField = new JTextField(5);
        techSpring.add(new JLabel(MESSAGES.getString("baseUnmaintLevel"), SwingConstants.TRAILING));
        baseTextField.setToolTipText(MESSAGES.getString("mainatainanceLevelSetWhenAUnit.toolTip"));
        baseTextField.setName("BaseUnmaintainedLevel");
        techSpring.add(baseTextField);

        baseTextField = new JTextField(5);
        techSpring.add(new JLabel(MESSAGES.getString("unmaintainPenalty"), SwingConstants.TRAILING));
        baseTextField.setToolTipText(
              MESSAGES.getString("maintainanceReductionForUnitsWhichAre.toolTip"));
        baseTextField.setName("UnmaintainedPenalty");
        techSpring.add(baseTextField);

        baseTextField = new JTextField(5);
        techSpring.add(new JLabel(MESSAGES.getString("transferScrapLevel"), SwingConstants.TRAILING));
        baseTextField.setToolTipText(
              MESSAGES.getString("unitsOrUnderThisMaintLevel.toolTip"));
        baseTextField.setName("TransferScrapLevel");
        techSpring.add(baseTextField);

        baseTextField = new JTextField(5);
        techSpring.add(new JLabel(MESSAGES.getString("techsToProtoPointRatio"), SwingConstants.TRAILING));
        baseTextField.setToolTipText(MESSAGES.getString("ratioOfTechsTo5Protos.toolTip"));
        baseTextField.setName("TechsToProtoPointRatio");
        techSpring.add(baseTextField);

        baseTextField = new JTextField(5);
        techSpring.add(new JLabel(MESSAGES.getString("techsPerLightMek"), SwingConstants.TRAILING));
        baseTextField.setToolTipText(MESSAGES.getString("numberOfTechsItTakesTo.toolTip"));
        baseTextField.setName("TechsForLightMek");
        techSpring.add(baseTextField);

        baseTextField = new JTextField(5);
        techSpring.add(new JLabel(MESSAGES.getString("techsPerMediumMek"), SwingConstants.TRAILING));
        baseTextField.setToolTipText(MESSAGES.getString("numberOfTechsItTakesTo.toolTip2"));
        baseTextField.setName("TechsForMediumMek");
        techSpring.add(baseTextField);

        baseTextField = new JTextField(5);
        techSpring.add(new JLabel(MESSAGES.getString("techsPerHeavyMek"), SwingConstants.TRAILING));
        baseTextField.setToolTipText(MESSAGES.getString("numberOfTechsItTakesTo.toolTip3"));
        baseTextField.setName("TechsForHeavyMek");
        techSpring.add(baseTextField);

        baseTextField = new JTextField(5);
        techSpring.add(new JLabel(MESSAGES.getString("techsPerAssaultMek"), SwingConstants.TRAILING));
        baseTextField.setToolTipText(MESSAGES.getString("numberOfTechsItTakesTo.toolTip4"));
        baseTextField.setName("TechsForAssaultMek");
        techSpring.add(baseTextField);

        baseTextField = new JTextField(5);
        techSpring.add(new JLabel(MESSAGES.getString("techsPerLightVehicle"), SwingConstants.TRAILING));
        baseTextField.setToolTipText(MESSAGES.getString("numberOfTechsItTakesTo.toolTip5"));
        baseTextField.setName("TechsForLightVehicle");
        techSpring.add(baseTextField);

        baseTextField = new JTextField(5);
        techSpring.add(new JLabel(MESSAGES.getString("techsPerMediumVehicle"), SwingConstants.TRAILING));
        baseTextField.setToolTipText(MESSAGES.getString("numberOfTechsItTakesTo.toolTip6"));
        baseTextField.setName("TechsForMediumVehicle");
        techSpring.add(baseTextField);

        baseTextField = new JTextField(5);
        techSpring.add(new JLabel(MESSAGES.getString("techsPerHeavyVehicle"), SwingConstants.TRAILING));
        baseTextField.setToolTipText(MESSAGES.getString("numberOfTechsItTakesTo.toolTip7"));
        baseTextField.setName("TechsForHeavyVehicle");
        techSpring.add(baseTextField);

        baseTextField = new JTextField(5);
        techSpring.add(new JLabel(MESSAGES.getString("techsPerAssaultVehicle"), SwingConstants.TRAILING));
        baseTextField.setToolTipText(MESSAGES.getString("numberOfTechsItTakesTo.toolTip8"));
        baseTextField.setName("TechsForAssaultVehicle");
        techSpring.add(baseTextField);

        baseTextField = new JTextField(5);
        techSpring.add(new JLabel(MESSAGES.getString("techsPerLightInfantry"), SwingConstants.TRAILING));
        baseTextField.setToolTipText(MESSAGES.getString("numberOfTechsItTakesTo.toolTip9"));
        baseTextField.setName("TechsForLightInfantry");
        techSpring.add(baseTextField);

        baseTextField = new JTextField(5);
        techSpring.add(new JLabel(MESSAGES.getString("techsPerMediumInfantry"), SwingConstants.TRAILING));
        baseTextField.setToolTipText(MESSAGES.getString("numberOfTechsItTakesTo.toolTip10"));
        baseTextField.setName("TechsForMediumInfantry");
        techSpring.add(baseTextField);

        baseTextField = new JTextField(5);
        techSpring.add(new JLabel(MESSAGES.getString("techsPerHeavyInfantry"), SwingConstants.TRAILING));
        baseTextField.setToolTipText(MESSAGES.getString("numberOfTechsItTakesTo.toolTip11"));
        baseTextField.setName("TechsForHeavyInfantry");
        techSpring.add(baseTextField);

        baseTextField = new JTextField(5);
        techSpring.add(new JLabel(MESSAGES.getString("techsPerAssaultInfantry"), SwingConstants.TRAILING));
        baseTextField.setToolTipText(MESSAGES.getString("numberOfTechsItTakesTo.toolTip12"));
        baseTextField.setName("TechsForAssaultInfantry");
        techSpring.add(baseTextField);

        baseTextField = new JTextField(5);
        techSpring.add(new JLabel(MESSAGES.getString("techsPerLightBattlearmor"), SwingConstants.TRAILING));
        baseTextField.setToolTipText(MESSAGES.getString("numberOfTechsItTakesTo.toolTip13"));
        baseTextField.setName("TechsForLightBattleArmor");
        techSpring.add(baseTextField);

        baseTextField = new JTextField(5);
        techSpring.add(new JLabel(MESSAGES.getString("techsPerMediumBattlearmor"), SwingConstants.TRAILING));
        baseTextField.setToolTipText(MESSAGES.getString("numberOfTechsItTakesTo.toolTip14"));
        baseTextField.setName("TechsForMediumBattleArmor");
        techSpring.add(baseTextField);

        baseTextField = new JTextField(5);
        techSpring.add(new JLabel(MESSAGES.getString("techsPerHeavyBattlearmor"), SwingConstants.TRAILING));
        baseTextField.setToolTipText(MESSAGES.getString("numberOfTechsItTakesTo.toolTip15"));
        baseTextField.setName("TechsForHeavyBattleArmor");
        techSpring.add(baseTextField);

        baseTextField = new JTextField(5);
        techSpring.add(new JLabel(MESSAGES.getString("techsPerAssaultBattlearmor"), SwingConstants.TRAILING));
        baseTextField.setToolTipText(MESSAGES.getString("numberOfTechsItTakesTo.toolTip16"));
        baseTextField.setName("TechsForAssaultBattleArmor");
        techSpring.add(baseTextField);

        baseTextField = new JTextField(5);
        techSpring.add(new JLabel(MESSAGES.getString("techsPerLightAero"), SwingConstants.TRAILING));
        baseTextField.setToolTipText(MESSAGES.getString("numberOfTechsItTakesTo.toolTip17"));
        baseTextField.setName("TechsForLightAero");
        techSpring.add(baseTextField);

        baseTextField = new JTextField(5);
        techSpring.add(new JLabel(MESSAGES.getString("techsPerMediumAero"), SwingConstants.TRAILING));
        baseTextField.setToolTipText(MESSAGES.getString("numberOfTechsItTakesTo.toolTip18"));
        baseTextField.setName("TechsForMediumAero");
        techSpring.add(baseTextField);

        baseTextField = new JTextField(5);
        techSpring.add(new JLabel(MESSAGES.getString("techsPerHeavyAero"), SwingConstants.TRAILING));
        baseTextField.setToolTipText(MESSAGES.getString("numberOfTechsItTakesTo.toolTip19"));
        baseTextField.setName("TechsForHeavyAero");
        techSpring.add(baseTextField);

        baseTextField = new JTextField(5);
        techSpring.add(new JLabel(MESSAGES.getString("techsPerAssaultAero"), SwingConstants.TRAILING));
        baseTextField.setToolTipText(MESSAGES.getString("numberOfTechsItTakesTo.toolTip20"));
        baseTextField.setName("TechsForAssaultAero");
        techSpring.add(baseTextField);

        SpringLayoutHelper.setupSpringGrid(techSpring, 4);

        //finalize the layout
        technicianPanel.add(techsBox);

        /*
         * PILOT SKILLS Panel
         */
        JPanel vehiclePilotSkillsSpring = new JPanel(new SpringLayout());
        JPanel infantryPilotSkillsSpring = new JPanel(new SpringLayout());
        JPanel protomechPilotSkillsSpring = new JPanel(new SpringLayout());
        JPanel battlearmorPilotSkillsSpring = new JPanel(new SpringLayout());
        JPanel aeroPilotSkillsSpring = new JPanel(new SpringLayout());
        JPanel bannedWSWeaponsSpring = new JPanel(new SpringLayout());
        Dimension fieldSize = SpringLayoutHelper.getTextFieldSize(4);

        JPanel mainSpring = new JPanel(new SpringLayout());

        vehiclePilotSkillsSpring.add(new JLabel(MESSAGES.getString("vee"), SwingConstants.TRAILING));
        vehiclePilotSkillsSpring.add(new JLabel(MESSAGES.getString("crewSkills"), SwingConstants.LEADING));

        baseTextField = new JTextField(3);
        baseTextField.setMaximumSize(fieldSize);
        baseTextField.setPreferredSize(fieldSize);
        baseTextField.setMinimumSize(fieldSize);
        vehiclePilotSkillsSpring.add(new JLabel(MESSAGES.getString("ma"), SwingConstants.TRAILING));
        if (Boolean.parseBoolean(client.getServerConfigs("PlayersCanBuyPilotUpgrades"))) {
            baseTextField.setToolTipText(
                  MESSAGES.getString("setCostForAPilotTo.toolTip"));
        } else {
            baseTextField.setToolTipText(MESSAGES.getString("setChanceForAPilotTo.toolTip"));
        }
        baseTextField.setName("chanceforMAforVehicle");
        vehiclePilotSkillsSpring.add(baseTextField);

        baseTextField = new JTextField(3);
        baseTextField.setMaximumSize(fieldSize);
        baseTextField.setPreferredSize(fieldSize);
        vehiclePilotSkillsSpring.add(new JLabel(MESSAGES.getString("nap"), SwingConstants.TRAILING));
        if (Boolean.parseBoolean(client.getServerConfigs("PlayersCanBuyPilotUpgrades"))) {
            baseTextField.setToolTipText(
                  MESSAGES.getString("setCostForAPilotTo.toolTip2"));
        } else {
            baseTextField.setToolTipText(
                  MESSAGES.getString("setChanceForAPilotTo.toolTip2"));
        }
        baseTextField.setName("chanceforNAPforVehicle");
        vehiclePilotSkillsSpring.add(baseTextField);

        baseTextField = new JTextField(3);
        baseTextField.setMaximumSize(fieldSize);
        baseTextField.setPreferredSize(fieldSize);
        vehiclePilotSkillsSpring.add(new JLabel(MESSAGES.getString("nag"), SwingConstants.TRAILING));
        if (Boolean.parseBoolean(client.getServerConfigs("PlayersCanBuyPilotUpgrades"))) {
            baseTextField.setToolTipText(
                  MESSAGES.getString("setCostForAPilotTo.toolTip3"));
        } else {
            baseTextField.setToolTipText(
                  MESSAGES.getString("setChanceForAPilotTo.toolTip3"));
        }
        baseTextField.setName("chanceforNAGforVehicle");
        vehiclePilotSkillsSpring.add(baseTextField);

        baseTextField = new JTextField(3);
        baseTextField.setMaximumSize(fieldSize);
        baseTextField.setPreferredSize(fieldSize);
        vehiclePilotSkillsSpring.add(new JLabel(MESSAGES.getString("at"), SwingConstants.TRAILING));
        if (Boolean.parseBoolean(client.getServerConfigs("PlayersCanBuyPilotUpgrades"))) {
            baseTextField.setToolTipText(
                  MESSAGES.getString("setCostForAPilotTo.toolTip4"));
        } else {
            baseTextField.setToolTipText(MESSAGES.getString("setChanceForAPilotTo.toolTip4"));
        }
        baseTextField.setName("chanceforATforVehicle");
        vehiclePilotSkillsSpring.add(baseTextField);

        baseTextField = new JTextField(3);
        baseTextField.setMaximumSize(fieldSize);
        baseTextField.setPreferredSize(fieldSize);
        vehiclePilotSkillsSpring.add(new JLabel(MESSAGES.getString("tg"), SwingConstants.TRAILING));
        if (Boolean.parseBoolean(client.getServerConfigs("PlayersCanBuyPilotUpgrades"))) {
            baseTextField.setToolTipText(
                  MESSAGES.getString("setCostForAPilotTo.toolTip5"));
        } else {
            baseTextField.setToolTipText(MESSAGES.getString("setChanceForAPilotTo.toolTip5"));
        }
        baseTextField.setName("chanceforTGforVehicle");
        vehiclePilotSkillsSpring.add(baseTextField);

        baseTextField = new JTextField(3);
        baseTextField.setMaximumSize(fieldSize);
        baseTextField.setPreferredSize(fieldSize);
        vehiclePilotSkillsSpring.add(new JLabel(MESSAGES.getString("ws"), SwingConstants.TRAILING));
        if (Boolean.parseBoolean(client.getServerConfigs("PlayersCanBuyPilotUpgrades"))) {
            baseTextField.setToolTipText(
                  MESSAGES.getString("setCostForAPilotTo.toolTip6"));
        } else {
            baseTextField.setToolTipText(MESSAGES.getString("setChanceForAPilotTo.toolTip6"));
        }
        baseTextField.setName("chanceforWSforVehicle");
        vehiclePilotSkillsSpring.add(baseTextField);

        baseTextField = new JTextField(3);
        baseTextField.setMaximumSize(fieldSize);
        baseTextField.setPreferredSize(fieldSize);
        vehiclePilotSkillsSpring.add(new JLabel("G/B", SwingConstants.TRAILING));
        if (Boolean.parseBoolean(client.getServerConfigs("PlayersCanBuyPilotUpgrades"))) {
            baseTextField.setToolTipText(
                  MESSAGES.getString("setCostForAPilotTo.toolTip7"));
        } else {
            baseTextField.setToolTipText(MESSAGES.getString("setChanceForAPilotTo.toolTip7"));
        }
        baseTextField.setName("chanceforGBforVehicle");
        vehiclePilotSkillsSpring.add(baseTextField);

        baseTextField = new JTextField(3);
        baseTextField.setMaximumSize(fieldSize);
        baseTextField.setPreferredSize(fieldSize);
        vehiclePilotSkillsSpring.add(new JLabel("G/L", SwingConstants.TRAILING));
        if (Boolean.parseBoolean(client.getServerConfigs("PlayersCanBuyPilotUpgrades"))) {
            baseTextField.setToolTipText(
                  MESSAGES.getString("setCostForAPilotTo.toolTip8"));
        } else {
            baseTextField.setToolTipText(MESSAGES.getString("setChanceForAPilotTo.toolTip8"));
        }
        baseTextField.setName("chanceforGLforVehicle");
        vehiclePilotSkillsSpring.add(baseTextField);

        baseTextField = new JTextField(3);
        baseTextField.setMaximumSize(fieldSize);
        baseTextField.setPreferredSize(fieldSize);
        vehiclePilotSkillsSpring.add(new JLabel("G/M", SwingConstants.TRAILING));
        if (Boolean.parseBoolean(client.getServerConfigs("PlayersCanBuyPilotUpgrades"))) {
            baseTextField.setToolTipText(
                  MESSAGES.getString("setCostForAPilotTo.toolTip4"));
        } else {
            baseTextField.setToolTipText(MESSAGES.getString("setChanceForAPilotTo.toolTip4"));
        }
        baseTextField.setName("chanceforGMforVehicle");
        vehiclePilotSkillsSpring.add(baseTextField);

        baseTextField = new JTextField(3);
        baseTextField.setMaximumSize(fieldSize);
        baseTextField.setPreferredSize(fieldSize);
        vehiclePilotSkillsSpring.add(new JLabel(MESSAGES.getString("trait"), SwingConstants.TRAILING));
        if (Boolean.parseBoolean(client.getServerConfigs("PlayersCanBuyPilotUpgrades"))) {
            baseTextField.setToolTipText(MESSAGES.getString("setCostForAPilotTo.toolTip9"));
        } else {
            baseTextField.setToolTipText(MESSAGES.getString("setChanceForAPilotTo.toolTip9"));
        }
        baseTextField.setName("chanceforTNforVehicle");
        vehiclePilotSkillsSpring.add(baseTextField);

        baseTextField = new JTextField(3);
        baseTextField.setMaximumSize(fieldSize);
        baseTextField.setPreferredSize(fieldSize);
        vehiclePilotSkillsSpring.add(new JLabel(MESSAGES.getString("ei"), SwingConstants.TRAILING));
        if (Boolean.parseBoolean(client.getServerConfigs("PlayersCanBuyPilotUpgrades"))) {
            baseTextField.setToolTipText(
                  MESSAGES.getString("setCostForAPilotTo.toolTip10"));
        } else {
            baseTextField.setToolTipText(MESSAGES.getString("setChanceForAPilotTo.toolTip10"));
        }
        baseTextField.setName("chanceforEIforVehicle");
        vehiclePilotSkillsSpring.add(baseTextField);

        baseTextField = new JTextField(3);
        baseTextField.setMaximumSize(fieldSize);
        baseTextField.setPreferredSize(fieldSize);
        vehiclePilotSkillsSpring.add(new JLabel(MESSAGES.getString("gt"), SwingConstants.TRAILING));
        if (Boolean.parseBoolean(client.getServerConfigs("PlayersCanBuyPilotUpgrades"))) {
            baseTextField.setToolTipText(
                  MESSAGES.getString("setCostForAPilotTo.toolTip11"));
        } else {
            baseTextField.setToolTipText(MESSAGES.getString("setChanceForAPilotTo.toolTip11"));
        }
        baseTextField.setName("chanceforGTforVehicle");
        vehiclePilotSkillsSpring.add(baseTextField);

        baseTextField = new JTextField(3);
        baseTextField.setMaximumSize(fieldSize);
        baseTextField.setPreferredSize(fieldSize);
        vehiclePilotSkillsSpring.add(new JLabel(MESSAGES.getString("qs"), SwingConstants.TRAILING));
        if (Boolean.parseBoolean(client.getServerConfigs("PlayersCanBuyPilotUpgrades"))) {
            baseTextField.setToolTipText(
                  MESSAGES.getString("setCostForAPilotTo.toolTip12"));
        } else {
            baseTextField.setToolTipText(MESSAGES.getString("setChanceForAPilotTo.toolTip12"));
        }
        baseTextField.setName("chanceforQSforVehicle");
        vehiclePilotSkillsSpring.add(baseTextField);

        baseTextField = new JTextField(3);
        baseTextField.setMaximumSize(fieldSize);
        baseTextField.setPreferredSize(fieldSize);
        vehiclePilotSkillsSpring.add(new JLabel(MESSAGES.getString("vdni"), SwingConstants.TRAILING));
        if (Boolean.parseBoolean(client.getServerConfigs("PlayersCanBuyPilotUpgrades"))) {
            baseTextField.setToolTipText(
                  MESSAGES.getString("setCostForAPilotTo.toolTip13"));
        } else {
            baseTextField.setToolTipText(MESSAGES.getString("setChanceForAPilotTo.toolTip13"));
        }
        baseTextField.setName("chanceforVDNIforVehicle");
        vehiclePilotSkillsSpring.add(baseTextField);

        baseTextField = new JTextField(3);
        baseTextField.setMaximumSize(fieldSize);
        baseTextField.setPreferredSize(fieldSize);
        vehiclePilotSkillsSpring.add(new JLabel(MESSAGES.getString("bvdni"), SwingConstants.TRAILING));
        if (Boolean.parseBoolean(client.getServerConfigs("PlayersCanBuyPilotUpgrades"))) {
            baseTextField.setToolTipText(
                  MESSAGES.getString("setCostForAPilotTo.toolTip14"));
        } else {
            baseTextField.setToolTipText(
                  MESSAGES.getString("setChanceForAPilotTo.toolTip14"));
        }
        baseTextField.setName("chanceforBVDNIforVehicle");
        vehiclePilotSkillsSpring.add(baseTextField);

        baseTextField = new JTextField(3);
        baseTextField.setMaximumSize(fieldSize);
        baseTextField.setPreferredSize(fieldSize);
        vehiclePilotSkillsSpring.add(new JLabel(MESSAGES.getString("ps"), SwingConstants.TRAILING));
        if (Boolean.parseBoolean(client.getServerConfigs("PlayersCanBuyPilotUpgrades"))) {
            baseTextField.setToolTipText(
                  MESSAGES.getString("setCostForAPilotTo.toolTip15"));
        } else {
            baseTextField.setToolTipText(MESSAGES.getString("setChanceForAPilotTo.toolTip15"));
        }
        baseTextField.setName("chanceforPSforVehicle");
        vehiclePilotSkillsSpring.add(baseTextField);

        infantryPilotSkillsSpring.add(new JLabel(MESSAGES.getString("inf"), SwingConstants.TRAILING));
        infantryPilotSkillsSpring.add(new JLabel(MESSAGES.getString("squadSkills"), SwingConstants.LEADING));

        baseTextField = new JTextField(3);
        baseTextField.setMaximumSize(fieldSize);
        baseTextField.setPreferredSize(fieldSize);
        infantryPilotSkillsSpring.add(new JLabel(MESSAGES.getString("ma"), SwingConstants.TRAILING));
        if (Boolean.parseBoolean(client.getServerConfigs("PlayersCanBuyPilotUpgrades"))) {
            baseTextField.setToolTipText(
                  MESSAGES.getString("setCostForAPilotTo.toolTip16"));
        } else {
            baseTextField.setToolTipText(MESSAGES.getString("setChanceForAPilotTo.toolTip"));
        }
        baseTextField.setName("chanceforMAforInfantry");
        infantryPilotSkillsSpring.add(baseTextField);

        baseTextField = new JTextField(3);
        baseTextField.setMaximumSize(fieldSize);
        baseTextField.setPreferredSize(fieldSize);
        infantryPilotSkillsSpring.add(new JLabel(MESSAGES.getString("nap"), SwingConstants.TRAILING));
        if (Boolean.parseBoolean(client.getServerConfigs("PlayersCanBuyPilotUpgrades"))) {
            baseTextField.setToolTipText(
                  MESSAGES.getString("setCostForAPilotTo.toolTip17"));
        } else {
            baseTextField.setToolTipText(
                  MESSAGES.getString("setChanceForAPilotTo.toolTip2"));
        }
        baseTextField.setName("chanceforNAPforInfantry");
        infantryPilotSkillsSpring.add(baseTextField);

        baseTextField = new JTextField(3);
        baseTextField.setMaximumSize(fieldSize);
        baseTextField.setPreferredSize(fieldSize);
        infantryPilotSkillsSpring.add(new JLabel(MESSAGES.getString("nag"), SwingConstants.TRAILING));
        if (Boolean.parseBoolean(client.getServerConfigs("PlayersCanBuyPilotUpgrades"))) {
            baseTextField.setToolTipText(
                  MESSAGES.getString("setCostForAPilotTo.toolTip18"));
        } else {
            baseTextField.setToolTipText(
                  MESSAGES.getString("setChanceForAPilotTo.toolTip3"));
        }
        baseTextField.setName("chanceforNAGforInfantry");
        infantryPilotSkillsSpring.add(baseTextField);

        baseTextField = new JTextField(3);
        baseTextField.setMaximumSize(fieldSize);
        baseTextField.setPreferredSize(fieldSize);
        infantryPilotSkillsSpring.add(new JLabel(MESSAGES.getString("at"), SwingConstants.TRAILING));
        if (Boolean.parseBoolean(client.getServerConfigs("PlayersCanBuyPilotUpgrades"))) {
            baseTextField.setToolTipText(
                  MESSAGES.getString("setCostForAPilotTo.toolTip19"));
        } else {
            baseTextField.setToolTipText(MESSAGES.getString("setChanceForAPilotTo.toolTip16"));
        }
        baseTextField.setName("chanceforATforInfantry");
        infantryPilotSkillsSpring.add(baseTextField);

        baseTextField = new JTextField(3);
        baseTextField.setMaximumSize(fieldSize);
        baseTextField.setPreferredSize(fieldSize);
        infantryPilotSkillsSpring.add(new JLabel(MESSAGES.getString("tg"), SwingConstants.TRAILING));
        if (Boolean.parseBoolean(client.getServerConfigs("PlayersCanBuyPilotUpgrades"))) {
            baseTextField.setToolTipText(
                  MESSAGES.getString("setCostForAPilotTo.toolTip20"));
        } else {
            baseTextField.setToolTipText(MESSAGES.getString("setChanceForAPilotTo.toolTip5"));
        }
        baseTextField.setName("chanceforTGforInfantry");
        infantryPilotSkillsSpring.add(baseTextField);

        baseTextField = new JTextField(3);
        baseTextField.setMaximumSize(fieldSize);
        baseTextField.setPreferredSize(fieldSize);
        infantryPilotSkillsSpring.add(new JLabel(MESSAGES.getString("ws"), SwingConstants.TRAILING));
        if (Boolean.parseBoolean(client.getServerConfigs("PlayersCanBuyPilotUpgrades"))) {
            baseTextField.setToolTipText(
                  MESSAGES.getString("setCostForAPilotTo.toolTip21"));
        } else {
            baseTextField.setToolTipText(MESSAGES.getString("setChanceForAPilotTo.toolTip6"));
        }
        baseTextField.setName("chanceforWSforInfantry");
        infantryPilotSkillsSpring.add(baseTextField);

        baseTextField = new JTextField(3);
        baseTextField.setMaximumSize(fieldSize);
        baseTextField.setPreferredSize(fieldSize);
        infantryPilotSkillsSpring.add(new JLabel("G/B", SwingConstants.TRAILING));
        if (Boolean.parseBoolean(client.getServerConfigs("PlayersCanBuyPilotUpgrades"))) {
            baseTextField.setToolTipText(
                  MESSAGES.getString("setCostForAPilotTo.toolTip22"));
        } else {
            baseTextField.setToolTipText(MESSAGES.getString("setChanceForAPilotTo.toolTip7"));
        }
        baseTextField.setName("chanceforGBforInfantry");
        infantryPilotSkillsSpring.add(baseTextField);

        baseTextField = new JTextField(3);
        baseTextField.setMaximumSize(fieldSize);
        baseTextField.setPreferredSize(fieldSize);
        infantryPilotSkillsSpring.add(new JLabel("G/L", SwingConstants.TRAILING));
        if (Boolean.parseBoolean(client.getServerConfigs("PlayersCanBuyPilotUpgrades"))) {
            baseTextField.setToolTipText(
                  MESSAGES.getString("setCostForAPilotTo.toolTip23"));
        } else {
            baseTextField.setToolTipText(MESSAGES.getString("setChanceForAPilotTo.toolTip8"));
        }
        baseTextField.setName("chanceforGLforInfantry");
        infantryPilotSkillsSpring.add(baseTextField);

        baseTextField = new JTextField(3);
        baseTextField.setMaximumSize(fieldSize);
        baseTextField.setPreferredSize(fieldSize);
        infantryPilotSkillsSpring.add(new JLabel("G/M", SwingConstants.TRAILING));
        if (Boolean.parseBoolean(client.getServerConfigs("PlayersCanBuyPilotUpgrades"))) {
            baseTextField.setToolTipText(
                  MESSAGES.getString("setCostForAPilotTo.toolTip24"));
        } else {
            baseTextField.setToolTipText(MESSAGES.getString("setChanceForAPilotTo.toolTip4"));
        }
        baseTextField.setName("chanceforGMforInfantry");
        infantryPilotSkillsSpring.add(baseTextField);

        baseTextField = new JTextField(3);
        baseTextField.setMaximumSize(fieldSize);
        baseTextField.setPreferredSize(fieldSize);
        infantryPilotSkillsSpring.add(new JLabel(MESSAGES.getString("trait"), SwingConstants.TRAILING));
        if (Boolean.parseBoolean(client.getServerConfigs("PlayersCanBuyPilotUpgrades"))) {
            baseTextField.setToolTipText(
                  MESSAGES.getString("setCostForAPilotTo.toolTip25"));
        } else {
            baseTextField.setToolTipText(MESSAGES.getString("setChanceForAPilotTo.toolTip17"));
        }
        baseTextField.setName("chanceforTNforInfantry");
        infantryPilotSkillsSpring.add(baseTextField);

        baseTextField = new JTextField(3);
        baseTextField.setMaximumSize(fieldSize);
        baseTextField.setPreferredSize(fieldSize);
        infantryPilotSkillsSpring.add(new JLabel(MESSAGES.getString("ei"), SwingConstants.TRAILING));
        if (Boolean.parseBoolean(client.getServerConfigs("PlayersCanBuyPilotUpgrades"))) {
            baseTextField.setToolTipText(
                  MESSAGES.getString("setCostForAPilotTo.toolTip10"));
        } else {
            baseTextField.setToolTipText(MESSAGES.getString("setChanceForAPilotTo.toolTip10"));
        }
        baseTextField.setName("chanceforEIforInfantry");
        infantryPilotSkillsSpring.add(baseTextField);

        baseTextField = new JTextField(3);
        baseTextField.setMaximumSize(fieldSize);
        baseTextField.setPreferredSize(fieldSize);
        infantryPilotSkillsSpring.add(new JLabel(MESSAGES.getString("gt"), SwingConstants.TRAILING));
        if (Boolean.parseBoolean(client.getServerConfigs("PlayersCanBuyPilotUpgrades"))) {
            baseTextField.setToolTipText(
                  MESSAGES.getString("setCostForAPilotTo.toolTip26"));
        } else {
            baseTextField.setToolTipText(MESSAGES.getString("setChanceForAPilotTo.toolTip11"));
        }
        baseTextField.setName("chanceforGTforInfantry");
        infantryPilotSkillsSpring.add(baseTextField);

        baseTextField = new JTextField(3);
        baseTextField.setMaximumSize(fieldSize);
        baseTextField.setPreferredSize(fieldSize);
        infantryPilotSkillsSpring.add(new JLabel(MESSAGES.getString("qs"), SwingConstants.TRAILING));
        if (Boolean.parseBoolean(client.getServerConfigs("PlayersCanBuyPilotUpgrades"))) {
            baseTextField.setToolTipText(
                  MESSAGES.getString("setCostForAPilotTo.toolTip27"));
        } else {
            baseTextField.setToolTipText(MESSAGES.getString("setChanceForAPilotTo.toolTip12"));
        }
        baseTextField.setName("chanceforQSforInfantry");
        infantryPilotSkillsSpring.add(baseTextField);

        baseTextField = new JTextField(3);
        baseTextField.setMaximumSize(fieldSize);
        baseTextField.setPreferredSize(fieldSize);
        infantryPilotSkillsSpring.add(new JLabel(MESSAGES.getString("ps"), SwingConstants.TRAILING));
        if (Boolean.parseBoolean(client.getServerConfigs("PlayersCanBuyPilotUpgrades"))) {
            baseTextField.setToolTipText(
                  MESSAGES.getString("setCostForAPilotTo.toolTip15"));
        } else {
            baseTextField.setToolTipText(MESSAGES.getString("setChanceForAPilotTo.toolTip15"));
        }
        baseTextField.setName("chanceforPSforInfantry");
        infantryPilotSkillsSpring.add(baseTextField);

        protomechPilotSkillsSpring.add(new JLabel(MESSAGES.getString("proto"), SwingConstants.TRAILING));
        protomechPilotSkillsSpring.add(new JLabel(MESSAGES.getString("pilotSkills"), SwingConstants.LEADING));

        baseTextField = new JTextField(3);
        baseTextField.setMaximumSize(fieldSize);
        baseTextField.setPreferredSize(fieldSize);
        protomechPilotSkillsSpring.add(new JLabel(MESSAGES.getString("ma"), SwingConstants.TRAILING));
        if (Boolean.parseBoolean(client.getServerConfigs("PlayersCanBuyPilotUpgrades"))) {
            baseTextField.setToolTipText(
                  MESSAGES.getString("setCostForAPilotTo.toolTip16"));
        } else {
            baseTextField.setToolTipText(MESSAGES.getString("setChanceForAPilotTo.toolTip"));
        }
        baseTextField.setName("chanceforMAforProtoMek");
        protomechPilotSkillsSpring.add(baseTextField);

        baseTextField = new JTextField(3);
        baseTextField.setMaximumSize(fieldSize);
        baseTextField.setPreferredSize(fieldSize);
        protomechPilotSkillsSpring.add(new JLabel(MESSAGES.getString("nap"), SwingConstants.TRAILING));
        if (Boolean.parseBoolean(client.getServerConfigs("PlayersCanBuyPilotUpgrades"))) {
            baseTextField.setToolTipText(
                  MESSAGES.getString("setCostForAPilotTo.toolTip17"));
        } else {
            baseTextField.setToolTipText(
                  MESSAGES.getString("setChanceForAPilotTo.toolTip2"));
        }
        baseTextField.setName("chanceforNAPforProtoMek");
        protomechPilotSkillsSpring.add(baseTextField);

        baseTextField = new JTextField(3);
        baseTextField.setMaximumSize(fieldSize);
        baseTextField.setPreferredSize(fieldSize);
        protomechPilotSkillsSpring.add(new JLabel(MESSAGES.getString("nag"), SwingConstants.TRAILING));
        if (Boolean.parseBoolean(client.getServerConfigs("PlayersCanBuyPilotUpgrades"))) {
            baseTextField.setToolTipText(
                  MESSAGES.getString("setCostForAPilotTo.toolTip18"));
        } else {
            baseTextField.setToolTipText(
                  MESSAGES.getString("setChanceForAPilotTo.toolTip3"));
        }
        baseTextField.setName("chanceforNAGforProtoMek");
        protomechPilotSkillsSpring.add(baseTextField);

        baseTextField = new JTextField(3);
        baseTextField.setMaximumSize(fieldSize);
        baseTextField.setPreferredSize(fieldSize);
        protomechPilotSkillsSpring.add(new JLabel(MESSAGES.getString("at"), SwingConstants.TRAILING));
        if (Boolean.parseBoolean(client.getServerConfigs("PlayersCanBuyPilotUpgrades"))) {
            baseTextField.setToolTipText(
                  MESSAGES.getString("setCostForAPilotTo.toolTip19"));
        } else {
            baseTextField.setToolTipText(MESSAGES.getString("setChanceForAPilotTo.toolTip16"));
        }
        baseTextField.setName("chanceforATforProtoMek");
        protomechPilotSkillsSpring.add(baseTextField);

        baseTextField = new JTextField(3);
        baseTextField.setMaximumSize(fieldSize);
        baseTextField.setPreferredSize(fieldSize);
        protomechPilotSkillsSpring.add(new JLabel(MESSAGES.getString("tg"), SwingConstants.TRAILING));
        if (Boolean.parseBoolean(client.getServerConfigs("PlayersCanBuyPilotUpgrades"))) {
            baseTextField.setToolTipText(
                  MESSAGES.getString("setCostForAPilotTo.toolTip20"));
        } else {
            baseTextField.setToolTipText(MESSAGES.getString("setChanceForAPilotTo.toolTip5"));
        }
        baseTextField.setName("chanceforTGforProtoMek");
        protomechPilotSkillsSpring.add(baseTextField);

        baseTextField = new JTextField(3);
        baseTextField.setMaximumSize(fieldSize);
        baseTextField.setPreferredSize(fieldSize);
        protomechPilotSkillsSpring.add(new JLabel(MESSAGES.getString("ws"), SwingConstants.TRAILING));
        if (Boolean.parseBoolean(client.getServerConfigs("PlayersCanBuyPilotUpgrades"))) {
            baseTextField.setToolTipText(
                  MESSAGES.getString("setCostForAPilotTo.toolTip21"));
        } else {
            baseTextField.setToolTipText(MESSAGES.getString("setChanceForAPilotTo.toolTip6"));
        }
        baseTextField.setName("chanceforWSforProtoMek");
        protomechPilotSkillsSpring.add(baseTextField);

        baseTextField = new JTextField(3);
        baseTextField.setMaximumSize(fieldSize);
        baseTextField.setPreferredSize(fieldSize);
        protomechPilotSkillsSpring.add(new JLabel("G/B", SwingConstants.TRAILING));
        if (Boolean.parseBoolean(client.getServerConfigs("PlayersCanBuyPilotUpgrades"))) {
            baseTextField.setToolTipText(
                  MESSAGES.getString("setCostForAPilotTo.toolTip22"));
        } else {
            baseTextField.setToolTipText(MESSAGES.getString("setChanceForAPilotTo.toolTip7"));
        }
        baseTextField.setName("chanceforGBforProtoMek");
        protomechPilotSkillsSpring.add(baseTextField);

        baseTextField = new JTextField(3);
        baseTextField.setMaximumSize(fieldSize);
        baseTextField.setPreferredSize(fieldSize);
        protomechPilotSkillsSpring.add(new JLabel("G/L", SwingConstants.TRAILING));
        if (Boolean.parseBoolean(client.getServerConfigs("PlayersCanBuyPilotUpgrades"))) {
            baseTextField.setToolTipText(
                  MESSAGES.getString("setCostForAPilotTo.toolTip23"));
        } else {
            baseTextField.setToolTipText(MESSAGES.getString("setChanceForAPilotTo.toolTip8"));
        }
        baseTextField.setName("chanceforGLforProtoMek");
        protomechPilotSkillsSpring.add(baseTextField);

        baseTextField = new JTextField(3);
        baseTextField.setMaximumSize(fieldSize);
        baseTextField.setPreferredSize(fieldSize);
        protomechPilotSkillsSpring.add(new JLabel("G/M", SwingConstants.TRAILING));
        if (Boolean.parseBoolean(client.getServerConfigs("PlayersCanBuyPilotUpgrades"))) {
            baseTextField.setToolTipText(
                  MESSAGES.getString("setCostForAPilotTo.toolTip24"));
        } else {
            baseTextField.setToolTipText(MESSAGES.getString("setChanceForAPilotTo.toolTip4"));
        }
        baseTextField.setName("chanceforGMforProtoMek");
        protomechPilotSkillsSpring.add(baseTextField);

        baseTextField = new JTextField(3);
        baseTextField.setMaximumSize(fieldSize);
        baseTextField.setPreferredSize(fieldSize);
        protomechPilotSkillsSpring.add(new JLabel(MESSAGES.getString("trait"), SwingConstants.TRAILING));
        if (Boolean.parseBoolean(client.getServerConfigs("PlayersCanBuyPilotUpgrades"))) {
            baseTextField.setToolTipText(MESSAGES.getString("setCostForAPilotTo.toolTip28"));
        } else {
            baseTextField.setToolTipText(MESSAGES.getString("setChanceForAPilotTo.toolTip18"));
        }
        baseTextField.setName("chanceforTNforProtoMek");
        protomechPilotSkillsSpring.add(baseTextField);

        baseTextField = new JTextField(3);
        baseTextField.setMaximumSize(fieldSize);
        baseTextField.setPreferredSize(fieldSize);
        protomechPilotSkillsSpring.add(new JLabel(MESSAGES.getString("ei"), SwingConstants.TRAILING));
        if (Boolean.parseBoolean(client.getServerConfigs("PlayersCanBuyPilotUpgrades"))) {
            baseTextField.setToolTipText(
                  MESSAGES.getString("setCostForAPilotTo.toolTip10"));
        } else {
            baseTextField.setToolTipText(MESSAGES.getString("setChanceForAPilotTo.toolTip10"));
        }
        baseTextField.setName("chanceforEIforProtoMek");
        protomechPilotSkillsSpring.add(baseTextField);

        baseTextField = new JTextField(3);
        baseTextField.setMaximumSize(fieldSize);
        baseTextField.setPreferredSize(fieldSize);
        protomechPilotSkillsSpring.add(new JLabel(MESSAGES.getString("gt"), SwingConstants.TRAILING));
        if (Boolean.parseBoolean(client.getServerConfigs("PlayersCanBuyPilotUpgrades"))) {
            baseTextField.setToolTipText(
                  MESSAGES.getString("setCostForAPilotTo.toolTip26"));
        } else {
            baseTextField.setToolTipText(MESSAGES.getString("setChanceForAPilotTo.toolTip11"));
        }
        baseTextField.setName("chanceforGTforProtoMek");
        protomechPilotSkillsSpring.add(baseTextField);

        baseTextField = new JTextField(3);
        baseTextField.setMaximumSize(fieldSize);
        baseTextField.setPreferredSize(fieldSize);
        protomechPilotSkillsSpring.add(new JLabel(MESSAGES.getString("qs"), SwingConstants.TRAILING));
        if (Boolean.parseBoolean(client.getServerConfigs("PlayersCanBuyPilotUpgrades"))) {
            baseTextField.setToolTipText(
                  MESSAGES.getString("setCostForAPilotTo.toolTip27"));
        } else {
            baseTextField.setToolTipText(MESSAGES.getString("setChanceForAPilotTo.toolTip12"));
        }
        baseTextField.setName("chanceforQSforProtoMek");
        protomechPilotSkillsSpring.add(baseTextField);

        baseTextField = new JTextField(3);
        baseTextField.setMaximumSize(fieldSize);
        baseTextField.setPreferredSize(fieldSize);
        protomechPilotSkillsSpring.add(new JLabel(MESSAGES.getString("mt"), SwingConstants.TRAILING));
        if (Boolean.parseBoolean(client.getServerConfigs("PlayersCanBuyPilotUpgrades"))) {
            baseTextField.setToolTipText(
                  MESSAGES.getString("setCostForAPilotTo.toolTip29"));
        } else {
            baseTextField.setToolTipText(MESSAGES.getString("setChanceForAPilotTo.toolTip19"));
        }
        baseTextField.setName("chanceforMTforProtoMek");
        protomechPilotSkillsSpring.add(baseTextField);

        battlearmorPilotSkillsSpring.add(new JLabel(MESSAGES.getString("ba"), SwingConstants.TRAILING));
        battlearmorPilotSkillsSpring.add(new JLabel(MESSAGES.getString("squadSkills"), SwingConstants.LEADING));

        baseTextField = new JTextField(3);
        baseTextField.setMaximumSize(fieldSize);
        baseTextField.setPreferredSize(fieldSize);
        battlearmorPilotSkillsSpring.add(new JLabel(MESSAGES.getString("ma"), SwingConstants.TRAILING));
        if (Boolean.parseBoolean(client.getServerConfigs("PlayersCanBuyPilotUpgrades"))) {
            baseTextField.setToolTipText(
                  MESSAGES.getString("setCostForAPilotTo.toolTip16"));
        } else {
            baseTextField.setToolTipText(MESSAGES.getString("setChanceForAPilotTo.toolTip"));
        }
        baseTextField.setName("chanceforMAforBattleArmor");
        battlearmorPilotSkillsSpring.add(baseTextField);

        baseTextField = new JTextField(3);
        baseTextField.setMaximumSize(fieldSize);
        baseTextField.setPreferredSize(fieldSize);
        battlearmorPilotSkillsSpring.add(new JLabel(MESSAGES.getString("nap"), SwingConstants.TRAILING));
        if (Boolean.parseBoolean(client.getServerConfigs("PlayersCanBuyPilotUpgrades"))) {
            baseTextField.setToolTipText(
                  MESSAGES.getString("setCostForAPilotTo.toolTip17"));
        } else {
            baseTextField.setToolTipText(
                  MESSAGES.getString("setChanceForAPilotTo.toolTip2"));
        }
        baseTextField.setName("chanceforNAPforBattleArmor");
        battlearmorPilotSkillsSpring.add(baseTextField);

        baseTextField = new JTextField(3);
        baseTextField.setMaximumSize(fieldSize);
        baseTextField.setPreferredSize(fieldSize);
        battlearmorPilotSkillsSpring.add(new JLabel(MESSAGES.getString("nag"), SwingConstants.TRAILING));
        if (Boolean.parseBoolean(client.getServerConfigs("PlayersCanBuyPilotUpgrades"))) {
            baseTextField.setToolTipText(
                  MESSAGES.getString("setCostForAPilotTo.toolTip18"));
        } else {
            baseTextField.setToolTipText(
                  MESSAGES.getString("setChanceForAPilotTo.toolTip3"));
        }
        baseTextField.setName("chanceforNAGforBattleArmor");
        battlearmorPilotSkillsSpring.add(baseTextField);

        baseTextField = new JTextField(3);
        baseTextField.setMaximumSize(fieldSize);
        baseTextField.setPreferredSize(fieldSize);
        battlearmorPilotSkillsSpring.add(new JLabel(MESSAGES.getString("at"), SwingConstants.TRAILING));
        if (Boolean.parseBoolean(client.getServerConfigs("PlayersCanBuyPilotUpgrades"))) {
            baseTextField.setToolTipText(
                  MESSAGES.getString("setCostForAPilotTo.toolTip19"));
        } else {
            baseTextField.setToolTipText(MESSAGES.getString("setChanceForAPilotTo.toolTip16"));
        }
        baseTextField.setName("chanceforATforBattleArmor");
        battlearmorPilotSkillsSpring.add(baseTextField);

        baseTextField = new JTextField(3);
        baseTextField.setMaximumSize(fieldSize);
        baseTextField.setPreferredSize(fieldSize);
        battlearmorPilotSkillsSpring.add(new JLabel(MESSAGES.getString("tg"), SwingConstants.TRAILING));
        if (Boolean.parseBoolean(client.getServerConfigs("PlayersCanBuyPilotUpgrades"))) {
            baseTextField.setToolTipText(
                  MESSAGES.getString("setCostForAPilotTo.toolTip20"));
        } else {
            baseTextField.setToolTipText(MESSAGES.getString("setChanceForAPilotTo.toolTip5"));
        }
        baseTextField.setName("chanceforTGforBattleArmor");
        battlearmorPilotSkillsSpring.add(baseTextField);

        baseTextField = new JTextField(3);
        baseTextField.setMaximumSize(fieldSize);
        baseTextField.setPreferredSize(fieldSize);
        battlearmorPilotSkillsSpring.add(new JLabel(MESSAGES.getString("ws"), SwingConstants.TRAILING));
        if (Boolean.parseBoolean(client.getServerConfigs("PlayersCanBuyPilotUpgrades"))) {
            baseTextField.setToolTipText(
                  MESSAGES.getString("setCostForAPilotTo.toolTip21"));
        } else {
            baseTextField.setToolTipText(MESSAGES.getString("setChanceForAPilotTo.toolTip6"));
        }
        baseTextField.setName("chanceforWSforBattleArmor");
        battlearmorPilotSkillsSpring.add(baseTextField);

        baseTextField = new JTextField(3);
        baseTextField.setMaximumSize(fieldSize);
        baseTextField.setPreferredSize(fieldSize);
        battlearmorPilotSkillsSpring.add(new JLabel("G/B", SwingConstants.TRAILING));
        if (Boolean.parseBoolean(client.getServerConfigs("PlayersCanBuyPilotUpgrades"))) {
            baseTextField.setToolTipText(
                  MESSAGES.getString("setCostForAPilotTo.toolTip22"));
        } else {
            baseTextField.setToolTipText(MESSAGES.getString("setChanceForAPilotTo.toolTip7"));
        }
        baseTextField.setName("chanceforGBforBattleArmor");
        battlearmorPilotSkillsSpring.add(baseTextField);

        baseTextField = new JTextField(3);
        baseTextField.setMaximumSize(fieldSize);
        baseTextField.setPreferredSize(fieldSize);
        battlearmorPilotSkillsSpring.add(new JLabel("G/L", SwingConstants.TRAILING));
        if (Boolean.parseBoolean(client.getServerConfigs("PlayersCanBuyPilotUpgrades"))) {
            baseTextField.setToolTipText(
                  MESSAGES.getString("setCostForAPilotTo.toolTip23"));
        } else {
            baseTextField.setToolTipText(MESSAGES.getString("setChanceForAPilotTo.toolTip8"));
        }
        baseTextField.setName("chanceforGLforBattleArmor");
        battlearmorPilotSkillsSpring.add(baseTextField);

        baseTextField = new JTextField(3);
        baseTextField.setMaximumSize(fieldSize);
        baseTextField.setPreferredSize(fieldSize);
        battlearmorPilotSkillsSpring.add(new JLabel("G/M", SwingConstants.TRAILING));
        if (Boolean.parseBoolean(client.getServerConfigs("PlayersCanBuyPilotUpgrades"))) {
            baseTextField.setToolTipText(
                  MESSAGES.getString("setCostForAPilotTo.toolTip24"));
        } else {
            baseTextField.setToolTipText(MESSAGES.getString("setChanceForAPilotTo.toolTip4"));
        }
        baseTextField.setName("chanceforGMforBattleArmor");
        battlearmorPilotSkillsSpring.add(baseTextField);

        baseTextField = new JTextField(3);
        baseTextField.setMaximumSize(fieldSize);
        baseTextField.setPreferredSize(fieldSize);
        battlearmorPilotSkillsSpring.add(new JLabel(MESSAGES.getString("trait"), SwingConstants.TRAILING));
        if (Boolean.parseBoolean(client.getServerConfigs("PlayersCanBuyPilotUpgrades"))) {
            baseTextField.setToolTipText(
                  MESSAGES.getString("setCostForAPilotTo.toolTip25"));
        } else {
            baseTextField.setToolTipText(MESSAGES.getString("setChanceForAPilotTo.toolTip17"));
        }
        baseTextField.setName("chanceforTNforBattleArmor");
        battlearmorPilotSkillsSpring.add(baseTextField);

        baseTextField = new JTextField(3);
        baseTextField.setMaximumSize(fieldSize);
        baseTextField.setPreferredSize(fieldSize);
        battlearmorPilotSkillsSpring.add(new JLabel(MESSAGES.getString("ei"), SwingConstants.TRAILING));
        if (Boolean.parseBoolean(client.getServerConfigs("PlayersCanBuyPilotUpgrades"))) {
            baseTextField.setToolTipText(
                  MESSAGES.getString("setCostForAPilotTo.toolTip10"));
        } else {
            baseTextField.setToolTipText(MESSAGES.getString("setChanceForAPilotTo.toolTip10"));
        }
        baseTextField.setName("chanceforEIforBattleArmor");
        battlearmorPilotSkillsSpring.add(baseTextField);

        baseTextField = new JTextField(3);
        baseTextField.setMaximumSize(fieldSize);
        baseTextField.setPreferredSize(fieldSize);
        battlearmorPilotSkillsSpring.add(new JLabel(MESSAGES.getString("gt"), SwingConstants.TRAILING));
        if (Boolean.parseBoolean(client.getServerConfigs("PlayersCanBuyPilotUpgrades"))) {
            baseTextField.setToolTipText(
                  MESSAGES.getString("setCostForAPilotTo.toolTip26"));
        } else {
            baseTextField.setToolTipText(MESSAGES.getString("setChanceForAPilotTo.toolTip11"));
        }
        baseTextField.setName("chanceforGTforBattleArmor");
        battlearmorPilotSkillsSpring.add(baseTextField);

        baseTextField = new JTextField(3);
        baseTextField.setMaximumSize(fieldSize);
        baseTextField.setPreferredSize(fieldSize);
        battlearmorPilotSkillsSpring.add(new JLabel(MESSAGES.getString("qs"), SwingConstants.TRAILING));
        if (Boolean.parseBoolean(client.getServerConfigs("PlayersCanBuyPilotUpgrades"))) {
            baseTextField.setToolTipText(
                  MESSAGES.getString("setCostForAPilotTo.toolTip27"));
        } else {
            baseTextField.setToolTipText(MESSAGES.getString("setChanceForAPilotTo.toolTip12"));
        }
        baseTextField.setName("chanceforQSforBattleArmor");
        battlearmorPilotSkillsSpring.add(baseTextField);

        baseTextField = new JTextField(3);
        baseTextField.setMaximumSize(fieldSize);
        baseTextField.setPreferredSize(fieldSize);
        battlearmorPilotSkillsSpring.add(new JLabel(MESSAGES.getString("ps"), SwingConstants.TRAILING));
        if (Boolean.parseBoolean(client.getServerConfigs("PlayersCanBuyPilotUpgrades"))) {
            baseTextField.setToolTipText(
                  MESSAGES.getString("setCostForAPilotTo.toolTip15"));
        } else {
            baseTextField.setToolTipText(MESSAGES.getString("setChanceForAPilotTo.toolTip15"));
        }
        baseTextField.setName("chanceforPSforBattleArmor");
        battlearmorPilotSkillsSpring.add(baseTextField);

        aeroPilotSkillsSpring.add(new JLabel(MESSAGES.getString("aero"), SwingConstants.TRAILING));
        aeroPilotSkillsSpring.add(new JLabel(MESSAGES.getString("pilotSkills"), SwingConstants.LEADING));

        baseTextField = new JTextField(3);
        baseTextField.setMaximumSize(fieldSize);
        baseTextField.setPreferredSize(fieldSize);
        baseTextField.setMinimumSize(fieldSize);
        aeroPilotSkillsSpring.add(new JLabel(MESSAGES.getString("ma"), SwingConstants.TRAILING));
        if (Boolean.parseBoolean(client.getServerConfigs("PlayersCanBuyPilotUpgrades"))) {
            baseTextField.setToolTipText(
                  MESSAGES.getString("setCostForAPilotTo.toolTip16"));
        } else {
            baseTextField.setToolTipText(MESSAGES.getString("setChanceForAPilotTo.toolTip"));
        }
        baseTextField.setName("chanceforMAforAero");
        aeroPilotSkillsSpring.add(baseTextField);

        baseTextField = new JTextField(3);
        baseTextField.setMaximumSize(fieldSize);
        baseTextField.setPreferredSize(fieldSize);
        aeroPilotSkillsSpring.add(new JLabel(MESSAGES.getString("nap"), SwingConstants.TRAILING));
        if (Boolean.parseBoolean(client.getServerConfigs("PlayersCanBuyPilotUpgrades"))) {
            baseTextField.setToolTipText(
                  MESSAGES.getString("setCostForAPilotTo.toolTip17"));
        } else {
            baseTextField.setToolTipText(
                  MESSAGES.getString("setChanceForAPilotTo.toolTip2"));
        }
        baseTextField.setName("chanceforNAPforAero");
        aeroPilotSkillsSpring.add(baseTextField);

        baseTextField = new JTextField(3);
        baseTextField.setMaximumSize(fieldSize);
        baseTextField.setPreferredSize(fieldSize);
        aeroPilotSkillsSpring.add(new JLabel(MESSAGES.getString("nag"), SwingConstants.TRAILING));
        if (Boolean.parseBoolean(client.getServerConfigs("PlayersCanBuyPilotUpgrades"))) {
            baseTextField.setToolTipText(
                  MESSAGES.getString("setCostForAPilotTo.toolTip18"));
        } else {
            baseTextField.setToolTipText(
                  MESSAGES.getString("setChanceForAPilotTo.toolTip3"));
        }
        baseTextField.setName("chanceforNAGforAero");
        aeroPilotSkillsSpring.add(baseTextField);

        baseTextField = new JTextField(3);
        baseTextField.setMaximumSize(fieldSize);
        baseTextField.setPreferredSize(fieldSize);
        aeroPilotSkillsSpring.add(new JLabel(MESSAGES.getString("at"), SwingConstants.TRAILING));
        if (Boolean.parseBoolean(client.getServerConfigs("PlayersCanBuyPilotUpgrades"))) {
            baseTextField.setToolTipText(
                  MESSAGES.getString("setCostForAPilotTo.toolTip24"));
        } else {
            baseTextField.setToolTipText(MESSAGES.getString("setChanceForAPilotTo.toolTip4"));
        }
        baseTextField.setName("chanceforATforAero");
        aeroPilotSkillsSpring.add(baseTextField);

        baseTextField = new JTextField(3);
        baseTextField.setMaximumSize(fieldSize);
        baseTextField.setPreferredSize(fieldSize);
        aeroPilotSkillsSpring.add(new JLabel(MESSAGES.getString("tg"), SwingConstants.TRAILING));
        if (Boolean.parseBoolean(client.getServerConfigs("PlayersCanBuyPilotUpgrades"))) {
            baseTextField.setToolTipText(
                  MESSAGES.getString("setCostForAPilotTo.toolTip20"));
        } else {
            baseTextField.setToolTipText(MESSAGES.getString("setChanceForAPilotTo.toolTip5"));
        }
        baseTextField.setName("chanceforTGforAero");
        aeroPilotSkillsSpring.add(baseTextField);

        baseTextField = new JTextField(3);
        baseTextField.setMaximumSize(fieldSize);
        baseTextField.setPreferredSize(fieldSize);
        aeroPilotSkillsSpring.add(new JLabel(MESSAGES.getString("ws"), SwingConstants.TRAILING));
        if (Boolean.parseBoolean(client.getServerConfigs("PlayersCanBuyPilotUpgrades"))) {
            baseTextField.setToolTipText(
                  MESSAGES.getString("setCostForAPilotTo.toolTip21"));
        } else {
            baseTextField.setToolTipText(MESSAGES.getString("setChanceForAPilotTo.toolTip6"));
        }
        baseTextField.setName("chanceforWSforAero");
        aeroPilotSkillsSpring.add(baseTextField);

        baseTextField = new JTextField(3);
        baseTextField.setMaximumSize(fieldSize);
        baseTextField.setPreferredSize(fieldSize);
        aeroPilotSkillsSpring.add(new JLabel("G/B", SwingConstants.TRAILING));
        if (Boolean.parseBoolean(client.getServerConfigs("PlayersCanBuyPilotUpgrades"))) {
            baseTextField.setToolTipText(
                  MESSAGES.getString("setCostForAPilotTo.toolTip22"));
        } else {
            baseTextField.setToolTipText(MESSAGES.getString("setChanceForAPilotTo.toolTip7"));
        }
        baseTextField.setName("chanceforGBforAero");
        aeroPilotSkillsSpring.add(baseTextField);

        baseTextField = new JTextField(3);
        baseTextField.setMaximumSize(fieldSize);
        baseTextField.setPreferredSize(fieldSize);
        aeroPilotSkillsSpring.add(new JLabel("G/L", SwingConstants.TRAILING));
        if (Boolean.parseBoolean(client.getServerConfigs("PlayersCanBuyPilotUpgrades"))) {
            baseTextField.setToolTipText(
                  MESSAGES.getString("setCostForAPilotTo.toolTip23"));
        } else {
            baseTextField.setToolTipText(MESSAGES.getString("setChanceForAPilotTo.toolTip8"));
        }
        baseTextField.setName("chanceforGLforAero");
        aeroPilotSkillsSpring.add(baseTextField);

        baseTextField = new JTextField(3);
        baseTextField.setMaximumSize(fieldSize);
        baseTextField.setPreferredSize(fieldSize);
        aeroPilotSkillsSpring.add(new JLabel("G/M", SwingConstants.TRAILING));
        if (Boolean.parseBoolean(client.getServerConfigs("PlayersCanBuyPilotUpgrades"))) {
            baseTextField.setToolTipText(
                  MESSAGES.getString("setCostForAPilotTo.toolTip24"));
        } else {
            baseTextField.setToolTipText(MESSAGES.getString("setChanceForAPilotTo.toolTip4"));
        }
        baseTextField.setName("chanceforGMforAero");
        aeroPilotSkillsSpring.add(baseTextField);

        baseTextField = new JTextField(3);
        baseTextField.setMaximumSize(fieldSize);
        baseTextField.setPreferredSize(fieldSize);
        aeroPilotSkillsSpring.add(new JLabel(MESSAGES.getString("trait"), SwingConstants.TRAILING));
        if (Boolean.parseBoolean(client.getServerConfigs("PlayersCanBuyPilotUpgrades"))) {
            baseTextField.setToolTipText(MESSAGES.getString("setCostForAPilotTo.toolTip9"));
        } else {
            baseTextField.setToolTipText(MESSAGES.getString("setChanceForAPilotTo.toolTip9"));
        }
        baseTextField.setName("chanceforTNforAero");
        aeroPilotSkillsSpring.add(baseTextField);

        baseTextField = new JTextField(3);
        baseTextField.setMaximumSize(fieldSize);
        baseTextField.setPreferredSize(fieldSize);
        aeroPilotSkillsSpring.add(new JLabel(MESSAGES.getString("ei"), SwingConstants.TRAILING));
        if (Boolean.parseBoolean(client.getServerConfigs("PlayersCanBuyPilotUpgrades"))) {
            baseTextField.setToolTipText(
                  MESSAGES.getString("setCostForAPilotTo.toolTip10"));
        } else {
            baseTextField.setToolTipText(MESSAGES.getString("setChanceForAPilotTo.toolTip10"));
        }
        baseTextField.setName("chanceforEIforAero");
        aeroPilotSkillsSpring.add(baseTextField);

        baseTextField = new JTextField(3);
        baseTextField.setMaximumSize(fieldSize);
        baseTextField.setPreferredSize(fieldSize);
        aeroPilotSkillsSpring.add(new JLabel(MESSAGES.getString("gt"), SwingConstants.TRAILING));
        if (Boolean.parseBoolean(client.getServerConfigs("PlayersCanBuyPilotUpgrades"))) {
            baseTextField.setToolTipText(
                  MESSAGES.getString("setCostForAPilotTo.toolTip26"));
        } else {
            baseTextField.setToolTipText(MESSAGES.getString("setChanceForAPilotTo.toolTip11"));
        }
        baseTextField.setName("chanceforGTforAero");
        aeroPilotSkillsSpring.add(baseTextField);

        baseTextField = new JTextField(3);
        baseTextField.setMaximumSize(fieldSize);
        baseTextField.setPreferredSize(fieldSize);
        aeroPilotSkillsSpring.add(new JLabel(MESSAGES.getString("qs"), SwingConstants.TRAILING));
        if (Boolean.parseBoolean(client.getServerConfigs("PlayersCanBuyPilotUpgrades"))) {
            baseTextField.setToolTipText(
                  MESSAGES.getString("setCostForAPilotTo.toolTip27"));
        } else {
            baseTextField.setToolTipText(MESSAGES.getString("setChanceForAPilotTo.toolTip12"));
        }
        baseTextField.setName("chanceforQSforAero");
        aeroPilotSkillsSpring.add(baseTextField);

        baseTextField = new JTextField(3);
        baseTextField.setMaximumSize(fieldSize);
        baseTextField.setPreferredSize(fieldSize);
        aeroPilotSkillsSpring.add(new JLabel(MESSAGES.getString("vdni"), SwingConstants.TRAILING));
        if (Boolean.parseBoolean(client.getServerConfigs("PlayersCanBuyPilotUpgrades"))) {
            baseTextField.setToolTipText(
                  MESSAGES.getString("setCostForAPilotTo.toolTip13"));
        } else {
            baseTextField.setToolTipText(MESSAGES.getString("setChanceForAPilotTo.toolTip13"));
        }
        baseTextField.setName("chanceforVDNIforAero");
        aeroPilotSkillsSpring.add(baseTextField);

        baseTextField = new JTextField(3);
        baseTextField.setMaximumSize(fieldSize);
        baseTextField.setPreferredSize(fieldSize);
        aeroPilotSkillsSpring.add(new JLabel(MESSAGES.getString("bvdni"), SwingConstants.TRAILING));
        if (Boolean.parseBoolean(client.getServerConfigs("PlayersCanBuyPilotUpgrades"))) {
            baseTextField.setToolTipText(
                  MESSAGES.getString("setCostForAPilotTo.toolTip14"));
        } else {
            baseTextField.setToolTipText(
                  MESSAGES.getString("setChanceForAPilotTo.toolTip14"));
        }
        baseTextField.setName("chanceforBVDNIforAero");
        aeroPilotSkillsSpring.add(baseTextField);

        baseTextField = new JTextField(3);
        baseTextField.setMaximumSize(fieldSize);
        baseTextField.setPreferredSize(fieldSize);
        aeroPilotSkillsSpring.add(new JLabel(MESSAGES.getString("ps"), SwingConstants.TRAILING));
        if (Boolean.parseBoolean(client.getServerConfigs("PlayersCanBuyPilotUpgrades"))) {
            baseTextField.setToolTipText(
                  MESSAGES.getString("setCostForAPilotTo.toolTip15"));
        } else {
            baseTextField.setToolTipText(MESSAGES.getString("setChanceForAPilotTo.toolTip15"));
        }
        baseTextField.setName("chanceforPSforAero");
        aeroPilotSkillsSpring.add(baseTextField);

        baseTextField = new JTextField(3);
        baseTextField.setMaximumSize(fieldSize);
        baseTextField.setPreferredSize(fieldSize);
        aeroPilotSkillsSpring.add(new JLabel(MESSAGES.getString("mt"), SwingConstants.TRAILING));
        if (Boolean.parseBoolean(client.getServerConfigs("PlayersCanBuyPilotUpgrades"))) {
            baseTextField.setToolTipText(
                  MESSAGES.getString("setCostForAPilotTo.toolTip30"));
        } else {
            baseTextField.setToolTipText(MESSAGES.getString("setChanceForAPilotTo.toolTip20"));
        }
        baseTextField.setName("chanceforMTforAero");
        aeroPilotSkillsSpring.add(baseTextField);


        SpringLayoutHelper.setupSpringGrid(vehiclePilotSkillsSpring, 2);
        SpringLayoutHelper.setupSpringGrid(infantryPilotSkillsSpring, 2);
        SpringLayoutHelper.setupSpringGrid(protomechPilotSkillsSpring, 2);
        SpringLayoutHelper.setupSpringGrid(battlearmorPilotSkillsSpring, 2);
        SpringLayoutHelper.setupSpringGrid(aeroPilotSkillsSpring, 2);

        baseTextField = new JTextField(5);
        bannedWSWeaponsSpring.add(new JLabel(MESSAGES.getString("bannedWsWeapons"), SwingConstants.TRAILING));
        baseTextField.setToolTipText(
              MESSAGES.getString("addWhatWeaponsYouDoNot.toolTip"));
        baseTextField.setName("BannedWSWeapons");
        bannedWSWeaponsSpring.add(baseTextField);

        SpringLayoutHelper.setupSpringGrid(bannedWSWeaponsSpring, 2);

        // 1x5 grid
        JPanel skillGrid = new JPanel(new GridLayout(1, 4));

        skillGrid.add(vehiclePilotSkillsSpring);
        skillGrid.add(infantryPilotSkillsSpring);
        skillGrid.add(protomechPilotSkillsSpring);
        skillGrid.add(battlearmorPilotSkillsSpring);
        skillGrid.add(aeroPilotSkillsSpring);

        mainSpring.add(skillGrid);
        mainSpring.add(bannedWSWeaponsSpring);

        SpringLayoutHelper.setupSpringGrid(mainSpring, 2, 1);

        pilotSkillsPanel.add(mainSpring);


        /*
         * Mek Pilot Skills Panel
         */

        JPanel mekPilotSkillsSpring = new JPanel(new SpringLayout());

        mekPilotSkillsSpring.add(new JLabel(" ", SwingConstants.TRAILING));
        mekPilotSkillsSpring.add(new JLabel(MESSAGES.getString("mek"), SwingConstants.TRAILING));
        mekPilotSkillsSpring.add(new JLabel(MESSAGES.getString("pilotSkills"), SwingConstants.TRAILING));
        mekPilotSkillsSpring.add(new JLabel(" ", SwingConstants.TRAILING));

        baseTextField = new JTextField(3);
        baseTextField.setMaximumSize(fieldSize);
        baseTextField.setPreferredSize(fieldSize);
        mekPilotSkillsSpring.add(new JLabel(MESSAGES.getString("dm"), SwingConstants.TRAILING));
        if (Boolean.parseBoolean(client.getServerConfigs("PlayersCanBuyPilotUpgrades"))) {
            baseTextField.setToolTipText(
                  MESSAGES.getString("setCostForAPilotTo.toolTip31"));
        } else {
            baseTextField.setToolTipText(MESSAGES.getString("setChanceForAPilotTo.toolTip21"));
        }
        baseTextField.setName("chanceforDMforMek");
        mekPilotSkillsSpring.add(baseTextField);

        baseTextField = new JTextField(3);
        baseTextField.setMaximumSize(fieldSize);
        baseTextField.setPreferredSize(fieldSize);
        mekPilotSkillsSpring.add(new JLabel(MESSAGES.getString("ms"), SwingConstants.TRAILING));
        if (Boolean.parseBoolean(client.getServerConfigs("PlayersCanBuyPilotUpgrades"))) {
            baseTextField.setToolTipText(
                  MESSAGES.getString("setCostForAPilotTo.toolTip32"));
        } else {
            baseTextField.setToolTipText(MESSAGES.getString("setChanceForAPilotTo.toolTip22"));
        }
        baseTextField.setName("chanceforMSforMek");
        mekPilotSkillsSpring.add(baseTextField);

        baseTextField = new JTextField(3);
        baseTextField.setMaximumSize(fieldSize);
        baseTextField.setPreferredSize(fieldSize);
        mekPilotSkillsSpring.add(new JLabel(MESSAGES.getString("pr"), SwingConstants.TRAILING));
        if (Boolean.parseBoolean(client.getServerConfigs("PlayersCanBuyPilotUpgrades"))) {
            baseTextField.setToolTipText(
                  MESSAGES.getString("setCostForAPilotTo.toolTip33"));
        } else {
            baseTextField.setToolTipText(MESSAGES.getString("setChanceForAPilotTo.toolTip23"));
        }
        baseTextField.setName("chanceforPRforMek");
        mekPilotSkillsSpring.add(baseTextField);

        baseTextField = new JTextField(3);
        baseTextField.setMaximumSize(fieldSize);
        baseTextField.setPreferredSize(fieldSize);
        mekPilotSkillsSpring.add(new JLabel(MESSAGES.getString("sv"), SwingConstants.TRAILING));
        if (Boolean.parseBoolean(client.getServerConfigs("PlayersCanBuyPilotUpgrades"))) {
            baseTextField.setToolTipText(
                  MESSAGES.getString("setCostForAPilotTo.toolTip34"));
        } else {
            baseTextField.setToolTipText(MESSAGES.getString("setChanceForAPilotTo.toolTip24"));
        }
        baseTextField.setName("chanceforSVforMek");
        mekPilotSkillsSpring.add(baseTextField);

        baseTextField = new JTextField(3);
        baseTextField.setMaximumSize(fieldSize);
        baseTextField.setPreferredSize(fieldSize);
        mekPilotSkillsSpring.add(new JLabel(MESSAGES.getString("im"), SwingConstants.TRAILING));
        if (Boolean.parseBoolean(client.getServerConfigs("PlayersCanBuyPilotUpgrades"))) {
            baseTextField.setToolTipText(
                  MESSAGES.getString("setCostForAPilotTo.toolTip35"));
        } else {
            baseTextField.setToolTipText(MESSAGES.getString("setChanceForAPilotTo.toolTip25"));
        }
        baseTextField.setName("chanceforIMforMek");
        mekPilotSkillsSpring.add(baseTextField);

        baseTextField = new JTextField(3);
        baseTextField.setMaximumSize(fieldSize);
        baseTextField.setPreferredSize(fieldSize);
        mekPilotSkillsSpring.add(new JLabel(MESSAGES.getString("ma"), SwingConstants.TRAILING));
        if (Boolean.parseBoolean(client.getServerConfigs("PlayersCanBuyPilotUpgrades"))) {
            baseTextField.setToolTipText(
                  MESSAGES.getString("setCostForAPilotTo.toolTip16"));
        } else {
            baseTextField.setToolTipText(MESSAGES.getString("setChanceForAPilotTo.toolTip"));
        }
        baseTextField.setName("chanceforMAforMek");
        mekPilotSkillsSpring.add(baseTextField);

        baseTextField = new JTextField(3);
        baseTextField.setMaximumSize(fieldSize);
        baseTextField.setPreferredSize(fieldSize);
        mekPilotSkillsSpring.add(new JLabel(MESSAGES.getString("nap"), SwingConstants.TRAILING));
        if (Boolean.parseBoolean(client.getServerConfigs("PlayersCanBuyPilotUpgrades"))) {
            baseTextField.setToolTipText(
                  MESSAGES.getString("setCostForAPilotTo.toolTip17"));
        } else {
            baseTextField.setToolTipText(
                  MESSAGES.getString("setChanceForAPilotTo.toolTip2"));
        }
        baseTextField.setName("chanceforNAPforMek");
        mekPilotSkillsSpring.add(baseTextField);

        baseTextField = new JTextField(3);
        baseTextField.setMaximumSize(fieldSize);
        baseTextField.setPreferredSize(fieldSize);
        mekPilotSkillsSpring.add(new JLabel(MESSAGES.getString("nag"), SwingConstants.TRAILING));
        if (Boolean.parseBoolean(client.getServerConfigs("PlayersCanBuyPilotUpgrades"))) {
            baseTextField.setToolTipText(
                  MESSAGES.getString("setCostForAPilotTo.toolTip18"));
        } else {
            baseTextField.setToolTipText(
                  MESSAGES.getString("setChanceForAPilotTo.toolTip3"));
        }
        baseTextField.setName("chanceforNAGforMek");
        mekPilotSkillsSpring.add(baseTextField);

        baseTextField = new JTextField(3);
        baseTextField.setMaximumSize(fieldSize);
        baseTextField.setPreferredSize(fieldSize);
        mekPilotSkillsSpring.add(new JLabel(MESSAGES.getString("at"), SwingConstants.TRAILING));
        if (Boolean.parseBoolean(client.getServerConfigs("PlayersCanBuyPilotUpgrades"))) {
            baseTextField.setToolTipText(
                  MESSAGES.getString("setCostForAPilotTo.toolTip36"));
        } else {
            baseTextField.setToolTipText(MESSAGES.getString("setChanceForAPilotTo.toolTip26"));
        }
        baseTextField.setName("chanceforATforMek");
        mekPilotSkillsSpring.add(baseTextField);

        baseTextField = new JTextField(3);
        baseTextField.setMaximumSize(fieldSize);
        baseTextField.setPreferredSize(fieldSize);
        mekPilotSkillsSpring.add(new JLabel(MESSAGES.getString("tg"), SwingConstants.TRAILING));
        if (Boolean.parseBoolean(client.getServerConfigs("PlayersCanBuyPilotUpgrades"))) {
            baseTextField.setToolTipText(
                  MESSAGES.getString("setCostForAPilotTo.toolTip20"));
        } else {
            baseTextField.setToolTipText(MESSAGES.getString("setChanceForAPilotTo.toolTip5"));
        }
        baseTextField.setName("chanceforTGforMek");
        mekPilotSkillsSpring.add(baseTextField);

        baseTextField = new JTextField(3);
        baseTextField.setMaximumSize(fieldSize);
        baseTextField.setPreferredSize(fieldSize);
        mekPilotSkillsSpring.add(new JLabel(MESSAGES.getString("ws"), SwingConstants.TRAILING));
        if (Boolean.parseBoolean(client.getServerConfigs("PlayersCanBuyPilotUpgrades"))) {
            baseTextField.setToolTipText(
                  MESSAGES.getString("setCostForAPilotTo.toolTip21"));
        } else {
            baseTextField.setToolTipText(MESSAGES.getString("setChanceForAPilotTo.toolTip6"));
        }
        baseTextField.setName("chanceforWSforMek");
        mekPilotSkillsSpring.add(baseTextField);

        baseTextField = new JTextField(3);
        baseTextField.setMaximumSize(fieldSize);
        baseTextField.setPreferredSize(fieldSize);
        mekPilotSkillsSpring.add(new JLabel("G/B", SwingConstants.TRAILING));
        if (Boolean.parseBoolean(client.getServerConfigs("PlayersCanBuyPilotUpgrades"))) {
            baseTextField.setToolTipText(
                  MESSAGES.getString("setCostForAPilotTo.toolTip37"));
        } else {
            baseTextField.setToolTipText(MESSAGES.getString("setChanceForAPilotTo.toolTip27"));
        }
        baseTextField.setName("chanceforGBforMek");
        mekPilotSkillsSpring.add(baseTextField);

        baseTextField = new JTextField(3);
        baseTextField.setMaximumSize(fieldSize);
        baseTextField.setPreferredSize(fieldSize);
        mekPilotSkillsSpring.add(new JLabel("G/L", SwingConstants.TRAILING));
        if (Boolean.parseBoolean(client.getServerConfigs("PlayersCanBuyPilotUpgrades"))) {
            baseTextField.setToolTipText(
                  MESSAGES.getString("setCostForAPilotTo.toolTip23"));
        } else {
            baseTextField.setToolTipText(MESSAGES.getString("setChanceForAPilotTo.toolTip8"));
        }
        baseTextField.setName("chanceforGLforMek");
        mekPilotSkillsSpring.add(baseTextField);

        baseTextField = new JTextField(3);
        baseTextField.setMaximumSize(fieldSize);
        baseTextField.setPreferredSize(fieldSize);
        mekPilotSkillsSpring.add(new JLabel("G/M", SwingConstants.TRAILING));
        if (Boolean.parseBoolean(client.getServerConfigs("PlayersCanBuyPilotUpgrades"))) {
            baseTextField.setToolTipText(
                  MESSAGES.getString("setCostForAPilotTo.toolTip24"));
        } else {
            baseTextField.setToolTipText(MESSAGES.getString("setChanceForAPilotTo.toolTip4"));
        }
        baseTextField.setName("chanceforGMforMek");
        mekPilotSkillsSpring.add(baseTextField);

        baseTextField = new JTextField(3);
        baseTextField.setMaximumSize(fieldSize);
        baseTextField.setPreferredSize(fieldSize);
        mekPilotSkillsSpring.add(new JLabel(MESSAGES.getString("trait"), SwingConstants.TRAILING));
        if (Boolean.parseBoolean(client.getServerConfigs("PlayersCanBuyPilotUpgrades"))) {
            baseTextField.setToolTipText(
                  MESSAGES.getString("setCostForAPilotTo.toolTip25"));
        } else {
            baseTextField.setToolTipText(MESSAGES.getString("setChanceForAPilotTo.toolTip17"));
        }
        baseTextField.setName("chanceforTNforMek");
        mekPilotSkillsSpring.add(baseTextField);

        baseTextField = new JTextField(3);
        baseTextField.setMaximumSize(fieldSize);
        baseTextField.setPreferredSize(fieldSize);
        mekPilotSkillsSpring.add(new JLabel(MESSAGES.getString("ei"), SwingConstants.TRAILING));
        if (Boolean.parseBoolean(client.getServerConfigs("PlayersCanBuyPilotUpgrades"))) {
            baseTextField.setToolTipText(
                  MESSAGES.getString("setCostForAPilotTo.toolTip10"));
        } else {
            baseTextField.setToolTipText(MESSAGES.getString("setChanceForAPilotTo.toolTip10"));
        }
        baseTextField.setName("chanceforEIforMek");
        mekPilotSkillsSpring.add(baseTextField);

        baseTextField = new JTextField(3);
        baseTextField.setMaximumSize(fieldSize);
        baseTextField.setPreferredSize(fieldSize);
        mekPilotSkillsSpring.add(new JLabel(MESSAGES.getString("gt"), SwingConstants.TRAILING));
        if (Boolean.parseBoolean(client.getServerConfigs("PlayersCanBuyPilotUpgrades"))) {
            baseTextField.setToolTipText(
                  MESSAGES.getString("setCostForAPilotTo.toolTip26"));
        } else {
            baseTextField.setToolTipText(MESSAGES.getString("setChanceForAPilotTo.toolTip11"));
        }
        baseTextField.setName("chanceforGTforMek");
        mekPilotSkillsSpring.add(baseTextField);

        baseTextField = new JTextField(3);
        baseTextField.setMaximumSize(fieldSize);
        baseTextField.setPreferredSize(fieldSize);
        mekPilotSkillsSpring.add(new JLabel(MESSAGES.getString("qs"), SwingConstants.TRAILING));
        if (Boolean.parseBoolean(client.getServerConfigs("PlayersCanBuyPilotUpgrades"))) {
            baseTextField.setToolTipText(
                  MESSAGES.getString("setCostForAPilotTo.toolTip27"));
        } else {
            baseTextField.setToolTipText(MESSAGES.getString("setChanceForAPilotTo.toolTip12"));
        }
        baseTextField.setName("chanceforQSforMek");
        mekPilotSkillsSpring.add(baseTextField);

        baseTextField = new JTextField(3);
        baseTextField.setMaximumSize(fieldSize);
        baseTextField.setPreferredSize(fieldSize);
        mekPilotSkillsSpring.add(new JLabel(MESSAGES.getString("mt"), SwingConstants.TRAILING));
        if (Boolean.parseBoolean(client.getServerConfigs("PlayersCanBuyPilotUpgrades"))) {
            baseTextField.setToolTipText(
                  MESSAGES.getString("setCostForAPilotTo.toolTip30"));
        } else {
            baseTextField.setToolTipText(MESSAGES.getString("setChanceForAPilotTo.toolTip20"));
        }
        baseTextField.setName("chanceforMTforMek");
        mekPilotSkillsSpring.add(baseTextField);

        baseTextField = new JTextField(3);
        baseTextField.setMaximumSize(fieldSize);
        baseTextField.setPreferredSize(fieldSize);
        mekPilotSkillsSpring.add(new JLabel(MESSAGES.getString("edge"), SwingConstants.TRAILING));
        if (Boolean.parseBoolean(client.getServerConfigs("PlayersCanBuyPilotUpgrades"))) {
            baseTextField.setToolTipText(
                  MESSAGES.getString("setCostForAPilotTo.toolTip38"));
        } else {
            baseTextField.setToolTipText(MESSAGES.getString("setChanceForAPilotTo.toolTip28"));
        }
        baseTextField.setName("chanceforEDforMek");
        mekPilotSkillsSpring.add(baseTextField);

        baseTextField = new JTextField(3);
        baseTextField.setMaximumSize(fieldSize);
        baseTextField.setPreferredSize(fieldSize);
        mekPilotSkillsSpring.add(new JLabel(MESSAGES.getString("vdni"), SwingConstants.TRAILING));
        if (Boolean.parseBoolean(client.getServerConfigs("PlayersCanBuyPilotUpgrades"))) {
            baseTextField.setToolTipText(
                  MESSAGES.getString("setCostForAPilotTo.toolTip13"));
        } else {
            baseTextField.setToolTipText(MESSAGES.getString("setChanceForAPilotTo.toolTip13"));
        }
        baseTextField.setName("chanceforVDNIforMek");
        mekPilotSkillsSpring.add(baseTextField);

        baseTextField = new JTextField(3);
        baseTextField.setMaximumSize(fieldSize);
        baseTextField.setPreferredSize(fieldSize);
        mekPilotSkillsSpring.add(new JLabel(MESSAGES.getString("bvdni"), SwingConstants.TRAILING));
        if (Boolean.parseBoolean(client.getServerConfigs("PlayersCanBuyPilotUpgrades"))) {
            baseTextField.setToolTipText(
                  MESSAGES.getString("setCostForAPilotTo.toolTip14"));
        } else {
            baseTextField.setToolTipText(
                  MESSAGES.getString("setChanceForAPilotTo.toolTip14"));
        }
        baseTextField.setName("chanceforBVDNIforMek");
        mekPilotSkillsSpring.add(baseTextField);

        baseTextField = new JTextField(3);
        baseTextField.setMaximumSize(fieldSize);
        baseTextField.setPreferredSize(fieldSize);
        mekPilotSkillsSpring.add(new JLabel(MESSAGES.getString("ps"), SwingConstants.TRAILING));
        if (Boolean.parseBoolean(client.getServerConfigs("PlayersCanBuyPilotUpgrades"))) {
            baseTextField.setToolTipText(
                  MESSAGES.getString("setCostForAPilotTo.toolTip15"));
        } else {
            baseTextField.setToolTipText(MESSAGES.getString("setChanceForAPilotTo.toolTip15"));
        }
        baseTextField.setName("chanceforPSforMek");
        mekPilotSkillsSpring.add(baseTextField);

        SpringLayoutHelper.setupSpringGrid(mekPilotSkillsSpring, 4);

        mekPilotSkillsPanel.add(mekPilotSkillsSpring);

        /*
         * Pilot Skills Panel
         *
         */

        JPanel SkillModSpring = new JPanel(new SpringLayout());


        baseTextField = new JTextField(5);
        SkillModSpring.add(new JLabel(MESSAGES.getString("dodgeManeuverMod"), SwingConstants.TRAILING));
        baseTextField.setToolTipText(MESSAGES.getString("flatBvModForDodgeManeuver.toolTip"));
        baseTextField.setName("DodgeManeuverBaseBVMod");
        SkillModSpring.add(baseTextField);

        baseTextField = new JTextField(5);
        SkillModSpring.add(new JLabel(MESSAGES.getString("meleeSpecialistMod"), SwingConstants.TRAILING));
        baseTextField.setToolTipText(MESSAGES.getString("baseBvModForMeleeSpecialist.toolTip"));
        baseTextField.setName("MeleeSpecialistBaseBVMod");
        SkillModSpring.add(baseTextField);

        baseTextField = new JTextField(5);
        SkillModSpring.add(new JLabel(MESSAGES.getString("hatchetMod"), SwingConstants.TRAILING));
        baseTextField.setToolTipText(
              MESSAGES.getString("baseBvModPerHatchetSword.toolTip"));
        baseTextField.setName("HatchetRating");
        SkillModSpring.add(baseTextField);

        baseTextField = new JTextField(5);
        SkillModSpring.add(new JLabel(MESSAGES.getString("painResistanceBvMod"), SwingConstants.TRAILING));
        baseTextField.setToolTipText(
              MESSAGES.getString("baseBvMultiplierForPainResistance.toolTip"));
        baseTextField.setName("PainResistanceBaseBVMod");
        SkillModSpring.add(baseTextField);

        baseTextField = new JTextField(5);
        SkillModSpring.add(new JLabel(MESSAGES.getString("ironManBvMod"), SwingConstants.TRAILING));
        baseTextField.setToolTipText(
              MESSAGES.getString("baseBvMultiplierForIronMan.toolTip"));
        baseTextField.setName("IronManBaseBVMod");
        SkillModSpring.add(baseTextField);

        baseTextField = new JTextField(5);
        SkillModSpring.add(new JLabel(MESSAGES.getString("maBvMod"), SwingConstants.TRAILING));
        baseTextField.setToolTipText(
              MESSAGES.getString("maneuveringAceBaseBvModBase.toolTip"));
        baseTextField.setName("ManeuveringAceBaseBVMod");
        SkillModSpring.add(baseTextField);

        baseTextField = new JTextField(5);
        SkillModSpring.add(new JLabel(MESSAGES.getString("maSpeedRating"), SwingConstants.TRAILING));
        baseTextField.setToolTipText(
              MESSAGES.getString("maneuveringAceBaseBvModBase.toolTip"));
        baseTextField.setName("ManeuveringAceSpeedRating");
        SkillModSpring.add(baseTextField);

        baseTextField = new JTextField(5);
        SkillModSpring.add(new JLabel(MESSAGES.getString("tacticalGeniusBv"), SwingConstants.TRAILING));
        baseTextField.setToolTipText(MESSAGES.getString("flatBvAmountAddedForTactical.toolTip"));
        baseTextField.setName("TacticalGeniusBVMod");
        SkillModSpring.add(baseTextField);

        baseTextField = new JTextField(5);
        SkillModSpring.add(new JLabel(MESSAGES.getString("eiBvMod"), SwingConstants.TRAILING));
        baseTextField.setToolTipText(MESSAGES.getString("bvModAddedToTheUnit.toolTip"));
        baseTextField.setName("EnhancedInterfaceBaseBVMod");
        SkillModSpring.add(baseTextField);

        baseTextField = new JTextField(5);
        SkillModSpring.add(new JLabel(MESSAGES.getString("edgeBvMod"), SwingConstants.TRAILING));
        baseTextField.setToolTipText(MESSAGES.getString("bvModAddedToTheUnit.toolTip2"));
        baseTextField.setName("EdgeBaseBVMod");
        SkillModSpring.add(baseTextField);

        baseTextField = new JTextField(5);
        SkillModSpring.add(new JLabel(MESSAGES.getString("maxEdge"), SwingConstants.TRAILING));
        baseTextField.setToolTipText(
              MESSAGES.getString("maxNumberOfEdgesAPilot.toolTip"));
        baseTextField.setName("MaxEdgeChanges");
        SkillModSpring.add(baseTextField);

        baseTextField = new JTextField(5);
        SkillModSpring.add(new JLabel(MESSAGES.getString("vdni"), SwingConstants.TRAILING));
        baseTextField.setToolTipText(MESSAGES.getString("bvModAddedToTheUnit.toolTip3"));
        baseTextField.setName("VDNIBaseBVMod");
        SkillModSpring.add(baseTextField);

        baseTextField = new JTextField(5);
        SkillModSpring.add(new JLabel(MESSAGES.getString("bvdni"), SwingConstants.TRAILING));
        baseTextField.setToolTipText(MESSAGES.getString("bvModAddedToTheUnit.toolTip4"));
        baseTextField.setName("BufferedVDNIBaseBVMod");
        SkillModSpring.add(baseTextField);

        baseTextField = new JTextField(5);
        SkillModSpring.add(new JLabel(MESSAGES.getString("painShunt"), SwingConstants.TRAILING));
        baseTextField.setToolTipText(MESSAGES.getString("bvModAddedToTheUnit.toolTip5"));
        baseTextField.setName("PainShuntBaseBVMod");
        SkillModSpring.add(baseTextField);


        SpringLayoutHelper.setupSpringGrid(SkillModSpring, 4);

        pilotSkillsModPanel.add(SkillModSpring);

        /*
         * Pilots options panel
         */
        JPanel pilotCBoxGrid = new JPanel(new GridLayout(4, 4));
        JPanel pilotOptionsSpring1 = new JPanel(new SpringLayout());
        JPanel pilotOptionsSpring2 = new JPanel(new SpringLayout());

        //pilotSpring1, 7 elements
        baseTextField = new JTextField(5);
        pilotOptionsSpring1.add(new JLabel(MESSAGES.getString("skillChange"), SwingConstants.TRAILING));
        baseTextField.setToolTipText(MESSAGES.getString("chanceForANewPilotTo.toolTip"));
        baseTextField.setName("BornSkillChance");
        pilotOptionsSpring1.add(baseTextField);

        baseTextField = new JTextField(5);
        pilotOptionsSpring1.add(new JLabel(MESSAGES.getString("skillGain"), SwingConstants.TRAILING));
        baseTextField.setToolTipText(MESSAGES.getString("chanceForAPilotToGet.toolTip"));
        baseTextField.setName("SkillLevelChance");
        pilotOptionsSpring1.add(baseTextField);

        baseTextField = new JTextField(5);
        pilotOptionsSpring1.add(new JLabel(MESSAGES.getString("xpLoss"), SwingConstants.TRAILING));
        baseTextField.setToolTipText(MESSAGES.getString("chanceForAPilotToLose.toolTip"));
        baseTextField.setName("ClearXPInQue");
        pilotOptionsSpring1.add(baseTextField);

        baseTextField = new JTextField(5);
        pilotOptionsSpring1.add(new JLabel(MESSAGES.getString("costForMekPilot"), SwingConstants.TRAILING));
        baseTextField.setToolTipText(MESSAGES.getString("costToBuyANewMek.toolTip"));
        baseTextField.setName("CostToBuyNewPilot");
        pilotOptionsSpring1.add(baseTextField);

        baseTextField = new JTextField(5);
        pilotOptionsSpring1.add(new JLabel(MESSAGES.getString("maxPilotsFromHouse"), SwingConstants.TRAILING));
        baseTextField.setToolTipText(
              MESSAGES.getString("capForPilotsInAPlayers.toolTip"));
        baseTextField.setName("MaxAllowedPilotsInQueueToBuyFromHouse");
        pilotOptionsSpring1.add(baseTextField);

        baseTextField = new JTextField(5);
        pilotOptionsSpring1.add(new JLabel(MESSAGES.getString("basePilotSurvival"), SwingConstants.TRAILING));
        baseTextField.setToolTipText(
              MESSAGES.getString("baseSurvivalRateForAnEjected.toolTip"));
        baseTextField.setName("BasePilotSurvival");
        pilotOptionsSpring1.add(baseTextField);

        baseTextField = new JTextField(5);
        pilotOptionsSpring1.add(new JLabel(MESSAGES.getString("trappedInMekSurvival"), SwingConstants.TRAILING));
        baseTextField.setToolTipText(MESSAGES.getString("uniqueToInMekPilotsEngine.toolTip"));
        baseTextField.setName("TrappedInMechSurvivalMod");
        pilotOptionsSpring1.add(baseTextField);

        baseTextField = new JTextField(5);
        pilotOptionsSpring1.add(new JLabel(MESSAGES.getString("convertPilots"), SwingConstants.TRAILING));
        baseTextField.setToolTipText(
              MESSAGES.getString("chanceThatCapturedPilotsAreConverted.toolTip"));
        baseTextField.setName("ChanceToConvertCapturedPilots");
        pilotOptionsSpring1.add(baseTextField);

        baseTextField = new JTextField(5);
        pilotOptionsSpring1.add(new JLabel(MESSAGES.getString("damagePerHit"), SwingConstants.TRAILING));
        baseTextField.setToolTipText(
              MESSAGES.getString("amountOfDamageThePilotWill.toolTip"));
        baseTextField.setName("AmountOfDamagePerPilotHit");
        pilotOptionsSpring1.add(baseTextField);

        baseTextField = new JTextField(5);
        pilotOptionsSpring1.add(new JLabel(MESSAGES.getString("costForProtoPilot"), SwingConstants.TRAILING));
        baseTextField.setToolTipText(MESSAGES.getString("costToBuyANewProto.toolTip"));
        baseTextField.setName("CostToBuyNewProtoPilot");
        pilotOptionsSpring1.add(baseTextField);

        //PilotSpring2 - 7 elements
        baseTextField = new JTextField(5);
        pilotOptionsSpring2.add(new JLabel(MESSAGES.getString("totalSkillToRetire"), SwingConstants.TRAILING));
        baseTextField.setToolTipText(
              MESSAGES.getString("totalSkillPilotingGunneryOfPilot.toolTip"));
        baseTextField.setName("TotalSkillForFreeRetirement");
        pilotOptionsSpring2.add(baseTextField);

        baseTextField = new JTextField(5);
        pilotOptionsSpring2.add(new JLabel(MESSAGES.getString("earlyRetireCost"), SwingConstants.TRAILING));
        baseTextField.setToolTipText("<html>" +
                                           client.moneyOrFluMessage(true, true, -1) +
                                           " cost PER LEVEL to retire a pilot before free. For<br>" +
                                           "example, if Skill to Retire is 6, a pilot is 4/5 (Total:9)<br>" +
                                           "and the cost is 10, it will cost (9-6)*10=30 " +
                                           client.moneyOrFluMessage(true, true, -1) +
                                           " to<br>" +
                                           "retire the 4/5.</html>");
        baseTextField.setName("CostPerLevelToRetireEarly");
        pilotOptionsSpring2.add(baseTextField);

        baseTextField = new JTextField(5);
        pilotOptionsSpring2.add(new JLabel(MESSAGES.getString("bestGunnery"), SwingConstants.TRAILING));
        baseTextField.setToolTipText(MESSAGES.getString("bestGunnerySkillAllowed.toolTip"));
        baseTextField.setName("BestGunnerySkill");
        pilotOptionsSpring2.add(baseTextField);

        baseTextField = new JTextField(5);
        pilotOptionsSpring2.add(new JLabel(MESSAGES.getString("bestPiloting"), SwingConstants.TRAILING));
        baseTextField.setToolTipText(MESSAGES.getString("bestPilotingSkillAllowed.toolTip"));
        baseTextField.setName("BestPilotingSkill");
        pilotOptionsSpring2.add(baseTextField);

        baseTextField = new JTextField(5);
        pilotOptionsSpring2.add(new JLabel(MESSAGES.getString("bestTotalPilot"), SwingConstants.TRAILING));
        baseTextField.setToolTipText(MESSAGES.getString("lowestSkillTotalGunneryPilotingTotal.toolTip"));
        baseTextField.setName("BestTotalPilot");
        pilotOptionsSpring2.add(baseTextField);

        baseTextField = new JTextField(5);
        pilotOptionsSpring2.add(new JLabel(MESSAGES.getString("baseLevelUpRoll"), SwingConstants.TRAILING));
        baseTextField.setToolTipText(MESSAGES.getString("basic1dxRequiredUsedForLevel.toolTip"));
        baseTextField.setName("BaseRollToLevel");
        pilotOptionsSpring2.add(baseTextField);

        baseTextField = new JTextField(5);
        pilotOptionsSpring2.add(new JLabel(MESSAGES.getString("rollMultiplier"), SwingConstants.TRAILING));
        baseTextField.setToolTipText(MESSAGES.getString("baseMultiplier10TotalSkillIf.toolTip"));
        baseTextField.setName("MultiplierPerPreviousLevel");
        pilotOptionsSpring2.add(baseTextField);

        baseTextField = new JTextField(5);
        pilotOptionsSpring2.add(new JLabel(MESSAGES.getString("healthPerTick"), SwingConstants.TRAILING));
        baseTextField.setToolTipText(
              MESSAGES.getString("theNumberOfPointsAPilot.toolTip"));
        baseTextField.setName("PilotAmountHealedPerTick");
        pilotOptionsSpring2.add(baseTextField);

        baseTextField = new JTextField(5);
        pilotOptionsSpring2.add(new JLabel(MESSAGES.getString("medtechPerTick"), SwingConstants.TRAILING));
        baseTextField.setToolTipText(
              MESSAGES.getString("theNumberOfPointsAPilot.toolTip2"));
        baseTextField.setName("MedTechAmountHealedPerTick");
        pilotOptionsSpring2.add(baseTextField);

        SpringLayoutHelper.setupSpringGrid(pilotOptionsSpring1, 2);
        SpringLayoutHelper.setupSpringGrid(pilotOptionsSpring2, 2);

        //pilot cboxes
        baseCheckBox = new JCheckBox(MESSAGES.getString("eliteBvMod"));
        baseCheckBox.setToolTipText(MESSAGES.getString("increaseBvOfUnitsWhichAre.toolTip"));
        baseCheckBox.setName("ElitePilotsBVMod");
        pilotCBoxGrid.add(baseCheckBox);

        baseCheckBox = new JCheckBox(MESSAGES.getString("maxtechSkills"));
        baseCheckBox.setName("PilotSkills");
        baseCheckBox.setToolTipText(MESSAGES.getString("allowMaxtechPilotSkillsManuvAce.toolTip"));
        pilotCBoxGrid.add(baseCheckBox);

        baseCheckBox = new JCheckBox(MESSAGES.getString("unlevelQueue"));
        baseCheckBox.setToolTipText(MESSAGES.getString("uncheckingAllowsPilotsToKeepSkills.toolTip"));
        baseCheckBox.setName("ReduceSkillsInQue");
        pilotCBoxGrid.add(baseCheckBox);

        baseCheckBox = new JCheckBox(MESSAGES.getString("allowGreenPilots"));
        baseCheckBox.setToolTipText(MESSAGES.getString("checkInOrderToAllowGreen.toolTip"));
        baseCheckBox.setName("AllowGreenPilots");
        pilotCBoxGrid.add(baseCheckBox);

        baseCheckBox = new JCheckBox(MESSAGES.getString("allowVetPilots"));
        baseCheckBox.setToolTipText(MESSAGES.getString("checkInOrderToAllowVet.toolTip"));
        baseCheckBox.setName("AllowVetPilots");
        pilotCBoxGrid.add(baseCheckBox);

        baseCheckBox = new JCheckBox(MESSAGES.getString("allowPpq"));
        baseCheckBox.setToolTipText(
              MESSAGES.getString("allowPersonalPilotQueuesPlayersAre.toolTip"));
        baseCheckBox.setName("AllowPersonalPilotQueues");
        pilotCBoxGrid.add(baseCheckBox);

        baseCheckBox = new JCheckBox(MESSAGES.getString("allowExtraPilots"));
        baseCheckBox.setToolTipText(
              MESSAGES.getString("whenCheckedThePlayersCanBuy.toolTip"));
        baseCheckBox.setName("AllowPlayerToBuyPilotsFromHouseWhenPoolIsFull");
        pilotCBoxGrid.add(baseCheckBox);

        baseCheckBox = new JCheckBox(MESSAGES.getString("downedPilotsRoll"));
        baseCheckBox.setToolTipText(
              MESSAGES.getString("whenCheckedADownedPilotMust.toolTip"));
        baseCheckBox.setName("DownPilotsMustRollForSurvival");
        pilotCBoxGrid.add(baseCheckBox);

        baseCheckBox = new JCheckBox(MESSAGES.getString("allowRetirement"));
        baseCheckBox.setToolTipText(MESSAGES.getString("allowPlayersToRetireTheirPilots.toolTip"));
        baseCheckBox.setName("PilotRetirementAllowed");
        pilotCBoxGrid.add(baseCheckBox);

        baseCheckBox = new JCheckBox(MESSAGES.getString("earlyRetirement"));
        baseCheckBox.setToolTipText(MESSAGES.getString("allowPlayersToPayAFee.toolTip"));
        baseCheckBox.setName("EarlyRetirementAllowed");
        pilotCBoxGrid.add(baseCheckBox);

        baseCheckBox = new JCheckBox(MESSAGES.getString("eliteRetirements"));
        baseCheckBox.setToolTipText(
              MESSAGES.getString("randomlyRetireElitePilotsWhoCan.toolTip"));
        baseCheckBox.setName("RandomRetirementOfElites");
        pilotCBoxGrid.add(baseCheckBox);

        baseCheckBox = new JCheckBox(MESSAGES.getString("commonNamesOnly"));
        baseCheckBox.setToolTipText(MESSAGES.getString("pilotNamesAreOnlyPulledFrom.toolTip"));
        baseCheckBox.setName("UseCommonPilotNameFileOnly");
        pilotCBoxGrid.add(baseCheckBox);

        baseCheckBox = new JCheckBox(MESSAGES.getString("randomPilotLevels"));
        baseCheckBox.setToolTipText(MESSAGES.getString("disableToUseRpgStylePilot.toolTip"));
        baseCheckBox.setName("UseRandomPilotLevelups");
        pilotCBoxGrid.add(baseCheckBox);

        baseCheckBox = new JCheckBox(MESSAGES.getString("pilotDamageTransfers"));
        baseCheckBox.setToolTipText(
              MESSAGES.getString("ifAPilotTakesDamageIn.toolTip"));
        baseCheckBox.setName("AllowPilotDamageToTransfer");
        pilotCBoxGrid.add(baseCheckBox);

        //finalize the layout
        JPanel pilotBox = new JPanel(new SpringLayout());
        JPanel pilotFlow = new JPanel();
        pilotFlow.add(pilotOptionsSpring1);
        pilotFlow.add(pilotOptionsSpring2);
        pilotBox.add(pilotFlow);
        pilotBox.add(pilotCBoxGrid);

        SpringLayoutHelper.setupSpringGrid(pilotBox, 2, 1);

        pilotsPanel.add(pilotBox);

        /*
         * UNITS PANEL CONSTRUCTION.
         *
         * Unit options.
         */
        JPanel mekCbillsSpring = new JPanel(new SpringLayout());
        JPanel mekFluSpring = new JPanel(new SpringLayout());
        JPanel mekComponentSpring = new JPanel(new SpringLayout());
        JPanel vehCbillsSpring = new JPanel(new SpringLayout());
        JPanel vehFluSpring = new JPanel(new SpringLayout());
        JPanel vehComponentSpring = new JPanel(new SpringLayout());
        JPanel infCbillsSpring = new JPanel(new SpringLayout());
        JPanel infFluSpring = new JPanel(new SpringLayout());
        JPanel infComponentSpring = new JPanel(new SpringLayout());

        JPanel unitSpringGrid = new JPanel(new GridLayout(3, 3));
        unitSpringGrid.add(mekCbillsSpring);
        unitSpringGrid.add(mekFluSpring);
        unitSpringGrid.add(mekComponentSpring);
        unitSpringGrid.add(vehCbillsSpring);
        unitSpringGrid.add(vehFluSpring);
        unitSpringGrid.add(vehComponentSpring);
        unitSpringGrid.add(infCbillsSpring);
        unitSpringGrid.add(infFluSpring);
        unitSpringGrid.add(infComponentSpring);

        JPanel unitsMiscSpring = new JPanel(new SpringLayout());

        JPanel unitCBoxGrid = new JPanel(new GridLayout(3, 4));

        //MEKs
        baseTextField = new JTextField(5);
        mekCbillsSpring.add(new JLabel(MESSAGES.getString("lightMekCost"), SwingConstants.TRAILING));
        baseTextField.setToolTipText("Base " + client.moneyOrFluMessage(true, true, -1) + " for a light mek.");
        baseTextField.setName("LightPrice");
        mekCbillsSpring.add(baseTextField);

        baseTextField = new JTextField(5);
        mekCbillsSpring.add(new JLabel(MESSAGES.getString("mediumMekCost"), SwingConstants.TRAILING));
        baseTextField.setToolTipText("Base " + client.moneyOrFluMessage(true, true, -1) + " for a medium mek.");
        baseTextField.setName("MediumPrice");
        mekCbillsSpring.add(baseTextField);

        baseTextField = new JTextField(5);
        mekCbillsSpring.add(new JLabel(MESSAGES.getString("heavyMekCost"), SwingConstants.TRAILING));
        baseTextField.setToolTipText("Base " + client.moneyOrFluMessage(true, true, -1) + " for a heavy mek.");
        baseTextField.setName("HeavyPrice");
        mekCbillsSpring.add(baseTextField);

        baseTextField = new JTextField(5);
        mekCbillsSpring.add(new JLabel(MESSAGES.getString("assaultMekCost"), SwingConstants.TRAILING));
        baseTextField.setToolTipText("Base " + client.moneyOrFluMessage(true, true, -1) + " for an assault mek.");
        baseTextField.setName("AssaultPrice");
        mekCbillsSpring.add(baseTextField);

        SpringLayoutHelper.setupSpringGrid(mekCbillsSpring, 4, 2);

        baseTextField = new JTextField(5);
        mekFluSpring.add(new JLabel(MESSAGES.getString("lightMekFlu"), SwingConstants.TRAILING));
        baseTextField.setToolTipText(MESSAGES.getString("baseFluForALightMek.toolTip"));
        baseTextField.setName("LightInf");
        mekFluSpring.add(baseTextField);

        baseTextField = new JTextField(5);
        mekFluSpring.add(new JLabel(MESSAGES.getString("mediumMekFlu"), SwingConstants.TRAILING));
        baseTextField.setToolTipText(MESSAGES.getString("baseFluForAMediumMek.toolTip"));
        baseTextField.setName("MediumInf");
        mekFluSpring.add(baseTextField);

        baseTextField = new JTextField(5);
        mekFluSpring.add(new JLabel(MESSAGES.getString("heavyMekFlu"), SwingConstants.TRAILING));
        baseTextField.setToolTipText(MESSAGES.getString("baseFluForAHeavyMek.toolTip"));
        baseTextField.setName("HeavyInf");
        mekFluSpring.add(baseTextField);

        baseTextField = new JTextField(5);
        mekFluSpring.add(new JLabel(MESSAGES.getString("assaultMekFlu"), SwingConstants.TRAILING));
        baseTextField.setToolTipText(MESSAGES.getString("baseFluForAnAssaultMek.toolTip"));
        baseTextField.setName("AssaultInf");
        mekFluSpring.add(baseTextField);

        SpringLayoutHelper.setupSpringGrid(mekFluSpring, 4, 2);

        baseTextField = new JTextField(5);
        mekComponentSpring.add(new JLabel(MESSAGES.getString("lightMekPp"), SwingConstants.TRAILING));
        baseTextField.setToolTipText(MESSAGES.getString("baseComponentsToConstructALight.toolTip"));
        baseTextField.setName("LightPP");
        mekComponentSpring.add(baseTextField);

        baseTextField = new JTextField(5);
        mekComponentSpring.add(new JLabel(MESSAGES.getString("mediumMekPp"), SwingConstants.TRAILING));
        baseTextField.setToolTipText(MESSAGES.getString("baseComponentsToConstructAMedium.toolTip"));
        baseTextField.setName("MediumPP");
        mekComponentSpring.add(baseTextField);

        baseTextField = new JTextField(5);
        mekComponentSpring.add(new JLabel(MESSAGES.getString("heavyMekPp"), SwingConstants.TRAILING));
        baseTextField.setToolTipText(MESSAGES.getString("baseComponentsToConstructAHeavy.toolTip"));
        baseTextField.setName("HeavyPP");
        mekComponentSpring.add(baseTextField);

        baseTextField = new JTextField(5);
        mekComponentSpring.add(new JLabel(MESSAGES.getString("assaultMekPp"), SwingConstants.TRAILING));
        baseTextField.setToolTipText(MESSAGES.getString("baseComponentsToConstructAnAssault.toolTip"));
        baseTextField.setName("AssaultPP");
        mekComponentSpring.add(baseTextField);

        SpringLayoutHelper.setupSpringGrid(mekComponentSpring, 4, 2);

        //VEHICLES
        baseTextField = new JTextField(5);
        vehCbillsSpring.add(new JLabel(MESSAGES.getString("lightVehCost"), SwingConstants.TRAILING));
        baseTextField.setToolTipText("Base " + client.moneyOrFluMessage(true, true, -1) + " for a light veh.");
        baseTextField.setName("LightVehiclePrice");
        vehCbillsSpring.add(baseTextField);

        baseTextField = new JTextField(5);
        vehCbillsSpring.add(new JLabel(MESSAGES.getString("mediumVehCost"), SwingConstants.TRAILING));
        baseTextField.setToolTipText("Base " + client.moneyOrFluMessage(true, true, -1) + " for a medium veh.");
        baseTextField.setName("MediumVehiclePrice");
        vehCbillsSpring.add(baseTextField);

        baseTextField = new JTextField(5);
        vehCbillsSpring.add(new JLabel(MESSAGES.getString("heavyVehCost"), SwingConstants.TRAILING));
        baseTextField.setToolTipText("Base " + client.moneyOrFluMessage(true, true, -1) + " for a heavy veh.");
        baseTextField.setName("HeavyVehiclePrice");
        vehCbillsSpring.add(baseTextField);

        baseTextField = new JTextField(5);
        vehCbillsSpring.add(new JLabel(MESSAGES.getString("assaultVehCost"), SwingConstants.TRAILING));
        baseTextField.setToolTipText("Base " + client.moneyOrFluMessage(true, true, -1) + " for an assault veh.");
        baseTextField.setName("AssaultVehiclePrice");
        vehCbillsSpring.add(baseTextField);

        SpringLayoutHelper.setupSpringGrid(vehCbillsSpring, 4, 2);

        baseTextField = new JTextField(5);
        vehFluSpring.add(new JLabel(MESSAGES.getString("lightVehFlu"), SwingConstants.TRAILING));
        baseTextField.setToolTipText(MESSAGES.getString("baseFluForALightVeh.toolTip"));
        baseTextField.setName("LightVehicleInf");
        vehFluSpring.add(baseTextField);

        baseTextField = new JTextField(5);
        vehFluSpring.add(new JLabel(MESSAGES.getString("mediumVehFlu"), SwingConstants.TRAILING));
        baseTextField.setToolTipText(MESSAGES.getString("baseFluForAMediumVeh.toolTip"));
        baseTextField.setName("MediumVehicleInf");
        vehFluSpring.add(baseTextField);

        baseTextField = new JTextField(5);
        vehFluSpring.add(new JLabel(MESSAGES.getString("heavyVehFlu"), SwingConstants.TRAILING));
        baseTextField.setToolTipText(MESSAGES.getString("baseFluForAHeavyVeh.toolTip"));
        baseTextField.setName("HeavyVehicleInf");
        vehFluSpring.add(baseTextField);

        baseTextField = new JTextField(5);
        vehFluSpring.add(new JLabel(MESSAGES.getString("assaultVehFlu"), SwingConstants.TRAILING));
        baseTextField.setToolTipText(MESSAGES.getString("baseFluForAnAssaultVeh.toolTip"));
        baseTextField.setName("AssaultVehicleInf");
        vehFluSpring.add(baseTextField);

        SpringLayoutHelper.setupSpringGrid(vehFluSpring, 4, 2);

        baseTextField = new JTextField(5);
        vehComponentSpring.add(new JLabel(MESSAGES.getString("lightVehPp"), SwingConstants.TRAILING));
        baseTextField.setToolTipText(MESSAGES.getString("baseComponentsToConstructALight.toolTip2"));
        baseTextField.setName("LightVehiclePP");
        vehComponentSpring.add(baseTextField);

        baseTextField = new JTextField(5);
        vehComponentSpring.add(new JLabel(MESSAGES.getString("mediumVehPp"), SwingConstants.TRAILING));
        baseTextField.setToolTipText(MESSAGES.getString("baseComponentsToConstructAMedium.toolTip2"));
        baseTextField.setName("MediumVehiclePP");
        vehComponentSpring.add(baseTextField);

        baseTextField = new JTextField(5);
        vehComponentSpring.add(new JLabel(MESSAGES.getString("heavyVehPp"), SwingConstants.TRAILING));
        baseTextField.setToolTipText(MESSAGES.getString("baseComponentsToConstructAHeavy.toolTip2"));
        baseTextField.setName("HeavyVehiclePP");
        vehComponentSpring.add(baseTextField);

        baseTextField = new JTextField(5);
        vehComponentSpring.add(new JLabel(MESSAGES.getString("assaultVehPp"), SwingConstants.TRAILING));
        baseTextField.setToolTipText(MESSAGES.getString("baseComponentsToConstructAnAssault.toolTip2"));
        baseTextField.setName("AssaultVehiclePP");
        vehComponentSpring.add(baseTextField);

        SpringLayoutHelper.setupSpringGrid(vehComponentSpring, 4, 2);

        //INFANTRY
        baseTextField = new JTextField(5);
        infCbillsSpring.add(new JLabel(MESSAGES.getString("lightInfCost"), SwingConstants.TRAILING));
        baseTextField.setToolTipText("Base " + client.moneyOrFluMessage(true, true, -1) + " for light infantry.");
        baseTextField.setName("LightInfantryPrice");
        infCbillsSpring.add(baseTextField);

        baseTextField = new JTextField(5);
        infCbillsSpring.add(new JLabel(MESSAGES.getString("mediumInfCost"), SwingConstants.TRAILING));
        baseTextField.setToolTipText("Base " + client.moneyOrFluMessage(true, true, -1) + " for medium infantry.");
        baseTextField.setName("MediumInfantryPrice");
        infCbillsSpring.add(baseTextField);

        baseTextField = new JTextField(5);
        infCbillsSpring.add(new JLabel(MESSAGES.getString("heavyInfCost"), SwingConstants.TRAILING));
        baseTextField.setToolTipText("Base " + client.moneyOrFluMessage(true, true, -1) + " for heavy infantry.");
        baseTextField.setName("HeavyInfantryPrice");
        infCbillsSpring.add(baseTextField);

        baseTextField = new JTextField(5);
        infCbillsSpring.add(new JLabel(MESSAGES.getString("assaultInfCost"), SwingConstants.TRAILING));
        baseTextField.setToolTipText("Base " + client.moneyOrFluMessage(true, true, -1) + " for assault infantry.");
        baseTextField.setName("AssaultInfantryPrice");
        infCbillsSpring.add(baseTextField);

        SpringLayoutHelper.setupSpringGrid(infCbillsSpring, 4, 2);

        baseTextField = new JTextField(5);
        infFluSpring.add(new JLabel(MESSAGES.getString("lightInfFlu"), SwingConstants.TRAILING));
        baseTextField.setToolTipText(MESSAGES.getString("baseFluForLightInfantry.toolTip"));
        baseTextField.setName("LightInfantryInf");
        infFluSpring.add(baseTextField);

        baseTextField = new JTextField(5);
        infFluSpring.add(new JLabel(MESSAGES.getString("mediumInfFlu"), SwingConstants.TRAILING));
        baseTextField.setToolTipText(MESSAGES.getString("baseFluForMediumInfantry.toolTip"));
        baseTextField.setName("MediumInfantryInf");
        infFluSpring.add(baseTextField);

        baseTextField = new JTextField(5);
        infFluSpring.add(new JLabel(MESSAGES.getString("heavyInfFlu"), SwingConstants.TRAILING));
        baseTextField.setToolTipText(MESSAGES.getString("baseFluForHeavyInfantry.toolTip"));
        baseTextField.setName("HeavyInfantryInf");
        infFluSpring.add(baseTextField);

        baseTextField = new JTextField(5);
        infFluSpring.add(new JLabel(MESSAGES.getString("assaultInfFlu"), SwingConstants.TRAILING));
        baseTextField.setToolTipText(MESSAGES.getString("baseFluForAssaultInfantry.toolTip"));
        baseTextField.setName("AssaultInfantryInf");
        infFluSpring.add(baseTextField);

        SpringLayoutHelper.setupSpringGrid(infFluSpring, 4, 2);

        baseTextField = new JTextField(5);
        infComponentSpring.add(new JLabel(MESSAGES.getString("lightInfPp"), SwingConstants.TRAILING));
        baseTextField.setToolTipText(MESSAGES.getString("baseComponentsToMakeLightInfantry.toolTip"));
        baseTextField.setName("LightInfantryPP");
        infComponentSpring.add(baseTextField);

        baseTextField = new JTextField(5);
        infComponentSpring.add(new JLabel(MESSAGES.getString("mediumInfPp"), SwingConstants.TRAILING));
        baseTextField.setToolTipText(MESSAGES.getString("baseComponentsToMakeMediumInfantry.toolTip"));
        baseTextField.setName("MediumInfantryPP");
        infComponentSpring.add(baseTextField);

        baseTextField = new JTextField(5);
        infComponentSpring.add(new JLabel(MESSAGES.getString("heavyInfPp"), SwingConstants.TRAILING));
        baseTextField.setToolTipText(MESSAGES.getString("baseComponentsToMakeHeavyInfantry.toolTip"));
        baseTextField.setName("HeavyInfantryPP");
        infComponentSpring.add(baseTextField);

        baseTextField = new JTextField(5);
        infComponentSpring.add(new JLabel(MESSAGES.getString("assaultInfPp"), SwingConstants.TRAILING));
        baseTextField.setToolTipText(MESSAGES.getString("baseComponentsToMakeAssaultInfantry.toolTip"));
        baseTextField.setName("AssaultInfantryPP");
        infComponentSpring.add(baseTextField);

        SpringLayoutHelper.setupSpringGrid(infComponentSpring, 4, 2);

        //set up the Misc. spring
        baseTextField = new JTextField(5);
        unitsMiscSpring.add(new JLabel(MESSAGES.getString("maxArmies"), SwingConstants.TRAILING));
        baseTextField.setToolTipText(MESSAGES.getString("maxOfArmiesAUnitCan.toolTip"));
        baseTextField.setName("UnitsInMultipleArmiesAmount");
        unitsMiscSpring.add(baseTextField);

        baseTextField = new JTextField(5);
        unitsMiscSpring.add(new JLabel(MESSAGES.getString("baseArmyWeight"), SwingConstants.TRAILING));
        baseTextField.setToolTipText(MESSAGES.getString("howMuchEachArmyCountsFor.toolTip"));
        baseTextField.setName("BaseCountForProduction");
        unitsMiscSpring.add(baseTextField);

        baseTextField = new JTextField(5);
        unitsMiscSpring.add(new JLabel(MESSAGES.getString("costMultiplier"), SwingConstants.TRAILING));
        baseTextField.setToolTipText(
              MESSAGES.getString("thisIsSetToLowerOr.toolTip"));
        baseTextField.setName("CostModifier");
        unitsMiscSpring.add(baseTextField);

        SpringLayoutHelper.setupSpringGrid(unitsMiscSpring, 4);

        //unit cboxes
        baseCheckBox = new JCheckBox(MESSAGES.getString("useVehs"));

        baseCheckBox.setToolTipText(MESSAGES.getString("uncheckToDisableVehs.toolTip"));
        baseCheckBox.setName("UseVehicle");
        unitCBoxGrid.add(baseCheckBox);

        baseCheckBox = new JCheckBox(MESSAGES.getString("useInf"));

        baseCheckBox.setToolTipText(MESSAGES.getString("uncheckToDisableInfantry.toolTip"));
        baseCheckBox.setName("UseInfantry");
        unitCBoxGrid.add(baseCheckBox);

        baseCheckBox = new JCheckBox(MESSAGES.getString("lightInf"));

        baseCheckBox.setToolTipText(MESSAGES.getString("checkToHaveAllInfCount.toolTip"));
        baseCheckBox.setName("UseOnlyLightInfantry");
        unitCBoxGrid.add(baseCheckBox);

        baseCheckBox = new JCheckBox(MESSAGES.getString("lightVehs"));

        baseCheckBox.setToolTipText(MESSAGES.getString("checkToHaveAllVehsCount.toolTip"));
        baseCheckBox.setName("UseOnlyOneVehicleSize");
        unitCBoxGrid.add(baseCheckBox);

        baseCheckBox = new JCheckBox(MESSAGES.getString("freeFoot"));

        baseCheckBox.setToolTipText(MESSAGES.getString("checkToHaveFootInfTake.toolTip"));
        baseCheckBox.setName("FootInfTakeNoBays");
        unitCBoxGrid.add(baseCheckBox);

        baseCheckBox = new JCheckBox(MESSAGES.getString("useBa"));

        baseCheckBox.setToolTipText(MESSAGES.getString("uncheckToDisableBattlearmor.toolTip"));
        baseCheckBox.setName("UseBattleArmor");
        unitCBoxGrid.add(baseCheckBox);

        baseCheckBox = new JCheckBox(MESSAGES.getString("useProto"));

        baseCheckBox.setToolTipText(MESSAGES.getString("uncheckToDisableProtomeks.toolTip"));
        baseCheckBox.setName("UseProtoMek");
        unitCBoxGrid.add(baseCheckBox);

        baseCheckBox = new JCheckBox(MESSAGES.getString("realCost"));

        baseCheckBox.setToolTipText(
              MESSAGES.getString("checkToUseMmFasaCalculated.toolTip"));
        baseCheckBox.setEnabled(false);
        baseCheckBox.setName("UseCalculatedCosts");
        unitCBoxGrid.add(baseCheckBox);

        //finalize the layout
        JPanel unitBox = new JPanel();
        unitBox.setLayout(new BoxLayout(unitBox, BoxLayout.Y_AXIS));

        unitBox.add(unitSpringGrid);
        unitBox.add(unitsMiscSpring);
        unitBox.add(unitCBoxGrid);

        unitPanel.add(unitBox);


        //Units 2
        //3x2 grod of springs filled w/ component costs
        JPanel protoCbillsSpring = new JPanel(new SpringLayout());
        JPanel protoFluSpring = new JPanel(new SpringLayout());
        JPanel protoComponentSpring = new JPanel(new SpringLayout());
        JPanel baCbillsSpring = new JPanel(new SpringLayout());
        JPanel baFluSpring = new JPanel(new SpringLayout());
        JPanel baComponentSpring = new JPanel(new SpringLayout());
        JPanel aeroCbillsSpring = new JPanel(new SpringLayout());
        JPanel aeroFluSpring = new JPanel(new SpringLayout());
        JPanel aeroComponentSpring = new JPanel(new SpringLayout());
        JPanel unitCommanderSpring = new JPanel(new SpringLayout());

        JPanel unit2SpringGrid = new JPanel(new GridLayout(2, 3));
        unit2SpringGrid.add(protoCbillsSpring);
        unit2SpringGrid.add(protoFluSpring);
        unit2SpringGrid.add(protoComponentSpring);

        unit2SpringGrid.add(baCbillsSpring);
        unit2SpringGrid.add(baFluSpring);
        unit2SpringGrid.add(baComponentSpring);

        unit2SpringGrid.add(aeroCbillsSpring);
        unit2SpringGrid.add(aeroFluSpring);
        unit2SpringGrid.add(aeroComponentSpring);

        baseTextField = new JTextField(5);
        protoCbillsSpring.add(new JLabel(MESSAGES.getString("lightProtoCost"), SwingConstants.TRAILING));
        baseTextField.setToolTipText("Base " + client.moneyOrFluMessage(true, true, -1) + " for light proto.");
        baseTextField.setName("LightProtoMekPrice");
        protoCbillsSpring.add(baseTextField);

        baseTextField = new JTextField(5);
        protoCbillsSpring.add(new JLabel(MESSAGES.getString("mediumProtoCost"), SwingConstants.TRAILING));
        baseTextField.setToolTipText("Base " + client.moneyOrFluMessage(true, true, -1) + " for medium proto.");
        baseTextField.setName("MediumProtoMekPrice");
        protoCbillsSpring.add(baseTextField);

        baseTextField = new JTextField(5);
        protoCbillsSpring.add(new JLabel(MESSAGES.getString("heavyProtoCost"), SwingConstants.TRAILING));
        baseTextField.setToolTipText("Base " + client.moneyOrFluMessage(true, true, -1) + " for heavy proto.");
        baseTextField.setName("HeavyProtoMekPrice");
        protoCbillsSpring.add(baseTextField);

        baseTextField = new JTextField(5);
        protoCbillsSpring.add(new JLabel(MESSAGES.getString("assaultProtoCost"), SwingConstants.TRAILING));
        baseTextField.setToolTipText("Base " + client.moneyOrFluMessage(true, true, -1) + " for assault proto.");
        baseTextField.setName("AssaultProtoMekPrice");
        protoCbillsSpring.add(baseTextField);

        SpringLayoutHelper.setupSpringGrid(protoCbillsSpring, 4, 2);

        baseTextField = new JTextField(5);
        protoFluSpring.add(new JLabel(MESSAGES.getString("lightProtoFlu"), SwingConstants.TRAILING));
        baseTextField.setToolTipText(MESSAGES.getString("baseFluForLightProto.toolTip"));
        baseTextField.setName("LightProtoMekInf");
        protoFluSpring.add(baseTextField);

        baseTextField = new JTextField(5);
        protoFluSpring.add(new JLabel(MESSAGES.getString("mediumProtoFlu"), SwingConstants.TRAILING));
        baseTextField.setToolTipText(MESSAGES.getString("baseFluForMediumProto.toolTip"));
        baseTextField.setName("MediumProtoMekInf");
        protoFluSpring.add(baseTextField);

        baseTextField = new JTextField(5);
        protoFluSpring.add(new JLabel(MESSAGES.getString("heavyProtoFlu"), SwingConstants.TRAILING));
        baseTextField.setToolTipText(MESSAGES.getString("baseFluForHeavyProto.toolTip"));
        baseTextField.setName("HeavyProtoMekInf");
        protoFluSpring.add(baseTextField);

        baseTextField = new JTextField(5);
        protoFluSpring.add(new JLabel(MESSAGES.getString("assaultProtoFlu"), SwingConstants.TRAILING));
        baseTextField.setToolTipText(MESSAGES.getString("baseFluForAssaultProto.toolTip"));
        baseTextField.setName("AssaultProtoMekInf");
        protoFluSpring.add(baseTextField);

        SpringLayoutHelper.setupSpringGrid(protoFluSpring, 4, 2);

        baseTextField = new JTextField(5);
        protoComponentSpring.add(new JLabel(MESSAGES.getString("lightProtoPp"), SwingConstants.TRAILING));
        baseTextField.setToolTipText(MESSAGES.getString("baseComponentsToMakeLightProto.toolTip"));
        baseTextField.setName("LightProtoMekPP");
        protoComponentSpring.add(baseTextField);

        baseTextField = new JTextField(5);
        protoComponentSpring.add(new JLabel(MESSAGES.getString("mediumProtoPp"), SwingConstants.TRAILING));
        baseTextField.setToolTipText(MESSAGES.getString("baseComponentsToMakeMediumProto.toolTip"));
        baseTextField.setName("MediumProtoMekPP");
        protoComponentSpring.add(baseTextField);

        baseTextField = new JTextField(5);
        protoComponentSpring.add(new JLabel(MESSAGES.getString("heavyProtoPp"), SwingConstants.TRAILING));
        baseTextField.setToolTipText(MESSAGES.getString("baseComponentsToMakeHeavyProto.toolTip"));
        baseTextField.setName("HeavyProtoMekPP");
        protoComponentSpring.add(baseTextField);

        baseTextField = new JTextField(5);
        protoComponentSpring.add(new JLabel(MESSAGES.getString("assaultProtoPp"), SwingConstants.TRAILING));
        baseTextField.setToolTipText(MESSAGES.getString("baseComponentsToMakeAssaultProto.toolTip"));
        baseTextField.setName("AssaultProtoMekPP");
        protoComponentSpring.add(baseTextField);

        SpringLayoutHelper.setupSpringGrid(protoComponentSpring, 4, 2);

        baseTextField = new JTextField(5);
        baCbillsSpring.add(new JLabel(MESSAGES.getString("lightBaCost"), SwingConstants.TRAILING));
        baseTextField.setToolTipText("Base " + client.moneyOrFluMessage(true, true, -1) + " for light ba.");
        baseTextField.setName("LightBattleArmorPrice");
        baCbillsSpring.add(baseTextField);

        baseTextField = new JTextField(5);
        baCbillsSpring.add(new JLabel(MESSAGES.getString("mediumBaCost"), SwingConstants.TRAILING));
        baseTextField.setToolTipText("Base " + client.moneyOrFluMessage(true, true, -1) + " for medium ba.");
        baseTextField.setName("MediumBattleArmorPrice");
        baCbillsSpring.add(baseTextField);

        baseTextField = new JTextField(5);
        baCbillsSpring.add(new JLabel(MESSAGES.getString("heavyBaCost"), SwingConstants.TRAILING));
        baseTextField.setToolTipText("Base " + client.moneyOrFluMessage(true, true, -1) + " for heavy ba.");
        baseTextField.setName("HeavyBattleArmorPrice");
        baCbillsSpring.add(baseTextField);

        baseTextField = new JTextField(5);
        baCbillsSpring.add(new JLabel(MESSAGES.getString("assaultBaCost"), SwingConstants.TRAILING));
        baseTextField.setToolTipText("Base " + client.moneyOrFluMessage(true, true, -1) + " for assault ba.");
        baseTextField.setName("AssaultBattleArmorPrice");
        baCbillsSpring.add(baseTextField);

        SpringLayoutHelper.setupSpringGrid(baCbillsSpring, 4, 2);

        baseTextField = new JTextField(5);
        baFluSpring.add(new JLabel(MESSAGES.getString("lightBaFlu"), SwingConstants.TRAILING));
        baseTextField.setToolTipText(MESSAGES.getString("baseFluForLightBattlearmor.toolTip"));
        baseTextField.setName("LightBattleArmorInf");
        baFluSpring.add(baseTextField);

        baseTextField = new JTextField(5);
        baFluSpring.add(new JLabel(MESSAGES.getString("mediumBaFlu"), SwingConstants.TRAILING));
        baseTextField.setToolTipText(MESSAGES.getString("baseFluForMediumBattlearmor.toolTip"));
        baseTextField.setName("MediumBattleArmorInf");
        baFluSpring.add(baseTextField);

        baseTextField = new JTextField(5);
        baFluSpring.add(new JLabel(MESSAGES.getString("heavyBaFlu"), SwingConstants.TRAILING));
        baseTextField.setToolTipText(MESSAGES.getString("baseFluForHeavyBattlearmor.toolTip"));
        baseTextField.setName("HeavyBattleArmorInf");
        baFluSpring.add(baseTextField);

        baseTextField = new JTextField(5);
        baFluSpring.add(new JLabel(MESSAGES.getString("assaultBaFlu"), SwingConstants.TRAILING));
        baseTextField.setToolTipText(MESSAGES.getString("baseFluForAssaultBattlearmor.toolTip"));
        baseTextField.setName("AssaultBattleArmorInf");
        baFluSpring.add(baseTextField);

        SpringLayoutHelper.setupSpringGrid(baFluSpring, 4, 2);

        baseTextField = new JTextField(5);
        baComponentSpring.add(new JLabel(MESSAGES.getString("lightBaPp"), SwingConstants.TRAILING));
        baseTextField.setToolTipText(MESSAGES.getString("baseComponentsToMakeLightBattlearmor.toolTip"));
        baseTextField.setName("LightBattleArmorPP");
        baComponentSpring.add(baseTextField);

        baseTextField = new JTextField(5);
        baComponentSpring.add(new JLabel(MESSAGES.getString("mediumBaPp"), SwingConstants.TRAILING));
        baseTextField.setToolTipText(MESSAGES.getString("baseComponentsToMakeMediumBattlearmor.toolTip"));
        baseTextField.setName("MediumBattleArmorPP");
        baComponentSpring.add(baseTextField);

        baseTextField = new JTextField(5);
        baComponentSpring.add(new JLabel(MESSAGES.getString("heavyBaPp"), SwingConstants.TRAILING));
        baseTextField.setToolTipText(MESSAGES.getString("baseComponentsToMakeHeavyBattlearmor.toolTip"));
        baseTextField.setName("HeavyBattleArmorPP");
        baComponentSpring.add(baseTextField);

        baseTextField = new JTextField(5);
        baComponentSpring.add(new JLabel(MESSAGES.getString("assaultBaPp"), SwingConstants.TRAILING));
        baseTextField.setToolTipText(MESSAGES.getString("baseComponentsToMakeAssaultBattlearmor.toolTip"));
        baseTextField.setName("AssaultBattleArmorPP");
        baComponentSpring.add(baseTextField);

        SpringLayoutHelper.setupSpringGrid(baComponentSpring, 4, 2);

        baseTextField = new JTextField(5);
        aeroCbillsSpring.add(new JLabel(MESSAGES.getString("lightAeroCost"), SwingConstants.TRAILING));
        baseTextField.setToolTipText("Base " + client.moneyOrFluMessage(true, true, -1) + " for light aero.");
        baseTextField.setName("LightAeroPrice");
        aeroCbillsSpring.add(baseTextField);

        baseTextField = new JTextField(5);
        aeroCbillsSpring.add(new JLabel(MESSAGES.getString("mediumAeroCost"), SwingConstants.TRAILING));
        baseTextField.setToolTipText("Base " + client.moneyOrFluMessage(true, true, -1) + " for medium aero.");
        baseTextField.setName("MediumAeroPrice");
        aeroCbillsSpring.add(baseTextField);

        baseTextField = new JTextField(5);
        aeroCbillsSpring.add(new JLabel(MESSAGES.getString("heavyAeroCost"), SwingConstants.TRAILING));
        baseTextField.setToolTipText("Base " + client.moneyOrFluMessage(true, true, -1) + " for heavy aero.");
        baseTextField.setName("HeavyAeroPrice");
        aeroCbillsSpring.add(baseTextField);

        baseTextField = new JTextField(5);
        aeroCbillsSpring.add(new JLabel(MESSAGES.getString("assaultAeroCost"), SwingConstants.TRAILING));
        baseTextField.setToolTipText("Base " + client.moneyOrFluMessage(true, true, -1) + " for assault aero.");
        baseTextField.setName("AssaultAeroPrice");
        aeroCbillsSpring.add(baseTextField);

        SpringLayoutHelper.setupSpringGrid(aeroCbillsSpring, 4, 2);

        baseTextField = new JTextField(5);
        aeroFluSpring.add(new JLabel(MESSAGES.getString("lightAeroFlu"), SwingConstants.TRAILING));
        baseTextField.setToolTipText(MESSAGES.getString("baseFluForLightAero.toolTip"));
        baseTextField.setName("LightAeroInf");
        aeroFluSpring.add(baseTextField);

        baseTextField = new JTextField(5);
        aeroFluSpring.add(new JLabel(MESSAGES.getString("mediumAeroFlu"), SwingConstants.TRAILING));
        baseTextField.setToolTipText(MESSAGES.getString("baseFluForMediumAero.toolTip"));
        baseTextField.setName("MediumAeroInf");
        aeroFluSpring.add(baseTextField);

        baseTextField = new JTextField(5);
        aeroFluSpring.add(new JLabel(MESSAGES.getString("heavyAeroFlu"), SwingConstants.TRAILING));
        baseTextField.setToolTipText(MESSAGES.getString("baseFluForHeavyAero.toolTip"));
        baseTextField.setName("HeavyAeroInf");
        aeroFluSpring.add(baseTextField);

        baseTextField = new JTextField(5);
        aeroFluSpring.add(new JLabel(MESSAGES.getString("assaultAeroFlu"), SwingConstants.TRAILING));
        baseTextField.setToolTipText(MESSAGES.getString("baseFluForAssaultAero.toolTip"));
        baseTextField.setName("AssaultAeroInf");
        aeroFluSpring.add(baseTextField);

        SpringLayoutHelper.setupSpringGrid(aeroFluSpring, 2);

        baseTextField = new JTextField(5);
        aeroComponentSpring.add(new JLabel(MESSAGES.getString("lightAeroPp"), SwingConstants.TRAILING));
        baseTextField.setToolTipText(MESSAGES.getString("baseComponentsToMakeLightAero.toolTip"));
        baseTextField.setName("LightAeroPP");
        aeroComponentSpring.add(baseTextField);

        baseTextField = new JTextField(5);
        aeroComponentSpring.add(new JLabel(MESSAGES.getString("mediumAeroPp"), SwingConstants.TRAILING));
        baseTextField.setToolTipText(MESSAGES.getString("baseComponentsToMakeMediumAero.toolTip"));
        baseTextField.setName("MediumAeroPP");
        aeroComponentSpring.add(baseTextField);

        baseTextField = new JTextField(5);
        aeroComponentSpring.add(new JLabel(MESSAGES.getString("heavyAeroPp"), SwingConstants.TRAILING));
        baseTextField.setToolTipText(MESSAGES.getString("baseComponentsToMakeHeavyAero.toolTip"));
        baseTextField.setName("HeavyAeroPP");
        aeroComponentSpring.add(baseTextField);

        baseTextField = new JTextField(5);
        aeroComponentSpring.add(new JLabel(MESSAGES.getString("assaultAeroPp"), SwingConstants.TRAILING));
        baseTextField.setToolTipText(MESSAGES.getString("baseComponentsToMakeAssaultAero.toolTip"));
        baseTextField.setName("AssaultAeroPP");
        aeroComponentSpring.add(baseTextField);

        SpringLayoutHelper.setupSpringGrid(aeroComponentSpring, 4, 2);

        //flow layout of labels and text boxes w/ non-original multipliers
        JPanel unit2TextFlow = new JPanel();

        baseTextField = new JTextField(5);
        unit2TextFlow.add(new JLabel(MESSAGES.getString("nonorigMoneyMulti"), SwingConstants.TRAILING));
        baseTextField.setToolTipText(MESSAGES.getString("costMultiplierForUnitsPurchasedFrom.toolTip"));
        baseTextField.setName("NonOriginalCBillMultiplier");
        unit2TextFlow.add(baseTextField);

        baseTextField = new JTextField(5);
        unit2TextFlow.add(new JLabel(MESSAGES.getString("nonorigFluMulti"), SwingConstants.TRAILING));
        baseTextField.setToolTipText(MESSAGES.getString("fluPriceMultiplierForUnitsPurchased.toolTip"));
        baseTextField.setName("NonOriginalInfluenceMultiplier");
        unit2TextFlow.add(baseTextField);

        baseTextField = new JTextField(5);
        unit2TextFlow.add(new JLabel(MESSAGES.getString("nonorigPpMulti"), SwingConstants.TRAILING));
        baseTextField.setToolTipText(MESSAGES.getString("componentUseMultiplierForUnitsPurchased.toolTip"));
        baseTextField.setName("NonOriginalComponentMultiplier");
        unit2TextFlow.add(baseTextField);

        JPanel unit3TextFlow = new JPanel();

        baseTextField = new JTextField(5);
        unit3TextFlow.add(new JLabel(MESSAGES.getString("lightType"), SwingConstants.TRAILING));
        baseTextField.setToolTipText(
              MESSAGES.getString("titleToBeDisplayedOfLight.toolTip"));
        baseTextField.setName("LightFactoryTypeTitle");
        unit3TextFlow.add(baseTextField);

        baseTextField = new JTextField(5);
        unit3TextFlow.add(new JLabel(MESSAGES.getString("mediumType"), SwingConstants.TRAILING));
        baseTextField.setToolTipText(
              MESSAGES.getString("titleToBeDisplayedOfMedium.toolTip"));
        baseTextField.setName("MediumFactoryTypeTitle");
        unit3TextFlow.add(baseTextField);

        baseTextField = new JTextField(5);
        unit3TextFlow.add(new JLabel(MESSAGES.getString("heavyType"), SwingConstants.TRAILING));
        baseTextField.setToolTipText(
              MESSAGES.getString("titleToBeDisplayedOfHeavy.toolTip"));
        baseTextField.setName("HeavyFactoryTypeTitle");
        unit3TextFlow.add(baseTextField);

        baseTextField = new JTextField(5);
        unit3TextFlow.add(new JLabel(MESSAGES.getString("assaultType"), SwingConstants.TRAILING));
        baseTextField.setToolTipText(
              MESSAGES.getString("titleToBeDisplayedOfAssault.toolTip"));
        baseTextField.setName("AssaultFactoryTypeTitle");
        unit3TextFlow.add(baseTextField);

        JPanel unit4TextFlow = new JPanel(new SpringLayout());

        baseTextField = new JTextField(5);
        unit4TextFlow.add(new JLabel(MESSAGES.getString("mekClass"), SwingConstants.TRAILING));
        baseTextField.setToolTipText(
              MESSAGES.getString("titleToBeDisplayedOfMek.toolTip"));
        baseTextField.setName("MekFactoryClassTitle");
        unit4TextFlow.add(baseTextField);

        baseTextField = new JTextField(5);
        unit4TextFlow.add(new JLabel(MESSAGES.getString("veeClass"), SwingConstants.TRAILING));
        baseTextField.setToolTipText(
              MESSAGES.getString("titleToBeDisplayedOfVee.toolTip"));
        baseTextField.setName("VehicleFactoryClassTitle");
        unit4TextFlow.add(baseTextField);

        baseTextField = new JTextField(5);
        unit4TextFlow.add(new JLabel(MESSAGES.getString("infClass"), SwingConstants.TRAILING));
        baseTextField.setToolTipText(
              MESSAGES.getString("titleToBeDisplayedOfInfantry.toolTip"));
        baseTextField.setName("InfantryFactoryClassTitle");
        unit4TextFlow.add(baseTextField);

        baseTextField = new JTextField(7);
        unit4TextFlow.add(new JLabel(MESSAGES.getString("protoClass"), SwingConstants.TRAILING));
        baseTextField.setToolTipText(
              MESSAGES.getString("titleToBeDisplayedOfProtomek.toolTip"));
        baseTextField.setName("ProtoMekFactoryClassTitle");
        unit4TextFlow.add(baseTextField);

        baseTextField = new JTextField(11);
        unit4TextFlow.add(new JLabel(MESSAGES.getString("baClass"), SwingConstants.TRAILING));
        baseTextField.setToolTipText(
              MESSAGES.getString("titleToBeDisplayedOfBattlearmor.toolTip"));
        baseTextField.setName("BattleArmorFactoryClassTitle");
        unit4TextFlow.add(baseTextField);

        baseTextField = new JTextField(5);
        unit4TextFlow.add(new JLabel(MESSAGES.getString("aeroClass"), SwingConstants.TRAILING));
        baseTextField.setToolTipText(
              MESSAGES.getString("titleToBeDisplayedOfAero.toolTip"));
        baseTextField.setName("AeroFactoryClassTitle");
        unit4TextFlow.add(baseTextField);

        SpringLayoutHelper.setupSpringGrid(unit4TextFlow, 6);

        baseCheckBox = new JCheckBox(MESSAGES.getString("allowMekCommanders"));
        baseCheckBox.setToolTipText(
              MESSAGES.getString("allowMeksToBeSetAs.toolTip"));
        baseCheckBox.setName("allowUnitCommanderMek");
        unitCommanderSpring.add(baseCheckBox);

        baseCheckBox = new JCheckBox(MESSAGES.getString("allowVeeCommanders"));
        baseCheckBox.setToolTipText(
              MESSAGES.getString("allowVehiclesToBeSetAs.toolTip"));
        baseCheckBox.setName("allowUnitCommanderVehicle");
        unitCommanderSpring.add(baseCheckBox);

        baseCheckBox = new JCheckBox(MESSAGES.getString("allowInfCommanders"));
        baseCheckBox.setToolTipText(
              MESSAGES.getString("allowInfantryToBeSetAs.toolTip"));
        baseCheckBox.setName("allowUnitCommanderInfantry");
        unitCommanderSpring.add(baseCheckBox);

        baseCheckBox = new JCheckBox(MESSAGES.getString("allowProtoCommanders"));
        baseCheckBox.setToolTipText(
              MESSAGES.getString("allowProtomeksToBeSetAs.toolTip"));
        baseCheckBox.setName("allowUnitCommanderProtoMek");
        unitCommanderSpring.add(baseCheckBox);

        baseCheckBox = new JCheckBox(MESSAGES.getString("allowBaCommanders"));
        baseCheckBox.setToolTipText(
              MESSAGES.getString("allowBattlearmorToBeSetAs.toolTip"));
        baseCheckBox.setName("allowUnitCommanderBattleArmor");
        unitCommanderSpring.add(baseCheckBox);

        baseCheckBox = new JCheckBox(MESSAGES.getString("allowVtolCommanders"));
        baseCheckBox.setToolTipText(
              MESSAGES.getString("allowVtolToBeSetAs.toolTip"));
        baseCheckBox.setName("allowUnitCommanderVTOL");
        unitCommanderSpring.add(baseCheckBox);

        baseCheckBox = new JCheckBox(MESSAGES.getString("allowAeroCommanders"));
        baseCheckBox.setToolTipText(
              MESSAGES.getString("allowAeroToBeSetAs.toolTip"));
        baseCheckBox.setName("allowUnitCommanderAero");
        unitCommanderSpring.add(baseCheckBox);

        baseCheckBox = new JCheckBox(MESSAGES.getString("allowFightingWithoutCommanders"));
        baseCheckBox.setToolTipText(
              MESSAGES.getString("allowPlayersToGoActiveWithout.toolTip"));
        baseCheckBox.setName("allowGoingActiveWithoutUnitCommanders");
        unitCommanderSpring.add(baseCheckBox);
        SpringLayoutHelper.setupSpringGrid(unitCommanderSpring, 3);

        //build complete panel, wrapped in box
        JPanel unit2Box = new JPanel();
        unit2Box.setLayout(new BoxLayout(unit2Box, BoxLayout.Y_AXIS));
        unit2Box.add(unit2SpringGrid);
        unit2Box.add(unit2TextFlow);
        unit2Box.add(unit3TextFlow);
        // in a panel of its own, because the grid breaks when the box makes it wider
        JPanel classTitlePanel = new JPanel();
        classTitlePanel.add(unit4TextFlow);
        unit2Box.add(classTitlePanel);
        unit2Box.add(unitCommanderSpring);

        unit2Panel.add(unit2Box);

        /*
         * CONSTRUCT MEZZO/Pricemod PANEL
         */
        JPanel MekSpring = new JPanel(new SpringLayout());
        JPanel VehicleSpring = new JPanel(new SpringLayout());
        JPanel InfantrySpring = new JPanel(new SpringLayout());
        JPanel BattleArmorSpring = new JPanel(new SpringLayout());
        JPanel ProtoMekSpring = new JPanel(new SpringLayout());
        JPanel AeroSpring = new JPanel(new SpringLayout());

        JPanel buySellSpring = new JPanel(new SpringLayout());

        baseTextField = new JTextField(5);
        MekSpring.add(new JLabel(MESSAGES.getString("lightMekPricemod"), SwingConstants.TRAILING));
        baseTextField.setToolTipText(MESSAGES.getString("amountAddedToPricemodToDirect.toolTip"));
        baseTextField.setName("SellDirectLightMekPrice");
        MekSpring.add(baseTextField);

        baseTextField = new JTextField(5);
        MekSpring.add(new JLabel(MESSAGES.getString("mediumMekPricemod"), SwingConstants.TRAILING));
        baseTextField.setToolTipText(MESSAGES.getString("amountAddedToPricemodToDirect.toolTip"));
        baseTextField.setName("SellDirectMediumMekPrice");
        MekSpring.add(baseTextField);

        baseTextField = new JTextField(5);
        MekSpring.add(new JLabel(MESSAGES.getString("heavyMekPricemod"), SwingConstants.TRAILING));
        baseTextField.setToolTipText(MESSAGES.getString("amountAddedToPricemodToDirect.toolTip"));
        baseTextField.setName("SellDirectHeavyMekPrice");
        MekSpring.add(baseTextField);

        baseTextField = new JTextField(5);
        MekSpring.add(new JLabel(MESSAGES.getString("assaultMekPricemod"), SwingConstants.TRAILING));
        baseTextField.setToolTipText(MESSAGES.getString("amountAddedToPricemodToDirect.toolTip"));
        baseTextField.setName("SellDirectAssaultMekPrice");
        MekSpring.add(baseTextField);

        SpringLayoutHelper.setupSpringGrid(MekSpring, 4, 2);

        baseTextField = new JTextField(5);
        VehicleSpring.add(new JLabel(MESSAGES.getString("lightVehiclePricemod"), SwingConstants.TRAILING));
        baseTextField.setToolTipText(MESSAGES.getString("amountAddedToPricemodToDirect.toolTip2"));
        baseTextField.setName("SellDirectLightVehiclePrice");
        VehicleSpring.add(baseTextField);

        baseTextField = new JTextField(5);
        VehicleSpring.add(new JLabel(MESSAGES.getString("mediumVehiclePricemod"), SwingConstants.TRAILING));
        baseTextField.setToolTipText(MESSAGES.getString("amountAddedToPricemodToDirect.toolTip2"));
        baseTextField.setName("SellDirectMediumVehiclePrice");
        VehicleSpring.add(baseTextField);

        baseTextField = new JTextField(5);
        VehicleSpring.add(new JLabel(MESSAGES.getString("heavyVehiclePricemod"), SwingConstants.TRAILING));
        baseTextField.setToolTipText(MESSAGES.getString("amountAddedToPricemodToDirect.toolTip2"));
        baseTextField.setName("SellDirectHeavyVehiclePrice");
        VehicleSpring.add(baseTextField);

        baseTextField = new JTextField(5);
        VehicleSpring.add(new JLabel(MESSAGES.getString("assaultVehiclePricemod"), SwingConstants.TRAILING));
        baseTextField.setToolTipText(MESSAGES.getString("amountAddedToPricemodToDirect.toolTip2"));
        baseTextField.setName("SellDirectAssaultVehiclePrice");
        VehicleSpring.add(baseTextField);

        SpringLayoutHelper.setupSpringGrid(VehicleSpring, 4, 2);

        baseTextField = new JTextField(5);
        InfantrySpring.add(new JLabel(MESSAGES.getString("lightInfantryPricemod"), SwingConstants.TRAILING));
        baseTextField.setToolTipText(MESSAGES.getString("amountAddedToPricemodToDirect.toolTip3"));
        baseTextField.setName("SellDirectLightInfantryPrice");
        InfantrySpring.add(baseTextField);

        baseTextField = new JTextField(5);
        InfantrySpring.add(new JLabel(MESSAGES.getString("mediumInfantryPricemod"), SwingConstants.TRAILING));
        baseTextField.setToolTipText(MESSAGES.getString("amountAddedToPricemodToDirect.toolTip3"));
        baseTextField.setName("SellDirectMediumInfantryPrice");
        InfantrySpring.add(baseTextField);

        baseTextField = new JTextField(5);
        InfantrySpring.add(new JLabel(MESSAGES.getString("heavyInfantryPricemod"), SwingConstants.TRAILING));
        baseTextField.setToolTipText(MESSAGES.getString("amountAddedToPricemodToDirect.toolTip3"));
        baseTextField.setName("SellDirectHeavyInfantryPrice");
        InfantrySpring.add(baseTextField);

        baseTextField = new JTextField(5);
        InfantrySpring.add(new JLabel(MESSAGES.getString("assaultInfantryPricemod"), SwingConstants.TRAILING));
        baseTextField.setToolTipText(MESSAGES.getString("amountAddedToPricemodToDirect.toolTip3"));
        baseTextField.setName("SellDirectAssaultInfantryPrice");
        InfantrySpring.add(baseTextField);

        SpringLayoutHelper.setupSpringGrid(InfantrySpring, 4, 2);

        baseTextField = new JTextField(5);
        BattleArmorSpring.add(new JLabel(MESSAGES.getString("lightBattlearmorPricemod"), SwingConstants.TRAILING));
        baseTextField.setToolTipText(MESSAGES.getString("amountAddedToPricemodToDirect.toolTip4"));
        baseTextField.setName("SellDirectLightBattleArmorPrice");
        BattleArmorSpring.add(baseTextField);

        baseTextField = new JTextField(5);
        BattleArmorSpring.add(new JLabel(MESSAGES.getString("mediumBattlearmorPricemod"), SwingConstants.TRAILING));
        baseTextField.setToolTipText(MESSAGES.getString("amountAddedToPricemodToDirect.toolTip4"));
        baseTextField.setName("SellDirectMediumBattleArmorPrice");
        BattleArmorSpring.add(baseTextField);

        baseTextField = new JTextField(5);
        BattleArmorSpring.add(new JLabel(MESSAGES.getString("heavyBattlearmorPricemod"), SwingConstants.TRAILING));
        baseTextField.setToolTipText(MESSAGES.getString("amountAddedToPricemodToDirect.toolTip4"));
        baseTextField.setName("SellDirectHeavyBattleArmorPrice");
        BattleArmorSpring.add(baseTextField);

        baseTextField = new JTextField(5);
        BattleArmorSpring.add(new JLabel(MESSAGES.getString("assaultBattlearmorPricemod"), SwingConstants.TRAILING));
        baseTextField.setToolTipText(MESSAGES.getString("amountAddedToPricemodToDirect.toolTip4"));
        baseTextField.setName("SellDirectAssaultBattleArmorPrice");
        BattleArmorSpring.add(baseTextField);

        SpringLayoutHelper.setupSpringGrid(BattleArmorSpring, 4, 2);

        baseTextField = new JTextField(5);
        ProtoMekSpring.add(new JLabel(MESSAGES.getString("lightProtomekPricemod"), SwingConstants.TRAILING));
        baseTextField.setToolTipText(MESSAGES.getString("amountAddedToPricemodToDirect.toolTip5"));
        baseTextField.setName("SellDirectLightProtoMekPrice");
        ProtoMekSpring.add(baseTextField);

        baseTextField = new JTextField(5);
        ProtoMekSpring.add(new JLabel(MESSAGES.getString("mediumProtomekPricemod"), SwingConstants.TRAILING));
        baseTextField.setToolTipText(MESSAGES.getString("amountAddedToPricemodToDirect.toolTip5"));
        baseTextField.setName("SellDirectMediumProtoMekPrice");
        ProtoMekSpring.add(baseTextField);

        baseTextField = new JTextField(5);
        ProtoMekSpring.add(new JLabel(MESSAGES.getString("heavyProtomekPricemod"), SwingConstants.TRAILING));
        baseTextField.setToolTipText(MESSAGES.getString("amountAddedToPricemodToDirect.toolTip5"));
        baseTextField.setName("SellDirectHeavyProtoMekPrice");
        ProtoMekSpring.add(baseTextField);

        baseTextField = new JTextField(5);
        ProtoMekSpring.add(new JLabel(MESSAGES.getString("assaultProtomekPricemod"), SwingConstants.TRAILING));
        baseTextField.setToolTipText(MESSAGES.getString("amountAddedToPricemodToDirect.toolTip5"));
        baseTextField.setName("SellDirectAssaultProtoMekPrice");
        ProtoMekSpring.add(baseTextField);

        SpringLayoutHelper.setupSpringGrid(ProtoMekSpring, 4, 2);

        baseTextField = new JTextField(5);
        AeroSpring.add(new JLabel(MESSAGES.getString("lightAeroPricemod"), SwingConstants.TRAILING));
        baseTextField.setToolTipText(MESSAGES.getString("amountAddedToPricemodToDirect.toolTip6"));
        baseTextField.setName("SellDirectLightAeroPrice");
        AeroSpring.add(baseTextField);

        baseTextField = new JTextField(5);
        AeroSpring.add(new JLabel(MESSAGES.getString("mediumAeroPricemod"), SwingConstants.TRAILING));
        baseTextField.setToolTipText(MESSAGES.getString("amountAddedToPricemodToDirect.toolTip6"));
        baseTextField.setName("SellDirectMediumAeroPrice");
        AeroSpring.add(baseTextField);

        baseTextField = new JTextField(5);
        AeroSpring.add(new JLabel(MESSAGES.getString("heavyAeroPricemod"), SwingConstants.TRAILING));
        baseTextField.setToolTipText(MESSAGES.getString("amountAddedToPricemodToDirect.toolTip6"));
        baseTextField.setName("SellDirectHeavyAeroPrice");
        AeroSpring.add(baseTextField);

        baseTextField = new JTextField(5);
        AeroSpring.add(new JLabel(MESSAGES.getString("assaultAeroPricemod"), SwingConstants.TRAILING));
        baseTextField.setToolTipText(MESSAGES.getString("amountAddedToPricemodToDirect.toolTip6"));
        baseTextField.setName("SellDirectAssaultAeroPrice");
        AeroSpring.add(baseTextField);

        SpringLayoutHelper.setupSpringGrid(AeroSpring, 4, 2);

        buySellSpring.add(MekSpring);
        buySellSpring.add(VehicleSpring);
        buySellSpring.add(InfantrySpring);
        buySellSpring.add(BattleArmorSpring);
        buySellSpring.add(ProtoMekSpring);
        buySellSpring.add(AeroSpring);

        SpringLayoutHelper.setupSpringGrid(buySellSpring, 2, 3);

        JPanel buySellSpring2 = new JPanel();
        buySellSpring2.setLayout(new BoxLayout(buySellSpring2, BoxLayout.Y_AXIS));

        //finalize layout
        baseCheckBox = new JCheckBox(MESSAGES.getString("useDirectSell"));
        baseCheckBox.setName("UseDirectSell");

        buySellSpring2.add(baseCheckBox);
        buySellSpring2.add(buySellSpring);

        //SpringLayoutHelper.setupSpringGrid(buySellSpring2 , 1, 3);
        directSellPanel.add(buySellSpring2);

        /*
         * FACTION TAB CONSTRUCTION
         */
        JPanel factionSpring1 = new JPanel(new SpringLayout());
        JPanel factionSpring2 = new JPanel(new SpringLayout());

        baseTextField = new JTextField(5);
        factionSpring1.add(new JLabel(MESSAGES.getString("lightXp"), SwingConstants.TRAILING));
        baseTextField.setToolTipText(MESSAGES.getString("xpRequiredToBuyLightUnits.toolTip"));
        baseTextField.setName("MinEXPforLight");
        factionSpring1.add(baseTextField);

        baseTextField = new JTextField(5);
        factionSpring1.add(new JLabel(MESSAGES.getString("mediumXp"), SwingConstants.TRAILING));
        baseTextField.setToolTipText(MESSAGES.getString("xpRequiredToBuyMediumUnits.toolTip"));
        baseTextField.setName("MinEXPforMedium");
        factionSpring1.add(baseTextField);

        baseTextField = new JTextField(5);
        factionSpring1.add(new JLabel(MESSAGES.getString("heavyXp"), SwingConstants.TRAILING));
        baseTextField.setToolTipText(MESSAGES.getString("xpRequiredToBuyHeavyUnits.toolTip"));
        baseTextField.setName("MinEXPforHeavy");
        factionSpring1.add(baseTextField);

        baseTextField = new JTextField(5);
        factionSpring1.add(new JLabel(MESSAGES.getString("assaultXp"), SwingConstants.TRAILING));
        baseTextField.setToolTipText(MESSAGES.getString("xpRequiredToBuyAssaultUnits.toolTip"));
        baseTextField.setName("MinEXPforAssault");
        factionSpring1.add(baseTextField);

        baseTextField = new JTextField(5);
        factionSpring1.add(new JLabel(MESSAGES.getString("minHouseTechs"), SwingConstants.TRAILING));
        baseTextField.setToolTipText(MESSAGES.getString("minimumNumberOfFactionTechsAssigned.toolTip"));
        baseTextField.setName("MinimumHouseBays");
        factionSpring1.add(baseTextField);

        baseTextField = new JTextField(5);
        factionSpring1.add(new JLabel(MESSAGES.getString("expForBay"), SwingConstants.TRAILING));
        baseTextField.setToolTipText(MESSAGES.getString("amountOfExperienceAPlayerNeeds.toolTip"));
        baseTextField.setName("ExperienceForBay");
        factionSpring1.add(baseTextField);

        baseTextField = new JTextField(5);
        factionSpring1.add(new JLabel(MESSAGES.getString("maxBaysFromExp"), SwingConstants.TRAILING));
        baseTextField.setToolTipText(MESSAGES.getString("maximumNumberOfBaysAPlayer.toolTip"));
        baseTextField.setName("MaxBaysFromEXP");
        factionSpring1.add(baseTextField);

        baseTextField = new JTextField(5);
        factionSpring1.add(new JLabel(MESSAGES.getString("donationsAllowed"), SwingConstants.TRAILING));
        baseTextField.setToolTipText(MESSAGES.getString("numberOfDonationsPlayersAreAllowed.toolTip"));
        baseTextField.setName("DonationsAllowed");
        factionSpring1.add(baseTextField);

        baseTextField = new JTextField(5);
        factionSpring1.add(new JLabel(MESSAGES.getString("scrapsAllowed"), SwingConstants.TRAILING));
        baseTextField.setToolTipText(MESSAGES.getString("numberOfScrapsPlayersAreAllowed.toolTip"));
        baseTextField.setName("ScrapsAllowed");
        factionSpring1.add(baseTextField);

        baseTextField = new JTextField(5);
        factionSpring1.add(new JLabel(MESSAGES.getString("maxMotdLength"), SwingConstants.TRAILING));
        baseTextField.setToolTipText(MESSAGES.getString("maxNumberOfCharactersAllowedIn.toolTip"));
        baseTextField.setName("MaxMOTDLength");
        factionSpring1.add(baseTextField);

        SpringLayoutHelper.setupSpringGrid(factionSpring1, 2);

        //faction spring #2
        baseTextField = new JTextField(5);
        factionSpring2.add(new JLabel(MESSAGES.getString("welfareCeiling"), SwingConstants.TRAILING));
        baseTextField.setToolTipText(MESSAGES.getString("maxOfCbillsAPlayerCan.toolTip"));
        baseTextField.setName("WelfareCeiling");
        factionSpring2.add(baseTextField);

        baseTextField = new JTextField(5);
        factionSpring2.add(new JLabel(MESSAGES.getString("totalHangarBvForWelfare"), SwingConstants.TRAILING));
        baseTextField.setToolTipText(MESSAGES.getString("theMaxBvAPlayerCan.toolTip"));
        baseTextField.setName("WelfareTotalUnitBVCeiling");
        factionSpring2.add(baseTextField);

        baseTextField = new JTextField(5);
        factionSpring2.add(new JLabel(MESSAGES.getString("costMultiDonate"), SwingConstants.TRAILING));
        baseTextField.setToolTipText(MESSAGES.getString("costToDonateAUnitIs.toolTip"));
        baseTextField.setName("DonationCostMultiplier");
        factionSpring2.add(baseTextField);

        baseTextField = new JTextField(5);
        factionSpring2.add(new JLabel(MESSAGES.getString("costMultiToBuyUsed"), SwingConstants.TRAILING));
        baseTextField.setToolTipText(MESSAGES.getString("costToPurchaseAUsedUnit.toolTip"));
        baseTextField.setName("UsedPurchaseCostMulti");
        factionSpring2.add(baseTextField);

        baseTextField = new JTextField(5);
        factionSpring2.add(new JLabel(MESSAGES.getString("costMultiScrap"), SwingConstants.TRAILING));
        baseTextField.setToolTipText(MESSAGES.getString("costToScrapAUnitIs.toolTip"));
        baseTextField.setName("ScrapCostMultiplier");
        factionSpring2.add(baseTextField);

        baseTextField = new JTextField(5);
        factionSpring2.add(new JLabel(MESSAGES.getString("armorScrapCost"), SwingConstants.TRAILING));
        baseTextField.setToolTipText(
              MESSAGES.getString("floatFieldArOnlyPercentOf.toolTip"));
        baseTextField.setName("CostToScrapOnlArmorDamage");
        factionSpring2.add(baseTextField);

        baseTextField = new JTextField(5);
        factionSpring2.add(new JLabel(MESSAGES.getString("criticalScrapCost"), SwingConstants.TRAILING));
        baseTextField.setToolTipText(
              MESSAGES.getString("floatFieldArOnlyPercentOf.toolTip2"));
        baseTextField.setName("CostToScrapCriticallyDamaged");
        factionSpring2.add(baseTextField);

        baseTextField = new JTextField(5);
        factionSpring2.add(new JLabel(MESSAGES.getString("engined"), SwingConstants.TRAILING));
        baseTextField.setToolTipText(
              MESSAGES.getString("floatFieldArOnlyPercentOf.toolTip3"));
        baseTextField.setName("CostToScrapEngined");
        factionSpring2.add(baseTextField);

        baseTextField = new JTextField(5);
        factionSpring2.add(new JLabel(MESSAGES.getString("daysBetweenPromotions"), SwingConstants.TRAILING));
        baseTextField.setToolTipText(
              MESSAGES.getString("integerFieldHowManyDaysA.toolTip"));
        baseTextField.setName("daysbetweenpromotions");
        factionSpring2.add(baseTextField);


        SpringLayoutHelper.setupSpringGrid(factionSpring2, 2);

        //setup CBoxes
        JPanel factionCBoxSpring = new JPanel(new SpringLayout());

        baseCheckBox = new JCheckBox(MESSAGES.getString("donateUnenroll"));
        baseCheckBox.setToolTipText(
              MESSAGES.getString("ifCheckedPlayersThatUnenrollWill.toolTip"));
        baseCheckBox.setName("DonateUnitsUponUnenrollment");
        factionCBoxSpring.add(baseCheckBox);

        baseCheckBox = new JCheckBox(MESSAGES.getString("factionNamesOnGames"));
        baseCheckBox.setToolTipText(
              MESSAGES.getString("ifCheckedFactionNamesWillReplace.toolTip"));
        baseCheckBox.setName("ShowCompleteGameInfoOnTick");
        factionCBoxSpring.add(baseCheckBox);

        baseCheckBox = new JCheckBox(MESSAGES.getString("factionNamesInNews"));
        baseCheckBox.setToolTipText(
              MESSAGES.getString("ifCheckedFactionNamesWillReplace.toolTip2"));
        baseCheckBox.setName("ShowCompleteGameInfoInNews");
        factionCBoxSpring.add(baseCheckBox);

        baseCheckBox = new JCheckBox(MESSAGES.getString("autoPromoteSubFactions"));
        baseCheckBox.setToolTipText(
              MESSAGES.getString("ifCheckedAPlayerWillBe.toolTip"));
        baseCheckBox.setName("autoPromoteSubFaction");
        factionCBoxSpring.add(baseCheckBox);

        SpringLayoutHelper.setupSpringGrid(factionCBoxSpring, 3);

        //finalize the layout
        JPanel factionBox = new JPanel();
        factionBox.setLayout(new BoxLayout(factionBox, BoxLayout.Y_AXIS));
        JPanel factionSpringFlow = new JPanel();
        factionSpringFlow.add(factionSpring1);
        factionSpringFlow.add(factionSpring2);
        factionBox.add(factionSpringFlow);
        factionBox.add(factionCBoxSpring);
        factionPanel.add(factionBox);

        /*
         * PRODUCTION/FACTORY PANEL CONSTRUCTION
         */
        JPanel refreshSpringPanel = new JPanel(new SpringLayout());
        JPanel salesSpringPanel = new JPanel(new SpringLayout());
        JPanel apSpringPanel = new JPanel(new SpringLayout());
        JPanel prodMiscPanel = new JPanel(new SpringLayout());
        JPanel prodCBoxSpring = new JPanel(new SpringLayout());

        //refresh spring
        baseTextField = new JTextField(5);
        refreshSpringPanel.add(new JLabel(MESSAGES.getString("lightRefresh"), SwingConstants.TRAILING));
        baseTextField.setToolTipText(MESSAGES.getString("miniticksToRefreshALightFactory.toolTip"));
        baseTextField.setName("LightRefresh");
        refreshSpringPanel.add(baseTextField);

        baseTextField = new JTextField(5);
        refreshSpringPanel.add(new JLabel(MESSAGES.getString("mediumRefresh"), SwingConstants.TRAILING));
        baseTextField.setToolTipText(MESSAGES.getString("miniticksToRefreshAMediumFactory.toolTip"));
        baseTextField.setName("MediumRefresh");
        refreshSpringPanel.add(baseTextField);

        baseTextField = new JTextField(5);
        refreshSpringPanel.add(new JLabel(MESSAGES.getString("heavyRefresh"), SwingConstants.TRAILING));
        baseTextField.setToolTipText(MESSAGES.getString("miniticksToRefreshAHeavyFactory.toolTip"));
        baseTextField.setName("HeavyRefresh");
        refreshSpringPanel.add(baseTextField);

        baseTextField = new JTextField(5);
        refreshSpringPanel.add(new JLabel(MESSAGES.getString("assaultRefresh"), SwingConstants.TRAILING));
        baseTextField.setToolTipText(MESSAGES.getString("miniticksToRefreshAAssaultFactory.toolTip"));
        baseTextField.setName("AssaultRefresh");
        refreshSpringPanel.add(baseTextField);

        //sales spring
        baseTextField = new JTextField(5);
        salesSpringPanel.add(new JLabel(MESSAGES.getString("lightSaleTime"), SwingConstants.TRAILING));
        baseTextField.setToolTipText(MESSAGES.getString("lengthOfFactionBmSaleOf.toolTip"));
        baseTextField.setName("LightSaleTicks");
        salesSpringPanel.add(baseTextField);

        baseTextField = new JTextField(5);
        salesSpringPanel.add(new JLabel(MESSAGES.getString("mediumSaleTime"), SwingConstants.TRAILING));
        baseTextField.setToolTipText(MESSAGES.getString("lengthOfFactionBmSaleOf.toolTip2"));
        baseTextField.setName("MediumSaleTicks");
        salesSpringPanel.add(baseTextField);

        baseTextField = new JTextField(5);
        salesSpringPanel.add(new JLabel(MESSAGES.getString("heavySaleTime"), SwingConstants.TRAILING));
        baseTextField.setToolTipText(MESSAGES.getString("lengthOfFactionBmSaleOf.toolTip3"));
        baseTextField.setName("HeavySaleTicks");
        salesSpringPanel.add(baseTextField);

        baseTextField = new JTextField(5);
        salesSpringPanel.add(new JLabel(MESSAGES.getString("assaultSaleTime"), SwingConstants.TRAILING));
        baseTextField.setToolTipText(MESSAGES.getString("lengthOfFactionBmSaleOf.toolTip4"));
        baseTextField.setName("AssaultSaleTicks");
        salesSpringPanel.add(baseTextField);

		/*
		//autoproduction spring
        baseTextField = new JTextField(5);
		apSpringPanel.add(new JLabel("Lights to AP:", SwingConstants.TRAILING));
        baseTextField.setToolTipText("Number of units worth of stored components to trigger an AP attempt for light units");
        baseTextField.setName("APAtMaxLightUnits");
		apSpringPanel.add(baseTextField);

        baseTextField = new JTextField(5);
		apSpringPanel.add(new JLabel("Mediums to AP:", SwingConstants.TRAILING));
        baseTextField.setToolTipText("Number of units worth of stored components to trigger an AP attempt for medium units");
        baseTextField.setName("APAtMaxMediumUnits");
		apSpringPanel.add(baseTextField);

        baseTextField = new JTextField(5);
		apSpringPanel.add(new JLabel("Heavies to AP:", SwingConstants.TRAILING));
        baseTextField.setToolTipText("Number of units worth of stored components to trigger an AP attempt for heavy units");
        baseTextField.setName("APAtMaxHeavyUnits");
		apSpringPanel.add(baseTextField);

        baseTextField = new JTextField(5);
		apSpringPanel.add(new JLabel("Assaults to AP:", SwingConstants.TRAILING));
        baseTextField.setToolTipText("Number of units worth of stored components to trigger an AP attempt for assault units");
        baseTextField.setName("APAtMaxAssaultUnits");
		apSpringPanel.add(baseTextField);

        baseTextField = new JTextField(5);
        apSpringPanel.add(new JLabel("AP Failure Rate:", SwingConstants.TRAILING));
        baseTextField.setToolTipText("% of autoproduction attempts which fail and destroy components");
        baseTextField.setName("AutoProductionFailureRate");
        apSpringPanel.add(baseTextField);
        */

        //factory misc spring
        baseTextField = new JTextField(5);
        prodMiscPanel.add(new JLabel(MESSAGES.getString("maxLightUnits"), SwingConstants.TRAILING));
        baseTextField.setToolTipText(MESSAGES.getString("maxNumOfLightUnitsOf.toolTip"));
        baseTextField.setName("MaxLightUnits");
        prodMiscPanel.add(baseTextField);

        baseTextField = new JTextField(5);
        prodMiscPanel.add(new JLabel(MESSAGES.getString("maxOtherUnits"), SwingConstants.TRAILING));
        baseTextField.setToolTipText(MESSAGES.getString("maxNumOfNonLightUnits.toolTip"));
        baseTextField.setName("MaxOtherUnits");
        prodMiscPanel.add(baseTextField);

        baseTextField = new JTextField(5);
        prodMiscPanel.add(new JLabel(MESSAGES.getString("compGainEvery"), SwingConstants.TRAILING));
        baseTextField.setToolTipText(MESSAGES.getString("numberOfTicksWhichShouldPass.toolTip"));
        baseTextField.setName("ShowComponentGainEvery");
        prodMiscPanel.add(baseTextField);

        baseTextField = new JTextField(5);
        prodMiscPanel.add(new JLabel(MESSAGES.getString("disputedPlanetColor"), SwingConstants.TRAILING));
        baseTextField.setToolTipText(
              MESSAGES.getString("hexColorAPlanetWillShow.toolTip"));
        baseTextField.setName("DisputedPlanetColor");
        prodMiscPanel.add(baseTextField);

        baseTextField = new JTextField(5);
        prodMiscPanel.add(new JLabel(MESSAGES.getString("minPlanetOwnership"), SwingConstants.TRAILING));
        baseTextField.setToolTipText(MESSAGES.getString("theLeastAmountOfLandA.toolTip"));
        baseTextField.setName("MinPlanetOwnerShip");
        prodMiscPanel.add(baseTextField);

        baseTextField = new JTextField(5);
        prodMiscPanel.add(new JLabel(MESSAGES.getString("autoFactoryRefresh"), SwingConstants.TRAILING));
        baseTextField.setName("FactoryRefreshPoints");
        prodMiscPanel.add(baseTextField);

        //Check Box Spring
        baseCheckBox = new JCheckBox();
        prodCBoxSpring.add(new JLabel(MESSAGES.getString("produceWOFactory"), SwingConstants.TRAILING));
        baseCheckBox.setToolTipText(
              MESSAGES.getString("ifCheckedComponentsWillBeProduced.toolTip"));
        baseCheckBox.setName("ProduceComponentsWithNoFactory");
        prodCBoxSpring.add(baseCheckBox);

        baseCheckBox = new JCheckBox();
        prodCBoxSpring.add(new JLabel(MESSAGES.getString("outputMultipliers"), SwingConstants.TRAILING));
        baseCheckBox.setToolTipText(MESSAGES.getString("ifCheckedPersonalProductionMultipliersWill.toolTip"));
        baseCheckBox.setName("ShowOutputMultiplierOnTick");
        prodCBoxSpring.add(baseCheckBox);
        addBoxesWithoutFactory(prodCBoxSpring);


        //lay out the springs
        SpringLayoutHelper.setupSpringGrid(refreshSpringPanel, 4, 2);
        SpringLayoutHelper.setupSpringGrid(salesSpringPanel, 4, 2);
        SpringLayoutHelper.setupSpringGrid(apSpringPanel, 5, 2);
        SpringLayoutHelper.setupSpringGrid(prodMiscPanel, 2);
        SpringLayoutHelper.setupSpringGrid(prodCBoxSpring, 4);

        //finalize the layout
        JPanel prodGrid = new JPanel(new GridLayout(3, 2));
        prodGrid.add(refreshSpringPanel);
        prodGrid.add(salesSpringPanel);
        prodGrid.add(apSpringPanel);
        prodGrid.add(prodMiscPanel);
        prodGrid.add(prodCBoxSpring);

        productionPanel.add(prodGrid);

        /*
         * AutoProduction Panel
         */

        autoProdPanel.setLayout(new VerticalLayout());

        // Choose Classic or New
        ButtonGroup autoProdType = new ButtonGroup();
        JRadioButton apTypeClassic = new JRadioButton(MESSAGES.getString("useClassicAutoproduction"));
        apTypeClassic.setToolTipText(MESSAGES.getString("autoproductionIsControlledOnlyByWeight.toolTip"));
        apTypeClassic.setName("UseAutoProdClassic");
        autoProdType.add(apTypeClassic);

        JRadioButton apTypeNew = new JRadioButton(MESSAGES.getString("useNewAutoproduction"));
        apTypeNew.setToolTipText(MESSAGES.getString("autoproductionDoneByTypeAndWeight.toolTip"));
        apTypeNew.setName("UseAutoProdNew");
        autoProdType.add(apTypeNew);

        JPanel selectionPanel = new JPanel();
        selectionPanel.setBorder(BorderFactory.createEtchedBorder(EtchedBorder.RAISED));
        selectionPanel.add(apTypeClassic);
        selectionPanel.add(apTypeNew);

        if (Boolean.parseBoolean(client.getServerConfigs("UseAutoProdNew"))) {
            apTypeClassic.setSelected(false);
            apTypeNew.setSelected(true);
        } else {
            apTypeNew.setSelected(false);
            apTypeClassic.setSelected(true);
        }

        //selectionPanel.setPreferredSize(new Dimension(selectionPanel.getMinimumSize()));
        JPanel apTopPanel = new JPanel();
        apTopPanel.add(selectionPanel);

        // Classic Menu
        JPanel apClassicPanel = new JPanel();
        apClassicPanel.setBorder(BorderFactory.createEtchedBorder(EtchedBorder.RAISED));
        apClassicPanel.setLayout(new BoxLayout(apClassicPanel, BoxLayout.Y_AXIS));
        JLabel l = new JLabel(MESSAGES.getString("classicAp"));
        apClassicPanel.add(l);
        JPanel apClassicBoxPanel = new JPanel();
        //apClassicBoxPanel.setLayout(new BoxLayout(apClassicBoxPanel, BoxLayout.X_AXIS));

        baseTextField = new JTextField(5);
        apClassicBoxPanel.add(new JLabel(MESSAGES.getString("lightsToAp"), SwingConstants.TRAILING));
        baseTextField.setToolTipText(
              MESSAGES.getString("numberOfUnitsWorthOfStored.toolTip"));
        baseTextField.setName("APAtMaxLightUnits");
        apClassicBoxPanel.add(baseTextField);

        baseTextField = new JTextField(5);
        apClassicBoxPanel.add(new JLabel(MESSAGES.getString("mediumsToAp"), SwingConstants.TRAILING));
        baseTextField.setToolTipText(
              MESSAGES.getString("numberOfUnitsWorthOfStored.toolTip2"));
        baseTextField.setName("APAtMaxMediumUnits");
        apClassicBoxPanel.add(baseTextField);

        baseTextField = new JTextField(5);
        apClassicBoxPanel.add(new JLabel(MESSAGES.getString("heaviesToAp"), SwingConstants.TRAILING));
        baseTextField.setToolTipText(
              MESSAGES.getString("numberOfUnitsWorthOfStored.toolTip3"));
        baseTextField.setName("APAtMaxHeavyUnits");
        apClassicBoxPanel.add(baseTextField);

        baseTextField = new JTextField(5);
        apClassicBoxPanel.add(new JLabel(MESSAGES.getString("assaultsToAp"), SwingConstants.TRAILING));
        baseTextField.setToolTipText(
              MESSAGES.getString("numberOfUnitsWorthOfStored.toolTip4"));
        baseTextField.setName("APAtMaxAssaultUnits");
        apClassicBoxPanel.add(baseTextField);

        apClassicPanel.add(apClassicBoxPanel);

        JPanel failureRatePanel = new JPanel();

        baseTextField = new JTextField(5);
        failureRatePanel.add(new JLabel(MESSAGES.getString("apFailureRate"), SwingConstants.TRAILING));
        baseTextField.setToolTipText(MESSAGES.getString("ofAutoproductionAttemptsWhichFailAnd.toolTip"));
        baseTextField.setName("AutoProductionFailureRate");
        failureRatePanel.add(baseTextField);
        apClassicPanel.add(failureRatePanel);

        JPanel apMiddlePanel = new JPanel();
        apMiddlePanel.add(apClassicPanel);

        // New AP
        JPanel apNewPanel = new JPanel();
        apNewPanel.setLayout(new VerticalLayout());
        apNewPanel.setBorder(BorderFactory.createEtchedBorder(EtchedBorder.RAISED));
        apNewPanel.add(new JLabel(MESSAGES.getString("newAutoproductionModel")));

        JPanel apNewBoxPanel = new JPanel();
        apNewBoxPanel.setBorder(BorderFactory.createEmptyBorder(0, 5, 0, 5));
        apNewBoxPanel.setLayout(new GridLayout(0, 9));
        apNewBoxPanel.add(new JLabel(" "));
        apNewBoxPanel.add(new JLabel(MESSAGES.getString("light")));
        apNewBoxPanel.add(new JLabel(" "));
        apNewBoxPanel.add(new JLabel(MESSAGES.getString("medium")));
        apNewBoxPanel.add(new JLabel(" "));
        apNewBoxPanel.add(new JLabel(MESSAGES.getString("heavy")));
        apNewBoxPanel.add(new JLabel(" "));
        apNewBoxPanel.add(new JLabel(MESSAGES.getString("assault")));
        apNewBoxPanel.add(new JLabel(" "));
        apNewBoxPanel.add(new JLabel(" "));
        apNewBoxPanel.add(new JLabel(MESSAGES.getString("units")));
        apNewBoxPanel.add(new JLabel(MESSAGES.getString("failure")));
        apNewBoxPanel.add(new JLabel(MESSAGES.getString("units")));
        apNewBoxPanel.add(new JLabel(MESSAGES.getString("failure")));
        apNewBoxPanel.add(new JLabel(MESSAGES.getString("units")));
        apNewBoxPanel.add(new JLabel(MESSAGES.getString("failure")));
        apNewBoxPanel.add(new JLabel(MESSAGES.getString("units")));
        apNewBoxPanel.add(new JLabel(MESSAGES.getString("failure")));

        for (int i = 0; i < Unit.MAX_BUILD; i++) {
            for (int j = 0; j <= Unit.ASSAULT; j++) {
                if (j == 0) {
                    apNewBoxPanel.add(new JLabel(Unit.getTypeClassDesc(i)));
                }
                baseTextField = new JTextField();
                baseTextField.setName("APAtMax" + Unit.getWeightClassDesc(j) + Unit.getTypeClassDesc(i));
                baseTextField.setToolTipText("Number of units worth of stored components to trigger an AP attempt for " +
                                                   Unit.getWeightClassDesc(j) +
                                                   " " +
                                                   Unit.getTypeClassDesc(i));
                apNewBoxPanel.add(baseTextField);

                baseTextField = new JTextField();
                baseTextField.setName("APFailureRate" + Unit.getWeightClassDesc(j) + Unit.getTypeClassDesc(i));
                baseTextField.setToolTipText("Percent failure rate for " +
                                                   Unit.getWeightClassDesc(j) +
                                                   " " +
                                                   Unit.getTypeClassDesc(i));
                apNewBoxPanel.add(baseTextField);
            }
        }

        apNewPanel.add(apNewBoxPanel);

        JPanel apBottomPanel = new JPanel();
        apBottomPanel.add(apNewPanel);

        autoProdPanel.add(apTopPanel);
        autoProdPanel.add(apMiddlePanel);
        autoProdPanel.add(apBottomPanel);



        /*
         * REWARD MENU CONSTRUCTION
         */
        JPanel rewardBox = new JPanel();
        rewardBox.setLayout(new BoxLayout(rewardBox, BoxLayout.Y_AXIS));
        JPanel rewardCBoxGrid = new JPanel(new SpringLayout());
        JPanel rewardGrid = new JPanel(new GridLayout(1, 2));
        JPanel rewardSpring1 = new JPanel(new SpringLayout());
        JPanel rewardSpring2 = new JPanel(new SpringLayout());

        JLabel rewardAllowHeader = new JLabel(MESSAGES.getString("allowRewardsToBeUsedFor"));
        rewardAllowHeader.setAlignmentX(Component.CENTER_ALIGNMENT);

        baseCheckBox = new JCheckBox(MESSAGES.getString("display"));

        baseCheckBox.setToolTipText(MESSAGES.getString("ifCheckedRewardLevelsAreShown.toolTip"));
        baseCheckBox.setName("ShowReward");
        rewardCBoxGrid.add(baseCheckBox);

        baseCheckBox = new JCheckBox(client.moneyOrFluMessage(false, true, -1));

        baseCheckBox.setToolTipText(MESSAGES.getString("checkToAllowPlayersToExchange.toolTip"));
        baseCheckBox.setName("AllowInfluenceForRewards");
        rewardCBoxGrid.add(baseCheckBox);

        // @Author Salient (mwosux@gmail.com) , Add RP for CBills
        baseCheckBox = new JCheckBox(client.moneyOrFluMessage(true, true, -1));

        baseCheckBox.setToolTipText(MESSAGES.getString("checkToAllowPlayersToExchange.toolTip2"));
        baseCheckBox.setName("AllowCBillsForRewards");
        rewardCBoxGrid.add(baseCheckBox);

        baseCheckBox = new JCheckBox(MESSAGES.getString("techs"));

        baseCheckBox.setToolTipText(MESSAGES.getString("checkToAllowPlayersToExchange.toolTip3"));
        baseCheckBox.setName("AllowTechsForRewards");
        rewardCBoxGrid.add(baseCheckBox);

        baseCheckBox = new JCheckBox(MESSAGES.getString("units"));

        baseCheckBox.setToolTipText(MESSAGES.getString("checkToAllowPlayersToExchange.toolTip4"));
        baseCheckBox.setName("AllowUnitsForRewards");
        rewardCBoxGrid.add(baseCheckBox);

        baseCheckBox = new JCheckBox(MESSAGES.getString("rares"));

        baseCheckBox.setToolTipText(MESSAGES.getString("checkToAllowPlayersToGet.toolTip"));
        baseCheckBox.setName("AllowRareUnitsForRewards");
        rewardCBoxGrid.add(baseCheckBox);

        baseCheckBox = new JCheckBox(MESSAGES.getString("repods"));

        baseCheckBox.setToolTipText(
              MESSAGES.getString("checkToAllowPlayersToRepod.toolTip"));
        baseCheckBox.setName("GlobalRepodAllowed");
        rewardCBoxGrid.add(baseCheckBox);

        baseCheckBox = new JCheckBox(MESSAGES.getString("refresh"));

        baseCheckBox.setToolTipText(MESSAGES.getString("checkToAllowPlayersToRefresh.toolTip"));
        baseCheckBox.setName("AllowFactoryRefreshForRewards");
        rewardCBoxGrid.add(baseCheckBox);

        baseCheckBox = new JCheckBox(MESSAGES.getString("repairs"));

        baseCheckBox.setToolTipText(MESSAGES.getString("checkToAllowPlayersToRepair.toolTip"));
        baseCheckBox.setName("AllowRepairsForRewards");
        rewardCBoxGrid.add(baseCheckBox);

        baseCheckBox = new JCheckBox(MESSAGES.getString("critRepairs"));
        baseCheckBox.setToolTipText(MESSAGES.getString("checkToAllowPlayersToIndividual.toolTip"));
        baseCheckBox.setName("AllowCritRepairsForRewards");
        rewardCBoxGrid.add(baseCheckBox);

        SpringLayoutHelper.setupSpringGrid(rewardCBoxGrid, 4);

        //set up spring1
        baseTextField = new JTextField(5);
        rewardSpring1.add(new JLabel(MESSAGES.getString("maxRewardPoints"), SwingConstants.TRAILING));
        baseTextField.setToolTipText(MESSAGES.getString("rpCap.toolTip"));
        baseTextField.setName("XPRewardCap");
        rewardSpring1.add(baseTextField);

        baseTextField = new JTextField(5);
        rewardSpring1.add(new JLabel(MESSAGES.getString("xpRollover"), SwingConstants.TRAILING));
        baseTextField.setToolTipText(MESSAGES.getString("amountOfXpThatWillTrigger.toolTip2"));
        baseTextField.setName("XPRollOverCap");
        rewardSpring1.add(baseTextField);

        baseTextField = new JTextField(5);
        rewardSpring1.add(new JLabel("Techs per " + client.getServerConfigs("RPShortName"), SwingConstants.TRAILING));
        baseTextField.setToolTipText(MESSAGES.getString("numberOfTechsHiredWith1.toolTip"));
        baseTextField.setName("TechsForARewardPoint");
        rewardSpring1.add(baseTextField);

        baseTextField = new JTextField(5);
        rewardSpring1.add(new JLabel(MESSAGES.getString("rareMultiplier"), SwingConstants.TRAILING));
        baseTextField.setToolTipText(MESSAGES.getString("raresUnitsCostNormalRpRare.toolTip"));
        baseTextField.setName("RewardPointMultiplierForRare");
        rewardSpring1.add(baseTextField);

        if (Boolean.parseBoolean(client.getServerConfigs("UseAdvanceRepair"))) {
            baseTextField = new JTextField(5);
            rewardSpring1.add(new JLabel(MESSAGES.getString("rpToBuyGreenTech"), SwingConstants.TRAILING));
            baseTextField.setToolTipText(MESSAGES.getString("rpToBuy1GreenTech.toolTip"));
            baseTextField.setName("RewardPointsForGreen");
            rewardSpring1.add(baseTextField);

            baseTextField = new JTextField(5);
            rewardSpring1.add(new JLabel(MESSAGES.getString("rpToBuyVetTech"), SwingConstants.TRAILING));
            baseTextField.setToolTipText(MESSAGES.getString("rpToBuy1VetTech.toolTip"));
            baseTextField.setName("RewardPointsForVet");
            rewardSpring1.add(baseTextField);

            baseTextField = new JTextField(5);
            rewardSpring1.add(new JLabel(MESSAGES.getString("rpToRepairACrit"), SwingConstants.TRAILING));
            baseTextField.setToolTipText(MESSAGES.getString("rpToRepair1CritNote.toolTip"));
            baseTextField.setName("RewardPointsForCritRepair");
            rewardSpring1.add(baseTextField);

        }

        baseTextField = new JTextField(5);
        rewardSpring1.add(new JLabel(MESSAGES.getString("repodCost"), SwingConstants.TRAILING));
        baseTextField.setToolTipText(MESSAGES.getString("howMuchShouldTheRepodCost.toolTip"));
        baseTextField.setName("GlobalRepodWithRPCost");
        rewardSpring1.add(baseTextField);

        baseTextField = new JTextField(7);
        rewardSpring1.add(new JLabel(MESSAGES.getString("rewardsRepodFolder"), SwingConstants.TRAILING));
        baseTextField.setToolTipText(MESSAGES.getString("folderToPullRepodDataFrom.toolTip"));
        baseTextField.setName("RewardsRepodFolder");
        rewardSpring1.add(baseTextField);


        //set up spring2
        baseTextField = new JTextField(5);
        rewardSpring2.add(new JLabel(client.moneyOrFluMessage(false, true, -1) +
                                           " per " +
                                           client.getServerConfigs("RPShortName"), SwingConstants.TRAILING));
        baseTextField.setToolTipText(MESSAGES.getString("amountOfFluGivenInExhcange.toolTip"));
        baseTextField.setName("InfluenceForARewardPoint");
        rewardSpring2.add(baseTextField);

        baseTextField = new JTextField(5);
        rewardSpring2.add(new JLabel(MESSAGES.getString("rpToRefresh"), SwingConstants.TRAILING));
        baseTextField.setToolTipText(MESSAGES.getString("rpToRefreshAFactionsFactory.toolTip"));
        baseTextField.setName("RewardPointToRefreshFactory");
        rewardSpring2.add(baseTextField);

        // @Author Salient (mwosux@gmail.com) , Add RP for CBills
        baseTextField = new JTextField(5);
        rewardSpring2.add(new JLabel(client.moneyOrFluMessage(true, true, -1) +
                                           " per " +
                                           client.getServerConfigs("RPShortName"), SwingConstants.TRAILING));
        baseTextField.setToolTipText(MESSAGES.getString("amountOfCbillsGivenInExhcange.toolTip"));
        baseTextField.setName("CBillsForARewardPoint");
        rewardSpring2.add(baseTextField);


        if (Boolean.parseBoolean(client.getServerConfigs("UseAdvanceRepair"))) {
            baseTextField = new JTextField(5);
            rewardSpring2.add(new JLabel(MESSAGES.getString("rpToBuyRegTech"), SwingConstants.TRAILING));
            baseTextField.setToolTipText(MESSAGES.getString("rpToBuy1RegTech.toolTip"));
            baseTextField.setName("RewardPointsForReg");
            rewardSpring2.add(baseTextField);

            baseTextField = new JTextField(5);
            rewardSpring2.add(new JLabel(MESSAGES.getString("rpToBuyEliteTech"), SwingConstants.TRAILING));
            baseTextField.setToolTipText(MESSAGES.getString("rpToBuy1EliteTech.toolTip"));
            baseTextField.setName("RewardPointsForElite");
            rewardSpring2.add(baseTextField);

            baseTextField = new JTextField(5);
            rewardSpring2.add(new JLabel(MESSAGES.getString("rpToRepairAUnit"), SwingConstants.TRAILING));
            baseTextField.setToolTipText(MESSAGES.getString("rpToRepair1Unit.toolTip"));
            baseTextField.setName("RewardPointsForRepair");
            rewardSpring2.add(baseTextField);

        }

        baseTextField = new JTextField(5);
        rewardSpring2.add(new JLabel(MESSAGES.getString("nonhouseMultiplier"), SwingConstants.TRAILING));
        baseTextField.setToolTipText(MESSAGES.getString("howMuchShouldTheUnitCost.toolTip"));
        baseTextField.setName("RewardPointNonHouseMultiplier");
        rewardSpring2.add(baseTextField);

        baseTextField = new JTextField(5);
        rewardSpring2.add(new JLabel(MESSAGES.getString("rewardsRareBuildTable"), SwingConstants.TRAILING));
        baseTextField.setToolTipText(MESSAGES.getString("buildTableThatWillBeUsed.toolTip"));
        baseTextField.setName("RewardsRareBuildTable");
        rewardSpring2.add(baseTextField);

        SpringLayoutHelper.setupSpringGrid(rewardSpring1, 2);
        SpringLayoutHelper.setupSpringGrid(rewardSpring2, 2);

        //finalize the layout
        rewardGrid.add(rewardSpring1);
        rewardGrid.add(rewardSpring2);
        rewardBox.add(rewardAllowHeader);
        rewardBox.add(rewardCBoxGrid);
        rewardBox.add(rewardGrid);
        rewardPanel.add(rewardBox);

        /* @salient
         * FREEBUILD PANEL CONSTRUCTION
         */
        JPanel freeBuildBoxPanel = new JPanel();
        JPanel freeBuildFlowPanel = new JPanel();
        JPanel freeBuildSpring1 = new JPanel(new SpringLayout());// 7 items
        //JPanel miniCampaign = new JPanel();
        JPanel fbdPanel3 = new JPanel();
        JPanel fbdPanel3a = new JPanel();
        JPanel fbdPanel3b = new JPanel();


        freeBuildBoxPanel.setLayout(new BoxLayout(freeBuildBoxPanel, BoxLayout.Y_AXIS));
        freeBuildBoxPanel.add(freeBuildFlowPanel);
        freeBuildFlowPanel.setLayout(new VerticalLayout(5, VerticalLayout.CENTER, VerticalLayout.TOP));
        freeBuildFlowPanel.add(freeBuildSpring1);
        freeBuildFlowPanel.add(fbdPanel3);
        //freeBuildBoxPanel.add(miniCampaign);

        baseTextField = new JTextField(5);
        freeBuildSpring1.add(new JLabel(MESSAGES.getString("buildLimit"), SwingConstants.TRAILING));
        baseTextField.setToolTipText(
              MESSAGES.getString("howManyUnitsArePlayersAllowed.toolTip"));
        baseTextField.setName("FreeBuild_Limit");
        freeBuildSpring1.add(baseTextField);

        SpringLayoutHelper.setupSpringGrid(freeBuildSpring1, 2);

        fbdPanel3.setBorder(BorderFactory.createTitledBorder(MESSAGES.getString("miscOptions.title")));
        fbdPanel3.setLayout(new VerticalLayout(5, VerticalLayout.CENTER, VerticalLayout.TOP));

        baseCheckBox = new JCheckBox(MESSAGES.getString("enforceTokenUsageBeforeGoingActive"));
        baseCheckBox.setToolTipText(
              MESSAGES.getString("setThisIfYouWantTo.toolTip"));
        baseCheckBox.setName("FreeBuild_LimitGoActive");
        fbdPanel3a.add(baseCheckBox);

        baseCheckBox = new JCheckBox(MESSAGES.getString("allowDupes"));
        baseCheckBox.setToolTipText(MESSAGES.getString("canOnlyCreate1OfEach.toolTip"));
        baseCheckBox.setName("FreeBuild_AllowDuplicates");
        fbdPanel3a.add(baseCheckBox);

        baseCheckBox = new JCheckBox(MESSAGES.getString("useDupeLimits"));
        baseCheckBox.setToolTipText(MESSAGES.getString("setHowManyDupesAreAllowed.toolTip"));
        baseCheckBox.setName("FreeBuild_DupeLimits");
        fbdPanel3a.add(baseCheckBox);

        fbdPanel3b.add(new JLabel(MESSAGES.getString("dupeLimits"), SwingConstants.TRAILING));

        baseTextField = new JTextField(5);
        fbdPanel3b.add(new JLabel(MESSAGES.getString("meks"), SwingConstants.TRAILING));
        baseTextField.setToolTipText(
              MESSAGES.getString("1ForNoLimitNumberOf.toolTip"));
        baseTextField.setName("FreeBuild_NumOfDuplicateMeks");
        fbdPanel3b.add(baseTextField);

        baseTextField = new JTextField(5);
        fbdPanel3b.add(new JLabel(MESSAGES.getString("vees"), SwingConstants.TRAILING));
        baseTextField.setToolTipText(
              MESSAGES.getString("1ForNoLimitNumberOf.toolTip2"));
        baseTextField.setName("FreeBuild_NumOfDuplicateVees");
        fbdPanel3b.add(baseTextField);

        baseTextField = new JTextField(5);
        fbdPanel3b.add(new JLabel(MESSAGES.getString("inf"), SwingConstants.TRAILING));
        baseTextField.setToolTipText(
              MESSAGES.getString("1ForNoLimitNumberOf.toolTip3"));
        baseTextField.setName("FreeBuild_NumOfDuplicateInf");
        fbdPanel3b.add(baseTextField);

        baseTextField = new JTextField(5);
        fbdPanel3b.add(new JLabel(MESSAGES.getString("ba"), SwingConstants.TRAILING));
        baseTextField.setToolTipText(
              MESSAGES.getString("1ForNoLimitNumberOf.toolTip4"));
        baseTextField.setName("FreeBuild_NumOfDuplicateBA");
        fbdPanel3b.add(baseTextField);

        baseTextField = new JTextField(5);
        fbdPanel3b.add(new JLabel(MESSAGES.getString("aero"), SwingConstants.TRAILING));
        baseTextField.setToolTipText(
              MESSAGES.getString("1ForNoLimitNumberOf.toolTip5"));
        baseTextField.setName("FreeBuild_NumOfDuplicateAero");
        fbdPanel3b.add(baseTextField);

        fbdPanel3.add(fbdPanel3a);
        fbdPanel3.add(fbdPanel3b);
        freeBuildPanel.add(freeBuildBoxPanel);


        //END FREE BUILD PANEL

        // unitLimitsPanel construction
        JPanel uLimitsPanel = new JPanel();
        JPanel ulTopPanel = new JPanel();
        JPanel ulBottomPanel = new JPanel();

        ulTopPanel.add(new JLabel(MESSAGES.getString("hangarLimits")));

        ulBottomPanel.setLayout(new GridLayout(7, 5));
        ulBottomPanel.add(new JLabel(" "));
        ulBottomPanel.add(new JLabel(MESSAGES.getString("light")));
        ulBottomPanel.add(new JLabel(MESSAGES.getString("medium")));
        ulBottomPanel.add(new JLabel(MESSAGES.getString("heavy")));
        ulBottomPanel.add(new JLabel(MESSAGES.getString("assault")));

        for (int type = Unit.MEK; type < Unit.MAX_BUILD; type++) {
            ulBottomPanel.add(new JLabel(Unit.getTypeClassDesc(type)));
            for (int weight = Unit.LIGHT; weight <= Unit.ASSAULT; weight++) {
                baseTextField = new JTextField(5);
                baseTextField.setName("MaxHangar" + Unit.getWeightClassDesc(weight) + Unit.getTypeClassDesc(type));
                baseTextField.setToolTipText("Limit hangar to this many " +
                                                   Unit.getWeightClassDesc(weight) +
                                                   " " +
                                                   Unit.getTypeClassDesc(type) +
                                                   ((Unit.getTypeClassDesc(type).equals("Infantry")) ? "" : "s") +
                                                   ".  -1 to disable limit");
                ulBottomPanel.add(baseTextField);
            }
        }
        ulTopPanel.setBorder(BorderFactory.createEmptyBorder(0, 5, 0, 5));
        ulBottomPanel.setBorder(BorderFactory.createEmptyBorder(0, 5, 0, 5));

        uLimitsPanel.setBorder(BorderFactory.createEtchedBorder());
        uLimitsPanel.setLayout(new VerticalLayout());
        uLimitsPanel.add(ulTopPanel);
        uLimitsPanel.add(ulBottomPanel);

        JPanel ulActionsPanel = new JPanel();
        JPanel ulAPTop = new JPanel();
        JPanel ulAPBottom = new JPanel();
        ulAPTop.setBorder(BorderFactory.createEmptyBorder(0, 5, 0, 5));
        ulAPBottom.setBorder(BorderFactory.createEmptyBorder(0, 5, 0, 5));

        baseCheckBox = new JCheckBox(MESSAGES.getString("disableActivation"));
        baseCheckBox.setName("DisableActivationIfOverHangarLimits");
        baseCheckBox.setToolTipText(MESSAGES.getString("playersOverTheLimitsCannotGo.toolTip"));
        ulAPTop.add(baseCheckBox);
        baseCheckBox = new JCheckBox(MESSAGES.getString("disableAfr"));
        baseCheckBox.setName("DisableAFRIfOverHangarLimits");
        baseCheckBox.setToolTipText(MESSAGES.getString("playersOverTheLimitsCannotInitiate.toolTip"));
        ulAPTop.add(baseCheckBox);

        baseCheckBox = new JCheckBox(MESSAGES.getString("useSlidingHangarLimits"));
        baseCheckBox.setName("UseSlidingHangarLimits");
        baseCheckBox.setToolTipText(
              MESSAGES.getString("checkingThisBoxEnablesModifiedLimits.toolTip"));
        ulAPBottom.add(baseCheckBox);

        ulAPBottom.add(new JLabel(MESSAGES.getString("multiplier")));
        baseTextField = new JTextField(5);
        baseTextField.setName("SlidingHangarLimitModifier");
        baseTextField.setToolTipText(MESSAGES.getString("multiplierForSlidingHangarLimits.toolTip"));
        ulAPBottom.add(baseTextField);

        baseCheckBox = new JCheckBox(MESSAGES.getString("applyToPurchase"));
        baseCheckBox.setName("SlidingHangarLimitsAffectPurchase");
        baseCheckBox.setToolTipText(MESSAGES.getString("theOverLimitPenaltyWillBe.toolTip"));
        ulAPBottom.add(baseCheckBox);

        baseCheckBox = new JCheckBox(MESSAGES.getString("applyToPayout"));
        baseCheckBox.setName("SlidingHangarLimitsAffectPayout");
        baseCheckBox.setToolTipText(MESSAGES.getString("theOverLimitPenaltyWillBe.toolTip2"));
        ulAPBottom.add(baseCheckBox);

        ulActionsPanel.setLayout(new VerticalLayout());
        ulActionsPanel.add(ulAPTop);
        ulActionsPanel.add(ulAPBottom);
        ulActionsPanel.setBorder(BorderFactory.createEtchedBorder());

        JPanel limitsPanel = new JPanel();
        limitsPanel.setLayout(new VerticalLayout());
        limitsPanel.add(uLimitsPanel);
        limitsPanel.add(ulActionsPanel);

        JPanel bmLimitsPanel = new JPanel();
        bmLimitsPanel.setLayout(new GridLayout(7, 5));
        bmLimitsPanel.add(new JLabel(" "));
        bmLimitsPanel.add(new JLabel(MESSAGES.getString("light")));
        bmLimitsPanel.add(new JLabel(MESSAGES.getString("medium")));
        bmLimitsPanel.add(new JLabel(MESSAGES.getString("heavy")));
        bmLimitsPanel.add(new JLabel(MESSAGES.getString("assault")));

        bmLimitsPanel.add(new JLabel(MESSAGES.getString("meks2")));

        baseCheckBox = new JCheckBox();
        baseCheckBox.setName("CanBuyBMLightMeks");
        baseCheckBox.setToolTipText(MESSAGES.getString("playersCanBuyLightMeksFrom.toolTip"));
        bmLimitsPanel.add(baseCheckBox);

        baseCheckBox = new JCheckBox();
        baseCheckBox.setName("CanBuyBMMediumMeks");
        baseCheckBox.setToolTipText(MESSAGES.getString("playersCanBuyMediumMeksFrom.toolTip"));
        bmLimitsPanel.add(baseCheckBox);

        baseCheckBox = new JCheckBox();
        baseCheckBox.setName("CanBuyBMHeavyMeks");
        baseCheckBox.setToolTipText(MESSAGES.getString("playersCanBuyHeavyMeksFrom.toolTip"));
        bmLimitsPanel.add(baseCheckBox);

        baseCheckBox = new JCheckBox();
        baseCheckBox.setName("CanBuyBMAssaultMeks");
        baseCheckBox.setToolTipText(MESSAGES.getString("playersCanBuyAssaultMeksFrom.toolTip"));
        bmLimitsPanel.add(baseCheckBox);

        bmLimitsPanel.add(new JLabel(MESSAGES.getString("vehicles")));

        baseCheckBox = new JCheckBox();
        baseCheckBox.setName("CanBuyBMLightVehicles");
        baseCheckBox.setToolTipText(MESSAGES.getString("playersCanBuyLightVehiclesFrom.toolTip"));
        bmLimitsPanel.add(baseCheckBox);

        baseCheckBox = new JCheckBox();
        baseCheckBox.setName("CanBuyBMMediumVehicles");
        baseCheckBox.setToolTipText(MESSAGES.getString("playersCanBuyMediumVehiclesFrom.toolTip"));
        bmLimitsPanel.add(baseCheckBox);

        baseCheckBox = new JCheckBox();
        baseCheckBox.setName("CanBuyBMHeavyVehicles");
        baseCheckBox.setToolTipText(MESSAGES.getString("playersCanBuyHeavyVehiclesFrom.toolTip"));
        bmLimitsPanel.add(baseCheckBox);

        baseCheckBox = new JCheckBox();
        baseCheckBox.setName("CanBuyBMAssaultVehicles");
        baseCheckBox.setToolTipText(MESSAGES.getString("playersCanBuyAssaultVehiclesFrom.toolTip"));
        bmLimitsPanel.add(baseCheckBox);

        bmLimitsPanel.add(new JLabel(MESSAGES.getString("infantry")));

        baseCheckBox = new JCheckBox();
        baseCheckBox.setName("CanBuyBMLightInfantry");
        baseCheckBox.setToolTipText(MESSAGES.getString("playersCanBuyLightInfantryFrom.toolTip"));
        bmLimitsPanel.add(baseCheckBox);

        baseCheckBox = new JCheckBox();
        baseCheckBox.setName("CanBuyBMMediumInfantry");
        baseCheckBox.setToolTipText(MESSAGES.getString("playersCanBuyMediumInfantryFrom.toolTip"));
        bmLimitsPanel.add(baseCheckBox);

        baseCheckBox = new JCheckBox();
        baseCheckBox.setName("CanBuyBMHeavyInfantry");
        baseCheckBox.setToolTipText(MESSAGES.getString("playersCanBuyHeavyInfantryFrom.toolTip"));
        bmLimitsPanel.add(baseCheckBox);

        baseCheckBox = new JCheckBox();
        baseCheckBox.setName("CanBuyBMAssaultInfantry");
        baseCheckBox.setToolTipText(MESSAGES.getString("playersCanBuyAssaultInfantryFrom.toolTip"));
        bmLimitsPanel.add(baseCheckBox);

        bmLimitsPanel.add(new JLabel(MESSAGES.getString("battlearmor")));

        baseCheckBox = new JCheckBox();
        baseCheckBox.setName("CanBuyBMLightBA");
        baseCheckBox.setToolTipText(MESSAGES.getString("playersCanBuyLightBaFrom.toolTip"));
        bmLimitsPanel.add(baseCheckBox);

        baseCheckBox = new JCheckBox();
        baseCheckBox.setName("CanBuyBMMediumBA");
        baseCheckBox.setToolTipText(MESSAGES.getString("playersCanBuyMediumBaFrom.toolTip"));
        bmLimitsPanel.add(baseCheckBox);

        baseCheckBox = new JCheckBox();
        baseCheckBox.setName("CanBuyBMHeavyBA");
        baseCheckBox.setToolTipText(MESSAGES.getString("playersCanBuyHeavyBaFrom.toolTip"));
        bmLimitsPanel.add(baseCheckBox);

        baseCheckBox = new JCheckBox();
        baseCheckBox.setName("CanBuyBMAssaultBA");
        baseCheckBox.setToolTipText(MESSAGES.getString("playersCanBuyAssaultBaFrom.toolTip"));
        bmLimitsPanel.add(baseCheckBox);

        bmLimitsPanel.add(new JLabel(MESSAGES.getString("protomeks")));

        baseCheckBox = new JCheckBox();
        baseCheckBox.setName("CanBuyBMLightProtomeks");
        baseCheckBox.setToolTipText(MESSAGES.getString("playersCanBuyLightProtomeksFrom.toolTip"));
        bmLimitsPanel.add(baseCheckBox);

        baseCheckBox = new JCheckBox();
        baseCheckBox.setName("CanBuyBMMediumProtomeks");
        baseCheckBox.setToolTipText(MESSAGES.getString("playersCanBuyMediumProtomeksFrom.toolTip"));
        bmLimitsPanel.add(baseCheckBox);

        baseCheckBox = new JCheckBox();
        baseCheckBox.setName("CanBuyBMHeavyProtomeks");
        baseCheckBox.setToolTipText(MESSAGES.getString("playersCanBuyHeavyProtomeksFrom.toolTip"));
        bmLimitsPanel.add(baseCheckBox);

        baseCheckBox = new JCheckBox();
        baseCheckBox.setName("CanBuyBMAssaultProtomeks");
        baseCheckBox.setToolTipText(MESSAGES.getString("playersCanBuyAssaultProtomeksFrom.toolTip"));
        bmLimitsPanel.add(baseCheckBox);

        bmLimitsPanel.add(new JLabel(MESSAGES.getString("aero2")));

        baseCheckBox = new JCheckBox();
        baseCheckBox.setName("CanBuyBMLightAero");
        baseCheckBox.setToolTipText(MESSAGES.getString("playersCanBuyLightAeroFrom.toolTip"));
        bmLimitsPanel.add(baseCheckBox);

        baseCheckBox = new JCheckBox();
        baseCheckBox.setName("CanBuyBMMediumAero");
        baseCheckBox.setToolTipText(MESSAGES.getString("playersCanBuyMediumAeroFrom.toolTip"));
        bmLimitsPanel.add(baseCheckBox);

        baseCheckBox = new JCheckBox();
        baseCheckBox.setName("CanBuyBMHeavyAero");
        baseCheckBox.setToolTipText(MESSAGES.getString("playersCanBuyHeavyAeroFrom.toolTip"));
        bmLimitsPanel.add(baseCheckBox);

        baseCheckBox = new JCheckBox();
        baseCheckBox.setName("CanBuyBMAssaultAero");
        baseCheckBox.setToolTipText(MESSAGES.getString("playersCanBuyAssaultAeroFrom.toolTip"));
        bmLimitsPanel.add(baseCheckBox);

        JPanel bmLimitsBox = new JPanel();
        bmLimitsBox.setLayout(new BoxLayout(bmLimitsBox, BoxLayout.Y_AXIS));
        bmLimitsBox.setBorder(BorderFactory.createEtchedBorder());
        bmLimitsPanel.setBorder(BorderFactory.createEmptyBorder(0, 5, 0, 5));
        JPanel titlePanel = new JPanel();
        titlePanel.add(new JLabel(MESSAGES.getString("blackMarketLimits")));
        bmLimitsBox.add(titlePanel);
        bmLimitsBox.add(bmLimitsPanel);

        unitLimitsPanel.setLayout(new VerticalLayout());
        unitLimitsPanel.setBorder(BorderFactory.createEmptyBorder(5, 0, 5, 0));
        unitLimitsPanel.add(limitsPanel);
        unitLimitsPanel.add(bmLimitsBox);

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

        ConfigPane.addTab(MESSAGES.getString("directSales"), null, directSellPanel, MESSAGES.getString("unitsTheLifebloodOfTheGame"));
        ConfigPane.addTab(MESSAGES.getString("faction"), null, factionPanel, MESSAGES.getString("houseStuff"));
        ConfigPane.addTab(MESSAGES.getString("factoryOptions"), null, productionPanel, MESSAGES.getString("factoryOptions"));
        ConfigPane.addTab(MESSAGES.getString("freeBuild"), null, freeBuildPanel, MESSAGES.getString("freeBuildOptions"));
        ConfigPane.addTab(MESSAGES.getString("influence"), null, influencePanel, MESSAGES.getString("influence"));
        ConfigPane.addTab(MESSAGES.getString("pilots"), null, pilotsPanel, MESSAGES.getString("pilotOptions"));
        ConfigPane.addTab(MESSAGES.getString("pilotSkillsMek"), null, mekPilotSkillsPanel, MESSAGES.getString("serverConfigurablePilotSkillsMek"));
        ConfigPane.addTab(MESSAGES.getString("pilotSkills"), null, pilotSkillsPanel, MESSAGES.getString("serverConfigurablePilotSkills"));
        ConfigPane.addTab(MESSAGES.getString("pilotAbilities"), null, new PilotSkillChancesPanel(client),
              MESSAGES.getString("pilotAbilities.toolTip"));
        ConfigPane.addTab(MESSAGES.getString("pilotSkillMods"), null, pilotSkillsModPanel, MESSAGES.getString("serverConfigurablePilotSkillsModifiers"));
        ConfigPane.addTab(MESSAGES.getString("repodding"), null, repodPanel, MESSAGES.getString("repod"));
        ConfigPane.addTab(MESSAGES.getString("rewards"), null, rewardPanel, MESSAGES.getString("rewardPoints"));
        ConfigPane.addTab(MESSAGES.getString("techs"), null, technicianPanel, MESSAGES.getString("techs"));
        ConfigPane.addTab(MESSAGES.getString("units"), null, unitPanel, MESSAGES.getString("careAndFeedingOfYourUnits"));
        ConfigPane.addTab(MESSAGES.getString("units2"), null, unit2Panel, MESSAGES.getString("moreCareAndFeedingOfYour"));
        ConfigPane.addTab(MESSAGES.getString("unitLimits"), null, unitLimitsPanel, MESSAGES.getString("limitsToUnitOwnershipBasedOn"));
        ConfigPane.addTab(MESSAGES.getString("autoproduction"), null, autoProdPanel, MESSAGES.getString("controlAutoproduction"));

        //Create the panel that will hold the entire UI
        JPanel mainConfigPanel = new JPanel();

        // Set the user's options
        Object[] options = { okayButton, cancelButton };

        // Create the pane containing the buttons
        pane = new JOptionPane(ConfigPane, JOptionPane.PLAIN_MESSAGE,
              JOptionPane.DEFAULT_OPTION, null, options, null);

        // Create the main dialog and set the default button
        dialog = pane.createDialog(mainConfigPanel, windowName);
        dialog.getRootPane().setDefaultButton(cancelButton);


        for (int pos = ConfigPane.getComponentCount() - 1; pos >= 0; pos--) {
            JPanel panel = (JPanel) ConfigPane.getComponent(pos);
            findAndPopulateTextAndCheckBoxes(panel);

        }


        //Show the dialog and get the user's input
        dialog.setLocationRelativeTo(client.getMainFrame());
        dialog.setModal(true);
        dialog.pack();
        dialog.setVisible(true);

        if (pane.getValue() == okayButton) {

            for (int pos = ConfigPane.getComponentCount() - 1; pos >= 0; pos--) {
                JPanel panel = (JPanel) ConfigPane.getComponent(pos);
                findAndSaveConfigs(panel);
            }
            client.sendChat(IClient.CAMPAIGN_PREFIX + "c AdminSaveFactionConfigs#" + houseName);
            client.sendChat(IClient.CAMPAIGN_PREFIX + "c CampaignConfig");

            client.reloadData();

        } else {dialog.dispose();}
    }

    /**
     * This Method tunnels through all the panels to find the text fields and checkboxes. Once it find one it grabs the
     * Name() param of the object and uses that to find out what the setting should be from the
     * client.getServerConfigs() method.
     *
     */
    public void findAndPopulateTextAndCheckBoxes(JPanel panel) {
        String key;

        for (int fieldPos = panel.getComponentCount() - 1; fieldPos >= 0; fieldPos--) {

            Object field = panel.getComponent(fieldPos);

            if (field instanceof JPanel) {
                findAndPopulateTextAndCheckBoxes((JPanel) field);
            } else if ((field instanceof JScrollPane scrollPane)
                             && (scrollPane.getViewport().getView() instanceof JPanel view)) {
                findAndPopulateTextAndCheckBoxes(view);
            } else if (field instanceof JTextField textBox) {

                key = textBox.getName();
                if (key == null) {continue;}

                textBox.setMaximumSize(new Dimension(100, 10));
                try {
                    //bad hack need to format the message for the last time the backup happened
                    if (key.equals("LastAutomatedBackup")) {
                        SimpleDateFormat sDF = new SimpleDateFormat("MM/dd/yy HH:mm:ss");
                        Date date = new Date(Long.parseLong(client.getServerConfigs(key)));
                        textBox.setText(sDF.format(date));
                    } else {textBox.setText(client.getServerConfigs(key));}
                } catch (Exception ex) {
                    textBox.setText("N/A");
                }
            } else if (field instanceof JCheckBox checkBox) {

                key = checkBox.getName();
                if (key == null) {
                    LOGGER.error("Null Checkbox: " + checkBox.getToolTipText());
                    continue;
                }
                checkBox.setSelected(Boolean.parseBoolean(client.getServerConfigs(key)));

            } else if (field instanceof JRadioButton radioButton) {

                key = radioButton.getName();
                if (key == null) {
                    LOGGER.error("Null RadioButton: " + radioButton.getToolTipText());
                    continue;
                }
                radioButton.setSelected(Boolean.parseBoolean(client.getServerConfigs(key)));

            }//else continue
        }
    }

    /**
     * This method will tunnel through all the panels of the config UI to find any changed text fields or checkboxes.
     * Then it will send the new configs to the server.
     *
     */
    public void findAndSaveConfigs(JPanel panel) {
        String key;
        String value;
        for (int fieldPos = panel.getComponentCount() - 1; fieldPos >= 0; fieldPos--) {

            Object field = panel.getComponent(fieldPos);

            //found another JPanel keep digging!
            if (field instanceof JPanel) {
                findAndSaveConfigs((JPanel) field);
            } else if ((field instanceof JScrollPane scrollPane)
                             && (scrollPane.getViewport().getView() instanceof JPanel view)) {
                findAndSaveConfigs(view);
            } else if (field instanceof JTextField textBox) {

                value = textBox.getText();
                key = textBox.getName();

                if (key == null || value == null) {continue;}

                //don't need to save this the system does it on its own
                // --Torren.
                if (key.equals("LastAutomatedBackup")) {continue;}

                //reduce bandwidth only send things that have changed.
                if (!client.getServerConfigs(key).equalsIgnoreCase(value)) {
                    client.sendChat(IClient.CAMPAIGN_PREFIX +
                                          "c AdminChangeFactionConfig#" +
                                          houseName +
                                          "#" +
                                          key +
                                          "#" +
                                          value +
                                          "#CONFIRM");
                }
            } else if (field instanceof JCheckBox checkBox) {

                value = Boolean.toString(checkBox.isSelected());
                key = checkBox.getName();

                if (key == null || value.isBlank()) {continue;}
                //reduce bandwidth only send things that have changed.
                if (!client.getServerConfigs(key).equalsIgnoreCase(value)) {
                    client.sendChat(IClient.CAMPAIGN_PREFIX +
                                          "c AdminChangeFactionConfig#" +
                                          houseName +
                                          "#" +
                                          key +
                                          "#" +
                                          value +
                                          "#CONFIRM");
                }
            } else if (field instanceof JRadioButton radioButton) {

                value = Boolean.toString(radioButton.isSelected());
                key = radioButton.getName();

                if (key == null || value.isBlank()) {continue;}
                //reduce bandwidth only send things that have changed.
                if (!client.getServerConfigs(key).equalsIgnoreCase(value)) {
                    client.sendChat(IClient.CAMPAIGN_PREFIX +
                                          "c AdminChangeFactionConfig#" +
                                          houseName +
                                          "#" +
                                          key +
                                          "#" +
                                          value +
                                          "#CONFIRM");
                }
            }//else continue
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

    /** Adds the check boxes that let factions build units without a factory: one for all types, and one for each. */
    private static void addBoxesWithoutFactory(JPanel panel) {
        String toolTip = MESSAGES.getString("buildWithoutFactory.toolTip");
        JCheckBox allTypes = new JCheckBox();
        allTypes.setName(BuildingWithoutFactory.ALL_TYPES);
        allTypes.setToolTipText(MESSAGES.getString("buildAllWithoutFactory.toolTip"));
        panel.add(new JLabel(MESSAGES.getString("buildAllWithoutFactory"), SwingConstants.TRAILING));
        panel.add(allTypes);
        for (int unitType = 0; unitType < Unit.TOTAL_TYPES; unitType++) {
            JCheckBox checkBox = new JCheckBox();
            checkBox.setName(BuildingWithoutFactory.getSetting(unitType));
            checkBox.setToolTipText(toolTip);
            String label = MESSAGES.getString("buildWithoutFactory").formatted(Unit.getTypeClassDesc(unitType));
            panel.add(new JLabel(label, SwingConstants.TRAILING));
            panel.add(checkBox);
        }
    }
}
