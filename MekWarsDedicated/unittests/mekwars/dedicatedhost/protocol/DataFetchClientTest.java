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

package mekwars.dedicatedhost.protocol;

import static org.junit.jupiter.api.Assertions.assertEquals;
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
import java.security.MessageDigest;
import java.security.NoSuchAlgorithmException;
import java.util.HexFormat;
import java.util.List;
import java.util.Map;
import java.util.Properties;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;

import mekwars.common.campaign.clientutils.protocol.ServerConnections;
import mekwars.connection.ServerCertificate;
import mekwars.dedicatedhost.DedConfig;
import mekwars.dedicatedhost.MWDedHost;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/** Tests the connection of the host to the data port, with a small local server. */
class DataFetchClientTest {
    private static final Path OPTIONS = Path.of("mmconf", "gameoptions.xml");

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

    private final List<String> requests = new CopyOnWriteArrayList<>();
    private final Map<String, List<String>> answers = new ConcurrentHashMap<>();
    /** The server closes the connection after its answer to this command. */
    private volatile String brokenAnswer = "";
    private ServerSocket server;
    private DataFetchClient fetcher;

    @BeforeEach
    void startServer() throws IOException {
        server = certificate.createServerSocket(0, InetAddress.getByName("127.0.0.1"));
        Thread thread = new Thread(this::serve);
        thread.setDaemon(true);
        thread.start();
        fetcher = new DataFetchClient(server.getLocalPort(), 5_000);
        fetcher.setData("127.0.0.1", cache.toString());
        answers.put("ServerVersion", List.of("ServerVersion=1.0"));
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
    void gameOptionsAreDownloadedOnlyIfTheyDiffer() throws IOException {
        answers.put("ServerMegaMekGameOptions", List.of("GameOption=<options/>"));
        Files.deleteIfExists(OPTIONS);
        try {
            fetcher.getServerMegaMekGameOptions();
            assertEquals(List.of("<options/>"), Files.readAllLines(OPTIONS));

            // the checksum of the file that was written
            byte[] digest = MessageDigest.getInstance("SHA-256").digest(Files.readAllBytes(OPTIONS));
            answers.put("ServerMegaMekGameOptionsMD5",
                  List.of("ServerMegaMekGameOptionsMD5=" + HexFormat.of().formatHex(digest)));
            requests.clear();
            fetcher.getServerMegaMekGameOptions();

            assertEquals(List.of("ServerMegaMekGameOptionsMD5"), requests);
        } catch (NoSuchAlgorithmException ex) {
            throw new AssertionError(ex);
        } finally {
            Files.deleteIfExists(OPTIONS);
        }
    }

    @Test
    void calculatesSha256AsLowercaseHex() throws IOException, NoSuchAlgorithmException {
        Path file = Files.writeString(cache.resolve("options.xml"), "hello");

        assertEquals("2cf24dba5fb0a30e26e83b2ac5b9e29e1b161e5c1fa7425e73043362938b9824",
              DataFetchClient.getSha256(file.toFile()));
    }

    @Test
    void theSameVersionNeedsNoUpdate() throws IOException {
        MWDedHost host = mock(MWDedHost.class);
        answers.put("ServerVersion", List.of("ServerVersion=" + MWDedHost.CLIENT_VERSION));
        answers.put("ForceUpdateKey", List.of("ForceUpdateKey="));

        fetcher.checkServerVersion(host);

        verify(host, never()).goodbye();
        assertEquals(List.of("ServerVersion", "ForceUpdateKey"), requests);
    }

    @Test
    void theSavedOperationListStaysIfTheServerDoesNotSendIt() throws IOException {
        Files.write(cache.resolve("OpList.txt"), List.of("#Timestamp=1", "Raid"));
        answers.put("OpListTimestamp", List.of("OpListTimestamp=2"));

        fetcher.checkForMostRecentOpList();

        assertEquals(List.of("#Timestamp=1", "Raid"), Files.readAllLines(cache.resolve("OpList.txt")));
    }

    @Test
    void theSavedConfigurationStaysIfTheServerDoesNotAnswer() throws IOException {
        MWDedHost host = mock(MWDedHost.class);
        DedConfig config = mock(DedConfig.class);
        // no dialog about the lost connection
        when(config.isParam("DEDICATED")).thenReturn(true);
        when(host.getConfig()).thenReturn(config);
        Files.write(cache.resolve("campaignconfig.txt"), List.of("#Timestamp=123", "Key=cached"));

        fetcher.getServerConfigData(host);

        assertEquals(List.of("#Timestamp=123", "Key=cached"),
              Files.readAllLines(cache.resolve("campaignconfig.txt")));
    }

    @Test
    void anOutdatedConfigurationIsReplaced() throws IOException {
        MWDedHost host = mock(MWDedHost.class);
        host.serverConfigs = new Properties();
        Files.write(cache.resolve("campaignconfig.txt"), List.of("#Timestamp=123", "Key=cached"));
        answers.put("ConfigTimestamp", List.of("ConfigTimestamp=456"));
        answers.put("ServerConfig", List.of("ConfigLine=#Timestamp=456", "ConfigLine=Key=new"));

        fetcher.getServerConfigData(host);

        assertEquals("new", host.serverConfigs.getProperty("Key"));
        assertEquals(List.of("#Timestamp=456", "Key=new"), Files.readAllLines(cache.resolve("campaignconfig.txt")));
    }

    @Test
    void anAnswerThatBreaksOffDoesNotReplaceTheSavedFile() throws IOException {
        Files.write(cache.resolve("OpList.txt"), List.of("#Timestamp=1", "Raid"));
        answers.put("OpListTimestamp", List.of("OpListTimestamp=2"));
        answers.put("OpList", List.of("ListLine=#Timestamp=2"));
        brokenAnswer = "OpList";

        fetcher.checkForMostRecentOpList();

        assertEquals(List.of("#Timestamp=1", "Raid"), Files.readAllLines(cache.resolve("OpList.txt")));
    }
}
