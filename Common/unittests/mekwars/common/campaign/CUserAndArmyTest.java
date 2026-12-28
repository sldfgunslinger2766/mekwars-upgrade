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
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import mekwars.common.CampaignData;
import mekwars.common.House;
import mekwars.common.Unit;
import mekwars.common.campaign.clientutils.protocol.IClient;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

/** Tests the description of users and the size of armies in the client. */
class CUserAndArmyTest {
    private final IClient client = mock(IClient.class);

    @Test
    void theStateOfAUserComesFromTheServer() {
        CampaignData data = mock(CampaignData.class);
        House house = new House(1);
        house.setAbbreviation("FS");
        house.setHousePlayerColors("#ff0000");
        when(client.getData()).thenReturn(data);
        when(data.getHouseByName("Davion")).thenReturn(house);
        CUser user = new CUser("Ann~black~de~200~false");

        user.setCampaignData(client, "120#1510.5#3#<img src='x'>Hello#Davion#false#Guards");

        assertEquals(120, user.getExp());
        assertEquals(IClient.STATUS_ACTIVE, user.getStatus());
        assertEquals("FS", user.getAddon());
        String info = user.getInfo(true);
        assertTrue(info.contains("Ann [FS] (Admin) (de)"), info);
        assertTrue(info.contains("Rating: 1510.5"), info);
        assertTrue(info.contains("Fights for Davion"), info);
        assertTrue(info.contains("(img blocked)Hello"), info);
        assertFalse(user.getInfo(false).contains("(img blocked)"));

        user.clearCampaignData();
        assertEquals(0, user.getExp());
        assertEquals("", user.getAddon());
        assertFalse(user.getInfo(false).contains("Fights for"));
    }

    @ParameterizedTest(name = "4 units against {0}: {1}")
    @CsvSource({ "4, 1.0", "8, 1.0", "2, 1.5" })
    void theLargerArmyCountsMore(double opposing, double modifier) {
        when(client.getServerConfigs(anyString())).thenReturn("1.0");
        CArmy army = new CArmy();
        army.fromString("0%0%false% %0%0%0%0%0%0%false%false%", null, "%", client);
        for (int i = 0; i < 4; i++) {
            CUnit unit = mock(CUnit.class);
            doReturn(Unit.MEK).when(unit).getType();
            army.addUnit(unit);
        }

        assertEquals(modifier, army.forceSizeModifier(opposing));
    }

    @Test
    void armyLeavesOutUnitsThatThePlayerDoesNotHave() {
        CPlayer player = mock(CPlayer.class);
        CUnit known = mock(CUnit.class);
        doReturn(5).when(known).getId();
        doReturn(known).when(player).getUnit(5);
        CArmy army = new CArmy();

        army.fromString("0%0%false% %0%0%2%4%5%0%0%0%false%false%", player, "%", client);

        assertEquals(java.util.List.of(known), army.getUnits());
    }
}
