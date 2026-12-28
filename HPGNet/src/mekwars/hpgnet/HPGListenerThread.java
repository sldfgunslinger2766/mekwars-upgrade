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

/*
 * MekWars - Copyright (C) 2018
 *
 * Original author - Bob Eldred (spork@mekwars.org)
 *
 * This program is free software; you can redistribute it and/or modify it
 * under the terms of the GNU General Public License as published by the Free
 * Software Foundation; either version 2 of the License, or (at your option)
 * any later version.
 *
 * This program is distributed in the hope that it will be useful, but
 * WITHOUT ANY WARRANTY; without even the implied warranty of MERCHANTABILITY
 * or FITNESS FOR A PARTICULAR PURPOSE. See the GNU General Public License
 * for more details.
 */

package mekwars.hpgnet;

import java.io.IOException;
import java.net.InetAddress;
import java.net.ServerSocket;
import java.net.Socket;

import megamek.logging.MMLogger;

/**
 * HPGListenerThread listens for connections from MekWars servers, makes the connections and hands them off to
 * HPGProcessingThreads to deal with
 *
 * @author Spork
 * @author Torren
 * @author urgru
 *
 */
public class HPGListenerThread extends Thread {
    private static final MMLogger LOGGER = MMLogger.create(HPGListenerThread.class);
    //VARIABLES
    HPGNet hpgnet;

    //CONSTRUCTOR
    public HPGListenerThread(HPGNet t) {
        hpgnet = t;
    }

    @Override
    public synchronized void run() {

        hpgnet.addToLog("listener thread running!");

        /*
         * Attempt to open a socket, then wait for
         * incoming calls. Sys-exit if the server
         * socket cannot be initialized.
         *
         * As calls come in, spin them into separate
         * processing threads which handle communications
         * over discrete sockets.
         */
        ServerSocket server = null;
        int listenPort = hpgnet.getPort();

        try {
            hpgnet.addToLog("attempt to open a server socket on port " + listenPort);
            server = new ServerSocket(listenPort, 0, InetAddress.getLocalHost());
            while (true) {//always listen for calls
                Socket sock = server.accept();
                hpgnet.addToLog("lthread: connection accepted from " + sock.getInetAddress() + ", being processing.");
                new HPGProcessingThread(sock, hpgnet).start();
            }
        } catch (IOException e) {
            hpgnet.addToLog("Server socket creation failed. Exiting.");
            System.exit(0);
        } finally {
            try {
                server.close();
            } catch (IOException e) {
                LOGGER.error(e, "");
            }
        }

    }//end run()
}
