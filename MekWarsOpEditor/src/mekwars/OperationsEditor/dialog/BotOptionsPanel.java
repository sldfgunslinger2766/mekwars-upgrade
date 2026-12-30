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

package mekwars.OperationsEditor.dialog;

import java.util.ResourceBundle;
import javax.swing.JCheckBox;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTextField;

import mekwars.common.VerticalLayout;
import mekwars.common.campaign.operations.BotSurrenderRule;

/**
 * How battles with bots end in an operation. The dialog loads and saves the settings by the names of the fields.
 */
class BotOptionsPanel extends JPanel {
    private static final ResourceBundle MESSAGES =
          ResourceBundle.getBundle("mekwars.OperationsEditor.dialog.BotOptionsPanel");
    private static final int FIELD_WIDTH = 5;

    BotOptionsPanel() {
        super(new VerticalLayout());
        JTextField rounds = new JTextField(FIELD_WIDTH);
        rounds.setName(BotSurrenderRule.KEY);
        rounds.setToolTipText(MESSAGES.getString("BotMinimumRounds.toolTip"));
        JLabel label = new JLabel(MESSAGES.getString("BotMinimumRounds.label"));
        label.setLabelFor(rounds);
        JPanel row = new JPanel();
        row.add(label);
        row.add(rounds);
        add(row);

        JCheckBox leaving = new JCheckBox(MESSAGES.getString("LeaveBotBattleAllowed.label"));
        leaving.setName("LeaveBotBattleAllowed");
        leaving.setToolTipText(MESSAGES.getString("LeaveBotBattleAllowed.toolTip"));
        JPanel secondRow = new JPanel();
        secondRow.add(leaving);
        add(secondRow);
    }
}
