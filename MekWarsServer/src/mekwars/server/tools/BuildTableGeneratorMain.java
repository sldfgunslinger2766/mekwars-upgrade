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
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.InvalidPathException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Properties;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.Stream;
import javax.xml.parsers.DocumentBuilder;
import javax.xml.parsers.DocumentBuilderFactory;
import javax.xml.parsers.ParserConfigurationException;

import jakarta.annotation.Nullable;
import mekwars.common.Unit;
import mekwars.common.gui.ClientTheme;
import mekwars.common.gui.WindowColor;
import mekwars.common.gui.WindowStyle;
import mekwars.common.util.BuildTableFile;
import mekwars.common.util.BuildTableLine;
import mekwars.common.util.UnitFileNames;
import org.w3c.dom.Element;
import org.w3c.dom.NodeList;
import org.xml.sax.SAXException;

/**
 * Makes the build tables of a server with MegaMek's force generator. Runs in the folder of the server, because it needs
 * the data there. Without arguments it opens a window.
 */
public final class BuildTableGeneratorMain {
    /** The folder of the build tables in the folder of a server. */
    static final Path DEFAULT_OUTPUT = Path.of("data", "buildtables");
    /** The factions of the campaign. */
    static final Path DEFAULT_FACTIONS = Path.of("data", "factions.xml");
    /** About what the weights in a table add up to, so that a weight of 1 is a chance of 0.1 percent. */
    static final int DEFAULT_TOTAL_WEIGHT = 1000;
    /** The types that the factories of the server template make, and infantry. */
    static final List<Integer> DEFAULT_TYPES = List.of(Unit.MEK, Unit.VEHICLE, Unit.INFANTRY);
    static final Path SERVER_SETTINGS = Path.of("data", "campaignconfig.txt");
    static final List<String> TABLE_FOLDERS = List.of("standard", "reward", "rare");
    static final String WELFARE = "Welfare";
    /** Characters that cannot be in a file name, or that separate values in messages. */
    private static final String UNSAFE_NAME = ".*[\\\\/:*?\"<>|#,@].*";

    /**
     * What to do.
     *
     * @param settings     what the tables are like
     * @param hasVtols     {@code true} to have VTOLs among the vehicles
     * @param factions     the {@code factions.xml} of the campaign
     * @param output       the folder for the tables
     * @param removeOthers {@code true} to remove tables that are not generated, such as those of former factions
     */
    record Options(BuildTableGenerator.Settings settings, boolean hasVtols, Path factions, Path output,
          boolean removeOthers) {}

    private BuildTableGeneratorMain() {}

    /**
     * Starts the program.
     *
     * @param arguments the command line; empty to open the window
     */
    public static void main(String[] arguments) {
        if ((arguments.length == 0) && !GraphicsEnvironment.isHeadless()) {
            ClientTheme.apply(ClientTheme.getTheme(WindowStyle.CONSOLE, WindowColor.STEEL, ClientTheme.DEFAULT_THEME));
            EventQueue.invokeLater(() -> new BuildTableGeneratorFrame().setVisible(true));
            return;
        }
        // MegaMek leaves threads behind that keep the program running
        System.exit(run(arguments));
    }

    /**
     * Runs the generator on the command line.
     *
     * @param arguments the command line
     *
     * @return the exit code: 0 if the tables were written or the help was shown, otherwise 1
     */
    static int run(String... arguments) {
        if (List.of(arguments).contains("--help")) {
            System.out.println(FactionGeneratorMessages.get("unitTables.usage"));
            return 0;
        }
        try {
            System.out.println(generate(parse(arguments)));
            return 0;
        } catch (IllegalArgumentException exception) {
            System.err.println(exception.getMessage());
            System.err.println(FactionGeneratorMessages.get("unitTables.usage"));
        } catch (IOException exception) {
            System.err.println(FactionGeneratorMessages.get("unitTables.failed", exception.getMessage()));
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
        Integer year = readCampaignYear(SERVER_SETTINGS);
        List<Integer> types = DEFAULT_TYPES;
        boolean hasVtols = false;
        int quality = UnitSource.ANY_QUALITY;
        int rewardQuality = UnitSource.BEST_QUALITY;
        int totalWeight = DEFAULT_TOTAL_WEIGHT;
        Path factions = DEFAULT_FACTIONS;
        Path output = DEFAULT_OUTPUT;
        boolean removeOthers = false;
        for (int index = 0; index < arguments.length; index++) {
            String argument = arguments[index];
            switch (argument) {
                case "--vtols" -> hasVtols = true;
                case "--remove-others" -> removeOthers = true;
                case "--year" -> year = parseNumber(getValue(arguments, ++index), 1, 9999);
                case "--types" -> types = parseTypes(getValue(arguments, ++index));
                case "--quality" -> quality = parseQuality(getValue(arguments, ++index));
                case "--reward-quality" -> rewardQuality = parseQuality(getValue(arguments, ++index));
                case "--total" -> totalWeight = parseNumber(getValue(arguments, ++index), 10, 1_000_000);
                case "--factions" -> factions = parsePath(getValue(arguments, ++index));
                case "--output" -> output = parsePath(getValue(arguments, ++index));
                default -> throw new IllegalArgumentException(
                      FactionGeneratorMessages.get("error.argument", argument));
            }
        }
        if (year == null) {
            throw new IllegalArgumentException(FactionGeneratorMessages.get("error.noYear"));
        }
        return new Options(new BuildTableGenerator.Settings(year, types, quality, rewardQuality, totalWeight), hasVtols,
              factions, output, removeOthers);
    }

    static String getValue(String[] arguments, int index) {
        if ((index >= arguments.length) || arguments[index].startsWith("--")) {
            throw new IllegalArgumentException(FactionGeneratorMessages.get("error.noValue", arguments[index - 1]));
        }
        return arguments[index];
    }

    static int parseNumber(String text, int lowest, int highest) {
        try {
            int number = Integer.parseInt(text);
            if ((number >= lowest) && (number <= highest)) {
                return number;
            }
        } catch (NumberFormatException exception) {
            // the same message as for numbers that are too small or too large
        }
        throw new IllegalArgumentException(FactionGeneratorMessages.get("unitTables.number", text,
              String.valueOf(lowest), String.valueOf(highest)));
    }

    private static int parseQuality(String text) {
        return text.equalsIgnoreCase("any") ? UnitSource.ANY_QUALITY
                     : parseNumber(text, UnitSource.WORST_QUALITY, UnitSource.BEST_QUALITY);
    }

    private static List<Integer> parseTypes(String text) {
        Set<Integer> types = new LinkedHashSet<>();
        for (String name : text.split(",")) {
            int found = -1;
            for (int type = Unit.MEK; type <= Unit.AERO; type++) {
                if (Unit.getTypeClassDesc(type).equalsIgnoreCase(name.trim())) {
                    found = type;
                }
            }
            if (found < 0) {
                throw new IllegalArgumentException(FactionGeneratorMessages.get("unitTables.type", name));
            }
            types.add(found);
        }
        return List.copyOf(types);
    }

    static Path parsePath(String text) {
        try {
            return Path.of(text);
        } catch (InvalidPathException exception) {
            throw new IllegalArgumentException(FactionGeneratorMessages.get("error.path", text), exception);
        }
    }

    /**
     * Finds the year of the campaign.
     *
     * @param file the settings of the server; they do not have to exist
     *
     * @return the year, or {@code null} if it is not set
     */
    static @Nullable Integer readCampaignYear(Path file) {
        if (Files.notExists(file)) {
            return null;
        }
        Properties config = new Properties();
        try (InputStream input = Files.newInputStream(file)) {
            config.load(input);
            return Integer.valueOf(config.getProperty("CampaignYear", "").trim());
        } catch (IOException | IllegalArgumentException exception) {
            // the caller asks for the year then
            return null;
        }
    }

    /**
     * Makes the tables and writes them. The previous tables are copied to a new folder first.
     *
     * @param options what to do
     *
     * @return a report for the operator
     *
     * @throws IOException if data is missing or a file cannot be written
     */
    static String generate(Options options) throws IOException {
        List<BuildTableGenerator.CampaignFaction> factions = readFactions(options.factions());
        UnitSource source = ForceGeneratorSource.load(options.settings().year(), options.hasVtols());
        BuildTableGenerator.Result result =
              new BuildTableGenerator(source, options.settings(), UnitFileNames::toUnitName).generate(factions);
        if (result.tables().isEmpty()) {
            throw new IOException(FactionGeneratorMessages.get("unitTables.nothing"));
        }

        // everything is generated at this point, so an error in the data leaves the old files alone
        Path backup = backUp(options.output());
        List<String> others = write(result.tables(), options.output(), options.removeOthers());

        StringBuilder report = new StringBuilder();
        result.factionTables().forEach((name, count) -> report.append("%3d  %s%n".formatted(count, name)));
        if (!result.factionsWithoutData().isEmpty()) {
            appendLine(report, "unitTables.withoutData", String.join(", ", result.factionsWithoutData()));
        }
        if (!others.isEmpty()) {
            appendLine(report, options.removeOthers() ? "unitTables.removed" : "unitTables.kept", others.size(),
                  String.join(", ", others));
        }
        List<String> brokenEntries = findBrokenWelfareEntries(options.output());
        if (!brokenEntries.isEmpty()) {
            appendLine(report, "unitTables.broken", String.join(", ", brokenEntries));
        }
        if (backup != null) {
            appendLine(report, "unitTables.backup", backup.toAbsolutePath());
        }
        appendLine(report, "unitTables.done", result.tables().size(), String.valueOf(options.settings().year()),
              options.output().toAbsolutePath());
        return report.toString();
    }

    /**
     * Reads the names and the abbreviations of the factions of a campaign.
     *
     * @param file the {@code factions.xml} of the campaign
     *
     * @return the factions
     *
     * @throws IOException if the file cannot be read, or has a faction whose name cannot be the name of a file
     */
    static List<BuildTableGenerator.CampaignFaction> readFactions(Path file) throws IOException {
        if (Files.notExists(file)) {
            throw new IOException(FactionGeneratorMessages.get("unitTables.noFactions", file.toAbsolutePath()));
        }
        List<BuildTableGenerator.CampaignFaction> factions = new ArrayList<>();
        try (InputStream input = Files.newInputStream(file)) {
            DocumentBuilderFactory factory = DocumentBuilderFactory.newInstance();
            factory.setFeature("http://apache.org/xml/features/nonvalidating/load-external-dtd", false);
            factory.setFeature("http://xml.org/sax/features/external-general-entities", false);
            DocumentBuilder builder = factory.newDocumentBuilder();
            NodeList elements = builder.parse(input).getElementsByTagName("FACTION");
            for (int index = 0; index < elements.getLength(); index++) {
                Element element = (Element) elements.item(index);
                String name = getText(element, "NAME");
                if (name.isEmpty() || name.matches(UNSAFE_NAME)) {
                    throw new IOException(FactionGeneratorMessages.get("unitTables.name", name));
                }
                factions.add(new BuildTableGenerator.CampaignFaction(name, getText(element, "ABBREVIATION")));
            }
        } catch (ParserConfigurationException | SAXException exception) {
            throw new IOException(file + ": " + exception.getMessage(), exception);
        }
        return factions;
    }

    private static String getText(Element parent, String name) {
        NodeList elements = parent.getElementsByTagName(name);
        return (elements.getLength() == 0) ? "" : elements.item(0).getTextContent().trim();
    }

    /** @return the copy, or {@code null} if there was nothing to copy */
    private static @Nullable Path backUp(Path folder) throws IOException {
        if (Files.notExists(folder)) {
            return null;
        }
        Path source = folder.toAbsolutePath().normalize();
        String name = source.getFileName() + "-old";
        Path backup = source.resolveSibling(name);
        for (int number = 2; Files.exists(backup); number++) {
            backup = source.resolveSibling(name + number);
        }
        List<Path> paths;
        try (Stream<Path> found = Files.walk(source)) {
            paths = found.toList();
        }
        for (Path path : paths) {
            // the folders come before what is in them
            Files.copy(path, backup.resolve(source.relativize(path)));
        }
        return backup;
    }

    /**
     * Writes the tables.
     *
     * @param tables       the lines by path below the folder
     * @param output       the folder
     * @param removeOthers {@code true} to remove the other tables in the same folders, except those for welfare units
     *
     * @return the other tables that were there
     *
     * @throws IOException if a file cannot be written
     */
    static List<String> write(Map<String, List<String>> tables, Path output, boolean removeOthers)
          throws IOException {
        // Windows does not distinguish names by their case
        Set<String> generated = tables.keySet().stream()
                                      .map(path -> path.toLowerCase(Locale.ROOT))
                                      .collect(Collectors.toSet());
        List<String> others = new ArrayList<>();
        for (String folder : TABLE_FOLDERS) {
            Files.createDirectories(output.resolve(folder));
            List<Path> files;
            try (Stream<Path> found = Files.list(output.resolve(folder))) {
                files = found.filter(Files::isRegularFile).sorted().toList();
            }
            for (Path file : files) {
                String fileName = file.getFileName().toString();
                String path = folder + "/" + fileName;
                boolean isTable = fileName.endsWith(".txt") && !fileName.endsWith(WELFARE + ".txt");
                if (isTable && !generated.contains(path.toLowerCase(Locale.ROOT))) {
                    others.add(path);
                    if (removeOthers) {
                        Files.delete(file);
                    }
                }
            }
        }
        for (Map.Entry<String, List<String>> table : tables.entrySet()) {
            Files.write(output.resolve(table.getKey()), table.getValue(), StandardCharsets.UTF_8);
        }
        Path welfare = output.resolve("standard").resolve(WELFARE + ".txt");
        if (Files.notExists(welfare)) {
            Files.write(welfare, List.of(WELFARE, "@Common_Light,1"), StandardCharsets.UTF_8);
        }
        return others;
    }

    /**
     * Finds entries of the tables for welfare units that lead to a table that does not exist. Players would get a broken
     * unit for them. The other tables do not need this check, because the server uses the Common tables for them then.
     *
     * @param output the folder of the build tables
     *
     * @return the file and the entry of each problem
     *
     * @throws IOException if a file cannot be read
     */
    static List<String> findBrokenWelfareEntries(Path output) throws IOException {
        List<String> problems = new ArrayList<>();
        for (String folder : TABLE_FOLDERS) {
            List<Path> files;
            try (Stream<Path> found = Files.list(output.resolve(folder))) {
                files = found.filter(file -> file.getFileName().toString().endsWith(WELFARE + ".txt")).sorted().toList();
            }
            for (Path file : files) {
                String suffix = BuildTableFile.getClassSuffix(BuildTableFile.getTitle(file));
                for (BuildTableLine line : BuildTableFile.read(file).lines()) {
                    String table = line.name() + suffix;
                    if (line.isTable() && Files.notExists(file.resolveSibling(table + ".txt"))) {
                        problems.add(folder + "/" + file.getFileName() + ": " + table);
                    }
                }
            }
        }
        return problems;
    }

    private static void appendLine(StringBuilder report, String key, Object... arguments) {
        report.append(System.lineSeparator())
              .append(FactionGeneratorMessages.get(key, arguments))
              .append(System.lineSeparator());
    }
}
