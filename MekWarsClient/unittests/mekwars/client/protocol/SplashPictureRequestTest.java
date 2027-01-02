/*
 * Copyright (C) 2027 The MegaMek Team. All Rights Reserved.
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

import static org.junit.jupiter.api.Assertions.assertArrayEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.awt.image.BufferedImage;
import java.io.BufferedReader;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStreamReader;
import java.io.OutputStream;
import java.net.InetAddress;
import java.net.ServerSocket;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import javax.imageio.ImageIO;

import mekwars.common.campaign.clientutils.protocol.ServerConnections;
import mekwars.connection.ServerCertificate;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/** Tests that the client gets the splash screen of a server, with a small local server. */
class SplashPictureRequestTest {
    private static final String PICTURE_PATH = "/1.0-ab/" + SplashPictureRequest.FILE;

    @TempDir
    private Path folder;
    private final Map<String, byte[]> files = new ConcurrentHashMap<>();
    private ServerSocket server;

    @BeforeEach
    void startServer() throws IOException {
        Path file = folder.resolve("server.p12");
        ServerCertificate.create(file, "password");
        ServerCertificate certificate = ServerCertificate.load(file, "password");
        ServerConnections.trustOnly(certificate.getFingerprint());
        server = certificate.createServerSocket(0, InetAddress.getByName("127.0.0.1"));
        files.put("/LatestVersion.ver", "1.0-ab".getBytes(StandardCharsets.UTF_8));
        Thread thread = new Thread(this::serve);
        thread.setDaemon(true);
        thread.start();
    }

    @AfterEach
    void stopServer() throws IOException {
        server.close();
    }

    private void serve() {
        while (!server.isClosed()) {
            try (Socket socket = server.accept()) {
                BufferedReader in = new BufferedReader(
                      new InputStreamReader(socket.getInputStream(), StandardCharsets.UTF_8));
                byte[] content = files.get(in.readLine().split(" ")[1]);
                while (!in.readLine().isEmpty()) {
                    // the other headers do not matter
                }
                int length = (content == null) ? 0 : content.length;
                OutputStream out = socket.getOutputStream();
                out.write(("HTTP/1.1 " + ((content == null) ? "404 Not Found" : "200 OK") + "\r\nContent-Length: " + length
                                 + "\r\n\r\n").getBytes(StandardCharsets.US_ASCII));
                if (content != null) {
                    out.write(content);
                }
                out.flush();
            } catch (IOException exception) {
                // the test is over
            }
        }
    }

    private boolean fetch() {
        return SplashPictureRequest.fetch("127.0.0.1", server.getLocalPort(), folder);
    }

    @Test
    void pictureOfTheServerIsSavedOnce() throws IOException {
        ByteArrayOutputStream picture = new ByteArrayOutputStream();
        ImageIO.write(new BufferedImage(20, 10, BufferedImage.TYPE_INT_RGB), "png", picture);
        files.put(PICTURE_PATH, picture.toByteArray());

        assertTrue(fetch());
        assertArrayEquals(picture.toByteArray(), Files.readAllBytes(folder.resolve(SplashPictureRequest.FILE)));
        assertFalse(fetch(), "The client has this picture already");
    }

    @Test
    void serverWithoutPictureChangesNothing() {
        assertFalse(fetch());
        assertFalse(Files.exists(folder.resolve(SplashPictureRequest.FILE)));
    }

    @Test
    void otherFilesAreNotSaved() {
        files.put(PICTURE_PATH, "no picture".getBytes(StandardCharsets.UTF_8));
        assertFalse(fetch());
        assertFalse(Files.exists(folder.resolve(SplashPictureRequest.FILE)));
    }

    @Test
    void missingServerIsNoProblem() throws IOException {
        server.close();
        assertFalse(fetch());
    }
}
