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
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import mekwars.server.MWChatServer.auth.IAuthenticator;
import mekwars.server.MWChatServer.auth.PasswdAuthenticator;
import mekwars.server.MWChatServer.auth.SignOnThrottle;
import mekwars.server.MWChatServer.commands.ICommands;
import mekwars.server.MWChatServer.translator.jcrypt;
import mekwars.server.campaign.SHouse;
import mekwars.server.campaign.SPlayer;
import mekwars.server.campaign.TestCampaign;
import mekwars.server.util.ConnectionLimits;
import mekwars.server.util.MWPasswd;
import mekwars.server.util.MWPasswdRecord;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/** Tests passwords, and who may sign on with them. */
class PasswordTest {
    private static final int LEVEL = 100;

    private final MWChatServer server = mock(MWChatServer.class);
    private final SignOnThrottle throttle =
          new SignOnThrottle(new ConnectionLimits(1, 1, 1, 1, 100, 60));
    private TestCampaign campaign;
    private SPlayer hanse;

    @BeforeEach
    void createPlayer() throws Exception {
        campaign = new TestCampaign();
        hanse = campaign.mockPlayer("Hanse", mock(SHouse.class));
        doAnswer(call -> when(hanse.getPassword()).thenReturn(call.getArgument(0))).when(hanse).setPassword(any());
        MWPasswd.writeRecord("Hanse", LEVEL, "secret");
    }

    @AfterEach
    void restoreCampaign() {
        campaign.close();
    }

    @Test
    void passwordIsNotStoredAsText() {
        MWPasswdRecord record = MWPasswd.getRecord("Hanse");

        assertNotEquals("secret", record.getPasswd());
        assertFalse(record.getPasswd().contains("secret"));
        assertEquals(LEVEL, record.getAccess());
    }

    @Test
    void onlyTheRightPasswordOpensTheAccount() throws Exception {
        assertEquals(LEVEL, MWPasswd.getRecord("HANSE", "secret").getAccess());

        Exception denied = assertThrows(Exception.class, () -> MWPasswd.getRecord("Hanse", "Secret"));
        assertEquals(ICommands.ACCESS_DENIED, denied.getMessage());
        assertThrows(Exception.class, () -> MWPasswd.getRecord("Hanse", ""));
        assertThrows(Exception.class, () -> MWPasswd.getRecord("Hanse", null));
        assertNull(MWPasswd.getRecord("Theodore", "secret"));
    }

    @Test
    void passwordInTheOldFormatIsConverted() throws Exception {
        MWPasswdRecord record = MWPasswd.getRecord("Hanse");
        String old = jcrypt.crypt("ab", "secret");
        record.setPasswd(old);

        assertThrows(Exception.class, () -> MWPasswd.getRecord("Hanse", "wrong"));
        assertEquals(old, record.getPasswd());
        assertEquals(LEVEL, MWPasswd.getRecord("Hanse", "secret").getAccess());
        assertNotEquals(old, record.getPasswd());
        assertEquals(LEVEL, MWPasswd.getRecord("Hanse", "secret").getAccess());
    }

    @Test
    void damagedPasswordOpensNothing() {
        MWPasswdRecord record = MWPasswd.getRecord("Hanse");
        PasswdAuthenticator open = new PasswdAuthenticator(server, true, false, throttle);

        for (String damaged : new String[] { null, "", "x", "$pbkdf2-sha256$", "$pbkdf2-sha256$120000$?$?" }) {
            record.setPasswd(damaged);
            assertThrows(Exception.class, () -> open.authenticate(client("Hanse"), "secret"), damaged);
        }
    }

    @Test
    void passwordCanBeRemoved() throws Exception {
        MWPasswd.removeRecord("Hanse");

        assertNull(MWPasswd.getRecord("Hanse"));
        assertNull(MWPasswd.getRecord("Hanse", "anything"));
    }

    @Test
    void playerGetsTheLevelOfTheAccount() throws Exception {
        PasswdAuthenticator authenticator = new PasswdAuthenticator(server, false, false, throttle);

        assertEquals(LEVEL, authenticator.authenticate(client("Hanse"), "secret").getAccess());
        assertThrows(Exception.class, () -> authenticator.authenticate(client("Hanse"), "wrong"));
    }

    @Test
    void strangersAreGuestsIfTheServerAllowsIt() throws Exception {
        PasswdAuthenticator open = new PasswdAuthenticator(server, true, false, throttle);
        PasswdAuthenticator closed = new PasswdAuthenticator(server, false, false, throttle);

        assertEquals(IAuthenticator.GUEST, open.authenticate(client("Theodore"), "").getAccess());
        assertThrows(Exception.class, () -> closed.authenticate(client("Theodore"), ""));
        assertThrows(Exception.class, () -> open.authenticate(client("Hanse"), "wrong"),
              "nobody gets into an account as a guest");
    }

    private static MWChatClient client(String name) {
        MWChatClient client = mock(MWChatClient.class);
        when(client.getUserId()).thenReturn(name);
        return client;
    }
}
