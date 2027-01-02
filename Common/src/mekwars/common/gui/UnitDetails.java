/*
 * Copyright (C) 2026-2027 The MegaMek Team. All Rights Reserved.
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
package mekwars.common.gui;

import java.awt.Component;
import java.awt.Container;
import javax.swing.JButton;
import javax.swing.JFrame;

import jakarta.annotation.Nullable;
import megamek.client.ui.dialogs.unitSelectorDialogs.EntityReadoutDialog;
import megamek.client.ui.dialogs.unitSelectorDialogs.EntityReadoutPanel;
import megamek.common.units.Crew;
import megamek.common.units.Entity;
import mekwars.common.I18N.I18NMessages;

/**
 * Opens the window with the values of a unit. It is MegaMek's readout with the summary, the technical readout, the Alpha
 * Strike card and more. Unlike the unit display of a running game, it does not need a game.
 */
public final class UnitDetails {
    private static final I18NMessages MESSAGES = new I18NMessages(UnitDetails.class);

    private UnitDetails() {}

    /**
     * Shows a unit without its pilot.
     *
     * @param owner the window in front of which the new one opens, or {@code null} for none
     * @param unit  the unit, with the damage it has
     */
    public static void show(@Nullable JFrame owner, Entity unit) {
        open(owner, unit, unit.getShortNameRaw());
    }

    /**
     * Shows a unit and, in the title of the window, its pilot.
     *
     * @param owner the window in front of which the new one opens, or {@code null} for none
     * @param unit  the unit, with its pilot and the damage it has
     */
    public static void showWithPilot(@Nullable JFrame owner, Entity unit) {
        open(owner, unit, getTitleWithPilot(unit));
    }

    private static void open(@Nullable JFrame owner, Entity unit, String title) {
        unit.loadAllWeapons();
        EntityReadoutDialog dialog = new EntityReadoutDialog(owner, unit);
        dialog.setTitle(title);
        hideUselessArrows(dialog.getContentPane(), false);
        dialog.setVisible(true);
    }

    /**
     * The window has arrows for the pictures of the unit. They only work if there are several pictures, but are always there,
     * also in the middle of an empty window.
     *
     * @param container   the window, or a part of it
     * @param isInReadout {@code true} if the container belongs to the panel with the arrows
     */
    static void hideUselessArrows(Container container, boolean isInReadout) {
        for (Component part : container.getComponents()) {
            if (isInReadout && (part instanceof JButton button)
                      && (button.getText().equals("<") || button.getText().equals(">"))) {
                button.setVisible(button.isEnabled());
                // the pictures are found later
                button.addPropertyChangeListener("enabled", event -> button.setVisible(button.isEnabled()));
            } else if (part instanceof Container inner) {
                hideUselessArrows(inner, isInReadout || (part instanceof EntityReadoutPanel));
            }
        }
    }

    /**
     * @param unit a unit with or without a pilot
     *
     * @return the name of the unit, and the name and skills of the pilot as far as they are known
     */
    static String getTitleWithPilot(Entity unit) {
        Crew pilot = unit.getCrew();
        String unitName = unit.getShortNameRaw();
        // units without a pilot have one with the skills 99
        if ((pilot == null) || (pilot.getGunnery() > Crew.MAX_SKILL)) {
            return unitName;
        }
        String key = pilot.getName().isBlank() ? "titleWithSkills" : "titleWithPilot";
        return MESSAGES.getString(key, unitName, pilot.getName(), pilot.getSkillsAsString(false));
    }
}
