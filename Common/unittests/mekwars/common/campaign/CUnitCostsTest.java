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

package mekwars.common.campaign;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.util.HashMap;
import java.util.Map;

import mekwars.common.House;
import mekwars.common.Unit;
import mekwars.common.campaign.clientutils.protocol.IClient;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

/** Tests the prices that the client shows, and the pay of the technicians. */
class CUnitCostsTest {
    private final IClient client = mock(IClient.class);
    private final Map<String, String> settings = new HashMap<>();
    private final House house = new House(1);

    @BeforeEach
    void createSettings() {
        when(client.getServerConfigs(anyString())).thenAnswer(call -> settings.getOrDefault(call.getArgument(0), "-1"));
    }

    @Test
    void priceAddsTheModifierOfTheFaction() {
        settings.put("HeavyPrice", "1000");
        settings.put("HeavyInf", "50");
        settings.put("HeavyPP", "20");
        settings.put("LightVehiclePrice", "100");
        house.setHouseUnitPriceMod(Unit.MEK, Unit.HEAVY, -100);
        house.setHouseUnitFluMod(Unit.MEK, Unit.HEAVY, 5);
        house.setHouseUnitComponentMod(Unit.MEK, Unit.HEAVY, -30);
        house.setHouseUnitPriceMod(Unit.VEHICLE, Unit.LIGHT, 10);

        assertEquals(900, CUnit.getPriceForUnit(client, Unit.HEAVY, Unit.MEK, house));
        assertEquals(55, CUnit.getInfluenceForUnit(client, Unit.HEAVY, Unit.MEK, house));
        assertEquals(0, CUnit.getPPForUnit(client, Unit.HEAVY, Unit.MEK, house), "never below 0");
        assertEquals(110, CUnit.getPriceForUnit(client, Unit.LIGHT, Unit.VEHICLE, house));
    }

    @ParameterizedTest(name = "{0} technicians cost {1}")
    @CsvSource({ "0, 0", "1, 10", "3, 60", "5, 150", "7, 250" })
    void eachTechnicianCostsMoreUpToTheCeiling(int technicians, int pay) {
        settings.put("AdditivePerTech", "10");
        settings.put("AdditiveCostCeiling", "50");
        CPlayer player = new CPlayer(client);

        player.setTechnicians(technicians);

        assertEquals(pay, player.getTechCost());
    }
}
