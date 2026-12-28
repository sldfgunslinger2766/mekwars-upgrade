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

package mekwars.dedicatedhost;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.CALLS_REAL_METHODS;
import static org.mockito.Mockito.mock;

import java.io.IOException;
import java.lang.reflect.Field;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.attribute.FileTime;
import java.time.Duration;
import java.time.Instant;
import java.util.List;

import mekwars.common.campaign.clientutils.GameHost;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/** Tests the saved games of a host, and the files that the server sends to it. */
class MWDedHostFilesTest {
    /** Fixed names below the folder the tests run in; each test removes what it made. */
    private static final Path SAVES = Path.of("savegames");
    private static final Path OP_FILE = Path.of("data", "operations", "short", "HostTestOp.txt");
    private static final Path MUL_FILE = Path.of("data", "armies", "HostTest.mul");

    private final MWDedHost host = mock(MWDedHost.class, CALLS_REAL_METHODS);

    @BeforeEach
    @AfterEach
    void removeFiles() throws IOException {
        Files.deleteIfExists(OP_FILE);
        Files.deleteIfExists(MUL_FILE);
        if (Files.isDirectory(SAVES)) {
            try (var files = Files.list(SAVES)) {
                for (Path file : files.toList()) {
                    Files.delete(file);
                }
            }
            Files.delete(SAVES);
        }
    }

    private static Path save(String name, Duration age) throws IOException {
        Files.createDirectories(SAVES);
        Path file = Files.writeString(SAVES.resolve(name), "x");
        Files.setLastModifiedTime(file, FileTime.from(Instant.now().minus(age)));
        return file;
    }

    @Test
    void theNewestAutomaticSaveIsChosenFromAllKinds() throws IOException {
        save("autosave.sav.gz", Duration.ofHours(3));
        save("Round-4-autosave.sav.gz", Duration.ofHours(1));
        save("mine.sav.gz", Duration.ZERO);

        assertEquals("Round-4-autosave.sav.gz", host.getParanoidAutoSave());
    }

    @Test
    void withoutSavedGamesTheUsualAutoSaveNameIsUsed() {
        assertEquals("autosave.sav", host.getParanoidAutoSave());
    }

    @Test
    void oldSavedGamesAreDeleted() throws Exception {
        Path old = save("old.sav", Duration.ofDays(10));
        Path recent = save("recent.sav", Duration.ofDays(1));
        Field days = GameHost.class.getDeclaredField("savedGamesMaxDays");
        days.setAccessible(true);
        days.set(host, 5);

        host.clearSavedGames();

        assertFalse(Files.exists(old));
        assertTrue(Files.exists(recent));
    }

    @Test
    void theSaveFolderIsMadeIfItIsMissing() {
        host.clearSavedGames();

        assertTrue(Files.isDirectory(SAVES));
    }

    @Test
    void operationAndArmyFilesAreWritten() throws IOException {
        host.retrieveOpData("short", "HostTestOp#Name=Raid#Info=(pound)1");
        host.retrieveMul("HostTest.mul#<unit/>");

        assertEquals(List.of("Name=Raid", "Info=#1"), Files.readAllLines(OP_FILE));
        assertEquals(List.of("<unit/>"), Files.readAllLines(MUL_FILE));
    }

    @Test
    void armyFilesStayInTheirFolder() throws IOException {
        Path escaped = Path.of("data", "HostTestEscaped.mul");
        try {
            host.retrieveMul("../HostTestEscaped.mul#text");

            assertFalse(Files.exists(escaped));
        } finally {
            Files.deleteIfExists(escaped);
        }
    }

    @Test
    void operationFilesStayInTheirFolder() throws IOException {
        Path escaped = Path.of("data", "HostTestEscaped.txt");
        try {
            host.retrieveOpData("short", "../../HostTestEscaped#text");

            assertFalse(Files.exists(escaped));
        } finally {
            Files.deleteIfExists(escaped);
        }
    }

    @Test
    void listsOfNamesLoseBlanksAndEmptyEntries() {
        assertEquals(List.of("a", "b c"), host.splitString(" a ,, ,b c,", ","));
    }

    @Test
    void savesOfRoundsAreAutoSaves() {
        MWDedHost.AutoSaveFilter filter = new MWDedHost.AutoSaveFilter();

        assertTrue(filter.accept(null, "autosave.sav.gz"));
        assertTrue(filter.accept(null, "Round-12-autosave_2026.sav.gz"));
        assertFalse(filter.accept(null, "Round-12-mine.sav.gz"));
    }
}
