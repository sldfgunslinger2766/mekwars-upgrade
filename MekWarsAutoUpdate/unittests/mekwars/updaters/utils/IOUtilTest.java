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

package mekwars.updaters.utils;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/** Tests the file helpers of the updater. */
class IOUtilTest {
    @TempDir
    private Path folder;

    @Test
    void theChecksumIsTheStandardSha256() throws IOException {
        Path file = Files.writeString(folder.resolve("abc.txt"), "abc");

        assertEquals("ba7816bf8f01cfea414140de5dae2223b00361a396177a9cb410ff61f20015ad", IOUtil.getSha256(file));
    }

    @Test
    void separatorsAreRemovedFromBothEnds() {
        assertEquals("a/b", IOUtil.trimFileSeparator("//\\a/b/\\"));
        assertEquals("", IOUtil.trimFileSeparator("///"));
    }

    @Test
    void theTreeContainsFoldersAndFiles() throws IOException {
        Path file = Files.createDirectories(folder.resolve("a/b")).resolve("c.txt");
        Files.writeString(file, "x");

        List<File> tree = IOUtil.getTree(folder.toFile());

        assertEquals(4, tree.size());
        assertTrue(tree.contains(file.toFile()));
    }

    @Test
    void filesAreCopiedCompletely() throws IOException {
        byte[] content = new byte[3 * IOUtil.BUFFER_SIZE + 5];
        content[content.length - 1] = 7;
        Path source = Files.write(folder.resolve("source"), content);
        Path copy = folder.resolve("copy");

        IOUtil.copy(source.toString(), copy.toString());

        assertArrayEquals(content, Files.readAllBytes(copy));
    }
}
