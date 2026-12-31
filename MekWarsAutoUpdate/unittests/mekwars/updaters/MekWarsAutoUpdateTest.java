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

package mekwars.updaters;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.InetAddress;
import java.net.ServerSocket;
import java.net.Socket;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.util.List;

import mekwars.connection.KnownServers;
import mekwars.connection.ServerCertificate;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/**
 * Tests the check before the client starts. Only the mode {@code CHECK} is used, which never starts a program, and no
 * window can open in the tests.
 */
class MekWarsAutoUpdateTest {
    /** The updater reads the settings of the folder it runs in. */
    private static final Path CONFIG = Path.of("data", "mwconfig.txt");
    private static final String EMPTY_FILE = "e3b0c44298fc1c149afbf4c8996fb92427ae41e4649b934ca495991b7852b855";
    private static final Path NEW_FILE = Path.of("updater-test.txt");

    @TempDir
    private Path folder;

    @BeforeEach
    @AfterEach
    void removeFiles() throws IOException {
        Files.createDirectories(CONFIG.getParent());
        Files.deleteIfExists(CONFIG);
        Files.deleteIfExists(NEW_FILE);
        Files.deleteIfExists(KnownServers.DEFAULT_FILE);
    }

    private void configure(String manifest, String updateKey) throws IOException {
        Files.createDirectories(folder.resolve("1.0"));
        Files.writeString(folder.resolve("LatestVersion.ver"), "1.0");
        Files.writeString(folder.resolve("1.0/Manifest.txt"), manifest);
        Files.writeString(folder.resolve("UpdateKey.txt"), updateKey);
        Files.write(CONFIG, List.of("UPDATE_URL=" + folder.toUri(), "UPDATE_KEY=old", "NAME=me"));
    }

    @Test
    void theKeyOfTheServerIsStoredIfTheFilesAreCurrent() throws IOException {
        Files.writeString(NEW_FILE, "");
        configure("updater-test.txt*updater-test.txt*" + EMPTY_FILE, "a\\b");

        new MekWarsAutoUpdate(new String[] { "CHECK" });

        List<String> lines = Files.readAllLines(CONFIG);
        assertEquals(List.of("UPDATE_URL=" + folder.toUri(), "NAME=me", "UPDATEKEY=a\\\\b"), lines);
    }

    @Test
    void nothingIsChangedIfThePlayerCannotAgree() throws IOException {
        configure("updater-test.txt*updater-test.txt*" + "0".repeat(64), "new");
        List<String> before = Files.readAllLines(CONFIG);

        new MekWarsAutoUpdate(new String[] { "CHECK" });

        assertFalse(Files.exists(NEW_FILE));
        assertEquals(before, Files.readAllLines(CONFIG));
    }

    @Test
    void aServerWithoutFilesLeavesTheSettingsAlone() throws IOException {
        configure("", "new");
        List<String> before = Files.readAllLines(CONFIG);

        new MekWarsAutoUpdate(new String[] { "CHECK" });

        assertEquals(before, Files.readAllLines(CONFIG));
    }

    /** Answers like the data port of a campaign server. */
    private void answer(ServerSocket server) {
        while (!server.isClosed()) {
            try (Socket socket = server.accept();
                  BufferedReader in = new BufferedReader(new InputStreamReader(socket.getInputStream()))) {
                String line = in.readLine();
                if (line == null) {
                    continue;
                }
                while (!in.readLine().isEmpty()) {
                    // the headers do not matter
                }
                byte[] content = Files.readAllBytes(folder.resolve(line.split(" ")[1].substring(1)));
                OutputStream out = socket.getOutputStream();
                out.write(("HTTP/1.1 200 OK\r\nContent-Length: " + content.length + "\r\n\r\n").getBytes());
                out.write(content);
            } catch (IOException ex) {
                // the updater does not trust this server, or the test is over
            }
        }
    }

    /** Without an address for updates, the updater asks the campaign server, but only if the player trusts it. */
    @Test
    void theCampaignServerNeedsTheRightCertificate() throws IOException {
        Files.writeString(NEW_FILE, "");
        configure("updater-test.txt*updater-test.txt*" + EMPTY_FILE, "new");
        Path file = folder.resolve("server.p12");
        ServerCertificate.create(file, "password");
        ServerCertificate certificate = ServerCertificate.load(file, "password");
        try (ServerSocket server = certificate.createServerSocket(0, InetAddress.getLoopbackAddress())) {
            Thread.ofPlatform().daemon().start(() -> answer(server));
            List<String> settings = List.of("SERVER_IP=127.0.0.1", "SERVERPORT=1",
                  "DATAPORT=" + server.getLocalPort());

            Files.write(CONFIG, settings);
            new MekWarsAutoUpdate(new String[] { "CHECK" });
            assertEquals(settings, Files.readAllLines(CONFIG));

            Files.write(CONFIG, settings);
            Files.writeString(CONFIG, "SERVERCERTIFICATE=" + "00".repeat(32) + "\n", StandardOpenOption.APPEND);
            new MekWarsAutoUpdate(new String[] { "CHECK" });
            assertFalse(Files.readAllLines(CONFIG).contains("UPDATEKEY=new"));

            Files.write(CONFIG, settings);
            Files.writeString(CONFIG, "SERVERCERTIFICATE=" + certificate.getFingerprint() + "\n",
                  StandardOpenOption.APPEND);
            new MekWarsAutoUpdate(new String[] { "CHECK" });
            assertTrue(Files.readAllLines(CONFIG).contains("UPDATEKEY=new"));
        }
    }
}
