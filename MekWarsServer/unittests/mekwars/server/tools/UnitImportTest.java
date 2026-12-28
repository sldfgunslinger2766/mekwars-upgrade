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
package mekwars.server.tools;

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.CancellationException;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;
import java.util.zip.ZipOutputStream;

import megamek.common.loaders.MekFileParser;
import megamek.common.units.Entity;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/**
 * Checks the import of custom units with files in the format of 2021, from the archives of the server template.
 */
class UnitImportTest {
    private static final Path ARCHIVES =
          Path.of(System.getProperty("mekwars.buildTables")).resolveSibling("mechfiles");
    private static final Path UNIT_FILES = Path.of(System.getProperty("mekwars.unitFiles"));

    @TempDir
    private Path folder;
    private Path old;
    private Path target;

    @BeforeEach
    void createFolders() throws IOException {
        old = Files.createDirectories(folder.resolve("old/data/mekfiles"));
        target = folder.resolve("new/custom");
    }

    private static String readOldFile(String archive, String entry) throws IOException {
        try (ZipFile zipFile = new ZipFile(ARCHIVES.resolve(archive).toFile());
              InputStream input = zipFile.getInputStream(zipFile.getEntry(entry))) {
            return new String(input.readAllBytes(), StandardCharsets.UTF_8).replace("\r\n", "\n");
        }
    }

    private static String createOldMek(String model) throws IOException {
        // CHECKSTYLE IGNORE ForbiddenWords FOR 1 LINES
        return readOldFile("mechs.zip", "3039u/Javelin JVN-10N.mtf").replaceFirst("JVN-10N", model);
    }

    private static String createOldTank(String model) throws IOException {
        return readOldFile("Vehicles.zip", "3039u/Scorpion Light Tank.blk")
                     .replaceFirst("(?s)<Model>.*?</Model>", "<Model>\n" + model + "\n</Model>");
    }

    private UnitImport.Result run(boolean isConverting) throws IOException {
        return new UnitImport(UNIT_FILES, UnitImportTest::findUnitFile, isConverting, () -> false)
                     .run(folder.resolve("old"), target, ARCHIVES, folder.resolve("scratch"));
    }

    private static String findUnitFile(String name) {
        return Set.of("Javelin JVN-10N", "New Javelin.mtf").contains(name) ? "New Javelin.mtf" : null;
    }

    private static Entity load(Path file) throws Exception {
        return new MekFileParser(file.toFile()).getEntity();
    }

    @Test
    void convertsOldFilesWithoutChangingTheUnits() throws Exception {
        Path mek = Files.writeString(old.resolve("My Javelin.mtf"), createOldMek("MINE-1"));
        Path tank = Files.writeString(Files.createDirectories(old.resolve("a/b")).resolve("My Tank.BLK"),
              createOldTank("(Mine)"));
        UnitImport.Result result = run(true);

        assertEquals(Set.of("My Javelin.mtf", "My Tank.BLK"), result.files());
        assertEquals(List.of(), result.unchanged());
        assertEquals(List.of(), result.unreadable());
        for (Path file : List.of(mek, tank)) {
            Path converted = target.resolve(file.getFileName());
            assertFalse(Files.readString(converted).equals(Files.readString(file)));
            Entity before = load(file);
            Entity after = load(converted);
            assertEquals(before.getShortNameRaw(), after.getShortNameRaw());
            assertEquals(before.calculateBattleValue(), after.calculateBattleValue());
            assertEquals(before.getEquipment().size(), after.getEquipment().size());
        }
        assertTrue(Files.readString(target.resolve("My Javelin.mtf")).contains("model:MINE-1"));
    }

    @Test
    void copiesFilesWithoutConversion() throws IOException {
        Path mek = Files.writeString(old.resolve("My Javelin.mtf"), createOldMek("MINE-1"));
        assertEquals(Set.of("My Javelin.mtf"), run(false).files());
        assertArrayEquals(Files.readAllBytes(mek), Files.readAllBytes(target.resolve("My Javelin.mtf")));
    }

    @Test
    void leavesOutUnitsOfMegaMekAndOtherFiles() throws IOException {
        Files.writeString(old.resolve("Renamed.mtf"), createOldMek("JVN-10N"));
        Files.copy(UNIT_FILES.resolve("meks/3039u/Atlas AS7-D.mtf"), old.resolve("Atlas AS7-D.mtf"));
        Files.writeString(old.resolve("Ancient.hmp"), "x");
        Files.writeString(Files.createDirectories(old.resolve("unsupported")).resolve("No.mtf"),
              createOldMek("NO-1"));
        UnitImport.Result result = run(true);
        assertEquals(Set.of(), result.files());
        assertEquals(2, result.knownCount());
        assertEquals(List.of(), result.unreadable());
        assertFalse(Files.exists(target));
    }

    @Test
    void readsArchives() throws IOException {
        Path archives = Files.createDirectories(folder.resolve("old/data/mechfiles"));
        // comes with every server
        Files.copy(ARCHIVES.resolve("unsupported.zip"), archives.resolve("unsupported.zip"));
        try (ZipOutputStream archive = new ZipOutputStream(Files.newOutputStream(archives.resolve("mine.zip")))) {
            archive.putNextEntry(new ZipEntry("../../../My Javelin.mtf"));
            archive.write(createOldMek("MINE-1").getBytes(StandardCharsets.UTF_8));
            archive.putNextEntry(new ZipEntry("again/Copy.mtf"));
            archive.write(createOldMek("MINE-1").getBytes(StandardCharsets.UTF_8));
        }
        Files.writeString(archives.resolve("broken.zip"), "this is no archive");
        UnitImport.Result result = run(true);
        assertEquals(Set.of("My Javelin.mtf"), result.files());
        assertTrue(Files.exists(target.resolve("My Javelin.mtf")));
        assertEquals(1, result.knownCount());
        assertEquals(1, result.unreadable().size());
        assertTrue(result.unreadable().getFirst().contains("broken.zip"));
    }

    @Test
    void renamesFilesWhoseNameIsTaken() throws IOException {
        Files.writeString(old.resolve("Atlas AS7-D.mtf"), createOldMek("MINE-1"));
        UnitImport.Result result = run(true);
        assertEquals(Set.of("Atlas AS7-D (2).mtf"), result.files());
        assertEquals(1, result.renamed().size());
    }

    @Test
    void reportsBrokenFiles() throws IOException {
        Files.writeString(old.resolve("Broken.mtf"), "nothing");
        Files.writeString(old.resolve("Broken.blk"), "nothing");
        UnitImport.Result result = run(true);
        assertEquals(Set.of(), result.files());
        assertEquals(2, result.unreadable().size());
    }

    @Test
    void canBeStopped() throws IOException {
        Files.writeString(old.resolve("My Javelin.mtf"), createOldMek("MINE-1"));
        UnitImport unitImport = new UnitImport(UNIT_FILES, name -> null, true, () -> true);
        assertThrows(CancellationException.class,
              () -> unitImport.run(folder.resolve("old"), target, ARCHIVES, folder.resolve("scratch")));
    }

    @Test
    void checksFolders() throws IOException {
        Path server = Files.createDirectories(folder.resolve("new/server/data")).getParent();
        assertNull(UnitImport.findProblem(folder.resolve("old"), server));
        assertNull(UnitImport.findProblem(old, server));
        assertNotNull(UnitImport.findProblem(folder.resolve("missing"), server));
        assertNotNull(UnitImport.findProblem(server, server));
        assertNotNull(UnitImport.findProblem(folder, server));
    }

    @Test
    void differentUnitsInFilesWithTheSameNameAreBothImported() throws IOException {
        Files.writeString(Files.createDirectories(old.resolve("a")).resolve("Javelin.mtf"), createOldMek("MINE-1"));
        Files.writeString(Files.createDirectories(old.resolve("b")).resolve("Javelin.mtf"), createOldMek("MINE-2"));
        Files.writeString(Files.createDirectories(old.resolve("c")).resolve("Javelin.mtf"), createOldMek("MINE-1"));
        UnitImport.Result result = run(true);
        assertEquals(Set.of("Javelin.mtf", "Javelin (2).mtf"), result.files());
        assertEquals(List.of("Javelin.mtf -> Javelin (2).mtf"), result.renamed());
        assertTrue(Files.readString(target.resolve("Javelin.mtf")).contains("model:MINE-1"));
        assertTrue(Files.readString(target.resolve("Javelin (2).mtf")).contains("model:MINE-2"));
    }

    @Test
    void findsTheNewFilesOfUnitsThatMegaMekHas() throws IOException {
        Files.writeString(old.resolve("Old Javelin.mtf"), createOldMek("JVN-10N"));
        Files.writeString(old.resolve("New Javelin.mtf"), createOldMek("JVN-10N"));
        Files.writeString(old.resolve("A Mine.mtf"), createOldMek("MINE-1"));
        Files.writeString(old.resolve("B Mine.mtf"), createOldMek("MINE-1"));
        UnitImport.Result result = run(true);
        assertEquals(Set.of("A Mine.mtf"), result.files());
        assertEquals(3, result.knownCount());
        assertEquals(Map.of("B Mine.mtf", "A Mine.mtf", "Old Javelin.mtf", "New Javelin.mtf"), result.otherNames());
        // build tables do not always have the same upper case letters as the files
        assertEquals("New Javelin.mtf", result.otherNames().get("OLD javelin.mtf"));
    }
}
