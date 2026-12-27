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
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.util.List;
import java.util.TreeSet;
import java.util.stream.Stream;

import mekwars.server.campaign.SHouse;
import mekwars.server.campaign.SPlanet;
import mekwars.server.campaign.SmallPlayer;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

/** Tests the ratings, the orders of rankings and lists, and the joined message text. */
class RankingAndTextTest {
    @ParameterizedTest
    @CsvSource({"1500, 1500, 0.5", "1900, 1500, 0.909091", "1500, 1900, 0.090909"})
    void chanceToWinDependsOnTheRatingDifference(double own, double other, double chance) {
        assertEquals(chance, ELORanking.calcWinProp(own, other), 0.000001);
    }

    @ParameterizedTest
    @CsvSource({"1500, 1500, 16", "1900, 1500, 2.909091", "1500, 1900, 29.090909"})
    void winnerGainsWhatTheLoserLoses(double winner, double loser, double change) {
        assertEquals(winner + change, ELORanking.getNewRatingWinner(winner, loser, 32), 0.000001);
        assertEquals(loser - change, ELORanking.getNewRatingLoser(winner, loser, 32), 0.000001);
    }

    private static EXPRankingContainer player(String name, int experience) {
        return new EXPRankingContainer(new SmallPlayer(experience, 0, 0, name, "0", null));
    }

    @Test
    void experienceRankingKeepsPlayersWithEqualExperience() {
        TreeSet<EXPRankingContainer> ranking = new TreeSet<>(
              List.of(player("Bea", 10), player("Cid", 5), player("Ann", 10)));

        // ascending, so the list is read from the end: most experience first, then by name
        assertEquals(List.of("Cid", "Bea", "Ann"), ranking.stream().map(EXPRankingContainer::getName).toList());
    }

    private static HouseRankingHelpContainer house(int initial, int amount) {
        SHouse house = mock(SHouse.class);
        when(house.getInitialHouseRanking()).thenReturn(initial);
        HouseRankingHelpContainer container = new HouseRankingHelpContainer(house);
        container.addAmount(amount);
        return container;
    }

    @Test
    void factionsAreOrderedByWhatTheyGainedSinceTheStart() {
        HouseRankingHelpContainer large = house(100, 101);
        HouseRankingHelpContainer small = house(10, 15);
        small.addAmount(2);

        assertTrue(large.compareTo(small) < 0);
        assertTrue(small.compareTo(large) > 0);
    }

    @Test
    void planetsAreOrderedByName() {
        List<String> names = Stream.of("Terra", "Atreus", "Luthien").map(name -> {
            SPlanet planet = mock(SPlanet.class);
            when(planet.getName()).thenReturn(name);
            return planet;
        }).sorted(new PlanetNameComparator()).map(SPlanet::getName).toList();

        assertEquals(List.of("Atreus", "Luthien", "Terra"), names);
    }

    @Test
    void everyElementOfAMessageIsEndedByTheDelimiter() {
        SerializedMessage message = new SerializedMessage("|");

        message.append("a");
        message.append(2);
        message.append(3_000_000_000L);
        message.append(1.5);
        message.append(true);

        assertEquals("a|2|3000000000|1.5|true|", message.toString());
    }
}
