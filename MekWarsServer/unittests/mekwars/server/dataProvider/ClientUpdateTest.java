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

package mekwars.server.dataProvider;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.BufferedReader;
import java.io.IOException;
import java.io.InputStreamReader;
import java.net.InetAddress;
import java.net.ServerSocket;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import javax.net.ssl.SSLSocketFactory;

import mekwars.connection.KnownServers;
import mekwars.connection.SecureConnector;
import mekwars.connection.ServerCertificate;
import mekwars.updaters.AutoUpdater;
import mekwars.updaters.Repository;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/**
 * Updates a client folder with the real updater from the files that the server offers.
 */
class ClientUpdateTest {
    private static final String VERSION = "1.2.3.4";

    @TempDir
    Path temporaryFolder;

    private Path serverFolder;
    private Path clientFolder;
    private ServerSocket serverSocket;
    private String address;
    private SSLSocketFactory trustedServer;

    @BeforeEach
    void startServer() throws IOException {
        serverFolder = Files.createDirectory(temporaryFolder.resolve("client-files"));
        clientFolder = Files.createDirectory(temporaryFolder.resolve("client"));
        Path file = temporaryFolder.resolve("server.p12");
        ServerCertificate.create(file, "password");
        ServerCertificate certificate = ServerCertificate.load(file, "password");
        serverSocket = certificate.createServerSocket(0, InetAddress.getLoopbackAddress());
        address = "https://127.0.0.1:" + serverSocket.getLocalPort();
        ClientFileRequest request = new ClientFileRequest(new ClientFiles(serverFolder, VERSION), () -> "key 1");
        Thread.ofVirtual().start(() -> answerRequests(request));
        trustedServer = new SecureConnector(KnownServers.only(certificate.getFingerprint()), server -> false)
                              .confirm("127.0.0.1", serverSocket.getLocalPort(), 5_000);
    }

    private void answerRequests(ClientFileRequest request) {
        while (!serverSocket.isClosed()) {
            try (Socket socket = serverSocket.accept();
                  BufferedReader in = new BufferedReader(
                        new InputStreamReader(socket.getInputStream(), StandardCharsets.UTF_8))) {
                String line = in.readLine();
                if (line == null) {
                    // only a look at the certificate
                    continue;
                }
                assertTrue(ClientFileRequest.isFileRequest(line));
                request.answer(line, in, socket.getOutputStream());
            } catch (IOException ex) {
                // the test has ended, or the updater has closed the connection
            }
        }
    }

    @AfterEach
    void stopServer() throws IOException {
        serverSocket.close();
    }

    private static void write(Path folder, String name, String content) throws IOException {
        Path file = folder.resolve(name);
        Files.createDirectories(file.getParent());
        Files.writeString(file, content);
    }

    private String readClientFile(String name) throws IOException {
        return Files.readString(clientFolder.resolve(name));
    }

    private void update() throws IOException {
        new AutoUpdater(clientFolder.toString(), null).updateToLatestVersion(new Repository(address, trustedServer));
    }

    @Test
    void refusesAServerWithoutItsCertificate() throws IOException {
        write(serverFolder, "a.jar", "new");

        assertThrows(IOException.class, () -> AutoUpdater.update(clientFolder.toString(), address, null));
        assertThrows(IOException.class,
              () -> AutoUpdater.update(clientFolder.toString(), address.replace("https", "http"), null));

        assertFalse(Files.exists(clientFolder.resolve("a.jar")));
    }

    @Test
    void replacesChangedAndAddsMissingFiles() throws IOException {
        write(serverFolder, "MegaMek.jar", "new");
        write(serverFolder, "data/mekfiles/custom/Atlas #1 100% Ä.mtf", "custom unit");
        write(clientFolder, "MegaMek.jar", "old");
        write(clientFolder, "lib/other.jar", "only here");

        update();

        assertEquals("new", readClientFile("MegaMek.jar"));
        assertEquals("custom unit", readClientFile("data/mekfiles/custom/Atlas #1 100% Ä.mtf"));
        assertEquals("only here", readClientFile("lib/other.jar"));
    }

    @Test
    void keepsSettingsScriptsAndJava() throws IOException {
        for (String name : new String[] { "data/mwconfig.txt", "startClient.bat", "runtime/java.sh" }) {
            write(serverFolder, name, "server");
            write(clientFolder, name, "player");
        }

        update();

        assertEquals("player", readClientFile("data/mwconfig.txt"));
        assertEquals("player", readClientFile("startClient.bat"));
        assertEquals("player", readClientFile("runtime/java.sh"));
    }

    @Test
    void restoresAllFilesIfOneCannotBeReplaced() throws IOException {
        write(serverFolder, "a.jar", "new");
        write(serverFolder, "b/c.jar", "new");
        write(clientFolder, "a.jar", "old");
        // a file where the update needs a folder
        write(clientFolder, "b", "in the way");

        assertThrows(IOException.class, this::update);

        assertEquals("old", readClientFile("a.jar"));
        assertEquals("in the way", readClientFile("b"));
    }

    @Test
    void refusesFilesOutsideOfTheClient() throws IOException {
        Path repository = Files.createDirectory(temporaryFolder.resolve("repository"));
        write(repository, "LatestVersion.ver", "1");
        write(repository, "1/evil.txt", "evil");
        write(repository, "1/Manifest.txt", "../evil.txt*evil.txt*" + "0".repeat(64) + "\n");

        assertThrows(IOException.class,
              () -> AutoUpdater.update(clientFolder.toString(), repository.toUri().toString(), null));

        assertFalse(Files.exists(temporaryFolder.resolve("evil.txt")));
    }

    @Test
    void refusesDamagedDownloads() throws IOException {
        Path repository = Files.createDirectory(temporaryFolder.resolve("repository"));
        write(repository, "LatestVersion.ver", "1");
        write(repository, "1/a.jar", "damaged");
        write(repository, "1/Manifest.txt", "a.jar*a.jar*" + "0".repeat(64) + "\n");
        write(clientFolder, "a.jar", "old");

        assertThrows(IOException.class,
              () -> AutoUpdater.update(clientFolder.toString(), repository.toUri().toString(), null));

        assertEquals("old", readClientFile("a.jar"));
    }

    @Test
    void onlySendsListedFiles() throws Exception {
        write(serverFolder, "a.jar", "content");
        write(temporaryFolder, "secret.txt", "secret");
        write(serverFolder, "logs/server.log", "secret");
        Repository repository = new Repository(address, trustedServer);
        String version = repository.getLatestVersion().getName();

        assertThrows(IOException.class, () -> repository.getBinaryFile(version + "/../secret.txt"));
        assertThrows(IOException.class, () -> repository.getBinaryFile(version + "/logs/server.log"));
        assertThrows(IOException.class, () -> repository.getBinaryFile("other/a.jar"));
        try (BufferedReader reader = repository.getCharFile("UpdateKey.txt")) {
            assertEquals("key 1", reader.readLine());
        }
    }

    @Test
    void versionChangesWithTheFiles() throws IOException {
        write(serverFolder, "a.jar", "one");
        String first = new ClientFiles(serverFolder, VERSION).getSnapshot().version();
        String same = new ClientFiles(serverFolder, VERSION).getSnapshot().version();
        write(serverFolder, "a.jar", "two");
        String second = new ClientFiles(serverFolder, VERSION).getSnapshot().version();

        assertTrue(first.startsWith(VERSION + "-"));
        assertEquals(first, same);
        assertNotEquals(first, second);
    }

    @Test
    void worksWithoutFolder() throws IOException {
        ClientFiles.Snapshot snapshot = new ClientFiles(temporaryFolder.resolve("missing"), VERSION).getSnapshot();
        assertTrue(snapshot.files().isEmpty());
    }
}
