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

import static mekwars.common.chaos.ForceAdvantage.FREE_SUPPORT;
import static mekwars.common.chaos.ForceAdvantage.NONE;
import static mekwars.common.chaos.ForceAdvantage.SKILLED_PILOTS;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Map;

import megamek.common.units.BipedMek;
import megamek.common.units.Crew;
import megamek.common.units.CrewType;
import megamek.common.units.Entity;
import mekwars.common.chaos.ForceRules.Limit;
import mekwars.common.chaos.ForceRules.Price;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

/** Tests the size of forces that are bought by BV, and the advantages of both sides. */
class ForceRulesTest {
    private static final ForceRules STAR = ChaosRulesTest.rules(Map.of()).getForceRules();

    /** The first two lines are the example of the book, Battle of Tukayyid, p. 24. */
    @ParameterizedTest
    @CsvSource({ "2654, 2, 3, 0, 4459", "2654, 2, 3, 1, 3503", "1000, 4, 5, 0, 1000", "1000, 3, 4, 1, 1000",
                 "1000, 8, 8, 0, 640", "1000, 8, 8, 1, 640", "1000, 7, 7, 3, 640" })
    void pilotsCostAsIfTheyWereWorse(int battleValue, int gunnery, int piloting, int steps, int price) {
        assertEquals(price, ForcePrice.getPrice(battleValue, gunnery, piloting, steps));
    }

    @Test
    void theUnitKeepsItsPilotAndOtherPartsOfItsValue() {
        Entity entity = new BipedMek();
        entity.setWeight(50);
        for (int location = 0; location < entity.locations(); location++) {
            entity.initializeInternal(12, location);
            entity.initializeArmor(20, location);
        }
        entity.setCrew(new Crew(CrewType.SINGLE));
        int ordinary = entity.calculateBattleValue();
        entity.getCrew().setGunnery(3, 0);
        entity.getCrew().setPiloting(4, 0);
        int veteran = entity.calculateBattleValue();
        assertTrue(veteran > ordinary, ordinary + " " + veteran);

        assertEquals(ordinary + 70, ForcePrice.getPrice(entity, veteran + 70, 1));
        assertEquals(veteran + 70, ForcePrice.getPrice(entity, veteran + 70, 0));

        assertEquals(3, entity.getCrew().getGunnery(0));
        assertEquals(4, entity.getCrew().getPiloting(0));
    }

    @Test
    void eachAdvantageIsForItsSide() {
        assertEquals(1, STAR.getPilotSteps(SKILLED_PILOTS));
        assertEquals(0, STAR.getPilotSteps(FREE_SUPPORT));
        assertEquals(40_000, STAR.getBudget(NONE).total());
        assertEquals(40_000, STAR.getBudget(SKILLED_PILOTS).total());
        assertEquals(46_000, STAR.getBudget(FREE_SUPPORT).total());
    }

    @ParameterizedTest
    @CsvSource({ "Binary, 92000, 3960", "Trinary, 138000, 5940" })
    void largerForcesHaveMoreSupport(String size, int budget, int battle) {
        ForceRules rules = ChaosRulesTest.rules(Map.of("ChaosForceSize", size)).getForceRules();

        assertEquals(budget, rules.getBudget(FREE_SUPPORT).total());
        assertEquals(battle, rules.getBattleLimit(FREE_SUPPORT, budget, 33).addition());
    }

    @Test
    void theAttackerDecidesHowMuchTheDefenderCanBring() {
        Limit clan = STAR.getBattleLimit(SKILLED_PILOTS, 40_000, 33);
        assertEquals(new Limit(13_200, 0), clan);
        assertEquals(new Limit(13_200, 1980), STAR.getOpposingLimit(FREE_SUPPORT, 13_200, clan, 100));
        assertEquals(new Limit(7500, 1980), STAR.getOpposingLimit(FREE_SUPPORT, 10_000, clan, 75));
    }

    @Test
    void supportOfTheAttackerDoesNotHelpTheDefender() {
        // also the larger budget does not count, because it is the same advantage
        Limit comStar = STAR.getBattleLimit(FREE_SUPPORT, 46_000, 33);
        assertEquals(new Limit(13_200, 1980), comStar);
        assertEquals(new Limit(13_200, 0), STAR.getOpposingLimit(SKILLED_PILOTS, 15_180, comStar, 100));
        assertEquals(new Limit(12_000, 0), STAR.getOpposingLimit(SKILLED_PILOTS, 12_000, comStar, 100));
    }

    @Test
    void theAdditionCanBeOnlyForVehiclesAndInfantry() {
        ForceRules allUnits = ChaosRulesTest.rules(Map.of("ChaosSupportUnitsOnly", "false")).getForceRules();
        Limit limit = new Limit(13_200, 1980);

        assertTrue(allUnits.isAllowed(new Price(15_180, 0), limit));
        assertFalse(allUnits.isAllowed(new Price(15_180, 1), limit));
        assertFalse(STAR.isAllowed(new Price(13_201, 0), limit));
        assertTrue(STAR.isAllowed(new Price(13_200, 1980), limit));
        assertTrue(STAR.isAllowed(new Price(0, 15_180), limit));
    }

    @Test
    void impossibleRulesAreRefused() {
        assertThrows(IllegalArgumentException.class, () -> new ForceRules(0, 1, 12, 500, 165, false));
        assertThrows(IllegalArgumentException.class, () -> new ForceRules(40_000, -1, 12, 500, 165, false));
    }
}
