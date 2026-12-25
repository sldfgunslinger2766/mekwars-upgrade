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

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Collection;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;

import megamek.common.universe.Faction2;
import megamek.common.universe.Factions2;
import mekwars.server.campaign.SHouse;
import mekwars.server.campaign.util.XMLFactionDataParser;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/**
 * Tests the faction generator with the current faction data of MegaMek.
 */
class FactionGeneratorTest {
    private static Collection<Faction2> megaMekFactions;

    @TempDir
    private Path directory;

    @BeforeAll
    static void readFactions() {
        megaMekFactions = new Factions2(FactionGeneratorMain.DEFAULT_DATA.toString()).getFactions();
    }

    private static Map<String, GeneratedFaction> select(int year, FactionSelection selection) {
        return FactionGenerator.select(megaMekFactions, year, selection).stream()
              .collect(Collectors.toMap(GeneratedFaction::key, Function.identity()));
    }

    @Test
    void selectsTheFactionsOfTheYear() {
        Map<String, GeneratedFaction> successionWars = select(3025, FactionSelection.ALL);
        assertTrue(successionWars.keySet().containsAll(Set.of("CC", "CS", "DC", "FS", "FWL", "LA", "TC", "MERC")));
        assertFalse(successionWars.containsKey("FRR"));
        assertFalse(successionWars.containsKey("SL"));
        assertTrue(select(3040, FactionSelection.ALL).containsKey("FRR"));
    }

    @Test
    void leavesOutMinorFactions() {
        Map<String, GeneratedFaction> factions = select(3040, FactionSelection.NO_MINOR);
        assertTrue(factions.keySet().containsAll(Set.of("CC", "FC", "MOC")));
        assertFalse(factions.containsKey("FRR"));
        assertFalse(factions.containsKey("SIC"));
        assertFalse(factions.containsKey("AXP"));
    }

    @Test
    void selectsOnlyPlayableFactions() {
        Map<String, GeneratedFaction> factions = select(3025, FactionSelection.PLAYABLE);
        assertTrue(factions.keySet().containsAll(Set.of("CC", "CS", "FS", "TC", "CSJ", "MERC", "PIR")));
        for (String key : List.of("AXP", "OC", "CB", "Periphery", "FRR")) {
            assertFalse(factions.containsKey(key), key);
        }
        assertTrue(select(3040, FactionSelection.PLAYABLE).containsKey("FRR"));
    }

    @Test
    void leavesOutPlaceholders() {
        Map<String, GeneratedFaction> factions = select(3060, FactionSelection.ALL);
        for (String key : List.of("ABN", "UND", "NONE", "IS", "CLAN", "Periphery", "IND", "DIS", "REB")) {
            assertFalse(factions.containsKey(key), key);
        }
    }

    @Test
    void usesNameAndColorOfTheYear() {
        assertEquals(new GeneratedFaction("FS", "Federated Suns", "#ffdd00", false), select(3025, FactionSelection.ALL).get("FS"));
        assertEquals("ComStar", select(3025, FactionSelection.ALL).get("CS").name());
        assertEquals("Lyran Alliance", select(3060, FactionSelection.ALL).get("LA").name());
        assertTrue(select(3025, FactionSelection.ALL).get("MERC").mercenary());
    }

    @Test
    void namesAreSafeAndUniqueInEveryYear() {
        assertEquals("Clan Hells Horses", FactionGenerator.toSafeName("Clan Hell's Horses"));
        assertEquals("Escorpion Imperio", FactionGenerator.toSafeName("Escorpi\u00f3n Imperio"));
        assertEquals("Outpost 27", FactionGenerator.toSafeName("\"Outpost #27\""));
        for (int year = 2100; year <= 3160; year++) {
            Set<String> names = new HashSet<>();
            for (GeneratedFaction faction : FactionGenerator.select(megaMekFactions, year, FactionSelection.ALL)) {
                assertFalse(faction.name().isBlank(), faction.key());
                assertTrue(names.add(faction.name().toLowerCase()), year + " " + faction.name());
            }
        }
    }

    @Test
    void serverReadsTheFile() throws IOException {
        Path output = directory.resolve("factions.xml");
        List<GeneratedFaction> factions = FactionGenerator.select(megaMekFactions, 3025, FactionSelection.ALL);
        assertNull(FactionGenerator.write(factions, output));

        List<SHouse> houses = new XMLFactionDataParser(output.toString()).getFactions();
        assertEquals(factions.size(), houses.size());
        for (int index = 0; index < houses.size(); index++) {
            GeneratedFaction faction = factions.get(index);
            SHouse house = houses.get(index);
            assertEquals(faction.name(), house.getName());
            assertEquals(faction.key(), house.getAbbreviation());
            assertEquals(faction.color(), house.getHouseColor());
            assertEquals(faction.color(), house.getHousePlayerColor());
            assertEquals(faction.mercenary(), house.isMercHouse());
        }
    }

    @Test
    void replacesAFileOnlyWhenAsked() throws IOException {
        Path output = Files.writeString(directory.resolve("factions.xml"), "old");
        String[] arguments = { "--year", "3025", "--no-minor", "--output", output.toString() };
        assertEquals(1, FactionGeneratorMain.run(arguments));
        assertEquals("old", Files.readString(output));

        List<GeneratedFaction> factions = FactionGenerator.select(megaMekFactions, 3025, FactionSelection.NO_MINOR);
        Path firstBackup = FactionGenerator.write(factions, output);
        assertNotNull(firstBackup);
        assertEquals("old", Files.readString(firstBackup));
        Path secondBackup = FactionGenerator.write(factions, output);
        assertNotNull(secondBackup);
        assertEquals("old", Files.readString(firstBackup));
        assertEquals(Files.readString(output), Files.readString(secondBackup));
    }

    @Test
    void findsPlanetsWithoutOwner() throws IOException {
        Path planets = Files.writeString(directory.resolve("planets.xml"),
              "<FACTION>Davion</FACTION><FACTION>Federated Suns</FACTION><FACTION>Training</FACTION>");
        List<GeneratedFaction> factions = FactionGenerator.select(megaMekFactions, 3025, FactionSelection.ALL);
        assertEquals(Set.of("Davion"), FactionGenerator.findMissingPlanetOwners(factions, planets, "Training"));
    }

    @Test
    void readsTheCommandLine() {
        FactionGeneratorMain.Options options = FactionGeneratorMain.parse("--year", "3052", "--no-minor");
        assertEquals(3052, options.year());
        assertEquals(FactionSelection.NO_MINOR, options.selection());
        assertFalse(options.overwrite());
        assertEquals(FactionGeneratorMain.DEFAULT_OUTPUT, options.output());
        assertThrows(IllegalArgumentException.class, () -> FactionGeneratorMain.parse("--no-minor"));
        assertThrows(IllegalArgumentException.class, () -> FactionGeneratorMain.parse("--year", "soon"));
        assertThrows(IllegalArgumentException.class, () -> FactionGeneratorMain.parse("--year"));
        assertThrows(IllegalArgumentException.class, () -> FactionGeneratorMain.parse("--years", "3025"));
    }

    @Test
    void readsTheChoiceOfFactions() {
        FactionGeneratorMain.Options options =
              FactionGeneratorMain.parse("--year", "3025", "--playable-only", "--planets");
        assertEquals(FactionSelection.PLAYABLE, options.selection());
        assertNotNull(options.map());
        assertFalse(options.map().keepHidden());
        options = FactionGeneratorMain.parse("--year", "3025", "--playable-only", "--planets", "--keep-hidden-worlds");
        assertNotNull(options.map());
        assertTrue(options.map().keepHidden());
        assertEquals(FactionSelection.MASTER_UNIT_LIST, FactionGeneratorMain.parse("--year", "3025").selection());
        options = FactionGeneratorMain.parse("--year", "3025", "--planets", "--keep-hidden-worlds");
        assertNotNull(options.map());
        assertTrue(options.map().keepHidden());
        assertThrows(IllegalArgumentException.class,
              () -> FactionGeneratorMain.parse("--year", "3025", "--playable-only", "--no-minor"));
        assertThrows(IllegalArgumentException.class,
              () -> FactionGeneratorMain.parse("--year", "3025", "--all-factions", "--planets", "--keep-hidden-worlds"));
        assertThrows(IllegalArgumentException.class,
              () -> FactionGeneratorMain.parse("--year", "3025", "--playable-only", "--keep-hidden-worlds"));
    }

    @Test
    void generatesTheFileAndReportsWhatIsLeftToDo() throws IOException {
        Files.writeString(directory.resolve("planets.xml"),
              "<FACTION>Davion</FACTION><FACTION>Solaris Training Company</FACTION>");
        Path output = directory.resolve("factions.xml");
        String report = FactionGeneratorMain.generate(
              FactionGeneratorMain.parse("--year", "3025", "--all-factions", "--output", output.toString()));
        assertTrue(Files.exists(output));
        assertTrue(report.contains("Federated Suns"), report);
        assertTrue(report.contains("Davion"), report);
        assertFalse(report.contains("Solaris Training Company"), report);
    }

    @Test
    void readsTheNameOfTheTrainingFaction() throws IOException {
        Path config = directory.resolve("campaignconfig.txt");
        assertEquals("Solaris Training Company", FactionGeneratorMain.readTrainingFactionName(config));
        Files.writeString(config, "NewbieHouseName=Academy");
        assertEquals("Academy", FactionGeneratorMain.readTrainingFactionName(config));
    }

    @Test
    void reportsMissingData() {
        assertThrows(IOException.class, () -> FactionGenerator.generate(directory, 3025, FactionSelection.ALL));
    }
}
