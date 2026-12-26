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
import javax.swing.SpringLayout;
import javax.swing.SwingConstants;

import mekwars.common.VerticalLayout;
import mekwars.common.util.SpringLayoutHelper;

/**
 * The times that an operation gives players for a turn in MegaMek. The dialog loads and saves the settings by the names
 * of the fields.
 */
class TurnTimerPanel extends JPanel {
    private static final ResourceBundle MESSAGES =
          ResourceBundle.getBundle("mekwars.OperationsEditor.dialog.TurnTimerPanel");
    private static final int COLUMNS = 2;
    private static final int FIELD_WIDTH = 5;

    TurnTimerPanel() {
        JPanel times = new JPanel(new SpringLayout());
        addTime(times, "TurnTimerTargeting");
        addTime(times, "TurnTimerMovement");
        addTime(times, "TurnTimerFiring");
        addTime(times, "TurnTimerPhysical");
        SpringLayoutHelper.setupSpringGrid(times, COLUMNS);

        JPanel box = new JPanel(new VerticalLayout());
        box.add(createCheckBox("UseOperationTurnTimer"));
        box.add(times);
        box.add(createCheckBox("TurnTimerAllowExtension"));
        add(box);
    }

    /**
     * @return the title of the tab
     */
    static String getTitle() {
        return MESSAGES.getString("title");
    }

    /**
     * @return the tool tip of the tab
     */
    static String getDescription() {
        return MESSAGES.getString("toolTip");
    }

    private static void addTime(JPanel grid, String key) {
        JTextField field = new JTextField(FIELD_WIDTH);
        field.setName(key);
        field.setToolTipText(MESSAGES.getString(key + ".toolTip"));
        JLabel label = new JLabel(MESSAGES.getString(key + ".label"), SwingConstants.TRAILING);
        label.setLabelFor(field);
        grid.add(label);
        grid.add(field);
    }

    private static JCheckBox createCheckBox(String key) {
        JCheckBox checkBox = new JCheckBox(MESSAGES.getString(key + ".label"));
        checkBox.setName(key);
        checkBox.setToolTipText(MESSAGES.getString(key + ".toolTip"));
        return checkBox;
    }
}
