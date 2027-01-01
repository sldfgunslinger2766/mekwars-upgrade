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
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTextField;
import javax.swing.SpringLayout;
import javax.swing.SwingConstants;

import mekwars.common.campaign.clientutils.protocol.IClient;
import mekwars.common.util.SpringLayoutHelper;

/**
 * The part of the server settings for influence: how players earn it, and what they can use it for.
 */
public class InfluencePanel extends JPanel {
    private static final ResourceBundle MESSAGES =
          ResourceBundle.getBundle("mekwars.admin.dialog.serverConfigDialogs.InfluencePanel");

    /**
     *
     */
    @Serial
    private static final long serialVersionUID = -5359808432287239311L;

    public InfluencePanel(IClient client) {
        super();
        /*
         * INFLUENCE PANEL CONSTRUCTION Influence panel, where admins set influence gain controls (bv limits, etc) and action costs (bm bid, attack, and so on). Use nested layouts. A Box containing a Flow, which in turn contains two Springs
         */
        JPanel influenceBoxPanel = new JPanel();
        JPanel influenceFlowPanel = new JPanel();
        JPanel influenceSpring1 = new JPanel(new SpringLayout());// 7 items
        JPanel influenceSpring2 = new JPanel(new SpringLayout());// 7 items
        influenceBoxPanel.setLayout(new BoxLayout(influenceBoxPanel, BoxLayout.Y_AXIS));
        influenceBoxPanel.add(influenceFlowPanel);
        influenceFlowPanel.add(influenceSpring1);
        influenceFlowPanel.add(influenceSpring2);

        // load spring1 first
        JTextField baseTextField = new JTextField(5);
        influenceSpring1.add(new JLabel("Max Player " + client.moneyOrFluMessage(false, false, -1) + ":",
              SwingConstants.TRAILING));
        baseTextField.setToolTipText(client.moneyOrFluMessage(false, false, -1) + " ceiling");
        baseTextField.setName("InfluenceCeiling");
        influenceSpring1.add(baseTextField);

        baseTextField = new JTextField(5);
        influenceSpring1.add(new JLabel(MESSAGES.getString("xpRollover"), SwingConstants.TRAILING));
        baseTextField.setToolTipText(MESSAGES.getString("amountOfXpThatWillTrigger.toolTip"));
        baseTextField.setName("FluXPRollOverCap");
        influenceSpring1.add(baseTextField);

        baseTextField = new JTextField(5);
        influenceSpring1.add(new JLabel("Min Time for " + client.moneyOrFluMessage(false, true, -1) + ":",
              SwingConstants.TRAILING));
        baseTextField.setToolTipText(MESSAGES.getString("minimumActiveTimeToReceiveFlu.toolTip"));
        baseTextField.setName("InfluenceTimeMin");
        influenceSpring1.add(baseTextField);

        baseTextField = new JTextField(5);
        influenceSpring1.add(new JLabel(MESSAGES.getString("floorPenalty"), SwingConstants.TRAILING));
        baseTextField.setToolTipText(MESSAGES.getString("amountRemovedFromTotalarmiesWhenAn.toolTip"));
        baseTextField.setName("FloorPenalty");
        influenceSpring1.add(baseTextField);

        baseTextField = new JTextField(5); //@salient
        influenceSpring1.add(new JLabel(client.moneyOrFluMessage(true, true, -1) +
                                              " per " +
                                              client.moneyOrFluMessage(false, true, -1), SwingConstants.TRAILING));
        baseTextField.setToolTipText(
              MESSAGES.getString("theAbilityToConvertFluTo.toolTip"));
        baseTextField.setName("Cbills_Per_Flu");
        influenceSpring1.add(baseTextField);

        baseTextField = new JTextField(5); //@salient
        influenceSpring1.add(new JLabel(client.moneyOrFluMessage(false, true, -1) + " to refresh",
              SwingConstants.TRAILING));
        baseTextField.setToolTipText("The amount of " +
                                           client.moneyOrFluMessage(false, true, -1) +
                                           " needed to refresh a factory. Disabled if set to zero.");
        baseTextField.setName("FluToRefreshFactory");
        influenceSpring1.add(baseTextField);

        SpringLayoutHelper.setupSpringGrid(influenceSpring1, 2);

        // then set up spring2
        baseTextField = new JTextField(5);
        influenceSpring2.add(new JLabel(MESSAGES.getString("ceilingPenalty"), SwingConstants.TRAILING));
        baseTextField.setToolTipText(MESSAGES.getString("amountRemovedFromTotalarmiesWhenAn.toolTip2"));
        baseTextField.setName("CeilingPenalty");
        influenceSpring2.add(baseTextField);

        baseTextField = new JTextField(5);
        influenceSpring2.add(new JLabel(MESSAGES.getString("overlapPenalty"), SwingConstants.TRAILING));
        baseTextField.setToolTipText(MESSAGES.getString("amountRemovedFromTotalarmiesWhen2.toolTip"));
        baseTextField.setName("OverlapPenalty");
        influenceSpring2.add(baseTextField);

        baseTextField = new JTextField(5);
        influenceSpring2.add(new JLabel(client.moneyOrFluMessage(false, true, -1) + " Per Army:",
              SwingConstants.TRAILING));
        baseTextField.setToolTipText("Base amount of " +
                                           client.moneyOrFluMessage(false, false, -1) +
                                           " given for each army");
        baseTextField.setName("BaseInfluence");
        influenceSpring2.add(baseTextField);

        SpringLayoutHelper.setupSpringGrid(influenceSpring2, 2);

        // springs are it for now. if CBoxes come later, stick them in the box
        // =)
        add(influenceBoxPanel);
    }

}
