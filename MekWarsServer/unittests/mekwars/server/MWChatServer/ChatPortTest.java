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
package mekwars.server.MWChatServer;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTimeoutPreemptively;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.io.StringReader;
import java.net.InetAddress;
import java.net.Socket;
import java.nio.file.Path;
import java.time.Duration;
import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

import mekwars.connection.KnownServers;
import mekwars.connection.SecureConnector;
import mekwars.connection.ServerCertificate;
import mekwars.server.util.ConnectionLimits;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/** Tests what the server does with real connections to its chat port before anybody has signed on. */
class ChatPortTest {
    @TempDir
    private Path folder;
    private MWChatServer server;
    private SecureConnector connector;
    private final List<InetAddress> ended = new CopyOnWriteArrayList<>();

    @BeforeEach
    void startServer() throws Exception {
        Path file = folder.resolve("server.p12");
        ServerCertificate.create(file, "password");
        ServerCertificate certificate = ServerCertificate.load(file, "password");
        server = new MWChatServer("127.0.0.1", 0, certificate, new ConnectionLimits(10, 10, 2, 10_000, 5, 60)) {
            @Override
            void connectionClosed(InetAddress address) {
                super.connectionClosed(address);
                ended.add(address);
            }
        };
        Thread.ofPlatform().daemon().start(server::acceptConnections);
        connector = new SecureConnector(KnownServers.only(certificate.getFingerprint()), question -> false);
    }

    @AfterEach
    void stopServer() throws IOException {
        server._serverSocket.close();
    }

    private Socket connect() throws IOException {
        return connector.connect("127.0.0.1", server._serverSocket.getLocalPort(), 5_000);
    }

    private static void assertCloses(Socket socket) {
        assertTimeoutPreemptively(Duration.ofSeconds(10), () -> {
            try {
                assertEquals(-1, socket.getInputStream().read());
            } catch (IOException ex) {
                // closed without a farewell, which is just as good
            }
        });
    }

    private void waitForEnd() throws InterruptedException {
        for (int i = 0; (i < 100) && ended.isEmpty(); i++) {
            Thread.sleep(50);
        }
        assertEquals(1, ended.size());
    }

    @Test
    void whoDoesNotSignOnIsDisconnected() throws Exception {
        try (Socket socket = connect()) {
            assertCloses(socket);
        }
        waitForEnd();
    }

    @Test
    void aMessageThatNeverEndsIsCutOff() throws Exception {
        long start = System.nanoTime();
        try (Socket socket = connect()) {
            socket.getOutputStream().write("x".repeat(5_000).getBytes());
            assertCloses(socket);
        }
        // long before the end of the time to sign on
        assertTrue(Duration.ofNanos(System.nanoTime() - start).toMillis() < 1_900);
        waitForEnd();
    }

    @Test
    void anOldClientWithoutEncryptionGetsNothing() throws Exception {
        try (Socket socket = new Socket("127.0.0.1", server._serverSocket.getLocalPort())) {
            socket.getOutputStream().write("/signon\tHanse\tsecret\t4\tblue\n".getBytes());
            socket.setSoTimeout(5_000);
            byte[] answer = new byte[0];
            try {
                answer = socket.getInputStream().readAllBytes();
            } catch (IOException ex) {
                // closed at once
            }
            assertFalse(new String(answer).contains("signon"));
        }
        waitForEnd();
        assertFalse(server.userExists("Hanse"));
    }

    @Test
    void linesAreReadLikeBefore() throws IOException {
        LimitedLineReader reader = new LimitedLineReader(new StringReader("a\r\nb\n\nc\rd"), 3);
        assertEquals("a", reader.readLine());
        assertEquals("b", reader.readLine());
        assertEquals("", reader.readLine());
        assertEquals("c", reader.readLine());
        assertEquals("d", reader.readLine());
        assertNull(reader.readLine());

        LimitedLineReader tooLong = new LimitedLineReader(new StringReader("abc\nabcd\n"), 3);
        assertEquals("abc", tooLong.readLine());
        assertThrows(IOException.class, tooLong::readLine);
    }
}
