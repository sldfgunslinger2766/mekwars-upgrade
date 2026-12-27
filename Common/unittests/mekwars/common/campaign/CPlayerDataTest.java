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

package mekwars.common.campaign;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.RETURNS_DEEP_STUBS;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.List;

import mekwars.common.Army;
import mekwars.common.Unit;
import mekwars.common.campaign.clientutils.protocol.IClient;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/** Tests reading the data of the own player, as sent after signing on. */
class CPlayerDataTest {
    private final IClient client = mock(IClient.class, RETURNS_DEEP_STUBS);
    private CPlayer player;

    @BeforeEach
    void createPlayer() {
        when(client.getConfigParam(anyString())).thenReturn("");
        when(client.getServerConfigs(anyString())).thenReturn("0");
        player = new CPlayer(client);
    }

    @Test
    void allValuesAreRead() {
        boolean loaded = player.setData("CP~Ann~5000~120~0~0~8~2~1510.5~33~0~7~4~Davion~Davion~logo.png~true~ ~true");

        assertTrue(loaded);
        assertEquals("Ann", player.getName());
        assertEquals(5000, player.getMoney());
        assertEquals(120, player.getExp());
        assertEquals(8, player.getBays());
        assertEquals(2, player.getFreeBays());
        assertEquals(1510.5, player.getRating());
        assertEquals(33, player.getInfluence());
        assertEquals(7, player.getRewardPoints());
        assertEquals(4, player.getMekToken());
        assertTrue(player.isInvisible());
        assertTrue(player.getAutoReorder());
    }

    @Test
    void otherDataIsRefused() {
        assertFalse(player.setData("XX~Ann"));
        assertFalse(player.decodeCommand("CH|hello"));
        assertFalse(player.decodeCommand("PL|XX|1"));
    }

    @Test
    void operationsOfAnArmyAreAddedAndRemoved() {
        Army army = new Army();
        army.setID(1);
        army.setName(" ");
        player.setArmyData(army.toString(true, "%"));

        player.updateOperations("1*a*Raid*a*Assault");
        player.updateOperations("1*r*Raid");
        player.updateOperations("9*a*Other");

        assertEquals(List.of("Assault"), List.copyOf(player.getArmy(1).getLegalOperations()));
        player.updateOperations("CLEAR");
        assertTrue(player.getArmy(1).getLegalOperations().isEmpty());
    }

    @Test
    void anUnmaintainedUnitIsUsableWithAdvancedRepairs() {
        CUnit unit = mock(CUnit.class);
        doReturn(5).when(unit).getId();
        player.getHangar().add(unit);
        when(client.isUsingAdvanceRepairs()).thenReturn(true);

        player.setUnitStatus("5#" + Unit.STATUS_UNMAINTAINED);
        player.setUnitStatus("6#" + Unit.STATUS_FOR_SALE);

        verify(unit).setStatus(Unit.STATUS_OK);
    }

    @Test
    void excludedPlayersAreListed() {
        player.setPlayerExcludes("Bob$0$Cid", "$");
        player.setAdminExcludes("0", "$");

        assertEquals(List.of("Bob", "Cid"), player.getPlayerExcludes());
    }
}
