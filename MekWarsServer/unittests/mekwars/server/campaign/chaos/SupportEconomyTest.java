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

package mekwars.server.campaign.chaos;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.spy;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import mekwars.common.Unit;
import mekwars.server.campaign.SHouse;
import mekwars.server.campaign.SPlayer;
import mekwars.server.campaign.SUnit;
import mekwars.server.campaign.SmallPlayer;
import mekwars.server.campaign.TestCampaign;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

/** Tests what support points change in the economy, and that nothing changes without them. */
class SupportEconomyTest {
    private TestCampaign campaign;
    private SPlayer player;

    @BeforeEach
    void createPlayer() {
        campaign = new TestCampaign();
        SHouse davion = spy(new SHouse(1, "Davion", "#FFFF00", 4, 5, "FS"));
        doReturn(davion).when(campaign.main()).getHouseFromPartialString(anyString());
        doReturn(davion).when(campaign.main()).getHouseFromPartialString(anyString(), any());
        doNothing().when(campaign.main()).forceSavePlayer(any());
        doReturn(-1).when(davion).getUnitLimit(anyInt(), anyInt());
        player = new SPlayer();
        player.setName("Hanse");
        davion.getSmallPlayers().put("hanse", new SmallPlayer(0, 0, 1600, "Hanse", "", davion));
        campaign.addPlayer("Hanse", player);
        campaign.set("CampaignSystem", "ChaosCampaign").set("WelfareCeiling", 30).set("WelfareTotalUnitBVCeiling", 3000);
    }

    @AfterEach
    void restoreCampaign() {
        campaign.close();
    }

    @ParameterizedTest
    @ValueSource(strings = { "HIRETECHS", "BUYBAYS", "REPAIRUNIT", "USEINFLUENCE", "BID", "sell", "DIRECTSELLUNIT",
          "TRANSFERMONEY", "RESEARCHUNIT", "OFFERCONTRACT", "GRANTMONEY" })
    void commandsOfTheOtherEconomyAreRefused(String command) {
        assertTrue(SupportEconomy.getRefusal(command).orElseThrow().startsWith("AM:"));

        campaign.set("CampaignSystem", "Classic");
        assertTrue(SupportEconomy.getRefusal(command).isEmpty());
    }

    @ParameterizedTest
    @ValueSource(strings = { "REPAIRSHOP", "REQUEST", "SCRAP", "PROMOTEPILOT", "EXCHANGEPOINTS", "TRANSFERUNIT", "MAIL" })
    void otherCommandsWork(String command) {
        assertTrue(SupportEconomy.getRefusal(command).isEmpty());
    }

    @Test
    void unitsNeedNoTechnicians() {
        player.setTechnicians(5);
        SUnit unit = mock(SUnit.class);
        when(unit.getStatus()).thenReturn(Unit.STATUS_UNMAINTAINED);
        player.getUnits().add(unit);

        assertEquals(SupportEconomy.UNLIMITED_BAYS, player.getFreeBays());
        assertEquals(0, player.getCurrentTechPayment());
        player.doMaintainance();
        verify(unit, never()).addToMaintenanceLevel(anyInt());
        assertEquals(1, player.getUnits().size());

        campaign.set("CampaignSystem", "Classic");
        assertTrue(player.getFreeBays() < 1000);
        assertTrue(player.getCurrentTechPayment() > 0);
    }

    @ParameterizedTest(name = "{0} WP, {1} SP, units of {2} BV: {3}")
    @CsvSource({ "199, 29, 2999, true", "200, 29, 2999, false", "199, 30, 2999, false", "199, 29, 3000, false" })
    void onlyPlayersWithoutPointsGetFreeUnits(int warchestPoints, int supportPoints, int battleValue, boolean isPoor) {
        player.addWarchestPoints(warchestPoints - player.getWarchestPoints());
        player.addSupportPoints(supportPoints - player.getSupportPoints());
        SUnit unit = mock(SUnit.class);
        when(unit.getBVForMatch()).thenReturn(battleValue);
        player.getUnits().add(unit);

        assertEquals(isPoor, player.mayAcquireWelfareUnits());
    }

    @Test
    void moneyDecidesInTheOtherEconomy() {
        campaign.set("CampaignSystem", "Classic");
        assertTrue(player.mayAcquireWelfareUnits());
        player.addMoney(30);
        assertFalse(player.mayAcquireWelfareUnits());
    }
}
