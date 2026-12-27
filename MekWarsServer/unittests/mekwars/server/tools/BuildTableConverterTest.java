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
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.when;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;
import java.util.concurrent.ConcurrentHashMap;

import megamek.common.Configuration;
import megamek.common.loaders.MekSummary;
import megamek.common.loaders.MekSummaryCache;
import mekwars.common.Unit;
import mekwars.server.campaign.BuildTable;
import mekwars.server.campaign.CampaignMain;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.mockito.MockedStatic;

/**
 * Checks that factories get the same units with the same chances from converted build tables.
 */
class BuildTableConverterTest {
    private static final String ROOT = "converter-test";
    /**
     * The tables of the server are always below {@code data/buildtables}. This test converts only a part of it, because
     * other tests use the rest at the same time.
     */
    private static final Path SERVER_TABLES = Path.of("data", "buildtables", ROOT);
    private static final String FOLDER = ROOT + "/tables";

    @TempDir
    private Path temporaryFolder;
    private Path folder;
    private CampaignMain previousCampaign;
    private File previousUnits;
    private MockedStatic<MekSummaryCache> cacheAccess;
    private final Map<String, MekSummary> unitsByName = new HashMap<>();
    private final Map<String, MekSummary> unitsByFile = new HashMap<>();
    private final List<MekSummary> units = new ArrayList<>();

    @BeforeEach
    void setUp() throws IOException {
        folder = Files.createDirectories(SERVER_TABLES.resolve("tables"));
        previousCampaign = CampaignMain.campaignMain;
        previousUnits = Configuration.unitsDir();
        CampaignMain.campaignMain = mock(CampaignMain.class);
        Configuration.setUnitsDir(temporaryFolder.toFile());
        MekSummaryCache cache = mock(MekSummaryCache.class);
        when(cache.getMek(anyString())).thenAnswer(call -> {
            String name = call.getArgument(0);
            return unitsByName.getOrDefault(name, unitsByFile.get(name));
        });
        when(cache.getAllMeks()).thenAnswer(call -> units.toArray(new MekSummary[0]));
        cacheAccess = mockStatic(MekSummaryCache.class);
        cacheAccess.when(MekSummaryCache::getInstance).thenReturn(cache);

        addUnit("Locust LCT-1V", "Locust LCT-1V.mtf");
        addUnit("Wasp WSP-1A", "Wasp WSP-1A.mtf");
        // the name of the unit is not that of its file
        addUnit("Panther PNT-9R 'Katana'", "Panther PNT-9R.mtf");
        // two units with one name
        addUnit("Scout Mk. II", "Scout Mk. II.mtf");
        addUnit("Scout Mk. II", "Scout copy.mtf");
    }

    @AfterEach
    void tearDown() throws IOException {
        cacheAccess.close();
        CampaignMain.campaignMain = previousCampaign;
        Configuration.setUnitsDir(previousUnits);
        try (var files = Files.list(folder)) {
            for (Path file : files.toList()) {
                Files.delete(file);
            }
        }
        Files.delete(folder);
        Files.delete(SERVER_TABLES);
    }

    private void addUnit(String name, String file) {
        MekSummary unit = mock(MekSummary.class);
        when(unit.getName()).thenReturn(name);
        when(unit.getSourceFile()).thenReturn(new File(file));
        units.add(unit);
        unitsByName.put(name, unit);
        unitsByFile.put(file, unit);
    }

    private void writeOldTables() throws IOException {
        Files.write(folder.resolve("Common_Light.txt"), List.of("5 Locust LCT-1V.mtf", "2 Wasp WSP-1A.mtf"));
        Files.write(folder.resolve("Kurita_Light.txt"), List.of("3 Panther PNT-9R.mtf", "1 Scout Mk. II.mtf",
              "1 Scout copy.mtf", "1 Unknown UNK-1.mtf", "", "4 Common", "2 Liao"));
        Files.write(folder.resolve("Welfare.txt"), List.of("1 Wasp WSP-1A.mtf", "1 Common"));
    }

    private BuildTableConverter.Result convert(boolean isDryRun) throws IOException {
        return new BuildTableConverter(SERVER_TABLES, temporaryFolder.resolve("old")).convert(isDryRun);
    }

    /** Lets the factory draw with all numbers for the first and the second table, and counts the units. */
    private Map<String, Integer> build(String faction) {
        int combinations = 12 * 7;
        Map<String, Integer> result = new TreeMap<>();
        for (int combination = 0; combination < combinations; combination++) {
            List<Integer> numbers = new ArrayList<>(List.of(combination / 7, combination % 7));
            doAnswer(call -> {
                int number = numbers.removeFirst();
                assertTrue(number < (int) call.getArgument(0));
                return number;
            }).when(CampaignMain.campaignMain).getRandomNumber(anyInt());
            result.merge(BuildTable.getUnitFilename(faction, "Light", Unit.MEK, FOLDER), 1, Integer::sum);
        }
        return result;
    }

    @Test
    void convertedTablesGiveTheSameUnits() throws IOException {
        writeOldTables();
        // 3 of 12 for the Panther, and 6 of 12 for the Common table, which the missing table of Liao stands for
        Map<String, Integer> expected = new TreeMap<>(Map.of("Panther PNT-9R.mtf", 21, "Scout Mk. II.mtf", 7,
              "Scout copy.mtf", 7, "Unknown UNK-1.mtf", 7, "Locust LCT-1V.mtf", 30, "Wasp WSP-1A.mtf", 12));
        assertEquals(expected, build("Kurita"));

        BuildTableConverter.Result result = convert(false);
        assertEquals(3, result.converted());
        assertEquals(0, result.unchanged());
        assertEquals(4, result.messages().size(), result.messages().toString());
        assertEquals(List.of("Kurita_Light", "Panther PNT-9R 'Katana',3", "Scout Mk. II.mtf,1", "Scout copy.mtf,1",
                    "Unknown UNK-1.mtf,1", "@Common_Light,4", "@Liao_Light,2"),
              Files.readAllLines(folder.resolve("Kurita_Light.txt")));
        assertEquals("5 Locust LCT-1V.mtf",
              Files.readAllLines(temporaryFolder.resolve("old").resolve("tables").resolve("Common_Light.txt")).getFirst());
        assertEquals(expected, build("Kurita"));

        assertEquals(3, convert(false).alreadyConverted());
    }

    @Test
    void checkChangesNothing() throws IOException {
        writeOldTables();
        assertEquals(3, convert(true).converted());
        assertEquals("5 Locust LCT-1V.mtf", Files.readAllLines(folder.resolve("Common_Light.txt")).getFirst());
        assertTrue(Files.notExists(temporaryFolder.resolve("old")));
    }

    @Test
    void welfareTableRefersToLightMeks() throws IOException {
        writeOldTables();
        convert(false);
        assertEquals(List.of("Welfare", "Wasp WSP-1A,1", "@Common_Light,1"),
              Files.readAllLines(folder.resolve("Welfare.txt")));
        when(CampaignMain.campaignMain.getRandomNumber(anyInt())).thenReturn(1, 0);
        assertEquals("Locust LCT-1V.mtf", BuildTable.getUnitFilename(folder.resolve("Welfare.txt").toString()));
    }

    @Test
    void savedTablesKeepTheirSyntax() throws IOException {
        writeOldTables();
        File oldTable = folder.resolve("Kurita_Light.txt").toFile();
        ConcurrentHashMap<String, Integer> entries = BuildTable.loadBuildTable(oldTable);
        assertEquals(4, entries.get("@Common"));
        BuildTable.saveBuildTableFile(oldTable, entries);
        assertTrue(Files.readAllLines(oldTable.toPath()).contains("4 Common"));
        assertEquals(entries, BuildTable.loadBuildTable(oldTable));

        convert(false);
        assertEquals(entries, BuildTable.loadBuildTable(oldTable));
        BuildTable.saveBuildTableFile(oldTable, entries);
        assertTrue(Files.readAllLines(oldTable.toPath()).contains("Panther PNT-9R 'Katana',3"));
        assertEquals(entries, BuildTable.loadBuildTable(oldTable));
    }

    @Test
    void tablesThatReferToEachOtherEnd() throws IOException {
        Files.write(folder.resolve("Common_Light.txt"), List.of("1 Common"));
        assertEquals("Error OMG URFD.mtf", BuildTable.getUnitFilename("Common", "Light", Unit.MEK, FOLDER));
    }
}
