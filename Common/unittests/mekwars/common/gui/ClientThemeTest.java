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

package mekwars.common.gui;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.awt.Color;
import java.nio.file.Files;
import java.nio.file.Path;
import javax.swing.LookAndFeel;
import javax.swing.UIManager;

import megamek.client.ui.clientGUI.UITheme;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/**
 * Checks the themes of the client and the colors that {@link ClientTheme} derives from them.
 */
class ClientThemeTest {
    private static final String LIGHT_THEME = "com.formdev.flatlaf.FlatLightLaf";
    private static final Color PALE_GREY = new Color(220, 220, 220);
    private static final Color DARKER_GREY = new Color(155, 155, 155);

    private LookAndFeel originalLookAndFeel;

    @BeforeEach
    void rememberLookAndFeel() {
        originalLookAndFeel = UIManager.getLookAndFeel();
    }

    @AfterEach
    void restoreLookAndFeel() throws Exception {
        UIManager.setLookAndFeel(originalLookAndFeel);
    }

    @Test
    void allThemesCanBeActivated() throws Exception {
        for (UITheme theme : ClientTheme.getThemes()) {
            UIManager.setLookAndFeel(theme.getClassName());
            boolean isDarkByName = theme.getName().contains("Dar");
            assertEquals(isDarkByName, ClientTheme.isDark(), theme.getName());
        }
    }

    @Test
    void oldLookAndFeelsAreNotAvailable() {
        assertTrue(ClientTheme.isAvailable(ClientTheme.DEFAULT_THEME));
        assertFalse(ClientTheme.isAvailable("system"));
        assertFalse(ClientTheme.isAvailable("metal"));
        assertFalse(ClientTheme.isAvailable(""));
    }

    @Test
    void otherProgramsUseTheThemeOfTheClient(@TempDir Path folder) throws Exception {
        Path config = Files.writeString(folder.resolve("mwconfig.txt"), "NAME=Tester\nLOOKANDFEEL=" + LIGHT_THEME);
        assertEquals(LIGHT_THEME, ClientTheme.getClientTheme(config));

        Files.writeString(config, "LOOK_AND_FEEL=" + LIGHT_THEME);
        assertEquals(LIGHT_THEME, ClientTheme.getClientTheme(config));

        Files.writeString(config, "NAME=Tester");
        assertEquals(ClientTheme.DEFAULT_THEME, ClientTheme.getClientTheme(config));
        Files.writeString(config, "LOOKANDFEEL=metal");
        assertEquals(ClientTheme.DEFAULT_THEME, ClientTheme.getClientTheme(config));
    }

    @Test
    void lightThemesKeepBackgrounds() throws Exception {
        UIManager.setLookAndFeel(LIGHT_THEME);
        assertEquals(PALE_GREY, ClientTheme.adaptBackground(PALE_GREY));
    }

    @Test
    void darkThemesReverseShades() throws Exception {
        UIManager.setLookAndFeel(ClientTheme.DEFAULT_THEME);
        int lightUnit = ClientTheme.adaptBackground(PALE_GREY).getRed();
        int heavyUnit = ClientTheme.adaptBackground(DARKER_GREY).getRed();
        assertTrue(lightUnit < 100, "The background must be dark, but is " + lightUnit);
        assertTrue(lightUnit < heavyUnit, "Heavier units must still have a stronger shade");
    }

    @Test
    void unreadableTextChanges() {
        assertEquals(Color.WHITE, ClientTheme.readable(Color.WHITE, Color.BLACK));

        Color blueOnBlack = ClientTheme.readable(Color.BLUE, Color.BLACK);
        assertNotEquals(Color.BLUE, blueOnBlack);
        assertTrue(blueOnBlack.getBlue() > blueOnBlack.getRed(), "The text must still look blue");

        Color yellowOnWhite = ClientTheme.readable(Color.YELLOW, Color.WHITE);
        assertTrue(yellowOnWhite.getRed() < Color.YELLOW.getRed(), "The text must become darker");
    }

    @Test
    void themeColorsStayUnchanged() {
        assertEquals("theme", ClientTheme.readableHtml("theme", "Panel.background"));
        assertEquals("theme", ClientTheme.invertChatColor("theme"));
    }
}
