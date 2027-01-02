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

package mekwars.server.campaign.months;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardOpenOption;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.List;
import java.util.stream.Stream;

import megamek.logging.MMLogger;

/** The history of all changes of campaign months, so that the staff can see what happened. */
public final class MonthHistory {
    static final Path FILE = Path.of("campaign", "months-history.txt");
    private static final MMLogger LOGGER = MMLogger.create(MonthHistory.class);
    private static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("yyyy-MM-dd HH:mm");
    private static final String SEPARATOR = "\t";
    /** Marks groups, which are part of the history of every player. */
    private static final String GROUP = "*";
    private static final int VALUES = 3;

    private MonthHistory() {}

    /**
     * Adds a line. The history is not important enough to disturb the campaign if this fails.
     *
     * @param playerName whose month has changed
     * @param text       what happened
     */
    public static void add(String playerName, String text) {
        write(playerName, text);
    }

    /**
     * Adds a line about a group of players.
     *
     * @param groupName the faction or everyone
     * @param text      what happened
     */
    static void addGroup(String groupName, String text) {
        write(GROUP + groupName, text);
    }

    private static synchronized void write(String name, String text) {
        String line = LocalDateTime.now().format(TIME) + SEPARATOR + name + SEPARATOR + text + System.lineSeparator();
        try {
            Files.createDirectories(FILE.getParent());
            Files.writeString(FILE, line, StandardCharsets.UTF_8, StandardOpenOption.CREATE,
                  StandardOpenOption.APPEND);
        } catch (IOException exception) {
            LOGGER.warn(exception, "Unable to write {}. Check the rights and the free space of the folder.", FILE);
        }
    }

    /**
     * Reads the latest entries.
     *
     * @param playerName only the entries of this player and of all groups, or {@code null} for all entries
     * @param limit      how many entries at most
     *
     * @return the entries, the latest first
     */
    static synchronized List<String> read(String playerName, int limit) {
        Deque<String> latest = new ArrayDeque<>();
        if (!Files.exists(FILE)) {
            return List.of();
        }
        try (Stream<String> lines = Files.lines(FILE, StandardCharsets.UTF_8)) {
            lines.map(line -> line.split(SEPARATOR, VALUES))
                  .filter(values -> (values.length == VALUES) && isAbout(values[1], playerName))
                  .forEach(values -> {
                      latest.addFirst(values[0] + " " + values[1].replace(GROUP, "") + ": " + values[2]);
                      if (latest.size() > limit) {
                          latest.removeLast();
                      }
                  });
        } catch (IOException | UncheckedIOException exception) {
            LOGGER.warn(exception, "Unable to read {}. Delete the file if it is damaged.", FILE);
        }
        return List.copyOf(latest);
    }

    private static boolean isAbout(String name, String playerName) {
        return (playerName == null) || name.startsWith(GROUP) || name.equalsIgnoreCase(playerName);
    }
}
