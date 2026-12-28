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
 * MekWars - Copyright (C) 2016
 *
 * Original author - Bob Eldred (billypinhead@users.sourceforge.net)
 *
 * This program is free software; you can redistribute it and/or modify it under
 * the terms of the GNU General Public License as published by the Free Software
 * Foundation; either version 2 of the License, or (at your option) any later
 * version.
 *
 * This program is distributed in the hope that it will be useful, but WITHOUT
 * FOR A PARTICULAR PURPOSE. See the GNU General Public License for more
 * details.
 */

package mekwars.admin.dialog.serverConfigDialogs;

import java.io.Serial;
import java.util.ResourceBundle;
import javax.swing.BorderFactory;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTextField;
import javax.swing.SpringLayout;
import javax.swing.SwingConstants;

import mekwars.common.util.SpringLayoutHelper;

/**
 * A JPanel for scheduled tasks.  In this panel, admins can set the frequency with which tasks will execute.
 *
 * @author Spork
 * @version 2016.10.06
 */
public class SchedulerPanel extends JPanel {
    private static final ResourceBundle MESSAGES =
          ResourceBundle.getBundle("mekwars.admin.dialog.serverConfigDialogs.SchedulerPanel");
    @Serial
    private static final long serialVersionUID = 4836798646993460609L;

    public SchedulerPanel() {
        super();
        JPanel factionsPanel;
        JPanel activityPanel;

        factionsPanel = new JPanel(new SpringLayout());
        factionsPanel.setBorder(BorderFactory.createTitledBorder(MESSAGES.getString("factions.title")));
        //factionsPanel.setLayout(new SpringLayout());

        JTextField tf = new JTextField(5);
        tf.setName("Scheduler_FactionSave");
        tf.setToolTipText(MESSAGES.getString("howOftenInSecondsFactionsSave.toolTip"));
        //label = new JLabel("Save every");
        factionsPanel.add(new JLabel(MESSAGES.getString("saveEvery"), SwingConstants.TRAILING));
        factionsPanel.add(tf);
        tf.setEnabled(false); // Not Yet Implemented

        activityPanel = new JPanel(new SpringLayout());
        activityPanel.setBorder(BorderFactory.createTitledBorder(MESSAGES.getString("playerActivity.title")));

        tf = new JTextField(5);
        tf.setName("Scheduler_PlayerActivity_flu");
        tf.setToolTipText(MESSAGES.getString("howOftenInSecondsAnActive.toolTip"));
        activityPanel.add(new JLabel(MESSAGES.getString("fluEvery"), SwingConstants.TRAILING));
        activityPanel.add(tf);

        tf = new JTextField(5);
        tf.setName("Scheduler_PlayerActivity_comps");
        tf.setToolTipText(MESSAGES.getString("howOftenInSecondsAnActive.toolTip2"));
        activityPanel.add(new JLabel(MESSAGES.getString("compsEvery"), SwingConstants.TRAILING));
        activityPanel.add(tf);

        SpringLayoutHelper.setupSpringGrid(factionsPanel, 2);
        SpringLayoutHelper.setupSpringGrid(activityPanel, 2);
        this.add(factionsPanel);
        this.add(activityPanel);

    }

}
