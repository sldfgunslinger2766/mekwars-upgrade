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

package mekwars.client;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.CALLS_REAL_METHODS;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.when;

import java.text.NumberFormat;

import megamek.common.CriticalSlot;
import megamek.common.units.Entity;
import megamek.common.units.Mek;
import mekwars.common.Planet;
import mekwars.common.campaign.CUnit;
import mekwars.common.util.UnitUtils;
import org.junit.jupiter.api.Disabled;
import org.junit.jupiter.api.Test;
import org.mockito.MockedStatic;

/** Tests the money texts and repair estimates of the client. */
class MWClientCampaignTest {
    private final MWClient client = ClientFixture.client();

    private void currency(String money, String flu) {
        doReturn(money).when(client).getServerConfigs("MoneyShortName");
        doReturn("Credits").when(client).getServerConfigs("MoneyLongName");
        doReturn(flu).when(client).getServerConfigs("FluShortName");
        doReturn("Influence").when(client).getServerConfigs("FluLongName");
    }

    @Test
    void moneyNamesFollowTheAmount() {
        currency("CB", "inf");

        assertEquals("1CB", client.moneyOrFluMessage(true, true, 1));
        assertEquals("2CBs", client.moneyOrFluMessage(true, true, 2));
        assertEquals("1 Credit", client.moneyOrFluMessage(true, false, 1));
        assertEquals("2 Credits", client.moneyOrFluMessage(true, false, 2));
        assertEquals("+3CBs", client.moneyOrFluMessage(true, true, 3, true));
        assertEquals("3inf", client.moneyOrFluMessage(false, true, 3));
        assertEquals("3 Influence", client.moneyOrFluMessage(false, false, 3));
        assertEquals(NumberFormat.getInstance().format(12000) + "CBs", client.moneyOrFluMessage(true, true, 12000));
    }

    @Test
    void negativeTwoGivesOnlyThePluralNameForMenus() {
        currency("CB", "inf");

        assertEquals("CBs", client.moneyOrFluMessage(true, true, -2));
    }

    @Test
    void planetsWithoutOwnMinimumUseTheOneOfTheServer() {
        doReturn("25").when(client).getServerConfigs("MinPlanetOwnerShip");
        Planet planet = mock(Planet.class);

        when(planet.getMinPlanetOwnerShip()).thenReturn(-1);
        assertEquals(25, client.getMinPlanetOwnerShip(planet));

        when(planet.getMinPlanetOwnerShip()).thenReturn(40);
        assertEquals(40, client.getMinPlanetOwnerShip(planet));
    }

    private Mek damagedMek(CriticalSlot... centerTorso) {
        Mek unit = mock(Mek.class);
        when(unit.locations()).thenReturn(8);
        when(unit.getNumberOfCriticalSlots(Mek.LOC_CENTER_TORSO)).thenReturn(centerTorso.length);
        for (int slot = 0; slot < centerTorso.length; slot++) {
            when(unit.getCritical(Mek.LOC_CENTER_TORSO, slot)).thenReturn(centerTorso[slot]);
        }
        return unit;
    }

    private static CriticalSlot destroyed(int system) {
        CriticalSlot slot = new CriticalSlot(CriticalSlot.TYPE_SYSTEM, system);
        slot.setDestroyed(true);
        return slot;
    }

    @Test
    void laborCostsCountTheWorkPlusEachDamagedCrit() {
        doReturn("10").when(client).getServerConfigs(anyString());
        Mek unit = damagedMek(destroyed(Mek.SYSTEM_GYRO), destroyed(Mek.SYSTEM_GYRO));

        assertEquals(30, client.getTechLaborCosts(unit, UnitUtils.TECH_REG));
    }

    @Test
    void laborCostsCountDamagedArmorAndStructure() {
        doReturn("10").when(client).getServerConfigs(anyString());
        Entity unit = mock(Entity.class);
        when(unit.locations()).thenReturn(1);
        when(unit.getOArmor(0, false)).thenReturn(9);
        when(unit.getOInternal(0)).thenReturn(3);

        assertEquals(30, client.getTechLaborCosts(unit, UnitUtils.TECH_REG));
    }

    @Test
    @Disabled("Bug: damaged engines replace the count of the other damaged crits instead of adding to it")
    void laborCostsOfADamagedEngineAddToTheOtherCrits() {
        doReturn("10").when(client).getServerConfigs(anyString());
        Mek unit = damagedMek(destroyed(Mek.SYSTEM_GYRO), destroyed(Mek.SYSTEM_ENGINE));

        // one gyro crit, one engine slot, and the work itself
        assertEquals(30, client.getTechLaborCosts(unit, UnitUtils.TECH_REG));
    }

    private Entity centerTorsoUnit(int frontDamage, int rearDamage) {
        Entity unit = mock(Entity.class);
        when(unit.locations()).thenReturn(Mek.LOC_CENTER_TORSO + 1);
        when(unit.getOArmor(Mek.LOC_CENTER_TORSO, false)).thenReturn(20);
        when(unit.getArmor(Mek.LOC_CENTER_TORSO, false)).thenReturn(20 - frontDamage);
        when(unit.getOArmor(Mek.LOC_CENTER_TORSO, true)).thenReturn(8);
        when(unit.getArmor(Mek.LOC_CENTER_TORSO, true)).thenReturn(8 - rearDamage);
        return unit;
    }

    private double repairCosts(Entity unit) {
        doReturn("0").when(client).getServerConfigs(anyString());
        try (MockedStatic<CUnit> costs = mockStatic(CUnit.class, CALLS_REAL_METHODS)) {
            costs.when(() -> CUnit.getArmorCost(any(), any(), anyInt())).thenReturn(10.0);
            return client.getTotalRepairCosts(unit);
        }
    }

    @Test
    void repairCostsChargeEachMissingPointOfFrontArmor() {
        assertEquals(50.0, repairCosts(centerTorsoUnit(5, 0)));
    }

    @Test
    @Disabled("Bug: rear armor is charged with the number of missing front armor points")
    void repairCostsChargeEachMissingPointOfRearArmor() {
        assertEquals(30.0, repairCosts(centerTorsoUnit(0, 3)));
    }

    @Test
    void undamagedUnitsCostNothingToRepair() {
        assertEquals(0.0, repairCosts(centerTorsoUnit(0, 0)));
    }
}
