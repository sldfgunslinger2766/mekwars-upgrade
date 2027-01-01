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
import static org.mockito.Mockito.CALLS_REAL_METHODS;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

import java.lang.reflect.Field;
import java.util.Hashtable;
import java.util.List;
import java.util.concurrent.ConcurrentHashMap;

import mekwars.common.MMGame;
import mekwars.server.campaign.TestCampaign;
import mekwars.server.campaign.operations.GameMasterTools;
import mekwars.server.util.HomeNetwork;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/** Tests what the server tells hosts about game masters, and what hosts tell the server. */
class GameMasterMessagesTest {
    private static final String HOST = "[Dedicated] Host";
    private static final String REFEREE = "Referee";

    private final TestCampaign campaign = new TestCampaign().set(GameMasterTools.ALLOW_KEY, true);
    private final ServerWrapper connections = mock(ServerWrapper.class);
    private final MWServ server = mock(MWServ.class, CALLS_REAL_METHODS);

    @BeforeEach
    void createServer() throws ReflectiveOperationException {
        // the constructor would start a real server
        setField("games", new Hashtable<String, MMGame>());
        setField("homeNetwork", new HomeNetwork());
        setField("joinedHosts", new ConcurrentHashMap<>());
        setField("announcedHosts", new ConcurrentHashMap<>());
        setField("myCommunicator", connections);
        setField("campaign", campaign.main());
        doReturn(server).when(campaign.main()).getServer();
        doReturn(100).when(server).getUserLevel(REFEREE);
        doReturn(false).when(server).isAdmin(HOST);
        server.clientRecieve("NG|" + new MMGame(HOST, "192.0.2.1", 2346, 12, "0", ""), HOST);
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

    @Test
    void hostLearnsThePermissionWhenThePlayerJoins() {
        server.clientRecieve("JG|" + HOST, REFEREE);
        verify(connections).sendServerMessage("GMP|Referee|true", HOST);
    }

    @Test
    void hostLearnsThatAPlayerIsNotPermitted() {
        doReturn(2).when(server).getUserLevel(REFEREE);
        server.clientRecieve("JG|" + HOST, REFEREE);
        verify(connections).sendServerMessage("GMP|Referee|false", HOST);
    }

    @Test
    void permissionEndsWhenThePlayerLeaves() {
        server.clientRecieve("JG|" + HOST, REFEREE);
        verify(connections, never()).sendServerMessage("GMP|Referee|false", HOST);
        server.clientRecieve("LG|" + HOST, REFEREE);
        verify(connections).sendServerMessage("GMP|Referee|false", HOST);
    }

    @Test
    void moderatorsLearnWhoIsTheGameMaster() {
        server.clientRecieve("GMR|Referee|true", HOST);
        server.clientRecieve("GMR|Referee|false", HOST);
        assertEquals(List.of("moderators: Referee is now the game master on " + HOST,
              "moderators: Referee is no longer the game master on " + HOST), campaign.messages());
    }

    @Test
    void onlyHostsCanReportAGameMaster() {
        server.clientRecieve("GMR|Referee|true", "Player");
        assertEquals(List.of(), campaign.messages());
    }
}
