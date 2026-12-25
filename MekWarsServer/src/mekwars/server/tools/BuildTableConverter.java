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
package mekwars.server.tools;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.stream.Stream;

import mekwars.common.util.BuildTableFile;
import mekwars.common.util.BuildTableLine;
import mekwars.common.util.UnitFileNames;

/**
 * Translates build tables from the old syntax of MekWars to that of MegaMek's random assignment tables. The two kinds
 * are described at {@link BuildTableFile}. A converted table gives the same units with the same chances; this is checked
 * for each table before its file is written.
 */
final class BuildTableConverter {
    private final Path tables;
    private final Path backup;
    private final Set<String> newUnits;
    private final Map<String, String> otherNames;
    private final List<String> messages = new ArrayList<>();
    private int converted;
    private int alreadyConverted;
    private int unchanged;

    /**
     * What the converter did.
     *
     * @param converted        the number of converted tables
     * @param alreadyConverted the number of tables that had the new syntax before
     * @param unchanged        the number of tables that could not be converted
     * @param messages         what the operator should know about single tables
     */
    record Result(int converted, int alreadyConverted, int unchanged, List<String> messages) {}

    /**
     * @param tables the folder with the folders {@code standard}, {@code rare} and so on
     * @param backup the folder for the old files
     */
    BuildTableConverter(Path tables, Path backup) {
        this(tables, backup, Set.of(), Map.of());
    }

    /**
     * @param tables   the folder with the folders {@code standard}, {@code rare} and so on
     * @param backup   the folder for the old files
     * @param newUnits the files of units that MegaMek will have, but has not read yet; they stay as they are in the tables
     * @param otherNames the files of old units, each with the file that has the unit now
     */
    BuildTableConverter(Path tables, Path backup, Set<String> newUnits, Map<String, String> otherNames) {
        this.tables = tables;
        this.backup = backup;
        this.newUnits = newUnits;
        this.otherNames = otherNames;
    }

    /**
     * Converts all tables in the folders below the folder of the build tables. The files next to these folders are lists of
     * another kind and stay as they are.
     *
     * @param isDryRun {@code true} to change no files
     *
     * @return what was done
     *
     * @throws IOException if a file cannot be read or written
     */
    Result convert(boolean isDryRun) throws IOException {
        List<Path> files;
        try (Stream<Path> paths = Files.walk(tables)) {
            files = paths.filter(BuildTableConverter::isTable).filter(path -> !tables.equals(path.getParent())).sorted().toList();
        }
        for (Path file : files) {
            BuildTableFile table = BuildTableFile.read(file);
            if (table.isRat()) {
                alreadyConverted++;
                continue;
            }
            List<String> newLines = convert(file, table);
            if (newLines.isEmpty()) {
                unchanged++;
                continue;
            }
            converted++;
            if (!isDryRun) {
                Path copy = backup.resolve(tables.relativize(file));
                Files.createDirectories(copy.getParent());
                // fails if there is a file already, so an older copy is never lost
                Files.copy(file, copy);
                Files.write(file, newLines, StandardCharsets.UTF_8);
            }
        }
        return new Result(converted, alreadyConverted, unchanged, messages);
    }

    private static boolean isTable(Path path) {
        return Files.isRegularFile(path) && path.getFileName().toString().toLowerCase(Locale.ROOT).endsWith(".txt");
    }

    /** @return the lines of the converted table; empty if it cannot be converted */
    private List<String> convert(Path file, BuildTableFile table) {
        String shownName = tables.relativize(file).toString();
        if (table.lines().isEmpty()) {
            messages.add(FactionGeneratorMessages.get("buildTables.empty", shownName));
            return List.of();
        }
        for (String problem : table.problems()) {
            messages.add(FactionGeneratorMessages.get("buildTables.problem", shownName, problem));
        }
        String title = BuildTableFile.getTitle(file);
        String suffix = BuildTableFile.getClassSuffix(title);
        List<BuildTableLine> lines = new ArrayList<>();
        List<BuildTableLine> oldLines = table.lines().stream().map(this::rename).toList();
        for (BuildTableLine line : oldLines) {
            lines.add(convert(line, file, suffix, shownName));
        }
        List<String> newLines = BuildTableFile.toRat(title, lines);
        BuildTableFile newTable = BuildTableFile.parse(title, newLines);
        if (!newTable.isRat() || !newTable.problems().isEmpty() || !getChances(newTable.lines()).equals(getChances(oldLines))) {
            messages.add(FactionGeneratorMessages.get("buildTables.different", shownName));
            return List.of();
        }
        return newLines;
    }

    private BuildTableLine rename(BuildTableLine line) {
        String name = line.isTable() ? null : otherNames.get(line.name());
        return (name == null) ? line : new BuildTableLine(line.weight(), name, false);
    }

    private BuildTableLine convert(BuildTableLine line, Path file, String suffix, String shownName) {
        if (line.isTable()) {
            // the server uses the Common table for names without a table
            String name = line.name().isEmpty() ? "Common" : line.name();
            if (Files.notExists(file.resolveSibling(name + suffix + ".txt"))) {
                messages.add(FactionGeneratorMessages.get("buildTables.noTable", shownName, name + suffix));
            }
            return new BuildTableLine(line.weight(), name, true);
        }
        String unitName = UnitFileNames.toUnitName(line.name());
        if (UnitFileNames.isFileName(unitName) && !newUnits.contains(unitName)) {
            messages.add(FactionGeneratorMessages.get("buildTables.noUnit", shownName, line.name()));
        }
        return new BuildTableLine(line.weight(), unitName, false);
    }

    /** @return the entries with their weights, in which units are files, so that they do not depend on the syntax */
    private static Set<BuildTableLine> getChances(List<BuildTableLine> lines) {
        Set<BuildTableLine> chances = new HashSet<>();
        for (BuildTableLine line : lines) {
            String name = line.isTable() ? line.name() : UnitFileNames.toFileName(line.name());
            chances.add(new BuildTableLine(line.weight(), name.isEmpty() ? "Common" : name, line.isTable()));
        }
        return chances;
    }
}
