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
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import mekwars.common.util.BuildTableFile;
import mekwars.common.util.BuildTableLine;
import org.junit.jupiter.api.Test;

/**
 * Checks the build tables of the server template. A unit that MegaMek does not have would reach players as a useless
 * placeholder.
 */
class TemplateBuildTablesTest {
    private static final Path BUILD_TABLES = Path.of(System.getProperty("mekwars.buildTables"));
    private static final Path UNIT_FILES = Path.of(System.getProperty("mekwars.unitFiles"));

    private static final Pattern MEK_NAME = Pattern.compile("(?im)^(chassis|clanname|model):[ \\t]*(.*?)[ \\t]*$");
    private static final Pattern OTHER_NAME = Pattern.compile("(?i)<(Name|Model)>\\s*(.*?)\\s*</");

    @Test
    void namesOnlyExistingUnitsAndTables() throws IOException {
        Set<String> unitNames = listFiles(UNIT_FILES).parallelStream()
              .map(TemplateBuildTablesTest::readUnitName)
              .collect(Collectors.toSet());
        List<Path> buildTables = listFiles(BUILD_TABLES).stream()
              .filter(path -> !path.getParent().equals(BUILD_TABLES))
              .toList();
        assertFalse(buildTables.isEmpty());

        List<String> mistakes = new ArrayList<>();
        for (Path buildTable : buildTables) {
            BuildTableFile table = BuildTableFile.read(buildTable);
            String shownName = BUILD_TABLES.relativize(buildTable).toString();
            if (!table.isRat() || table.lines().isEmpty() || !table.problems().isEmpty()) {
                mistakes.add(shownName + ": " + table.problems());
            }
            String suffix = BuildTableFile.getClassSuffix(BuildTableFile.getTitle(buildTable));
            for (BuildTableLine line : table.lines()) {
                boolean isKnown = line.isTable()
                                        ? Files.exists(buildTable.resolveSibling(line.name() + suffix + ".txt"))
                                        : unitNames.contains(line.name());
                if (!isKnown) {
                    mistakes.add(shownName + ": " + line.name());
                }
            }
        }
        assertEquals(List.of(), mistakes);
    }

    /** @return the chassis, the other name of a Clan unit in parentheses and the model, as in MegaMek */
    private static String readUnitName(Path file) {
        try {
            String text = new String(Files.readAllBytes(file), StandardCharsets.UTF_8);
            Pattern pattern = file.toString().endsWith(".mtf") ? MEK_NAME : OTHER_NAME;
            Map<String, String> parts = new HashMap<>();
            pattern.matcher(text).results()
                  .forEach(match -> parts.putIfAbsent(match.group(1).toLowerCase(Locale.ROOT), match.group(2)));
            String chassis = parts.getOrDefault("chassis", parts.getOrDefault("name", ""));
            String clanName = parts.getOrDefault("clanname", "");
            String fullChassis = clanName.isEmpty() ? chassis : "%s (%s)".formatted(chassis, clanName);
            return (fullChassis + " " + parts.getOrDefault("model", "")).strip();
        } catch (IOException exception) {
            throw new UncheckedIOException(exception);
        }
    }

    private static List<Path> listFiles(Path directory) throws IOException {
        try (Stream<Path> paths = Files.walk(directory)) {
            return paths.filter(Files::isRegularFile).toList();
        }
    }
}
