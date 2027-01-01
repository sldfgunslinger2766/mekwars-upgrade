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

package mekwars.server.campaign.commands;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyBoolean;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.isNull;
import static org.mockito.Mockito.CALLS_REAL_METHODS;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.List;
import java.util.TreeSet;
import java.util.concurrent.ConcurrentHashMap;

import megamek.common.units.Entity;
import mekwars.common.CampaignData;
import mekwars.server.campaign.CampaignMain;
import mekwars.server.campaign.SHouse;
import mekwars.server.campaign.SPlanet;
import mekwars.server.campaign.SPlayer;
import mekwars.server.campaign.SUnit;
import mekwars.server.campaign.SinglePlayerFactions;
import mekwars.server.campaign.market.Market;
import mekwars.server.campaign.operations.ShortOperation;
import mekwars.server.util.MWPasswd;
import mekwars.server.util.MWPasswdRecord;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.MockedStatic;

/** Tests how Hanse, a player of Davion with one unit, changes to the faction Kurita. */
class DefectCommandTest extends CommandTestBase {
    private final MWPasswdRecord account = mock(MWPasswdRecord.class);
    private SUnit unit;

    @BeforeEach
    void allowDefection() {
        campaign.set("AllowSinglePlayerFactions", false).set("MinEXPforDefecting", 100)
              .set("DefectionEXPLossPercent", 25).set("DefectionCBillLossPercent", 0)
              .set("DefectionCBillLossFlat", 300).set("DefectionInfluenceLossPercent", 100)
              .set("DefectionRewardLossPercent", 0).set("DefectionRewardLossFlat", 0)
              .set("DefectionUnitLossPercent", 100).set("DiscordEnable", false);
        CampaignMain main = campaign.main();
        CampaignData data = mock(CampaignData.class);
        when(data.getHouseByName("Kurita")).thenReturn(kurita);
        when(data.getHouseByName("Davion")).thenReturn(davion);
        doReturn(data).when(main).getData();
        doReturn(new TreeSet<>()).when(main).getHouseRanking();
        doNothing().when(main).doLoginPlayer(anyString());
        doNothing().when(main).forceSavePlayer(any());
        doNothing().when(main).addToNewsFeed(anyString(), anyString(), anyString());
        doNothing().when(main).postToDiscord(anyString());
        replaceMarket(Market.class);
        for (SHouse house : List.of(davion, kurita)) {
            when(house.getHouseDefectionFrom()).thenReturn(true);
            when(house.getHouseDefectionTo()).thenReturn(true);
            when(house.isConquerable()).thenReturn(true);
            when(house.getLogo()).thenReturn("");
        }
        unit = giveUnit(hanse);
        Entity undamaged = unit.getEntity();
        undamaged.setWeight(50);
        undamaged.autoSetInternal();
        for (int location = 0; location < undamaged.locations(); location++) {
            undamaged.initializeArmor(5, location);
        }
        when(hanse.getExperience()).thenReturn(1000);
        when(hanse.getRating()).thenReturn(1600.0);
        when(hanse.getMyLogo()).thenReturn("own logo");
        doReturn("").when(davion).addUnit(any(SUnit.class), anyBoolean());
    }

    private void defect(String arguments) {
        try (MockedStatic<MWPasswd> passwords = mockStatic(MWPasswd.class)) {
            passwords.when(() -> MWPasswd.getRecord(anyString())).thenReturn(account);
            passwords.when(() -> MWPasswd.getRecord(anyString(), isNull()))
                  .thenThrow(new IllegalStateException("The player has a password"));
            send(new DefectCommand(), arguments, hanse);
        }
    }

    @Test
    void playerIsWarnedOfTheLosses() {
        defect("Kurita");

        assertMessage("you will lose 250 XP");
        assertMessage("all of your units");
        verify(hanse, never()).setMyHouse(any());
        verify(hanse, never()).stripOfAllUnits(anyBoolean());
    }

    @Test
    void playerPaysAndChangesTheFaction() {
        defect("Kurita#CONFIRM");

        verify(hanse).addExperience(-250, false);
        verify(hanse).addMoney(-300);
        verify(hanse).setInfluence(0);
        verify(hanse).setReward(1000);
        verify(davion).addUnit(unit, false);
        verify(hanse).stripOfAllUnits(false);
        verify(davion).removeLeader("Hanse");
        verify(davion).removePlayer(hanse, false);
        verify(hanse).setMyHouse(kurita);
    }

    @Test
    void someUnitsAreLost() {
        campaign.set("DefectionUnitLossPercent", 0).set("DefectionUnitLossFlat", 0);

        defect("Kurita#CONFIRM");

        verify(hanse, never()).stripOfAllUnits(anyBoolean());
        verify(davion, never()).addUnit(any(SUnit.class), anyBoolean());
        verify(hanse).setMyHouse(kurita);
    }

    @Test
    void defectionIsRefused() {
        defect("Unknown#CONFIRM");
        assertMessage("Could not find a faction with that name");
        defect("Davion#CONFIRM");
        assertMessage("already in that faction");

        when(hanse.getExperience()).thenReturn(99);
        defect("Kurita#CONFIRM");
        assertMessage("at least 100 XP");

        when(hanse.getDutyStatus()).thenReturn(SPlayer.STATUS_ACTIVE);
        defect("Kurita#CONFIRM");
        assertMessage("may not defect while active");

        when(campaign.operations().getShortOpForPlayer(hanse)).thenReturn(mock(ShortOperation.class));
        defect("Kurita#CONFIRM");
        assertMessage("may not defect while playing a game");

        when(kurita.getHouseDefectionTo()).thenReturn(false);
        defect("Kurita#CONFIRM");
        assertMessage("may not defect to the Kurita faction");

        when(davion.getHouseDefectionFrom()).thenReturn(false);
        defect("Kurita#CONFIRM");
        assertMessage("may not defect from this faction");

        verify(hanse, never()).setMyHouse(any());
        verify(hanse, never()).addMoney(anyInt());
        assertEquals(1, hanse.getUnits().size());
    }

    @Test
    void confirmationKeepsTheShortNameOfANewFaction() {
        campaign.set("AllowSinglePlayerFactions", true);

        defect("Test Legion#newfaction#TL");

        assertMessage("you will lose 250 XP");
        assertMessage("defect#Test Legion#CONFIRM#TL");
    }

    @Test
    void playerFoundsAFaction() {
        campaign.set("AllowSinglePlayerFactions", true);
        SHouse legion = house("Test Legion");
        when(legion.isSinglePlayerFaction()).thenReturn(true);
        when(legion.getPlanets()).thenReturn(new ConcurrentHashMap<>());
        when(legion.getLogo()).thenReturn("");
        SPlanet planet = mock(SPlanet.class);
        when(planet.getNameAsColoredLink()).thenReturn("Test Legion Prime");
        legion.getPlanets().put("Test Legion Prime", planet);
        when(legion.getProtectedUntil()).thenReturn(System.currentTimeMillis() + 3_600_000);
        try (MockedStatic<SinglePlayerFactions> factions = mockStatic(SinglePlayerFactions.class, CALLS_REAL_METHODS)) {
            factions.when(() -> SinglePlayerFactions.found("Test Legion", "TL")).thenReturn(legion);

            defect("Test|Legion#CONFIRM#TL");
            assertMessage("names of a faction can only have");
            verify(hanse, never()).setMyHouse(any());

            defect("Test Legion#CONFIRM#TL");
        }

        assertMessage("Nobody can attack your planets for 1 hours");
        verify(legion).addLeader("Hanse");
        verify(hanse).setMyHouse(legion);
    }

    @Test
    void nobodyJoinsTheFactionOfAnotherPlayer() {
        when(kurita.isSinglePlayerFaction()).thenReturn(true);

        defect("Kurita#CONFIRM");

        assertMessage("may not defect to the Kurita faction");
        verify(hanse, never()).setMyHouse(any());
    }

    @Test
    void factionOfOnePlayerEndsWithTheDefection() {
        try (MockedStatic<SinglePlayerFactions> factions = mockStatic(SinglePlayerFactions.class)) {
            factions.when(() -> SinglePlayerFactions.isLastPlayer(davion, "Hanse")).thenReturn(true);
            factions.when(() -> SinglePlayerFactions.dissolveIfEmpty(davion, "Hanse")).thenReturn(true);

            defect("Kurita");
            assertMessage("You are the last player of Davion");
            factions.verify(() -> SinglePlayerFactions.dissolveIfEmpty(any(), anyString()), never());

            defect("Kurita#CONFIRM");
            assertMessage("Davion was dissolved");
        }
        verify(hanse).setMyHouse(kurita);
    }
}
