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
import javax.swing.JComboBox;
import javax.swing.JComponent;
import javax.swing.JLabel;
import javax.swing.JPanel;
import javax.swing.JTextField;

import mekwars.common.VerticalLayout;
import mekwars.common.campaign.operations.HiddenUnitsLimit;

/**
 * Lets an operation switch MegaMek's walk-on deployment and hidden units on or off, or leave them to the server, and
 * limit the hidden units. The dialog loads and saves the index of a choice by the name of the field, so the order of the choices is the format of
 * the operation files.
 */
class DeploymentOptionsPanel extends JPanel {
    private static final ResourceBundle MESSAGES =
          ResourceBundle.getBundle("mekwars.OperationsEditor.dialog.DeploymentOptionsPanel");

    private static final int FIELD_WIDTH = 6;

    DeploymentOptionsPanel() {
        super(new VerticalLayout());
        JPanel options = new JPanel();
        addField(options, "WalkOnDeployment", createChoice("choice.server", "choice.on", "choice.off"));
        addField(options, "HiddenUnits", createChoice("choice.server", "choice.on", "choice.off"));
        add(options);

        JPanel limit = new JPanel();
        // the order of HiddenUnitsLimit.Type
        addField(limit, HiddenUnitsLimit.TYPE_KEY, createChoice("limit.none", "limit.percentOfUnits",
              "limit.percentOfBattleValue", "limit.units", "limit.battleValue"));
        addField(limit, HiddenUnitsLimit.VALUE_KEY, new JTextField(FIELD_WIDTH));
        add(limit);
    }

    private static JComboBox<String> createChoice(String... keys) {
        JComboBox<String> choices = new JComboBox<>();
        for (String key : keys) {
            choices.addItem(MESSAGES.getString(key));
        }
        return choices;
    }

    private static void addField(JPanel row, String key, JComponent field) {
        field.setName(key);
        field.setToolTipText(MESSAGES.getString(key + ".toolTip"));
        JLabel label = new JLabel(MESSAGES.getString(key + ".label"));
        label.setLabelFor(field);
        row.add(label);
        row.add(field);
    }
}
