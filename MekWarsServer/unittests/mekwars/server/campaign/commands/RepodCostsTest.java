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

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockConstruction;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.spy;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.Hashtable;
import java.util.List;
import java.util.Map;

import megamek.common.units.BipedMek;
import mekwars.common.Unit;
import mekwars.common.util.UnitComponents;
import mekwars.server.campaign.BuildTable;
import mekwars.server.campaign.SUnit;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.MockedConstruction;
import org.mockito.MockedStatic;

/** Tests that a player pays the extra costs of a variant that the offer has shown. */
class RepodCostsTest extends CommandTestBase {
    private static final String FILE = "Orion Prime.mtf";

    private static BipedMek orion(String model) {
        BipedMek mek = new BipedMek();
        mek.setChassis("Orion");
        mek.setClanChassisName("Hunter");
        mek.setModel(model);
        return mek;
    }

    private static void prepareVariant(SUnit variant) {
        BipedMek mek = orion("Prime");
        when(variant.getEntity()).thenReturn(mek);
        when(variant.isOmni()).thenReturn(true);
        when(variant.getType()).thenReturn(Unit.MEK);
        when(variant.getWeightClass()).thenReturn(Unit.HEAVY);
        when(variant.getModelName()).thenReturn("Orion Prime");
        when(variant.getVerboseModelName()).thenReturn("Orion Prime (4/5)");
    }

    @ParameterizedTest
    @ValueSource(strings = {"Orion (Hunter) Prime", "Orion Prime", FILE})
    void extraCostsAreShownAndCharged(String name) {
        campaign.set("RepodUsesFactory", false).set("UseCommonTableForRepod", false).set("RandomRepodOnly", false)
              .set("UsePartsRepair", false).set("DoesRepodCost", true).set("RepodUsesComp", true)
              .set("RepodCostHeavy", 10).set("RepodCompHeavy", 3).set("RepodFluHeavy", 2);
        doReturn(new Hashtable<>(Map.of(name, "5$4$1"))).when(campaign.main()).getOmniVariantMods();
        SUnit unit = giveUnit(hanse);
        BipedMek present = orion("A");
        when(unit.getEntity()).thenReturn(present);
        when(unit.isOmni()).thenReturn(true);
        UnitComponents parts = mock(UnitComponents.class);
        when(parts.canRepoUnit(any(), any())).thenReturn("");
        when(hanse.getUnitParts()).thenReturn(parts);
        when(davion.getPP(Unit.HEAVY, Unit.MEK)).thenReturn(100);
        when(davion.addPP(Unit.HEAVY, Unit.MEK, -7, false)).thenReturn("");

        try (MockedStatic<BuildTable> tables = mockStatic(BuildTable.class);
              MockedConstruction<SUnit> units = mockConstruction(SUnit.class,
                    (variant, context) -> prepareVariant(variant))) {
            tables.when(() -> BuildTable.getFileName(anyString(), anyString(), anyString(), anyInt()))
                  .thenReturn("Davion_Heavy.txt");
            tables.when(() -> BuildTable.readUnitFiles(any())).thenReturn(List.of(FILE));

            send(new RepodCommand(), String.valueOf(UNIT), hanse);
            assertMessage("RUD|5|" + FILE + "#15$7$3#");

            send(new RepodCommand(), UNIT + "#" + FILE, hanse);
        }

        verify(hanse).addMoney(-15);
        verify(hanse).addInfluence(-3);
        verify(davion).addPP(Unit.HEAVY, Unit.MEK, -7, false);
    }

    @Test
    void clientLearnsWhichPartsAreLeft() {
        campaign.set("RepodUsesFactory", false).set("UseCommonTableForRepod", false).set("RandomRepodOnly", false)
              .set("UsePartsRepair", true).set("DoesRepodCost", false);
        doReturn(new Hashtable<>()).when(campaign.main()).getOmniVariantMods();
        SUnit unit = giveUnit(hanse);
        BipedMek present = orion("A");
        when(unit.getEntity()).thenReturn(present);
        when(unit.isOmni()).thenReturn(true);
        UnitComponents parts = spy(new UnitComponents());
        parts.add("Heat Sink", 3);
        doReturn("").when(parts).canRepoUnit(any(), any());
        doReturn(true).when(parts).repoUnit(any(), any());
        when(hanse.getUnitParts()).thenReturn(parts);

        try (MockedStatic<BuildTable> tables = mockStatic(BuildTable.class);
              MockedConstruction<SUnit> units = mockConstruction(SUnit.class,
                    (variant, context) -> prepareVariant(variant))) {
            tables.when(() -> BuildTable.getFileName(anyString(), anyString(), anyString(), anyInt()))
                  .thenReturn("Davion_Heavy.txt");
            tables.when(() -> BuildTable.readUnitFiles(any())).thenReturn(List.of(FILE));

            send(new RepodCommand(), UNIT + "#" + FILE, hanse);
        }

        assertMessage("PL|RPPC|Heat Sink|3|");
    }
}
