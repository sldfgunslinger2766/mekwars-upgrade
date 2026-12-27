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

package mekwars.server.campaign.operations.validation;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.util.Vector;

import mekwars.common.Unit;
import mekwars.common.campaign.operations.Operation;
import mekwars.server.campaign.SArmy;
import mekwars.server.campaign.SUnit;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Disabled;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

/** Tests the difference of battle values between the units of an army, and the limits of operations on it. */
class BVSpreadTest {
    private final SArmy army = mock(SArmy.class);
    private final Vector<Unit> units = new Vector<>();
    private final Operation operation = mock(Operation.class);

    @BeforeEach
    void setUp() {
        when(army.getUnits()).thenReturn(units);
        for (String counted : new String[] {"SupportUnits", "Inf", "Vehs", "Aeros", "Protos"}) {
            when(operation.getBooleanValue("Count" + counted + "ForSpread")).thenReturn(true);
        }
    }

    private SUnit unit(int type, int baseBV, int matchBV) {
        SUnit unit = mock(SUnit.class);
        when(unit.getType()).thenReturn(type);
        when(unit.getBaseBV()).thenReturn(baseBV);
        when(unit.getBVForMatch()).thenReturn(matchBV);
        units.add(unit);
        return unit;
    }

    private void twoMeks(int first, int second) {
        unit(Unit.MEK, first, first);
        unit(Unit.MEK, second, second);
    }

    @ParameterizedTest
    @CsvSource({"false, 700, 1500", "true, 1000, 1200"})
    void pilotsCountUnlessTheyAreIgnored(boolean ignorePilot, int min, int max) {
        unit(Unit.MEK, 1000, 1500);
        unit(Unit.MEK, 1200, 700);

        assertEquals(min, BVSpreadCalculator.calcMin(army, true, true, true, true, true, ignorePilot));
        assertEquals(max, BVSpreadCalculator.calcMax(army, true, true, true, true, true, ignorePilot));
    }

    @ParameterizedTest
    @CsvSource({"Vehs, " + Unit.VEHICLE, "Inf, " + Unit.INFANTRY, "Inf, " + Unit.BATTLEARMOR,
          "Protos, " + Unit.PROTOMEK, "Aeros, " + Unit.AERO})
    void unitsOfATypeThatIsNotCountedAreLeftOut(String counted, int type) {
        twoMeks(1000, 1100);
        unit(type, 100, 100);
        when(operation.getBooleanValue("Count" + counted + "ForSpread")).thenReturn(false);
        StandardBVSpreadValidator validator = new StandardBVSpreadValidator(0, 100);

        assertTrue(validator.validate(army, operation));
        assertEquals(100, validator.getSpread());
    }

    @Test
    void supportUnitsAreLeftOutIfNotCounted() {
        twoMeks(1000, 1100);
        when(unit(Unit.MEK, 100, 100).isSupportUnit()).thenReturn(true);
        when(operation.getBooleanValue("CountSupportUnitsForSpread")).thenReturn(false);

        StandardBVSpreadValidator validator = new StandardBVSpreadValidator(0, 100);

        assertTrue(validator.validate(army, operation));
    }

    @ParameterizedTest
    @CsvSource({"99, " + I_SpreadValidator.ERROR_SPREAD_TOO_SMALL, "100, " + I_SpreadValidator.ERROR_NONE,
          "300, " + I_SpreadValidator.ERROR_NONE, "301, " + I_SpreadValidator.ERROR_SPREAD_TOO_LARGE})
    void spreadMustBeBetweenTheLimitsInclusive(int spread, int error) {
        twoMeks(1000, 1000 + spread);
        StandardBVSpreadValidator validator = new StandardBVSpreadValidator(100, 300);

        assertEquals(error == I_SpreadValidator.ERROR_NONE, validator.validate(army, operation));
        assertEquals(error, validator.getError());
    }

    @Test
    @Disabled("Bug: an army without units that count has a spread of -99999 and is rejected as too small")
    void armyWithoutCountedUnitsHasNoSpreadToReject() {
        unit(Unit.INFANTRY, 100, 100);
        when(operation.getBooleanValue("CountInfForSpread")).thenReturn(false);

        assertTrue(new StandardBVSpreadValidator(0, 500).validate(army, operation));
    }

    @Test
    void percentageSpreadWithoutPercentageAllowsTheBaseValue() {
        twoMeks(1000, 1200);
        when(army.getBV()).thenReturn(2200);

        assertTrue(new PercentBVSpreadValidator(200, 0).validate(army, operation));
        assertFalse(new PercentBVSpreadValidator(199, 0).validate(army, operation));
    }

    @Test
    @Disabled("Bug: the percentage of the BV spread is used as a factor, so 10 % allows ten times the army BV")
    void percentageSpreadAllowsThatShareOfTheArmyOnTopOfTheBase() {
        twoMeks(1000, 1400);
        when(army.getBV()).thenReturn(2400);
        // base 100 plus 10 % of 2400
        PercentBVSpreadValidator validator = new PercentBVSpreadValidator(100, 10);

        assertFalse(validator.validate(army, operation));
        assertEquals(340, validator.getMaxAllowed());
    }
}
