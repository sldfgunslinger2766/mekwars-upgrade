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
 * MekWars - Copyright (C) 2018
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
import javax.swing.BorderFactory;
import javax.swing.JCheckBox;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTextField;
import javax.swing.SpringLayout;
import javax.swing.SwingConstants;
import javax.swing.border.BevelBorder;

import mekwars.common.VerticalLayout;
import mekwars.common.util.SpringLayoutHelper;

/**
 *
 * @author Spork
 *       <p>
 *       A JPanel where we configure everything having to do with the tracker.  Currently only recreating the old
 *       tracker information.  Next step is to add HPGNet capabilities
 *
 */
public class TrackerPanel extends JPanel {
    private static final ResourceBundle MESSAGES =
          ResourceBundle.getBundle("mekwars.admin.dialog.serverConfigDialogs.TrackerPanel");

    @Serial
    private static final long serialVersionUID = -4629994177197981829L;

    public TrackerPanel(String uuid) {
        super();
        init(uuid);
    }

    private void init(String uuid) {

        setLayout(new VerticalLayout(5, VerticalLayout.CENTER, VerticalLayout.TOP));

        String description = "<HTML>The tracker information has been moved out of serverdata.txt and into<br />"
                                   +
                                   "campaignconfig.txt, allowing us to edit it while the server is running.<br /><br />"
                                   +
                                   "The UUID is system-generated. If you have copied your server from one already listed<br />"
                                   +
                                   "on the tracker, please regenerate the UUID, or you will over-write the information <br />"
                                   +
                                   "for the other server.</HTML>";

        JPanel descPanel = new JPanel();
        JPanel uuidPanel = new JPanel();
        JPanel detailsPanel = new JPanel();

        descPanel.add(new JLabel(description));
        descPanel.setBorder(BorderFactory.createBevelBorder(BevelBorder.RAISED));

        uuidPanel.setLayout(new VerticalLayout());
        uuidPanel.add(new JLabel(" "));
        uuidPanel.add(new JLabel("UUID: " + uuid));

        JCheckBox baseCheckBox = new JCheckBox(MESSAGES.getString("regenerate"));
        baseCheckBox.setName("TrackerResetUUID");
        uuidPanel.add(baseCheckBox);

        detailsPanel.setLayout(new VerticalLayout());

        baseCheckBox = new JCheckBox(MESSAGES.getString("registerThisServerOnTheTracker"));
        baseCheckBox.setName("UseTracker");
        detailsPanel.add(baseCheckBox);

        JPanel panel1 = new JPanel(new SpringLayout());

        JTextField baseTextField = new JTextField(30);
        baseTextField.setName("ServerName");
        baseTextField.setToolTipText(
              MESSAGES.getString("theServerSNameThisWill.toolTip"));
        panel1.add(new JLabel(MESSAGES.getString("serverName"), SwingConstants.TRAILING));
        panel1.add(baseTextField);

        baseTextField = new JTextField(30);
        baseTextField.setName("TrackerAddress");
        baseTextField.setToolTipText(
              MESSAGES.getString("theTrackerSIpAddressOr.toolTip"));
        panel1.add(new JLabel(MESSAGES.getString("trackerAddress"), SwingConstants.TRAILING));
        panel1.add(baseTextField);

        baseTextField = new JTextField(30);
        baseTextField.setName("TrackerLink");
        baseTextField.setToolTipText(MESSAGES.getString("linkToYourServerWhereUsers.toolTip"));
        panel1.add(new JLabel(MESSAGES.getString("trackerLink"), SwingConstants.TRAILING));
        panel1.add(baseTextField);

        baseTextField = new JTextField(30);
        baseTextField.setName("TrackerDesc");
        baseTextField.setToolTipText(MESSAGES.getString("briefDescriptionOfYourServer.toolTip"));
        panel1.add(new JLabel(MESSAGES.getString("description"), SwingConstants.TRAILING));
        panel1.add(baseTextField);

        SpringLayoutHelper.setupSpringGrid(panel1, 2);
        detailsPanel.add(panel1);

        add(new JLabel(" "));
        add(descPanel);
        add(uuidPanel);
        add(detailsPanel);
    }
}
