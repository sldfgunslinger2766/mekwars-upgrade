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

import java.util.List;

import mekwars.common.gui.dialogs.buildtableviewer.BuildTableEntry;
import org.junit.jupiter.api.Test;

/**
 * Checks that build tables are read correctly in both kinds of syntax.
 */
class BuildTableFileTest {
    @Test
    void readsOldSyntax() {
        BuildTableFile table = BuildTableFile.parse("Rare_Light",
              List.of("5 Locust  LCT-1V.mtf", "", "50 Common", "0 Wasp WSP-1A.mtf", "  2 Foot Platoon.blk "));
        assertFalse(table.isRat());
        assertEquals(List.of(), table.problems());
        assertEquals(List.of(new BuildTableLine(5, "Locust LCT-1V.mtf", false),
              new BuildTableLine(50, "Common", true),
              new BuildTableLine(2, "Foot Platoon.blk", false)), table.lines());
        assertEquals(57, table.totalWeight());
    }

    @Test
    void lastOfRepeatedOldEntriesCounts() {
        BuildTableFile table = BuildTableFile.parse("Rare_Light", List.of("5 Wasp WSP-1A.mtf", "2 Wasp WSP-1A.mtf"));
        assertEquals(List.of(new BuildTableLine(2, "Wasp WSP-1A.mtf", false)), table.lines());
        assertEquals(1, table.problems().size());
    }

    @Test
    void readsSyntaxOfMegaMek() {
        BuildTableFile table = BuildTableFile.parse("Kurita_HeavyVehicle",
              List.of("# a comment", "Kurita_HeavyVehicle", "Bulldog Medium Tank, 5", "", "@Common_HeavyVehicle,50",
                    "Mk. II Tank,3", "Bulldog Medium Tank,1"));
        assertTrue(table.isRat());
        assertEquals(List.of(), table.problems());
        assertEquals(List.of(new BuildTableLine(6, "Bulldog Medium Tank", false),
              new BuildTableLine(50, "Common", true),
              new BuildTableLine(3, "Mk. II Tank", false)), table.lines());
    }

    @Test
    void reportsMistakes() {
        BuildTableFile table = BuildTableFile.parse("Kurita_Heavy",
              List.of("Archer ARC-2R,5", "@Common_Light,3", "Thunderbolt TDR-5S"));
        assertTrue(table.isRat());
        assertEquals(3, table.problems().size());
        assertEquals(8, table.totalWeight());
    }

    @Test
    void writesWhatItReads() {
        List<BuildTableLine> lines = List.of(new BuildTableLine(5, "Locust LCT-1V", false),
              new BuildTableLine(50, "Common", true));
        List<String> rat = BuildTableFile.toRat("Kurita_Light", lines);
        assertEquals(List.of("Kurita_Light", "Locust LCT-1V,5", "@Common_Light,50"), rat);
        assertEquals(lines, BuildTableFile.parse("Kurita_Light", rat).lines());
    }

    @Test
    void findsClassOfTable() {
        assertEquals("_Light", BuildTableFile.getClassSuffix("Clan Smoke Jaguar_Light"));
        assertEquals("_MediumBattleArmor", BuildTableFile.getClassSuffix("Free_Light_Company_MediumBattleArmor"));
        assertEquals("_Light", BuildTableFile.getClassSuffix("Kurita_Light_ORIGINAL"));
        assertEquals("_Light", BuildTableFile.getClassSuffix("Welfare"));
    }

    @Test
    void viewerShowsNoExtensions() {
        assertEquals("Wasp WSP-1A", new BuildTableEntry(BuildTableEntry.ENTRY_TYPE_UNIT, 1, "Wasp WSP-1A.mtf").getDescription());
        assertEquals("Foot Platoon", new BuildTableEntry(BuildTableEntry.ENTRY_TYPE_UNIT, 1, "Foot Platoon.blk").getDescription());
        assertEquals("Mk. II Tank", new BuildTableEntry(BuildTableEntry.ENTRY_TYPE_UNIT, 1, "Mk. II Tank").getDescription());
        assertEquals("Common", new BuildTableEntry(BuildTableEntry.ENTRY_TYPE_TABLE, 1, "Common").getDescription());
    }
}
