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
import javax.swing.BoxLayout;
import javax.swing.JCheckBox;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTextField;
import javax.swing.SpringLayout;
import javax.swing.SwingConstants;

import mekwars.common.BuildingWithoutFactory;
import mekwars.common.Unit;
import mekwars.common.util.SpringLayoutHelper;

/**
 * @author jtighe
 * @author Spork
 */
public class ProductionPanel extends JPanel {
    private static final ResourceBundle MESSAGES =
          ResourceBundle.getBundle("mekwars.admin.dialog.serverConfigDialogs.ProductionPanel");

    /**
     *
     */
    @Serial
    private static final long serialVersionUID = 9048716063514829354L;

    public ProductionPanel() {
        super();
        /*
         * PRODUCTION/FACTORY PANEL CONSTRUCTION
         */
        JPanel refreshSpringPanel = new JPanel(new SpringLayout());
        JPanel salesSpringPanel = new JPanel(new SpringLayout());
        JPanel apSpringPanel = new JPanel(new SpringLayout());
        JPanel prodMiscPanel = new JPanel(new SpringLayout());
        JPanel prodCBoxSpring = new JPanel(new SpringLayout());
        JPanel prodCrit = new JPanel(new SpringLayout());

        // refresh spring
        JTextField baseTextField = new JTextField(5);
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

        // sales spring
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

        // factory misc spring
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
        prodMiscPanel.add(new JLabel(MESSAGES.getString("territoryMajority"), SwingConstants.TRAILING));
        baseTextField.setToolTipText(MESSAGES.getString("territoryMajority.toolTip"));
        baseTextField.setName("TerritoryMajority");
        prodMiscPanel.add(baseTextField);

        baseTextField = new JTextField(5);
        prodMiscPanel.add(new JLabel(MESSAGES.getString("autoFactoryRefresh"), SwingConstants.TRAILING));
        baseTextField.setName("FactoryRefreshPoints");
        prodMiscPanel.add(baseTextField);

        // Check Box Spring
        JCheckBox baseCheckBox = new JCheckBox();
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

        baseTextField = new JTextField(5);
        prodCrit.add(new JLabel(MESSAGES.getString("baseComponentToMoney"), SwingConstants.TRAILING));
        baseTextField.setToolTipText(MESSAGES.getString("doubleFieldNumberOfCbillsFor.toolTip"));
        baseTextField.setName("BaseComponentToMoneyRatio");
        prodCrit.add(baseTextField);

        baseTextField = new JTextField(5);
        prodCrit.add(new JLabel(MESSAGES.getString("componentMekMod"), SwingConstants.TRAILING));
        baseTextField.setToolTipText(MESSAGES.getString("modiferForMekComponentsToThe.toolTip"));
        baseTextField.setName("ComponentToPartsModifierMek");
        prodCrit.add(baseTextField);

        baseTextField = new JTextField(5);
        prodCrit.add(new JLabel(MESSAGES.getString("componentVehicleMod"), SwingConstants.TRAILING));
        baseTextField.setToolTipText(MESSAGES.getString("modiferForVehicleComponentsToThe.toolTip"));
        baseTextField.setName("ComponentToPartsModifierVehicle");
        prodCrit.add(baseTextField);

        baseTextField = new JTextField(5);
        prodCrit.add(new JLabel(MESSAGES.getString("componentInfantryMod"), SwingConstants.TRAILING));
        baseTextField.setToolTipText(MESSAGES.getString("modiferForInfantryComponentsToThe.toolTip"));
        baseTextField.setName("ComponentToPartsModifierInfantry");
        prodCrit.add(baseTextField);

        baseTextField = new JTextField(5);
        prodCrit.add(new JLabel(MESSAGES.getString("componentBaMod"), SwingConstants.TRAILING));
        baseTextField.setToolTipText(MESSAGES.getString("modiferForBaComponentsToThe.toolTip"));
        baseTextField.setName("ComponentToPartsModifierBattleArmor");
        prodCrit.add(baseTextField);

        baseTextField = new JTextField(5);
        prodCrit.add(new JLabel(MESSAGES.getString("componentProtoMod"), SwingConstants.TRAILING));
        baseTextField.setToolTipText(MESSAGES.getString("modiferForProtomekComponentsToThe.toolTip"));
        baseTextField.setName("ComponentToPartsModifierProtoMek");
        prodCrit.add(baseTextField);

        baseTextField = new JTextField(5);
        prodCrit.add(new JLabel(MESSAGES.getString("componentLightMod"), SwingConstants.TRAILING));
        baseTextField.setToolTipText(MESSAGES.getString("modiferForLightComponentsToThe.toolTip"));
        baseTextField.setName("ComponentToPartsModifierLight");
        prodCrit.add(baseTextField);

        baseTextField = new JTextField(5);
        prodCrit.add(new JLabel(MESSAGES.getString("componentMediumMod"), SwingConstants.TRAILING));
        baseTextField.setToolTipText(MESSAGES.getString("modiferForMediumComponentsToThe.toolTip"));
        baseTextField.setName("ComponentToPartsModifierMedium");
        prodCrit.add(baseTextField);

        baseTextField = new JTextField(5);
        prodCrit.add(new JLabel(MESSAGES.getString("componentHeavyMod"), SwingConstants.TRAILING));
        baseTextField.setToolTipText(MESSAGES.getString("modiferForHeavyComponentsToThe.toolTip"));
        baseTextField.setName("ComponentToPartsModifierHeavy");
        prodCrit.add(baseTextField);

        baseTextField = new JTextField(5);
        prodCrit.add(new JLabel(MESSAGES.getString("componentAssaultMod"), SwingConstants.TRAILING));
        baseTextField.setToolTipText(MESSAGES.getString("modiferForAssaultComponentsToThe.toolTip"));
        baseTextField.setName("ComponentToPartsModifierAssault");
        prodCrit.add(baseTextField);

        // lay out the springs
        SpringLayoutHelper.setupSpringGrid(refreshSpringPanel, 4, 2);
        SpringLayoutHelper.setupSpringGrid(salesSpringPanel, 4, 2);
        SpringLayoutHelper.setupSpringGrid(apSpringPanel, 5, 2);
        SpringLayoutHelper.setupSpringGrid(prodMiscPanel, 2);
        SpringLayoutHelper.setupSpringGrid(prodCBoxSpring, 4);
        SpringLayoutHelper.setupSpringGrid(prodCrit, 4);

        // finalize the layout
        JPanel prodGrid = new JPanel(new GridLayout(2, 2));
        prodGrid.add(refreshSpringPanel);
        prodGrid.add(salesSpringPanel);
        prodGrid.add(apSpringPanel);
        prodGrid.add(prodMiscPanel);

        setLayout(new BoxLayout(this, BoxLayout.Y_AXIS));

        add(prodGrid);
        add(prodCBoxSpring);
        add(prodCrit);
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
