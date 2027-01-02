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

import java.awt.Font;
import java.awt.Toolkit;
import java.util.Locale;
import java.util.Properties;
import javax.swing.UIManager;
import javax.swing.UnsupportedLookAndFeelException;
import javax.swing.plaf.ColorUIResource;
import javax.swing.plaf.FontUIResource;
import javax.swing.plaf.metal.DefaultMetalTheme;
import javax.swing.plaf.metal.MetalLookAndFeel;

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
    private static final ColorUIResource TEXT = new ColorUIResource(0xE7E9EB);
    private static final ColorUIResource TEXT_BACKGROUND = new ColorUIResource(0x131517);
    private static final ColorUIResource PANEL = new ColorUIResource(0x17191B);
    private static final ColorUIResource PRESSED = new ColorUIResource(0x303438);
    private static final ColorUIResource BORDER = new ColorUIResource(0x585F65);
    private static final ColorUIResource FOCUS = new ColorUIResource(0xBDCFE0);
    private static final ColorUIResource SELECTION = new ColorUIResource(0x4A5158);

    /** The font of messages in Windows, which the themes of the client use as well */
    private static final String SYSTEM_FONT = "win.messagebox.font";

    private final FontUIResource font = findFont();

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
        MetalLookAndFeel.setCurrentTheme(new DarkTheme());
        try {
            UIManager.setLookAndFeel(new MetalLookAndFeel());
        } catch (UnsupportedLookAndFeelException ex) {
            LOGGER.log(System.Logger.Level.WARNING, "Cannot use the dark theme", ex);
        }
    }

    /**
     * @param clientConfig the settings of the client, which may write the name of this one with underscores
     *
     * @return {@code true} if the client uses a dark theme; this is its default
     */
    static boolean isDark(Properties clientConfig) {
        String theme = "";
        String style = "";
        for (String name : clientConfig.stringPropertyNames()) {
            String setting = name.replace("_", "").toUpperCase(Locale.ROOT);
            if (setting.equals(THEME_SETTING)) {
                theme = clientConfig.getProperty(name);
            } else if (setting.equals(STYLE_SETTING)) {
                style = clientConfig.getProperty(name).strip();
            }
        }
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
        return FOCUS;
    }

    @Override
    protected ColorUIResource getPrimary2() {
        return SELECTION;
    }

    @Override
    protected ColorUIResource getPrimary3() {
        return SELECTION;
    }

    @Override
    protected ColorUIResource getSecondary1() {
        return BORDER;
    }

    @Override
    protected ColorUIResource getSecondary2() {
        return PRESSED;
    }

    @Override
    protected ColorUIResource getSecondary3() {
        return PANEL;
    }

    @Override
    protected ColorUIResource getBlack() {
        return TEXT;
    }

    @Override
    protected ColorUIResource getWhite() {
        return TEXT_BACKGROUND;
    }
}
