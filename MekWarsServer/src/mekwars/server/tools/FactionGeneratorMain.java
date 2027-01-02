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
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.InvalidPathException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Properties;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import jakarta.annotation.Nullable;
import megamek.MMConstants;
import mekwars.common.gui.ClientTheme;
import mekwars.common.gui.WindowColor;
import mekwars.common.gui.WindowStyle;

/**
 * Starts the faction generator: with a window if there are no arguments, and otherwise on the command line. Run it in
 * the folder of the server. {@code --help} lists the arguments.
 */
public final class FactionGeneratorMain {
    /** The folder with MegaMek's factions in the folder of a server. */
    static final Path DEFAULT_DATA = Path.of(MMConstants.FACTIONS_DIR);
    /** The file that the server reads when it starts a new campaign. */
    static final Path DEFAULT_OUTPUT = Path.of("data", "factions.xml");
    /** The greatest distance of a world from Terra in light years: no limit, so that the Clans have their homeworlds. */
    static final int DEFAULT_MAX_DISTANCE = Integer.MAX_VALUE;
    /** The default of the setting NewbieHouseName, as in DefaultServerOptions. */
    private static final String DEFAULT_TRAINING_FACTION = "Solaris Training Company";

    /**
     * What to generate, as given on the command line.
     *
     * @param year         the game year
     * @param selection    which factions to use
     * @param data         the folder with MegaMek's faction files
     * @param output       the file to write
     * @param overwrite    {@code true} to replace files that are already there
     * @param map          what the map contains, or {@code null} to generate only the factions
     */
    record Options(int year, FactionSelection selection, Path data, Path output, boolean overwrite,
          @Nullable MapSettings map) {

        /** @return the files that will be written, except for the report */
        List<Path> files() {
            return (map == null) ? List.of(output) : List.of(output, output.resolveSibling(MapGenerator.PLANETS),
                  output.resolveSibling(MapGenerator.TERRAINS), output.resolveSibling(MapGenerator.CLIMATES));
        }

        /** @return those of the files that exist already */
        List<Path> existingFiles() {
            return files().stream().filter(Files::exists).map(Path::toAbsolutePath).toList();
        }
    }

    /**
     * How to make {@code planets.xml}, {@code terrain.xml} and {@code advterr.xml}, which go to the folder of the output.
     *
     * @param maxDistance the greatest distance from Terra in light years
     * @param minWorlds   factions with fewer worlds are merged; 1 to keep all of them
     * @param template    the folder with the previous versions of the files; {@code null} for the output folder
     * @param keepHidden  if the map {@link FactionSelection#hasOnlyOwnWorlds() only has the worlds of its factions}:
     *                    {@code true} to keep the other worlds as systems that players do not see, {@code false} to
     *                    leave them out
     */
    record MapSettings(int maxDistance, int minWorlds, @Nullable Path template, boolean keepHidden) {}

    private FactionGeneratorMain() {}

    /**
     * Starts the program.
     *
     * @param arguments the command line; empty to open the window
     */
    public static void main(String[] arguments) {
        if ((arguments.length == 0) && !GraphicsEnvironment.isHeadless()) {
            ClientTheme.apply(ClientTheme.getTheme(WindowStyle.CONSOLE, WindowColor.STEEL, ClientTheme.DEFAULT_THEME));
            EventQueue.invokeLater(() -> new FactionGeneratorFrame().setVisible(true));
            return;
        }
        // MekHQ leaves threads behind that keep the program running
        System.exit(run(arguments));
    }

    /**
     * Runs the generator on the command line.
     *
     * @param arguments the command line
     *
     * @return the exit code: 0 if the file was written or the help was shown, otherwise 1
     */
    static int run(String... arguments) {
        if (List.of(arguments).contains("--help")) {
            System.out.println(FactionGeneratorMessages.get("usage"));
            return 0;
        }
        try {
            Options options = parse(arguments);
            List<Path> existingFiles = options.existingFiles();
            if (!existingFiles.isEmpty() && !options.overwrite()) {
                System.err.println(FactionGeneratorMessages.get("error.exists", join(existingFiles)));
                return 1;
            }
            System.out.println(generate(options));
            return 0;
        } catch (IllegalArgumentException exception) {
            System.err.println(exception.getMessage());
            System.err.println(FactionGeneratorMessages.get("usage"));
        } catch (IOException exception) {
            System.err.println(FactionGeneratorMessages.get("error.failed", exception.getMessage()));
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
        FactionSelection selection = null;
        boolean keepHidden = false;
        Path data = DEFAULT_DATA;
        Path output = DEFAULT_OUTPUT;
        boolean overwrite = false;
        boolean hasMap = false;
        int maxDistance = DEFAULT_MAX_DISTANCE;
        int minWorlds = 1;
        Path template = null;
        for (int index = 0; index < arguments.length; index++) {
            String argument = arguments[index];
            String next = (index + 1 < arguments.length) ? arguments[index + 1] : null;
            switch (argument) {
                case "--all-factions" -> selection = select(selection, FactionSelection.ALL);
                case "--no-minor" -> selection = select(selection, FactionSelection.NO_MINOR);
                case "--playable-only" -> selection = select(selection, FactionSelection.PLAYABLE);
                case "--keep-hidden-worlds" -> keepHidden = true;
                case "--overwrite" -> overwrite = true;
                case "--planets" -> hasMap = true;
                case "--year" -> {
                    year = parseNumber(requireValue(argument, next));
                    index++;
                }
                case "--data" -> {
                    data = parsePath(requireValue(argument, next));
                    index++;
                }
                case "--output" -> {
                    output = parsePath(requireValue(argument, next));
                    index++;
                }
                case "--max-distance" -> {
                    maxDistance = parseNumber(requireValue(argument, next));
                    index++;
                }
                case "--min-worlds" -> {
                    minWorlds = parseNumber(requireValue(argument, next));
                    index++;
                }
                case "--template" -> {
                    template = parsePath(requireValue(argument, next));
                    index++;
                }
                default -> throw new IllegalArgumentException(
                      FactionGeneratorMessages.get("error.argument", argument));
            }
        }
        if (year == null) {
            throw new IllegalArgumentException(FactionGeneratorMessages.get("error.noYear"));
        }
        if (selection == null) {
            selection = FactionSelection.MASTER_UNIT_LIST;
        }
        if (keepHidden && !(selection.hasOnlyOwnWorlds() && hasMap)) {
            throw new IllegalArgumentException(FactionGeneratorMessages.get("error.keepHidden"));
        }
        MapSettings map = hasMap ? new MapSettings(maxDistance, minWorlds, template, keepHidden) : null;
        return new Options(year, selection, data, output, overwrite, map);
    }

    private static FactionSelection select(@Nullable FactionSelection previous, FactionSelection selection) {
        if ((previous != null) && (previous != selection)) {
            throw new IllegalArgumentException(FactionGeneratorMessages.get("error.selection"));
        }
        return selection;
    }

    private static String requireValue(String argument, @Nullable String value) {
        if ((value == null) || value.startsWith("--")) {
            throw new IllegalArgumentException(FactionGeneratorMessages.get("error.noValue", argument));
        }
        return value;
    }

    private static int parseNumber(String text) {
        try {
            return Integer.parseInt(text);
        } catch (NumberFormatException exception) {
            throw new IllegalArgumentException(FactionGeneratorMessages.get("error.number", text), exception);
        }
    }

    private static Path parsePath(String text) {
        try {
            return Path.of(text);
        } catch (InvalidPathException exception) {
            throw new IllegalArgumentException(FactionGeneratorMessages.get("error.path", text), exception);
        }
    }

    /**
     * Generates the file and describes the result.
     *
     * @param options what to generate
     *
     * @return a report for the user: the factions, the files and what else has to be changed
     *
     * @throws IOException if there are no factions for the year, or a file cannot be read or written
     */
    static String generate(Options options) throws IOException {
        MulFactionSelector.Selection selection;
        if (options.selection() == FactionSelection.MASTER_UNIT_LIST) {
            selection = FactionGenerator.selectFromMul(options.data(), options.year(), MulFactionList.load());
        } else {
            selection = new MulFactionSelector.Selection(
                  FactionGenerator.generate(options.data(), options.year(), options.selection()), Set.of(), List.of());
        }
        return generate(options, selection);
    }

    /**
     * Generates the file for some factions and describes the result.
     *
     * @param options   what to generate
     * @param selection the factions, and what to tell the operator about them
     *
     * @return a report for the user: the factions, the files and what else has to be changed
     *
     * @throws IOException if there are no factions, or a file cannot be read or written
     */
    static String generate(Options options, MulFactionSelector.Selection selection) throws IOException {
        String year = String.valueOf(options.year());
        List<GeneratedFaction> factions = selection.factions();
        if (factions.isEmpty()) {
            throw new IOException(FactionGeneratorMessages.get("error.noFactions", year));
        }

        String trainingFaction = readTrainingFactionName(options.output().resolveSibling("campaignconfig.txt"));
        if (options.map() != null) {
            return generateMap(options, options.map(), selection, trainingFaction);
        }

        Path backup = FactionGenerator.write(factions, options.output());
        StringBuilder report = describeFactions(factions, options, selection.notes());
        appendBackups(report, Stream.ofNullable(backup).toList());
        Path planetFile = options.output().resolveSibling(MapGenerator.PLANETS);
        Set<String> missingOwners = FactionGenerator.findMissingPlanetOwners(factions, planetFile, trainingFaction);
        if (!missingOwners.isEmpty()) {
            appendLine(report, "report.planets", planetFile.toAbsolutePath(), String.join(", ", missingOwners));
        }
        appendLine(report, "report.buildTables");
        appendLine(report, "report.newCampaign");
        return report.toString();
    }

    private static String generateMap(Options options, MapSettings settings,
          MulFactionSelector.Selection selection, String trainingFaction) throws IOException {
        Path folder = options.output().toAbsolutePath().getParent();
        Path template = (settings.template() == null) ? folder : settings.template();
        MapGenerator.OtherWorlds otherWorlds = MapGenerator.OtherWorlds.MERGE;
        if (options.selection().hasOnlyOwnWorlds()) {
            otherWorlds = settings.keepHidden() ? MapGenerator.OtherWorlds.HIDE : MapGenerator.OtherWorlds.LEAVE_OUT;
        }
        MapGenerator.GeneratedMap map = MapGenerator.generate(CanonSystemReader.loadSystems(),
              selection.factions(), new MapGenerator.MapOptions(options.year(), settings.maxDistance(),
                    settings.minWorlds(), otherWorlds, selection.absentKeys()),
              template, trainingFaction);

        // everything is generated at this point, so an error in the data leaves the old files alone
        List<Path> backups = new ArrayList<>();
        Path[] files = options.files().toArray(Path[]::new);
        String[] texts = { FactionGenerator.toXml(map.factions()), map.planets(), map.terrains(), map.climates() };
        for (int index = 0; index < files.length; index++) {
            Path backup = FactionGenerator.writeFile(texts[index], files[index]);
            if (backup != null) {
                backups.add(backup);
            }
        }
        Path reportFile = folder.resolve(MapGenerator.REPORT);
        Files.writeString(reportFile, map.report().write(options.year()));

        StringBuilder report = describeFactions(map.factions(), options, selection.notes());
        appendLine(report, "report.map", map.report().getWorldCount(), folder);
        appendBackups(report, backups);
        appendLine(report, "report.details", reportFile);
        appendLine(report, "report.year", String.valueOf(options.year()));
        appendLine(report, "report.buildTables");
        appendLine(report, "report.newCampaign");
        return report.toString();
    }

    private static StringBuilder describeFactions(List<GeneratedFaction> factions, Options options,
          List<String> notes) {
        StringBuilder report = new StringBuilder();
        for (GeneratedFaction faction : factions) {
            report.append("%-6s %s%n".formatted(faction.key(), faction.name()));
        }
        appendLine(report, "report.written", factions.size(), String.valueOf(options.year()),
              options.output().toAbsolutePath());
        for (String note : notes) {
            report.append(System.lineSeparator()).append(note).append(System.lineSeparator());
        }
        return report;
    }

    private static void appendBackups(StringBuilder report, List<Path> backups) {
        if (!backups.isEmpty()) {
            appendLine(report, "report.backup", join(backups));
        }
    }

    /**
     * @param files some files
     *
     * @return their names for a message
     */
    static String join(List<Path> files) {
        return files.stream().map(Path::toString).collect(Collectors.joining(", "));
    }

    /**
     * Finds the name of the faction for new players, which the server adds to every new campaign.
     *
     * @param campaignConfig the {@code campaignconfig.txt} of the server; it does not exist before the first start
     *
     * @return the name in that file, or the default of the server
     */
    static String readTrainingFactionName(Path campaignConfig) throws IOException {
        Properties config = new Properties();
        if (Files.exists(campaignConfig)) {
            try (InputStream input = Files.newInputStream(campaignConfig)) {
                config.load(input);
            }
        }
        return config.getProperty("NewbieHouseName", DEFAULT_TRAINING_FACTION);
    }

    private static void appendLine(StringBuilder report, String key, Object... arguments) {
        report.append(System.lineSeparator())
              .append(FactionGeneratorMessages.get(key, arguments))
              .append(System.lineSeparator());
    }
}
