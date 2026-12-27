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

package mekwars.server.campaign.commands;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.EnumSet;
import java.util.HashMap;
import java.util.Map;

import megamek.common.equipment.AmmoMounted;
import megamek.common.equipment.AmmoType;
import megamek.common.equipment.EquipmentType;
import megamek.common.units.BipedMek;
import megamek.common.units.Mek;
import mekwars.common.util.UnitComponents;
import mekwars.server.campaign.SUnit;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/** Tests changing and refilling the ammunition of a unit, which has a half-empty bin of ten rounds. */
class AmmoCommandTest extends CommandTestBase {
    private final Map<String, Integer> parts = new HashMap<>();
    private AmmoType ammo;
    private AmmoMounted bin;

    @BeforeEach
    void createUnit() throws Exception {
        EquipmentType.initializeTypes();
        ammo = (AmmoType) EquipmentType.get("IS Ammo AC/10");
        BipedMek mek = new BipedMek();
        mek.setWeight(50);
        bin = (AmmoMounted) mek.addEquipment(ammo, Mek.LOC_LEFT_TORSO);
        bin.setShotsLeft(5);
        SUnit unit = giveUnit(hanse);
        when(unit.getEntity()).thenReturn(mek);
        when(unit.getEntityAmmo(any(), anyString())).thenReturn(ammo);
        when(davion.getBannedAmmo()).thenReturn(EnumSet.noneOf(AmmoType.Munitions.class));
        doReturn(EnumSet.noneOf(AmmoType.Munitions.class)).when(campaign.main()).getServerBannedAmmo();
        doReturn(2.0).when(campaign.main()).getAmmoCost(anyString());
        campaign.set("UsePartsRepair", false);

        UnitComponents store = mock(UnitComponents.class);
        when(hanse.getUnitParts()).thenReturn(store);
        doAnswer(call -> parts.merge(call.getArgument(0), call.getArgument(1), Integer::sum)).when(store)
              .add(anyString(), anyInt());
        doAnswer(call -> parts.merge(call.getArgument(0), call.getArgument(1), Integer::sum)).when(hanse)
              .updatePartsCache(anyString(), anyInt());
        when(hanse.getPartsAmount(anyString()))
              .thenAnswer(call -> parts.getOrDefault(call.<String>getArgument(0), 0));
    }

    private void refill(String confirmation) {
        send(new SetUnitAmmoCommand(), "5#0#0#Standard#10#false" + confirmation, hanse);
    }

    @Test
    void missingRoundsArePaidAfterAConfirmation() {
        refill("");
        assertMessage("will charge you");
        verify(hanse, never()).addMoney(anyInt());

        refill("#CONFIRM");
        verify(hanse).addMoney(-10);
        assertEquals(10, bin.getUsableShotsLeft());
    }

    @Test
    void poorPlayerGetsNoAmmunition() {
        when(hanse.getMoney()).thenReturn(9);

        refill("#CONFIRM");

        assertEquals(5, bin.getUsableShotsLeft());
        verify(hanse, never()).addMoney(anyInt());
    }

    @Test
    void ammunitionIsDumped() {
        send(new SetUnitAmmoCommand(), "5#0#0#Standard#0#false", hanse);

        assertEquals(0, bin.getUsableShotsLeft());
    }

    // The next test shows an error in the program. It expects the right behavior and is to be enabled with the fix.

    @Test
    void roundsAreNotMultiplied() {
        campaign.set("UsePartsRepair", true);
        parts.put(ammo.getInternalName(), 20);

        refill("");

        assertEquals(10, bin.getUsableShotsLeft());
        assertEquals(15, parts.get(ammo.getInternalName()));
    }

    @Test
    void roundsOfASlotAreNotMultiplied() {
        campaign.set("UsePartsRepair", true);
        parts.put(ammo.getInternalName(), 20);
        int slot = 0;
        while (hanse.getUnit(UNIT).getEntity().getCritical(Mek.LOC_LEFT_TORSO, slot) == null) {
            slot++;
        }

        send(new SetUnitAmmoByCritCommand(), "5#" + Mek.LOC_LEFT_TORSO + "#" + slot + "#0#Standard#10", hanse);

        assertEquals(10, bin.getUsableShotsLeft());
        assertEquals(15, parts.get(ammo.getInternalName()));
    }
}
