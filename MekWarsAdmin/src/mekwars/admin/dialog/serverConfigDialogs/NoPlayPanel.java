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
import javax.swing.JCheckBox;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTextField;
import javax.swing.SpringLayout;
import javax.swing.SwingConstants;

import mekwars.common.campaign.clientutils.protocol.IClient;
import mekwars.common.util.SpringLayoutHelper;

/**
 * @author jtighe
 * @author Spork
 */
public class NoPlayPanel extends JPanel {
    private static final ResourceBundle MESSAGES =
          ResourceBundle.getBundle("mekwars.admin.dialog.serverConfigDialogs.NoPlayPanel");

    @Serial
    private static final long serialVersionUID = -1623867291283606083L;

    public NoPlayPanel(IClient client) {
        super();
        /*
         * NO PLAY setup
         */
        JPanel noPlayBox = new JPanel();
        noPlayBox.setLayout(new BoxLayout(noPlayBox, BoxLayout.Y_AXIS));

        JPanel noPlaySpring = new JPanel(new SpringLayout());

        JTextField baseTextField = new JTextField(5);
        noPlaySpring.add(new JLabel(MESSAGES.getString("maxPlayerNoPlays"), SwingConstants.TRAILING));
        baseTextField.setToolTipText(MESSAGES.getString("maxNumberOfPlayersSomeoneCan.toolTip"));
        baseTextField.setName("NoPlayListSize");
        noPlaySpring.add(baseTextField);

        baseTextField = new JTextField(5);
        noPlaySpring.add(new JLabel("No-Play " + client.moneyOrFluMessage(true, true, -1) + " Cost:",
              SwingConstants.TRAILING));
        baseTextField.setToolTipText(client.moneyOrFluMessage(true, true, -1) +
                                           " charged to remove a player from the no-play list.");
        baseTextField.setName("NoPlayMUCost");
        noPlaySpring.add(baseTextField);

        baseTextField = new JTextField(5);
        noPlaySpring.add(new JLabel(MESSAGES.getString("noPlayRpCost"), SwingConstants.TRAILING));
        baseTextField.setToolTipText(MESSAGES.getString("rpChargedToRemoveAPlayer.toolTip"));
        baseTextField.setName("NoPlayRPCost");
        noPlaySpring.add(baseTextField);

        baseTextField = new JTextField(5);
        noPlaySpring.add(new JLabel("No-Play " + client.moneyOrFluMessage(false, true, -1) + " Cost:",
              SwingConstants.TRAILING));
        baseTextField.setToolTipText(client.moneyOrFluMessage(false, false, -1) +
                                           " charged to remove a player from the no-play list.");
        baseTextField.setName("NoPlayInfluenceCost");
        noPlaySpring.add(baseTextField);

        JCheckBox baseCheckBox = new JCheckBox(MESSAGES.getString("adminNoPlaysCount"));
        baseCheckBox.setToolTipText(MESSAGES.getString("checkToHaveNoPlaysAdded.toolTip"));
        baseCheckBox.setName("NoPlaysFromAdminsCountForMax");
        noPlaySpring.add(baseCheckBox);

        SpringLayoutHelper.setupSpringGrid(noPlaySpring, 2);

        // finalize layout
        noPlayBox.add(noPlaySpring);
        add(noPlayBox);
    }

}
