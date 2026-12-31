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
import javax.swing.BorderFactory;
import javax.swing.JCheckBox;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTextField;
import javax.swing.SwingConstants;

import mekwars.common.VerticalLayout;

/**
 * The part of the server settings for Discord, and for the files that a web site made with Django can read.
 */
public class DiscordAndDjangoPanel extends JPanel {
    private static final ResourceBundle MESSAGES =
          ResourceBundle.getBundle("mekwars.admin.dialog.serverConfigDialogs.DiscordAndDjangoPanel");

    @Serial
    private static final long serialVersionUID = -4629994177197999929L;

    public DiscordAndDjangoPanel() {
        super();
        init();
    }

    private void init() {

        setLayout(new VerticalLayout(5, VerticalLayout.CENTER, VerticalLayout.TOP));

        String desc =
              "<HTML>Discord comes with functionality allowing for creation of webhooks and bots. This section<br>"
                    +
                    "contains options regarding bots and django projects not included with the mekwars repo.<br>"
                    +
                    "django battle board repo: "
                    +
                    "<a href=\"https://github.com/salient-opensource/battle-board/\"> "
                    +
                    "https://github.com/salient-opensource/battle-board/</a></HTML>";

        String desc2 = "<HTML>!NOTE: Django battle board also requires Enable Player Data Capture (JSON) to be <br>"
                             + "enabled. See previous section above.</HTML>";

        JPanel panel0 = new JPanel();
        JPanel panel1 = new JPanel();
        JPanel panel2 = new JPanel();
        JPanel panel2a = new JPanel();
        JPanel panel2b = new JPanel();
        JPanel panel3 = new JPanel();


        panel0.add(new JLabel(desc));

        panel1.setBorder(BorderFactory.createTitledBorder(MESSAGES.getString("discordWebhooks.title")));

        JCheckBox baseCheckBox = new JCheckBox(MESSAGES.getString("enableDiscordWebhooks"));
        baseCheckBox.setName("DiscordEnable");
        baseCheckBox.setToolTipText(MESSAGES.getString("enableRankingsAndGameOutputTo.toolTip"));
        panel1.add(baseCheckBox);

        JTextField baseTextField = new JTextField(25);
        panel1.add(new JLabel(MESSAGES.getString("discordWebhookAddress"), SwingConstants.TRAILING));
        baseTextField.setToolTipText(MESSAGES.getString("addressForTheWebhookToWhich.toolTip"));
        baseTextField.setName("DiscordWebHookAddress");
        panel1.add(baseTextField);

        panel2.setLayout(new VerticalLayout(5, VerticalLayout.CENTER, VerticalLayout.TOP));
        panel2.setBorder(BorderFactory.createTitledBorder(MESSAGES.getString("discordBotOptions.title")));

        baseCheckBox = new JCheckBox(MESSAGES.getString("enablePlayerDataCaptureJson"));
        baseCheckBox.setToolTipText(
              MESSAGES.getString("thisAllowsTheSavingOfPlayer.toolTip"));
        baseCheckBox.setName("Enable_BotPlayerInfo");
        panel2a.add(baseCheckBox);


        baseCheckBox = new JCheckBox(MESSAGES.getString("enableBotChatCaptureTxt"));
        baseCheckBox.setToolTipText(MESSAGES.getString("logsAllChatToAFile.toolTip"));
        baseCheckBox.setName("Enable_Bot_Chat");
        panel2a.add(baseCheckBox);


        JLabel baseLabel = new JLabel(MESSAGES.getString("chatBufferLocation"));
        baseLabel.setHorizontalAlignment(JLabel.RIGHT);
        baseTextField = new JTextField(30);
        baseTextField.setToolTipText(
              MESSAGES.getString("locationOfFileToUseWith.toolTip"));
        baseTextField.setName("Bot_Buffer_Location");
        panel2b.add(baseLabel);
        panel2b.add(baseTextField);

        panel2.add(panel2a);
        panel2.add(panel2b);

        panel3.setBorder(BorderFactory.createTitledBorder(MESSAGES.getString("djangoBattleBoardOptions.title")));
        panel3.setLayout(new VerticalLayout(5, VerticalLayout.CENTER, VerticalLayout.TOP));

        panel3.add(new JLabel(desc2));

        baseCheckBox = new JCheckBox(MESSAGES.getString("battleSaveJson"));
        baseCheckBox.setToolTipText(
              MESSAGES.getString("savesBattlesToJsonForDjango.toolTip"));
        baseCheckBox.setName("Django_CaptureBattleAsJson");
        panel3.add(baseCheckBox);

        add(panel0);
        add(panel1);
        add(panel2);
        add(panel3);
        //add(panel4);

    }

}
