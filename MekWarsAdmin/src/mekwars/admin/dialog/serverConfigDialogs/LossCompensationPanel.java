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
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTextField;
import javax.swing.SpringLayout;
import javax.swing.SwingConstants;

import mekwars.common.util.SpringLayoutHelper;

/**
 * @author jtighe
 * @author Spork
 */
public class LossCompensationPanel extends JPanel {
    private static final ResourceBundle MESSAGES =
          ResourceBundle.getBundle("mekwars.admin.dialog.serverConfigDialogs.LossCompensationPanel");

    @Serial
    private static final long serialVersionUID = 5752395790893721813L;

    public LossCompensationPanel() {
        super();
        /*
         * LOSS COMPENSATION setup defaults.setProperty("", "0");//int defaults.setProperty("", ".50");//float defaults.setProperty("", ".50");//float defaults.setProperty("", "1.0");//float defaults.setProperty("", "1.0");//float defaults.setProperty("", "1.0");//float defaults.setProperty("", "1.0");//float defaults.setProperty("", "1.0");//float defaults.setProperty("", "1.0");//float defaults.setProperty("", "0");//int. 0 ensures no payment by default.
         */
        JPanel lossCompSpring = new JPanel(new SpringLayout());

        JTextField baseTextField = new JTextField(5);
        lossCompSpring.add(new JLabel(MESSAGES.getString("baseLossPayment"), SwingConstants.TRAILING));
        baseTextField.setToolTipText(MESSAGES.getString("baseCompensationGivenForLossesFloat.toolTip"));
        baseTextField.setName("BaseUnitLossPayment");
        lossCompSpring.add(baseTextField);

        baseTextField = new JTextField(5);
        lossCompSpring.add(new JLabel(MESSAGES.getString("variableLossPayment"), SwingConstants.TRAILING));
        baseTextField.setToolTipText(MESSAGES.getString("percentageOfTheCostOfA.toolTip"));
        baseTextField.setName("NewCostMultiUnitLossPayment");
        lossCompSpring.add(baseTextField);

        baseTextField = new JTextField(5);
        lossCompSpring.add(new JLabel(MESSAGES.getString("salvageMulti"), SwingConstants.TRAILING));
        baseTextField.setToolTipText(MESSAGES.getString("multiplierAppliedToLossCompensationBase.toolTip"));
        baseTextField.setName("SalvageMultiToUnitLossPayment");
        lossCompSpring.add(baseTextField);

        baseTextField = new JTextField(5);
        lossCompSpring.add(new JLabel(MESSAGES.getString("mekMulti"), SwingConstants.TRAILING));
        baseTextField.setToolTipText(MESSAGES.getString("multiplierAppliedToLossCompensationBase.toolTip2"));
        baseTextField.setName("MekMultiToUnitLossPayment");
        lossCompSpring.add(baseTextField);

        baseTextField = new JTextField(5);
        lossCompSpring.add(new JLabel(MESSAGES.getString("vehMulti"), SwingConstants.TRAILING));
        baseTextField.setToolTipText(MESSAGES.getString("multiplierAppliedToLossCompensationBase.toolTip3"));
        baseTextField.setName("VehMultiToUnitLossPayment");
        lossCompSpring.add(baseTextField);

        baseTextField = new JTextField(5);
        lossCompSpring.add(new JLabel(MESSAGES.getString("protoMulti"), SwingConstants.TRAILING));
        baseTextField.setToolTipText(MESSAGES.getString("seeMekMultiAndVehMulti.toolTip"));
        baseTextField.setName("ProtoMultiToUnitLossPayment");
        lossCompSpring.add(baseTextField);

        baseTextField = new JTextField(5);
        lossCompSpring.add(new JLabel(MESSAGES.getString("baMulti"), SwingConstants.TRAILING));
        baseTextField.setToolTipText(MESSAGES.getString("seeMekMultiAndVehMulti.toolTip"));
        baseTextField.setName("BAMultiToUnitLossPayment");
        lossCompSpring.add(baseTextField);

        baseTextField = new JTextField(5);
        lossCompSpring.add(new JLabel(MESSAGES.getString("infMulti"), SwingConstants.TRAILING));
        baseTextField.setToolTipText(MESSAGES.getString("seeMekMultiAndVehMulti.toolTip"));
        baseTextField.setName("InfMultiToUnitLossPayment");
        lossCompSpring.add(baseTextField);

        baseTextField = new JTextField(5);
        lossCompSpring.add(new JLabel(MESSAGES.getString("aeroMulti"), SwingConstants.TRAILING));
        baseTextField.setToolTipText(MESSAGES.getString("seeMekMultiAndVehMulti.toolTip"));
        baseTextField.setName("AeroMultiToUnitLossPayment");
        lossCompSpring.add(baseTextField);

        baseTextField = new JTextField(5);
        lossCompSpring.add(new JLabel(MESSAGES.getString("lossCapMultiple"), SwingConstants.TRAILING));
        baseTextField.setToolTipText(MESSAGES.getString("maxAmountOfCompensatonExpressedAs.toolTip"));
        baseTextField.setName("NewCostMultiMaxUnitLossPayment");
        lossCompSpring.add(baseTextField);

        baseTextField = new JTextField(5);
        lossCompSpring.add(new JLabel(MESSAGES.getString("lossCapFlat"), SwingConstants.TRAILING));
        baseTextField.setToolTipText(MESSAGES.getString("maxAmountOfCompensatonExpressedAs.toolTip2"));
        baseTextField.setName("FlatMaxUnitLossPayment");
        lossCompSpring.add(baseTextField);

        SpringLayoutHelper.setupSpringGrid(lossCompSpring, 4);
        add(lossCompSpring);
    }

}
