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

import java.awt.Color;
import java.util.Locale;
import java.util.ResourceBundle;

import jakarta.annotation.Nullable;

/** The sets of colors for states that a player can choose, also for color blind players. */
public enum StatusColors {
    STANDARD(0x52C7A0, 0xEBA642, 0xD7574F),
    /** For players who cannot tell red from green. */
    RED_GREEN(0x5F9BFF, 0xF5EB5A, 0xF57D1E),
    /** For players who cannot tell blue from yellow. */
    BLUE_YELLOW(0x46D7BE, 0xFFCDD7, 0xFF4B4B);

    /** What a color says about a unit or player. */
    public enum Meaning {
        /** Everything is as it should be. */
        GOOD,
        /** Something has to be done, or is being done. */
        WARNING,
        /** Something is badly wrong. */
        DANGER,
        /** Neither good nor bad. */
        NEUTRAL
    }

    /** The setting of the client with the name of the set. */
    public static final String SETTING = "STATUS_COLORS";

    private static final ResourceBundle MESSAGES = ResourceBundle.getBundle("mekwars.common.gui.StatusColors");

    private final Color good;
    private final Color warning;
    private final Color danger;

    StatusColors(int good, int warning, int danger) {
        this.good = new Color(good);
        this.warning = new Color(warning);
        this.danger = new Color(danger);
    }

    /**
     * @param setting the saved name of a set, in any case
     *
     * @return the set; {@link #STANDARD}, the default, if there is none with this name
     */
    public static StatusColors parse(@Nullable String setting) {
        for (StatusColors colors : values()) {
            if ((setting != null) && colors.name().equalsIgnoreCase(setting.strip())) {
                return colors;
            }
        }
        return STANDARD;
    }

    /**
     * @param meaning    what the color has to say
     * @param background the color behind the text
     *
     * @return the color, changed as much as needed to be readable on the background
     */
    public Color getColor(Meaning meaning, Color background) {
        Color color = switch (meaning) {
            case GOOD -> good;
            case WARNING -> warning;
            case DANGER -> danger;
            case NEUTRAL -> WindowParts.getMutedColor();
        };
        return ClientTheme.readable(color, background);
    }

    /** @return the name of this set in the settings of the client */
    public String getSettingValue() {
        return name().toLowerCase(Locale.ROOT);
    }

    /** @return the name that the player sees */
    @Override
    public String toString() {
        return MESSAGES.getString(name());
    }
}
