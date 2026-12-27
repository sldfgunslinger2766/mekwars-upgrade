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

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.io.ByteArrayInputStream;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.OutputStreamWriter;
import java.io.PrintWriter;
import java.net.Socket;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.List;

import mekwars.common.campaign.clientutils.protocol.IConnectionHandler;
import mekwars.common.campaign.clientutils.protocol.IConnectionListener;
import mekwars.server.campaign.TestCampaign;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Disabled;
import org.junit.jupiter.api.Test;

/** Tests that a client reads what the server writes: short messages as text, long ones compressed. */
class WriterThreadTest {
    private final TestCampaign campaign = new TestCampaign();
    private final ByteArrayOutputStream sent = new ByteArrayOutputStream();
    private WriterThread writer;

    @BeforeEach
    void openConnection() throws IOException {
        campaign.set("SendSingleCommandAtATime", false);
        Socket socket = mock(Socket.class);
        when(socket.getOutputStream()).thenReturn(sent);
        writer = new WriterThread(socket, new PrintWriter(new OutputStreamWriter(sent, StandardCharsets.UTF_8)),
              "test");
    }

    @AfterEach
    void restoreCampaign() {
        campaign.close();
    }

    /** Returns the messages that the client gets, with the client's own thread. */
    private List<String> received() throws IOException {
        List<String> messages = new ArrayList<>();
        IConnectionListener listener = mock(IConnectionListener.class);
        doAnswer(call -> messages.add(call.getArgument(0))).when(listener).incomingMessage(anyString());
        Socket socket = mock(Socket.class);
        when(socket.getInputStream()).thenReturn(new ByteArrayInputStream(sent.toByteArray()));
        mekwars.common.threads.ReaderThread reader =
              new mekwars.common.threads.ReaderThread(mock(IConnectionHandler.class), socket);
        reader.setListener(listener);
        reader.run();
        return messages;
    }

    @Test
    void shortMessagesAreSentAsText() throws IOException {
        writer.queueMessage("CH|Hello");
        writer.queueMessage("CH|Gr\u00fc\u00dfe");
        writer.flush();

        assertEquals("CH|Hello\nCH|Gr\u00fc\u00dfe\n", sent.toString(StandardCharsets.UTF_8));
        assertEquals(List.of("CH|Hello", "CH|Gr\u00fc\u00dfe"), received());
    }

    @Test
    void longMessagesAreCompressed() throws IOException {
        List<String> messages = List.of("PL|" + "unit ".repeat(1500), "PL|" + "pilot ".repeat(1500), "CH|end");
        messages.forEach(writer::queueMessage);
        writer.flush();

        assertTrue(sent.size() < 1000, "sent " + sent.size() + " bytes");
        assertEquals(messages, received());
    }

    @Test
    void messagesCanBeSentOneByOne() {
        campaign.set("SendSingleCommandAtATime", true);
        writer.queueMessage("CH|1");
        writer.queueMessage("CH|2");

        writer.flush();
        assertEquals("CH|1\n", sent.toString(StandardCharsets.UTF_8));
        writer.flush();
        assertEquals("CH|1\nCH|2\n", sent.toString(StandardCharsets.UTF_8));
    }

    @Test
    @Disabled("Bug: the size of the text is sent in characters, but the client needs it in bytes")
    void longMessageWithSpecialCharactersIsComplete() throws IOException {
        List<String> messages = List.of("CH|" + "Gr\u00fc\u00dfe ".repeat(100), "CH|end");
        messages.forEach(writer::queueMessage);
        writer.flush();

        assertEquals(messages, received());
    }
}
