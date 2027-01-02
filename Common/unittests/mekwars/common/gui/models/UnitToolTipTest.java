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

package mekwars.common.gui.models;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.RETURNS_DEEP_STUBS;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.when;

import java.util.List;

import megamek.common.equipment.AmmoMounted;
import megamek.common.units.Entity;
import mekwars.common.Unit;
import mekwars.common.campaign.CUnit;
import mekwars.common.campaign.clientutils.protocol.IClient;
import mekwars.common.gui.ClientTheme;
import mekwars.common.gui.panels.CHQPanel;
import mekwars.common.util.UnitUtils;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.mockito.MockedStatic;

/** Tests what the tooltip of a unit says about its damage. */
class UnitToolTipTest {
    private final CHQPanel headquarters = mock(CHQPanel.class, RETURNS_DEEP_STUBS);
    private final CUnit unit = mock(CUnit.class);
    private final Entity entity = mock(Entity.class);

    @BeforeAll
    static void useTheme() {
        ClientTheme.apply("com.formdev.flatlaf.FlatLightLaf");
    }

    @BeforeEach
    void createUnit() {
        IClient client = mock(IClient.class, RETURNS_DEEP_STUBS);
        when(client.getServerConfigs(anyString())).thenReturn("false");
        when(client.getConfigParam(anyString())).thenReturn("false");
        when(headquarters.getClient()).thenReturn(client);
        when(unit.getEntity()).thenReturn(entity);
        when(unit.getType()).thenReturn(Unit.VEHICLE);
        when(unit.getModelName()).thenReturn("Manticore");
        when(unit.getTargetSystemTypeDesc()).thenReturn("Standard");
        when(unit.getProducer()).thenReturn("Factory");
        when(unit.hasVacantPilot()).thenReturn(true);
        when(entity.getWeightClassName()).thenReturn("Heavy");
        when(entity.getMovementModeAsString()).thenReturn("Tracked");
        when(entity.getArmorRemainingPercent()).thenReturn(0.254);
        when(entity.getInternalRemainingPercent()).thenReturn(-1.0);
    }

    @ParameterizedTest
    @CsvSource({ "NONE, false", "ARMOR, true", "STRUCTURE, true", "CRIPPLED, true", "DESTROYED, true" })
    void damageIsShownWithWhatRemains(DamageLevel damage, boolean hasLosses) {
        when(headquarters.isKeepingDamage()).thenReturn(true);

        String text = build(damage);
        assertTrue(text.contains("Damage"), text);
        assertEquals(hasLosses, text.contains("Armor 25 %, structure 100 %"), text);
    }

    @ParameterizedTest
    @CsvSource("CRIPPLED")
    void campaignWithoutDamageDoesNotShowIt(DamageLevel damage) {
        assertEquals(-1, build(damage).indexOf("Damage"));
    }

    @Test
    void ammunitionIsCountedForEachBin() {
        AmmoMounted bin = mock(AmmoMounted.class, RETURNS_DEEP_STUBS);
        when(bin.getType().getShortName()).thenReturn("SRM 6 Ammo");
        when(bin.getType().getShots()).thenReturn(15);
        when(bin.getUsableShotsLeft()).thenReturn(12);
        when(bin.getLocation()).thenReturn(1);
        when(entity.getLocationAbbr(1)).thenReturn("RT");
        when(entity.getAmmo()).thenReturn(List.of(bin));
        assertEquals(-1, build(DamageLevel.NONE).indexOf("SRM 6 Ammo"), "The short tooltip has no list");

        when(headquarters.getClient().getConfig().isParam("EXPANDEDUNITTOOLTIP")).thenReturn(true);
        String text = build(DamageLevel.NONE);
        assertTrue(text.contains("SRM 6 Ammo"), text);
        assertTrue(text.contains("12 of 15"), text);
    }

    private String build(DamageLevel damage) {
        try (MockedStatic<DamageLevel> levels = mockStatic(DamageLevel.class);
              MockedStatic<UnitUtils> ammo = mockStatic(UnitUtils.class)) {
            levels.when(() -> DamageLevel.find(any())).thenReturn(damage);
            ammo.when(() -> UnitUtils.hasAllAmmo(any())).thenReturn(true);
            return new UnitToolTip(headquarters, unit, null).build();
        }
    }
}
