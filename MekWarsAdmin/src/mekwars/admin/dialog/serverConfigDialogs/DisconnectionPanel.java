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
public class DisconnectionPanel extends JPanel {
    private static final ResourceBundle MESSAGES =
          ResourceBundle.getBundle("mekwars.admin.dialog.serverConfigDialogs.DisconnectionPanel");

    /**
     *
     */
    @Serial
    private static final long serialVersionUID = -8909645618097617084L;

    public DisconnectionPanel() {
        super();
        /*
         * DISCONNECTION setup
         */
        JPanel discoSpring = new JPanel(new SpringLayout());

        JTextField baseTextField = new JTextField(5);
        discoSpring.add(new JLabel(MESSAGES.getString("additionalUnitsDestroyed"), SwingConstants.TRAILING));
        baseTextField.setToolTipText(MESSAGES.getString("numberOfDisconnectingPlayersUnitsDestroyed.toolTip"));
        baseTextField.setName("DisconnectionAddUnitsDestroyed");
        discoSpring.add(baseTextField);

        baseTextField = new JTextField(5);
        discoSpring.add(new JLabel(MESSAGES.getString("additionalUnitsEjected"), SwingConstants.TRAILING));
        baseTextField.setToolTipText(MESSAGES.getString("numberOfDisconnectingPlayersUnitsEjected.toolTip"));
        baseTextField.setName("DisconnectionAddUnitsSalvage");
        discoSpring.add(baseTextField);

        baseTextField = new JTextField(5);
        discoSpring.add(new JLabel(MESSAGES.getString("timeBeforeReport"), SwingConstants.TRAILING));
        baseTextField.setToolTipText(MESSAGES.getString("amountOfTimeInSecondsDisconnecting.toolTip"));
        baseTextField.setName("DisconnectionTimeToReport");
        discoSpring.add(baseTextField);

        baseTextField = new JTextField(5);
        discoSpring.add(new JLabel(MESSAGES.getString("reconnectionGracePeriod"), SwingConstants.TRAILING));
        baseTextField.setToolTipText(MESSAGES.getString("amountOfTimeAddedSecBack.toolTip"));
        baseTextField.setName("DisconnectionGracePeriod");
        discoSpring.add(baseTextField);

        baseTextField = new JTextField(5);
        discoSpring.add(new JLabel(MESSAGES.getString("ofNormalPay"), SwingConstants.TRAILING));
        baseTextField.setToolTipText(MESSAGES.getString("percentageOfNormalPay0100.toolTip"));
        baseTextField.setName("DisconnectionPayPercentage");
        discoSpring.add(baseTextField);

        SpringLayoutHelper.setupSpringGrid(discoSpring, 5, 2);
        add(discoSpring);
    }

}
