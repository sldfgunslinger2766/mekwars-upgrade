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

package mekwars.common;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.HashMap;
import java.util.Map;

import org.junit.jupiter.api.Test;

/** Tests the settings that let factions build units without a factory. */
class BuildingWithoutFactoryTest {
    private final Map<String, String> settings = new HashMap<>(Map.of("UseMek", "true", "UseInfantry", "true",
          "UseAero", "false"));

    @Test
    void eachTypeHasItsOwnSetting() {
        assertEquals("BuildInfantryWithoutFactory", BuildingWithoutFactory.getSetting(Unit.INFANTRY));
        assertFalse(isAllowed(Unit.INFANTRY, Unit.LIGHT));

        settings.put("BuildInfantryWithoutFactory", "true");

        assertTrue(isAllowed(Unit.INFANTRY, Unit.LIGHT));
        assertFalse(isAllowed(Unit.MEK, Unit.LIGHT));
    }

    @Test
    void oneSettingIsForAllTypesInUse() {
        settings.put(BuildingWithoutFactory.ALL_TYPES, "true");

        assertTrue(isAllowed(Unit.INFANTRY, Unit.ASSAULT));
        assertTrue(isAllowed(Unit.MEK, Unit.ASSAULT));
        assertFalse(isAllowed(Unit.AERO, Unit.LIGHT), "the server does not use it");
    }

    @Test
    void infantryCanBeOnlyLight() {
        settings.put(BuildingWithoutFactory.ALL_TYPES, "true");
        settings.put("UseOnlyLightInfantry", "true");

        assertTrue(isAllowed(Unit.INFANTRY, Unit.LIGHT));
        assertFalse(isAllowed(Unit.INFANTRY, Unit.MEDIUM));
        assertTrue(isAllowed(Unit.MEK, Unit.MEDIUM));
    }

    private boolean isAllowed(int unitType, int weightClass) {
        return BuildingWithoutFactory.isAllowed(unitType, weightClass, settings::get);
    }
}
