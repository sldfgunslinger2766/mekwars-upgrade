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

import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.net.Socket;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

import org.junit.jupiter.api.Test;

/** Tests the end of a connection. No real connection is made. */
class ConnectionHandlerTest {
    /** A sign-on closes the old connection of the player while that connection tells the server that it has ended. */
    @Test
    void endingConnectionDoesNotBlockTheOneThatReplacesIt() throws Exception {
        Socket socket = mock(Socket.class);
        when(socket.getOutputStream()).thenReturn(new ByteArrayOutputStream());
        when(socket.getInputStream()).thenReturn(new ByteArrayInputStream(new byte[0]));
        MWChatClient client = mock(MWChatClient.class);
        ConnectionHandler handler = new ConnectionHandler(socket, client);
        handler._reader = new ReaderThread(handler, client, socket.getInputStream());
        handler._writer = new WriterThread(socket, handler._out, "localhost");
        ExecutorService signOn = Executors.newSingleThreadExecutor();
        try {
            doAnswer(call -> signOn.submit(() -> handler.shutdown(false)).get(5, TimeUnit.SECONDS))
                  .when(client).socketClosed();

            handler.shutdown(true);

            verify(client).socketClosed();
            verify(socket).close();
        } finally {
            signOn.shutdownNow();
        }
    }
}
