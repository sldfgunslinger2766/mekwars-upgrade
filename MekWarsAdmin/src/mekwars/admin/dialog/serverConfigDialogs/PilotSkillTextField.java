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

import java.awt.Dimension;
import java.io.Serial;

import javax.swing.JTextField;
import javax.swing.text.Document;

import mekwars.common.util.SpringLayoutHelper;

/**
 * A small text field for a setting of pilot skills.
 */
public class PilotSkillTextField extends JTextField {

    @Serial
    private static final long serialVersionUID = -312611296349397491L;

    public PilotSkillTextField() {
        // TODO Auto-generated constructor stub
    }

    public PilotSkillTextField(String text) {
        super(text);
        // TODO Auto-generated constructor stub
    }

    public PilotSkillTextField(int columns) {
        super(columns);
        Dimension fieldSize = SpringLayoutHelper.getTextFieldSize(4);
        this.setMaximumSize(fieldSize);
        this.setPreferredSize(fieldSize);
    }

    public PilotSkillTextField(String text, int columns) {
        super(text, columns);
        // TODO Auto-generated constructor stub
    }

    public PilotSkillTextField(Document doc, String text, int columns) {
        super(doc, text, columns);
        // TODO Auto-generated constructor stub
    }

    public PilotSkillTextField(int columns, Dimension fieldSize) {
        super(columns);
        this.setMaximumSize(fieldSize);
        this.setPreferredSize(fieldSize);
    }
}
