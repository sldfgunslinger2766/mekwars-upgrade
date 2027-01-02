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

import java.io.BufferedInputStream;
import java.io.ByteArrayInputStream;
import java.io.DataInputStream;
import java.io.IOException;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.Arrays;
import java.util.Locale;
import javax.imageio.ImageIO;

import jakarta.annotation.Nullable;
import megamek.logging.MMLogger;
import mekwars.common.campaign.clientutils.protocol.ServerConnections;

/**
 * Gets the picture of the splash screen that the operator of a server has chosen. The updater brings it as well, but only
 * knows the server after the first login. This asks the data port for the file in the same way as the updater.
 */
public final class SplashPictureRequest {
    private static final MMLogger LOGGER = MMLogger.create(SplashPictureRequest.class);
    /** Where the picture is in the folders of the client and of the files that the server offers. */
    public static final String FILE = "data/images/mekwarssplash.png";
    private static final int TIMEOUT = 10_000;
    private static final int LARGEST_FILE = 20_000_000;
    private static final int LONGEST_LINE = 1_000;

    private SplashPictureRequest() {}

    /**
     * Saves the picture of the server, if it has one that this client does not have yet. Problems are only logged, because
     * the client works without it.
     *
     * @param host   the address of the server
     * @param port   the port for the data
     * @param client the folder of the client
     *
     * @return {@code true} if the client has a new picture
     */
    public static boolean fetch(String host, int port, Path client) {
        try {
            byte[] version = request(host, port, "LatestVersion.ver");
            if (version == null) {
                return false;
            }
            byte[] picture = request(host, port, new String(version, StandardCharsets.UTF_8).strip() + "/" + FILE);
            Path target = client.resolve(FILE);
            if ((picture == null) || (Files.isRegularFile(target) && Arrays.equals(picture, Files.readAllBytes(target)))) {
                return false;
            }
            if (ImageIO.read(new ByteArrayInputStream(picture)) == null) {
                LOGGER.warn("The server sent a splash screen that is not a picture");
                return false;
            }
            save(picture, target);
            return true;
        } catch (IOException | RuntimeException exception) {
            LOGGER.warn(exception, "Could not get the splash screen of the server");
            return false;
        }
    }

    private static void save(byte[] picture, Path target) throws IOException {
        Files.createDirectories(target.getParent());
        Path unfinished = Files.createTempFile(target.getParent(), "splash", ".tmp");
        try {
            Files.write(unfinished, picture);
            Files.move(unfinished, target, StandardCopyOption.REPLACE_EXISTING);
        } finally {
            Files.deleteIfExists(unfinished);
        }
    }

    /** @return the content of the file, or {@code null} if the server does not have it */
    private static @Nullable byte[] request(String host, int port, String path) throws IOException {
        try (Socket socket = ServerConnections.open(host, port)) {
            socket.setSoTimeout(TIMEOUT);
            socket.getOutputStream().write(("GET /" + path + " HTTP/1.1\r\nConnection: close\r\n\r\n")
                  .getBytes(StandardCharsets.US_ASCII));
            socket.getOutputStream().flush();

            DataInputStream in = new DataInputStream(new BufferedInputStream(socket.getInputStream()));
            boolean isFound = readLine(in).contains(" 200 ");
            int length = 0;
            String header = readLine(in);
            while (!header.isEmpty()) {
                String[] parts = header.split(":", 2);
                if (parts[0].toLowerCase(Locale.ROOT).equals("content-length") && (parts.length == 2)) {
                    length = Integer.parseInt(parts[1].strip());
                }
                header = readLine(in);
            }
            if (!isFound) {
                return null;
            }
            if ((length < 0) || (length > LARGEST_FILE)) {
                throw new IOException("The file is too large: " + length);
            }
            byte[] content = new byte[length];
            in.readFully(content);
            return content;
        }
    }

    private static String readLine(DataInputStream in) throws IOException {
        StringBuilder line = new StringBuilder();
        for (int letter = in.readUnsignedByte(); letter != '\n'; letter = in.readUnsignedByte()) {
            if (line.length() > LONGEST_LINE) {
                throw new IOException("The answer of the server is not valid");
            }
            line.append((char) letter);
        }
        return line.toString().strip();
    }
}
