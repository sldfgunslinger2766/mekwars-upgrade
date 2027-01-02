/*
 * Copyright (C) 2026-2027 The MegaMek Team. All Rights Reserved.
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

package mekwars.client.protocol;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.PrintStream;
import java.net.InetAddress;
import java.net.ServerSocket;
import java.net.Socket;
import java.nio.charset.Charset;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Map;
import java.util.Properties;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;

import mekwars.client.MWClient;
import mekwars.common.Equipment;
import mekwars.common.campaign.clientutils.protocol.ServerConnections;
import mekwars.common.gui.GUIClientConfig;
import mekwars.connection.ServerCertificate;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/** Tests what the client fetches from the data port and keeps in its cache, with a small local server. */
class DataFetchClientTest {
    @TempDir
    private static Path certificateFolder;
    private static ServerCertificate certificate;

    @BeforeAll
    static void createCertificate() throws IOException {
        Path file = certificateFolder.resolve("server.p12");
        ServerCertificate.create(file, "password");
        certificate = ServerCertificate.load(file, "password");
        ServerConnections.trustOnly(certificate.getFingerprint());
    }

    @TempDir
    private Path cache;

    /** For each command the lines that the server sends. It closes the connection after an unknown command. */
    private final Map<String, List<String>> answers = new ConcurrentHashMap<>();
    private final List<String> requests = new CopyOnWriteArrayList<>();
    /** The server closes the connection after its answer to this command. */
    private volatile String brokenAnswer = "";
    private ServerSocket server;
    private DataFetchClient fetcher;
    private final MWClient client = mock(MWClient.class);

    @BeforeEach
    void startServer() throws IOException {
        server = certificate.createServerSocket(0, InetAddress.getByName("127.0.0.1"));
        Thread thread = new Thread(this::serve);
        thread.setDaemon(true);
        thread.start();
        fetcher = new DataFetchClient(server.getLocalPort(), 5_000);
        fetcher.setData("127.0.0.1", cache.toString());
        answers.put("ServerVersion", List.of("ServerVersion=1.0"));
        when(client.getCacheDir()).thenReturn(cache.toString());
    }

    @AfterEach
    void stopServer() throws IOException {
        fetcher.closeDataConnection();
        server.close();
    }

    private void serve() {
        while (!server.isClosed()) {
            try (Socket socket = server.accept()) {
                BufferedReader in = new BufferedReader(
                      new InputStreamReader(socket.getInputStream(), Charset.defaultCharset()));
                PrintStream out = new PrintStream(socket.getOutputStream(), false, Charset.defaultCharset());
                String command;
                while ((command = in.readLine()) != null) {
                    in.readLine();
                    String name = command.substring("cmd=".length());
                    requests.add(name);
                    if (!answers.containsKey(name)) {
                        break;
                    }
                    out.println("lasttimestamp=20260101000000");
                    answers.get(name).forEach(out::println);
                    out.flush();
                    if (name.equals(brokenAnswer)) {
                        break;
                    }
                }
            } catch (IOException ex) {
                // the test is over, or the client has hung up
            }
        }
    }

    @Test
    void boardsAreRead() {
        answers.put("BoardList", List.of("boards.size=2", "board=/a.board", "board=/b.board"));

        assertEquals(List.of("/a.board", "/b.board"), fetcher.getBoards());
    }

    @Test
    void noBoardsIfTheAnswerBreaksOff() {
        brokenAnswer = "BoardList";
        answers.put("BoardList", List.of("boards.size=2", "board=/a.board"));

        assertEquals(List.of(), fetcher.getBoards());
    }

    @Test
    void aClosedConnectionIsOpenedAgain() {
        brokenAnswer = "BoardList";
        answers.put("BoardList", List.of("boards.size=1", "board=/a.board"));
        fetcher.getBoards();

        assertEquals(List.of("/a.board"), fetcher.getBoards());
    }

    @Test
    void theServerConfigurationIsDownloadedAndCached() throws IOException {
        Properties configs = new Properties();
        when(client.getServerConfigs()).thenReturn(configs);
        answers.put("ServerConfig", List.of("ConfigLine=#Timestamp=123", "ConfigLine=Key=value"));

        fetcher.getServerConfigData(client);

        assertEquals("value", configs.getProperty("Key"));
        assertEquals(List.of("#Timestamp=123", "Key=value"), Files.readAllLines(cache.resolve("campaignconfig.txt")));
    }

    @Test
    void aCurrentCachedConfigurationIsNotDownloadedAgain() throws IOException {
        Properties configs = new Properties();
        when(client.getServerConfigs()).thenReturn(configs);
        Files.write(cache.resolve("campaignconfig.txt"), List.of("#Timestamp=123", "Key=cached"));
        answers.put("ConfigTimestamp", List.of("ConfigTimestamp=123"));

        fetcher.getServerConfigData(client);

        assertEquals("cached", configs.getProperty("Key"));
        assertEquals(List.of("ConfigTimestamp"), requests);
    }

    @Test
    void anOutdatedConfigurationIsReplaced() throws IOException {
        Properties configs = new Properties();
        when(client.getServerConfigs()).thenReturn(configs);
        when(client.getConfig()).thenReturn(mock(GUIClientConfig.class));
        Files.write(cache.resolve("campaignconfig.txt"), List.of("#Timestamp=123", "Key=cached"));
        answers.put("ConfigTimestamp", List.of("ConfigTimestamp=456"));
        answers.put("ServerConfig", List.of("ConfigLine=#Timestamp=456", "ConfigLine=Key=new"));

        fetcher.getServerConfigData(client);

        assertEquals("new", configs.getProperty("Key"));
    }

    @Test
    void theSavedConfigurationStaysIfTheServerDoesNotAnswer() throws IOException {
        when(client.getServerConfigs()).thenReturn(new Properties());
        GUIClientConfig config = mock(GUIClientConfig.class);
        // no dialog about the lost connection
        when(config.isParam("DEDICATED")).thenReturn(true);
        when(client.getConfig()).thenReturn(config);
        Files.write(cache.resolve("campaignconfig.txt"), List.of("#Timestamp=123", "Key=cached"));

        fetcher.getServerConfigData(client);

        assertEquals(List.of("#Timestamp=123", "Key=cached"),
              Files.readAllLines(cache.resolve("campaignconfig.txt")));
    }

    @Test
    void theOperationListIsOnlyFetchedIfItChanged() throws IOException {
        answers.put("OpList", List.of("ListLine=#Timestamp=1", "ListLine=Raid"));
        fetcher.checkForMostRecentOpList();
        assertEquals(List.of("#Timestamp=1", "Raid"), Files.readAllLines(cache.resolve("OpList.txt")));

        requests.clear();
        answers.put("OpListTimestamp", List.of("OpListTimestamp=1"));
        fetcher.checkForMostRecentOpList();

        assertEquals(List.of("OpListTimestamp"), requests);
    }

    @Test
    void newBannedAmmunitionIsLoadedAndSaved() throws IOException {
        answers.put("BannedAmmo", List.of("BannedAmmo=77", "BannedAmmo=server#A#", "BannedAmmo=Davion#B#"));

        fetcher.getBannedAmmoData(client);

        verify(client).clearBanAmmo();
        verify(client).loadBanAmmo("server#A#");
        verify(client).loadBanAmmo("Davion#B#");
        verify(client).saveBannedAmmo("77");
    }

    @Test
    void currentBannedAmmunitionComesFromTheCache() throws IOException {
        Files.write(cache.resolve("banammo.dat"), List.of("77", "server#A#"));
        answers.put("BannedAmmoTimeStamp", List.of("BannedAmmoTimeStamp=77"));

        fetcher.getBannedAmmoData(client);

        verify(client).loadBanAmmo("server#A#");
        verify(client, never()).saveBannedAmmo(anyString());
    }

    @Test
    void newBannedTargetingSystemsAreLoadedAndSaved() throws IOException {
        answers.put("BanTargeting", List.of("BanTargeting=5", "BanTargeting=1#2#"));

        fetcher.getBanTargetingData(client);

        verify(client).loadBanTargeting("1#2#");
        verify(client).saveBannedTargetingSystems("5");
    }

    @Test
    void currentBannedTargetingSystemsComeFromTheCache() throws IOException {
        Files.write(cache.resolve("bantargeting.dat"), List.of("5", "3#"));
        answers.put("BanTargetingTimeStamp", List.of("BanTargetingTimeStamp=5"));

        fetcher.getBanTargetingData(client);

        verify(client).loadBanTargeting("3#");
        verify(client, never()).saveBannedTargetingSystems(anyString());
    }

    @Test
    void traitFilesAreWrittenForEachFaction() throws IOException {
        answers.put("ServerTrait", List.of("TraitLine=Davion", "TraitLine=2", "TraitLine=Brave", "TraitLine=Calm",
              "TraitLine=../Liao", "TraitLine=1", "TraitLine=Sly"));

        fetcher.getServerTraitFiles();

        assertEquals(List.of("Brave", "Calm"), Files.readAllLines(cache.resolve("daviontraitnames.txt")));
        try (var files = Files.list(cache)) {
            assertEquals(2, files.count(), "A name from the server must not leave the cache folder");
        }
    }

    @Test
    void noPlanetUpdateWithoutServer() throws IOException {
        server.close();

        assertFalse(fetcher.getPlanetsUpdate(null));
        assertNull(fetcher.getChangesSinceLastRefresh().get(1));
    }

    @Test
    void aPlanetUpdateIsStoredInTheCache() throws IOException {
        answers.put("PDiff", List.of("houses.size=0", "lasttimestamp=20260203040506", "FullUpdate=true",
              "planets.size=0"));

        assertTrue(fetcher.getPlanetsUpdate(new mekwars.common.CampaignData()));

        assertTrue(Files.exists(cache.resolve("data.dat")));
        assertTrue(Files.exists(cache.resolve("dataLastUpdated.dat")));
    }

    /** After a start of the server it sends all planets; the map must not show all of them as changed. */
    @Test
    void aFullUpdateOnlyNotesPlanetsWithAnotherInfluence() {
        mekwars.common.CampaignData data = new mekwars.common.CampaignData();
        data.addPlanet(planet(1, 100));
        data.addPlanet(planet(2, 100));
        answerWithPlanets(true, planet(1, 100), planet(2, 60), planet(3, 100));

        assertTrue(fetcher.getPlanetsUpdate(data));

        assertEquals(3, data.getAllPlanets().size());
        assertEquals(java.util.Set.of(2), fetcher.getChangesSinceLastRefresh().keySet());
    }

    @Test
    void aPartialUpdateNotesAllItsPlanets() {
        mekwars.common.CampaignData data = new mekwars.common.CampaignData();
        data.addPlanet(planet(1, 100));
        data.addPlanet(planet(2, 100));
        answerWithPlanets(false, planet(1, 100));

        assertTrue(fetcher.getPlanetsUpdate(data));

        assertEquals(2, data.getAllPlanets().size());
        assertEquals(java.util.Set.of(1), fetcher.getChangesSinceLastRefresh().keySet());
    }

    @Test
    void readingAnUpdateChangesNothingYet() throws IOException, java.text.ParseException {
        mekwars.common.CampaignData data = new mekwars.common.CampaignData();
        data.addPlanet(planet(1, 100));
        answerWithPlanets(false, planet(1, 60));

        DataFetchClient.PlanetsUpdate update = fetcher.readPlanetsUpdate(data, 5_000);

        assertFalse(update.isEmpty());
        assertEquals(100, data.getPlanet(1).getInfluence().getInfluence(1));
        assertTrue(fetcher.getChangesSinceLastRefresh().isEmpty());
        assertNull(fetcher.getLastTimestamp());
    }

    @Test
    void anUpdateWithoutPlanetsIsEmpty() throws IOException, java.text.ParseException {
        answerWithPlanets(false);

        assertTrue(fetcher.readPlanetsUpdate(new mekwars.common.CampaignData(), 5_000).isEmpty());
    }

    @Test
    void planetsThatNoLongerExistDisappear() {
        mekwars.common.CampaignData data = new mekwars.common.CampaignData();
        data.addPlanet(planet(1, 100));
        data.addPlanet(planet(2, 100));
        answerWithPlanets(true, planet(2, 100));

        assertTrue(fetcher.getPlanetsUpdate(data));

        assertEquals(List.of(2), data.getAllPlanets().stream().map(mekwars.common.Planet::getId).toList());
    }

    private static mekwars.common.Planet planet(int id, int influence) {
        return new mekwars.common.Planet(id, "Planet " + id, new mekwars.common.util.Position(id, id),
              new mekwars.common.Influences(new java.util.HashMap<>(Map.of(1, influence))));
    }

    private void answerWithPlanets(boolean full, mekwars.common.Planet... planets) {
        java.io.StringWriter text = new java.io.StringWriter();
        mekwars.common.persistence.BinWriter writer = new mekwars.common.persistence.BinWriter(
              new java.io.PrintWriter(text));
        writer.println(0, "houses.size");
        writer.println("20260203040506", "lasttimestamp");
        writer.println(full, "FullUpdate");
        writer.println(planets.length, "planets.size");
        for (mekwars.common.Planet planet : planets) {
            planet.binOut(writer);
        }
        answers.put("PDiff", text.toString().lines().toList());
    }

    @Test
    void theSameVersionNeedsNoUpdate() throws IOException {
        answers.put("ServerVersion", List.of("ServerVersion=" + MWClient.CLIENT_VERSION));
        answers.put("ForceUpdateKey", List.of("ForceUpdateKey="));

        fetcher.checkServerVersion(client);

        verify(client, never()).goodbye();
        assertEquals(List.of("ServerVersion", "ForceUpdateKey"), requests);
    }

    @Test
    void blackMarketSettingsAreRead() throws IOException {
        java.util.HashMap<String, Equipment> market = new java.util.HashMap<>();
        when(client.getBlackMarketEquipmentList()).thenReturn(market);
        answers.put("BMSetting", List.of("BMSetting=1", "BMSetting=ISMediumLaser", "BMSetting=1.5", "BMSetting=4.0",
              "BMSetting=2", "BMSetting=8"));

        fetcher.getBlackMarketSettings(client);

        Equipment laser = market.get("ISMediumLaser");
        assertEquals(1.5, laser.getMinCost());
        assertEquals(4.0, laser.getMaxCost());
        assertEquals(2, laser.getMinProduction());
        assertEquals(8, laser.getMaxProduction());
    }

    @Test
    void theSavedOperationListStaysIfTheServerDoesNotSendIt() throws IOException {
        Files.write(cache.resolve("OpList.txt"), List.of("#Timestamp=1", "Raid"));
        answers.put("OpListTimestamp", List.of("OpListTimestamp=2"));

        fetcher.checkForMostRecentOpList();

        assertEquals(List.of("#Timestamp=1", "Raid"), Files.readAllLines(cache.resolve("OpList.txt")));
    }

    @Test
    void anAnswerThatBreaksOffDoesNotReplaceTheSavedFiles() throws IOException {
        GUIClientConfig config = mock(GUIClientConfig.class);
        // no dialog about the lost connection
        when(config.isParam("DEDICATED")).thenReturn(true);
        when(client.getConfig()).thenReturn(config);
        when(client.getServerConfigs()).thenReturn(new Properties());
        Files.write(cache.resolve("campaignconfig.txt"), List.of("#Timestamp=123", "Key=cached"));
        Files.write(cache.resolve("OpList.txt"), List.of("#Timestamp=1", "Raid"));
        Files.write(cache.resolve("banammo.dat"), List.of("77", "server#A#"));
        answers.put("ServerConfig", List.of("ConfigLine=#Timestamp=456"));
        answers.put("OpListTimestamp", List.of("OpListTimestamp=2"));
        answers.put("OpList", List.of("ListLine=#Timestamp=2"));
        answers.put("BannedAmmo", List.of("BannedAmmo=78"));

        brokenAnswer = "ServerConfig";
        fetcher.getServerConfigData(client);
        brokenAnswer = "OpList";
        fetcher.checkForMostRecentOpList();
        brokenAnswer = "BannedAmmo";
        fetcher.getBannedAmmoData(client);

        assertEquals(List.of("#Timestamp=123", "Key=cached"),
              Files.readAllLines(cache.resolve("campaignconfig.txt")));
        assertEquals(List.of("#Timestamp=1", "Raid"), Files.readAllLines(cache.resolve("OpList.txt")));
        verify(client).loadBanAmmo("server#A#");
        verify(client, never()).saveBannedAmmo(anyString());
    }

    @Test
    void theConnectionIsUsedAgainAfterAnAnswerOfUnknownLength() throws IOException {
        answers.put("OpList", List.of("ListLine=#Timestamp=1", "ListLine=Raid"));
        answers.put("BoardList", List.of("boards.size=1", "board=/a.board"));

        fetcher.checkForMostRecentOpList();

        assertEquals(List.of("/a.board"), fetcher.getBoards());
        assertEquals(List.of("OpList", "ServerVersion", "BoardList"), requests);
    }
}
