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

import mekwars.common.campaign.clientutils.protocol.IClient;
import mekwars.common.util.SpringLayoutHelper;

/**
 * @author jtighe
 * @author Spork
 */
public class TechnologyResearchPanel extends JPanel {
    private static final ResourceBundle MESSAGES =
          ResourceBundle.getBundle("mekwars.admin.dialog.serverConfigDialogs.TechnologyResearchPanel");

    @Serial
    private static final long serialVersionUID = 4491468840677110439L;

    public TechnologyResearchPanel(IClient client) {
        super();
        /*
         * Technology Research Configuration Panel Construction
         */
        JPanel masterPanel = new JPanel(new SpringLayout());

        JTextField baseTextField = new JTextField(5);
        masterPanel.add(new JLabel(MESSAGES.getString("pointsPerLevel"), SwingConstants.TRAILING));
        baseTextField.setToolTipText(
              MESSAGES.getString("totalNumberOfTechPointsA.toolTip"));
        baseTextField.setName("TechPointsNeedToLevel");
        masterPanel.add(baseTextField);

        baseTextField = new JTextField(5);
        masterPanel.add(new JLabel(client.moneyOrFluMessage(true, false, -1, false) + " Per Tech Point:",
              SwingConstants.TRAILING));
        baseTextField.setToolTipText("<HTML>Amount of " +
                                           client.moneyOrFluMessage(true, false, -1, false) +
                                           " need for 1 tech point</html>");
        baseTextField.setName("TechPointCost");
        masterPanel.add(baseTextField);

        baseTextField = new JTextField(5);
        masterPanel.add(new JLabel(client.moneyOrFluMessage(false, false, -1, false) + " Per Tech Point:",
              SwingConstants.TRAILING));
        baseTextField.setToolTipText("<HTML>Total Number of " +
                                           client.moneyOrFluMessage(false, false, -1, false) +
                                           " needed to buy 1 tech point.</html>");
        baseTextField.setName("TechPointFlu");
        masterPanel.add(baseTextField);

        baseTextField = new JTextField(5);
        masterPanel.add(new JLabel("Point " + client.moneyOrFluMessage(true, false, -1, false) + " cost mod:",
              SwingConstants.TRAILING));
        baseTextField.setToolTipText(
              MESSAGES.getString("modifierToTheCostOA.toolTip"));
        baseTextField.setName("TechLevelTechPointCostModifier");
        masterPanel.add(baseTextField);

        baseTextField = new JTextField(5);
        masterPanel.add(new JLabel("Point " + client.moneyOrFluMessage(false, false, -1, false) + " cost mod:",
              SwingConstants.TRAILING));
        baseTextField.setToolTipText(
              MESSAGES.getString("modifierToTheCostOA.toolTip"));
        baseTextField.setName("TechLevelTechPointFluModifier");
        masterPanel.add(baseTextField);

        SpringLayoutHelper.setupSpringGrid(masterPanel, 2);
        add(masterPanel);
    }

}
