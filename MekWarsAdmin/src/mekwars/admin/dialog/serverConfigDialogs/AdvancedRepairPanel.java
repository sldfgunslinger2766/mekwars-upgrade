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

import java.io.Serial;
import java.util.ResourceBundle;
import javax.swing.BoxLayout;
import javax.swing.ButtonGroup;
import javax.swing.JCheckBox;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JRadioButton;
import javax.swing.JTextField;
import javax.swing.SpringLayout;
import javax.swing.SwingConstants;

import mekwars.common.util.SpringLayoutHelper;

/**
 * @author jtighe
 * @author Spork
 */
public class AdvancedRepairPanel extends JPanel {
    private static final ResourceBundle MESSAGES =
          ResourceBundle.getBundle("mekwars.admin.dialog.serverConfigDialogs.AdvancedRepairPanel");

    @Serial
    private static final long serialVersionUID = -8614798115843988091L;

    public AdvancedRepairPanel() {
        super();
        /*
         * ADVANCE REPAIR setup
         */
        JPanel masterBox = new JPanel();
        JPanel repairSpring = new JPanel(new SpringLayout());
        JPanel repairSpring2 = new JPanel(new SpringLayout());

        masterBox.setLayout(new BoxLayout(masterBox, BoxLayout.Y_AXIS));

        ButtonGroup repairTypes = new ButtonGroup();

        JRadioButton baseRadioButton = new JRadioButton(MESSAGES.getString("useTechs"));

        baseRadioButton.setToolTipText(
              MESSAGES.getString("useTechsAsBaysNoteSave.toolTip"));
        baseRadioButton.setName("UseTechRepair");
        repairTypes.add(baseRadioButton);
        repairSpring.add(baseRadioButton);

        baseRadioButton = new JRadioButton(MESSAGES.getString("useStatisticalRepair"));

        baseRadioButton.setToolTipText(
              MESSAGES.getString("unitsGetDamagedButTheyAre.toolTip"));
        baseRadioButton.setName("UseSimpleRepair");
        baseRadioButton.setSelected(true);
        repairTypes.add(baseRadioButton);
        repairSpring.add(baseRadioButton);

        baseRadioButton = new JRadioButton(MESSAGES.getString("useAdvancedRepair"));

        baseRadioButton.setToolTipText(
              MESSAGES.getString("useAdvancedRepairNoteSaveAll.toolTip"));
        baseRadioButton.setName("UseAdvanceRepair");
        repairTypes.add(baseRadioButton);
        repairSpring.add(baseRadioButton);

        JCheckBox baseCheckBox = new JCheckBox(MESSAGES.getString("allowRegTechsToBeHired"));

        baseCheckBox.setToolTipText(MESSAGES.getString("allowPlayersToHireRegTechs.toolTip"));
        baseCheckBox.setName("AllowRegTechsToBeHired");
        repairSpring.add(baseCheckBox);

        // Allow players to donate and sell damaged units.
        baseCheckBox = new JCheckBox(MESSAGES.getString("allowSellingOfDamagedUnits"));

        baseCheckBox.setToolTipText(MESSAGES.getString("allowPlayersToSellDamagedUnits.toolTip"));
        baseCheckBox.setEnabled(false);
        baseCheckBox.setName("AllowSellingOfDamagedUnits");
        repairSpring.add(baseCheckBox);

        baseCheckBox = new JCheckBox(MESSAGES.getString("allowDonatingOfDamagedUnits"));

        baseCheckBox.setToolTipText(MESSAGES.getString("allowPlayersToDonateDamagedUnits.toolTip"));
        baseCheckBox.setName("AllowDonatingOfDamagedUnits");
        repairSpring.add(baseCheckBox);

        baseCheckBox = new JCheckBox(MESSAGES.getString("usePartsForRepairs"));

        baseCheckBox.setToolTipText(MESSAGES.getString("partsArePulledFromThePlayers.toolTip"));
        baseCheckBox.setName("UsePartsRepair");
        repairSpring.add(baseCheckBox);

        baseCheckBox = new JCheckBox(MESSAGES.getString("nonFactionUnitsCostExtraTechs"));
        baseCheckBox.setToolTipText(MESSAGES.getString("onlyUsedWithTechRepairsIncreases.toolTip"));
        baseCheckBox.setName("UseNonFactionUnitsIncreasedTechs");
        repairSpring.add(baseCheckBox);

        baseCheckBox = new JCheckBox(MESSAGES.getString("doNotAllowSalvageOfUndamaged"));
        baseCheckBox.setToolTipText(MESSAGES.getString("onlyUsedWithTechRepairsPlayers.toolTip"));
        baseCheckBox.setName("DisallowFreshUnitSalvage");
        repairSpring.add(baseCheckBox);

        SpringLayoutHelper.setupSpringGrid(repairSpring, 3);

        // The base cost to hire a tech.

        JTextField baseTextField = new JTextField(5);
        repairSpring2.add(new JLabel(MESSAGES.getString("greenTechHireCost"), SwingConstants.TRAILING));
        baseTextField.setToolTipText(MESSAGES.getString("costToHire1GreenTech.toolTip"));
        baseTextField.setName("GreenTechHireCost");
        repairSpring2.add(baseTextField);

        baseTextField = new JTextField(5);
        repairSpring2.add(new JLabel(MESSAGES.getString("regTechHireCost"), SwingConstants.TRAILING));
        baseTextField.setToolTipText(MESSAGES.getString("costToHire1RegTech.toolTip"));
        baseTextField.setName("RegTechHireCost");
        repairSpring2.add(baseTextField);

        // The base cost for each of these techs to do a job.
        baseTextField = new JTextField(5);
        repairSpring2.add(new JLabel(MESSAGES.getString("greenTechPay"), SwingConstants.TRAILING));
        baseTextField.setToolTipText(
              MESSAGES.getString("theBaseCostForAGreen.toolTip"));
        baseTextField.setName("GreenTechRepairCost");
        repairSpring2.add(baseTextField);

        baseTextField = new JTextField(5);
        repairSpring2.add(new JLabel(MESSAGES.getString("regTechPay"), SwingConstants.TRAILING));
        baseTextField.setToolTipText(
              MESSAGES.getString("theBaseCostForAReg.toolTip"));
        baseTextField.setName("RegTechRepairCost");
        repairSpring2.add(baseTextField);

        baseTextField = new JTextField(5);
        repairSpring2.add(new JLabel(MESSAGES.getString("vetTechPay"), SwingConstants.TRAILING));
        baseTextField.setToolTipText(
              MESSAGES.getString("theBaseCostForAVet.toolTip"));
        baseTextField.setName("VetTechRepairCost");
        repairSpring2.add(baseTextField);

        baseTextField = new JTextField(5);
        repairSpring2.add(new JLabel(MESSAGES.getString("eliteTechPay"), SwingConstants.TRAILING));
        baseTextField.setToolTipText(
              MESSAGES.getString("theBaseCostForAElite.toolTip"));
        baseTextField.setName("EliteTechRepairCost");
        repairSpring2.add(baseTextField);

        // Hanger buy and sell back costs.
        baseTextField = new JTextField(5);
        repairSpring2.add(new JLabel(MESSAGES.getString("bayLeaseCost"), SwingConstants.TRAILING));
        baseTextField.setToolTipText(MESSAGES.getString("securityDepositForANewBay.toolTip"));
        baseTextField.setName("CostToBuyNewBay");
        repairSpring2.add(baseTextField);

        baseTextField = new JTextField(5);
        repairSpring2.add(new JLabel(MESSAGES.getString("bayDepositReturn"), SwingConstants.TRAILING));
        baseTextField.setToolTipText(MESSAGES.getString("amountOfTheDepositAPlayer.toolTip"));
        baseTextField.setName("BaySellBackPrice");
        repairSpring2.add(baseTextField);

        baseTextField = new JTextField(5);
        repairSpring2.add(new JLabel(MESSAGES.getString("maxBaysToLease"), SwingConstants.TRAILING));
        baseTextField.setToolTipText(
              MESSAGES.getString("theMaximumNumberOfBaysA.toolTip"));
        baseTextField.setName("MaxBaysToBuy");
        repairSpring2.add(baseTextField);

        baseTextField = new JTextField(5);
        repairSpring2.add(new JLabel(MESSAGES.getString("timeForEachRepair"), SwingConstants.TRAILING));
        baseTextField.setToolTipText(
              MESSAGES.getString("amountOfTimeInSecondsThat.toolTip"));
        baseTextField.setName("TimeForEachRepairPoint");
        repairSpring2.add(baseTextField);

        baseTextField = new JTextField(5);
        repairSpring2.add(new JLabel(MESSAGES.getString("chanceTechDies"), SwingConstants.TRAILING));
        baseTextField.setToolTipText(
              MESSAGES.getString("theChanceOutOf100That.toolTip"));
        baseTextField.setName("ChanceTechDiesOnFailedRepair");
        repairSpring2.add(baseTextField);

        SpringLayoutHelper.setupSpringGrid(repairSpring2, 6);

        JPanel masterPanel = new JPanel();

        JPanel masterArmorPanel = new JPanel();
        JPanel armorPanel = new JPanel(new SpringLayout());

        JPanel masterInternalPanel = new JPanel();
        JPanel internalPanel = new JPanel(new SpringLayout());

        masterPanel.setLayout(new BoxLayout(masterPanel, BoxLayout.X_AXIS));
        masterArmorPanel.setLayout(new BoxLayout(masterArmorPanel, BoxLayout.Y_AXIS));
        masterInternalPanel.setLayout(new BoxLayout(masterInternalPanel, BoxLayout.Y_AXIS));

        baseTextField = new JTextField(5);
        armorPanel.add(new JLabel(MESSAGES.getString("standard"), SwingConstants.TRAILING));
        baseTextField.setToolTipText(
              MESSAGES.getString("costToRepair1PointOf.toolTip"));
        baseTextField.setName("CostPointStandard");
        armorPanel.add(baseTextField);

        baseTextField = new JTextField(5);
        armorPanel.add(new JLabel(MESSAGES.getString("ff"), SwingConstants.TRAILING));
        baseTextField.setToolTipText(
              MESSAGES.getString("costToRepair1PointOf.toolTip2"));
        baseTextField.setName("CostPointFF");
        armorPanel.add(baseTextField);

        baseTextField = new JTextField(5);
        armorPanel.add(new JLabel(MESSAGES.getString("reactive"), SwingConstants.TRAILING));
        baseTextField.setToolTipText(
              MESSAGES.getString("costToRepair1PointOf.toolTip3"));
        baseTextField.setName("CostPointReactive");
        armorPanel.add(baseTextField);

        baseTextField = new JTextField(5);
        armorPanel.add(new JLabel(MESSAGES.getString("reflective"), SwingConstants.TRAILING));
        baseTextField.setToolTipText(
              MESSAGES.getString("costToRepair1PointOf.toolTip4"));
        baseTextField.setName("CostPointReflective");
        armorPanel.add(baseTextField);

        baseTextField = new JTextField(5);
        armorPanel.add(new JLabel(MESSAGES.getString("hardened"), SwingConstants.TRAILING));
        baseTextField.setToolTipText(
              MESSAGES.getString("costToRepair1PointOf.toolTip5"));
        baseTextField.setName("CostPointHardened");
        armorPanel.add(baseTextField);

        baseTextField = new JTextField(5);
        armorPanel.add(new JLabel(MESSAGES.getString("lightFf"), SwingConstants.TRAILING));
        baseTextField.setToolTipText(
              MESSAGES.getString("costToRepair1PointOf.toolTip6"));
        baseTextField.setName("CostPointLFF");
        armorPanel.add(baseTextField);

        baseTextField = new JTextField(5);
        armorPanel.add(new JLabel(MESSAGES.getString("heavyFf"), SwingConstants.TRAILING));
        baseTextField.setToolTipText(
              MESSAGES.getString("costToRepair1PointOf.toolTip7"));
        baseTextField.setName("CostPointHFF");
        armorPanel.add(baseTextField);

        baseTextField = new JTextField(5);
        armorPanel.add(new JLabel(MESSAGES.getString("patchwork"), SwingConstants.TRAILING));
        baseTextField.setToolTipText(
              MESSAGES.getString("costToRepair1PointOf.toolTip8"));
        baseTextField.setName("CostPointPatchwork");
        armorPanel.add(baseTextField);

        baseTextField = new JTextField(5);
        armorPanel.add(new JLabel(MESSAGES.getString("stealth"), SwingConstants.TRAILING));
        baseTextField.setToolTipText(
              MESSAGES.getString("costToRepair1PointOf.toolTip9"));
        baseTextField.setName("CostPointStealth");
        armorPanel.add(baseTextField);

        baseTextField = new JTextField(5);
        armorPanel.add(new JLabel(MESSAGES.getString("ffProto"), SwingConstants.TRAILING));
        baseTextField.setToolTipText(
              MESSAGES.getString("costToRepair1PointOf.toolTip10"));
        baseTextField.setName("CostPointFFProto");
        armorPanel.add(baseTextField);

        SpringLayoutHelper.setupSpringGrid(armorPanel, 6);

        masterArmorPanel.add(new JLabel(MESSAGES.getString("armor")));
        masterArmorPanel.add(armorPanel);

        baseTextField = new JTextField(5);
        internalPanel.add(new JLabel(MESSAGES.getString("standard"), SwingConstants.TRAILING));
        baseTextField.setToolTipText(
              MESSAGES.getString("costToRepair1PointOf.toolTip11"));
        baseTextField.setName("CostPointStandardIS");
        internalPanel.add(baseTextField);

        baseTextField = new JTextField(5);
        internalPanel.add(new JLabel(MESSAGES.getString("endo"), SwingConstants.TRAILING));
        baseTextField.setToolTipText(
              MESSAGES.getString("costToRepair1PointOf.toolTip12"));
        baseTextField.setName("CostPointEndoIS");
        internalPanel.add(baseTextField);

        baseTextField = new JTextField(5);
        internalPanel.add(new JLabel(MESSAGES.getString("endoProto"), SwingConstants.TRAILING));
        baseTextField.setToolTipText(
              MESSAGES.getString("costToRepair1PointOf.toolTip13"));
        baseTextField.setName("CostPointEndoProtoIS");
        internalPanel.add(baseTextField);

        baseTextField = new JTextField(5);
        internalPanel.add(new JLabel(MESSAGES.getString("reinforced"), SwingConstants.TRAILING));
        baseTextField.setToolTipText(
              MESSAGES.getString("costToRepair1PointOf.toolTip14"));
        baseTextField.setName("CostPointReinforcedIS");
        internalPanel.add(baseTextField);

        baseTextField = new JTextField(5);
        internalPanel.add(new JLabel(MESSAGES.getString("composite"), SwingConstants.TRAILING));
        baseTextField.setToolTipText(
              MESSAGES.getString("costToRepair1PointOf.toolTip15"));
        baseTextField.setName("CostPointCompositeIS");
        internalPanel.add(baseTextField);

        SpringLayoutHelper.setupSpringGrid(internalPanel, 4);

        masterInternalPanel.add(new JLabel(MESSAGES.getString("internal")));
        masterInternalPanel.add(internalPanel);

        masterPanel.add(masterArmorPanel);
        masterPanel.add(masterInternalPanel);

        JPanel masterEquipmentPanel = new JPanel();
        JPanel equipmentTextPanel = new JPanel();
        JPanel equipmentPanel = new JPanel(new SpringLayout());
        JPanel replacementTextPanel = new JPanel();
        JPanel replacementPanel = new JPanel(new SpringLayout());

        masterEquipmentPanel.setLayout(new BoxLayout(masterEquipmentPanel, BoxLayout.Y_AXIS));

        equipmentTextPanel.add(new JLabel(MESSAGES.getString("criticalSlotRepairCosts")));

        baseTextField = new JTextField(5);
        equipmentPanel.add(new JLabel(MESSAGES.getString("system"), SwingConstants.TRAILING));
        baseTextField.setToolTipText(MESSAGES.getString("costToRepairEachSystemCrit.toolTip"));
        baseTextField.setName("SystemCritRepairCost");
        equipmentPanel.add(baseTextField);

        baseTextField = new JTextField(5);
        equipmentPanel.add(new JLabel(MESSAGES.getString("equipment"), SwingConstants.TRAILING));
        baseTextField.setToolTipText(
              MESSAGES.getString("costToRepairEachMiscEquipment.toolTip"));
        baseTextField.setName("EquipmentCritRepairCost");
        equipmentPanel.add(baseTextField);

        baseTextField = new JTextField(5);
        equipmentPanel.add(new JLabel(MESSAGES.getString("engine"), SwingConstants.TRAILING));
        baseTextField.setToolTipText(
              MESSAGES.getString("costToRepairEachEngineCrit.toolTip"));
        baseTextField.setName("EngineCritRepairCost");
        equipmentPanel.add(baseTextField);

        baseTextField = new JTextField(5);
        equipmentPanel.add(new JLabel(MESSAGES.getString("ballistic"), SwingConstants.TRAILING));
        baseTextField.setToolTipText(MESSAGES.getString("costToRepairEachBallisticWeapon.toolTip"));
        baseTextField.setName("BallisticCritRepairCost");
        equipmentPanel.add(baseTextField);

        baseTextField = new JTextField(5);
        equipmentPanel.add(new JLabel(MESSAGES.getString("energy"), SwingConstants.TRAILING));
        baseTextField.setToolTipText(MESSAGES.getString("costToRepairEachEnergyWeapon.toolTip"));
        baseTextField.setName("EnergyWeaponCritRepairCost");
        equipmentPanel.add(baseTextField);

        baseTextField = new JTextField(5);
        equipmentPanel.add(new JLabel(MESSAGES.getString("missile"), SwingConstants.TRAILING));
        baseTextField.setToolTipText(MESSAGES.getString("costToRepairEachMissileWeapon.toolTip"));
        baseTextField.setName("MissileCritRepairCost");
        equipmentPanel.add(baseTextField);
        SpringLayoutHelper.setupSpringGrid(equipmentPanel, 6);

        replacementTextPanel.add(new JLabel(MESSAGES.getString("criticalSlotReplacementCosts")));

        baseTextField = new JTextField(5);
        replacementPanel.add(new JLabel(MESSAGES.getString("system"), SwingConstants.TRAILING));
        baseTextField.setToolTipText(MESSAGES.getString("costToReplaceEachSystemCrit.toolTip"));
        baseTextField.setName("SystemCritReplaceCost");
        replacementPanel.add(baseTextField);

        baseTextField = new JTextField(5);
        replacementPanel.add(new JLabel(MESSAGES.getString("equipment"), SwingConstants.TRAILING));
        baseTextField.setToolTipText(
              MESSAGES.getString("costToReplaceEachMiscReplacement.toolTip"));
        baseTextField.setName("EquipmentCritReplaceCost");
        replacementPanel.add(baseTextField);

        baseTextField = new JTextField(5);
        replacementPanel.add(new JLabel(MESSAGES.getString("ballistic"), SwingConstants.TRAILING));
        baseTextField.setToolTipText(MESSAGES.getString("costToReplaceEachBallisticWeapon.toolTip"));
        baseTextField.setName("BallisticCritReplaceCost");
        replacementPanel.add(baseTextField);

        baseTextField = new JTextField(5);
        replacementPanel.add(new JLabel(MESSAGES.getString("energy"), SwingConstants.TRAILING));
        baseTextField.setToolTipText(MESSAGES.getString("costToReplaceEachEnergyWeapon.toolTip"));
        baseTextField.setName("EnergyWeaponCritReplaceCost");
        replacementPanel.add(baseTextField);

        baseTextField = new JTextField(5);
        replacementPanel.add(new JLabel(MESSAGES.getString("missile"), SwingConstants.TRAILING));
        baseTextField.setToolTipText(MESSAGES.getString("costToReplaceEachMissileWeapon.toolTip"));
        baseTextField.setName("MissileCritReplaceCost");
        replacementPanel.add(baseTextField);
        SpringLayoutHelper.setupSpringGrid(replacementPanel, 6);

        masterEquipmentPanel.add(equipmentTextPanel);
        masterEquipmentPanel.add(equipmentPanel);
        masterEquipmentPanel.add(replacementTextPanel);
        masterEquipmentPanel.add(replacementPanel);

        JPanel masterCostModPanel = new JPanel();
        JPanel CostModTextPanel = new JPanel();
        JPanel CostModPanel = new JPanel(new SpringLayout());

        masterCostModPanel.setLayout(new BoxLayout(masterCostModPanel, BoxLayout.Y_AXIS));

        CostModTextPanel.add(new JLabel(MESSAGES.getString("costModsForBuyingDamagedUnit")));

        baseTextField = new JTextField(5);
        CostModPanel.add(new JLabel(MESSAGES.getString("armor2"), SwingConstants.TRAILING));
        baseTextField.setToolTipText(
              MESSAGES.getString("costModifierToBuyAUsed.toolTip"));
        baseTextField.setName("CostModifierToBuyArmorDamagedUnit");
        CostModPanel.add(baseTextField);

        baseTextField = new JTextField(5);
        CostModPanel.add(new JLabel(MESSAGES.getString("crit"), SwingConstants.TRAILING));
        baseTextField.setToolTipText(
              MESSAGES.getString("costModifierToBuyAUsed.toolTip2"));
        baseTextField.setName("CostModifierToBuyCritDamagedUnit");
        CostModPanel.add(baseTextField);

        baseTextField = new JTextField(5);
        CostModPanel.add(new JLabel(MESSAGES.getString("engined"), SwingConstants.TRAILING));
        baseTextField.setToolTipText(
              MESSAGES.getString("costModifierToBuyAUsed.toolTip3"));
        baseTextField.setName("CostModifierToBuyEnginedUnit");
        CostModPanel.add(baseTextField);

        SpringLayoutHelper.setupSpringGrid(CostModPanel, 6);

        masterCostModPanel.add(CostModTextPanel);
        masterCostModPanel.add(CostModPanel);

        masterBox.add(repairSpring);
        masterBox.add(repairSpring2);
        masterBox.add(masterPanel);
        masterBox.add(masterEquipmentPanel);
        masterBox.add(masterCostModPanel);

        add(masterBox);
    }

}
