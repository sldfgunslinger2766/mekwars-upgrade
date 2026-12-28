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
import javax.swing.BoxLayout;
import javax.swing.JCheckBox;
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
public class BattleValuePanel extends JPanel {
    private static final ResourceBundle MESSAGES =
          ResourceBundle.getBundle("mekwars.admin.dialog.serverConfigDialogs.BattleValuePanel");

    /**
     *
     */
    @Serial
    private static final long serialVersionUID = 5581787185856926691L;

    public BattleValuePanel() {
        super();
        /*
         * BATTLE VALUE Panel
         */
        JPanel battleValueBox = new JPanel();
        battleValueBox.setLayout(new BoxLayout(battleValueBox, BoxLayout.Y_AXIS));
        JPanel battleValueCBoxGrid = new JPanel(new GridLayout(1, -1));
        JPanel battleValueSpring = new JPanel(new SpringLayout());

        JCheckBox baseCheckBox = new JCheckBox(MESSAGES.getString("useForceSizeRules"));
        baseCheckBox.setToolTipText(MESSAGES.getString("useTheTechManualForceSize.toolTip"));

        baseCheckBox.setName("UseOperationsRule");
        battleValueCBoxGrid.add(baseCheckBox);

        JTextField baseTextField = new JTextField(5);
        battleValueSpring.add(new JLabel(MESSAGES.getString("mekForceSize"), SwingConstants.TRAILING));
        baseTextField.setToolTipText(
              MESSAGES.getString("thisIsHowMuchOfAn.toolTip"));
        baseTextField.setName("MekOperationsBVMod");
        battleValueSpring.add(baseTextField);

        baseTextField = new JTextField(5);
        battleValueSpring.add(new JLabel(MESSAGES.getString("veeForceSize"), SwingConstants.TRAILING));
        baseTextField.setToolTipText(
              MESSAGES.getString("thisIsHowMuchOfAn.toolTip2"));
        baseTextField.setName("VehicleOperationsBVMod");
        battleValueSpring.add(baseTextField);

        baseTextField = new JTextField(5);
        battleValueSpring.add(new JLabel(MESSAGES.getString("baForceSize"), SwingConstants.TRAILING));
        baseTextField.setToolTipText(
              MESSAGES.getString("thisIsHowMuchOfAn.toolTip3"));
        baseTextField.setName("BAOperationsBVMod");
        battleValueSpring.add(baseTextField);

        baseTextField = new JTextField(5);
        battleValueSpring.add(new JLabel(MESSAGES.getString("protoForceSize"), SwingConstants.TRAILING));
        baseTextField.setToolTipText(
              MESSAGES.getString("thisIsHowMuchOfAn.toolTip4"));
        baseTextField.setName("ProtoOperationsBVMod");
        battleValueSpring.add(baseTextField);

        baseTextField = new JTextField(5);
        battleValueSpring.add(new JLabel(MESSAGES.getString("infForceSize"), SwingConstants.TRAILING));
        baseTextField.setToolTipText(
              MESSAGES.getString("thisIsHowMuchOfAn.toolTip5"));
        baseTextField.setName("InfantryOperationsBVMod");
        battleValueSpring.add(baseTextField);

        baseTextField = new JTextField(5);
        battleValueSpring.add(new JLabel(MESSAGES.getString("aeroForceSize"), SwingConstants.TRAILING));
        baseTextField.setToolTipText(
              MESSAGES.getString("thisIsHowMuchOfAn.toolTip6"));
        baseTextField.setName("AeroOperationsBVMod");
        battleValueSpring.add(baseTextField);

        SpringLayoutHelper.setupSpringGrid(battleValueSpring, 4);

        // finalize layout
        battleValueBox.add(battleValueCBoxGrid);
        battleValueBox.add(battleValueSpring);
        add(battleValueBox);
    }

}
