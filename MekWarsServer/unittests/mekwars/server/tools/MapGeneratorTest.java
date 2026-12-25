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
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.io.IOException;
import java.io.StringReader;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Random;
import java.util.Set;
import java.util.regex.Pattern;
import javax.xml.parsers.DocumentBuilder;
import javax.xml.parsers.DocumentBuilderFactory;

import mekhq.campaign.universe.PlanetarySystem;
import mekwars.common.AdvancedTerrain;
import mekwars.common.CampaignData;
import mekwars.common.ConditionFeature;
import mekwars.common.Continent;
import mekwars.common.House;
import mekwars.common.UnitFactory;
import mekwars.server.campaign.CampaignMain;
import mekwars.server.campaign.SHouse;
import mekwars.server.campaign.SPlanet;
import mekwars.server.campaign.operations.ShortValidator;
import mekwars.server.campaign.util.XMLAdvancedTerrainDataParser;
import mekwars.server.campaign.util.XMLFactionDataParser;
import mekwars.server.campaign.util.XMLPlanetDataParser;
import mekwars.server.campaign.util.XMLTerrainDataParser;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.xml.sax.ErrorHandler;
import org.xml.sax.InputSource;
import org.xml.sax.SAXParseException;

/**
 * Tests generated maps by reading them like the server does.
 */
class MapGeneratorTest {
    private static final Path TEMPLATE = Path.of(System.getProperty("mekwars.buildTables")).getParent();
    private static final String TRAINING_FACTION = "Solaris Training Company";
    private static final int MAX_DISTANCE = FactionGeneratorMain.DEFAULT_MAX_DISTANCE;

    private static Collection<PlanetarySystem> systems;

    @TempDir
    private Path directory;

    private CampaignMain previousCampaign;
    private CampaignData data;

    @BeforeAll
    static void loadSystems() throws IOException {
        systems = CanonSystemReader.loadSystems();
    }

    @BeforeEach
    void createCampaign() {
        previousCampaign = CampaignMain.campaignMain;
        data = new CampaignData();
        CampaignMain campaign = mock(CampaignMain.class);
        when(campaign.getData()).thenReturn(data);
        when(campaign.getConfig(anyString())).thenReturn(TRAINING_FACTION);
        when(campaign.getHouseFromPartialString(anyString(), any()))
              .thenAnswer(call -> data.getHouseByName(call.getArgument(0)));
        CampaignMain.campaignMain = campaign;
    }

    @AfterEach
    void restoreCampaign() {
        CampaignMain.campaignMain = previousCampaign;
    }

    private static MapGenerator.GeneratedMap generate(int year, boolean includeMinor, int minWorlds, Path template)
          throws IOException {
        return generate(year, includeMinor ? FactionSelection.ALL : FactionSelection.NO_MINOR, minWorlds,
              MapGenerator.OtherWorlds.MERGE, template);
    }

    private static MapGenerator.GeneratedMap generate(int year, FactionSelection selection, int minWorlds,
          MapGenerator.OtherWorlds otherWorlds, Path template) throws IOException {
        return MapGenerator.generate(systems,
              FactionGenerator.generate(FactionGeneratorMain.DEFAULT_DATA, year, selection),
              new MapGenerator.MapOptions(year, MAX_DISTANCE, minWorlds, otherWorlds), template, TRAINING_FACTION);
    }

    @Test
    void givesWorldsOfAbsentFactionsToOtherOwners() throws IOException {
        // MegaMek has the Federated Commonwealth in 3050, but the Master Unit List only from 3055
        MulFactionSelector.Selection selection = FactionGenerator.selectFromMul(FactionGeneratorMain.DEFAULT_DATA, 3050,
              MulFactionList.readSupplied());
        MapGenerator.GeneratedMap map = MapGenerator.generate(systems, selection.factions(),
              new MapGenerator.MapOptions(3050, MAX_DISTANCE, 1, MapGenerator.OtherWorlds.LEAVE_OUT,
                    selection.absentKeys()), TEMPLATE, TRAINING_FACTION);
        Map<String, SPlanet> planets = readWithServer(map);
        assertEquals("Federated Suns", getOwner(planets.get("new avalon")));
        assertEquals("Lyran Commonwealth", getOwner(planets.get("tharkad")));
        // its previous owner, the Tikonov Free Republic, is not in the list
        assertTrue(planets.containsKey("tikonov"));
        assertFalse(map.planets().contains("Federated Commonwealth"));
        assertFalse(map.planets().contains(">Periphery<"));
    }

    /** Writes the files and reads them with the parsers of the server. */
    private Map<String, SPlanet> readWithServer(MapGenerator.GeneratedMap map) throws IOException {
        Path factions = Files.writeString(directory.resolve("factions.xml"), FactionGenerator.toXml(map.factions()));
        Path planets = Files.writeString(directory.resolve(MapGenerator.PLANETS), map.planets());
        Path terrains = Files.writeString(directory.resolve(MapGenerator.TERRAINS), map.terrains());
        Path climates = Files.writeString(directory.resolve(MapGenerator.CLIMATES), map.climates());

        new XMLFactionDataParser(factions.toString()).getFactions().forEach(data::addHouse);
        data.addHouse(new SHouse(data.getUnusedHouseID(), TRAINING_FACTION, "#33CCCC", 4, 5, "SOL"));
        data.addHouse(new SHouse(-1, "None", "#FFFFFF", 4, 5, "None"));
        new XMLTerrainDataParser(terrains.toString());
        new XMLAdvancedTerrainDataParser(climates.toString());

        Map<String, SPlanet> result = new HashMap<>();
        for (SPlanet planet : new XMLPlanetDataParser(planets.toString()).getPlanets()) {
            assertFalse(result.containsKey(planet.getName().toLowerCase()), planet.getName());
            result.put(planet.getName().toLowerCase(), planet);
        }
        return result;
    }

    private String getOwner(SPlanet planet) {
        return data.getHouse(planet.getInfluence().getOwner()).getName();
    }

    @ParameterizedTest
    @ValueSource(ints = { 3025, 3052, 3151 })
    void serverReadsTheMap(int year) throws Exception {
        MapGenerator.GeneratedMap map = generate(year, true, 1, TEMPLATE);
        Map<String, SPlanet> planets = readWithServer(map);

        assertTrue(planets.size() > 2_000, "worlds: " + planets.size());
        assertEquals(map.report().getWorldCount() + map.report().getConnectorCount() + 1, planets.size());
        for (SPlanet planet : planets.values()) {
            String name = planet.getName();
            assertTrue(name.matches("[A-Za-z0-9 .()&'-]+"), name);
            int influence = 0;
            for (House house : planet.getInfluence().getHouses()) {
                assertNotNull(house, name);
                influence += planet.getInfluence().getInfluence(house.getId());
            }
            assertEquals(100, influence, name);
            assertNotNull(data.getHouseByName(planet.getOriginalOwner()), name);

            assertEquals(100, planet.getEnvironments().getTotalEnvironmentProbabilities(), name);
            for (Continent continent : planet.getEnvironments().toArray()) {
                assertNotNull(continent.getEnvironment(), name);
                assertTrue(continent.getAdvancedTerrain().getId() >= 0, name);
            }
            for (UnitFactory factory : planet.getUnitFactories()) {
                assertNotNull(data.getHouseByName(factory.getFounder()), name + " " + factory.getFounder());
            }
        }
        assertEquals(TRAINING_FACTION, getOwner(planets.get("solaris vii")));
        checkDocumentType(map.terrains());
    }

    /** Compares {@code terrain.xml} with its DTD. */
    private static void checkDocumentType(String terrains) throws Exception {
        DocumentBuilderFactory factory = DocumentBuilderFactory.newInstance();
        factory.setValidating(true);
        DocumentBuilder builder = factory.newDocumentBuilder();
        builder.setEntityResolver((publicId, systemId) ->
              new InputSource(TEMPLATE.resolve("terrain.dtd").toUri().toString()));
        List<String> errors = new ArrayList<>();
        builder.setErrorHandler(new ErrorHandler() {
            @Override
            public void warning(SAXParseException exception) {}

            @Override
            public void error(SAXParseException exception) {
                errors.add(exception.getLineNumber() + ": " + exception.getMessage());
            }

            @Override
            public void fatalError(SAXParseException exception) {
                errors.add(exception.getLineNumber() + ": " + exception.getMessage());
            }
        });
        builder.parse(new InputSource(new StringReader(terrains)));
        assertEquals(List.of(), errors);
    }

    @Test
    void ownersFollowTheYear() throws IOException {
        Map<String, SPlanet> planets = readWithServer(generate(3025, true, 1, TEMPLATE));
        assertEquals("Federated Suns", getOwner(planets.get("new avalon")));
        assertEquals("ComStar", getOwner(planets.get("terra")));
        SPlanet newAvalon = planets.get("new avalon");
        assertTrue(newAvalon.getUnitFactories().size() > 4);
        assertEquals("Federated Suns", newAvalon.getUnitFactories().getFirst().getFounder());
        assertEquals(266.5, newAvalon.getPosition().getX(), 0.01);

        data = new CampaignData();
        when(CampaignMain.campaignMain.getData()).thenReturn(data);
        Map<String, SPlanet> laterPlanets = readWithServer(generate(3052, true, 1, TEMPLATE));
        assertEquals("Federated Commonwealth Alliance", getOwner(laterPlanets.get("new avalon")));
    }

    @Test
    void worldsOfMissingFactionsGoToThePeriphery() throws IOException {
        MapGenerator.GeneratedMap major = generate(3025, false, 1, TEMPLATE);
        assertFalse(hasFaction(major, "Lothian League"));
        assertTrue(hasFaction(major, "Periphery"));
        Map<String, SPlanet> planets = readWithServer(major);
        assertEquals("Periphery", getOwner(planets.get("lothario")));

        MapGenerator.GeneratedMap merged = generate(3052, true, 10, TEMPLATE);
        assertFalse(hasFaction(merged, "Rim Collection"));
        assertTrue(hasFaction(merged, "Clan Nova Cat"));
        assertTrue(hasFaction(merged, "Mercenary"));
    }

    @ParameterizedTest
    @ValueSource(ints = { 3025, 3052, 3151 })
    void onlyPlayableFactionsOwnWorlds(int year) throws IOException {
        MapGenerator.GeneratedMap all = generate(year, true, 1, TEMPLATE);
        MapGenerator.GeneratedMap playable =
              generate(year, FactionSelection.PLAYABLE, 1, MapGenerator.OtherWorlds.LEAVE_OUT, TEMPLATE);
        assertFalse(hasFaction(playable, "Periphery"));
        assertTrue(playable.report().getWorldCount() < all.report().getWorldCount());
        assertEquals(all.report().getConnectorCount(), playable.report().getConnectorCount());

        Set<String> allowed = new HashSet<>(Set.of(TRAINING_FACTION));
        playable.factions().forEach(faction -> allowed.add(faction.name()));
        Map<String, SPlanet> planets = readWithServer(playable);
        assertEquals(playable.report().getWorldCount() + playable.report().getConnectorCount() + 1, planets.size());
        for (SPlanet planet : planets.values()) {
            if (planet.isConnector()) {
                continue;
            }
            assertTrue(allowed.contains(planet.getOriginalOwner()), planet.getName());
            int influence = 0;
            for (House house : planet.getInfluence().getHouses()) {
                assertTrue(allowed.contains(house.getName()), planet.getName());
                influence += planet.getInfluence().getInfluence(house.getId());
            }
            assertEquals(100, influence, planet.getName());
        }
    }

    @Test
    void worldsWithoutPlayableOwnerAreLeftOutOrHidden() throws IOException {
        MapGenerator.GeneratedMap leftOut =
              generate(3025, FactionSelection.PLAYABLE, 1, MapGenerator.OtherWorlds.LEAVE_OUT, TEMPLATE);
        Map<String, SPlanet> planets = readWithServer(leftOut);
        assertFalse(planets.containsKey("lothario"));
        assertEquals("Nueva Castile", getOwner(planets.get("aragon")));
        assertEquals(1, planets.get("aragon").getInfluence().getHouses().size());
        assertTrue(leftOut.report().write(3025).contains("Lothario: LL"));

        MapGenerator.GeneratedMap hidden =
              generate(3025, FactionSelection.PLAYABLE, 1, MapGenerator.OtherWorlds.HIDE, TEMPLATE);
        SPlanet lothario = readWithServer(hidden).get("lothario");
        assertTrue(lothario.isConnector());
        assertFalse(lothario.isConquerable());
        assertEquals("None", getOwner(lothario));
        assertEquals(leftOut.report().getWorldCount(), hidden.report().getWorldCount());
        assertEquals(generate(3025, true, 1, TEMPLATE).report().getWorldCount() - hidden.report().getWorldCount(),
              hidden.report().getConnectorCount() - leftOut.report().getConnectorCount());
    }

    /** A factory must not move to the neighbor of a world that is not on the map. */
    @ParameterizedTest
    @EnumSource(value = MapGenerator.OtherWorlds.class, names = { "LEAVE_OUT", "HIDE" })
    void factoriesOfRemovedWorldsAreLost(MapGenerator.OtherWorlds otherWorlds) throws IOException {
        Files.copy(TEMPLATE.resolve(MapGenerator.TERRAINS), directory.resolve(MapGenerator.TERRAINS));
        Files.copy(TEMPLATE.resolve(MapGenerator.CLIMATES), directory.resolve(MapGenerator.CLIMATES));
        SPlanet lothario = readWithServer(generate(3025, true, 1, TEMPLATE)).get("lothario");
        String planet = "<PLANET><NAME>%s</NAME><XCOOD>%s</XCOOD><YCOOD>%s</YCOOD><UNITFACTORY><FACTORYNAME>Test"
              + "</FACTORYNAME><SIZE>Light</SIZE><FOUNDER>Marik</FOUNDER></UNITFACTORY></PLANET>";
        double x = lothario.getPosition().getX() * 1.009;
        double y = lothario.getPosition().getY() * 1.009;
        Files.writeString(directory.resolve(MapGenerator.PLANETS),
              planet.formatted("Lothario", x, y) + planet.formatted("Old Lothario", x, y));

        MapGenerator.GeneratedMap map = generate(3025, FactionSelection.PLAYABLE, 1, otherWorlds, directory);
        assertFalse(map.planets().contains("<UNITFACTORY>"));
        String report = map.report().write(3025);
        String lost = report.substring(report.indexOf("Factories that were left out"));
        assertTrue(lost.contains("- Lothario\n") && lost.contains("- Old Lothario\n"), lost);
    }

    private static boolean hasFaction(MapGenerator.GeneratedMap map, String name) {
        return map.factions().stream().anyMatch(faction -> faction.name().equals(name));
    }

    /** The jungle of a world must not have the sand storms of its badlands. */
    @Test
    void continentsHaveTheirOwnWeather() throws IOException {
        SPlanet tikonov = readWithServer(generate(3025, true, 1, TEMPLATE)).get("tikonov");
        Map<String, AdvancedTerrain> climates = new HashMap<>();
        for (Continent continent : tikonov.getEnvironments().toArray()) {
            climates.put(continent.getEnvironment().getName(), continent.getAdvancedTerrain());
        }
        assertEquals(tikonov.getEnvironments().size(), Set.copyOf(climates.values()).size());

        AdvancedTerrain jungle = climates.get("Jungle Region");
        AdvancedTerrain badlands = climates.get("Badlands Region");
        assertEquals("Tikonov Jungle Climate", jungle.getName());
        assertEquals(0, jungle.getFeature(ConditionFeature.BLOWING_SAND_CHANCE));
        assertTrue(badlands.getFeature(ConditionFeature.BLOWING_SAND_CHANCE) > 0);
        assertTrue(jungle.getHeavyRainfallChance() > badlands.getHeavyRainfallChance());
        assertEquals(badlands.getGravity(), jungle.getGravity());
        assertEquals(badlands.getHighTemp(), jungle.getHighTemp());
    }

    @Test
    void namesOfClimatesAreUnique() throws IOException {
        readWithServer(generate(3151, true, 1, TEMPLATE));
        Set<String> names = new HashSet<>();
        for (AdvancedTerrain climate : data.getAllAdvancedTerrains()) {
            assertTrue(names.add(climate.getName().toLowerCase()), climate.getName());
        }
    }

    @ParameterizedTest
    @ValueSource(ints = { 3025, 3151 })
    void abandonedWorldsAreNotOnTheMap(int year) throws IOException {
        LocalDate date = LocalDate.of(year, 1, 1);
        long abandonedCount = systems.stream().filter(system -> isAbandoned(system, date)).count();
        long canonCount = systems.stream().filter(system -> !system.isConnector()).count();
        assertTrue(abandonedCount > 100, "abandoned: " + abandonedCount);
        // without the training world, which comes from the template
        assertEquals(canonCount - abandonedCount - 1, generate(year, true, 1, TEMPLATE).report().getWorldCount());
    }

    private static boolean isAbandoned(PlanetarySystem system, LocalDate date) {
        Set<String> owners = new HashSet<>();
        system.getFactionSet(date).forEach(faction -> owners.add(faction.getShortName()));
        return !system.isConnector() && owners.equals(Set.of("ABN"));
    }

    @Test
    void connectorSystemsAreMarkedAndBelongToNobody() throws IOException {
        Collection<SPlanet> planets = readWithServer(generate(3025, true, 1, TEMPLATE)).values();
        List<SPlanet> connectors = planets.stream().filter(SPlanet::isConnector).toList();
        assertEquals(systems.stream().filter(PlanetarySystem::isConnector).count(), connectors.size());
        for (SPlanet connector : connectors) {
            assertEquals("None", getOwner(connector), connector.getName());
            assertEquals("None", connector.getOriginalOwner(), connector.getName());
            assertFalse(connector.isConquerable(), connector.getName());
            assertEquals(0, connector.getFactoryCount(), connector.getName());
        }
    }

    /** The server saves planets as text. The flag must survive this, or players would see the system after a restart. */
    @Test
    void connectorFlagIsSaved() throws IOException {
        SPlanet connector = readWithServer(generate(3025, true, 1, TEMPLATE)).get("dpr 0101");
        SPlanet loaded = new SPlanet();
        loaded.fromString(connector.toString(), new Random(1), data);
        assertEquals(connector.getName(), loaded.getName());
        assertTrue(loaded.isConnector());
        assertEquals("None", getOwner(loaded));
    }

    @Test
    void playersCannotAttackConnectorSystems() {
        SPlanet connector = mock(SPlanet.class);
        when(connector.isConnector()).thenReturn(true);
        ArrayList<Integer> failures = new ArrayList<>();
        new ShortValidator(null).checkAttackerRange(failures, null, null, connector);
        assertEquals(List.of(ShortValidator.SFAIL_ATTACK_CONNECTOR), failures);
    }

    @Test
    void clansHaveTheirHomeworlds() throws IOException {
        Map<String, SPlanet> planets = readWithServer(generate(3025, true, 1, TEMPLATE));
        assertTrue(planets.get("strana mechty").getPosition().getY() > 1_700);
        assertEquals("Clan Smoke Jaguar", getOwner(planets.get("huntress")));
    }

    @Test
    void secondRunReplacesTheFirst() throws IOException {
        MapGenerator.GeneratedMap first = generate(3025, true, 1, TEMPLATE);
        readWithServer(first);
        MapGenerator.GeneratedMap second = generate(3025, true, 1, directory);
        assertEquals(first.planets(), second.planets());
        assertEquals(first.terrains(), second.terrains());
        assertEquals(first.climates(), second.climates());
        assertEquals(first.factions(), second.factions());

        readWithServer(generate(3052, true, 1, directory));
        Set<String> names = new HashSet<>();
        data.getAllTerrains().stream().map(terrain -> terrain.getName()).distinct().forEach(names::add);
        assertTrue(names.contains("Tropical Jungle"));
        assertTrue(names.contains("Hot Hills Dry Region"));
    }

    /** The server template had these faction names, and slightly different names and positions of planets. */
    @Test
    void factoriesOfTheOldTemplateMoveToTheCanonWorlds() throws IOException {
        Files.copy(TEMPLATE.resolve(MapGenerator.TERRAINS), directory.resolve(MapGenerator.TERRAINS));
        Files.copy(TEMPLATE.resolve(MapGenerator.CLIMATES), directory.resolve(MapGenerator.CLIMATES));
        SPlanet atreus = readWithServer(generate(3025, true, 1, TEMPLATE)).get("atreus (fwl)");
        String planet = "<PLANET><NAME>%s</NAME><XCOOD>%s</XCOOD><YCOOD>%s</YCOOD><UNITFACTORY><FACTORYNAME>Test"
              + "</FACTORYNAME><SIZE>Light</SIZE><FOUNDER>%s</FOUNDER></UNITFACTORY></PLANET>";
        Files.writeString(directory.resolve(MapGenerator.PLANETS),
              planet.formatted("New Avalon", 0, 0, "Davion")
                    + planet.formatted("Atreus", atreus.getPosition().getX() * 1.009,
                          atreus.getPosition().getY() * 1.009, "Marik"));

        String planets = generate(3025, true, 1, directory).planets();
        assertEquals(List.of("Federated Suns"), findFounders(planets, "New Avalon"));
        assertEquals(List.of("Free Worlds League"), findFounders(planets, "Atreus (FWL)"));
    }

    private static List<String> findFounders(String planets, String name) {
        String planet = planets.substring(planets.indexOf("<NAME>" + name + "</NAME>"));
        planet = planet.substring(0, planet.indexOf("</PLANET>"));
        return Pattern.compile("<FOUNDER>([^<]*)</FOUNDER>").matcher(planet).results()
              .map(result -> result.group(1))
              .toList();
    }

    @Test
    void convertsMapSettings() {
        Map<String, String> settings = BiomeTerrainWriter.convertSettings(
              "<WIDTH>40</WIDTH><CLIFFS>5</CLIFFS><CRATEPROB>7</CRATEPROB><THEME>snow</THEME><SWAMPMINSPOTS/>");
        assertEquals("5", settings.get("CLIFFPROB"));
        assertEquals("7", settings.get("CRATERPROB"));
        assertEquals("snow", settings.get("THEME"));
        assertEquals("0", settings.get("FORESTMAXSPOTS"));
        assertFalse(settings.containsKey("WIDTH"));
        assertFalse(settings.containsKey("CLIFFS"));
    }

    @Test
    void chancesFollowOneAnother() {
        Map<String, String> order = new LinkedHashMap<>();
        order.put("first", "A");
        order.put("second", "B");
        order.put("third", "C");
        // after A did not happen, B is 200 of the remaining 800
        assertEquals(Map.of("first", 200, "second", 250, "third", 0),
              ClimateWriter.getChances(order, Map.of("A", 200, "B", 200, "NORMAL", 600)));
        assertEquals(Map.of("first", 0, "second", 0, "third", 0), ClimateWriter.getChances(order, Map.of()));
    }

    @Test
    void sharesAddUpToOneHundred() {
        Map<String, Integer> weights = new LinkedHashMap<>();
        weights.put("a", 1);
        weights.put("b", 1);
        weights.put("none", 0);
        weights.put("c", 1);
        Map<String, Integer> shares = MapWorld.toPercent(weights);
        assertEquals(100, shares.values().stream().mapToInt(Integer::intValue).sum());
        assertEquals(Set.of("a", "b", "c"), shares.keySet());
    }

    @Test
    void readsTheOptionsOfTheMap() {
        FactionGeneratorMain.Options options = FactionGeneratorMain.parse("--year", "3052", "--planets",
              "--max-distance", "500");
        assertNotNull(options.map());
        assertEquals(500, options.map().maxDistance());
        assertEquals(4, options.files().size());
    }
}
