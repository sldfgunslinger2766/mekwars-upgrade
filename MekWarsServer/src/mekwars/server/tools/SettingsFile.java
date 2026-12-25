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
import java.io.StringReader;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Properties;

import org.jspecify.annotations.Nullable;

/**
 * A file with settings, such as {@code serverconfig.txt}, that can be changed without losing its comments. Underscores in
 * the names of settings do not count, because old servers have names such as {@code SERVER_PORT} for {@code SERVERPORT}.
 */
final class SettingsFile {
    private final List<String> lines;

    private SettingsFile(List<String> lines) {
        this.lines = lines;
    }

    /**
     * Reads a file.
     *
     * @param file the file; if it does not exist, there are no settings
     *
     * @return its settings
     *
     * @throws IOException if the file cannot be read
     */
    static SettingsFile read(Path file) throws IOException {
        // the encoding of Java's properties, in which every byte is a character
        return new SettingsFile(Files.exists(file)
              ? new ArrayList<>(Files.readAllLines(file, StandardCharsets.ISO_8859_1)) : new ArrayList<>());
    }

    /**
     * Reads settings that are not in a file of their own.
     *
     * @param content the content of a file
     *
     * @return its settings
     */
    static SettingsFile parse(byte[] content) {
        return new SettingsFile(new ArrayList<>(new String(content, StandardCharsets.ISO_8859_1).lines().toList()));
    }

    /**
     * @param name the name of a setting
     *
     * @return its value, or {@code null} if it is missing or empty
     */
    @Nullable String get(String name) {
        String value = null;
        for (String line : lines) {
            if (isSetting(line, name)) {
                String text = parse(line).values().iterator().next().toString().trim();
                value = text.isEmpty() ? null : text;
            }
        }
        return value;
    }

    /**
     * @param name    the name of a setting
     * @param lowest  the lowest valid value
     * @param highest the highest valid value
     *
     * @return its value, or {@code null} if it is missing or not such a number
     */
    @Nullable Integer getNumber(String name, int lowest, int highest) {
        String value = get(name);
        try {
            int number = (value == null) ? lowest - 1 : Integer.parseInt(value);
            return ((number >= lowest) && (number <= highest)) ? number : null;
        } catch (NumberFormatException exception) {
            return null;
        }
    }

    /** @return {@code true} if there is not a single line */
    boolean isEmpty() {
        return lines.isEmpty();
    }

    /**
     * Changes a setting, or adds it at the end.
     *
     * @param name  the name of the setting
     * @param value the new value
     */
    void set(String name, String value) {
        boolean isFound = false;
        for (int index = 0; index < lines.size(); index++) {
            String line = lines.get(index);
            if (isSetting(line, name)) {
                // keeps the spelling of the file
                lines.set(index, parse(line).stringPropertyNames().iterator().next() + "=" + escape(value));
                isFound = true;
            }
        }
        if (!isFound) {
            lines.add(name + "=" + escape(value));
        }
    }

    /**
     * Writes the settings.
     *
     * @param file the file to write
     *
     * @throws IOException if it cannot be written
     */
    void write(Path file) throws IOException {
        Files.write(file, lines, StandardCharsets.ISO_8859_1);
    }

    private static boolean isSetting(String line, String name) {
        return parse(line).stringPropertyNames().stream()
                     .anyMatch(key -> key.replace("_", "").equals(name.replace("_", "")));
    }

    private static Properties parse(String line) {
        Properties properties = new Properties();
        try {
            properties.load(new StringReader(line));
        } catch (IOException | IllegalArgumentException exception) {
            // not a line with a setting that anything can read
            return new Properties();
        }
        return properties;
    }

    private static String escape(String value) {
        StringBuilder text = new StringBuilder();
        for (char character : value.trim().toCharArray()) {
            if (character == '\\') {
                text.append("\\\\");
            } else if ((character < ' ') || (character > '~')) {
                text.append("\\u%04x".formatted((int) character));
            } else {
                text.append(character);
            }
        }
        return text.toString();
    }
}
