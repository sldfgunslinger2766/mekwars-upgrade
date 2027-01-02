/*
 * Copyright (C) 2026-2027 The MegaMek Team. All Rights Reserved.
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

import java.awt.EventQueue;
import java.awt.GraphicsEnvironment;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Locale;
import java.util.stream.Collectors;

import mekwars.common.Unit;
import mekwars.common.gui.ClientTheme;
import mekwars.common.gui.WindowColor;
import mekwars.common.gui.WindowStyle;

/**
 * Creates the factories of a new campaign from the manufacturers and primary factories in MegaMek's unit files. Runs in
 * the folder of the server, because it needs the data there. Without arguments it opens a window.
 */
public final class FactoryCreatorMain {
    /** MegaMek's unit files in the folder of a server. */
    static final Path DEFAULT_UNITS = Path.of("data", "mekfiles");
    /** The map that the server reads when it starts a new campaign. */
    static final Path DEFAULT_PLANETS = Path.of("data", MapGenerator.PLANETS);
    /** The name of the report. */
    static final String REPORT = "factory-report.md";

    /**
     * What to do.
     *
     * @param year           the game year
     * @param units          the folder with the unit files
     * @param factions       the {@code factions.xml} of the campaign
     * @param planets        the {@code planets.xml} of the campaign
     * @param output         the file to write; it can be the same as {@code planets}
     * @param allYears       {@code true} to use units that are introduced after the year too
     * @param infantry       where to put factories for infantry
     * @param removeOthers   {@code true} to remove the factories that are on the map already
     */
    record Options(int year, Path units, Path factions, Path planets, Path output, boolean allYears,
          InfantryWorlds.Choice infantry, boolean removeOthers) {}

    private FactoryCreatorMain() {}

    /**
     * Starts the program.
     *
     * @param arguments the command line; empty to open the window
     */
    public static void main(String[] arguments) {
        if ((arguments.length == 0) && !GraphicsEnvironment.isHeadless()) {
            ClientTheme.apply(ClientTheme.getTheme(WindowStyle.CONSOLE, WindowColor.STEEL, ClientTheme.DEFAULT_THEME));
            EventQueue.invokeLater(() -> new FactoryCreatorFrame().setVisible(true));
            return;
        }
        // MekHQ leaves threads behind that keep the program running
        System.exit(run(arguments));
    }

    /**
     * Runs the program on the command line.
     *
     * @param arguments the command line
     *
     * @return the exit code: 0 if the map was written or the help was shown, otherwise 1
     */
    static int run(String... arguments) {
        if (List.of(arguments).contains("--help")) {
            System.out.println(FactionGeneratorMessages.get("factories.usage"));
            return 0;
        }
        try {
            System.out.println(create(parse(arguments)));
            return 0;
        } catch (IllegalArgumentException exception) {
            System.err.println(exception.getMessage());
            System.err.println(FactionGeneratorMessages.get("factories.usage"));
        } catch (IOException exception) {
            System.err.println(FactionGeneratorMessages.get("factories.failed", exception.getMessage()));
        }
        return 1;
    }

    /**
     * Reads the command line.
     *
     * @param arguments the command line
     *
     * @return the options
     *
     * @throws IllegalArgumentException if an argument is unknown or wrong, or the year is missing
     */
    static Options parse(String... arguments) {
        Integer year = null;
        Path units = DEFAULT_UNITS;
        Path factions = BuildTableGeneratorMain.DEFAULT_FACTIONS;
        Path planets = DEFAULT_PLANETS;
        Path output = null;
        boolean allYears = false;
        InfantryWorlds.Choice infantry = InfantryWorlds.Choice.CAPITALS;
        boolean removeOthers = false;
        for (int index = 0; index < arguments.length; index++) {
            String argument = arguments[index];
            switch (argument) {
                case "--all-years" -> allYears = true;
                case "--infantry" -> infantry =
                      parseInfantry(BuildTableGeneratorMain.getValue(arguments, ++index));
                case "--remove-others" -> removeOthers = true;
                case "--year" -> year = BuildTableGeneratorMain.parseNumber(
                      BuildTableGeneratorMain.getValue(arguments, ++index), 1, 9999);
                case "--units" -> units = getPath(arguments, ++index);
                case "--factions" -> factions = getPath(arguments, ++index);
                case "--planets" -> planets = getPath(arguments, ++index);
                case "--output" -> output = getPath(arguments, ++index);
                default -> throw new IllegalArgumentException(
                      FactionGeneratorMessages.get("error.argument", argument));
            }
        }
        if (year == null) {
            year = BuildTableGeneratorMain.readCampaignYear(BuildTableGeneratorMain.SERVER_SETTINGS);
        }
        if (year == null) {
            throw new IllegalArgumentException(FactionGeneratorMessages.get("error.noYear"));
        }
        return new Options(year, units, factions, planets, (output == null) ? planets : output, allYears,
              infantry, removeOthers);
    }

    private static InfantryWorlds.Choice parseInfantry(String text) {
        try {
            return InfantryWorlds.Choice.valueOf(text.toUpperCase(Locale.ROOT));
        } catch (IllegalArgumentException exception) {
            throw new IllegalArgumentException(FactionGeneratorMessages.get("factories.infantry.unknown", text),
                  exception);
        }
    }

    private static Path getPath(String[] arguments, int index) {
        return BuildTableGeneratorMain.parsePath(BuildTableGeneratorMain.getValue(arguments, index));
    }

    /**
     * Creates the factories and writes the map. A file that is replaced is kept with the ending {@code .bak}.
     *
     * @param options what to do
     *
     * @return a report for the operator
     *
     * @throws IOException if data is missing or a file cannot be written
     */
    static String create(Options options) throws IOException {
        for (Path path : List.of(options.units(), options.planets())) {
            if (Files.notExists(path)) {
                throw new IOException(FactionGeneratorMessages.get("factories.missing", path.toAbsolutePath()));
            }
        }
        List<BuildTableGenerator.CampaignFaction> factions = BuildTableGeneratorMain.readFactions(options.factions());
        List<UnitFile> units = UnitFile.readAll(options.units());
        if (!options.allYears()) {
            units = units.stream().filter(unit -> unit.year() <= options.year()).toList();
        }
        FactoryTables tables = FactoryTables.load(options.planets().toAbsolutePath().resolveSibling("buildtables"));
        FactoryReport report = new FactoryReport();
        String planets = new FactoryCreator(CanonSystemReader.loadSystems(), factions, options.year(), tables,
              report)
                               .addFactories(Files.readString(options.planets(), StandardCharsets.UTF_8), units,
                                     options.infantry(), options.removeOthers());
        // without a match in the unit files, something is wrong with the files
        if (report.getFactoryCount() == report.getInfantryFactoryCount()) {
            throw new IOException(FactionGeneratorMessages.get("factories.nothing"));
        }

        // everything is done at this point, so an error in the data leaves the old file alone
        Path backup = FactionGenerator.writeFile(planets, options.output());
        Path reportFile = options.output().toAbsolutePath().resolveSibling(REPORT);
        Files.writeString(reportFile, report.write(options.year()), StandardCharsets.UTF_8);
        return describe(options, report, tables, units.size(), backup, reportFile);
    }

    private static String describe(Options options, FactoryReport report, FactoryTables tables, int unitCount,
          Path backup, Path reportFile) {
        StringBuilder text = new StringBuilder();
        report.getFactoriesByType().forEach(
              (type, count) -> text.append("%5d  %s%n".formatted(count, Unit.getTypeClassDesc(type))));
        appendLine(text, "factories.done", report.getFactoryCount(), report.getWorldCount(), unitCount,
              options.output().toAbsolutePath());
        if (report.getOtherFactoryCount() > 0) {
            appendLine(text, options.removeOthers() ? "factories.removed" : "factories.kept",
                  report.getOtherFactoryCount());
        }
        if (report.getOtherOwnerCount() > 0) {
            appendLine(text, "factories.wrongYear", report.getOtherOwnerCount(), String.valueOf(options.year()));
        }
        if (!report.getFactionsWithoutInfantry().isEmpty()) {
            appendLine(text, "factories.infantry.missing", report.getFactionsWithoutInfantry().size());
        }
        if (!report.getFactoriesWithoutUnits().isEmpty()) {
            appendLine(text, "factories.leftOut", report.getFactoriesWithoutUnits().size());
        }
        String missingTables = report.getFactoriesByType().keySet().stream()
                                     .filter(type -> !tables.hasType(type))
                                     .map(Unit::getTypeClassDesc)
                                     .collect(Collectors.joining(","));
        if (!missingTables.isEmpty()) {
            appendLine(text, "factories.noTables", missingTables);
        }
        if (backup != null) {
            appendLine(text, "report.backup", backup);
        }
        appendLine(text, "factories.details", reportFile);
        appendLine(text, "report.newCampaign");
        return text.toString();
    }

    private static void appendLine(StringBuilder text, String key, Object... arguments) {
        text.append(System.lineSeparator())
              .append(FactionGeneratorMessages.get(key, arguments))
              .append(System.lineSeparator());
    }
}
