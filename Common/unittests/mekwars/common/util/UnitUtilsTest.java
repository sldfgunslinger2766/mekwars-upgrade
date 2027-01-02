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

package mekwars.common.util;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.io.File;
import java.util.List;

import megamek.common.TechConstants;
import megamek.common.equipment.AmmoMounted;
import megamek.common.equipment.AmmoType;
import megamek.common.equipment.EquipmentType;
import megamek.common.loaders.MekFileParser;
import megamek.common.units.Entity;
import megamek.common.units.Mek;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

/** Tests the rules for technicians, tech levels, and finding damage. */
class UnitUtilsTest {
    @BeforeAll
    static void initializeEquipment() {
        EquipmentType.initializeTypes();
    }

    @ParameterizedTest(name = "{0}: roll {1}")
    @CsvSource({ "green, 9", "reg, 7", "Veteran, 6", "elite, 5", "pilot, 4", "nonsense, 9" })
    void betterTechniciansNeedLowerRolls(String name, int roll) {
        assertEquals(roll, UnitUtils.techBaseRoll(UnitUtils.techType(name)));
    }

    @ParameterizedTest(name = "{0}: {1} in the settings, {2} for players")
    @CsvSource({ "0, Green, Green", "1, Reg, Regular", "2, Vet, Veteran", "3, Elite, Elite", "4, '', Pilot" })
    void techniciansHaveOneNameInTheSettingsAndOneForPlayers(int tech, String setting, String description) {
        assertEquals(setting, UnitUtils.techConfigName(tech));
        assertEquals(description, UnitUtils.techDescription(tech));
    }

    @ParameterizedTest(name = "part {0} for faction {1}: {2}")
    @CsvSource({ "0, 0, true", "1, 0, false", "0, 1, true", "3, 1, false", "1, 3, true", "2, 0, false",
                 "0, 2, false" })
    void factionsUseOnlyTheirTechnology(String part, String faction, boolean allowed) {
        int[] levels = { TechConstants.T_INTRO_BOX_SET, TechConstants.T_IS_TW_NON_BOX, TechConstants.T_CLAN_TW,
                         TechConstants.T_IS_ADVANCED };

        assertEquals(allowed,
              UnitUtils.isSameTech(levels[Integer.parseInt(part)], levels[Integer.parseInt(faction)]));
    }

    @Test
    void damageIsFound() throws Exception {
        Entity atlas = new MekFileParser(new File("data/mekfiles/meks/3039u/Atlas AS7-D.mtf")).getEntity();
        assertFalse(UnitUtils.hasArmorDamage(atlas));
        assertFalse(UnitUtils.hasISDamage(atlas));
        assertFalse(UnitUtils.hasCriticalDamage(atlas));

        atlas.setArmor(1, Mek.LOC_CENTER_TORSO, true);
        atlas.setInternal(1, Mek.LOC_LEFT_LEG);
        atlas.getCritical(Mek.LOC_HEAD, 0).setDestroyed(true);

        assertTrue(UnitUtils.hasArmorDamage(atlas));
        assertTrue(UnitUtils.hasISDamage(atlas));
        assertTrue(UnitUtils.hasCriticalDamage(atlas));
        assertFalse(UnitUtils.isRepairing(atlas));
    }

    @ParameterizedTest
    @CsvSource({ "0, 10, 10, true", "0, 10, 9, false", "0, 10, 0, false", "40, 10, 40, true", "40, 10, 10, false" })
    void binIsFullWithAllItsShots(int ownCount, int normalCount, int shotsLeft, boolean isFull) {
        AmmoType type = mock(AmmoType.class);
        when(type.getShots()).thenReturn(normalCount);
        AmmoMounted bin = mock(AmmoMounted.class);
        when(bin.getType()).thenReturn(type);
        when(bin.getOriginalShots()).thenReturn(ownCount);
        when(bin.getUsableShotsLeft()).thenReturn(shotsLeft);
        Entity unit = mock(Entity.class);
        when(unit.getAmmo()).thenReturn(List.of(bin));

        assertEquals(isFull, UnitUtils.hasAllAmmo(unit));
        assertEquals(!isFull && (shotsLeft > 0), UnitUtils.hasLowAmmo(unit));
    }
}
