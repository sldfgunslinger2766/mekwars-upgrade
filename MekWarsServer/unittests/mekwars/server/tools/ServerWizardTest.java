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
import static org.mockito.Mockito.mock;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.attribute.FileTime;
import java.time.Instant;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.concurrent.CancellationException;
import java.util.stream.Stream;
import java.util.zip.ZipEntry;
import java.util.zip.ZipOutputStream;
import javax.swing.JSpinner;
import javax.swing.JTextField;

import mekwars.common.Unit;
import mekwars.common.chaos.CampaignSystem;
import mekwars.common.chaos.ChaosRules;
import mekwars.server.util.FirstAdministrator;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

/**
 * Checks what the server creation wizard does with the files of a server. The build tables are not generated here,
 * because that needs all units of MegaMek.
 */
class ServerWizardTest {
    private static final Path TEMPLATE = Path.of(System.getProperty("mekwars.buildTables")).getParent();
    private static final Path UNIT_FILES = Path.of(System.getProperty("mekwars.unitFiles"));
    private static final int NEAR = 40;
    private static final ServerWizard.Settings SETTINGS = new ServerWizard.Settings("My Server", 3001, 3002, 3050);

    @TempDir
    private Path folder;
    private Path server;
    private Path data;
    private final List<BuildTableGeneratorMain.Options> tableOptions = new ArrayList<>();
    private final List<String> steps = new ArrayList<>();

    @BeforeEach
    void createServer() throws IOException {
        server = Files.createDirectories(folder.resolve("server"));
        data = Files.createDirectories(server.resolve("data"));
        for (String name : List.of("factions.xml", "planets.xml", "terrain.xml", "serverconfig.txt",
              "campaignconfig.txt")) {
            Files.copy(TEMPLATE.resolve(name), data.resolve(name));
        }
        // the generated climates of the template are 41 MB
        Files.writeString(data.resolve("advterr.xml"), XmlText.replaceGenerated(
              Files.readString(TEMPLATE.resolve("advterr.xml")), "</DOCUMENT>", "<OLD-CLIMATE/>\n"));
        write(data.resolve("buildtables/standard/Old Faction_Light.txt"), "Old Faction_Light\nLocust LCT-1V,1\n");
        write(data.resolve("buildtables/standard/Welfare.txt"), "Welfare\n@Common_Light,1\n");
        write(data.resolve("buildtables/omnivehiclelist.txt"), "a list");
    }

    private static void write(Path file, String text) throws IOException {
        Files.createDirectories(file.getParent());
        Files.writeString(file, text);
    }

    private ServerWizard createWizard() {
        return new ServerWizard(server, UNIT_FILES, options -> {
            tableOptions.add(options);
            write(options.output().resolve("standard/Common_Light.txt"), "Common_Light\nLocust LCT-1V,1\n");
            Files.createDirectories(options.output().resolve("reward"));
            Files.createDirectories(options.output().resolve("rare"));
            return "Tables: " + options.output();
        }, name -> name.equals("Known Unit KNO-1") ? "Known.mtf" : null);
    }

    private String run(ServerWizard.Start start) throws IOException {
        return run(start, null);
    }

    private String run(ServerWizard.Start start, ServerWizard.CustomUnits units) throws IOException {
        return run(SETTINGS, start, units);
    }

    private String run(ServerWizard.Settings settings, ServerWizard.Start start, ServerWizard.CustomUnits units)
          throws IOException {
        return createWizard().run(settings, start, units, new ServerWizard.Progress() {
            @Override
            public void start(String text) {
                steps.add(text);
            }

            @Override
            public boolean isCancelled() {
                return false;
            }
        });
    }

    /** @return all files with their contents */
    private static Map<String, String> readTree(Path root) throws IOException {
        Map<String, String> contents = new TreeMap<>();
        try (Stream<Path> files = Files.walk(root)) {
            for (Path file : files.filter(Files::isRegularFile).toList()) {
                contents.put(root.relativize(file).toString().replace('\\', '/'),
                      Files.readString(file, StandardCharsets.ISO_8859_1));
            }
        }
        return contents;
    }

    private String readData(String name) throws IOException {
        return Files.readString(data.resolve(name));
    }

    @Test
    void onlyNewServersAreFresh() throws IOException {
        assertTrue(ServerWizard.isFreshStart(server));
        Files.createDirectories(server.resolve("campaign/factions"));
        Files.createDirectories(server.resolve("campaign/players"));
        assertTrue(ServerWizard.isFreshStart(server));
        write(server.resolve("campaign/planets/terra.dat"), "");
        assertFalse(ServerWizard.isFreshStart(server));
        assertThrows(IOException.class, () -> run(new ServerWizard.BlankSlate()));
    }

    @Test
    void settingsKeepCommentsAndSpelling() throws IOException {
        Path file = folder.resolve("settings.txt");
        write(file, "#SERVERNAME=comment\nSERVER_NAME = Old\nOTHER=1\n");
        SettingsFile settings = SettingsFile.read(file);
        assertEquals("Old", settings.get("SERVERNAME"));
        assertNull(settings.get("SERVERPORT"));
        settings.set("SERVERNAME", "C:\\Stra\u00dfe");
        settings.set("SERVERPORT", "77");
        settings.write(file);
        assertEquals(List.of("#SERVERNAME=comment", "SERVER_NAME=C:\\\\Stra\\u00dfe", "OTHER=1", "SERVERPORT=77"),
              Files.readAllLines(file));
        assertEquals("C:\\Stra\u00dfe", SettingsFile.read(file).get("SERVERNAME"));
        assertEquals(77, SettingsFile.read(file).getNumber("SERVERPORT", 1, 100));
        assertNull(SettingsFile.read(file).getNumber("SERVERPORT", 1, 76));
        assertNull(SettingsFile.read(file).getNumber("SERVERNAME", 1, 100));
    }

    @Test
    void readsSettingsOfTemplate() throws IOException {
        assertEquals(new ServerWizard.Settings("ExampleTech", 2347, 4867, 3025), createWizard().readSettings());
    }

    @ParameterizedTest
    @CsvSource({ "Good Name,1,65535,3025,true", "'',1,2,3025,false", "Bad|Name,1,2,3025,false", "Name,0,2,3025,false",
                 "Name,1,65536,3025,false", "Name,5,5,3025,false", "Name,1,2,2000,false" })
    void checksSettings(String name, int serverPort, int dataPort, int year, boolean isValid) {
        assertEquals(isValid, new ServerWizard.Settings(name, serverPort, dataPort, year).findProblem() == null);
    }

    @Test
    void blankSlateHasOnlyTheTrainingPlanet() throws IOException {
        String report = run(new ServerWizard.BlankSlate());

        assertTrue(BuildTableGeneratorMain.readFactions(data.resolve("factions.xml")).isEmpty());
        List<PlanetWriter.OldPlanet> planets = PlanetWriter.readPlanets(readData("planets.xml"));
        assertEquals(List.of("Solaris VII"), planets.stream().map(PlanetWriter.OldPlanet::name).toList());
        String planet = planets.getFirst().text();
        assertTrue(planet.contains("<TERRAIN>Plains</TERRAIN>"));
        assertTrue(planet.contains("<ADVTERRAIN>temperate</ADVTERRAIN>"));
        assertTrue(planet.contains("<FACTION>Solaris Training Company</FACTION>"));
        assertFalse(planet.contains("UNITFACTORY"));

        assertTrue(readData("terrain.xml").contains("<NAME>Plains</NAME>"));
        assertTrue(readData("advterr.xml").contains("<NAME>temperate</NAME>"));
        assertFalse(readData("advterr.xml").contains("OLD-CLIMATE"));

        // new players need the Common tables; other lists of the operator stay
        assertEquals(3050, tableOptions.getFirst().settings().year());
        assertEquals(Set.of("standard/Common_Light.txt", "standard/Welfare.txt", "omnivehiclelist.txt"),
              readTree(data.resolve("buildtables")).keySet());

        // the old files are kept, and the wizard does not open again until the campaign is deleted
        assertTrue(Files.exists(server.resolve("wizard-backup/data/buildtables/standard/Old Faction_Light.txt")));
        assertEquals(Files.readString(TEMPLATE.resolve("factions.xml")),
              Files.readString(server.resolve("wizard-backup/data/factions.xml")));
        assertFalse(ServerWizard.isFreshStart(server));
        assertFalse(Files.exists(server.resolve("wizard-work")));
        assertFalse(report.contains("wizard-work"), report);
        assertEquals(report, readData(ServerWizard.REPORT));
    }

    @Test
    void sandboxHasFreePlanetsAndNothingOfTheKnownUniverse() throws IOException {
        run(new ServerWizard.Sandbox(-1, 5, 30, 50, 20,
              Map.of(ServerWizard.getFactorySetting(Unit.LIGHT, Unit.MEK), 3)));

        SettingsFile config = SettingsFile.read(data.resolve("campaignconfig.txt"));
        assertEquals("true", config.get("AllowSinglePlayerFactions"));
        assertEquals("true", config.get("NewFactionsGetNewPlanets"));
        assertEquals("-1", config.get("ReplacementPlanetDelay"));
        assertEquals("5", config.get("NewFactionProtection"));
        assertEquals("20", config.get("StartingPlanetBays"));
        assertEquals("3", config.get("StartingLightMekFactory"));
        assertNull(config.get("StartingHeavyMekFactory"), "the server adds its default");
        assertEquals("Training Company", config.get("NewbieHouseName"));
        assertEquals("My Server", config.get("ServerName"));
        assertTrue(BuildTableGeneratorMain.readFactions(data.resolve("factions.xml")).isEmpty());
        assertTrue(readData("operations/short/Conquest.txt").contains("AttackerAllowAgainstUnclaimedLand=true"));

        String map = readData("planets.xml");
        assertFalse(map.contains("Solaris"));
        assertFalse(map.contains("UNITFACTORY"));
        List<PlanetWriter.OldPlanet> planets = PlanetWriter.readPlanets(map);
        assertEquals(31, planets.stream().map(PlanetWriter.OldPlanet::name).distinct().count());
        assertTrue(planets.getFirst().text().contains("<FACTION>Training Company</FACTION>"));
        String terrains = readData("terrain.xml");
        String climates = readData("advterr.xml");
        for (PlanetWriter.OldPlanet planet : planets) {
            double nearest = planets.stream().filter(other -> other != planet)
                                   .mapToDouble(other -> Math.hypot(other.x() - planet.x(), other.y() - planet.y()))
                                   .min().orElseThrow();
            assertTrue((nearest > 9.9) && (nearest < 25.1), planet.text());
            assertTrue(terrains.contains("<NAME>" + find("TERRAIN", planet) + "</NAME>"), planet.text());
            assertTrue(climates.contains("<NAME>" + find("ADVTERRAIN", planet) + "</NAME>"), planet.text());
        }
        for (PlanetWriter.OldPlanet planet : planets.subList(1, planets.size())) {
            assertEquals("None", find("FACTION", planet));
            int production = Integer.parseInt(find("COMPPRODUCTION", planet));
            int warehouses = Integer.parseInt(find("SIZE", planet));
            assertTrue((production > 0) && (production <= 500) && (warehouses > 0) && (warehouses <= 10));
        }
    }

    private static String find(String element, PlanetWriter.OldPlanet planet) {
        String text = planet.text();
        int start = text.indexOf("<" + element + ">") + element.length() + 2;
        return text.substring(start, text.indexOf("</" + element + ">", start));
    }

    @Test
    void writesNameAndPortsForServerAndPlayers() throws IOException {
        run(new ServerWizard.BlankSlate());
        SettingsFile serverConfig = SettingsFile.read(data.resolve("serverconfig.txt"));
        assertEquals("My Server", serverConfig.get("SERVERNAME"));
        assertEquals("3001", serverConfig.get("SERVERPORT"));
        assertEquals("3002", serverConfig.get("DATAPORT"));
        assertTrue(readData("serverconfig.txt").contains("#CHAT SERVER SETUP"));
        SettingsFile campaignConfig = SettingsFile.read(data.resolve("campaignconfig.txt"));
        assertEquals("My Server", campaignConfig.get("ServerName"));
        assertEquals("3050", campaignConfig.get("CampaignYear"));
        assertEquals(SETTINGS, createWizard().readSettings());
    }

    @Test
    void namesTheAdministrator() throws IOException {
        ServerWizard wizard = createWizard();
        wizard.setAdministrator(FirstAdministrator.create("Hanse", "secret"));

        String report = wizard.run(SETTINGS, new ServerWizard.BlankSlate(), null, new ServerWizard.Progress() {
            @Override
            public void start(String text) {
                steps.add(text);
            }

            @Override
            public boolean isCancelled() {
                return false;
            }
        });

        assertTrue(FirstAdministrator.read(data).hasPassword("secret"));
        assertTrue(report.contains("Administrator: Hanse"), report);
        assertFalse(report.contains("secret"), report);
    }

    @Test
    void onlyOpensPortsInTheRouterIfChosen() throws IOException {
        ServerWizard.Settings home = new ServerWizard.Settings("Home", 3001, 3002, 3050, null, true);
        ServerWizard.Progress progress = mock(ServerWizard.Progress.class);
        String report = createWizard().run(home, new ServerWizard.BlankSlate(), null, progress);
        assertEquals("true", SettingsFile.read(data.resolve("serverconfig.txt")).get("UPNP"));
        assertTrue(report.contains(FactionGeneratorMessages.get("wizard.report.router.open")));
        assertEquals(home, createWizard().readSettings());
    }

    @Test
    void leavesTheRouterAloneByDefault() throws IOException {
        run(new ServerWizard.BlankSlate());
        assertEquals("false", SettingsFile.read(data.resolve("serverconfig.txt")).get("UPNP"));
    }

    @Test
    void failureChangesNothing() throws IOException {
        Map<String, String> before = readTree(server);
        ServerWizard wizard = new ServerWizard(server, UNIT_FILES, options -> {
            throw new IOException("test");
        }, name -> name);
        ServerWizard.Progress progress = new ServerWizard.Progress() {
            @Override
            public void start(String text) {}

            @Override
            public boolean isCancelled() {
                return false;
            }
        };
        assertThrows(IOException.class, () -> wizard.run(SETTINGS, new ServerWizard.BlankSlate(), null, progress));
        assertEquals(before, readTree(server));
        assertTrue(ServerWizard.isFreshStart(server));
    }

    @Test
    void cancelChangesNothing() throws IOException {
        Map<String, String> before = readTree(server);
        ServerWizard.Progress progress = new ServerWizard.Progress() {
            @Override
            public void start(String text) {
                steps.add(text);
            }

            @Override
            public boolean isCancelled() {
                return steps.size() == 2;
            }
        };
        assertThrows(CancellationException.class,
              () -> createWizard().run(SETTINGS, new ServerWizard.BlankSlate(), null, progress));
        assertEquals(2, steps.size());
        assertEquals(before, readTree(server));
    }

    @Test
    void generatesEverythingInOrder() throws IOException {
        ServerWizard.Generated everything = new ServerWizard.Generated(FactionSelection.ALL,
              new ServerWizard.Tables(ServerWizard.ALL_TYPES, false, 0, 5),
              new ServerWizard.Planets(NEAR, 1, false), new ServerWizard.Factories(false, InfantryWorlds.Choice.CAPITALS, true));
        assertTrue(createWizard().findWarnings(SETTINGS, everything, null).isEmpty());
        String report = run(everything);

        assertEquals(4, steps.size());
        assertFalse(report.contains("wizard-work"), report);
        assertFalse(report.contains(".bak"), report);
        // the tables are made for the final factions
        List<String> factions = BuildTableGeneratorMain.readFactions(data.resolve("factions.xml")).stream()
                                      .map(BuildTableGenerator.CampaignFaction::name).toList();
        assertTrue(factions.contains("Lyran Commonwealth"));
        assertEquals(1, tableOptions.size());
        String planets = readData("planets.xml");
        for (PlanetWriter.OldPlanet planet : PlanetWriter.readPlanets(planets)) {
            assertTrue(Math.hypot(planet.x(), planet.y()) < NEAR + 1 || planet.name().equals("Solaris VII"));
        }
        assertTrue(planets.contains("<UNITFACTORY>"));
        assertTrue(planets.contains("<FACTORYNAME>Infantry Training Center (Light Infantry)</FACTORYNAME>"));
        try (Stream<Path> files = Files.list(data)) {
            assertEquals(List.of("advterr.xml", "buildtables", "campaignconfig.txt", "factions.xml",
                        "factory-report.md", "map-report.md", "planets.xml", "server-wizard-report.txt",
                        "serverconfig.txt", "terrain.xml"),
                  files.map(file -> file.getFileName().toString()).sorted().toList());
        }
    }

    @Test
    void standardFactionsTurnSinglePlayerFactionsOff() throws IOException {
        SettingsFile config = SettingsFile.read(data.resolve("campaignconfig.txt"));
        config.set("AllowSinglePlayerFactions", "true");
        config.write(data.resolve("campaignconfig.txt"));
        run(new ServerWizard.Generated(null, null, null, null));

        assertTrue(readData("campaignconfig.txt").lines().anyMatch("AllowSinglePlayerFactions=false"::equals));
    }

    @Test
    void planetsAloneKeepTheFactions() throws IOException {
        String factions = readData("factions.xml");
        String tables = readTree(data.resolve("buildtables")).toString();
        ServerWizard.Generated onlyPlanets =
              new ServerWizard.Generated(null, null, new ServerWizard.Planets(NEAR, 1, false), null);
        // the other files are for 3025
        assertEquals(1, createWizard().findWarnings(SETTINGS, onlyPlanets, null).size());
        run(onlyPlanets);

        assertEquals(factions, readData("factions.xml"));
        assertEquals(tables, readTree(data.resolve("buildtables")).toString());
        assertTrue(FactionGenerator.findMissingPlanetOwners(
              BuildTableGeneratorMain.readFactions(data.resolve("factions.xml")).stream()
                    .map(faction -> new GeneratedFaction(faction.key(), faction.name(), "", false)).toList(),
              data.resolve("planets.xml"), "Solaris Training Company").isEmpty());
        assertTrue(PlanetWriter.readPlanets(readData("planets.xml")).size() > 5);
        assertTrue(tableOptions.isEmpty());
    }

    @Test
    void factionsAloneWarnAboutThePlanets() throws IOException {
        ServerWizard.Generated onlyFactions = new ServerWizard.Generated(FactionSelection.PLAYABLE, null, null, null);
        String planets = readData("planets.xml");
        assertEquals(3, createWizard().findWarnings(SETTINGS, onlyFactions, null).size());
        String report = run(onlyFactions);
        assertEquals(planets, readData("planets.xml"));
        assertTrue(report.contains("WARNING: " + data.resolve("planets.xml")), report);
    }

    @Test
    void oldServerIsCopiedAndConverted() throws IOException {
        Path old = folder.resolve("old");
        write(old.resolve("data/serverconfig.txt"),
              "SERVER_NAME=Old\nSERVER_PORT=1111\nSERVERIP=10.0.0.1\nCAMPAIGNCONFIG=./data/my.txt\n");
        write(old.resolve("data/my.txt"), "ServerName=Old Campaign\nCampaignYear=3067\nMine=1\n");
        write(old.resolve("data/buildtables/standard/Davion_Light.txt"), "5 Common\n1 Missing\n");
        write(old.resolve("data/buildtables/standard/Common_Light.txt"), "Common_Light\nLocust LCT-1V,1\n");
        write(old.resolve("data/mails.txt"), "<EOF>");
        write(old.resolve("data/images/big.png"), "x");
        write(old.resolve("data/certificate/server.p12"), "c");
        write(old.resolve("campaign/factions/davion.dat"), "f");
        write(old.resolve("campaign/planets/terra.dat"), "p");
        write(old.resolve("campaign/players/someone.dat"), "s");
        write(old.resolve("campaign/backup/players/old.zip"), "z");
        write(old.resolve("mmconf/gameoptions.xml"), "<options/>");
        Map<String, String> before = readTree(old);

        String report = run(new ServerWizard.OldServer(old, true));

        assertEquals(before, readTree(old));
        assertEquals(new ServerWizard.Settings("Old Campaign", 1111, 3002, 3067), createWizard().readSettings());
        assertEquals("Old Campaign", SettingsFile.read(data.resolve("serverconfig.txt")).get("SERVERNAME"));
        assertEquals("./data/campaignconfig.txt",
              SettingsFile.read(data.resolve("serverconfig.txt")).get("CAMPAIGNCONFIG"));
        assertTrue(readData("campaignconfig.txt").contains("Mine=1"));
        assertEquals("Davion_Light\n@Common_Light,5\n@Missing_Light,1",
              readData("buildtables/standard/Davion_Light.txt").replace("\r", "").strip());
        assertFalse(Files.exists(data.resolve("buildtables/standard/Old Faction_Light.txt")));
        assertEquals("s", Files.readString(server.resolve("campaign/players/someone.dat")));
        assertFalse(Files.exists(server.resolve("campaign/backup")));
        assertEquals("c", readData("certificate/server.p12"));
        assertTrue(Files.exists(server.resolve("mmconf/gameoptions.xml")));
        assertFalse(Files.exists(data.resolve("images")));
        // files that the old server does not have stay
        assertTrue(readData("terrain.xml").contains("<NAME>Plains</NAME>"));
        for (String expected : List.of("images", "10.0.0.1", "1 factions, 1 planets and 1 players", "Converted: 1",
              "CHECK THESE 1 NOTES", "Missing_Light")) {
            assertTrue(report.contains(expected), expected + " is missing in: " + report);
        }
    }

    @Test
    void customUnitsAreImportedWithAnOldServer() throws IOException {
        Path old = folder.resolve("old");
        String locust = Files.readString(UNIT_FILES.resolve("meks/3039u/Locust LCT-1V.mtf"));
        write(old.resolve("data/mekfiles/customs/My Locust.mtf"), locust.replace("LCT-1V", "MINE-1"));
        write(old.resolve("data/buildtables/standard/Davion_Light.txt"), "5 My Locust.mtf\n");
        write(data.resolve("mekfiles/official.mtf"), "x");
        String report = run(new ServerWizard.OldServer(old, false), new ServerWizard.CustomUnits(old, true));

        assertTrue(readData("mekfiles/custom/My Locust.mtf").contains("model:MINE-1"));
        assertTrue(readData("buildtables/standard/Davion_Light.txt").contains("My Locust.mtf,5"));
        // the units of the server stay where they are
        assertTrue(Files.exists(data.resolve("mekfiles/official.mtf")));
        assertFalse(report.contains("CHECK THESE"), report);
        assertTrue(report.contains(data.resolve("mekfiles").resolve("custom").toString()), report);
    }

    @Test
    void wizardCanReplaceTheSettingsOfAnOldServer() throws IOException {
        Path old = folder.resolve("old");
        write(old.resolve("data/campaignconfig.txt"), "ServerName=Old\n");
        assertEquals(2, createWizard().findWarnings(SETTINGS, new ServerWizard.OldServer(old, false), null).size());
        run(new ServerWizard.OldServer(old, false));
        assertEquals(SETTINGS, createWizard().readSettings());
    }

    @Test
    void refusesOtherFolders() throws IOException {
        assertNotNull(new OldServerImport(folder).findProblem(server));
        assertNotNull(new OldServerImport(server).findProblem(server));
        Files.createDirectories(folder.resolve("old/data"));
        assertNull(new OldServerImport(folder.resolve("old")).findProblem(server));
    }

    /** @return a saved unit, as in the file of a player */
    private static String createSavedUnit(int unitId, int pilotId) {
        return "CM$Locust LCT-1V.mtf$0$1$Maker$Pilot#0#4#5#0#0#Faction#" + pilotId + "#0#0#$0$" + unitId + "$true$0$";
    }

    private static void createZip(Path archive, Map<String, String> entries) throws IOException {
        Files.createDirectories(archive.getParent());
        try (ZipOutputStream output = new ZipOutputStream(Files.newOutputStream(archive))) {
            for (Map.Entry<String, String> entry : entries.entrySet()) {
                output.putNextEntry(new ZipEntry(entry.getKey()));
                output.write(entry.getValue().getBytes(StandardCharsets.UTF_8));
                output.closeEntry();
            }
        }
    }

    private void createBackupArchives(Path backup, String time, String name) throws IOException {
        String locust = Files.readString(UNIT_FILES.resolve("meks/3039u/Locust LCT-1V.mtf"));
        // the names are those that the backup of a server on Windows has
        createZip(backup.resolve("data" + time + ".zip"), Map.of(
              "./data/serverconfig.txt", "SERVERPORT=1111\nCAMPAIGNCONFIG=./data/my.txt\n",
              "./data/my.txt", "ServerName=" + name + "\nCampaignYear=3071\n",
              "./data/davion_configs.dat", "Limit=1",
              ".\\data\\buildtables/", "",
              ".\\data\\buildtables\\standard/Davion_Light.txt", "5 My Locust.mtf\n",
              ".\\data\\mechfiles/My Locust.mtf", locust.replace("LCT-1V", "MINE-1")));
        createZip(backup.resolve("factions" + time + ".zip"), Map.of("davion.dat", createSavedUnit(70, 9)));
        createZip(backup.resolve("planets" + time + ".zip"), Map.of("terra.dat", "p", "terra.bak", "b"));
    }

    @Test
    void readsTheArchivesOfABackup() throws IOException {
        Path backup = folder.resolve("backup");
        createBackupArchives(backup, "2025.10.11.13.00", "Complete");
        createZip(backup.resolve("players2025.10.11.13.00.zip"), Map.of("someone.dat", createSavedUnit(3000, 5)));
        // this one is newer, but was interrupted
        createBackupArchives(backup, "2025.12.24.13.00", "Broken");
        Map<String, String> before = readTree(backup);
        ServerWizard.OldServer old = new ServerWizard.OldServer(backup, true);
        ServerWizard.CustomUnits units = new ServerWizard.CustomUnits(backup, true);
        assertNull(new OldServerImport(backup).findProblem(server));
        assertEquals(List.of(), createWizard().findWarnings(SETTINGS, old, units));

        String report = run(old, units);

        assertEquals(before, readTree(backup));
        assertEquals(new ServerWizard.Settings("Complete", 1111, 3002, 3071), createWizard().readSettings());
        assertEquals("Limit=1", readData("davion_configs.dat"));
        assertTrue(readData("mekfiles/custom/My Locust.mtf").contains("model:MINE-1"));
        assertTrue(readData("buildtables/standard/Davion_Light.txt").contains("My Locust.mtf,5"));
        assertTrue(Files.exists(server.resolve("campaign/players/someone.dat")));
        // the next unit and the last pilot
        assertEquals(List.of("3001", "9"), Files.readAllLines(server.resolve("campaign/topserverid.dat")));
        assertTrue(report.contains("1 factions, 1 planets and 1 players"), report);
        assertTrue(report.contains("players2025.10.11.13.00.zip"), report);
        assertFalse(report.contains("wizard-work"), report);
    }

    @Test
    void readsUnpackedBackups() throws IOException {
        for (String layout : List.of("data/data", "data")) {
            String[] names = (layout + "/").split("/");
            String time = "2025.10.11.13.00";
            Path backup = folder.resolve("unpacked" + names.length);
            Path oldData = backup.resolve(names[0] + time).resolve(names.length > 1 ? names[1] : "");
            write(oldData.resolve("campaignconfig.txt"), "ServerName=Raw\n");
            write(backup.resolve("factions" + time + "/davion.dat"), "f");
            write(backup.resolve("planets" + time + "/terra.dat"), "p");
            OldServerFiles files = OldServerFiles.find(backup);
            assertTrue(files.isFound(), layout);
            assertTrue(files.hasCampaign(), layout);
            assertEquals(List.of("players"), files.findMissingParts());
            assertEquals(oldData, files.open(OldServerFiles.DATA, folder.resolve("unused")));
            assertEquals("Raw", new OldServerImport(backup).readCampaignConfig().get("ServerName"));
        }
    }

    @Test
    void readsArchivesOfTheUsualFolders() throws IOException {
        Path backup = folder.resolve("backup");
        createZip(backup.resolve("data.zip"), Map.of("data/campaignconfig.txt", "ServerName=Zipped\n"));
        createZip(backup.resolve("campaign.zip"), Map.of("campaign/factions/davion.dat", "f",
              "campaign/planets/terra.dat", "p", "campaign/players/someone.dat", "s", "campaign/backup/old.zip", "z"));
        ServerWizard.OldServer old = new ServerWizard.OldServer(backup, true);
        assertEquals(1, createWizard().findWarnings(SETTINGS, old, null).size());
        run(old);
        assertEquals("Zipped", createWizard().readSettings().name());
        assertEquals("s", Files.readString(server.resolve("campaign/players/someone.dat")));
        assertFalse(Files.exists(server.resolve("campaign/backup")));
    }

    @Test
    void acceptsTheFoldersInAServer() throws IOException {
        Path old = folder.resolve("old");
        write(old.resolve("data/campaignconfig.txt"), "ServerName=Old\n");
        write(old.resolve("campaign/factions/davion.dat"), "f");
        for (String name : List.of("data", "campaign")) {
            OldServerFiles files = OldServerFiles.find(old.resolve(name));
            assertTrue(files.isServerFolder());
            assertTrue(files.hasCampaign());
            assertEquals("Old", new OldServerImport(old.resolve(name)).readCampaignConfig().get("ServerName"));
        }
        assertNotNull(new OldServerImport(server.resolve("data")).findProblem(server));
    }

    @Test
    void playersOfAnOldServerAreNotInactive() throws IOException {
        Path old = folder.resolve("old");
        write(old.resolve("data/campaignconfig.txt"), "PurgePlayerFilesDays=90\n");
        Path player = old.resolve("campaign/players/someone.dat");
        write(player, "s");
        FileTime longAgo = FileTime.from(Instant.parse("2020-01-01T00:00:00Z"));
        Files.setLastModifiedTime(player, longAgo);
        run(new ServerWizard.OldServer(old, true));
        assertEquals(longAgo, Files.getLastModifiedTime(player));
        assertTrue(Files.getLastModifiedTime(server.resolve("campaign/players/someone.dat")).toInstant()
                         .isAfter(Instant.now().minusSeconds(600)));
    }

    @Test
    void refusesArchivesThatLeadOutOfTheFolder() throws IOException {
        Path backup = folder.resolve("backup");
        createZip(backup.resolve("data.zip"), Map.of("data/campaignconfig.txt", "a=b", "../../evil.txt", "x"));
        Map<String, String> before = readTree(server);
        assertThrows(IOException.class, () -> run(new ServerWizard.OldServer(backup, true)));
        assertEquals(before, readTree(server));
        assertFalse(Files.exists(folder.resolve("evil.txt")));
    }

    @Test
    void keepsAllTextFilesOfAnOldServer() throws IOException {
        Path old = folder.resolve("old");
        write(old.resolve("data/campaignconfig.txt"), "ServerName=Old\n");
        write(old.resolve("data/My Event/round one/orders.txt"), "o");
        write(old.resolve("data/My Event/round one/MAP.XML"), "m");
        write(old.resolve("data/My Event/round one/map.png"), "i");
        write(old.resolve("data/own.dat"), "d");
        write(old.resolve("data/images/big.png"), "i");
        write(old.resolve("data/names/same.txt"), "same");
        write(old.resolve("data/names/mine/changed.txt"), "old");
        write(old.resolve("campaign/costmodifiers/davion.dat"), "c");
        write(data.resolve("names/same.txt"), "same");
        write(data.resolve("names/mine/changed.txt"), "new");

        String report = run(new ServerWizard.OldServer(old, true));

        assertEquals("o", readData("My Event/round one/orders.txt"));
        assertEquals("m", readData("My Event/round one/MAP.XML"));
        assertFalse(Files.exists(data.resolve("My Event/round one/map.png")));
        assertEquals("d", readData("own.dat"));
        assertEquals("c", Files.readString(server.resolve("campaign/costmodifiers/davion.dat")));
        // the new server keeps the files of MegaMek
        assertEquals("new", readData("names/mine/changed.txt"));
        assertEquals("old", readData("old-server-files/names/mine/changed.txt"));
        assertFalse(Files.exists(data.resolve("old-server-files/names/same.txt")));
        assertTrue(report.contains(".xml were copied from: My Event"), report);
        assertTrue(report.contains("does not use them: images"), report);
    }

    @Test
    void unitsGetTheFilesThatMegaMekHasNow() throws IOException {
        Path old = folder.resolve("old");
        String locust = Files.readString(UNIT_FILES.resolve("meks/3039u/Locust LCT-1V.mtf"))
                              .replaceFirst("(?m)^chassis:.*$", "chassis:Known Unit")
                              .replaceFirst("(?m)^model:.*$", "model:KNO-1");
        write(old.resolve("data/mechfiles/Old Name.mtf"), locust);
        write(old.resolve("data/buildtables/standard/Davion_Light.txt"), "5 old name.mtf\n");
        String unit = createSavedUnit(5, 6);
        String other = "CP~Caf\u00e9 $100$ 5%~" + unit + "~";
        Path player = old.resolve("campaign/players/someone.dat");
        Files.createDirectories(player.getParent());
        Files.writeString(player, other + unit.replace("Locust LCT-1V.mtf", "Old Name.mtf"),
              StandardCharsets.ISO_8859_1);

        String report = run(new ServerWizard.OldServer(old, true), new ServerWizard.CustomUnits(old, true));

        assertEquals(other + unit.replace("Locust LCT-1V.mtf", "Known.mtf"),
              Files.readString(server.resolve("campaign/players/someone.dat"), StandardCharsets.ISO_8859_1));
        assertTrue(readData("buildtables/standard/Davion_Light.txt").contains("Known.mtf,5"));
        assertTrue(report.contains("1 units of players and factions"), report);
    }

    @Test
    void emptyFilesAreReplacedWithTheirCopies() throws IOException {
        Path old = folder.resolve("old");
        write(old.resolve("data/campaignconfig.txt"), "ServerName=Old\n");
        write(old.resolve("campaign/planets/terra.dat"), "");
        write(old.resolve("campaign/planets/terra.bak"), "saved");
        write(old.resolve("campaign/planets/luthien.dat"), "new");
        write(old.resolve("campaign/planets/luthien.bak"), "older");
        write(old.resolve("campaign/planets/bayindir.dat"), "");
        write(old.resolve("campaign/planets/bayindir.bak"), "PL#Bayindir#true#20160701192238#219#66#");
        write(old.resolve("campaign/planets/other.dat"), "PL#Other#true#20160701192238#219#66#");
        write(old.resolve("campaign/planets/last.dat"), "PL#Last#true#20160701192238#300#66#");
        run(new ServerWizard.OldServer(old, true));
        assertEquals("saved", Files.readString(server.resolve("campaign/planets/terra.dat")));
        assertEquals("new", Files.readString(server.resolve("campaign/planets/luthien.dat")));
        // the old server has given its number to another planet
        assertEquals("PL#Bayindir#true#20160701192238#301#66#",
              Files.readString(server.resolve("campaign/planets/bayindir.dat")));
    }

    @Test
    void numbersCanBeTyped() {
        JSpinner spinner = ServerWizardFrame.createSpinner(3025, ServerWizard.FIRST_YEAR, ServerWizard.LAST_YEAR);
        JTextField field = ((JSpinner.NumberEditor) spinner.getEditor()).getTextField();
        assertTrue(field.isEditable());
        field.setText("3071");
        assertNull(ServerWizardFrame.findSpinnerProblem(spinner));
        assertEquals(3071, spinner.getValue());
        for (String wrong : List.of("307", "30713025", "", "year")) {
            field.setText(wrong);
            String problem = ServerWizardFrame.findSpinnerProblem(spinner);
            assertNotNull(problem, wrong);
            assertTrue(problem.contains("2398") && problem.contains("3300"), problem);
            // the operator can correct what was typed
            assertEquals(wrong, field.getText());
            assertEquals(3071, spinner.getValue());
        }
    }

    @Test
    void economyIsWrittenWithThePointsOfANewPlayer() throws IOException {
        assertEquals(CampaignSystem.CLASSIC, createWizard().readChaosRules().getSystem());
        assertEquals(1000, createWizard().readChaosRules().getWarchestRules().startWarchestPoints());

        run(new ServerWizard.Settings("My Server", 3001, 3002, 3050,
              new ServerWizard.Economy(CampaignSystem.CHAOS_CAMPAIGN, 700, 30)), new ServerWizard.BlankSlate(), null);

        ChaosRules rules = createWizard().readChaosRules();
        assertEquals(CampaignSystem.CHAOS_CAMPAIGN, rules.getSystem());
        assertEquals(700, rules.getWarchestRules().startWarchestPoints());
        assertEquals(30, rules.getWarchestRules().startSupportPoints());
        assertEquals(3000, rules.getMercenaryStartSupportPoints());
    }

    @Test
    void oldServerKeepsItsEconomyIfItsSettingsAreKept() throws IOException {
        Path old = Files.createDirectories(folder.resolve("old-economy"));
        write(old.resolve("data/serverconfig.txt"), "SERVERNAME=Old\n");
        write(old.resolve("data/campaignconfig.txt"), "CampaignSystem=ChaosCampaign\nChaosStartWarchestPoints=444\n");
        write(old.resolve("campaign/factions/davion.dat"), "f");
        ServerWizard.Settings classic = new ServerWizard.Settings("My Server", 3001, 3002, 3050,
              new ServerWizard.Economy(CampaignSystem.CLASSIC, 0, 0));

        run(classic, new ServerWizard.OldServer(old, true), null);

        assertEquals(CampaignSystem.CHAOS_CAMPAIGN, createWizard().readChaosRules().getSystem());
        assertEquals(444, createWizard().readChaosRules().getWarchestRules().startWarchestPoints());
    }
}
