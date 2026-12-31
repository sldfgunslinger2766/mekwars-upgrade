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
import java.util.Arrays;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Stream;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/** Tests that changes to several files are made completely, whenever the server stops. */
class PendingChangesTest {
    private static final Path FOLDER = Path.of("campaign", "pendingtest");
    private static final Path ONE = FOLDER.resolve("one.dat");
    private static final Path TWO = FOLDER.resolve("two.dat");
    private static final Path OLD = FOLDER.resolve("old.dat");

    @BeforeEach
    void createFiles() throws IOException {
        SavedFile.forgetState();
        Files.createDirectories(FOLDER);
        SavedFile.write(ONE, "one before\n");
        SavedFile.write(TWO, "two before\n");
        SavedFile.write(OLD, "old\n");
    }

    @AfterEach
    void deleteFiles() throws IOException {
        for (Path folder : List.of(FOLDER, SavedFile.PENDING.getParent())) {
            if (Files.exists(folder)) {
                try (Stream<Path> files = Files.walk(folder)) {
                    for (Path file : files.sorted(Comparator.reverseOrder()).toList()) {
                        Files.delete(file);
                    }
                }
            }
        }
        SavedFile.forgetState();
    }

    @Test
    void allFilesAreChangedAndNoListIsLeft() throws IOException {
        changeAll();

        assertAllChanged();
        assertEquals("one before\n", SavedFile.readBackup(ONE));
    }

    /** A crash can happen after the list was written, and after each of the changes in it. */
    @Test
    void crashAtAnyMomentIsRepaired() throws IOException {
        Map<Path, byte[]> changes = getChanges();
        List<Path> files = List.copyOf(changes.keySet());
        for (int finished = 0; finished <= files.size(); finished++) {
            deleteFiles();
            createFiles();
            Files.createDirectories(SavedFile.PENDING.getParent());
            Files.write(SavedFile.PENDING, PendingChanges.encode(changes));
            for (Path file : files.subList(0, finished)) {
                byte[] content = changes.get(file);
                if (content == null) {
                    Files.delete(file);
                } else {
                    Files.write(file, content);
                }
            }
            SavedFile.forgetState();

            SavedFile.finishPending();

            assertAllChanged();
        }
    }

    @Test
    void crashBeforeTheListIsCompleteChangesNothing() throws IOException {
        byte[] list = PendingChanges.encode(getChanges());
        Files.createDirectories(SavedFile.PENDING.getParent());
        Path unfinishedList = SavedFile.PENDING.resolveSibling("changes.dat.new");
        Files.write(unfinishedList, Arrays.copyOf(list, list.length / 2));
        SavedFile.forgetState();

        assertEquals("one before\n", SavedFile.read(ONE));
        assertEquals("two before\n", SavedFile.read(TWO));
        assertTrue(Files.exists(OLD));

        changeAll();
        assertAllChanged();
    }

    @Test
    void readingRepairsFirst() throws IOException {
        Files.createDirectories(SavedFile.PENDING.getParent());
        Files.write(SavedFile.PENDING, PendingChanges.encode(getChanges()));
        SavedFile.forgetState();

        assertEquals("two after\n", SavedFile.read(TWO));
        assertAllChanged();
    }

    @Test
    void damagedListIsKeptAndChangesNothing() throws IOException {
        byte[] list = PendingChanges.encode(getChanges());
        for (int length = 0; length < list.length; length++) {
            byte[] part = Arrays.copyOf(list, length);
            assertThrows(DamagedSaveException.class, () -> PendingChanges.decode(part), "length " + length);
        }
        Files.createDirectories(SavedFile.PENDING.getParent());
        Files.write(SavedFile.PENDING, Arrays.copyOf(list, list.length - 3));
        SavedFile.forgetState();

        assertEquals("one before\n", SavedFile.read(ONE));

        assertFalse(Files.exists(SavedFile.PENDING));
        try (Stream<Path> files = Files.list(SavedFile.PENDING.getParent())) {
            assertTrue(files.anyMatch(file -> file.toString().endsWith(".damaged")));
        }
    }

    @Test
    void listCannotNameFilesOutsideOfTheCampaign() throws IOException {
        for (String name : List.of("serverconfig.txt", "campaign/../data/x.dat", "../campaign/x.dat")) {
            Map<Path, byte[]> changes = new LinkedHashMap<>();
            changes.put(Path.of(name), new byte[1]);
            byte[] list = PendingChanges.encode(changes);
            assertThrows(DamagedSaveException.class, () -> PendingChanges.decode(list), name);
        }
    }

    @Test
    void listKeepsEveryByte() throws IOException {
        Map<Path, byte[]> changes = new LinkedHashMap<>();
        byte[] content = { 0, -1, 10, 13, 127, -128 };
        changes.put(ONE, content);
        changes.put(TWO, null);

        Map<Path, byte[]> read = PendingChanges.decode(PendingChanges.encode(changes));

        assertEquals(List.of(ONE, TWO), List.copyOf(read.keySet()));
        assertArrayEquals(content, read.get(ONE));
        assertEquals(null, read.get(TWO));
    }

    /** A folder with content stands in the way of the file, like a program that does not let go of it. */
    @Test
    void fileThatCannotBeChangedIsTriedAgain() throws IOException {
        Path blocked = FOLDER.resolve("blocked.dat");
        Files.createDirectories(blocked.resolve("content"));

        SavedFile.writeAll(List.of(FileChange.write(ONE, "one after\n"), FileChange.write(blocked, "blocked\n")));

        assertEquals("one after\n", SavedFile.read(ONE));
        assertEquals("blocked\n", SavedFile.read(blocked), "The new content counts already");
        assertTrue(Files.exists(SavedFile.PENDING));

        // newer content of a file wins against the list, also after a restart
        SavedFile.write(ONE, "one later\n");
        Files.delete(blocked.resolve("content"));
        Files.delete(blocked);
        SavedFile.forgetState();
        SavedFile.finishPending();

        assertEquals("one later\n", Files.readString(ONE));
        assertEquals("blocked\n", Files.readString(blocked));
        assertFalse(Files.exists(SavedFile.PENDING));
    }

    @Test
    void olderContentDoesNotReplaceNewer() throws IOException {
        FileChange older = FileChange.write(ONE, "older\n");
        FileChange newer = FileChange.write(ONE, "newer\n");

        SavedFile.writeAll(List.of(newer));
        SavedFile.writeAll(List.of(older, FileChange.write(TWO, "two after\n")));

        assertEquals("newer\n", SavedFile.read(ONE));
        assertEquals("two after\n", SavedFile.read(TWO));

        FileChange beforeDeletion = FileChange.write(OLD, "back again\n");
        SavedFile.delete(OLD);
        SavedFile.writeAll(List.of(beforeDeletion));
        assertFalse(Files.exists(OLD));
    }

    private static Map<Path, byte[]> getChanges() {
        Map<Path, byte[]> changes = new LinkedHashMap<>();
        changes.put(ONE, "one after\n".getBytes(FileChange.CHARSET));
        changes.put(TWO, "two after\n".getBytes(FileChange.CHARSET));
        changes.put(OLD, null);
        return changes;
    }

    private static void changeAll() throws IOException {
        SavedFile.writeAll(List.of(FileChange.write(ONE, "one after\n"), FileChange.write(TWO, "two after\n"),
              FileChange.delete(OLD)));
    }

    private static void assertAllChanged() throws IOException {
        assertEquals("one after\n", Files.readString(ONE));
        assertEquals("two after\n", Files.readString(TWO));
        assertFalse(Files.exists(OLD));
        assertFalse(Files.exists(SavedFile.PENDING));
    }
}
