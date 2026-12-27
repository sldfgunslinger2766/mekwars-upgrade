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
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.util.List;
import java.util.Map;
import java.util.TreeMap;

import mekwars.server.campaign.SPlayer;
import mekwars.server.campaign.TestCampaign;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

/** Tests how the ratings of the two players change what they earn in an operation. */
class PayoutModifierTest {
    private static final String SWITCH = "ModifyOpPayoutByELO";

    private TestCampaign campaign;
    private ShortOperation operation;

    @BeforeEach
    void setUp() {
        campaign = new TestCampaign();
        campaign.set(SWITCH, true);
        operation = mock(ShortOperation.class);
        when(operation.getAllPlayerNames()).thenReturn(List.of("strong", "weak"));
    }

    @AfterEach
    void tearDown() {
        campaign.close();
    }

    private void ratings(double winner, double loser) {
        SPlayer strong = mock(SPlayer.class);
        SPlayer weak = mock(SPlayer.class);
        when(strong.getRating()).thenReturn(winner);
        when(weak.getRating()).thenReturn(loser);
        when(operation.getWinners()).thenReturn(new TreeMap<>(Map.of("strong", strong)));
        when(operation.getLosers()).thenReturn(new TreeMap<>(Map.of("weak", weak)));
    }

    private int payout(String player, String kind) {
        String key = switch (kind) {
            case "Money" -> "earnedMoney";
            case "Exp" -> "earnedXP";
            case "Influence" -> "earnedFlu";
            default -> "earnedRP";
        };
        return new PayoutModifier().calculate(player, operation, 100, 100, 100, 100).get(key);
    }

    @ParameterizedTest
    @CsvSource({"Money", "Exp", "Influence", "RP"})
    void higherRatedPlayerEarnsLessAndLowerRatedPlayerMore(String kind) {
        ratings(2000, 1000);
        campaign.set(SWITCH + "_" + kind, true)
              .set(SWITCH + "_" + kind + "_Higher", true)
              .set(SWITCH + "_" + kind + "_Lower", true);

        assertEquals(50, payout("strong", kind));
        assertEquals(200, payout("weak", kind));
    }

    @ParameterizedTest
    @CsvSource({"Money", "Exp", "Influence", "RP"})
    void onlyTheAllowedDirectionChanges(String kind) {
        ratings(2000, 1000);
        campaign.set(SWITCH + "_" + kind, true).set(SWITCH + "_" + kind + "_Lower", true);

        assertEquals(100, payout("strong", kind));
        assertEquals(200, payout("weak", kind));
    }

    @ParameterizedTest
    @CsvSource({"Money", "Exp", "Influence", "RP"})
    void ratingsAreLimitedToTheSetRange(String kind) {
        ratings(3000, 500);
        campaign.set(SWITCH + "_" + kind, true)
              .set(SWITCH + "_" + kind + "_Higher", true)
              .set(SWITCH + "_" + kind + "_MinELO", 1000)
              .set(SWITCH + "_" + kind + "_MaxELO", 1250);

        assertEquals(80, payout("strong", kind));
    }

    @ParameterizedTest
    @CsvSource({"2, 25", "0.5, 71", "0, 100"})
    void multiplierIsThePowerOfTheRatio(String multiplier, int expected) {
        ratings(2000, 1000);
        campaign.set(SWITCH + "_Money", true).set(SWITCH + "_Money_Higher", true)
              .set(SWITCH + "_Multiplier", multiplier);

        assertEquals(expected, payout("strong", "Money"));
    }

    @ParameterizedTest
    @CsvSource({"false, 2", "true, 3"})
    void nothingChangesIfSwitchedOffOrWithMoreThanTwoPlayers(boolean on, int players) {
        ratings(2000, 1000);
        campaign.set(SWITCH, on).set(SWITCH + "_Money", true).set(SWITCH + "_Money_Higher", true);
        when(operation.getAllPlayerNames()).thenReturn(List.of("strong", "weak", "third").subList(0, players));

        assertEquals(100, payout("strong", "Money"));
    }
}
