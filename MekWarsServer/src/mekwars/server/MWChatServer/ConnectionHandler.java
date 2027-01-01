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
 * MekWars - Copyright (C) 2005
 *
 * Original author - Torren (torren@users.sourceforge.net)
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

/*
 * Derived from NFCChat, a GPL chat client/server.
 * Original code can be found @ http://nfcchat.sourceforge.net
 * Our thanks to the original authors.
 */
/**
 *
 * @author Torren (Jason Tighe) 11.5.05
 *
 */

package mekwars.server.MWChatServer;

import java.io.IOException;

import megamek.logging.MMLogger;
import mekwars.common.threads.ThreadManager;
import mekwars.server.util.SocketCloser;

/**
 * The keeper of the Socket on the server side. Spawns a thread for reading from the socket.
 * <p>
 * As each line is read from the socket, the server is notified, via the IConnectionListener interface
 * <p>
 * Outgoing messages are passed by ChatServer to the Dispatcher who queues them up and calls flush on the different CHes
 * in turn.
 */
public class ConnectionHandler extends AbstractConnectionHandler {
    private static final MMLogger LOGGER = MMLogger.create(ConnectionHandler.class);

    protected java.net.Socket _socket = null;
    protected java.io.PrintWriter _out = null;
    protected ReaderThread _reader = null;
    protected WriterThread _writer = null;
    protected java.io.InputStream _inputStream = null;
    protected boolean _isShutDown = false;

    // private final ScheduledExecutorService scheduler =
    // Executors.newScheduledThreadPool(1);

    // protected Dispatcher _dispatcher;

    /**
     * Construct a ConnectionHandler for the given socket
     *
     * @param socket the socket
     * @param client the client that will be notified with incoming messages
     *
     * @throws IOException - if there is a problem reading or writing to the socket
     */
    public ConnectionHandler(java.net.Socket socket, MWChatClient client) throws java.io.IOException {

        _client = client;
        _socket = socket;
        SocketCloser.limitClosingTime(socket);
        // _socket.setKeepAlive(true);

        // _socket.setTcpNoDelay(true);
        // _socket.setSoLinger(false, 0);
        // _socket.setReuseAddress(true);

        _out = new java.io.PrintWriter(new java.io.OutputStreamWriter(_socket.getOutputStream(), "UTF8"));
        _inputStream = socket.getInputStream();
    }

    /**
     * Called from MWChatClient. Start reading incoming chat and sending to an associated dispatcher.
     */
    void init() {

        // set a dispatcher
        // d.addHandler(this);
        // _dispatcher = d;

        // start reading incoming data
        try {

            _reader = new ReaderThread(this, _client, _inputStream);
            ThreadManager.getInstance().runInThreadFromPool(_reader);
            _writer = new WriterThread(_socket, _out, _client.getHost());
            ThreadManager.getInstance().runInThreadFromPool(_writer);
            // scheduler.scheduleAtFixedRate(_writer, 0, 20,
            // TimeUnit.MILLISECONDS);
        } catch (OutOfMemoryError OOM) {
            LOGGER.error(OOM.getMessage());
            /*
             * OOM usually mean there are no remaining threads or sockets. This
             * is generally not a problem.
             */

            try {

                // shut down everything we can
                _out.close();
                _out = null;
                _socket.close();
                _socket = null;
                _inputStream.close();
                _inputStream = null;
                _client = null;
                _reader = null;
                _writer = null;
                // garbage collect and try again
                System.gc();
                shutdown(true);
            } catch (Exception e) {
                LOGGER.error(e, "");
            }

        } catch (Exception ex) {
            LOGGER.error(ex, "");
        }

    }// end init()

    /**
     * Lets the client send longer messages after it has signed on.
     *
     * @param maximumLength the characters that a message may have
     */
    void setMaximumLineLength(int maximumLength) {
        _reader.setMaximumLineLength(maximumLength);
    }

    @Override
    public void queueMessage(String message) {
        if (_writer != null) {
            _writer.queueMessage(message);
        }
    }

    /**
     * Bypass the message queue to send something immediately. This is used for pings and to kill clients (bad chars,
     * banned folks, etc).
     */
    @Override
    public void queuePriorityMessage(String message) {
        // the message is one call, which the writer does not mix with those of other threads
        _out.print(message + "\n");
        _out.flush();
    }

    /**
     * Closes the connection. The server is told without holding the lock of this connection: it can wait there for a
     * sign-on that is just closing this connection, and both would wait for each other forever.
     *
     * @param notify to notify the ConnectionListener. Should be true for unexpected shutdowns (like if there is a
     *               socket error), and false otherwise (if client called this method on purpose)
     */
    @Override
    public void shutdown(boolean notify) {

        synchronized (this) {
            if (_isShutDown) {
                return;
            }
            _isShutDown = true;

            _reader.pleaseStop();
            _reader.interrupt();

            _writer.pleaseStop();
            _writer.interrupt();

            // _dispatcher.removeHandler(this);

            SocketCloser.close(_socket);
        }
        _client.connectionClosed();

        super.shutdown(notify);
    }// end shutdown()

}
