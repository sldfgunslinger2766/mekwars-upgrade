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

package mekwars.server.campaign.operations;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.mock;

import mekwars.common.campaign.operations.BattleRole;
import mekwars.common.campaign.operations.BattleRole.Role;
import mekwars.server.campaign.SPlayer;
import mekwars.server.campaign.TestCampaign;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/** Tests who may join a battle. */
class BattleAccessTest {
    private static final String HOST = "[Dedicated] Galax";

    private final SPlayer hanse = mock(SPlayer.class);
    private TestCampaign campaign;

    @BeforeEach
    void createCampaign() {
        campaign = new TestCampaign();
        campaign.addPlayer("Hanse", hanse);
    }

    @AfterEach
    void closeCampaign() {
        campaign.close();
    }

    private static void assertRole(Role role, String hostName) {
        BattleRole actual = BattleAccess.getRole("Hanse", hostName);
        assertEquals("Hanse", actual.playerName());
        assertEquals(role, actual.role());
        assertEquals(role == Role.NONE, actual.ticket().isEmpty());
    }

    @Test
    void ticketIsTheSameUntilTheServerRestartsButNotOnOtherHosts() {
        String ticket = BattleAccess.getRole("Hanse", HOST).ticket();

        assertEquals(ticket, BattleAccess.getRole("hanse", HOST).ticket());
        assertNotEquals(ticket, BattleAccess.getRole("Hanse", "[Dedicated] Solaris").ticket());
        assertNotEquals(ticket, BattleAccess.getRole("Katrina", HOST).ticket());
    }

    @Test
    void observersAreAllowedByDefault() {
        assertRole(Role.OBSERVER, HOST);
    }

    @Test
    void operatorCanForbidObservers() {
        campaign.set(BattleAccess.ALLOW_OBSERVERS_KEY, false);

        assertRole(Role.NONE, HOST);
        assertRole(Role.OBSERVER, "hanse");
        assertFalse(BattleAccess.getRefusal().isBlank());
    }

    @Test
    void playersOfAnOperationAlwaysFight() {
        campaign.set(BattleAccess.ALLOW_OBSERVERS_KEY, false);
        doReturn(mock(ShortOperation.class)).when(campaign.operations()).getShortOpForPlayer(hanse);

        assertRole(Role.FIGHTER, HOST);
    }

    @Test
    void permittedGameMastersCanAlwaysWatch() {
        campaign.set(BattleAccess.ALLOW_OBSERVERS_KEY, false).set(GameMasterTools.ALLOW_KEY, true);
        doReturn(100).when(campaign.server()).getUserLevel("Hanse");

        assertRole(Role.OBSERVER, HOST);
    }
}
