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
 * MekWars - Copyright (C) 2011
 *
 *
 * This program is free software; you can redistribute it and/or modify it under the terms of the GNU General Public License as published by the Free Software
 * Foundation; either version 2 of the License, or (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful, but WITHOUT ANY WARRANTY; without even the implied warranty of MERCHANTABILITY or FITNESS FOR
 * A PARTICULAR PURPOSE. See the GNU General Public License for more details.
 */

package mekwars.admin.dialog.serverConfigDialogs;

import java.awt.GridLayout;
import java.io.Serial;
import java.util.ResourceBundle;
import javax.swing.JCheckBox;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTextField;
import javax.swing.SpringLayout;
import javax.swing.SwingConstants;

import mekwars.common.campaign.clientutils.protocol.IClient;
import mekwars.common.campaign.pilot.PilotUpgradeCost;
import mekwars.common.util.SpringLayoutHelper;


/**
 * @author jtighe
 * @author Spork
 */
public class PilotsPanel extends JPanel {
    private static final ResourceBundle MESSAGES =
          ResourceBundle.getBundle("mekwars.admin.dialog.serverConfigDialogs.PilotsPanel");

    /**
     *
     */
    @Serial
    private static final long serialVersionUID = 5196079223646097482L;

    public PilotsPanel(IClient client) {
        super();
        /*
         * Pilots options panel
         */
        JPanel pilotCBoxGrid = new JPanel(new GridLayout(0, 5));
        JPanel pilotOptionsSpring1 = new JPanel(new SpringLayout());
        JPanel pilotOptionsSpring2 = new JPanel(new SpringLayout());

        // pilotSpring1, 8 elements
        JTextField baseTextField = new JTextField(5);
        pilotOptionsSpring1.add(new JLabel(MESSAGES.getString("skillChange"), SwingConstants.TRAILING));
        baseTextField.setToolTipText(MESSAGES.getString("chanceForANewPilotTo.toolTip"));
        baseTextField.setName("BornSkillChance");
        pilotOptionsSpring1.add(baseTextField);

        baseTextField = new JTextField(5);
        pilotOptionsSpring1.add(new JLabel(MESSAGES.getString("skillGain"), SwingConstants.TRAILING));
        baseTextField.setToolTipText(
              MESSAGES.getString("chanceForAPilotToGet.toolTip"));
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

        baseTextField = new JTextField(5);
        pilotOptionsSpring1.add(new JLabel(MESSAGES.getString("pilotSkilSellBackMod"), SwingConstants.TRAILING));
        baseTextField.setToolTipText(
              MESSAGES.getString("setsWhatPercentOfTheOriginal.toolTip"));
        baseTextField.setName("PilotUpgradeSellBackPercent");
        pilotOptionsSpring1.add(baseTextField);

        baseTextField = new JTextField(5);
        pilotOptionsSpring1.add(new JLabel(MESSAGES.getString("cBillsPerPilotExp"), SwingConstants.TRAILING));
        baseTextField.setToolTipText(MESSAGES.getString("cBillsPerPilotExp.toolTip"));
        baseTextField.setName(PilotUpgradeCost.CBILLS_PER_EXPERIENCE);
        pilotOptionsSpring1.add(baseTextField);

        // PilotSpring2 - 8 elements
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
        pilotOptionsSpring2.add(new JLabel(MESSAGES.getString("retiredPilotTakesMekChance"), SwingConstants.TRAILING));
        baseTextField.setToolTipText(MESSAGES.getString("chanceARetiringPilotTakesHis.toolTip"));
        baseTextField.setName("RetiredPilotTakesMechChance");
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

        baseTextField = new JTextField(5);
        pilotOptionsSpring2.add(new JLabel(MESSAGES.getString("maxPilotUpgrades"), SwingConstants.TRAILING));
        baseTextField.setToolTipText(
              MESSAGES.getString("setTheMaximumNumbersOfSkills.toolTip"));
        baseTextField.setName("MaxPilotUpgrades");
        pilotOptionsSpring2.add(baseTextField);

        SpringLayoutHelper.setupSpringGrid(pilotOptionsSpring1, 2);
        SpringLayoutHelper.setupSpringGrid(pilotOptionsSpring2, 2);

        // pilot cboxes
        JCheckBox baseCheckBox = new JCheckBox(MESSAGES.getString("eliteBvMod"));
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

        baseCheckBox = new JCheckBox(MESSAGES.getString("megamekPilotNames"));
        baseCheckBox.setToolTipText(MESSAGES.getString("newPilotsGetNamesFromMegamek.toolTip"));
        baseCheckBox.setName("UseMegaMekPilotNames");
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

        baseCheckBox = new JCheckBox(MESSAGES.getString("crewsStayWithUnits"));
        baseCheckBox.setToolTipText(MESSAGES.getString("ifCheckedCrewsStayWithThier.toolTip"));
        baseCheckBox.setName("CrewsStayWithUnits");
        pilotCBoxGrid.add(baseCheckBox);

        baseCheckBox = new JCheckBox(MESSAGES.getString("allPilotsLevel"));
        baseCheckBox.setToolTipText(MESSAGES.getString("ifCheckedThenEvenLosingPilots.toolTip"));
        baseCheckBox.setName("LosingPilotsCheckToLevel");
        pilotCBoxGrid.add(baseCheckBox);

        baseCheckBox = new JCheckBox(MESSAGES.getString("playersLevelPilots"));
        baseCheckBox.setToolTipText(
              MESSAGES.getString("ifCheckedThenPilotsDoNot.toolTip"));
        baseCheckBox.setName("PlayersCanBuyPilotUpgrades");
        pilotCBoxGrid.add(baseCheckBox);

        baseCheckBox = new JCheckBox(MESSAGES.getString("pilotsMustLevelEvenly"));
        baseCheckBox.setToolTipText(
              MESSAGES.getString("ifCheckedThenPlayersMustLevel.toolTip"));
        baseCheckBox.setName("PilotsMustLevelEvenly");
        pilotCBoxGrid.add(baseCheckBox);

        baseCheckBox = new JCheckBox(MESSAGES.getString("playersDemotePilots"));
        baseCheckBox.setToolTipText(
              MESSAGES.getString("ifCheckedAsWellAsPlayers.toolTip"));
        baseCheckBox.setName("PlayersCanSellPilotUpgrades");
        pilotCBoxGrid.add(baseCheckBox);

        baseCheckBox = new JCheckBox(MESSAGES.getString("trainingCostsCBills"));
        baseCheckBox.setToolTipText(MESSAGES.getString("trainingCostsCBills.toolTip"));
        baseCheckBox.setName(PilotUpgradeCost.PAY_WITH_CBILLS);
        pilotCBoxGrid.add(baseCheckBox);

        baseCheckBox = new JCheckBox(MESSAGES.getString("useMekHqSkillCosts"));
        baseCheckBox.setToolTipText(MESSAGES.getString("useMekHqSkillCosts.toolTip"));
        baseCheckBox.setName(PilotUpgradeCost.USE_MEKHQ_COSTS);
        pilotCBoxGrid.add(baseCheckBox);

        baseCheckBox = new JCheckBox(MESSAGES.getString("allowAsymmetricLevelling"));
        baseCheckBox.setToolTipText(
              MESSAGES.getString("ifCheckedPilotsWillBeAble.toolTip"));
        baseCheckBox.setName("AllowAsymmetricPilotLevels");
        pilotCBoxGrid.add(baseCheckBox);


        // finalize the layout
        JPanel pilotBox = new JPanel(new SpringLayout());
        JPanel pilotFlow = new JPanel();
        pilotFlow.add(pilotOptionsSpring1);
        pilotFlow.add(pilotOptionsSpring2);
        pilotBox.add(pilotFlow);
        pilotBox.add(pilotCBoxGrid);

        SpringLayoutHelper.setupSpringGrid(pilotBox, 2, 1);

        add(pilotBox);
    }

}
