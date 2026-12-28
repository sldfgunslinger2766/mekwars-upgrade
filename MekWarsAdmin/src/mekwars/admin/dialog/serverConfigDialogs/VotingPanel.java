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

import mekwars.common.util.SpringLayoutHelper;

/**
 * @author Spork
 * @author jtighe
 */
public class VotingPanel extends JPanel {
    private static final ResourceBundle MESSAGES =
          ResourceBundle.getBundle("mekwars.admin.dialog.serverConfigDialogs.VotingPanel");

    /**
     *
     */
    @Serial
    private static final long serialVersionUID = -7561000786384497587L;

    public VotingPanel() {
        /*
         * VOTE PANEL CONSTRUCTION
         */
        JPanel voteBoxPanel = new JPanel();
        voteBoxPanel.setLayout(new BoxLayout(voteBoxPanel, BoxLayout.Y_AXIS));
        JPanel voteSpring = new JPanel(new SpringLayout());

        // set up voting CBox
        JCheckBox baseCheckBox = new JCheckBox(MESSAGES.getString("enableVoting"));

        baseCheckBox.setToolTipText(MESSAGES.getString("ifCheckedPlayersAreAbleTo.toolTip"));
        baseCheckBox.setName("VotingEnabled");
        voteBoxPanel.add(baseCheckBox);

        // set up vote spring
        JTextField baseTextField = new JTextField(5);
        voteSpring.add(new JLabel(MESSAGES.getString("baseVotes"), SwingConstants.TRAILING));
        baseTextField.setToolTipText(MESSAGES.getString("startingNumberOfVotes.toolTip"));
        baseTextField.setName("StartingVotes");
        voteSpring.add(baseTextField);

        baseTextField = new JTextField(5);
        voteSpring.add(new JLabel(MESSAGES.getString("xpForVote"), SwingConstants.TRAILING));
        baseTextField.setToolTipText(MESSAGES.getString("amountOfXpRequiredToEarn.toolTip"));
        baseTextField.setName("XPForAdditionalVote");
        voteSpring.add(baseTextField);

        baseTextField = new JTextField(5);
        voteSpring.add(new JLabel(MESSAGES.getString("maxVotes"), SwingConstants.TRAILING));
        baseTextField.setToolTipText(MESSAGES.getString("maximumNumberOfVotesAPlayer.toolTip"));
        baseTextField.setName("MaximumVotes");
        voteSpring.add(baseTextField);

        SpringLayoutHelper.setupSpringGrid(voteSpring, 3, 2);

        // finalize the layout

        voteBoxPanel.add(voteSpring);
        add(voteBoxPanel);
    }
}
