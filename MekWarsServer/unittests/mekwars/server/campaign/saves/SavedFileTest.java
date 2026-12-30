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

package mekwars.server.campaign.saves;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.attribute.FileTime;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;
import java.util.stream.Stream;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

/** Tests that a file of the campaign always has complete content. */
class SavedFileTest {
    @TempDir
    private Path folder;
    private Path file;
    private Path backup;

    @BeforeEach
    void nameFiles() {
        file = folder.resolve("terra.dat");
        backup = folder.resolve("terra.bak");
    }

    @Test
    void backupHasTheContentBeforeTheLastChange() throws IOException {
        SavedFile.write(file, "one\n");
        assertFalse(Files.exists(backup));

        SavedFile.write(file, "two\n");
        SavedFile.write(file, "three\n");

        assertEquals("three\n", SavedFile.read(file));
        assertEquals("two\n", Files.readString(backup));
        assertEquals(List.of("terra.bak", "terra.dat"), names());
    }

    @Test
    void sameContentKeepsTheBackupButHasANewTime() throws IOException {
        SavedFile.write(file, "one\n");
        SavedFile.write(file, "two\n");
        Files.setLastModifiedTime(file, FileTime.fromMillis(1000));

        SavedFile.write(file, "two\n");

        assertEquals("one\n", Files.readString(backup));
        assertTrue(Files.getLastModifiedTime(file).toMillis() > 1000);
    }

    @Test
    void failedWritingKeepsTheOldContent() throws IOException {
        SavedFile.write(file, "one\n");
        // the second file cannot be written, as on a full disk
        Files.createDirectory(folder.resolve("terra.dat.new"));
        Files.createFile(folder.resolve("terra.dat.new").resolve("obstacle"));

        assertThrows(IOException.class, () -> SavedFile.write(file, "two\n"));

        assertEquals("one\n", SavedFile.read(file));
    }

    @Test
    void remainsOfACrashDoNotMatter() throws IOException {
        SavedFile.write(file, "one\n");
        Files.writeString(folder.resolve("terra.dat.new"), "a much longer text that was not complete");

        SavedFile.write(file, "two\n");

        assertEquals("two\n", SavedFile.read(file));
        assertEquals(List.of("terra.bak", "terra.dat"), names());
    }

    @ParameterizedTest
    @ValueSource(strings = { "", "\n", "  \r\n", "\0\0\0\0\n", "half of the te" })
    void damagedFileIsReplacedByTheBackupAndKept(String damaged) throws IOException {
        SavedFile.write(file, "one\n");
        SavedFile.write(file, "two\n");
        Files.writeString(file, damaged);

        assertThrows(DamagedSaveException.class, () -> SavedFile.read(file));
        assertEquals("one\n", SavedFile.readOrRestore(file));

        assertEquals("one\n", SavedFile.read(file));
        assertEquals("one\n", Files.readString(backup));
        assertEquals(damaged, Files.readString(onlyDamagedCopy()));
    }

    @Test
    void damagedFileWithoutBackupStays() throws IOException {
        Files.writeString(file, "half");

        assertThrows(DamagedSaveException.class, () -> SavedFile.readOrRestore(file));
        assertThrows(DamagedSaveException.class, () -> SavedFile.readOrRestore(file));

        assertEquals("half", Files.readString(file));
        assertEquals("half", Files.readString(onlyDamagedCopy()));
    }

    @Test
    void deletedFileHasNoBackup() throws IOException {
        SavedFile.write(file, "one\n");
        SavedFile.write(file, "two\n");

        SavedFile.delete(file);
        SavedFile.delete(file);

        assertEquals(List.of(), names());
    }

    @Test
    void readersAndWritersDoNotDisturbEachOther() throws Exception {
        String longText = "x".repeat(50_000) + "\n";
        String shortText = "y\n";
        SavedFile.write(file, longText);
        try (ExecutorService threads = Executors.newFixedThreadPool(4)) {
            List<Future<?>> tasks = Stream.of(longText, shortText, longText, shortText).<Future<?>>map(
                  text -> threads.submit(() -> {
                      for (int i = 0; i < 25; i++) {
                          SavedFile.write(file, text);
                          String read = SavedFile.read(file);
                          assertTrue(read.equals(longText) || read.equals(shortText));
                      }
                      return null;
                  })).toList();
            for (Future<?> task : tasks) {
                task.get();
            }
        }
        assertArrayEquals(Files.readAllBytes(file), SavedFile.readBytes(file));
    }

    private Path onlyDamagedCopy() throws IOException {
        List<String> copies = names().stream().filter(name -> name.endsWith(".damaged")).toList();
        assertEquals(1, copies.size());
        return folder.resolve(copies.getFirst());
    }

    private List<String> names() throws IOException {
        try (Stream<Path> files = Files.list(folder)) {
            return files.map(path -> path.getFileName().toString()).sorted().toList();
        }
    }
}
