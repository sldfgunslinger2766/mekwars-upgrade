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

import java.awt.CardLayout;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.io.Serial;
import java.util.ResourceBundle;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JCheckBox;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTextField;
import javax.swing.SpringLayout;
import javax.swing.SwingConstants;

import mekwars.common.Unit;
import mekwars.common.VerticalLayout;
import mekwars.common.util.SpringLayoutHelper;

public class UnitsCardPanel extends JPanel {
    private static final ResourceBundle MESSAGES =
          ResourceBundle.getBundle("mekwars.admin.dialog.serverConfigDialogs.UnitsCardPanel");

    @Serial
    private static final long serialVersionUID = 2383908910758773550L;

    public UnitsCardPanel() {
        super();
        init();
    }

    private void init() {
        // We're going to split up the UnitsPanel into two card dialogs
        JPanel firstCard = new JPanel();
        JPanel secondCard = new JPanel();


        // First card will be to hold the units
        // Set up the costs (cbills, flu, PP)
        JPanel leftPanel1 = new JPanel();
        JPanel rightPanel1 = new JPanel();

        // Left Panel Setup - unit costs
        JPanel costGrid = new JPanel(new SpringLayout());

        costGrid.add(new JLabel(MESSAGES.getString("unit")));
        costGrid.add(new JLabel(MESSAGES.getString("cbills")));
        costGrid.add(new JLabel(MESSAGES.getString("influence")));
        costGrid.add(new JLabel(MESSAGES.getString("pp")));

        JTextField baseTextField;
        for (int unitType = Unit.MEK; unitType <= Unit.INFANTRY; unitType++) {
            for (int unitWeight = Unit.LIGHT; unitWeight <= Unit.ASSAULT; unitWeight++) {
                String baseName;
                if (unitType == Unit.MEK) {
                    baseName = Unit.getWeightClassDesc(unitWeight);
                } else {
                    baseName = Unit.getWeightClassDesc(unitWeight) + Unit.getTypeClassDesc(unitType);
                }

                costGrid.add(new JLabel(Unit.getWeightClassDesc(unitWeight) + " " + Unit.getTypeClassDesc(unitType)));
                baseTextField = new JTextField(5);
                baseTextField.setName(baseName + "Price");
                baseTextField.setToolTipText(Unit.getWeightClassDesc(unitWeight) +
                                                   Unit.getTypeClassDesc(unitType) +
                                                   "_cbills");
                costGrid.add(baseTextField);

                baseTextField = new JTextField(5);
                baseTextField.setName(baseName + "Inf");
                baseTextField.setToolTipText(Unit.getWeightClassDesc(unitWeight) +
                                                   Unit.getTypeClassDesc(unitType) +
                                                   "_flu");
                costGrid.add(baseTextField);

                baseTextField = new JTextField(5);
                baseTextField.setName(baseName + "PP");
                baseTextField.setToolTipText(Unit.getWeightClassDesc(unitWeight) +
                                                   Unit.getTypeClassDesc(unitType) +
                                                   "_PP");
                costGrid.add(baseTextField);

                baseTextField = new JTextField(5);
                baseTextField.setName(baseName + "RP");
                baseTextField.setToolTipText(Unit.getWeightClassDesc(unitWeight) +
                                                   Unit.getTypeClassDesc(unitType) +
                                                   "_RP");
                costGrid.add(baseTextField);

            }
        }

        SpringLayoutHelper.setupSpringGrid(costGrid, 5);
        leftPanel1.add(costGrid);
        leftPanel1.setBorder(BorderFactory.createTitledBorder(MESSAGES.getString("unitCosts.title")));


        costGrid = new JPanel(new SpringLayout());
        costGrid.add(new JLabel(MESSAGES.getString("unit")));
        costGrid.add(new JLabel(MESSAGES.getString("cbills")));
        costGrid.add(new JLabel(MESSAGES.getString("influence")));
        costGrid.add(new JLabel(MESSAGES.getString("pp")));

        for (int unitType = Unit.PROTOMEK; unitType <= Unit.AERO; unitType++) {
            for (int unitWeight = Unit.LIGHT; unitWeight <= Unit.ASSAULT; unitWeight++) {
                String baseName;
                if (unitType == Unit.MEK) {
                    baseName = Unit.getWeightClassDesc(unitWeight);
                } else {
                    baseName = Unit.getWeightClassDesc(unitWeight) + Unit.getTypeClassDesc(unitType);
                }

                costGrid.add(new JLabel(Unit.getWeightClassDesc(unitWeight) + " " + Unit.getTypeClassDesc(unitType)));
                baseTextField = new JTextField(5);
                baseTextField.setName(baseName + "Price");
                baseTextField.setToolTipText(Unit.getWeightClassDesc(unitWeight) +
                                                   Unit.getTypeClassDesc(unitType) +
                                                   "_cbills");
                costGrid.add(baseTextField);

                baseTextField = new JTextField(5);
                baseTextField.setName(baseName + "Inf");
                baseTextField.setToolTipText(Unit.getWeightClassDesc(unitWeight) +
                                                   Unit.getTypeClassDesc(unitType) +
                                                   "_flu");
                costGrid.add(baseTextField);

                baseTextField = new JTextField(5);
                baseTextField.setName(baseName + "PP");
                baseTextField.setToolTipText(Unit.getWeightClassDesc(unitWeight) +
                                                   Unit.getTypeClassDesc(unitType) +
                                                   "_PP");
                costGrid.add(baseTextField);

            }
        }

        SpringLayoutHelper.setupSpringGrid(costGrid, 4);
        rightPanel1.add(costGrid);
        rightPanel1.setBorder(BorderFactory.createTitledBorder(MESSAGES.getString("unitCosts.title")));

        firstCard.add(leftPanel1);
        firstCard.add(rightPanel1);

        // Second Panel Setup - checkboxes and such
        JPanel panel2 = new JPanel();
        panel2.setLayout(new VerticalLayout(5, VerticalLayout.LEFT, VerticalLayout.TOP));

        JPanel unitUsePanel = new JPanel(new SpringLayout());

        JCheckBox baseCheckBox = new JCheckBox(MESSAGES.getString("useVehicles"));
        baseCheckBox.setToolTipText(MESSAGES.getString("uncheckToDisableVehs.toolTip"));
        baseCheckBox.setName("UseVehicle");
        unitUsePanel.add(baseCheckBox);

        baseCheckBox = new JCheckBox(MESSAGES.getString("useInfantry"));
        baseCheckBox.setToolTipText(MESSAGES.getString("uncheckToDisableInfantry.toolTip"));
        baseCheckBox.setName("UseInfantry");
        unitUsePanel.add(baseCheckBox);

        baseCheckBox = new JCheckBox(MESSAGES.getString("useBattlearmor"));
        baseCheckBox.setToolTipText(MESSAGES.getString("uncheckToDisableBattlearmor.toolTip"));
        baseCheckBox.setName("UseBattleArmor");
        unitUsePanel.add(baseCheckBox);

        baseCheckBox = new JCheckBox(MESSAGES.getString("useProtomeks"));
        baseCheckBox.setToolTipText(MESSAGES.getString("uncheckToDisableProtomeks.toolTip"));
        baseCheckBox.setName("UseProtoMek");
        unitUsePanel.add(baseCheckBox);

        baseCheckBox = new JCheckBox(MESSAGES.getString("useAero"));
        baseCheckBox.setToolTipText(MESSAGES.getString("uncheckToDisableAero.toolTip"));
        baseCheckBox.setName("UseAero");
        unitUsePanel.add(baseCheckBox);

        SpringLayoutHelper.setupSpringGrid(unitUsePanel, 5);
        unitUsePanel.setBorder(BorderFactory.createTitledBorder(MESSAGES.getString("unitUse.title")));

        // Commanders
        JPanel commandersPanel = new JPanel(new SpringLayout());
        commandersPanel.setBorder(BorderFactory.createTitledBorder(MESSAGES.getString("unitCommanders.title")));

        baseCheckBox = new JCheckBox(MESSAGES.getString("allowMekCommanders"));
        baseCheckBox.setToolTipText(
              MESSAGES.getString("allowMeksToBeSetAs.toolTip"));
        baseCheckBox.setName("allowUnitCommanderMek");
        commandersPanel.add(baseCheckBox);


        baseCheckBox = new JCheckBox(MESSAGES.getString("allowVehicleCommanders"));
        baseCheckBox.setToolTipText(
              MESSAGES.getString("allowVehiclesToBeSetAs.toolTip"));
        baseCheckBox.setName("allowUnitCommanderVehicle");
        commandersPanel.add(baseCheckBox);

        baseCheckBox = new JCheckBox(MESSAGES.getString("allowInfantryCommanders"));
        baseCheckBox.setToolTipText(
              MESSAGES.getString("allowInfantryToBeSetAs.toolTip"));
        baseCheckBox.setName("allowUnitCommanderInfantry");
        commandersPanel.add(baseCheckBox);

        baseCheckBox = new JCheckBox(MESSAGES.getString("allowProtomekCommanders"));
        baseCheckBox.setToolTipText(
              MESSAGES.getString("allowProtomeksToBeSetAs.toolTip"));
        baseCheckBox.setName("allowUnitCommanderProtoMek");
        commandersPanel.add(baseCheckBox);

        baseCheckBox = new JCheckBox(MESSAGES.getString("allowBattlearmorCommanders"));
        baseCheckBox.setToolTipText(
              MESSAGES.getString("allowBattlearmorToBeSetAs.toolTip"));
        baseCheckBox.setName("allowUnitCommanderBattleArmor");
        commandersPanel.add(baseCheckBox);

        baseCheckBox = new JCheckBox(MESSAGES.getString("allowVtolCommanders"));
        baseCheckBox.setToolTipText(
              MESSAGES.getString("allowVtolToBeSetAs.toolTip"));
        baseCheckBox.setName("allowUnitCommanderVTOL");
        commandersPanel.add(baseCheckBox);

        baseCheckBox = new JCheckBox(MESSAGES.getString("allowAeroCommanders"));
        baseCheckBox.setToolTipText(
              MESSAGES.getString("allowAeroToBeSetAs.toolTip"));
        baseCheckBox.setName("allowUnitCommanderAero");
        commandersPanel.add(baseCheckBox);

        baseCheckBox = new JCheckBox(MESSAGES.getString("allowFightingWithoutCommanders"));
        baseCheckBox.setToolTipText(
              MESSAGES.getString("allowPlayersToGoActiveWithout.toolTip"));
        baseCheckBox.setName("allowGoingActiveWithoutUnitCommanders");
        commandersPanel.add(baseCheckBox);

        SpringLayoutHelper.setupSpringGrid(commandersPanel, 2);


        JPanel miscCheckBoxPanel = new JPanel(new SpringLayout());

        baseCheckBox = new JCheckBox(MESSAGES.getString("lightInf"));
        baseCheckBox.setToolTipText(MESSAGES.getString("checkToHaveAllInfCount.toolTip"));
        baseCheckBox.setName("UseOnlyLightInfantry");
        miscCheckBoxPanel.add(baseCheckBox);

        baseCheckBox = new JCheckBox(MESSAGES.getString("lightVehs"));
        baseCheckBox.setToolTipText(MESSAGES.getString("checkToHaveAllVehsCount.toolTip"));
        baseCheckBox.setName("UseOnlyOneVehicleSize");
        miscCheckBoxPanel.add(baseCheckBox);

        baseCheckBox = new JCheckBox(MESSAGES.getString("freeFoot"));
        baseCheckBox.setToolTipText(MESSAGES.getString("checkToHaveFootInfTake.toolTip"));
        baseCheckBox.setName("FootInfTakeNoBays");
        miscCheckBoxPanel.add(baseCheckBox);

        baseCheckBox = new JCheckBox(MESSAGES.getString("realCost"));
        baseCheckBox.setToolTipText(
              MESSAGES.getString("checkToUseMmCalculatedCosts.toolTip"));
        baseCheckBox.setName("UseCalculatedCosts");
        miscCheckBoxPanel.add(baseCheckBox);

        SpringLayoutHelper.setupSpringGrid(miscCheckBoxPanel, 4);
        miscCheckBoxPanel.setBorder(BorderFactory.createTitledBorder(MESSAGES.getString("unitOptions.title")));

        JPanel weightPanel = new JPanel();
        weightPanel.setBorder(BorderFactory.createTitledBorder(MESSAGES.getString("factoryWeightNames.title")));
        weightPanel.setLayout(new FlowLayout(FlowLayout.LEFT));
        for (int i = Unit.LIGHT; i <= Unit.ASSAULT; i++) {
            baseTextField = new JTextField(5);
            weightPanel.add(new JLabel(Unit.getWeightClassDesc(i) + ":", SwingConstants.TRAILING));
            baseTextField.setToolTipText("<html>Title to be displayed of " +
                                               Unit.getWeightClassDesc(i).toLowerCase() +
                                               " factories<br>in the client House Bays Tab</html>");
            baseTextField.setName(Unit.getWeightClassDesc(i) + "FactoryTypeTitle");
            weightPanel.add(baseTextField);
        }


        JPanel typesPanel = new JPanel(new SpringLayout());
        typesPanel.setBorder(BorderFactory.createTitledBorder(MESSAGES.getString("factoryTypeNames.title")));

        for (int i = Unit.MEK; i < Unit.MAX_BUILD; i++) {
            baseTextField = new JTextField(5);
            typesPanel.add(new JLabel(Unit.getTypeClassDesc(i) + ":", SwingConstants.TRAILING));
            baseTextField.setToolTipText("<html>Title to be displayed of " +
                                               Unit.getTypeClassDesc(i) +
                                               " factories<br>in the client House Bays Tab</html>");
            baseTextField.setName(Unit.getTypeClassDesc(i) + "FactoryClassTitle");
            typesPanel.add(baseTextField);
        }

        SpringLayoutHelper.setupSpringGrid(typesPanel, 6);

        JPanel miscPanel = new JPanel(new SpringLayout());
        miscPanel.setBorder(BorderFactory.createTitledBorder(MESSAGES.getString("miscellaneous.title")));

        baseTextField = new JTextField(5);
        miscPanel.add(new JLabel(MESSAGES.getString("nonorigMoneyMulti"), SwingConstants.TRAILING));
        baseTextField.setToolTipText(MESSAGES.getString("costMultiplierForUnitsPurchasedFrom.toolTip"));
        baseTextField.setName("NonOriginalCBillMultiplier");
        miscPanel.add(baseTextField);

        baseTextField = new JTextField(5);
        miscPanel.add(new JLabel(MESSAGES.getString("nonorigFluMulti"), SwingConstants.TRAILING));
        baseTextField.setToolTipText(MESSAGES.getString("fluPriceMultiplierForUnitsPurchased.toolTip"));
        baseTextField.setName("NonOriginalInfluenceMultiplier");
        miscPanel.add(baseTextField);

        baseTextField = new JTextField(5);
        miscPanel.add(new JLabel(MESSAGES.getString("nonorigPpMulti"), SwingConstants.TRAILING));
        baseTextField.setToolTipText(MESSAGES.getString("componentUseMultiplierForUnitsPurchased.toolTip"));
        baseTextField.setName("NonOriginalComponentMultiplier");
        miscPanel.add(baseTextField);

        baseTextField = new JTextField(5);
        miscPanel.add(new JLabel(MESSAGES.getString("maxArmies"), SwingConstants.TRAILING));
        baseTextField.setToolTipText(MESSAGES.getString("maxOfArmiesAUnitCan.toolTip"));
        baseTextField.setName("UnitsInMultipleArmiesAmount");
        miscPanel.add(baseTextField);

        baseTextField = new JTextField(5);
        miscPanel.add(new JLabel(MESSAGES.getString("costMultiplier"), SwingConstants.TRAILING));
        baseTextField.setToolTipText(
              MESSAGES.getString("thisIsSetToLowerOr.toolTip"));
        baseTextField.setName("CostModifier");
        miscPanel.add(baseTextField);

        SpringLayoutHelper.setupSpringGrid(miscPanel, 6);

        commandersPanel.setPreferredSize(new Dimension(unitUsePanel.getPreferredSize().width,
              commandersPanel.getPreferredSize().height));
        miscCheckBoxPanel.setPreferredSize(new Dimension(unitUsePanel.getPreferredSize().width,
              miscCheckBoxPanel.getPreferredSize().height));
        weightPanel.setPreferredSize(new Dimension(unitUsePanel.getPreferredSize().width,
              weightPanel.getPreferredSize().height));
        typesPanel.setPreferredSize(new Dimension(unitUsePanel.getPreferredSize().width,
              typesPanel.getPreferredSize().height));
        miscPanel.setPreferredSize(new Dimension(unitUsePanel.getPreferredSize().width,
              miscPanel.getPreferredSize().height));

        panel2.add(unitUsePanel);
        panel2.add(commandersPanel);
        panel2.add(miscCheckBoxPanel);
        panel2.add(weightPanel);
        panel2.add(typesPanel);
        panel2.add(miscPanel);

        secondCard.add(panel2);

        final CardLayout cl = new CardLayout();

        final JPanel topPanel = new JPanel();
        final JPanel bottomPanel = new JPanel();
        bottomPanel.setLayout(cl);
        JButton costsButton = new JButton(MESSAGES.getString("unitCosts.title"));
        costsButton.addActionListener(e -> cl.first(bottomPanel));

        JButton otherButton = new JButton(MESSAGES.getString("other"));
        otherButton.addActionListener(e -> cl.last(bottomPanel));

        topPanel.add(costsButton);
        topPanel.add(otherButton);
        topPanel.setBorder(BorderFactory.createEtchedBorder());

        bottomPanel.add(firstCard, "1");
        bottomPanel.add(secondCard, "2");

        setLayout(new VerticalLayout());
        add(topPanel);
        add(bottomPanel);
    }
}
