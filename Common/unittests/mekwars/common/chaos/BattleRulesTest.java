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

import java.util.HashMap;
import java.util.Map;

import mekwars.common.chaos.BattleRules.Objective;
import mekwars.common.chaos.BattleRules.Outcome;
import mekwars.common.chaos.BattleRules.Share;
import org.junit.jupiter.api.Test;

/** Tests what battles cost and pay in warchest points. */
class BattleRulesTest {
    private static final BattleRules RULES =
          new BattleRules(200, 150, 100, 10, new Share(80, 50), new Share(60, 75), 40, 100);

    @Test
    void eachReachedObjectivePays() {
        assertEquals(Map.of(Objective.WIN, 100, Objective.DESTROY, 80, Objective.KEEP, 60, Objective.BUILDINGS, 40),
              RULES.getRewards(new Outcome(true, 1000, 250, 3000, 1500, true), 100));
        // one BV too few for both shares
        assertEquals(Map.of(Objective.LOSS, 10), RULES.getRewards(new Outcome(false, 1000, 251, 3000, 1499, false), 100));
    }

    @Test
    void aSideWithoutUnitsReachesNoShare() {
        assertEquals(Map.of(Objective.WIN, 100), RULES.getRewards(new Outcome(true, 0, 0, 0, 0, false), 100));
    }

    @Test
    void aPartOfTheRewardsIsRoundedDown() {
        Outcome defeat = new Outcome(false, 1000, 0, 1000, 0, false);
        assertEquals(Map.of(Objective.LOSS, 3, Objective.KEEP, 19), RULES.getRewards(defeat, 33));
        assertEquals(Map.of(), RULES.getRewards(defeat, 0));
    }

    @Test
    void anOperationCanReplaceTheSettingsOfTheServer() {
        Map<String, String> settings = new HashMap<>();
        ChaosRules rules = new ChaosRules(settings::get);
        Map<String, Integer> operation = new HashMap<>();

        BattleRules server = rules.getBattleRules(name -> operation.getOrDefault(name, -1));
        assertEquals(new BattleRules(200, 200, 100, 0, new Share(100, 50), new Share(100, 50), 100, 100), server);

        operation.put("AttackerCostWarchest", 50);
        operation.put("WarchestWinReward", 0);
        operation.put("WarchestDestroyPercent", 80);
        BattleRules own = rules.getBattleRules(name -> operation.getOrDefault(name, -1));
        assertEquals(new BattleRules(50, 50, 0, 0, new Share(100, 80), new Share(100, 50), 100, 100), own);

        settings.put("ChaosBothSidesPay", "false");
        assertEquals(0, rules.getBattleRules(name -> operation.getOrDefault(name, -1)).defenderCost());
        operation.put("DefenderCostWarchest", 30);
        assertEquals(30, rules.getBattleRules(name -> operation.getOrDefault(name, -1)).defenderCost());
    }
}
