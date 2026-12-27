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
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assumptions.assumeFalse;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.CALLS_REAL_METHODS;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import megamek.common.units.BipedMek;
import mekwars.common.util.UnitFileNames;
import mekwars.server.campaign.SUnit;
import mekwars.server.campaign.commands.leader.ResearchUnitCommand;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.MockedStatic;

/** Tests how a leader adds units to the build tables of the faction. Only this test uses the name of the faction. */
class ResearchUnitCommandTest extends CommandTestBase {
    private static final String TABLE = "ResearchTest_Medium.txt";

    private final Path standard = Path.of("data", "buildtables", "standard", TABLE);
    private final Path reward = Path.of("data", "buildtables", "reward", TABLE);

    @BeforeEach
    void createTables() throws IOException {
        campaign.set("BaseResearchCost", 50).set("BaseResearchFlu", 5).set("MaxUnitResearchPoints", 2);
        when(davion.getName()).thenReturn("ResearchTest");
        Files.createDirectories(standard.getParent());
        Files.createDirectories(reward.getParent());
        Files.writeString(standard, "1 Hunchback.mtf\n");
        Files.writeString(reward, "1 Rare.mtf\n");
    }

    @AfterEach
    void deleteTables() throws IOException {
        Files.deleteIfExists(standard);
        Files.deleteIfExists(reward);
    }

    private void research(String unit) {
        BipedMek mek = new BipedMek();
        mek.setChassis("Hunchback");
        mek.setModel("HBK-4G");
        mek.setWeight(50);
        try (MockedStatic<SUnit> units = mockStatic(SUnit.class, CALLS_REAL_METHODS);
              MockedStatic<UnitFileNames> names = mockStatic(UnitFileNames.class)) {
            units.when(() -> SUnit.loadMech(anyString())).thenReturn(mek);
            names.when(() -> UnitFileNames.toFileName(anyString())).thenAnswer(call -> call.getArgument(0));
            names.when(() -> UnitFileNames.toUnitName(anyString())).thenAnswer(call -> call.getArgument(0));
            send(new ResearchUnitCommand(), unit, hanse);
        }
    }

    @Test
    void researchedUnitIsBuiltMoreOften() throws IOException {
        research("Hunchback.mtf");

        verify(hanse).addMoney(-50);
        verify(hanse).addInfluence(-5);
        String table = Files.readString(standard);
        assertTrue(table.lines().anyMatch(line -> line.contains("2") && line.contains("Hunchback.mtf")), table);

        research("Hunchback.mtf");
        assertMessage("researched this unit as much as possible");
        verify(hanse).addMoney(anyInt());
    }

    @Test
    void newUnitIsAdded() throws IOException {
        research("Centurion.mtf");

        String table = Files.readString(standard);
        assertTrue(table.contains("Centurion.mtf") && table.contains("Hunchback.mtf"), table);
    }

    @Test
    void poorLeaderResearchesNothing() throws IOException {
        when(hanse.getInfluence()).thenReturn(4);

        research("Centurion.mtf");

        verify(hanse, never()).addMoney(anyInt());
        assertFalse(Files.readString(standard).contains("Centurion"));
    }

    // The next test shows an error in the program. It expects the right behavior and is to be enabled with the fix.

    @Test
    void rewardTableKeepsItsUnits() throws IOException {
        research("Centurion.mtf");

        String table = Files.readString(reward);
        assertTrue(table.contains("Rare.mtf"), table);
        assertEquals(1, table.lines().filter(line -> line.contains("Centurion.mtf")).count());
    }

    @Test
    void tableOfAllFactionsStaysAsItIs() throws IOException {
        Path common = Path.of("data", "buildtables", "standard", "Common_Medium.txt");
        assumeFalse(Files.exists(common));
        Files.delete(standard);
        Files.writeString(common, "1 Omega.mtf\n");
        try {
            research("Centurion.mtf");

            assertEquals("1 Omega.mtf\n", Files.readString(common));
            String table = Files.readString(standard);
            assertTrue(table.contains("Omega.mtf") && table.contains("Centurion.mtf"), table);
        } finally {
            Files.delete(common);
        }
    }
}
