/*
 * Copyright (C) 2027 The MegaMek Team. All Rights Reserved.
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

package mekwars.common.gui.panels;

import java.awt.Component;
import java.awt.Font;
import java.io.Serial;
import javax.swing.BoxLayout;
import javax.swing.JLabel;
import javax.swing.JPanel;

import mekwars.common.gui.WindowParts;

/** A small box with one value of the player, such as the money, and the name of the value above it. */
class StatTile extends JPanel {
    @Serial
    private static final long serialVersionUID = 1L;
    private static final int PADDING = 5;

    private final JLabel valueLabel = new JLabel(" ");

    /** @param name the name of the value */
    StatTile(String name) {
        setLayout(new BoxLayout(this, BoxLayout.Y_AXIS));
        setBorder(WindowParts.createFrame(PADDING));
        JLabel nameLabel = WindowParts.createNote(name);
        valueLabel.setFont(valueLabel.getFont().deriveFont(Font.BOLD));
        for (JLabel label : new JLabel[] { nameLabel, valueLabel }) {
            label.setAlignmentX(Component.LEFT_ALIGNMENT);
            add(label);
        }
    }

    /** @param value the value that the tile shows from now on */
    void setValue(String value) {
        valueLabel.setText(value);
    }

    String getValue() {
        return valueLabel.getText();
    }
}
