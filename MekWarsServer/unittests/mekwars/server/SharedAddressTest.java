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

package mekwars.server;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.CALLS_REAL_METHODS;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.lang.reflect.Field;
import java.net.InetAddress;
import java.util.Hashtable;
import java.util.List;

import mekwars.server.MWChatServer.MWChatClient;
import mekwars.server.campaign.SHouse;
import mekwars.server.campaign.SPlayer;
import mekwars.server.campaign.TestCampaign;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/** Tests which players cause a warning to the staff when they sign on from the same IP address. */
class SharedAddressTest {
    private final TestCampaign campaign = new TestCampaign();
    private final MWServ server = mock(MWServ.class, CALLS_REAL_METHODS);
    private final SHouse davion = mock(SHouse.class);

    @BeforeEach
    void createServer() throws Exception {
        // the constructor would start a real server
        for (String name : List.of("users", "ips", "bannedIPs", "bannedAccounts", "ISPLog", "ipHelp", "IPLog",
              "games")) {
            setField(name, new Hashtable<>());
        }
        ServerWrapper connections = mock(ServerWrapper.class);
        MWChatClient client = mock(MWChatClient.class);
        when(client.getClientVersion()).thenReturn("test");
        when(connections.getClient(anyString())).thenReturn(client);
        when(connections.getIP(anyString())).thenReturn(InetAddress.getByName("192.0.2.1"));
        setField("myCommunicator", connections);
        setField("campaign", campaign.main());
        doReturn("false").when(server).getConfigParam(anyString());
        when(davion.getAbbreviation()).thenReturn("FS");
    }

    @AfterEach
    void closeCampaign() {
        campaign.close();
    }

    private void setField(String name, Object value) throws ReflectiveOperationException {
        Field field = MWServ.class.getDeclaredField(name);
        field.setAccessible(true);
        field.set(server, value);
    }

    private void signOn(String name, int group) {
        SPlayer player = campaign.mockPlayer(name, davion);
        when(player.getGroupAllowance()).thenReturn(group);
        assertTrue(server.clientLogin(name));
    }

    private List<String> getWarnings() {
        return campaign.messages().stream().filter(message -> message.startsWith("moderators: ")).toList();
    }

    @Test
    void playersWithoutAGroupCauseWarnings() {
        signOn("Hanse", 0);
        assertEquals(List.of(), getWarnings());

        signOn("Melissa", 0);

        assertEquals(2, getWarnings().size(), getWarnings().toString());
        assertTrue(getWarnings().getFirst().contains("Double Accounting: melissa FS Group: 0 and hanse FS Group: 0"),
              getWarnings().toString());
        assertTrue(getWarnings().getLast().contains("Melissa has the same IP as Hanse"), getWarnings().toString());
    }

    @Test
    void playersOfOneGroupCauseNoWarning() {
        signOn("Hanse", 4);
        signOn("Melissa", 4);
        signOn("Hanse", 4);

        assertEquals(List.of(), getWarnings());
    }

    @Test
    void playerOutsideTheGroupCausesWarnings() {
        signOn("Hanse", 4);
        signOn("Melissa", 4);
        signOn("Theodore", 5);

        assertEquals(2, getWarnings().size(), getWarnings().toString());
    }

    @Test
    void onePlayerWhoReturnsCausesNoWarning() {
        signOn("Hanse", 0);
        signOn("Hanse", 0);

        assertEquals(List.of(), getWarnings());
    }
}
