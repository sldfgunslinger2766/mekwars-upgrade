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
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Collection;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.regex.Pattern;
import java.util.stream.Stream;

import megamek.common.loaders.MekFileParser;
import megamek.common.units.Entity;
import megamek.common.units.SmallCraft;
import mekhq.campaign.universe.PlanetarySystem;
import mekwars.common.CampaignData;
import mekwars.common.Unit;
import mekwars.common.UnitFactory;
import mekwars.server.campaign.CampaignMain;
import mekwars.server.campaign.SHouse;
import mekwars.server.campaign.SPlanet;
import mekwars.server.campaign.util.XMLFactionDataParser;
import mekwars.server.campaign.util.XMLPlanetDataParser;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

/**
 * Checks the factories that are made from unit files, with MegaMek's star systems and the map of the server template.
 */
class FactoryCreatorTest {
    private static final Path TEMPLATE = Path.of(System.getProperty("mekwars.buildTables")).getParent();
    private static final Path UNIT_FILES = Path.of(System.getProperty("mekwars.unitFiles"));
    private static final int YEAR = 3025;
    /** Only every so many files are compared with MegaMek, because it reads them slowly. */
    private static final int SAMPLE_STEP = 40;

    private static Collection<PlanetarySystem> systems;
    private static List<BuildTableGenerator.CampaignFaction> factions;
    private static String map;

    @TempDir
    private Path folder;

    @BeforeAll
    static void loadMap() throws IOException {
        systems = CanonSystemReader.loadSystems();
        factions = BuildTableGeneratorMain.readFactions(TEMPLATE.resolve("factions.xml"));
        map = Files.readString(TEMPLATE.resolve(MapGenerator.PLANETS)).replace("\r\n", "\n");
        // the template has factories of this tool; without units they are removed
        map = addFactories(map, YEAR, false, new FactoryReport());
    }

    private static UnitFile createUnit(int unitType, int weightClass, String manufacturers, String worlds) {
        return new UnitFile(unitType, "Test", weightClass, YEAR, false, UnitFile.toSites(manufacturers, worlds));
    }

    private static String addFactories(String planets, int year, boolean removeOthers, FactoryReport report,
          UnitFile... units) {
        return new FactoryCreator(systems, factions, year, new FactoryTables(Set.of()), report)
                     .addFactories(planets, List.of(units), InfantryWorlds.Choice.NONE, removeOthers);
    }

    private static String addInfantry(String planets, int year, InfantryWorlds.Choice choice, FactoryReport report) {
        return new FactoryCreator(systems, factions, year, new FactoryTables(Set.of()), report)
                     .addFactories(planets, List.of(), choice, false);
    }

    /** @return the name, size, founder and type of the factories */
    private static List<String> getFactories(String planets, String name) {
        String planet = planets.substring(planets.indexOf("<NAME>" + name + "</NAME>"));
        planet = planet.substring(0, planet.indexOf("</PLANET>"));
        return Pattern.compile("<UNITFACTORY>(.*?)</UNITFACTORY>", Pattern.DOTALL).matcher(planet).results()
                     .map(factory -> factory.group(1).replaceAll("\\s*<[^>]*>\\s*", "|").replaceAll("\\|+", "|"))
                     .toList();
    }

    @Test
    void readsMekFiles() throws IOException {
        Path file = Files.writeString(folder.resolve("Test.MTF"), """
              chassis:Test
              Era:3050
              techbase:Clan
              Mass:75
              manufacturer:Red Devil Industries|Coventry: Metal Works
              primaryfactory:Pandora|Coventry
              """);
        assertEquals(new UnitFile(Unit.MEK, "Mek", Unit.HEAVY, 3050, true,
              List.of(new UnitFile.Site("Red Devil Industries", "Pandora"),
                    new UnitFile.Site("Coventry: Metal Works", "Coventry"))), UnitFile.read(file));
    }

    @ParameterizedTest
    @CsvSource({ "Tank,60,Vehicle,Heavy", "VTOL,21,Vehicle,Light", "SupportTank,100,Vehicle,Assault",
                 "AeroSpaceFighter,70,Aero,Medium", "ConvFighter,45,Aero,Light", "ProtoMek,5,ProtoMek,Medium",
                 "Dropship,3500,Aero,Heavy", "SmallCraft,200,Aero,Heavy", "Jumpship,152000,Aero,Heavy",
                 "Warship,680000,Aero,Heavy", "SpaceStation,50000,Aero,Heavy",
                 "BattleArmor,0,BattleArmor,Light", "Infantry,3,Infantry,Light" })
    void blockFilesGetFactoriesOfTheirType(String type, String tonnage, String unitType, String weightClass)
          throws IOException {
        Path file = Files.writeString(folder.resolve("Test.blk"), """
              <UnitType>
              %s
              </UnitType>
              <tonnage>
              %s
              </tonnage>
              <weightclass>
              1
              </weightclass>
              <manufacturer>
              Maker
              </manufacturer>
              <primaryFactory>
              Robinson
              </primaryFactory>
              """.formatted(type, tonnage));
        String planets = addFactories(map, YEAR, false, new FactoryReport(), UnitFile.read(file));
        assertEquals(List.of("|Maker (%s %s)|%s|Federated Suns|%s|".formatted(weightClass, unitType, weightClass,
              unitType)), getFactories(planets, "Robinson"));
    }

    /** MekWars shows units with the type and weight class that MegaMek calculates. */
    @Test
    void typesAndWeightClassesAreThoseOfMegaMek() throws Exception {
        List<Path> files;
        try (Stream<Path> found = Files.walk(UNIT_FILES)) {
            files = found.filter(file -> file.toString().matches(".*\\.(mtf|blk)")).sorted().toList();
        }
        Set<Integer> types = new HashSet<>();
        for (int index = 0; index < files.size(); index += SAMPLE_STEP) {
            UnitFile unit = UnitFile.read(files.get(index));
            if (unit.unitType() == UnitFile.NO_TYPE) {
                continue;
            }
            Entity entity = new MekFileParser(files.get(index).toFile()).getEntity();
            assertEquals(Unit.getEntityType(entity), unit.unitType(), files.get(index).toString());
            // Unit.getEntityWeight calls spacecraft and all support vehicles light
            boolean isSpacecraft = entity.isLargeCraft() || (entity instanceof SmallCraft);
            if (!isSpacecraft && !entity.isSupportVehicle()) {
                assertEquals(Unit.getEntityWeight(entity), unit.weightClass(), files.get(index).toString());
            }
            types.add(unit.unitType());
        }
        assertEquals(6, types.size());
    }

    @ParameterizedTest
    @CsvSource(delimiter = '|', value = {
          "Hesperus II|false|Hesperus II", "Huntress (Phan City)|true|Huntress", "Arcadia (Rechlan)|true|Arcadia (Clan)",
          "Tiber (FWL)|false|Tiber (FWL)", "New Vandenberg|false|New Vandenburg", "Talon (Wernke)|true|Wernke (Talon)",
          "Galtor|false|Galtor III", "Mars|false|Terra", "Solaris VII|false|Solaris", "Haven (Colleen)|true|Colleen" })
    void findsWorlds(String name, boolean isClan, String system) {
        assertEquals(Set.of(system), new FactoryWorldFinder(systems, YEAR).find(name, isClan).systemIds());
    }

    @Test
    void findsListsOfWorldsAndReportsTheRest() {
        FactoryWorldFinder finder = new FactoryWorldFinder(systems, YEAR);
        assertEquals(Set.of("Tikonov", "Pinard"), finder.find("Tikonov, Pinard", false).systemIds());
        // two names of the same world
        assertEquals(1, finder.find("Carver V / Liberty", false).systemIds().size());
        assertEquals(Set.of("Falsterbo"), finder.find("Falsterbo", false).ambiguous());
        assertEquals(Set.of("Nowhere at all"), finder.find("Nowhere at all", false).unknown());
    }

    @Test
    void controllerOnTheFirstDayOfTheYearIsTheFounder() {
        UnitFile unit = createUnit(Unit.MEK, Unit.LIGHT, "Maker", "Sudeten");
        assertEquals(List.of("|Maker (Light Mek)|Light|Lyran Commonwealth|Mek|"),
              getFactories(addFactories(map, YEAR, false, new FactoryReport(), unit), "Sudeten"));
        FactoryReport report = new FactoryReport();
        assertEquals(List.of("|Maker (Light Mek)|Light|Clan Jade Falcon|Mek|"),
              getFactories(addFactories(map, 3052, false, report, unit), "Sudeten"));
        // the map of 3025 has another owner
        assertEquals(1, report.getOtherOwnerCount());
    }

    @Test
    void manufacturersHaveOneFactoryForEachTypeAndWeightClass() {
        FactoryReport report = new FactoryReport();
        String planets = addFactories(map, YEAR, false, report,
              createUnit(Unit.MEK, Unit.LIGHT, "Smith & Sons #1", "Robinson"),
              createUnit(Unit.MEK, Unit.LIGHT, "SMITH and Sons 1", "Robinson"),
              createUnit(Unit.MEK, Unit.HEAVY, "Smith & Sons #1|Unknown", "Robinson|Robinson"),
              createUnit(Unit.MEK, Unit.HEAVY, "Smith", "Unknown"),
              createUnit(UnitFile.NO_TYPE, Unit.LIGHT, "Smith", "Robinson"));
        assertEquals(List.of("|Local Manufacturer (Heavy Mek)|Heavy|Federated Suns|Mek|",
              "|Smith and Sons 1 (Light Mek)|Light|Federated Suns|Mek|",
              "|Smith and Sons 1 (Heavy Mek)|Heavy|Federated Suns|Mek|"), getFactories(planets, "Robinson"));
        assertEquals(3, report.getFactoryCount());
        assertEquals(Map.of("Test", 1), report.getUnsupportedUnits());
    }

    @Test
    void nextRunReplacesTheFactoriesAndKeepsTheOthers() {
        String planets = addFactories(map, YEAR, false, new FactoryReport(),
              createUnit(Unit.MEK, Unit.LIGHT, "First", "New Avalon|Robinson"));
        assertEquals(5, getFactories(planets, "New Avalon").size());

        FactoryReport report = new FactoryReport();
        String nextPlanets = addFactories(planets, YEAR, false, report,
              createUnit(Unit.MEK, Unit.LIGHT, "Second", "New Avalon"));
        assertEquals(5, getFactories(nextPlanets, "New Avalon").size());
        assertEquals(List.of(), getFactories(nextPlanets, "Robinson"));
        assertEquals(24, report.getOtherFactoryCount());
        // nothing but the factories changes
        assertEquals(map, addFactories(nextPlanets, YEAR, false, new FactoryReport()));

        assertEquals(List.of("|Second (Light Mek)|Light|Federated Suns|Mek|"), getFactories(addFactories(map, YEAR,
              true, new FactoryReport(), createUnit(Unit.MEK, Unit.LIGHT, "Second", "New Avalon")), "New Avalon"));
    }

    @Test
    void worldsWithoutPeopleOrOnOtherMapsHaveNoFactories() {
        FactoryReport report = new FactoryReport();
        String planets = map.replace("<NAME>Robinson</NAME>", "<NAME>Elsewhere</NAME>")
                               .replaceFirst("(<NAME>Elsewhere</NAME>\\s*<COMPPRODUCTION>100</COMPPRODUCTION>\\s*)<XCOOD>[^<]*",
                                     "$1<XCOOD>9999");
        String result = addFactories(planets, YEAR, false, report,
              createUnit(Unit.MEK, Unit.LIGHT, "Maker", "Dove|Robinson"));
        assertEquals(0, report.getFactoryCount());
        assertEquals(Set.of("Dove"), report.getSkippedWorlds(FactoryReport.Reason.ABANDONED));
        assertFalse(result.contains("Maker"));
    }

    @Test
    void serverReadsTheFactoriesOfAllUnitFiles() throws IOException {
        for (String file : List.of("factions.xml", MapGenerator.PLANETS)) {
            Files.copy(TEMPLATE.resolve(file), folder.resolve(file));
        }
        Path planetFile = folder.resolve(MapGenerator.PLANETS);
        String report = FactoryCreatorMain.create(FactoryCreatorMain.parse("--year", "3025", "--all-years", "--units",
              UNIT_FILES.toString(), "--factions", folder.resolve("factions.xml").toString(), "--planets",
              planetFile.toString()));
        assertTrue(Files.exists(folder.resolve("planets.xml.bak")), report);
        assertTrue(Files.readString(folder.resolve(FactoryCreatorMain.REPORT)).contains("## Hesperus II, "));

        CampaignMain previousCampaign = CampaignMain.campaignMain;
        try {
            CampaignData data = new CampaignData();
            CampaignMain campaign = mock(CampaignMain.class);
            when(campaign.getData()).thenReturn(data);
            when(campaign.getConfig(anyString())).thenReturn("Solaris Training Company");
            when(campaign.getHouseFromPartialString(anyString(), any()))
                  .thenAnswer(call -> data.getHouseByName(call.getArgument(0)));
            CampaignMain.campaignMain = campaign;
            new XMLFactionDataParser(folder.resolve("factions.xml").toString()).getFactions().forEach(data::addHouse);
            data.addHouse(new SHouse(data.getUnusedHouseID(), "Solaris Training Company", "#33CCCC", 4, 5, "SOL"));
            checkPlanets(new XMLPlanetDataParser(planetFile.toString()).getPlanets(), data);
        } finally {
            CampaignMain.campaignMain = previousCampaign;
        }
    }

    private static void checkPlanets(List<SPlanet> planets, CampaignData data) {
        int factoryCount = 0;
        Set<Integer> types = new HashSet<>();
        for (SPlanet planet : planets) {
            Set<String> names = new HashSet<>();
            for (UnitFactory factory : planet.getUnitFactories()) {
                if (!factory.getName().endsWith(")")) {
                    // from the template
                    continue;
                }
                factoryCount++;
                types.add(factory.getType());
                assertTrue(names.add(factory.getName().toLowerCase()), planet.getName() + " " + factory.getName());
                assertTrue(factory.getName().matches("[A-Za-z0-9 .()'-]+"), factory.getName());
                assertNotNull(data.getHouseByName(factory.getFounder()), factory.getFounder());
                assertTrue(factory.getName().endsWith("(%s %s)".formatted(factory.getSize(),
                      factory.getFullTypeString().trim())), factory.getName());
                assertFalse(planet.isConnector(), planet.getName());
            }
        }
        assertTrue(factoryCount > 2_000, "factories: " + factoryCount);
        assertEquals(Set.of(UnitFactory.BUILD_MEK, UnitFactory.BUILD_VEHICLES, UnitFactory.BUILD_INFANTRY,
              UnitFactory.BUILD_PROTOMEKS, UnitFactory.BUILD_BATTLEARMOR, UnitFactory.BUILD_AERO), types);
    }

    @Test
    void unitsOfLaterYearsAreLeftOutByDefault() throws IOException {
        Path units = Files.createDirectory(folder.resolve("units"));
        for (int year = YEAR - 1; year <= YEAR + 1; year++) {
            Files.writeString(units.resolve(year + ".mtf"),
                  "Era:%d\nMass:20\nmanufacturer:Maker %d\nprimaryfactory:Robinson\n".formatted(year, year));
        }
        Path output = folder.resolve(MapGenerator.PLANETS);
        String[] arguments = { "--year", "3025", "--units", units.toString(), "--factions",
                               TEMPLATE.resolve("factions.xml").toString(), "--planets",
                               TEMPLATE.resolve(MapGenerator.PLANETS).toString(), "--output", output.toString() };
        FactoryCreatorMain.create(FactoryCreatorMain.parse(arguments));
        String planets = Files.readString(output);
        assertTrue(planets.contains("Maker 3024") && planets.contains("Maker 3025"));
        assertFalse(planets.contains("Maker 3026"));
    }

    @Test
    void factoriesWithoutUnitsAreLeftOut() throws IOException {
        Path standard = Files.createDirectories(folder.resolve("buildtables").resolve("standard"));
        for (String title : List.of("Common_LightVehicle", "Federated Suns_MediumBattleArmor")) {
            Files.writeString(standard.resolve(title + ".txt"), title);
        }
        FactoryReport report = new FactoryReport();
        List<UnitFile> units = List.of(createUnit(Unit.VEHICLE, Unit.LIGHT, "Common", "Luthien"),
              createUnit(Unit.VEHICLE, Unit.HEAVY, "Missing", "Luthien"),
              createUnit(Unit.BATTLEARMOR, Unit.MEDIUM, "Suit", "Luthien|Robinson"),
              // there are no tables for this type, so nothing is known about it
              createUnit(Unit.AERO, Unit.LIGHT, "Wing", "Luthien"));
        String planets = new FactoryCreator(systems, factions, YEAR, FactoryTables.load(folder.resolve("buildtables")),
              report).addFactories(map, units, InfantryWorlds.Choice.NONE, true);
        assertEquals(List.of("|Common (Light Vehicle)|Light|Draconis Combine|Vehicle|",
              "|Wing (Light Aero)|Light|Draconis Combine|Aero|"), getFactories(planets, "Luthien"));
        assertEquals(List.of("|Suit (Medium BattleArmor)|Medium|Federated Suns|BattleArmor|"),
              getFactories(planets, "Robinson"));
        assertEquals(Set.of("Luthien, Draconis Combine: Missing (Heavy Vehicle)",
              "Luthien, Draconis Combine: Suit (Medium BattleArmor)"), report.getFactoriesWithoutUnits());
    }

    @Test
    void capitalsRaiseInfantry() {
        FactoryReport report = new FactoryReport();
        String planets = addInfantry(map, YEAR, InfantryWorlds.Choice.CAPITALS, report);
        for (String capital : List.of("New Avalon|Federated Suns", "Luthien|Draconis Combine",
              "Tharkad|Lyran Commonwealth", "Sian|Capellan Confederation", "Canopus IV|Magistracy of Canopus",
              "Huntress|Clan Smoke Jaguar", "Terra|ComStar")) {
            String[] parts = capital.split("\\|");
            String expected = "|Infantry Training Center (Light Infantry)|Light|%s|Infantry|".formatted(parts[1]);
            assertTrue(getFactories(planets, parts[0]).contains(expected), capital);
        }
        // nobody owns this world, which is the capital of two of the five Clans there
        assertEquals(List.of(), getFactories(planets, "Babylon"));
        // these have no world in 3025
        assertTrue(report.getFactionsWithoutInfantry().containsAll(Set.of("Free Worlds League Rebels", "Mercenary")));
        assertEquals(factions.size(),
              report.getInfantryFactoryCount() + report.getFactionsWithoutInfantry().size());

        // the next run replaces these too
        assertEquals(planets, addInfantry(planets, YEAR, InfantryWorlds.Choice.CAPITALS, new FactoryReport()));
        assertEquals(map, addInfantry(planets, YEAR, InfantryWorlds.Choice.NONE, new FactoryReport()));
    }

    @Test
    void capitalIsThatOfTheYear() {
        String factory = "|Infantry Training Center (Light Infantry)|Light|Draconis Combine|Infantry|";
        String planets = addInfantry(map, 2600, InfantryWorlds.Choice.CAPITALS, new FactoryReport());
        assertTrue(getFactories(planets, "New Samarkand").contains(factory));
        assertFalse(getFactories(planets, "Luthien").contains(factory));
    }

    @Test
    void allWorldsCanRaiseInfantry() {
        FactoryReport report = new FactoryReport();
        String planets = addInfantry(map, YEAR, InfantryWorlds.Choice.ALL, report);
        assertTrue(report.getInfantryFactoryCount() > 2_000, "factories: " + report.getInfantryFactoryCount());
        assertEquals(1, getFactories(planets, "Robinson").size());
        assertEquals(map, addInfantry(planets, YEAR, InfantryWorlds.Choice.NONE, new FactoryReport()));
    }

    @Test
    void readsTheOptions() {
        FactoryCreatorMain.Options options = FactoryCreatorMain.parse("--year", "3052", "--all-years");
        assertEquals(3052, options.year());
        assertTrue(options.allYears());
        assertFalse(FactoryCreatorMain.parse("--year", "3052").allYears());
        assertEquals(options.planets(), options.output());
        assertEquals(InfantryWorlds.Choice.CAPITALS, options.infantry());
        assertEquals(InfantryWorlds.Choice.NONE,
              FactoryCreatorMain.parse("--year", "3052", "--infantry", "none").infantry());
        assertThrows(IllegalArgumentException.class,
              () -> FactoryCreatorMain.parse("--year", "3052", "--infantry", "some"));
        assertThrows(IllegalArgumentException.class, () -> FactoryCreatorMain.parse("--year", "soon"));
        assertThrows(IllegalArgumentException.class, () -> FactoryCreatorMain.parse("--year", "3052", "--factory"));
    }
}
