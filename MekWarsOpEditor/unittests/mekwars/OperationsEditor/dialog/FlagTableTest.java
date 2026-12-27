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

package mekwars.OperationsEditor.dialog;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.Set;

import mekwars.common.flags.FlagSet;
import org.junit.jupiter.api.Test;

/** Tests how the flags of an operation are read into the table of the editor and written back. */
class FlagTableTest {
    private static Set<String> entries(String flags) {
        return Set.of(flags.split("\\$"));
    }

    @Test
    void playerFlagsSurviveARoundTrip() {
        FlagTable table = new FlagTable(null, FlagSet.FLAG_TYPE_PLAYER);

        table.importFlagString("VETERAN#true$ROOKIE#false$");

        assertEquals(2, table.getRowCount());
        assertEquals(entries("VETERAN#true$ROOKIE#false$"), entries(table.exportFlagString()));
    }

    @Test
    void resultFlagsKeepWhoTheyApplyTo() {
        FlagTable table = new FlagTable(null, FlagSet.FLAG_TYPE_RESULTS);
        String flags = "A#true#0#$B#true#1#$C#false#2#$D#true#3#$";

        table.importFlagString(flags);

        assertEquals(entries(flags), entries(table.exportFlagString()));
    }

    @Test
    void aTableWithoutFlagsGivesAnEmptyText() {
        FlagTable table = new FlagTable(null, FlagSet.FLAG_TYPE_RESULTS);
        table.importFlagString("");
        assertEquals("", table.exportFlagString());

        table.importFlagString("A#true#3#$");
        table.clear();

        assertEquals("", table.exportFlagString());
    }
}
