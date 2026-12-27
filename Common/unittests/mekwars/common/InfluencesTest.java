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

package mekwars.common;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;

import java.util.HashMap;
import java.util.List;
import java.util.Map;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

/** Tests who owns how much of a planet, and how it changes. */
class InfluencesTest {
    private CampaignFixture campaign;
    private House none;
    private House davion;
    private House kurita;

    @BeforeEach
    void createHouses() {
        campaign = new CampaignFixture();
        none = campaign.house(-1, "None");
        davion = campaign.house(0, "Davion");
        kurita = campaign.house(1, "Kurita");
    }

    @AfterEach
    void restore() {
        campaign.close();
    }

    @Test
    void theOwnerHasMoreThanAllOthers() {
        assertEquals(1, of(40, 60).getOwner());
        assertEquals(0, of(100, 0).getOwner());
        assertNull(of(50, 50).getOwner());
        assertNull(new Influences().getOwner());
    }

    @ParameterizedTest(name = "neutral {0}, Davion {1}, Kurita {2}, move {3}: moved {4}, then {5}, {6}, {7}")
    @CsvSource({
          "30, 20, 50, 10, 10, 20, 30, 50",
          "0, 20, 80, 30, 30, 0, 50, 50",
          "5, 20, 75, 30, 30, 0, 50, 50",
          "0, 90, 10, 30, 10, 0, 100, 0",
          "0, 20, 10, 30, 10, 0, 30, 0",
          "0, 20, 80, 0, 0, 0, 20, 80"
    })
    void influenceMovesFromTheNeutralPartFirst(int neutral, int winner, int loser, int amount, int moved,
          int neutralAfter, int winnerAfter, int loserAfter) {
        Influences influences = new Influences(new HashMap<>(Map.of(-1, neutral, 0, winner, 1, loser)));

        assertEquals(moved, influences.moveInfluence(davion, kurita, amount, 100));

        assertEquals(neutralAfter, influences.getInfluence(-1));
        assertEquals(winnerAfter, influences.getInfluence(0));
        assertEquals(loserAfter, influences.getInfluence(1));
    }

    @Test
    void theRestOfAnEvenSplitGoesToTheGainer() {
        Influences influences = new Influences();
        influences.setNeutral(List.of(none, davion, kurita), davion, 100);

        assertEquals(33, influences.getInfluence(-1));
        assertEquals(34, influences.getInfluence(0));
        assertEquals(33, influences.getInfluence(1));
    }

    @ParameterizedTest(name = "{0} against {1}: {2}")
    @CsvSource({ "60, 40, false", "59, 40, true", "50, 50, true" })
    void aPlanetIsHotIfTheLeadIsSmall(int first, int second, boolean hot) {
        assertEquals(hot, of(first, second).isHotZone());
    }

    @Test
    void theDifferenceListsWhatChanged() {
        Influences now = new Influences(new HashMap<>(Map.of(0, 60, -1, 40)));
        Influences before = new Influences(new HashMap<>(Map.of(0, 40, 1, 60)));

        Influences difference = now.difference(before);

        assertEquals(20, difference.getInfluence(0));
        assertEquals(40, difference.getInfluence(-1));
        assertEquals(-60, difference.getInfluence(1));
    }

    @Test
    void aCopyIsIndependent() {
        Influences original = of(40, 60);
        Influences copy = new Influences(original);
        copy.updateHouse(0, 1);
        copy.removeHouse(kurita);

        assertEquals(40, original.getInfluence(0));
        assertEquals(60, original.getInfluence(1));
    }

    private Influences of(int davionShare, int kuritaShare) {
        return new Influences(new HashMap<>(Map.of(0, davionShare, 1, kuritaShare)));
    }
}
