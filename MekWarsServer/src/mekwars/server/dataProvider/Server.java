/*
 * Copyright (C) 2004 MekWars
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

import java.io.IOException;
import java.net.InetAddress;
import java.net.ServerSocket;
import java.net.Socket;
import java.nio.file.Path;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.ScheduledFuture;
import java.util.concurrent.TimeUnit;

import megamek.logging.MMLogger;
import mekwars.common.CampaignData;
import mekwars.connection.ServerCertificate;
import mekwars.server.MWServ;
import mekwars.server.util.ConnectionCounter;
import mekwars.server.util.ConnectionLimits;
import mekwars.server.util.SocketCloser;

/**
 * Starts a server which provides diffs to data files for the clients.
 *
 * @author Imi (immanuel.scholz@gmx.de)
 */
public class Server extends Thread {
    private final static MMLogger LOGGER = MMLogger.create(Server.class);

    private static final int READ_TIMEOUT = 30_000;
    /** Clients connect again by themselves, so only a very slow download can notice this */
    private static final int LONGEST_CONNECTION_MINUTES = 60;

    /** The files that the updater of the clients compares with. */
    static final ClientFiles CLIENT_FILES = new ClientFiles(Path.of("client-files"), MWServ.SERVER_VERSION);

    private final CampaignData data;
    private final int dataPort;
    private final String IpAddress;
    private final ServerCertificate certificate;
    private final ConnectionLimits limits;
    private final ConnectionCounter connections;
    private final ExecutorService connectionExecutor = Executors.newCachedThreadPool(
          Thread.ofPlatform().name("Data provider ", 1).factory());
    /** Closes the connections of clients that ask for nothing or never end. */
    private final ScheduledExecutorService timer = Executors.newSingleThreadScheduledExecutor(
          Thread.ofPlatform().daemon().name("Data provider timer").factory());

    /**
     * @param data        the campaign
     * @param dataPort    the port, which only accepts encrypted connections
     * @param IpAddress   the address to listen on, or "-1" for all
     * @param certificate the certificate of the server
     * @param limits      what clients may demand
     */
    public Server(CampaignData data, int dataPort, String IpAddress, ServerCertificate certificate,
          ConnectionLimits limits) {
        super("Server");
        this.certificate = certificate;
        this.limits = limits;
        connections = new ConnectionCounter(limits);
        this.data = data;
        this.dataPort = dataPort;
        this.IpAddress = IpAddress;
    }

    /**
     * Starts the server. It blocks forever, so make sure to run this in an extra thread.
     *
     */
    @Override
    public void run() {
        LOGGER.info("DataProvider: startup...");
        logClientFiles();

        //open and bind a socket and wait for incoming calls
        //If bindip is "-1", we want to bind to all available interfaces.
        ServerSocket server;

        try {
            server = openPort();
        } catch (IOException e) {
            LOGGER.error(e, "Shutting down during initial server creation because: {}", e.getLocalizedMessage());
            return;
        }

        LOGGER.info(String.format("DataProvider: server created at port %s. Address %s. Waiting for calls...", dataPort, IpAddress));

        //listen for new data requests until an error occurs, or forever.
        while (true) {
            try {
                Socket client = server.accept();
                accept(client);
            } catch (OutOfMemoryError OOM) {
                LOGGER.error(OOM, "Out of Memory while opening data provider socket:");

                /*
                 * Ok, so too many socket connections, let's try a reset
                 * --Torren.
                 */
                try {
                    server.close();
                    server = null;
                    System.gc();
                    server = openPort();
                } catch (Exception ex) {
                    LOGGER.error(ex, "Shutting down on OOM Server connections because: {}", ex.getLocalizedMessage());
                    return;
                }
            } catch (IOException e) {
                LOGGER.error(e, "DataProvider IO Exception:");
            } catch (Exception ex) {
                LOGGER.error(ex, "Unknown Exception: {}", ex.getLocalizedMessage());
            }
        }

    }//end run()

    private ServerSocket openPort() throws IOException {
        return certificate.createServerSocket(dataPort, IpAddress.equals("-1") ? null : InetAddress.getByName(IpAddress));
    }

    private void accept(Socket client) throws IOException {
        InetAddress address = client.getInetAddress();
        if (!connections.tryAdd(address)) {
            LOGGER.debug("Too many connections, refused one from {}", address.getHostAddress());
            SocketCloser.close(client);
            return;
        }
        try {
            client.setSoTimeout(READ_TIMEOUT);
            SocketCloser.limitClosingTime(client);
            CommandTaskThread task = new CommandTaskThread(client, data);
            ScheduledFuture<?> firstRequest = timer.schedule(() -> {
                if (!task.hasRequest()) {
                    SocketCloser.close(client);
                }
            }, limits.signOnSeconds(), TimeUnit.SECONDS);
            ScheduledFuture<?> end = timer.schedule(() -> SocketCloser.close(client), LONGEST_CONNECTION_MINUTES,
                  TimeUnit.MINUTES);
            connectionExecutor.execute(() -> {
                try {
                    task.run();
                } finally {
                    firstRequest.cancel(false);
                    end.cancel(false);
                    SocketCloser.close(client);
                    connections.remove(address);
                }
            });
        } catch (IOException | RuntimeException ex) {
            connections.remove(address);
            SocketCloser.close(client);
            throw ex;
        }
    }

    /** Reads the client files once before the first client asks, and shows the operator their version. */
    private static void logClientFiles() {
        try {
            ClientFiles.Snapshot snapshot = CLIENT_FILES.getSnapshot();
            LOGGER.info("Client files: version {}, {} files", snapshot.version(), snapshot.files().size());
        } catch (IOException ex) {
            LOGGER.error(ex, "Unable to read the folder client-files. Clients cannot update until this is corrected.");
        }
    }

}//end Server.java
