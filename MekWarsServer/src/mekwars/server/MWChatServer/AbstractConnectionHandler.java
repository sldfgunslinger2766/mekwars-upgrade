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

/**
 * The keeper of the Socket on the server side.  Spawns a thread for reading from the socket.
 * <p>
 * As each line is read from the socket, the server is notified, via the IConnectionListener interface
 * <p>
 * Outgoing messages are passed to the Dispatcher who queues them up
 */
public abstract class AbstractConnectionHandler {

    //alas, we'll have to synchronize manually b/c of how flushDeflated() works
    //protected LinkedList<String> _messages = new LinkedList<String>();
    protected MWChatClient _client;
    protected long _lastReceived = System.currentTimeMillis(); // corresponds to timeInMillis

    public void setListener(MWChatClient listener) {
        _client = listener;
    }

    /**
     * Queue a message headed outbound
     */
    public abstract void queueMessage(String message);

    // for PING and anything else that shouldn't be batched by deflate
    public abstract void queuePriorityMessage(String message);

    public void setLastReceived(long ms) {
        _lastReceived = ms;
    }

    public void shutdown(boolean notify) {

        if (notify) {
            _client.socketClosed();
            //_client.getServer().signOff(_client);
        }
    }

    public java.net.InetAddress getInetAddress() {
        throw new UnsupportedOperationException();
    }

}
