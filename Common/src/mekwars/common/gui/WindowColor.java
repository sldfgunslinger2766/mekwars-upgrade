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
import java.util.Map;
import java.util.ResourceBundle;
import java.util.TreeMap;

import jakarta.annotation.Nullable;

/** The main colors that a player can choose for the window style {@link WindowStyle#CONSOLE}. */
public enum WindowColor {
    /** A neutral gray with a little blue, the default. */
    STEEL(210, 0.22f),
    /** The color of MekHQ's newer windows. */
    CYAN(-1, 1),
    BLUE(215, 0.95f),
    VIOLET(268, 0.8f),
    RED(2, 0.85f),
    ORANGE(26, 0.95f),
    YELLOW(48, 0.9f);

    /** The setting of the client with the name of the color. */
    public static final String SETTING = "WINDOW_COLOR";

    private static final ResourceBundle MESSAGES = ResourceBundle.getBundle("mekwars.common.gui.WindowColor");

    /** The colors of MekHQ's {@code HudStyle}, which the other palettes are made of. */
    private static final Map<String, Integer> CYAN_PALETTE = Map.ofEntries(
          Map.entry("ground", 0x050D17),
          Map.entry("panel", 0x07101B),
          Map.entry("surface", 0x0F1E2B),
          Map.entry("highlight", 0x122D38),
          Map.entry("selection", 0x1A4A58),
          Map.entry("line", 0x234252),
          Map.entry("border", 0x2C5265),
          Map.entry("thumb", 0x366571),
          Map.entry("focus", 0x2F8A96),
          Map.entry("accent", 0x41D2E0),
          Map.entry("accentBright", 0x7DE6EE),
          Map.entry("text", 0xDAE7EB),
          Map.entry("textMuted", 0x9EB3BB),
          Map.entry("textFaint", 0x8499A1));

    private final int hue;
    private final float saturation;

    /**
     * @param hue        the hue in degrees, or a negative number to keep that of the original palette
     * @param saturation the factor for the saturation of the original palette
     */
    WindowColor(int hue, float saturation) {
        this.hue = hue;
        this.saturation = saturation;
    }

    /**
     * @param setting the saved name of a color, in any case
     *
     * @return the color; {@link #STEEL}, the default, if there is none with this name
     */
    public static WindowColor parse(@Nullable String setting) {
        for (WindowColor color : values()) {
            if ((setting != null) && color.name().equalsIgnoreCase(setting.strip())) {
                return color;
            }
        }
        return STEEL;
    }

    /** @return the colors of the parts of a window, as RGB values by the name of the part */
    public Map<String, Integer> getPalette() {
        Map<String, Integer> palette = new TreeMap<>();
        CYAN_PALETTE.forEach((name, rgb) -> palette.put(name, (hue < 0) ? rgb : shift(rgb)));
        return palette;
    }

    private int shift(int rgb) {
        Color color = new Color(rgb);
        float[] parts = Color.RGBtoHSB(color.getRed(), color.getGreen(), color.getBlue(), null);
        return Color.HSBtoRGB(hue / 360f, Math.min(1, parts[1] * saturation), parts[2]) & 0xFFFFFF;
    }

    /** @return the name of this color in the settings of the client */
    public String getSettingValue() {
        return name().toLowerCase(Locale.ROOT);
    }

    /** @return the name that the player sees */
    @Override
    public String toString() {
        return MESSAGES.getString(name());
    }
}
