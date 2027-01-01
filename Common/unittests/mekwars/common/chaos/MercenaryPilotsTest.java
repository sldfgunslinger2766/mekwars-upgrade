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

import java.util.List;
import java.util.Map;
import java.util.Optional;

import mekwars.common.chaos.NamedPilotRules.Field;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.EnumSource;

/** Tests both kinds of pilots with the values of the books. */
class MercenaryPilotsTest {
    private static final NamedPilotRules NAMED = ChaosRulesTest.rules(Map.of()).getNamedPilotRules();
    private static final PilotTrainingRules HINTERLANDS = ChaosRulesTest.rules(Map.of()).getMercenaryTraining();

    @ParameterizedTest
    @EnumSource(MercenaryPilots.class)
    void theChoiceIsFoundByItsName(MercenaryPilots pilots) {
        assertEquals(Optional.of(pilots), MercenaryPilots.find(pilots.getKey()));
        assertEquals(Optional.empty(), MercenaryPilots.find("other"));
    }

    @ParameterizedTest
    @CsvSource({ "8, 50, 25", "6, 50, 25", "5, 100, 50", "4, 200, 100", "3, 400, 200", "2, 800, 500", "1, 1000, 750" })
    void trainingInHinterlandsGetsDearerWithEachStep(int skill, int gunnery, int piloting) {
        assertEquals(gunnery, HINTERLANDS.getGunneryPrice(skill, true));
        assertEquals(piloting, HINTERLANDS.getPilotingPrice(skill, true));
        assertEquals(2 * gunnery, HINTERLANDS.getGunneryPrice(skill, false));
    }

    @Test
    void trainingInCampaignOperationsAlwaysCostsTheSame() {
        PilotTrainingRules rules = ChaosRulesTest.rules(Map.of()).getWarchestTraining();

        assertEquals(200, rules.getGunneryPrice(4, true));
        assertEquals(200, rules.getGunneryPrice(1, true));
        assertEquals(450, rules.getPilotingPrice(5, false));
        assertEquals(0, rules.getAdvanceBonus(0, 50));
    }

    @Test
    void theBestSkillCannotBeImproved() {
        assertThrows(IllegalArgumentException.class, () -> HINTERLANDS.getGunneryPrice(0, true));
    }

    @ParameterizedTest
    @CsvSource({ "0, 2, 0", "0, 3, 60", "4, 10, 240", "10, 4, 0" })
    void theSideWithFewerAdvancesGetsBattleValue(int own, int opponent, int bonus) {
        assertEquals(bonus, HINTERLANDS.getAdvanceBonus(own, opponent));
    }

    @ParameterizedTest
    @CsvSource({ "GUNNERY, 0, 4", "GUNNERY, 299, 4", "GUNNERY, 300, 3", "GUNNERY, 9999, 0", "PILOTING, 0, 5",
                 "PILOTING, 200, 3", "PILOTING, 1200, 1", "EDGE, 0, 1", "EDGE, 120, 3", "EDGE, 1100, 10" })
    void namedPilotsImproveWithTheirPoints(Field field, int supportPoints, int value) {
        assertEquals(value, NAMED.getValue(field, supportPoints));
    }

    @Test
    void theHandicapOfANamedPilotAddsUpTheHighestLevelOfEachField() {
        assertEquals(0, NAMED.getHandicap(Map.of()));
        assertEquals(5, NAMED.getHandicap(Map.of(Field.EDGE, 120)));
        assertEquals(28 + 4 + 2, NAMED.getHandicap(Map.of(Field.GUNNERY, 800, Field.PILOTING, 100, Field.EDGE, 60)));
    }

    @ParameterizedTest
    @CsvSource({ "180, 250, 1, 3, 60", "500, 250, 1, 3, 66", "500, 500, 2, 2, 100", "150, 100, 1, 1, 100",
                 "200, 100, 1, 2, 50", "100, 250, 1, 0, 0", "-5, 250, 1, 2, 0" })
    void namedPilotsShareAPartOfTheCombatPay(int offered, int pay, int scale, int pilots, int share) {
        assertEquals(share, NAMED.getShare(offered, pay, scale, pilots));
    }

    @Test
    void impossibleRulesAreRefused() {
        List<Integer> prices = List.of(100);
        List<Integer> none = List.of();
        Map<Field, List<NamedPilotRules.Level>> noLevels = Map.of();

        assertThrows(IllegalArgumentException.class, () -> new PilotTrainingRules(prices, none, 200, 2, true, 2, 60,
              TrainingLimit.NONE));
        assertThrows(IllegalArgumentException.class, () -> new PilotTrainingRules(prices, prices, 200, 0, true, 2, 60,
              TrainingLimit.NONE));
        assertThrows(IllegalArgumentException.class, () -> new PilotTrainingRules(prices, prices, -1, 2, true, 2, 60,
              TrainingLimit.NONE));
        assertThrows(IllegalArgumentException.class, () -> new NamedPilotRules(4, 150, 200, 100, 20, noLevels));
    }
}
