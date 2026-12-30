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
 * Original author - Spork (billypinhead@users.sourceforge.net)
 *
 * This program is free software; you can redistribute it and/or modify it
 * under the terms of the GNU General Public License as published by the Free
 * Software Foundation; either version 2 of the License, or (at your option)
 * any later version.
 *
 * This program is distributed in the hope that it will be useful, but
 * WITHOUT ANY WARRANTY; without even the implied warranty of MERCHANTABILITY
 * or FITNESS FOR A PARTICULAR PURPOSE. See the GNU General Public License
 * for more details.
 */

package mekwars.admin.dialog.serverConfigDialogs;

import java.awt.Dimension;
import java.io.Serial;
import java.util.ResourceBundle;
import javax.swing.BorderFactory;
import javax.swing.JCheckBox;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTextField;

import mekwars.common.VerticalLayout;

/**
 * The part of the server settings that change the pay for a battle, depending on the ELO ratings or the experience of
 * the players.
 */
public class PayoutModPanel extends JPanel {
    private static final ResourceBundle MESSAGES =
          ResourceBundle.getBundle("mekwars.admin.dialog.serverConfigDialogs.PayoutModPanel");

    @Serial
    private static final long serialVersionUID = 7388409164181746448L;
    private final int TYPE_RP = 0;
    private final int TYPE_FLU = 1;
    private final int TYPE_MONEY = 2;
    private final int TYPE_EXP = 3;
    private final int TYPE_LAND = 4;
    private final int MAX_TYPE = 4;
    int maxWidth = 0;
    private JTextField baseTextField = new JTextField(5);
    private JCheckBox baseCheckBox = new JCheckBox();

    public PayoutModPanel() {
        setLayout(new VerticalLayout());

        JPanel RPPanel = setUpPanel(new JPanel(), TYPE_RP);
        JPanel fluPanel = setUpPanel(new JPanel(), TYPE_FLU);
        JPanel moneyPanel = setUpPanel(new JPanel(), TYPE_MONEY);
        JPanel landPanel = setUpPanel(new JPanel(), TYPE_LAND);
        JPanel expPanel = setUpPanel(new JPanel(), TYPE_EXP);

        JPanel upperPanel = new JPanel();
        upperPanel.setBorder(BorderFactory.createTitledBorder(BorderFactory.createRaisedBevelBorder(), "Options"));
        upperPanel.setLayout(new VerticalLayout());

        baseCheckBox = new JCheckBox(MESSAGES.getString("modifyOpPayoutForEloDifference"));
        baseCheckBox.setName("ModifyOpPayoutByELO");
        baseCheckBox.setToolTipText(MESSAGES.getString("ifCheckedPayoutWillBeChanged.toolTip"));
        upperPanel.add(baseCheckBox);

        baseCheckBox = new JCheckBox(MESSAGES.getString("alwaysReduceLandPayout"));
        baseCheckBox.setName("AlwaysReduceLandTransfer");
        baseCheckBox.setToolTipText(MESSAGES.getString("ifCheckedLandTransferWillBe.toolTip"));
        landPanel.add(baseCheckBox);

        baseTextField = new JTextField(5);
        baseTextField.setName("ModifyOpPayoutByELO_Multiplier");
        baseTextField.setToolTipText(
              MESSAGES.getString("notReallyAMultiplierButA.toolTip"));
        upperPanel.add(new JLabel(MESSAGES.getString("payoutMultiplier")));
        upperPanel.add(baseTextField);

        upperPanel.setPreferredSize(new Dimension(Math.max(upperPanel.getPreferredSize().width,
              fluPanel.getPreferredSize().width), upperPanel.getPreferredSize().height));

        // Exp Mod panel
        JPanel expModPanel = new JPanel();
        expModPanel.setBorder(BorderFactory.createTitledBorder(BorderFactory.createRaisedBevelBorder(),
              "Experience Mod"));
        baseCheckBox = new JCheckBox(MESSAGES.getString("experienceAffectsLandExchange"));
        baseCheckBox.setName("ModifyLandExchangeByExp");
        baseCheckBox.setToolTipText(
              MESSAGES.getString("ifCheckedLandExchangeWillBe.toolTip"));
        expModPanel.add(baseCheckBox);

        expModPanel.add(new JLabel(MESSAGES.getString("base")));

        baseTextField = new JTextField(5);
        baseTextField.setName("ModifyLandExchangeByExp_Base");
        expModPanel.add(baseTextField);

        expModPanel.add(new JLabel(MESSAGES.getString("max")));

        baseTextField = new JTextField(5);
        baseTextField.setName("ModifyLandExchangeByExp_Max");
        expModPanel.add(baseTextField);

        add(upperPanel);
        add(RPPanel);
        add(fluPanel);
        add(expPanel);
        add(moneyPanel);
        add(landPanel);
        add(expModPanel);

    }

    private JPanel setUpPanel(JPanel panel, int type) {
        if (type < 0 || type > MAX_TYPE) {
            return panel;
        }

        String typeName = "";
        String ttText = switch (type) {
            case TYPE_RP -> {
                typeName = "RP";
                yield "RP";
            }
            case TYPE_FLU -> {
                typeName = "Influence";
                yield "influence";
            }
            case TYPE_MONEY -> {
                typeName = "Money";
                yield "money";
            }
            case TYPE_EXP -> {
                typeName = "Exp";
                yield "experience";
            }
            case TYPE_LAND -> {
                typeName = "Land";
                yield "land";
            }
            default -> "";
        };

        baseCheckBox = new JCheckBox(MESSAGES.getString("modifyOpPayout"));
        baseCheckBox.setName("ModifyOpPayoutByELO_" + typeName);
        baseCheckBox.setToolTipText("<html>If checked, " + ttText + " payout will be modified based on ELO</html>");
        panel.add(baseCheckBox);


        baseCheckBox = new JCheckBox(MESSAGES.getString("forHigherPlayer"));
        baseCheckBox.setName("ModifyOpPayoutByELO_" + typeName + "_Higher");
        baseCheckBox.setToolTipText(
              MESSAGES.getString("ifCheckedApplyModifiedPayoutTo.toolTip"));
        panel.add(baseCheckBox);

        baseCheckBox = new JCheckBox(MESSAGES.getString("forLowerPlayer"));
        baseCheckBox.setName("ModifyOpPayoutByELO_" + typeName + "_Lower");
        baseCheckBox.setToolTipText(
              MESSAGES.getString("ifCheckedApplyModifiedPayoutTo.toolTip2"));
        panel.add(baseCheckBox);

        baseTextField = new JTextField(5);
        baseTextField.setName("ModifyOpPayoutByELO_" + typeName + "_MinELO");
        baseTextField.setToolTipText(
              MESSAGES.getString("ifAPlayerSEloIs.toolTip"));
        panel.add(new JLabel(MESSAGES.getString("minElo")));
        panel.add(baseTextField);

        baseTextField = new JTextField(5);
        baseTextField.setName("ModifyOpPayoutByELO_" + typeName + "_MaxELO");
        baseTextField.setToolTipText(
              MESSAGES.getString("ifAPlayerSEloIs.toolTip2"));
        panel.add(new JLabel(MESSAGES.getString("maxElo")));
        panel.add(baseTextField);

        panel.setBorder(BorderFactory.createTitledBorder(BorderFactory.createRaisedBevelBorder(), typeName));

        maxWidth = Math.max(maxWidth, panel.getPreferredSize().width);

        return panel;
    }
}
