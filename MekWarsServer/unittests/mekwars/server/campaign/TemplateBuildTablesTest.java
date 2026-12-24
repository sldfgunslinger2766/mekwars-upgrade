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
package mekwars.server.campaign;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import org.junit.jupiter.api.Test;

/**
 * Checks the build tables of the server template. A unit that MegaMek does not have would reach players as a useless
 * placeholder.
 */
class TemplateBuildTablesTest {
    private static final Path BUILD_TABLES = Path.of(System.getProperty("mekwars.buildTables"));
    private static final Path UNIT_FILES = Path.of(System.getProperty("mekwars.unitFiles"));

    @Test
    void namesOnlyExistingUnitFiles() throws IOException {
        Set<String> unitFileNames = listFiles(UNIT_FILES).stream()
              .map(path -> path.getFileName().toString())
              .collect(Collectors.toSet());
        List<Path> buildTables = listFiles(BUILD_TABLES).stream()
              .filter(path -> !path.getParent().equals(BUILD_TABLES))
              .toList();
        assertFalse(buildTables.isEmpty());

        List<String> unknownUnits = new ArrayList<>();
        for (Path buildTable : buildTables) {
            for (String line : Files.readAllLines(buildTable)) {
                // each line is a weight, a space, and a unit file or the name of another table
                String entry = line.substring(line.indexOf(' ') + 1).trim();
                boolean isUnitFile = entry.contains(".");
                if (isUnitFile && !unitFileNames.contains(entry)) {
                    unknownUnits.add(BUILD_TABLES.relativize(buildTable) + ": " + entry);
                }
            }
        }
        assertEquals(List.of(), unknownUnits);
    }

    private static List<Path> listFiles(Path directory) throws IOException {
        try (Stream<Path> paths = Files.walk(directory)) {
            return paths.filter(Files::isRegularFile).toList();
        }
    }
}
