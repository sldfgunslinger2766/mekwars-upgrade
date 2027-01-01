/*
 * Copyright (C) 2027 The MegaMek Team. All Rights Reserved.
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
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;

import mekwars.common.Unit;
import mekwars.common.chaos.StartForceRules.Limit;
import mekwars.common.chaos.StartForceRules.Line;
import mekwars.common.chaos.StartForceRules.StartUnit;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

/** Tests the limits for the force at the start of a campaign. */
class StartForceRulesTest {
    private final Map<String, String> settings = new HashMap<>(Map.of("CampaignSystem", "ChaosCampaign"));

    private StartForceRules getRules(boolean isClan) {
        Map<String, String> values = new HashMap<>();
        for (ChaosSetting setting : ChaosSetting.values()) {
            values.put(setting.getKey(), settings.getOrDefault(setting.getKey(), setting.getDefaultValue()));
        }
        return new ChaosRules(values::get).getStartForceRules(isClan);
    }

    private static StartUnit mek(int weightClass, String chassis, String model) {
        return new StartUnit(Unit.MEK, weightClass, chassis, model, 20 + (25 * weightClass), 500 * (weightClass + 1), false);
    }

    private static final List<StartUnit> LANCE = List.of(mek(Unit.LIGHT, "Locust", "LCT-1V"),
          mek(Unit.HEAVY, "Archer", "ARC-2R"), mek(Unit.HEAVY, "Archer", "ARC-2S"), mek(Unit.ASSAULT, "Atlas", "AS7-D"));

    @Test
    void byDefaultOnlyTheNumberAndTheOwnTablesCount() {
        List<Line> lines = getRules(false).getLines(LANCE);

        assertEquals(List.of(new Line(Limit.UNITS, 0, 4, 12), new Line(Limit.OTHER_TABLES, 0, 0, 0)), lines);
        assertEquals(15, getRules(true).getLines(LANCE).getFirst().allowed());
        assertTrue(getRules(false).getBroken(LANCE).isEmpty());
    }

    @ParameterizedTest
    @CsvSource(delimiter = '|', value = {
          // setting | value | limit, index, used
          "StartForceUnits | 3, 15 | UNITS | 0 | 4", "StartForceBattleValue | 5499, -1 | BATTLE_VALUE | 0 | 5500",
          "StartForceTonnage | 254, -1 | TONNAGE | 0 | 255", "StartForceUnitBattleValue | 1999, -1 | UNIT_BATTLE_VALUE | 0 | 2000",
          "StartForceUnitTonnage | 80, -1 | UNIT_TONNAGE | 0 | 95", "StartForceSameChassis | 1, -1 | SAME_CHASSIS | 0 | 2",
          "StartForceMostInnerSphere | -1, -1, -1, 0 | MOST_OF_WEIGHT | 3 | 1",
          "StartForceTypesInnerSphere | 3, 0, 0, 0, 0, 0 | MOST_OF_TYPE | 0 | 4" })
    void aLimitIsExceeded(String setting, String value, Limit limit, int index, int used) {
        settings.put(setting, value);

        List<Line> exceeded = getRules(false).getExceeded(LANCE);

        assertEquals(1, exceeded.size());
        assertEquals(limit, exceeded.getFirst().limit());
        assertEquals(index, exceeded.getFirst().index());
        assertEquals(used, exceeded.getFirst().used());
        assertTrue(getRules(true).getExceeded(LANCE).isEmpty());
    }

    @Test
    void variantsAndChassisAreCountedApart() {
        settings.put("StartForceSameVariant", "1, 1");
        assertTrue(getRules(false).getExceeded(LANCE).isEmpty());

        List<StartUnit> force = new ArrayList<>(LANCE);
        force.add(mek(Unit.HEAVY, "archer", "arc-2r"));

        assertEquals(Limit.SAME_VARIANT, getRules(false).getExceeded(force).getFirst().limit());
    }

    /** A player who has not taken everything yet can still take more. */
    @Test
    void missingUnitsOnlyPreventTheStart() {
        settings.put("StartForceLeastInnerSphere", "2, 0, 0, 0");

        assertTrue(getRules(false).getExceeded(LANCE).isEmpty());
        List<Line> broken = getRules(false).getBroken(LANCE);
        assertEquals(List.of(new Line(Limit.LEAST_OF_WEIGHT, Unit.LIGHT, 1, 2)), broken);
        assertEquals("Light units needed: 1 of at least 2", StartForceText.describe(broken));
    }

    @Test
    void unitsOfOtherFactionsAreCounted() {
        StartUnit foreign = new StartUnit(Unit.VEHICLE, Unit.LIGHT, "Scorpion", "", 25, 300, true);
        assertFalse(getRules(false).getExceeded(List.of(foreign)).isEmpty());

        settings.put("StartForceOtherTables", "1, 0");
        assertTrue(getRules(false).getExceeded(List.of(foreign)).isEmpty());
    }

    @Test
    void theStateGoesBothWays() {
        StartForceState state = StartForceState.open().with(12).with(7).without(99);

        assertEquals("open:7,12", state.toText());
        assertEquals(state, StartForceState.parse(state.toText()));
        assertEquals(Set.of(7), state.without(12).fromOthers());
        assertEquals(StartForceState.CLOSED, StartForceState.parse(StartForceState.CLOSED.toText()));
        assertThrows(IllegalArgumentException.class, () -> StartForceState.parse("open:x"));
    }

    @Test
    void classicCampaignsHaveNoStartForce() {
        assertFalse(new ChaosRules(key -> key.equals("StartForce") ? "true" : "Classic").hasStartForce());
    }
}
