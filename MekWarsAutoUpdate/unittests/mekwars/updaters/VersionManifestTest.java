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

package mekwars.updaters;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.StringReader;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import java.util.List;
import java.util.Set;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/** Tests the list of the files of a version: reading and writing it, and finding the files to replace. */
class VersionManifestTest {
    private static final String SUM = "0".repeat(64);

    @TempDir
    private Path folder;

    private static VersionManifest read(String... lines) throws IOException {
        return new VersionManifest(new BufferedReader(new StringReader(String.join("\n", lines))));
    }

    private static String checksum(String content) {
        try {
            return HexFormat.of().formatHex(MessageDigest.getInstance("SHA-256").digest(content.getBytes()));
        } catch (NoSuchAlgorithmException ex) {
            throw new IllegalStateException(ex);
        }
    }

    private void write(String name, String content) throws IOException {
        Path file = folder.resolve(name);
        Files.createDirectories(file.getParent());
        Files.writeString(file, content);
    }

    private static String line(String name, String content) {
        return name + "*" + name + "*" + checksum(content) + "*" + content.length();
    }

    @Test
    void filesAndFoldersToCleanUpAreRead() throws IOException {
        VersionManifest manifest = read("lib/a.jar*server/a.jar*" + SUM + "*34", "", "b.txt*b.txt*" + SUM, "<CLEANUP>*lib");

        assertEquals(List.of("lib/a.jar", "b.txt"), manifest.getClientFileStructure());
        assertEquals(List.of("lib"), manifest.getDirectoriesToCleanUp());
        assertFalse(manifest.isEmpty());
        assertTrue(read().isEmpty());
    }

    @Test
    void invalidLinesAreRefused() {
        assertThrows(IOException.class, () -> read("a.jar*a.jar"));
        assertThrows(IOException.class, () -> read("a.jar*a.jar*xyz"));
        // the CRC32 of older versions finds damaged files only, not wrong ones
        assertThrows(IOException.class, () -> read("a.jar*a.jar*912344845"));
        assertThrows(IOException.class, () -> read("<CLEANUP>"));
        assertThrows(IOException.class, () -> read("<html>Not found</html>"));
    }

    @Test
    void theSizeOfAFileIsOptional() {
        assertEquals(0, new FileInfo("a*b*" + SUM).getSize());
        assertEquals("b", new FileInfo("a*b*" + SUM).getRemoteOffset());
        assertEquals(283367, new FileInfo("a*b*" + SUM + "*283367").getSize());
    }

    @Test
    void onlyMissingAndDifferentFilesAreReplaced() throws IOException {
        write("same.txt", "same");
        write("changed.txt", "old");
        write("sameSize.txt", "abc");
        VersionManifest manifest = read(line("same.txt", "same"), line("changed.txt", "newer"),
              line("sameSize.txt", "xyz"), line("missing.txt", "new"));

        List<FileInfo> changes = manifest.getDiffInfos(new AutoUpdater(folder.toString(), null));

        assertEquals(List.of("changed.txt", "sameSize.txt", "missing.txt"),
              changes.stream().map(FileInfo::getLocalOffset).toList());
        assertFalse(changes.get(0).getTempFileUpToDate());
    }

    @Test
    void earlierDownloadsAreRecognized() throws IOException {
        write("update-tmp/files/a.txt", "new");
        write("update-tmp/files/b.txt", "half");
        VersionManifest manifest = read(line("a.txt", "new"), line("b.txt", "new"));

        List<FileInfo> changes = manifest.getDiffInfos(new AutoUpdater(folder.toString(), null));

        assertTrue(changes.get(0).getTempFileUpToDate());
        assertFalse(changes.get(1).getTempFileUpToDate());
    }

    @Test
    void settingsScriptsAndJavaAreNeverReplaced() throws IOException {
        VersionManifest manifest = read(line("StartClient.BAT", "x"), line("start.sh", "x"),
              line("runtime/bin/java", "x"), line("data/mwconfig.txt", "x"), line("data/mwconfig.txt.bak", "x"),
              line("data/known-servers.txt", "x"), line("tools/run.bat", "x"));

        List<FileInfo> changes = manifest.getDiffInfos(new AutoUpdater(folder.toString(), null));

        assertEquals(List.of("tools/run.bat"), changes.stream().map(FileInfo::getLocalOffset).toList());
    }

    @Test
    void filesOutsideOfTheFolderAreRefused() {
        AutoUpdater updater = new AutoUpdater(folder.resolve("client").toString(), null);

        assertThrows(IOException.class, () -> updater.getLocalFile("../other.txt"));
        assertThrows(IOException.class, () -> updater.getLocalFile("lib/../.."));
        assertThrows(IOException.class, () -> updater.getLocalFile(""));
        assertThrows(IOException.class, () -> updater.getStagedFile("../../x"));
    }

    @Test
    void theManifestOfAFolderLeavesOutWhatDiffersBetweenPlayers() throws IOException {
        for (String name : List.of("MekWarsClient.jar", "lib/a.jar", "data/mekfiles/units.cache", "data/mwconfig.txt",
              "logs/a.log", "savegames/a.sav", "runtime/java", "update-tmp/files/x")) {
            write(name, "abc");
        }

        VersionManifest.createManifest(folder);

        // the order of the files depends on the system
        assertEquals(Set.of("MekWarsClient.jar*MekWarsClient.jar*" + checksum("abc") + "*3",
                    "lib/a.jar*lib/a.jar*" + checksum("abc") + "*3",
                    "<CLEANUP>*data/mekfiles", "<CLEANUP>*lib"),
              Set.copyOf(Files.readAllLines(folder.resolve("Manifest.txt"))));
    }

    @Test
    void cleaningUpDeletesUnknownFilesInTheNamedFoldersOnly() throws IOException {
        write("lib/keep.jar", "x");
        write("lib/old/remove.jar", "x");
        write("data/own.txt", "x");

        new AutoUpdater(folder.toString(), null).cleanUpLocalFiles(read("lib/keep.jar*lib/keep.jar*" + SUM, "<CLEANUP>*lib"));

        assertTrue(Files.exists(folder.resolve("lib/keep.jar")));
        assertFalse(Files.exists(folder.resolve("lib/old/remove.jar")));
        assertTrue(Files.exists(folder.resolve("data/own.txt")));
    }

    @Test
    void cleaningUpOutsideOfTheFolderIsRefused() throws IOException {
        write("outside/file.txt", "x");
        AutoUpdater updater = new AutoUpdater(folder.resolve("client").toString(), null);

        assertThrows(IOException.class, () -> updater.cleanUpLocalFiles(read("<CLEANUP>*../outside")));
        assertTrue(Files.exists(folder.resolve("outside/file.txt")));
    }
}
