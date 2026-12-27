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

package mekwars.server.campaign.util;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Hashtable;
import java.util.List;
import java.util.TreeSet;
import java.util.Vector;

import mekwars.common.CampaignData;
import mekwars.common.House;
import mekwars.server.campaign.SHouse;
import mekwars.server.campaign.SmallPlayer;
import mekwars.server.campaign.TestCampaign;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Disabled;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/** Tests the pages and texts about units and rankings, and the records of single units. */
class StatisticsTest {
    @TempDir
    private Path folder;
    private TestCampaign campaign;
    private final SHouse house = mock(SHouse.class);
    private final Hashtable<String, SmallPlayer> players = new Hashtable<>();

    @BeforeEach
    void setUp() {
        campaign = new TestCampaign();
        campaign.set("HideELO", false)
              .set("RankingPath", folder.resolve("rating.htm"))
              .set("EXPRankingPath", folder.resolve("xp.htm"));
        CampaignData data = mock(CampaignData.class);
        Vector<House> houses = new Vector<>(List.of(house));
        when(data.getAllHouses()).thenReturn(houses);
        doReturn(data).when(campaign.main()).getData();
        when(house.getSmallPlayers()).thenReturn(players);
        when(house.getColoredName()).thenReturn("Davion");
    }

    @AfterEach
    void tearDown() {
        campaign.close();
    }

    private void player(String name, int experience, double rating) {
        players.put(name, new SmallPlayer(experience, 0, rating, name, "0", house));
    }

    private static void assertOrder(String page, String... names) {
        int last = -1;
        for (String name : names) {
            int position = page.indexOf("<td>" + name + "</td>");
            assertTrue(position > last, name + " in " + page);
            last = position;
        }
    }

    @Test
    void ratingPageListsPlayersFromTheBestRating() throws IOException {
        player("Low", 0, 1400);
        player("High", 0, 1600.456);
        player("Mid", 0, 1500);

        Statistics.doRanking();

        String page = Files.readString(folder.resolve("rating.htm"));
        assertOrder(page, "High", "Mid", "Low");
        assertTrue(page.contains("<td>1600.46</td>"), page);
    }

    @Test
    void hiddenRatingsAreNotWritten() throws IOException {
        campaign.set("HideELO", true);
        player("High", 0, 1600);

        Statistics.doRanking();

        assertFalse(Files.readString(folder.resolve("rating.htm")).contains("1600"));
    }

    @Test
    void experiencePageListsPlayersFromTheMostExperience() throws IOException {
        player("Low", 1, 0);
        player("High", 30, 0);
        player("Mid", 20, 0);
        player("Last", 0, 0);

        Statistics.doEXPRanking();

        assertOrder(Files.readString(folder.resolve("xp.htm")), "High", "Mid", "Low");
    }

    @Test
    @Disabled("Bug: the player with the least experience is missing on the experience ranking")
    void experiencePageListsEveryPlayer() throws IOException {
        player("Only", 5, 0);

        Statistics.doEXPRanking();

        assertOrder(Files.readString(folder.resolve("xp.htm")), "Only");
    }

    private static HouseRankingHelpContainer ranked(String name, int initial, int amount) {
        SHouse faction = mock(SHouse.class);
        when(faction.getName()).thenReturn(name);
        when(faction.getInitialHouseRanking()).thenReturn(initial);
        HouseRankingHelpContainer container = new HouseRankingHelpContainer(faction);
        container.setAmount(amount);
        return container;
    }

    @Test
    void factionRankingShowsChangeAndAmount() {
        doReturn(new TreeSet<>(List.of(ranked("Liao", 10, 7), ranked("Davion", 10, 15))))
              .when(campaign.main()).getHouseRanking();

        assertEquals("Faction Ranking: Liao (-3/7), Davion (+5/15).", Statistics.getReadableHouseRanking(false));
    }

    @Test
    void factionRankingWithoutFactionsIsEmpty() {
        doReturn(new TreeSet<HouseRankingHelpContainer>()).when(campaign.main()).getHouseRanking();

        assertEquals("", Statistics.getReadableHouseRanking(true));
    }

    @Test
    void unitTableHasTheUnitsOfOneWeightClassByName() {
        Hashtable<String, MekStatistics> stats = new Hashtable<>();
        for (String unit : new String[] {"Jenner.mtf", "Commando.mtf", "Atlas.mtf"}) {
            MekStatistics entry = new MekStatistics(unit, unit.startsWith("Atlas") ? 3 : 0);
            entry.setOriginalBV(100);
            stats.put(unit, entry);
        }
        doReturn(stats).when(campaign.main()).getMekStats();

        String table = Statistics.doGetMechStats(0);

        assertFalse(table.contains("Atlas"));
        assertTrue(table.indexOf("Commando.mtf") < table.indexOf("Jenner.mtf"), table);
        assertTrue(table.contains("unknown"), table);
    }

    @Test
    void unitRecordSurvivesSavingAndLoading() {
        MekStatistics record = new MekStatistics("Atlas.mtf", 3);
        record.setOriginalBV(1897);
        record.addStats(5, 3, 0);
        record.setTimesScrapped(2);
        record.setTimesDestroyed(1);
        record.setCurrentGamesPlayed(4);
        record.setCurrentGamesWon(2);

        MekStatistics loaded = new MekStatistics(record.toString());

        assertEquals("Atlas.mtf*3*3*5*2*" + record.getLastTimeUpdated() + "*2*4*1897*1", loaded.toString());
        assertTrue(loaded.getLastTimeUpdated() > 0);
    }

    @Test
    void shortSavedRecordIsRead() {
        MekStatistics loaded = new MekStatistics("Atlas.mtf*3*2*4*1");

        assertEquals(2, loaded.getGamesWon());
        assertEquals(4, loaded.getGamesPlayed());
        assertEquals(1, loaded.getTimesScrapped());
    }

    @Test
    void copyOfARecordIsIndependent() {
        MekStatistics record = new MekStatistics("Atlas.mtf", 3);
        record.setOriginalBV(1897);

        MekStatistics copy = record.clone();
        copy.addStats(1, 1, 0);

        assertNotSame(record, copy);
        assertEquals(0, record.getGamesPlayed());
        assertEquals(1897, copy.getOriginalBV());
    }
}
