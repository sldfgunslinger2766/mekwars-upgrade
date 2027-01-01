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
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Map;
import java.util.OptionalInt;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

/** Tests limits, pay and values with the numbers of Draconis Reach. */
class MercenaryRulesTest {
    private static final MercenaryRules RULES = ChaosRulesTest.rules(Map.of()).getMercenaryRules();

    @Test
    void limitsAndCostsGrowWithTheScale() {
        assertEquals(3500, RULES.getBattleLimit(1));
        assertEquals(OptionalInt.of(5250), RULES.getContractLimit(1));
        assertEquals(OptionalInt.of(10500), RULES.getContractLimit(2));
        assertEquals(1500, RULES.getMaintenance(3));
        assertEquals(600, RULES.getTravelPrice(2));
        assertEquals(900, RULES.getBasePay(2, 90));
    }

    @ParameterizedTest
    @CsvSource({ "1, 3, 0, true", "1, 2, 2, true", "1, 2, 3, false", "1, 4, 0, false", "2, 0, 12, true" })
    void twoUnitsOfInfantryCountAsOne(int scale, int units, int infantry, boolean isAllowed) {
        assertEquals(isAllowed, RULES.isUnitCountAllowed(scale, units, infantry));
    }

    @Test
    void theSideWithTheWeakerPilotsGetsBattleValue() {
        assertEquals(0, MercenaryRules.getAverageHandicap(List.of()));
        assertEquals(8, MercenaryRules.getAverageHandicap(List.of(3, 12)));
        assertEquals(200, RULES.getHandicapBonus(2, 12));
        assertEquals(0, RULES.getHandicapBonus(12, 2));
    }

    @Test
    void theOpposingForceIsAShareOfTheForceThatThePlayerBrings() {
        assertEquals(3750, MercenaryRules.getOpposingForce(5000, 75));
    }

    @ParameterizedTest
    @CsvSource({ "NOTHING_DONE, 2, 0", "UNSUCCESSFUL, 1, 250", "SUCCESSFUL, 2, 1000", "ALL_OBJECTIVES, 1, 750" })
    void combatPayFollowsTheResult(TrackResult result, int scale, int pay) {
        assertEquals(pay, RULES.getCombatPay(result, scale));
    }

    @ParameterizedTest
    @CsvSource({
          // points, reached, objectives and losses of the player; points and reached objectives of the opponent
          "200, 1, 1, 0, 0, 0, ALL_OBJECTIVES", "200, 1, 1, 0, 100, 1, SUCCESSFUL", "200, 1, 1, 0, 200, 1, UNSUCCESSFUL",
          "300, 2, 2, 1, 400, 2, ALL_OBJECTIVES", "200, 1, 2, 0, 100, 1, SUCCESSFUL", "0, 0, 2, 0, 0, 0, NOTHING_DONE",
          "0, 0, 2, 1, 0, 0, UNSUCCESSFUL", "0, 0, 0, 0, 0, 0, NOTHING_DONE" })
    void theResultComparesBothSides(int points, int reached, int objectives, int losses, int opponentPoints,
          int opponentReached, TrackResult result) {
        assertEquals(result, TrackResult.of(new TrackResult.Side(points, reached, objectives, losses),
              new TrackResult.Side(opponentPoints, opponentReached, 2, 0)));
    }

    @Test
    void theOperatorCanSetTheBaseBattleValueAndTheHighestScale() {
        MercenaryRules rules = ChaosRulesTest.rules(Map.of("MercenaryBattleValuePerScale", "4000",
              "MercenaryHighestScale", "5", "MercenaryContractPercent", "0", "MercenaryUnitsPerScale", "0"))
                                     .getMercenaryRules();

        assertEquals(20000, rules.getBattleLimit(5));
        assertEquals(OptionalInt.empty(), rules.getContractLimit(5));
        assertTrue(rules.isUnitCountAllowed(1, 50, 0));
        assertThrows(IllegalArgumentException.class, () -> rules.getBattleLimit(6));
        assertThrows(IllegalArgumentException.class, () -> RULES.getContractLimit(0));
    }

    @Test
    void impossibleRulesAreRefused() {
        assertThrows(IllegalArgumentException.class,
              () -> new MercenaryRules(0, 3, 150, 3, 20, 500, 50, 150, 500, 500, 300));
        assertThrows(IllegalArgumentException.class,
              () -> new MercenaryRules(3500, 0, 150, 3, 20, 500, 50, 150, 500, 500, 300));
    }
}
