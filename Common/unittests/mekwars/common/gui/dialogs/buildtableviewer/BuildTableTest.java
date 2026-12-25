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
package mekwars.common.gui.dialogs.buildtableviewer;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/**
 * Checks which build tables the viewer shows.
 */
class BuildTableTest {
    /** The client always keeps the tables below this folder. */
    private static final Path TABLE = Path.of("data", "buildtables", "standard", "Viewer Test_Light.txt");

    @BeforeEach
    void setUp() throws IOException {
        Files.createDirectories(TABLE.getParent());
        Files.write(TABLE, List.of("Viewer Test_Light", "Wasp WSP-1A,5", "Locust LCT-1V,20"));
    }

    @AfterEach
    void tearDown() throws IOException {
        Files.delete(TABLE);
        BuildTable.setServerTables(List.of());
    }

    private static BuildTable load() {
        BuildTable table = new BuildTable(TABLE.getFileName().toString());
        table.loadTable();
        return table;
    }

    @Test
    void onlyTablesOfTheServerAreUsed() {
        BuildTable.setServerTables(List.of("viewer test_light.txt"));
        assertTrue(load().isUsed());
        assertEquals(2, load().getTable().getRowCount());

        // the file is left over from an earlier visit
        BuildTable.setServerTables(List.of("Common_Light.txt"));
        assertFalse(load().isUsed());
    }
}
