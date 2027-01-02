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

package mekwars.common.gui;

import java.util.Locale;
import java.util.ResourceBundle;

import jakarta.annotation.Nullable;

/** The looks of the client that a player can choose. */
public enum WindowStyle {
    /** Dark with one main color, like the newer windows of MekHQ. The player chooses the {@link WindowColor}. */
    CONSOLE,
    /** Like the main window of MekHQ, in the colors of the theme that the player has chosen. */
    CLASSIC;

    /** The setting of the client with the name of the style. */
    public static final String SETTING = "WINDOW_STYLE";

    private static final ResourceBundle MESSAGES = ResourceBundle.getBundle("mekwars.common.gui.WindowStyle");

    /**
     * @param setting the saved name of a style, in any case
     *
     * @return the style; {@link #CONSOLE}, the default, if there is none with this name
     */
    public static WindowStyle parse(@Nullable String setting) {
        return ((setting != null) && setting.strip().equalsIgnoreCase(CLASSIC.name())) ? CLASSIC : CONSOLE;
    }

    /** @return the name of this style in the settings of the client */
    public String getSettingValue() {
        return name().toLowerCase(Locale.ROOT);
    }

    /** @return the name that the player sees */
    @Override
    public String toString() {
        return MESSAGES.getString(name());
    }
}
