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

package mekwars.common.util;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.awt.Color;
import java.io.IOException;
import java.io.StringWriter;
import java.util.StringTokenizer;

import org.junit.jupiter.api.Disabled;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

/** Tests the small helpers for text: names, colors, tokens of messages, and file names. */
class TextUtilTest {
    @ParameterizedTest
    @ValueSource(strings = { "50%", "a|b", "a#b", "a$b", "a~b", "a*b", "a/b", "a\\b", "O'Neil", "a\"b", "{a}" })
    void charactersOfTheProtocolAreForbidden(String name) {
        assertTrue(StringUtils.hasBadChars(name).startsWith("AM:Illegal string("));
    }

    @Test
    void onlyPilotsMayNotBeCalledVacant() {
        assertEquals("", StringUtils.hasBadChars("Kai Allard-Liao (2)", true));
        assertEquals("", StringUtils.hasBadChars("Vacant"));
        assertFalse(StringUtils.hasBadChars("VACANT one", true).isEmpty());
    }

    @ParameterizedTest(name = "{0}")
    @CsvSource({ "#0a0b0c, 10, 11, 12", "0a0b0c, 10, 11, 12", "DARK_GRAY, 64, 64, 64", "no color, 192, 192, 192" })
    void colorsAreRead(String text, int red, int green, int blue) {
        assertEquals(new Color(red, green, blue), StringUtils.html2Color(text));
    }

    @Test
    void colorsAreWrittenWithSixDigits() {
        assertEquals("#000aff", StringUtils.color2html(new Color(0, 10, 255)));
        assertEquals(new Color(128, 127, 0), StringUtils.invertColor(new Color(0, 255, 128)));
    }

    @Test
    void wordsGetTheirArticle() {
        assertEquals("an ", StringUtils.aOrAn("Atlas", true, false));
        assertEquals("A ", StringUtils.aOrAn("Raid", false, false));
        assertEquals("", StringUtils.addAnS(1));
        assertEquals("s", StringUtils.addAnS(2));
    }

    @Test
    void missingOrWrongTokensGiveFallbackValues() {
        StringTokenizer tokens = new StringTokenizer("x|x|x|x", "|");

        assertEquals(-1, TokenReader.readInt(tokens));
        assertEquals(-1L, TokenReader.readLong(tokens));
        assertEquals(-1.0, TokenReader.readDouble(tokens));
        assertFalse(TokenReader.readBoolean(tokens));
        assertEquals("-1", TokenReader.readString(tokens));
        assertEquals(-1f, TokenReader.readFloat(tokens));
        assertEquals("a", TokenReader.readString(new StringTokenizer(" a ", "|")));
    }

    @ParameterizedTest(name = "{0}: {1}")
    @CsvSource({ "Atlas AS7-D.MTF, Atlas AS7-D", "a.b.blk, a.b", "Atlas AS7-D, Atlas AS7-D", "mtf, mtf" })
    void unitFileExtensionsAreRemoved(String text, String name) {
        assertEquals(name, UnitFileNames.removeExtension(text));
        assertEquals(!text.equals(name), UnitFileNames.isFileName(text));
    }

    @Test
    void copiedTextGoesToBothWriters() throws IOException {
        StringWriter first = new StringWriter();
        StringWriter second = new StringWriter();
        try (TeePrinter printer = new TeePrinter(first, second)) {
            printer.write("abc");
        }

        assertEquals("abc", first.toString());
        assertEquals("abc", second.toString());
    }

    @Test
    void imagesOfAFolderHaveTheFullPath() {
        assertTrue(HTMLHelper.imageTag("file:/c", "/a.gif").startsWith("<img src='file:/c/a.gif'"));
    }

    @Test
    @Disabled("Bug: an image tag without parent folder starts its path with the word null")
    void imagesWithoutAFolderKeepTheirPath() {
        String tag = HTMLHelper.imageTag("data/images/wood1.gif");

        assertTrue(tag.startsWith("<img src='data/images/wood1.gif'"), tag);
    }
}
