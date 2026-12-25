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

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collection;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import java.util.stream.IntStream;

import mekwars.common.I18N.I18NMessages;
import mekwars.common.Unit;

/**
 * The content of a build table, which says what units a factory makes. There are two kinds of files:
 * <ul>
 * <li>The syntax of MegaMek's random assignment tables (RAT). The first line is the title. The other lines are
 * {@code Atlas AS7-D,5}, with the name of the unit, or {@code @Common_Assault,50}, with the title of another table.
 * Blank lines and lines that start with # are ignored. The title is the file name without {@code .txt}.</li>
 * <li>The old syntax of MekWars, with lines like {@code 5 Atlas AS7-D.mtf} and {@code 50 Common}. The names of tables
 * have no dot.</li>
 * </ul>
 *
 * @param isRat    {@code true} if the file has the syntax of a RAT
 * @param lines    the entries in the order of the file; each unit and each table is there once
 * @param problems what is wrong with the file, for its author; lines that cannot be read are not in {@code lines}
 */
public record BuildTableFile(boolean isRat, List<BuildTableLine> lines, List<String> problems) {
    private static final I18NMessages MESSAGES = new I18NMessages(BuildTableFile.class);
    /** The extension of build tables. */
    private static final String EXTENSION = ".txt";
    private static final String TABLE_MARK = "@";
    private static final String COMMENT_MARK = "#";
    /** Like MegaMek, takes the first two fields that are a name and a number. */
    private static final Pattern RAT_LINE = Pattern.compile("(.+?),\\s*(-?\\d{1,9})\\s*(?:,.*)?");
    private static final Pattern OLD_LINE = Pattern.compile("(-?\\d{1,9})(?:\\s+(.*))?");
    /** The end of the name of a table: the weight class, and the type if it is not a Mek. */
    private static final Pattern CLASS_SUFFIX = Pattern.compile("_(?:" +
                                                                      describe(Unit.LIGHT, Unit.ASSAULT, true) +
                                                                      ")(?:" +
                                                                      describe(Unit.MEK, Unit.AERO, false) +
                                                                      ")?(?=_|$)");
    /** Tables without a weight class, such as {@code Welfare.txt}, are for light Meks. */
    private static final String DEFAULT_SUFFIX = "_" + Unit.getWeightClassDesc(Unit.LIGHT);

    private static String describe(int first, int last, boolean isWeight) {
        return IntStream.rangeClosed(first, last)
                     .mapToObj(value -> isWeight ? Unit.getWeightClassDesc(value) : Unit.getTypeClassDesc(value))
                     .collect(Collectors.joining("|"));
    }

    /**
     * Reads a build table.
     *
     * @param file the file in one of the two kinds of syntax
     *
     * @return its content
     *
     * @throws IOException if the file cannot be read
     */
    public static BuildTableFile read(Path file) throws IOException {
        // old files can have any encoding, so do not fail for unknown characters
        String text = new String(Files.readAllBytes(file), StandardCharsets.UTF_8);
        return parse(getTitle(file), text.lines().toList());
    }

    /**
     * Reads the lines of a build table.
     *
     * @param title     the file name of the table without its extension; it says what class of tables the entries refer to
     * @param fileLines the lines of the file in one of the two kinds of syntax
     *
     * @return the content
     */
    public static BuildTableFile parse(String title, List<String> fileLines) {
        List<String> usedLines = fileLines.stream()
                                       .map(String::strip)
                                       .filter(line -> !line.isEmpty() && !line.startsWith(COMMENT_MARK))
                                       .toList();
        if (usedLines.isEmpty()) {
            return new BuildTableFile(false, List.of(), List.of());
        }
        boolean hasRatLine = usedLines.stream().anyMatch(line -> RAT_LINE.matcher(line).matches());
        if (hasRatLine || !OLD_LINE.matcher(usedLines.getFirst()).matches()) {
            return parseRat(title, usedLines);
        }
        return parseOld(usedLines);
    }

    private static BuildTableFile parseRat(String title, List<String> usedLines) {
        List<String> problems = new ArrayList<>();
        Map<String, BuildTableLine> entries = new LinkedHashMap<>();
        String suffix = getClassSuffix(title);
        boolean hasTitle = !RAT_LINE.matcher(usedLines.getFirst()).matches();
        if (!hasTitle) {
            problems.add(MESSAGES.getString("noTitle", usedLines.getFirst()));
        }
        for (String line : usedLines.subList(hasTitle ? 1 : 0, usedLines.size())) {
            Matcher matcher = RAT_LINE.matcher(line);
            if (!matcher.matches()) {
                problems.add(MESSAGES.getString("unreadable", line));
                continue;
            }
            int weight = Integer.parseInt(matcher.group(2));
            if (weight <= 0) {
                continue;
            }
            String name = matcher.group(1).strip();
            boolean isTable = name.startsWith(TABLE_MARK);
            if (isTable) {
                name = name.substring(TABLE_MARK.length()).strip();
                if (name.endsWith(suffix)) {
                    name = name.substring(0, name.length() - suffix.length());
                } else {
                    problems.add(MESSAGES.getString("otherClass", line, suffix));
                }
            }
            // as in MegaMek, the weights of repeated entries add up
            entries.merge(isTable + name, new BuildTableLine(weight, name, isTable),
                  (first, second) -> new BuildTableLine(first.weight() + second.weight(), first.name(), first.isTable()));
        }
        return new BuildTableFile(true, List.copyOf(entries.values()), problems);
    }

    private static BuildTableFile parseOld(List<String> usedLines) {
        List<String> problems = new ArrayList<>();
        Map<String, BuildTableLine> entries = new LinkedHashMap<>();
        for (String line : usedLines) {
            Matcher matcher = OLD_LINE.matcher(line);
            if (!matcher.matches()) {
                problems.add(MESSAGES.getString("unreadable", line));
                continue;
            }
            int weight = Integer.parseInt(matcher.group(1));
            String name = (matcher.group(2) == null) ? "" : matcher.group(2).replaceAll("\\s+", " ");
            if (weight > 0) {
                // the last of repeated entries has always been the one that counts
                BuildTableLine previous = entries.put(name, new BuildTableLine(weight, name, !name.contains(".")));
                if (previous != null) {
                    problems.add(MESSAGES.getString("repeated", line, String.valueOf(previous.weight())));
                }
            }
        }
        return new BuildTableFile(false, List.copyOf(entries.values()), problems);
    }

    /**
     * Writes a build table in the syntax of a RAT.
     *
     * @param title   the file name of the table without its extension
     * @param entries the entries
     *
     * @return the lines of the file
     */
    public static List<String> toRat(String title, Collection<BuildTableLine> entries) {
        List<String> result = new ArrayList<>();
        result.add(title);
        String suffix = getClassSuffix(title);
        for (BuildTableLine entry : entries) {
            String name = entry.isTable() ? (TABLE_MARK + entry.name() + suffix) : entry.name();
            result.add(name + "," + entry.weight());
        }
        return result;
    }

    /**
     * Writes a build table in the old syntax.
     *
     * @param entries the entries
     *
     * @return the lines of the file
     */
    public static List<String> toOldSyntax(Collection<BuildTableLine> entries) {
        return entries.stream().map(entry -> entry.weight() + " " + entry.name()).toList();
    }

    /** @return the sum of the weights of all entries */
    public int totalWeight() {
        return lines.stream().mapToInt(BuildTableLine::weight).sum();
    }

    /**
     * @param file a build table
     *
     * @return the title of the table: the file name without its extension
     */
    public static String getTitle(Path file) {
        String fileName = file.getFileName().toString();
        boolean hasExtension = fileName.toLowerCase().endsWith(EXTENSION);
        return hasExtension ? fileName.substring(0, fileName.length() - EXTENSION.length()) : fileName;
    }

    /**
     * Finds out what class of units a table is for. The tables that it refers to are for the same class.
     *
     * @param title the title of the table, for example {@code Common_HeavyVehicle}
     *
     * @return the end of the title that names the class, for example {@code _HeavyVehicle}
     */
    public static String getClassSuffix(String title) {
        Matcher matcher = CLASS_SUFFIX.matcher(title);
        String suffix = DEFAULT_SUFFIX;
        while (matcher.find()) {
            suffix = matcher.group();
        }
        return suffix;
    }
}
