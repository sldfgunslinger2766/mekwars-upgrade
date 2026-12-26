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

package mekwars.common.campaign.operations;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.ArrayList;
import java.util.List;
import java.util.Properties;

import megamek.common.units.BipedMek;
import megamek.common.units.Entity;
import mekwars.common.campaign.operations.HiddenUnitsLimit.Type;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

/** Tests how many units may be hidden. */
class HiddenUnitsLimitTest {
    /** Units with the battle values 1000, 500, 2000 and 500, together 4000 */
    private static List<Entity> createArmy(boolean... hidden) {
        int[] battleValues = { 1000, 500, 2000, 500 };
        List<Entity> army = new ArrayList<>();
        for (int index = 0; index < battleValues.length; index++) {
            Entity unit = new BipedMek();
            unit.setUseManualBV(true);
            unit.setManualBV(battleValues[index]);
            unit.setId(index);
            unit.setHidden(hidden[index]);
            army.add(unit);
        }
        return army;
    }

    private static String findExcessIds(Type type, int value, boolean... hidden) {
        StringBuilder ids = new StringBuilder();
        for (Entity unit : new HiddenUnitsLimit(type, value).findExcess(createArmy(hidden))) {
            ids.append(unit.getId());
        }
        return ids.toString();
    }

    @ParameterizedTest
    @CsvSource({ "NONE, 0, ''", "PERCENT_OF_UNITS, 100, ''", "PERCENT_OF_UNITS, 50, 23", "PERCENT_OF_UNITS, 74, 23",
                 "PERCENT_OF_UNITS, 0, 0123", "UNITS, 1, 123", "UNITS, 9, ''", "PERCENT_OF_BATTLE_VALUE, 50, 2",
                 "PERCENT_OF_BATTLE_VALUE, 25, 123", "BATTLE_VALUE, 1500, 23", "BATTLE_VALUE, 999, 023",
                 "BATTLE_VALUE, 4000, ''" })
    void limitsUnitsAndBattleValue(Type type, int value, String excess) {
        assertEquals(excess, findExcessIds(type, value, true, true, true, true));
    }

    @Test
    void visibleUnitsOnlyCountForTheArmy() {
        assertEquals("", findExcessIds(Type.PERCENT_OF_UNITS, 50, false, true, false, true));
        assertEquals("", findExcessIds(Type.UNITS, 0, false, false, false, false));
    }

    @Test
    void survivesTheMessage() {
        HiddenUnitsLimit limit = new HiddenUnitsLimit(Type.BATTLE_VALUE, 2500);
        assertEquals("HUL|4|2500", limit.toMessage());
        assertEquals(limit, HiddenUnitsLimit.parse("4|2500"));
    }

    @ParameterizedTest
    @CsvSource({ "''", "1", "9|5", "-1|5", "x|y", "1|2|3" })
    void ignoresInvalidMessages(String message) {
        assertEquals(HiddenUnitsLimit.UNLIMITED, HiddenUnitsLimit.parse(message));
    }

    @Test
    void readsTheOperation() {
        Properties settings = new Properties();
        assertEquals(HiddenUnitsLimit.UNLIMITED,
              HiddenUnitsLimit.of(new Operation("Raid", new DefaultOperation(), settings)));
        settings.setProperty("HiddenUnitsLimitType", "3");
        settings.setProperty("HiddenUnitsLimit", "2");
        assertEquals(new HiddenUnitsLimit(Type.UNITS, 2),
              HiddenUnitsLimit.of(new Operation("Raid", new DefaultOperation(), settings)));
    }
}
