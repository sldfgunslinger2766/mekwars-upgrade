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

package mekwars.common.persistence;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.EOFException;
import java.io.IOException;
import java.io.PrintWriter;
import java.io.StringReader;
import java.io.StringWriter;
import java.io.UncheckedIOException;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

/** Tests the named fields that the server sends to the client. */
class BinReaderWriterTest {
    @ParameterizedTest
    @ValueSource(strings = { "", "a=b", " spaces ", "#$|%" })
    void textIsReadAsWritten(String value) throws IOException {
        assertEquals(value, read(write(value)).readLine("text"));
    }

    @Test
    void textWithSeveralLinesStaysOneField() throws IOException {
        assertEquals("a b c", read(write("a\nb\r\nc")).readLine("text"));
    }

    @Test
    void wrongOrMissingFieldsFail() {
        assertThrows(IOException.class, () -> read(write("a")).readLine("other"));
        assertThrows(EOFException.class, () -> read("").readLine("text"));
        assertThrows(UncheckedIOException.class, () -> read("").read("text"));
    }

    @ParameterizedTest(name = "{0} is {1}")
    @CsvSource({ "true, true", "1, true", "false, false", "FALSE, false", "0, false", "'', false" })
    void booleansAreRead(String text, boolean value) {
        assertEquals(value, read("flag=" + text).readBoolean("flag"));
    }

    @Test
    void wrongNumbersAreZero() {
        assertEquals(0, read("n=x").readInt("n"));
        assertEquals(0.0, read("n=x").readDouble("n"));
        assertFalse(read("flag=0").readBoolean("flag"));
        assertTrue(read("flag=no").readBoolean("flag"));
    }

    private BinReader read(String text) {
        return new BinReader(new StringReader(text));
    }

    private String write(String value) {
        StringWriter text = new StringWriter();
        new BinWriter(new PrintWriter(text, true)).println(value, "text");
        return text.toString();
    }

    @Test
    void linesAreReadUntilTheEndOfTheAnswer() throws IOException {
        BinReader reader = read("text=a\ntext=b\nend=1\nnext=c\n");
        assertEquals(List.of("a", "b"), reader.readLines("text", "end"));
        assertEquals("c", reader.readLine("next"));
        assertEquals(List.of(), read("end=1\n").readLines("text", "end"));
        assertThrows(IOException.class, () -> read("text=a\n").readLines("text", "end"));
        assertThrows(IOException.class, () -> read("text=a\nother=b\nend=1\n").readLines("text", "end"));
    }
}
