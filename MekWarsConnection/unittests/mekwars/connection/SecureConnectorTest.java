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
package mekwars.connection;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.io.InputStream;
import java.net.InetAddress;
import java.net.ServerSocket;
import java.net.Socket;
import java.nio.file.Files;
import java.nio.file.Path;
import java.security.KeyStore;
import java.util.ArrayList;
import java.util.List;
import java.util.Properties;
import java.util.concurrent.CopyOnWriteArrayList;
import javax.net.ssl.SSLSocket;
import javax.net.ssl.SSLSocketFactory;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/** Tests whom clients trust, with real connections. */
class SecureConnectorTest {
    private static final String PASSWORD = "password";
    private static final int TIMEOUT = 5_000;

    @TempDir
    private static Path certificates;
    private static ServerCertificate certificate;

    @TempDir
    private Path folder;
    private KnownServers knownServers;
    private ServerSocket server;
    private final List<String> received = new CopyOnWriteArrayList<>();

    @BeforeAll
    static void createCertificates() throws IOException {
        ServerCertificate.create(certificates.resolve("server.p12"), PASSWORD,
              List.of("-ext", "san=dns:localhost"));
        certificate = ServerCertificate.load(certificates.resolve("server.p12"), PASSWORD);
    }

    @BeforeEach
    void startServer() throws IOException {
        knownServers = new KnownServers(folder.resolve("data/known-servers.txt"));
        server = certificate.createServerSocket(0, InetAddress.getLoopbackAddress());
        Thread.ofPlatform().daemon().start(() -> {
            while (!server.isClosed()) {
                try (Socket socket = server.accept()) {
                    byte[] bytes = socket.getInputStream().readAllBytes();
                    if (bytes.length > 0) {
                        received.add(new String(bytes));
                    }
                } catch (IOException ex) {
                    // the client does not trust this server
                }
            }
        });
    }

    @AfterEach
    void stopServer() throws IOException {
        server.close();
    }

    private Socket connect(TrustQuestion question) throws IOException {
        return new SecureConnector(knownServers, question).connect("localhost", server.getLocalPort(), TIMEOUT);
    }

    @Test
    void anUnknownServerIsConfirmedOnce() throws IOException {
        List<UntrustedServerException> questions = new ArrayList<>();
        try (SSLSocket socket = (SSLSocket) connect(questions::add)) {
            assertEquals("TLSv1.3", socket.getSession().getProtocol());
        }
        assertEquals(1, questions.size());
        assertFalse(questions.getFirst().isChanged());
        assertEquals(certificate.getFingerprint(), questions.getFirst().getFingerprint());

        connect(questions::add).close();
        assertEquals(1, questions.size());
    }

    @Test
    void aRefusedServerGetsNothing() {
        assertThrows(UntrustedServerException.class, () -> connect(question -> false));

        assertTrue(received.isEmpty());
        assertFalse(Files.exists(folder.resolve("data/known-servers.txt")));
    }

    @Test
    void aChangedCertificateIsNoticed() throws IOException {
        knownServers.add("LOCALHOST", "00".repeat(32));

        UntrustedServerException refusal =
              assertThrows(UntrustedServerException.class, () -> connect(question -> false));

        assertTrue(refusal.isChanged());
    }

    /** Somebody who pretends to be a known server must not count as a new one on the other port. */
    @Test
    void bothPortsHaveTheSameCertificate() throws IOException {
        connect(question -> true).close();
        ServerCertificate.create(folder.resolve("other.p12"), PASSWORD);
        ServerCertificate other = ServerCertificate.load(folder.resolve("other.p12"), PASSWORD);
        try (ServerSocket otherPort = other.createServerSocket(0, InetAddress.getLoopbackAddress())) {
            Thread.ofPlatform().daemon().start(() -> {
                try (Socket socket = otherPort.accept()) {
                    socket.getInputStream().read();
                } catch (IOException ex) {
                    // the client does not trust this server
                }
            });
            SecureConnector connector = new SecureConnector(knownServers, question -> false);

            UntrustedServerException refusal = assertThrows(UntrustedServerException.class,
                  () -> connector.connect("localhost", otherPort.getLocalPort(), TIMEOUT));

            assertTrue(refusal.isChanged());
            assertEquals(refusal.getFingerprint(), refusal.getFingerprintLines().replace("\n", ":"));
        }
    }

    @Test
    void theCertificateOfAnotherServerIsNotEnough() throws IOException {
        knownServers.add("localhost.example.com", certificate.getFingerprint());

        assertThrows(UntrustedServerException.class, () -> connect(question -> false));
    }

    @Test
    void aFixedCertificateIsTheOnlyOne() throws IOException {
        int port = server.getLocalPort();
        new SecureConnector(KnownServers.only(certificate.getFingerprint()), question -> false)
              .connect("localhost", port, TIMEOUT).close();

        SecureConnector other = new SecureConnector(KnownServers.only("00".repeat(32)), question -> true);
        assertThrows(IOException.class, () -> other.connect("localhost", port, TIMEOUT));
    }

    /** The update of the client uses HTTPS and must reach the server that the player has confirmed. */
    @Test
    void aTrustedServerIsRecognizedByItsCertificate() throws IOException {
        TrustedServer trusted = new SecureConnector(knownServers, question -> true)
                                      .confirm("localhost", server.getLocalPort(), TIMEOUT);
        TrustedServer other = new TrustedServer("00".repeat(32), null);

        try (SSLSocket socket = (SSLSocket) connect(question -> false);
              SSLSocket notConnected = (SSLSocket) SSLSocketFactory.getDefault().createSocket()) {
            assertTrue(trusted.hasCertificate(socket.getSession()));
            assertFalse(other.hasCertificate(socket.getSession()));
            assertFalse(trusted.hasCertificate(notConnected.getSession()));
        }
    }

    @Test
    void authoritiesOnlyCountForTheAddressInTheCertificate() throws Exception {
        KeyStore authorities = KeyStore.getInstance("PKCS12");
        authorities.load(null, null);
        try (InputStream in = Files.newInputStream(certificates.resolve("server.p12"))) {
            KeyStore store = KeyStore.getInstance("PKCS12");
            store.load(in, PASSWORD.toCharArray());
            authorities.setCertificateEntry("authority", store.getCertificate("mekwars"));
        }
        SecureConnector connector = new SecureConnector(knownServers, question -> false, authorities);

        connector.connect("localhost", server.getLocalPort(), TIMEOUT).close();
        assertThrows(UntrustedServerException.class,
              () -> connector.connect("127.0.0.1", server.getLocalPort(), TIMEOUT));
    }

    @Test
    void aServerWithoutEncryptionIsRefused() throws IOException {
        try (ServerSocket plain = new ServerSocket(0, 0, InetAddress.getLoopbackAddress())) {
            Thread.ofPlatform().daemon().start(() -> {
                try (Socket socket = plain.accept()) {
                    socket.getOutputStream().write("/ping\n".getBytes());
                } catch (IOException ex) {
                    // the client has hung up
                }
            });
            SecureConnector connector = new SecureConnector(knownServers, question -> true);

            assertThrows(IOException.class, () -> connector.connect("localhost", plain.getLocalPort(), TIMEOUT));
        }
    }

    @Test
    void aDamagedListDoesNotCountAsUnknown() throws IOException {
        Files.createDirectories(folder.resolve("data"));
        Files.writeString(folder.resolve("data/known-servers.txt"), "localhost=12\n");

        IOException failure = assertThrows(IOException.class, () -> connect(question -> true));

        assertFalse(failure instanceof UntrustedServerException);
    }

    @Test
    void theOperatorCanGiveTheCertificateInAdvance() throws IOException {
        Properties settings = new Properties();
        assertFalse(knownServers.importFrom(settings));
        settings.setProperty("SERVER_IP", "localhost");
        settings.setProperty("SERVERCERTIFICATE", certificate.getFingerprint().toLowerCase());

        assertTrue(knownServers.importFrom(settings));

        connect(question -> false).close();
    }

    @Test
    void anExistingCertificateIsNotReplaced() {
        Path file = certificates.resolve("server.p12");

        assertThrows(IOException.class, () -> ServerCertificate.create(file, PASSWORD));
        assertThrows(IOException.class, () -> ServerCertificate.load(file, "wrong password"));
    }
}
