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

import java.util.ResourceBundle;
import javax.swing.BorderFactory;
import javax.swing.JCheckBox;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTextField;
import javax.swing.SpringLayout;
import javax.swing.SwingConstants;

import mekwars.common.VerticalLayout;
import mekwars.common.util.SpringLayoutHelper;

/**
 * The settings of the bot players that defend their faction, and of the turn timer.
 */
public class BotPlayerPanel extends JPanel {
    private static final ResourceBundle MESSAGES =
          ResourceBundle.getBundle("mekwars.admin.dialog.serverConfigDialogs.BotPlayerPanel");
    private static final int COLUMNS = 2;
    private static final int FIELD_WIDTH = 12;

    /** Creates the pane. The dialog fills in the settings by the names of the fields. */
    public BotPlayerPanel() {
        JPanel left = new JPanel(new VerticalLayout());
        left.add(createGroup("general.title",
              createCheckBox("BotDefenseEnabled"),
              createTextFields("BotPlayersPerFaction")));
        left.add(createGroup("bots.title", createTextFields("BotType", "BotBehavior", "BotMinimumRounds")));
        left.add(createGroup("when.title",
              createCheckBox("BotDefendsAfterTimeout"),
              createTextFields("BotDefenseDelay"),
              createCheckBox("BotDefendsWithoutOpponents"),
              createCheckBox("BotAttackerMayChoose"),
              createTextFields("BotOnlyOperations")));
        left.add(createGroup("timer.title",
              createCheckBox("UseTurnTimer"),
              createCheckBox("TurnTimerOnlyWithBots"),
              createTextFields("TurnTimerTargeting", "TurnTimerMovement", "TurnTimerFiring", "TurnTimerPhysical"),
              createCheckBox("TurnTimerAllowExtension")));

        JPanel right = new JPanel(new VerticalLayout());
        right.add(createGroup("force.title",
              createTextFields("BotForceBVPercent", "BotForceBVTolerance", "BotUnitTypes", "BotGunnery",
                    "BotPiloting"),
              createCheckBox("BotHiddenUnits"),
              createTextFields("BotHiddenUnitsPercent")));
        right.add(createGroup("rewards.title",
              createTextFields("BotPayPercent", "BotXPPercent", "BotInfluencePercent"),
              createCheckBox("BotAllowSalvage"),
              createCheckBox("BotNoDamage")));
        right.add(createGroup("host.title",
              createTextFields("BotHostMode", "BotContainerCommand", "BotHostAddress", "BotHostPorts", "BotMaxHosts",
                    "BotHostMemory", "BotHostStartTimeout", "BotHostJoinTimeout")));
        add(left);
        add(right);
    }

    private static JPanel createGroup(String titleKey, JPanel... rows) {
        JPanel group = new JPanel(new VerticalLayout());
        group.setBorder(BorderFactory.createTitledBorder(MESSAGES.getString(titleKey)));
        for (JPanel row : rows) {
            group.add(row);
        }
        return group;
    }

    private static JPanel createCheckBox(String key) {
        JCheckBox checkBox = new JCheckBox(MESSAGES.getString(key + ".label"));
        checkBox.setToolTipText(MESSAGES.getString(key + ".toolTip"));
        checkBox.setName(key);
        JPanel row = new JPanel();
        row.add(checkBox);
        return row;
    }

    private static JPanel createTextFields(String... keys) {
        JPanel grid = new JPanel(new SpringLayout());
        for (String key : keys) {
            JTextField field = new JTextField(FIELD_WIDTH);
            field.setToolTipText(MESSAGES.getString(key + ".toolTip"));
            field.setName(key);
            JLabel label = new JLabel(MESSAGES.getString(key + ".label"), SwingConstants.TRAILING);
            label.setLabelFor(field);
            grid.add(label);
            grid.add(field);
        }
        SpringLayoutHelper.setupSpringGrid(grid, COLUMNS);
        return grid;
    }
}
