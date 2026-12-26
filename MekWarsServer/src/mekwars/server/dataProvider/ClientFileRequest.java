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

import java.io.BufferedReader;
import java.io.IOException;
import java.io.OutputStream;
import java.net.URI;
import java.net.URISyntaxException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.function.Supplier;

/**
 * Answers the requests of the updater of the client. It uses HTTP, but on the same port as the data provider, so that
 * operators do not have to open another one. The addresses are those of a folder on a web server, which the updater can
 * use too:
 * <ul>
 * <li>{@code /LatestVersion.ver}: the version of the files</li>
 * <li>{@code /UpdateKey.txt}: the key of the command {@code forceupdate}</li>
 * <li>{@code /<version>/Manifest.txt}: the list of the files</li>
 * <li>{@code /<version>/<path>}: a file</li>
 * </ul>
 * Only files on the list are sent, and only for the current version.
 */
final class ClientFileRequest {
    private static final String METHOD = "GET ";
    private static final int MAXIMUM_HEADERS = 100;

    private final ClientFiles clientFiles;
    private final Supplier<String> updateKey;

    /**
     * @param clientFiles the files to offer
     * @param updateKey   returns the current update key
     */
    ClientFileRequest(ClientFiles clientFiles, Supplier<String> updateKey) {
        this.clientFiles = clientFiles;
        this.updateKey = updateKey;
    }

    /**
     * @param line the first line that a client has sent
     *
     * @return {@code true} if it is a request for a file, not for a command of the data provider
     */
    static boolean isFileRequest(String line) {
        return line.startsWith(METHOD + "/");
    }

    /**
     * Sends the answer to one request. The connection must be closed afterwards.
     *
     * @param requestLine the first line of the request
     * @param in          the rest of the request
     * @param out         where the answer goes
     *
     * @throws IOException if the client has closed the connection, or a file cannot be read
     */
    void answer(String requestLine, BufferedReader in, OutputStream out) throws IOException {
        String header = in.readLine();
        for (int count = 0; (header != null) && !header.isEmpty() && (count < MAXIMUM_HEADERS); count++) {
            header = in.readLine();
        }

        String path = getPath(requestLine);
        ClientFiles.Snapshot snapshot = clientFiles.getSnapshot();
        String folder = snapshot.version() + "/";
        if (path.equals("LatestVersion.ver")) {
            sendText(out, snapshot.version());
        } else if (path.equals("UpdateKey.txt")) {
            sendText(out, updateKey.get());
        } else if (path.equals(folder + "Manifest.txt")) {
            sendText(out, snapshot.manifest());
        } else {
            Path file = path.startsWith(folder) ? snapshot.files().get(path.substring(folder.length())) : null;
            if ((file != null) && Files.isRegularFile(file)) {
                sendHeader(out, "200 OK", Files.size(file));
                Files.copy(file, out);
            } else {
                sendHeader(out, "404 Not Found", 0);
            }
        }
        out.flush();
    }

    private static String getPath(String requestLine) {
        String address = requestLine.substring(METHOD.length()).split(" ", 2)[0];
        try {
            String path = new URI(address).getPath();
            return (path == null) ? "" : path.substring(1);
        } catch (URISyntaxException ex) {
            // is answered like a file that does not exist
            return "";
        }
    }

    private static void sendText(OutputStream out, String text) throws IOException {
        byte[] content = text.getBytes(StandardCharsets.UTF_8);
        sendHeader(out, "200 OK", content.length);
        out.write(content);
    }

    private static void sendHeader(OutputStream out, String status, long length) throws IOException {
        String header = "HTTP/1.1 " + status + "\r\nContent-Type: application/octet-stream\r\nContent-Length: " + length
                              + "\r\nConnection: close\r\n\r\n";
        out.write(header.getBytes(StandardCharsets.US_ASCII));
    }
}
