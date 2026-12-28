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

package mekwars.server.campaign;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.anyBoolean;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.contains;
import static org.mockito.Mockito.atMost;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Hashtable;
import java.util.List;
import java.util.Vector;

import mekwars.common.CampaignData;
import mekwars.server.campaign.util.Statistics;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.mockito.MockedStatic;

/**
 * Tests the threads that drive the campaign. They never end by themselves, so the campaign of the test ends them with
 * an error that they do not catch.
 */
class CampaignThreadsTest {
    private static final int SHORT = 40;

    private final TestCampaign campaign = new TestCampaign();
    private final CampaignMain main = campaign.main();

    @TempDir
    private Path folder;

    /** Ends a thread of the campaign. */
    private static final class EndOfTest extends Error {
        private static final long serialVersionUID = 1L;
    }

    @BeforeEach
    void prepareCampaign() {
        doNothing().when(main).toFile();
        doNothing().when(main).addToNewsFeed(anyString(), anyString(), anyString());
        campaign.set("ProcessHouseTicksAtSlice", false).set("DiscordEnable", false)
              .set("HouseRankPath", folder.resolve("ranking.txt"));
    }

    @AfterEach
    void restoreCampaign() {
        campaign.close();
    }

    private void endAtTick(int last, boolean failing) {
        doAnswer(call -> {
            if (call.<Integer>getArgument(1) == last) {
                throw new EndOfTest();
            }
            if (failing) {
                throw new IllegalStateException("test");
            }
            return null;
        }).when(main).tick(anyBoolean(), anyInt());
    }

    @Test
    void campaignIsSavedAfterEveryTick() throws IOException {
        endAtTick(10, false);
        TickThread thread = new TickThread(main, 1);
        try (MockedStatic<Statistics> statistics = mockStatic(Statistics.class)) {
            statistics.when(() -> Statistics.getReadableHouseRanking(false)).thenReturn("Davion first");
            assertThrows(EndOfTest.class, thread::run);
        }

        assertEquals(10, thread.getTickID());
        verify(main, times(9)).toFile();
        verify(main, times(1)).addToNewsFeed(anyString(), anyString(), anyString());
        assertEquals(List.of("Davion first"), Files.readAllLines(folder.resolve("ranking.txt")));
        assertTrue(campaign.messages().contains("*: CC|NT|1|true"));
    }

    @Test
    void failedTickDoesNotEndTheCampaign() {
        endAtTick(3, true);

        assertThrows(EndOfTest.class, new TickThread(main, 1)::run);

        verify(main, times(2)).doSendToAllOnlinePlayers(contains("Tick skipped"), anyBoolean());
        verify(main, times(2)).toFile();
    }

    @Test
    void slicesAreCounted() {
        endAtSlice(3);
        SliceThread thread = new SliceThread(main, SHORT);

        assertThrows(EndOfTest.class, thread::run);

        assertEquals(3, thread.getSliceID());
    }

    @Test
    void factionGetsOneTickPerSlice() {
        SHouse davion = mock(SHouse.class);
        when(davion.getAllOnlinePlayers()).thenReturn(new Hashtable<>());
        davion.getAllOnlinePlayers().put("hanse", mock(SPlayer.class));
        doReturn(davion).when(main).getHouseById(0);
        doReturn(null).when(main).getHouseById(1);
        doReturn(mock(CampaignData.class)).when(main).getData();
        when(main.getData().getAllHouses()).thenReturn(new Vector<>(List.of(davion)));
        campaign.set("ProcessHouseTicksAtSlice", true);
        endAtSlice(2);

        assertThrows(EndOfTest.class, new SliceThread(main, SHORT)::run);

        assertEquals(List.of(), campaign.messages());
        verify(davion, atMost(1)).tick(anyBoolean(), anyInt());
    }

    private void endAtSlice(int last) {
        doAnswer(call -> {
            if (call.<Integer>getArgument(0) == last) {
                throw new EndOfTest();
            }
            return null;
        }).when(main).slice(anyInt());
    }

    @Test
    void nextSliceGoesOnWithTheNextFaction() {
        List<SHouse> houses = List.of(mock(SHouse.class), mock(SHouse.class));
        for (SHouse house : houses) {
            when(house.getAllOnlinePlayers()).thenReturn(new Hashtable<>());
            house.getAllOnlinePlayers().put("player", mock(SPlayer.class));
            when(house.tick(anyBoolean(), anyInt())).thenAnswer(call -> {
                Thread.sleep(600);
                return "";
            });
        }
        doReturn(mock(CampaignData.class)).when(main).getData();
        when(main.getData().getAllHouses()).thenReturn(new Vector<>(houses));
        campaign.set("ProcessHouseTicksAtSlice", true);
        endAtSlice(3);

        assertThrows(EndOfTest.class, new SliceThread(main, 1000)::run);

        verify(houses.get(0)).tick(true, 1);
        verify(houses.get(1)).tick(true, 2);
        verify(houses.get(0), times(1)).tick(anyBoolean(), anyInt());
        verify(houses.get(1), times(1)).tick(anyBoolean(), anyInt());
    }
}
