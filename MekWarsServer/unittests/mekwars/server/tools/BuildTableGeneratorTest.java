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
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

import mekwars.common.Unit;
import mekwars.server.tools.BuildTableGenerator.CampaignFaction;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/**
 * Checks the build tables that are made from units and their chances, and the command line of the generator.
 */
class BuildTableGeneratorTest {
    private static final double TOLERANCE = 1.0e-9;
    private static final CampaignFaction SUNS = new CampaignFaction("Federated Suns", "FS");
    private static final CampaignFaction JAGUAR = new CampaignFaction("Clan Smoke Jaguar", "CSJ");
    private static final CampaignFaction PERIPHERY = new CampaignFaction("Periphery", "PER");
    private static final CampaignFaction UNKNOWN = new CampaignFaction("Alfirk", "ALF");

    @TempDir
    private Path folder;

    /** Has light Meks only. Units for the best quality have the ending {@code -best}. */
    private static final class TestSource implements UnitSource {
        private final Map<String, Map<String, Double>> units = new HashMap<>();

        private TestSource() {
            units.put("IS", Map.of("Wasp.mtf", 0.75, "Locust.mtf", 0.25));
            units.put("FS", Map.of("Wasp.mtf", 0.5, "Valkyrie.mtf", 0.4996, "Dasher.mtf", 0.0004));
            units.put("CSJ", Map.of("Mist Lynx.mtf", 1.0));
            units.put("Periphery", Map.of("Locust.mtf", 1.0));
        }

        @Override
        public boolean hasFaction(String faction) {
            return units.containsKey(faction);
        }

        @Override
        public boolean isClan(String faction) {
            return faction.equals("CSJ");
        }

        @Override
        public Map<String, Double> getChances(Query query) {
            if ((query.unitType() != Unit.MEK) || (query.weightClass() != Unit.LIGHT)) {
                return Map.of();
            }
            Map<String, Double> chances = new HashMap<>();
            String ending = (query.quality() == BEST_QUALITY) ? "-best.mtf" : ".mtf";
            units.get(query.faction()).forEach((unit, chance) -> chances.put(unit.replace(".mtf", ending), chance));
            return chances;
        }
    }

    private static BuildTableGenerator.Result generate(int year, int rewardQuality) {
        BuildTableGenerator.Settings settings = new BuildTableGenerator.Settings(year,
              List.of(Unit.MEK, Unit.INFANTRY), UnitSource.ANY_QUALITY, rewardQuality, 1000);
        return new BuildTableGenerator(new TestSource(), settings, file -> file.replace(".mtf", ""))
                     .generate(List.of(SUNS, JAGUAR, PERIPHERY, UNKNOWN));
    }

    @Test
    void factionTablesHaveWeightsLikeTheChances() {
        BuildTableGenerator.Result result = generate(3025, UnitSource.BEST_QUALITY);

        // units with equal weights are in the order of their names, and the very rare one is left out
        assertEquals(List.of("Federated Suns_Light", "Valkyrie,500", "Wasp,500"),
              result.tables().get("standard/Federated Suns_Light.txt"));
        assertEquals(List.of("Federated Suns_Light", "Valkyrie-best,500", "Wasp-best,500"),
              result.tables().get("reward/Federated Suns_Light.txt"));
        assertEquals(List.of("Periphery_Light", "Locust,1000"), result.tables().get("standard/Periphery_Light.txt"));
        assertEquals(List.of("Alfirk"), result.factionsWithoutData());
        assertEquals(Map.of("Clan Smoke Jaguar", 1, "Federated Suns", 1, "Periphery", 1), result.factionTables());
        boolean hasEmptyTables = result.tables().keySet().stream().anyMatch(path -> !path.endsWith("_Light.txt"));
        assertFalse(hasEmptyTables, "there are only light Meks");
    }

    @Test
    void sharedTablesHaveCommonAndRareUnits() {
        Map<String, List<String>> tables = generate(3025, UnitSource.ANY_QUALITY).tables();

        assertEquals(List.of("Common_Light", "Wasp,750", "Locust,250"), tables.get("standard/Common_Light.txt"));
        assertEquals(tables.get("standard/Common_Light.txt"), tables.get("rare/Common_Light.txt"));
        // the units of the Clans are not for sale before the invasion
        assertEquals(List.of("Rare_Light", "Valkyrie,999", "Dasher,1"), tables.get("rare/Rare_Light.txt"));
        assertEquals(tables.get("rare/Rare_Light.txt"), tables.get("reward/Rare_Light.txt"));
        assertEquals(tables.get("rare/Rare_Light.txt"), tables.get("standard/Rare_Light.txt"));
        assertTrue(generate(3052, UnitSource.ANY_QUALITY).tables().get("rare/Rare_Light.txt")
                         .contains("Mist Lynx,667"));
    }

    @Test
    void salvageIsPartOfTheTable() {
        Map<String, Double> own = Map.of("Wasp.mtf", 0.5, "Valkyrie.mtf", 0.5);
        Map<String, Double> result = ForceGeneratorSource.addSalvage(own,
              Map.of(Map.of("Wasp.mtf", 1.0), 3.0, Map.of("Panther.mtf", 1.0), 1.0), 0.2);

        assertEquals(0.55, result.get("Wasp.mtf"), TOLERANCE);
        assertEquals(0.4, result.get("Valkyrie.mtf"), TOLERANCE);
        assertEquals(0.05, result.get("Panther.mtf"), TOLERANCE);
        assertEquals(own, ForceGeneratorSource.addSalvage(own, Map.of(), 0.2), "nobody to take salvage from");
    }

    @Test
    void commandLineIsRead() {
        BuildTableGeneratorMain.Options options = BuildTableGeneratorMain.parse("--year", "3052", "--types",
              "mek,ProtoMek", "--quality", "2", "--reward-quality", "any", "--total", "500", "--vtols",
              "--remove-others", "--output", "tables");

        assertEquals(new BuildTableGenerator.Settings(3052, List.of(Unit.MEK, Unit.PROTOMEK), 2,
              UnitSource.ANY_QUALITY, 500), options.settings());
        assertTrue(options.hasVtols() && options.removeOthers());
        assertEquals(Path.of("tables"), options.output());
        for (String[] wrong : List.of(new String[] { "--year" }, new String[] { "--year", "x" },
              new String[] { "--year", "3025", "--quality", "6" }, new String[] { "--year", "3025", "--types", "Foo" },
              new String[] { "--foo" })) {
            assertThrows(IllegalArgumentException.class, () -> BuildTableGeneratorMain.parse(wrong));
        }
    }

    @Test
    void campaignYearIsRead() throws IOException {
        Path config = folder.resolve("campaignconfig.txt");
        assertNull(BuildTableGeneratorMain.readCampaignYear(config));
        Files.writeString(config, "CampaignYear=3039\n");
        assertEquals(3039, BuildTableGeneratorMain.readCampaignYear(config));
        Files.writeString(config, "CampaignYear=\n");
        assertNull(BuildTableGeneratorMain.readCampaignYear(config));
    }

    @Test
    void factionsAreRead() throws IOException {
        Path file = folder.resolve("factions.xml");
        String faction = "<FACTIONS><FACTION><NAME>%s</NAME><ABBREVIATION>FS</ABBREVIATION></FACTION></FACTIONS>";
        Files.writeString(file, faction.formatted("Federated Suns"));
        assertEquals(List.of(SUNS), BuildTableGeneratorMain.readFactions(file));
        Files.writeString(file, faction.formatted("../Suns"));
        assertThrows(IOException.class, () -> BuildTableGeneratorMain.readFactions(file));
    }

    @Test
    void otherTablesAreOnlyRemovedOnRequest() throws IOException {
        Path standard = Files.createDirectories(folder.resolve("standard"));
        Path davion = Files.writeString(standard.resolve("Davion_Light.txt"), "Davion_Light\nWasp,1\n");
        Path welfare = Files.writeString(standard.resolve("Welfare.txt"), "Welfare\n@Common_Light,1\n@Davion_Light,1\n");
        Map<String, List<String>> tables = Map.of("standard/Common_Light.txt", List.of("Common_Light", "Wasp,1"));

        assertEquals(List.of("standard/Davion_Light.txt"), BuildTableGeneratorMain.write(tables, folder, false));
        assertTrue(Files.exists(davion));
        assertEquals(List.of(), BuildTableGeneratorMain.findBrokenWelfareEntries(folder));

        BuildTableGeneratorMain.write(tables, folder, true);
        assertTrue(Files.notExists(davion));
        assertTrue(Files.exists(welfare));
        assertEquals(List.of("Common_Light", "Wasp,1"), Files.readAllLines(standard.resolve("Common_Light.txt")));
        assertEquals(List.of("standard/Welfare.txt: Davion_Light"),
              BuildTableGeneratorMain.findBrokenWelfareEntries(folder));
    }

    @Test
    void welfareTableIsMadeIfItIsMissing() throws IOException {
        BuildTableGeneratorMain.write(Map.of("standard/Common_Light.txt", List.of("Common_Light", "Wasp,1")), folder,
              false);
        assertEquals(List.of("Welfare", "@Common_Light,1"),
              Files.readAllLines(folder.resolve("standard").resolve("Welfare.txt")));
        assertEquals(List.of(), BuildTableGeneratorMain.findBrokenWelfareEntries(folder));
    }
}
