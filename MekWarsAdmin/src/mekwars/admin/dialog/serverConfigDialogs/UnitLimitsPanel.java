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
import javax.swing.BorderFactory;
import javax.swing.BoxLayout;
import javax.swing.JCheckBox;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTextField;

import mekwars.common.Unit;
import mekwars.common.VerticalLayout;

/**
 * @author Spork
 */
public class UnitLimitsPanel extends JPanel {
    private static final ResourceBundle MESSAGES =
          ResourceBundle.getBundle("mekwars.admin.dialog.serverConfigDialogs.UnitLimitsPanel");

    /**
     *
     */
    @Serial
    private static final long serialVersionUID = -8530331266870414139L;

    public UnitLimitsPanel() {
        super();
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

        JTextField baseTextField;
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

        JCheckBox baseCheckBox = new JCheckBox(MESSAGES.getString("disableActivation"));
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

        bmLimitsPanel.add(new JLabel(MESSAGES.getString("meks")));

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

        bmLimitsPanel.add(new JLabel(MESSAGES.getString("aero")));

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

        setLayout(new VerticalLayout());
        setBorder(BorderFactory.createEmptyBorder(5, 0, 5, 0));
        add(limitsPanel);
        add(bmLimitsBox);
    }
}
