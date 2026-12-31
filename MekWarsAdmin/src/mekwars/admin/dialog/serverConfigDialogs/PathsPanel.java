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
 * The part of the server settings for the places of files, such as rankings and news.
 */
public class PathsPanel extends JPanel {
    private static final ResourceBundle MESSAGES =
          ResourceBundle.getBundle("mekwars.admin.dialog.serverConfigDialogs.PathsPanel");

    /**
     *
     */
    @Serial
    private static final long serialVersionUID = 5411927593664279713L;

    public PathsPanel() {

        JPanel pathsBox = new JPanel();
        pathsBox.setLayout(new BoxLayout(pathsBox, BoxLayout.Y_AXIS));

        // and a sub panel to put a spring layout into.
        JPanel pathsSubPanel = new JPanel(new SpringLayout());

        JTextField baseTextField = new JTextField(5);

        pathsSubPanel.add(new JLabel(MESSAGES.getString("eloRankingPath"), SwingConstants.TRAILING));
        baseTextField.setToolTipText(MESSAGES.getString("pathToRankingHtm.toolTip"));
        baseTextField.setName("RankingPath");
        pathsSubPanel.add(baseTextField);

        baseTextField = new JTextField(5);
        pathsSubPanel.add(new JLabel(MESSAGES.getString("expRankingPath"), SwingConstants.TRAILING));
        baseTextField.setToolTipText(MESSAGES.getString("pathToExprankingHtm.toolTip"));
        baseTextField.setName("EXPRankingPath");
        pathsSubPanel.add(baseTextField);

        baseTextField = new JTextField(5);
        pathsSubPanel.add(new JLabel(MESSAGES.getString("newsPath"), SwingConstants.TRAILING));
        baseTextField.setToolTipText(MESSAGES.getString("pathToNewsRdfNewsFeed.toolTip"));
        baseTextField.setName("NewsPath");
        pathsSubPanel.add(baseTextField);

        baseTextField = new JTextField(5);
        pathsSubPanel.add(new JLabel(MESSAGES.getString("newsUrl"), SwingConstants.TRAILING));
        baseTextField.setToolTipText(MESSAGES.getString("urlToNewsRdf.toolTip"));
        baseTextField.setName("NewsURL");
        pathsSubPanel.add(baseTextField);

        baseTextField = new JTextField(5);
        pathsSubPanel.add(new JLabel(MESSAGES.getString("houseRankPath"), SwingConstants.TRAILING));
        baseTextField.setToolTipText(MESSAGES.getString("pathToHouseRankingFile.toolTip"));
        baseTextField.setName("HouseRankPath");
        pathsSubPanel.add(baseTextField);

        baseTextField = new JTextField(5);
        pathsSubPanel.add(new JLabel(MESSAGES.getString("xmlPlanetPath"), SwingConstants.TRAILING));
        baseTextField.setToolTipText(MESSAGES.getString("pathToUpToDateDynplanets.toolTip"));
        baseTextField.setName("XMLPlanetPath");
        pathsSubPanel.add(baseTextField);

        baseTextField = new JTextField(5);
        pathsSubPanel.add(new JLabel(MESSAGES.getString("mechstatPath"), SwingConstants.TRAILING));
        baseTextField.setToolTipText(MESSAGES.getString("pathToMechstatsHtm.toolTip"));
        baseTextField.setName("MechstatPath");
        pathsSubPanel.add(baseTextField);

        baseTextField = new JTextField(5);
        pathsSubPanel.add(new JLabel(MESSAGES.getString("htmlWhoPath"), SwingConstants.TRAILING));
        baseTextField.setToolTipText(MESSAGES.getString("pathToWhoHtml.toolTip"));
        baseTextField.setName("HTMLWhoPath");
        pathsSubPanel.add(baseTextField);


        //        baseTextField = new JTextField();
        //        pathsSubPanel.add(new JLabel("Discord Webhook Address", SwingConstants.TRAILING));
        //        baseTextField.setToolTipText("Address for the webhook to which game results and such should be sent.");
        //        baseTextField.setName("DiscordWebHookAddress");
        //        pathsSubPanel.add(baseTextField);

        // do the spring layout.
        SpringLayoutHelper.setupSpringGrid(pathsSubPanel, 2);

        // add to the main panel.
        pathsBox.add(pathsSubPanel);

        // thats all the path naming options. put the HTML CBox here, as it
        // was in the old UI, for now. Should be moved eventually.
        JCheckBox baseCheckBox = new JCheckBox(MESSAGES.getString("enableHtmlOutput"));

        baseCheckBox.setToolTipText(MESSAGES.getString("uncheckToDisableHtmlOutputRanking.toolTip"));
        baseCheckBox.setName("HTMLOUTPUT");
        pathsBox.add(baseCheckBox);

        //        BaseCheckBox = new JCheckBox("Enable Discord Integration");
        //        BaseCheckBox.setName("DiscordEnable");
        //        BaseCheckBox.setToolTipText("Enable rankings and game output to be sent to a Discord channel");
        //        pathsBox.add(BaseCheckBox);

        this.add(pathsBox);
    }
}
