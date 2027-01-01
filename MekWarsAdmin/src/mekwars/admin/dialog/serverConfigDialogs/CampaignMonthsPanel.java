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

import java.util.List;
import java.util.ResourceBundle;
import javax.swing.JCheckBox;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTextField;

import mekwars.common.VerticalLayout;
import mekwars.common.chaos.ChaosValue;

/**
 * The settings of the campaign months of the players.
 */
public class CampaignMonthsPanel extends JPanel {
    private static final ResourceBundle MESSAGES =
          ResourceBundle.getBundle("mekwars.admin.dialog.serverConfigDialogs.CampaignMonthsPanel");

    private static final String BATTLES = "BattlesPerMonth";

    /** Creates the pane. The dialog fills in the settings by the names of the fields. */
    public CampaignMonthsPanel() {
        JPanel rows = new JPanel(new VerticalLayout());
        for (String key : List.of("UseCampaignMonths", "AllowSittingOut")) {
            JCheckBox checkBox = new JCheckBox(MESSAGES.getString(key + ".label"));
            checkBox.setToolTipText(MESSAGES.getString(key + ".toolTip"));
            checkBox.setName(key);
            rows.add(checkBox);
        }
        rows.add(createBattlesRow());
        add(rows);
    }

    /** The number is in a hidden text field, because the dialog knows only these. */
    private static JPanel createBattlesRow() {
        JTextField field = new JTextField();
        field.setName(BATTLES);
        field.setVisible(false);
        SettingSpinner spinner = new SettingSpinner(ChaosValue.BATTLES_PER_MONTH, "1", field, "");
        spinner.setToolTipText(MESSAGES.getString(BATTLES + ".toolTip"));
        JLabel label = new JLabel(MESSAGES.getString(BATTLES + ".label"));
        label.setToolTipText(spinner.getToolTipText());
        JPanel row = new JPanel();
        row.add(label);
        row.add(spinner);
        row.add(field);
        return row;
    }
}
