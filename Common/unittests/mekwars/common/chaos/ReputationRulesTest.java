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

package mekwars.common.chaos;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.util.Map;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

/** Tests the changes of Reputation with the values of Draconis Reach. */
class ReputationRulesTest {
    private static final ReputationRules RULES = ChaosRulesTest.rules(Map.of()).getReputationRules();

    @Test
    void aContractThatWasWonAddsOne() {
        assertEquals(2, RULES.afterContractWon(RULES.start()));
    }

    @ParameterizedTest
    @CsvSource({ "1, -2", "0, -3", "-4, -7", "6, 3", "7, 3", "10, 5" })
    void aBrokenContractCostsHalfButAtLeastThree(int before, int after) {
        assertEquals(after, RULES.afterContractBroken(before, 3500, 3500));
    }

    @ParameterizedTest
    @CsvSource({ "1999, 3000, 9", "2000, 3000, 5", "2333, 3500, 9", "2334, 3500, 5", "0, 3500, 9" })
    void aForceThatIsTooSmallLosesOnlyOne(int battleValue, int limit, int after) {
        assertEquals(after, RULES.afterContractBroken(10, battleValue, limit));
    }

    @Test
    void theOperatorCanMakeABrokenContractAlwaysCostThree() {
        ReputationRules rules = new ReputationRules(1, 1, 0, 0, 0, 3, 1, 0.5, 6, 500, 2, 1, 3, 5);

        assertEquals(7, rules.afterContractBroken(10, 3500, 3500));
    }

    @ParameterizedTest
    @CsvSource({ "0, 5", "1, 4", "500, 4", "501, 3", "1500, 2" })
    void aPirateLosesOneForEachStartedAmount(int income, int after) {
        assertEquals(after, RULES.afterPiracyFoundOut(5, income));
    }

    @ParameterizedTest
    @CsvSource({ "0, 0, 5", "4, 2, 5", "5, 2, 4", "50, 2, 4" })
    void moreThanTwoBuildingsForEachBattleCostOne(int buildings, int tracks, int after) {
        assertEquals(after, RULES.afterBuildingsDestroyed(5, buildings, tracks));
    }

    @ParameterizedTest
    @CsvSource({ "0, 2", "5, 2", "6, 1", "11, 1", "12, 0", "18, -1" })
    void aDebtCostsOneForEverySixMonthsUntilItIsPaid(int months, int effective) {
        assertEquals(effective, RULES.getEffectiveReputation(2, months));
    }

    @ParameterizedTest
    @CsvSource({ "2, 1, 1", "3, 1, 2", "5, 1, 3", "4, 3, 3", "3, 3, 3", "2, 3, 2", "-5, 3, 2", "0, 2, 2" })
    void aRankIsLostOnlyTwoLevelsBelow(int reputation, int presentRank, int rank) {
        assertEquals(rank, RULES.getRank(reputation, presentRank));
    }

    @Test
    void impossibleRulesAreRefused() {
        assertThrows(IllegalArgumentException.class, () -> new ReputationRules(1, 1, 0, 0, 0.5, 3, 1, 0.5, -1, 500, 2, 1, 3, 5));
        assertThrows(IllegalArgumentException.class, () -> new ReputationRules(1, 1, 0, 0, 0.5, 3, 1, 0.5, 6, 500, 2, 1, 5, 3));
    }

    @Test
    void onlyABattleWithAWinnerCounts() {
        ReputationRules rules = ChaosRulesTest.rules(Map.of("ReputationBattleWon", "1", "ReputationBattleLost", "1",
              "ReputationDebtMonths", "0")).getReputationRules();

        assertEquals(6, rules.afterBattle(5, TrackResult.ALL_OBJECTIVES, TrackResult.NOTHING_DONE));
        assertEquals(4, rules.afterBattle(5, TrackResult.UNSUCCESSFUL, TrackResult.SUCCESSFUL));
        assertEquals(5, rules.afterBattle(5, TrackResult.UNSUCCESSFUL, TrackResult.UNSUCCESSFUL));
        assertEquals(5, RULES.afterBattle(5, TrackResult.SUCCESSFUL, TrackResult.UNSUCCESSFUL));
        assertEquals(5, rules.getEffectiveReputation(5, 99));
    }
}
