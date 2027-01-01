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

import java.util.Map;

import mekwars.common.chaos.RepairRules.AmmoLevel;
import mekwars.common.chaos.RepairRules.Condition;
import mekwars.common.chaos.RepairRules.DamagedUnit;
import mekwars.common.chaos.RepairRules.UnitKind;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

/** Tests the prices of repairs and ammunition with the default settings of both systems. */
class RepairRulesTest {
    private static final RepairRules CHAOS = ChaosRulesTest.rules(Map.of()).getWarchestRepairs();
    private static final RepairRules MERCENARIES = ChaosRulesTest.rules(Map.of()).getMercenaryRepairs();

    @ParameterizedTest
    @CsvSource({
          // kind, tonnage, suits, Clan, armor, other damage, price in the Chaos Campaign, price for mercenaries
          "MEK, 50, 0, false, false, INTACT, 0, 0", "MEK, 55, 0, false, true, INTACT, 55, 28",
          "MEK, 50, 0, false, true, DAMAGED, 150, 100", "MEK, 50, 0, false, false, DAMAGED, 100, 100",
          "MEK, 50, 0, false, true, CRIPPLED, 150, 150", "MEK, 50, 0, true, true, DESTROYED, 300, 375",
          "VEHICLE, 50, 0, false, true, INTACT, 25, 13", "VEHICLE, 50, 0, true, true, DAMAGED, 150, 75",
          "BATTLE_ARMOR, 4, 3, false, true, INTACT, 8, 1", "BATTLE_ARMOR, 4, 4, false, true, DESTROYED, 10, 10",
          "INFANTRY, 3, 0, false, true, DAMAGED, 0, 0", "PROTOMEK, 5, 0, true, true, INTACT, 50, 4", "PROTOMEK, 5, 0, false, true, DAMAGED, 25, 10" })
    void thePriceFollowsTheKindOfDamage(UnitKind kind, double tonnage, int suits, boolean isClan, boolean isArmorDamaged,
          Condition condition, int chaosPrice, int mercenaryPrice) {
        DamagedUnit unit = new DamagedUnit(kind, tonnage, suits, isClan, isArmorDamaged, condition);

        assertEquals(chaosPrice, CHAOS.getRepairPrice(unit));
        assertEquals(mercenaryPrice, MERCENARIES.getRepairPrice(unit));
    }

    @Test
    void ammunitionIsPaidByTheUnitOrByTheTon() {
        Map<AmmoLevel, Integer> bins = Map.of(AmmoLevel.STANDARD, 3, AmmoLevel.ADVANCED, 1);

        assertEquals(50, CHAOS.getRearmPrice(bins));
        assertEquals(130, MERCENARIES.getRearmPrice(bins));
        assertEquals(5, CHAOS.getRearmPrice(Map.of(AmmoLevel.INTRODUCTORY, 2, AmmoLevel.ADVANCED, 0)));
        assertEquals(0, MERCENARIES.getRearmPrice(Map.of()));
    }
}
