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
import java.util.OptionalInt;

import mekwars.common.chaos.PriceRules.Crew;
import mekwars.common.chaos.PriceRules.Experience;
import mekwars.common.chaos.PriceRules.Ware;
import mekwars.common.chaos.RepairRules.UnitKind;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

/** Tests the prices of units and personnel with the default settings of both systems. */
class PriceRulesTest {
    private static final PriceRules CHAOS = ChaosRulesTest.rules(Map.of()).getWarchestPrices();
    private static final PriceRules MERCENARIES = ChaosRulesTest.rules(Map.of()).getMercenaryPrices();

    @ParameterizedTest
    @CsvSource({
          // kind, tonnage, suits, BV, Clan, introductory, buying and selling in the Chaos Campaign
          "MEK, 50, 0, 1041, false, true, 500, 250", "MEK, 50, 0, 1041, false, false, 1000, 500",
          "MEK, 50, 0, 1041, true, false, 2000, 1000", "VEHICLE, 50, 0, 1041, false, true, 250, 125",
          "BATTLE_ARMOR, 4, 5, 1041, true, false, 500, 250", "PROTOMEK, 5, 0, 1041, true, false, 50, 25",
          "INFANTRY, 3, 0, 1041, false, true, 0, 0" })
    void unitsCostTheirTonnageOrTheirBattleValue(UnitKind kind, double tonnage, int suits, int battleValue,
          boolean isClan, boolean isIntroductory, int buying, int selling) {
        Ware unit = new Ware(kind, tonnage, suits, battleValue, isClan, isIntroductory);

        assertEquals(buying, CHAOS.getBuyingPrice(unit));
        assertEquals(selling, CHAOS.getSellingPrice(unit, true));
        assertEquals(1041, MERCENARIES.getBuyingPrice(unit));
        assertEquals(520, MERCENARIES.getSellingPrice(unit, true));
    }

    @Test
    void mercenariesSellAndSalvageByBattleValue() {
        Ware flea = new Ware(UnitKind.MEK, 20, 0, 826, false, false);
        Ware many = new Ware(UnitKind.MEK, 100, 0, 3000, false, false);

        assertEquals(413, MERCENARIES.getSellingPrice(flea, true));
        assertEquals(206, MERCENARIES.getSellingPrice(flea, false));
        assertEquals(289, MERCENARIES.getSalvageShare(flea, 70));
        assertEquals(750, MERCENARIES.getSalvageShare(many, 50));
        assertEquals(375, MERCENARIES.getSalvageShare(many, 25));
    }

    @ParameterizedTest
    @CsvSource({
          // personnel, troopers, experience, Clan, price in the Chaos Campaign, price for mercenaries
          "MEK_PILOT, 0, GREEN, false, 100, 100", "MEK_PILOT, 0, REGULAR, false, 200, 100",
          "MEK_PILOT, 0, REGULAR, true, 400, 100", "FIGHTER_PILOT, 0, VETERAN, false, 150, -1",
          "VEHICLE_CREW, 0, GREEN, false, 200, 100", "BATTLE_ARMOR, 4, GREEN, false, 25, 80",
          "JUMP_INFANTRY, 21, GREEN, false, 300, 100" })
    void personnelIsPaidByExperience(Crew crew, int troopers, Experience experience, boolean isClan, int chaosPrice,
          int mercenaryPrice) {
        assertEquals(OptionalInt.of(chaosPrice), CHAOS.getHiringPrice(crew, troopers, experience, isClan));
        assertEquals((mercenaryPrice < 0) ? OptionalInt.empty() : OptionalInt.of(mercenaryPrice),
              MERCENARIES.getHiringPrice(crew, troopers, experience, isClan));
    }

    @ParameterizedTest
    @CsvSource({ "MEK_PILOT, 2, false, 60, 60", "MEK_PILOT, 2, true, 120, 60", "VEHICLE_CREW, 1, false, 60, 30",
                 "FOOT_INFANTRY, 7, false, 140, 70", "BATTLE_ARMOR, 0, false, 0, 0" })
    void woundsAreHealed(Crew crew, int wounds, boolean isClan, int chaosPrice, int mercenaryPrice) {
        assertEquals(chaosPrice, CHAOS.getHealingPrice(crew, wounds, isClan));
        assertEquals(mercenaryPrice, MERCENARIES.getHealingPrice(crew, wounds, isClan));
    }

    @Test
    void omniUnitsAreReconfigured() {
        assertEquals(19, CHAOS.getReconfigurePrice(75, false));
        assertEquals(38, CHAOS.getReconfigurePrice(75, true));
        assertEquals(38, MERCENARIES.getReconfigurePrice(75, true));
    }
}
