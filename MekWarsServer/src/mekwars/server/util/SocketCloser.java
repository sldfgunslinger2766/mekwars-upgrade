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
package mekwars.server.util;

import java.io.IOException;
import java.net.Socket;
import java.net.SocketException;
import javax.net.ssl.SSLSocket;

import megamek.logging.MMLogger;

/**
 * Closes connections without waiting for the other side.
 */
public final class SocketCloser {
    private static final MMLogger LOGGER = MMLogger.create(SocketCloser.class);
    private static final int LINGER_SECONDS = 5;

    private SocketCloser() {
    }

    /**
     * Closes a connection. The end of an encrypted one is a message, too. If the client no longer reads, Java waits
     * before it closes such a connection, so this must not happen in a thread that others wait for.
     *
     * @param socket the connection
     */
    public static void close(Socket socket) {
        if (socket instanceof SSLSocket) {
            Thread.ofPlatform().daemon().name("Close connection").start(() -> closeNow(socket));
        } else {
            closeNow(socket);
        }
    }

    private static void closeNow(Socket socket) {
        try {
            socket.close();
        } catch (IOException ex) {
            LOGGER.debug("A connection did not end normally: {}", ex.toString());
        }
    }

    /**
     * Limits the time that the end of a connection can take. Without this, Java waits forever for a client that does not
     * take its last data.
     *
     * @param socket a new connection
     */
    public static void limitClosingTime(Socket socket) throws SocketException {
        socket.setSoLinger(true, LINGER_SECONDS);
    }
}
