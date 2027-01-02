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

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.awt.Color;
import java.util.Map;
import java.util.Properties;

import mekwars.common.gui.ClientTheme;
import mekwars.common.gui.WindowColor;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;

/** Tests that the updater, which cannot use the themes of the client, knows which of them are dark. */
class DarkThemeTest {
    @Test
    void followsTheThemeOfTheClient() {
        for (String setting : new String[] { "LOOKANDFEEL", "LOOK_AND_FEEL" }) {
            assertFalse(isDark(setting, "com.formdev.flatlaf.FlatLightLaf"));
            assertFalse(isDark(setting, "com.formdev.flatlaf.FlatIntelliJLaf"));
            assertTrue(isDark(setting, "com.formdev.flatlaf.FlatDarkLaf"));
            assertTrue(isDark(setting, ClientTheme.DEFAULT_THEME));
        }
    }

    @Test
    void onlyTheClassicStyleUsesALightTheme() {
        Properties config = new Properties();
        config.setProperty("LOOKANDFEEL", "com.formdev.flatlaf.FlatLightLaf");
        assertTrue(DarkTheme.isDark(config));
        config.setProperty("WINDOW_STYLE", "console");
        assertTrue(DarkTheme.isDark(config));
    }

    @Test
    void unknownColorsAreTheDefault() {
        assertEquals(new DarkTheme("steel").getPrimary1(), new DarkTheme("pink").getPrimary1());
    }

    @ParameterizedTest
    @EnumSource(WindowColor.class)
    void hasTheColorsOfTheClient(WindowColor color) {
        Map<String, Integer> palette = color.getPalette();
        DarkTheme theme = new DarkTheme(color.getSettingValue());
        assertEquals(new Color(palette.get("panel")), new Color(theme.getSecondary3().getRGB()));
        assertEquals(new Color(palette.get("text")), new Color(theme.getBlack().getRGB()));
        assertEquals(new Color(palette.get("accent")), new Color(theme.getPrimary1().getRGB()));
    }

    @Test
    void usesTheDefaultOfTheClientWithoutASetting() {
        assertTrue(DarkTheme.isDark(new Properties()));
    }

    private static boolean isDark(String setting, String theme) {
        Properties config = new Properties();
        config.setProperty(setting, theme);
        config.setProperty("WINDOW_STYLE", "classic");
        return DarkTheme.isDark(config);
    }
}
