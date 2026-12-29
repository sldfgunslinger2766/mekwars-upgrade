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

import java.awt.CardLayout;
import java.awt.Dimension;
import java.io.Serial;
import java.util.ResourceBundle;
import javax.swing.BorderFactory;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.SpringLayout;
import javax.swing.SwingConstants;

import mekwars.common.VerticalLayout;
import mekwars.common.campaign.clientutils.protocol.IClient;
import mekwars.common.util.SpringLayoutHelper;

/**
 * @author jtighe
 * @author Spork
 */
public class PilotSkillsCardPanel extends JPanel {
    private static final ResourceBundle MESSAGES =
          ResourceBundle.getBundle("mekwars.admin.dialog.serverConfigDialogs.PilotSkillsCardPanel");

    @Serial
    private static final long serialVersionUID = -841047215777559815L;

    public PilotSkillsCardPanel(IClient client) {
        super();

        JPanel topPanel = new JPanel();
        final JPanel bottomPanel = new JPanel();
        final CardLayout cl = new CardLayout();
        JPanel firstCard = new JPanel();
        JPanel secondCard = new JPanel();
        JPanel bannedWSWeaponsSpring = new JPanel(new SpringLayout());

        PilotSkillTextField baseTextField = new PilotSkillTextField(50, new Dimension(50, 20));
        bannedWSWeaponsSpring.add(new JLabel(MESSAGES.getString("bannedWsWeapons"), SwingConstants.TRAILING));
        baseTextField.setToolTipText(
              MESSAGES.getString("addWhatWeaponsYouDoNot.toolTip"));
        baseTextField.setName("BannedWSWeapons");
        bannedWSWeaponsSpring.add(baseTextField);

        SpringLayoutHelper.setupSpringGrid(bannedWSWeaponsSpring, 2);

        firstCard.add(new PilotSkillChancesPanel(client));
        secondCard.add(bannedWSWeaponsSpring);
        secondCard.add(new PilotSkillsModPanel());

        secondCard.setLayout(new VerticalLayout());

        bottomPanel.setLayout(cl);
        bottomPanel.add(firstCard, "1");
        bottomPanel.add(secondCard, "2");

        setLayout(new VerticalLayout());

        JButton skillsButton = new JButton(MESSAGES.getString("skillChances"));
        skillsButton.addActionListener(e -> cl.first(bottomPanel));

        JButton otherButton = new JButton(MESSAGES.getString("other"));
        otherButton.addActionListener(e -> cl.last(bottomPanel));

        topPanel.add(skillsButton);
        topPanel.add(otherButton);
        topPanel.setBorder(BorderFactory.createEtchedBorder());

        add(topPanel);
        add(bottomPanel);
    }

}
