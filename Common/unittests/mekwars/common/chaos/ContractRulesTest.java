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

import java.util.Map;

import mekwars.common.chaos.ContractRules.CommandRights;
import mekwars.common.chaos.ContractRules.Problem;
import mekwars.common.chaos.ContractRules.Result;
import mekwars.common.chaos.ContractRules.Term;
import mekwars.common.chaos.ContractRules.Terms;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

/** Tests the steps of contracts and the negotiation with the default settings. */
class ContractRulesTest {
    private static final ContractRules RULES = ChaosRulesTest.rules(Map.of()).getContractRules();
    private static final Map<Term, Integer> OFFER = steps(4, 11, 6, 8, 7);

    private static Map<Term, Integer> steps(int basePay, int command, int salvage, int support, int transport) {
        return Map.of(Term.BASE_PAY, basePay, Term.COMMAND, command, Term.SALVAGE, salvage, Term.SUPPORT, support,
              Term.TRANSPORT, transport);
    }

    @ParameterizedTest
    @CsvSource({
          // Scale, Reputation, wanted steps, used Reputation, exchanges
          "1, 0, 4, 11, 6, 8, 7, 0, 0", "1, 1, 5, 11, 6, 8, 7, 1, 0",
          // command rights fall by three steps to the next possible one, which pays for one step
          "1, 0, 5, 8, 6, 8, 7, 0, 1", "2, 1, 6, 8, 6, 8, 7, 1, 1",
          // two exchanges at most, even if more is given up
          "2, 1, 6, 7, 5, 9, 7, 1, 2",
          // giving up without asking for anything
          "1, 0, 4, 3, 6, 8, 7, 0, 0" })
    void possibleNegotiations(int scale, int reputation, int basePay, int command, int salvage, int support,
          int transport, int used, int exchanges) {
        assertEquals(new Result(used, exchanges, null),
              RULES.negotiate(scale, reputation, OFFER, steps(basePay, command, salvage, support, transport)));
    }

    @ParameterizedTest
    @CsvSource({ "1, 9, 6, 11, 6, 8, 7, TOO_MANY_STEPS", "1, 0, 5, 11, 6, 8, 7, NOT_ENOUGH_REPUTATION",
                 "1, -4, 5, 11, 6, 8, 7, NOT_ENOUGH_REPUTATION",
                 // one step each of two terms is not enough for an exchange
                 "1, 0, 5, 11, 5, 7, 7, NOT_ENOUGH_REPUTATION",
                 // only two points of Reputation count at Scale 1
                 "1, 9, 5, 11, 7, 9, 7, NOT_ENOUGH_REPUTATION",
                 "1, 9, 4, 10, 6, 8, 7, NO_SUCH_STEP", "9, 9, 4, 11, 6, 8, 10, NO_SUCH_STEP",
                 "9, 9, 0, 11, 6, 8, 7, NO_SUCH_STEP" })
    void impossibleNegotiations(int scale, int reputation, int basePay, int command, int salvage, int support,
          int transport, Problem problem) {
        assertEquals(problem,
              RULES.negotiate(scale, reputation, OFFER, steps(basePay, command, salvage, support, transport)).problem());
    }

    @Test
    void stepsBecomeTerms() {
        assertEquals(new Terms(70, CommandRights.INDEPENDENT, 30, true, 100, 0, 50), RULES.getTerms(OFFER));
        assertEquals(new Terms(200, CommandRights.INTEGRATED, 25, false, 100, 75, 0),
              RULES.getTerms(steps(17, 3, 3, 14, 5)));
        assertEquals(new Terms(50, CommandRights.HOUSE, 0, true, 0, 0, 100), RULES.getTerms(steps(1, 7, 1, 1, 9)));
        Map<Term, Integer> impossible = steps(1, 1, 1, 1, 1);
        assertThrows(IllegalArgumentException.class, () -> RULES.getTerms(impossible));
    }

    @Test
    void theOperatorCanChangeTheSteps() {
        ContractRules rules = ChaosRulesTest.rules(Map.of("ContractSalvageSteps", "5, Exchange",
              "NegotiationStepsPerScale", "2")).getContractRules();

        assertTrue(rules.negotiate(1, 2, steps(4, 11, 2, 8, 7), steps(6, 11, 2, 8, 7)).isPossible());
        assertEquals(5, rules.getTerms(steps(4, 11, 1, 8, 7)).salvage());
    }
}
