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

package mekwars.updaters;

import java.awt.Color;
import java.awt.Font;
import java.awt.Toolkit;
import java.util.Locale;
import java.util.Properties;
import javax.swing.BorderFactory;
import javax.swing.UIManager;
import javax.swing.UnsupportedLookAndFeelException;
import javax.swing.plaf.BorderUIResource;
import javax.swing.plaf.ColorUIResource;
import javax.swing.plaf.FontUIResource;
import javax.swing.plaf.metal.DefaultMetalTheme;
import javax.swing.plaf.metal.MetalLookAndFeel;

import mekwars.connection.ConsoleDialog;

/**
 * Dark colors for the windows of the updater, like those of the default style of the client. The updater replaces the
 * library with these themes, so it cannot use them itself.
 */
class DarkTheme extends DefaultMetalTheme {
    private static final System.Logger LOGGER = System.getLogger(DarkTheme.class.getName());

    private static final String THEME_SETTING = "LOOKANDFEEL";
    /** The window style of the client. Only the classic style uses the chosen theme, and the others are dark. */
    private static final String STYLE_SETTING = "WINDOWSTYLE";
    private static final String CLASSIC_STYLE = "classic";
    private static final String COLOR_SETTING = "WINDOWCOLOR";

    /** The part of the client's {@code WindowColor} that the updater needs: how each color differs from cyan. */
    private enum Shade {
        STEEL(210, 0.22f),
        CYAN(-1, 1),
        BLUE(215, 0.95f),
        VIOLET(268, 0.8f),
        RED(2, 0.85f),
        ORANGE(26, 0.95f),
        YELLOW(48, 0.9f);

        private final int hue;
        private final float saturation;

        Shade(int hue, float saturation) {
            this.hue = hue;
            this.saturation = saturation;
        }

        private ColorUIResource of(int cyan) {
            if (hue < 0) {
                return new ColorUIResource(cyan);
            }
            Color color = new Color(cyan);
            float[] parts = Color.RGBtoHSB(color.getRed(), color.getGreen(), color.getBlue(), null);
            return new ColorUIResource(
                  Color.getHSBColor(hue / 360f, Math.min(1, parts[1] * saturation), parts[2]));
        }

        private static Shade parse(String setting) {
            for (Shade shade : values()) {
                if (shade.name().equalsIgnoreCase(setting.strip())) {
                    return shade;
                }
            }
            return STEEL;
        }
    }

    /** The font of messages in Windows, which the themes of the client use as well */
    private static final String SYSTEM_FONT = "win.messagebox.font";

    private final FontUIResource font = findFont();
    private final ColorUIResource text;
    private final ColorUIResource ground;
    private final ColorUIResource panel;
    private final ColorUIResource surface;
    private final ColorUIResource border;
    private final ColorUIResource accent;
    private final ColorUIResource accentBright;
    private final ColorUIResource selection;

    /** @param color the color that the player has chosen in the client; any other text means the default */
    DarkTheme(String color) {
        Shade shade = Shade.parse(color);
        text = shade.of(0xDAE7EB);
        ground = shade.of(0x050D17);
        panel = shade.of(0x07101B);
        surface = shade.of(0x0F1E2B);
        border = shade.of(0x2C5265);
        accent = shade.of(0x41D2E0);
        accentBright = shade.of(0x7DE6EE);
        selection = shade.of(0x1A4A58);
    }

    private static FontUIResource findFont() {
        return (Toolkit.getDefaultToolkit().getDesktopProperty(SYSTEM_FONT) instanceof Font systemFont)
                     ? new FontUIResource(systemFont) : new FontUIResource(Font.SANS_SERIF, Font.PLAIN, 12);
    }

    /**
     * Activates the dark colors unless the player has chosen a light theme in the client.
     *
     * @param clientConfig the settings of the client
     */
    static void applyIfChosen(Properties clientConfig) {
        if (!isDark(clientConfig)) {
            return;
        }
        DarkTheme theme = new DarkTheme(getSetting(clientConfig, COLOR_SETTING));
        MetalLookAndFeel.setCurrentTheme(theme);
        try {
            UIManager.setLookAndFeel(new MetalLookAndFeel());
            theme.addDefaults();
        } catch (UnsupportedLookAndFeelException ex) {
            LOGGER.log(System.Logger.Level.WARNING, "Cannot use the dark theme", ex);
        }
    }

    /** Draws flat buttons, and the frame of the client instead of the white one of Windows. */
    private void addDefaults() {
        UIManager.put(ConsoleDialog.SETTING, true);
        UIManager.put("MekWars.accentColor", accentBright);
        UIManager.put("Button.background", surface);
        UIManager.put("Button.select", selection);
        UIManager.put("Button.focus", surface);
        UIManager.put("Button.border", new BorderUIResource(BorderFactory.createCompoundBorder(
              BorderFactory.createLineBorder(border), BorderFactory.createEmptyBorder(5, 18, 5, 18))));
        UIManager.put("ProgressBar.foreground", accentBright);
        UIManager.put("ProgressBar.background", surface);
    }

    /** @return a setting of the client, which may write its name with underscores; empty if it is not set */
    private static String getSetting(Properties clientConfig, String setting) {
        for (String name : clientConfig.stringPropertyNames()) {
            if (name.replace("_", "").toUpperCase(Locale.ROOT).equals(setting)) {
                return clientConfig.getProperty(name).strip();
            }
        }
        return "";
    }

    /**
     * @param clientConfig the settings of the client, which may write the name of this one with underscores
     *
     * @return {@code true} if the client uses a dark theme; this is its default
     */
    static boolean isDark(Properties clientConfig) {
        String theme = getSetting(clientConfig, THEME_SETTING);
        String style = getSetting(clientConfig, STYLE_SETTING);
        boolean isLightTheme = theme.endsWith(".FlatLightLaf") || theme.endsWith(".FlatIntelliJLaf");
        return !isLightTheme || !style.equalsIgnoreCase(CLASSIC_STYLE);
    }

    @Override
    public String getName() {
        return "MekWars Dark";
    }

    @Override
    public FontUIResource getControlTextFont() {
        return font;
    }

    @Override
    public FontUIResource getSystemTextFont() {
        return font;
    }

    @Override
    public FontUIResource getUserTextFont() {
        return font;
    }

    @Override
    protected ColorUIResource getPrimary1() {
        return accent;
    }

    @Override
    protected ColorUIResource getPrimary2() {
        return selection;
    }

    @Override
    protected ColorUIResource getPrimary3() {
        return selection;
    }

    @Override
    protected ColorUIResource getSecondary1() {
        return border;
    }

    @Override
    protected ColorUIResource getSecondary2() {
        return selection;
    }

    @Override
    protected ColorUIResource getSecondary3() {
        return panel;
    }

    @Override
    protected ColorUIResource getBlack() {
        return text;
    }

    @Override
    protected ColorUIResource getWhite() {
        return ground;
    }
}
