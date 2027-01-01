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

/**
 * @author Spork
 * @author jtighe
 */

package mekwars.admin.dialog.serverConfigDialogs;

import java.io.Serial;
import java.util.ResourceBundle;
import javax.swing.BoxLayout;
import javax.swing.JCheckBox;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTextField;
import javax.swing.SpringLayout;
import javax.swing.SwingConstants;

import mekwars.common.campaign.clientutils.protocol.IClient;
import mekwars.common.util.SpringLayoutHelper;

/**
 * The part of the server settings for technicians, such as what they cost and how many players can have.
 */
public class TechnicianPanel extends JPanel {
    private static final ResourceBundle MESSAGES =
          ResourceBundle.getBundle("mekwars.admin.dialog.serverConfigDialogs.TechnicianPanel");

    @Serial
    private static final long serialVersionUID = 4472081938721953252L;

    public TechnicianPanel(IClient client) {
        super();
        /*
         * TECH PANEL CONSTRUCTION Technician (and bays from XP) options.
         */
        JPanel techsBox = new JPanel();
        techsBox.setLayout(new BoxLayout(techsBox, BoxLayout.Y_AXIS));
        JPanel techsCBoxFlow = new JPanel();
        JPanel techsSendRecPayFlow = new JPanel();
        JPanel techSpring = new JPanel(new SpringLayout());
        techsBox.add(techsCBoxFlow);
        techsBox.add(techsSendRecPayFlow);
        techsBox.add(techSpring);

        // the basic CBox flow
        JCheckBox baseCheckBox = new JCheckBox(MESSAGES.getString("useTechs"));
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

        baseCheckBox = new JCheckBox(MESSAGES.getString("disableTechAdvancement"));
        baseCheckBox.setToolTipText(MESSAGES.getString("checkingDisablesTechAdvancementAndRetiring.toolTip"));
        baseCheckBox.setName("DisableTechAdvancement");
        techsCBoxFlow.add(baseCheckBox);

        // the sendRecPay flow.
        baseCheckBox = new JCheckBox(MESSAGES.getString("senderPays"));

        baseCheckBox.setToolTipText(MESSAGES.getString("ifCheckedAPlayerSendingA.toolTip"));
        baseCheckBox.setName("SenderPaysOnTransfer");
        techsSendRecPayFlow.add(baseCheckBox);

        baseCheckBox = new JCheckBox(MESSAGES.getString("recipientPays"));

        baseCheckBox.setToolTipText(MESSAGES.getString("ifCheckedAPlayerReceivingA.toolTip"));
        baseCheckBox.setName("ReceiverPaysOnTransfer");
        techsSendRecPayFlow.add(baseCheckBox);

        // set up the spring
        JTextField baseTextField = new JTextField(5);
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
        baseTextField.setToolTipText(MESSAGES.getString("maintainanceReductionForUnitsWhichAre.toolTip"));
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

        baseTextField = new JTextField(5);
        techSpring.add(new JLabel(MESSAGES.getString("nonHouseUnitIncreasedTechs"), SwingConstants.TRAILING));
        baseTextField.setToolTipText(
              MESSAGES.getString("floatFieldMultiplierToTechCost.toolTip"));
        baseTextField.setName("NonFactionUnitsIncreasedTechs");
        techSpring.add(baseTextField);

        baseTextField = new JTextField(5);
        techSpring.add(new JLabel(MESSAGES.getString("maxTechsToHire"), SwingConstants.TRAILING));
        baseTextField.setToolTipText(
              MESSAGES.getString("integerFieldMaxNumberOfTechs.toolTip"));
        baseTextField.setName("MaxTechsToHire");
        techSpring.add(baseTextField);

        SpringLayoutHelper.setupSpringGrid(techSpring, 4);

        // finalize the layout
        add(techsBox);


    }
}
