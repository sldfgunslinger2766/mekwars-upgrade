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
import javax.swing.BorderFactory;
import javax.swing.JCheckBox;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTextField;
import javax.swing.SwingConstants;

import mekwars.common.VerticalLayout;


/**
 *
 * @author Salient - contains link area options options
 */
public class FreeBuildPanel extends JPanel {
    private static final ResourceBundle MESSAGES =
          ResourceBundle.getBundle("mekwars.admin.dialog.serverConfigDialogs.FreeBuildPanel");

    @Serial
    private static final long serialVersionUID = -4626004177199981829L;

    public FreeBuildPanel() {
        super();

        setLayout(new VerticalLayout(5, VerticalLayout.CENTER, VerticalLayout.TOP));

        String description =
              "<HTML>Free build allows for several things. It can be used to allow SOL to pick whatever units<br>"
                    +
                    " they want from either a defined build table OR all tables. Also post defection free build can " +
                    "be enabled.<br>"
                    +
                    " This will allow for the player to build from the house table. A limit of how many free meks can be set.<br>"
                    +
                    " For example, if you want to let the players hand pick their starting force, this will allow that.<br>";

        JPanel panel0 = new JPanel();
        JPanel panel1 = new JPanel();
        JPanel panel2 = new JPanel();
        JPanel panel3 = new JPanel();
        JPanel panel3a = new JPanel();
        JPanel panel3b = new JPanel();

        panel0.setBorder(BorderFactory.createTitledBorder(MESSAGES.getString("freeBuild.title")));

        panel0.add(new JLabel(description));

        panel1.setBorder(BorderFactory.createTitledBorder(MESSAGES.getString("solFreeBuild.title")));

        JCheckBox baseCheckBox = new JCheckBox(MESSAGES.getString("allowSolFreeBuild"));
        baseCheckBox.setToolTipText(
              MESSAGES.getString("allowsNewPlayersToCreateTheir.toolTip"));
        baseCheckBox.setName("Sol_FreeBuild");
        panel1.add(baseCheckBox);

        baseCheckBox = new JCheckBox(MESSAGES.getString("useAllTables"));
        baseCheckBox.setToolTipText(
              MESSAGES.getString("letsSolPlayersBuildFromAll.toolTip"));
        baseCheckBox.setName("Sol_FreeBuild_UseAll");
        panel1.add(baseCheckBox);

        JTextField baseTextField = new JTextField(30);
        panel1.add(new JLabel(MESSAGES.getString("buildTableName"), SwingConstants.TRAILING));
        baseTextField.setToolTipText(
              MESSAGES.getString("setNameOfBuildTableFor.toolTip"));
        baseTextField.setName("Sol_FreeBuild_BuildTable");
        panel1.add(baseTextField);

        baseTextField = new JTextField(5);
        panel1.add(new JLabel(MESSAGES.getString("buildLimit"), SwingConstants.TRAILING));
        baseTextField.setToolTipText(
              MESSAGES.getString("howManyUnitsArePlayersAllowed.toolTip"));
        baseTextField.setName("FreeBuild_Limit");
        panel1.add(baseTextField);

        panel2.setBorder(BorderFactory.createTitledBorder(MESSAGES.getString("postDefectionFreeBuild.title")));

        baseCheckBox = new JCheckBox(MESSAGES.getString("allowFreeBuildPostDefection"));
        baseCheckBox.setToolTipText(
              MESSAGES.getString("setThisIfYouWantPlayers.toolTip"));
        baseCheckBox.setName("FreeBuild_PostDefection");
        panel2.add(baseCheckBox);

        baseCheckBox = new JCheckBox(MESSAGES.getString("limitPostDefectionOnly"));
        baseCheckBox.setToolTipText(
              MESSAGES.getString("setThisIfYouWantSol.toolTip"));
        baseCheckBox.setName("FreeBuild_LimitPostDefOnly");
        panel2.add(baseCheckBox);

        panel3.setBorder(BorderFactory.createTitledBorder(MESSAGES.getString("miscOptions.title")));
        panel3.setLayout(new VerticalLayout(5, VerticalLayout.CENTER, VerticalLayout.TOP));

        baseCheckBox = new JCheckBox(MESSAGES.getString("enforceTokenUsageBeforeGoingActive"));
        baseCheckBox.setToolTipText(
              MESSAGES.getString("setThisIfYouWantTo.toolTip"));
        baseCheckBox.setName("FreeBuild_LimitGoActive");
        panel3a.add(baseCheckBox);

        baseCheckBox = new JCheckBox(MESSAGES.getString("allowDupes"));
        baseCheckBox.setToolTipText(MESSAGES.getString("canOnlyCreate1OfEach.toolTip"));
        baseCheckBox.setName("FreeBuild_AllowDuplicates");
        panel3a.add(baseCheckBox);

        baseCheckBox = new JCheckBox(MESSAGES.getString("useDupeLimits"));
        baseCheckBox.setToolTipText(MESSAGES.getString("setHowManyDupesAreAllowed.toolTip"));
        baseCheckBox.setName("FreeBuild_DupeLimits");
        panel3a.add(baseCheckBox);

        panel3b.add(new JLabel(MESSAGES.getString("dupeLimits"), SwingConstants.TRAILING));

        baseTextField = new JTextField(5);
        panel3b.add(new JLabel(MESSAGES.getString("meks"), SwingConstants.TRAILING));
        baseTextField.setToolTipText(
              MESSAGES.getString("1ForNoLimitNumberOf.toolTip"));
        baseTextField.setName("FreeBuild_NumOfDuplicateMeks");
        panel3b.add(baseTextField);

        baseTextField = new JTextField(5);
        panel3b.add(new JLabel(MESSAGES.getString("vees"), SwingConstants.TRAILING));
        baseTextField.setToolTipText(
              MESSAGES.getString("1ForNoLimitNumberOf.toolTip2"));
        baseTextField.setName("FreeBuild_NumOfDuplicateVees");
        panel3b.add(baseTextField);

        baseTextField = new JTextField(5);
        panel3b.add(new JLabel(MESSAGES.getString("inf"), SwingConstants.TRAILING));
        baseTextField.setToolTipText(
              MESSAGES.getString("1ForNoLimitNumberOf.toolTip3"));
        baseTextField.setName("FreeBuild_NumOfDuplicateInf");
        panel3b.add(baseTextField);

        baseTextField = new JTextField(5);
        panel3b.add(new JLabel(MESSAGES.getString("ba"), SwingConstants.TRAILING));
        baseTextField.setToolTipText(
              MESSAGES.getString("1ForNoLimitNumberOf.toolTip4"));
        baseTextField.setName("FreeBuild_NumOfDuplicateBA");
        panel3b.add(baseTextField);

        baseTextField = new JTextField(5);
        panel3b.add(new JLabel(MESSAGES.getString("aero"), SwingConstants.TRAILING));
        baseTextField.setToolTipText(
              MESSAGES.getString("1ForNoLimitNumberOf.toolTip5"));
        baseTextField.setName("FreeBuild_NumOfDuplicateAero");
        panel3b.add(baseTextField);

        panel3.add(panel3a);
        panel3.add(panel3b);

        add(panel0);
        add(panel1);
        add(panel2);
        add(panel3);

    }
}
