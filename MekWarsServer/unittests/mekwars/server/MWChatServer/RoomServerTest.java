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

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.Map;

import mekwars.server.MWChatServer.auth.IAuthenticator;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.MockedStatic;

/** Tests the rooms of the chat, its lists of users, and its texts. */
class RoomServerTest {
    private final MWChatServer server = mock(MWChatServer.class);
    private final MWChatClient hanse = client("Hanse");
    private final MWChatClient theodore = client("Theodore");
    private RoomServer room;

    private static final Map<String, String> TEXTS = Map.of("op.add", "{0} makes {1} an operator",
          "op.denied", "denied",
          "op.remove.confirm", "no operator in {0}");

    private MockedStatic<Translator> translator;

    /** The real texts can be set only once for all tests that run in the same process. */
    @BeforeEach
    void setTexts() {
        translator = mockStatic(Translator.class, call -> {
            Object[] arguments = call.getRawArguments();
            String text = TEXTS.get((String) arguments[0]);
            for (int i = 1; i < arguments.length; i++) {
                text = text.replace("{" + (i - 1) + "}", (String) arguments[i]);
            }
            return text;
        });
    }

    @AfterEach
    void restoreTexts() {
        translator.close();
    }

    @BeforeEach
    void createRoom() {
        when(server.getRoomAccessLevel(any(), any())).thenReturn(IAuthenticator.REGISTERED);
        room = new RoomServer("Main", server);
    }

    @Test
    void everybodyInTheRoomHearsWhatIsSaid() throws Exception {
        room.join(hanse, null);
        room.join(theodore, null);

        room.say(hanse, "Hello");

        verify(hanse).ackJoinRoom("Main");
        verify(hanse).userJoinedRoom("Theodore", "Main");
        verify(hanse).messageFromUser("Hanse", "Main", "Hello");
        verify(theodore).messageFromUser("Hanse", "Main", "Hello");
        assertSame(hanse, room.getOldestClient());
    }

    @Test
    void thoseWhoLeftHearNothing() throws Exception {
        room.join(hanse, null);
        room.join(theodore, null);

        room.part(hanse, true);
        room.say("Theodore", "Anybody here?");

        verify(theodore).userPartedRoom("Hanse", "Main", true);
        verify(hanse, never()).messageFromUser(anyString(), anyString(), anyString());
        assertFalse(room.isEmpty());
        room.part(theodore, false);
        assertTrue(room.isEmpty());
        assertNull(room.getOldestClient());
    }

    @Test
    void roomCanHaveAPassword() throws Exception {
        RoomServer secret = new RoomServer("Secret", "word", server);

        assertThrows(Exception.class, () -> secret.join(hanse, null));
        assertThrows(Exception.class, () -> secret.join(hanse, "wrong"));
        assertTrue(secret.isEmpty());
        secret.join(hanse, "word");
        assertFalse(secret.isEmpty());
    }

    @Test
    void withoutAccessNobodyJoins() {
        when(server.getRoomAccessLevel(any(), any())).thenReturn(IAuthenticator.NONE);

        assertThrows(Exception.class, () -> room.join(hanse, null));
    }

    @Test
    void onlyOperatorsAppointOthers() throws Exception {
        when(server.getRoomAccessLevel(hanse, room)).thenReturn(IAuthenticator.MODERATOR);
        room.join(hanse, null);
        room.join(theodore, null);
        verify(hanse).generalRoomMessage("Main", "Server makes Hanse an operator");

        room.op(theodore, theodore);
        verify(theodore).generalError("denied");

        room.op(hanse, theodore);
        verify(theodore).generalRoomMessage("Main", "Hanse makes Theodore an operator");

        room.deop(hanse, theodore);
        verify(theodore).generalMessage("no operator in Main");
    }

    @Test
    void usersStayOnATimedListForAWhile() {
        TimedUserList users = new TimedUserList(60);
        users.add("Hanse");
        assertTrue(users.contains("hanse"));
        assertFalse(users.contains("Theodore"));

        TimedUserList expired = new TimedUserList(-1);
        expired.add("Hanse");
        assertFalse(expired.contains("Hanse"));
    }

    private static MWChatClient client(String name) {
        MWChatClient client = mock(MWChatClient.class);
        when(client.getUserId()).thenReturn(name);
        when(client.getKey()).thenReturn(name.toLowerCase());
        return client;
    }
}
