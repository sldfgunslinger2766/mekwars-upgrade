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

import java.util.function.Consumer;
import javax.swing.JTextField;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;

/**
 * Connects a control with the invisible text field of a setting. The server configuration and the presets only know the
 * text field. Neither side is told about a change that it made itself.
 */
final class SettingText implements DocumentListener {
    private final JTextField field;
    private final Consumer<String> control;
    private boolean isBusy;

    /**
     * @param field   the text field
     * @param control shows a text that came from the server or from a preset
     */
    SettingText(JTextField field, Consumer<String> control) {
        this.field = field;
        this.control = control;
        field.getDocument().addDocumentListener(this);
    }

    /** Saves what the operator entered in the control. */
    void write(String text) {
        if (!isBusy) {
            isBusy = true;
            try {
                field.setText(text);
            } finally {
                isBusy = false;
            }
        }
    }

    private void read() {
        if (!isBusy) {
            isBusy = true;
            try {
                control.accept(field.getText().strip());
            } finally {
                isBusy = false;
            }
        }
    }

    @Override
    public void insertUpdate(DocumentEvent event) {
        read();
    }

    @Override
    public void removeUpdate(DocumentEvent event) {
        read();
    }

    @Override
    public void changedUpdate(DocumentEvent event) {
        read();
    }
}
