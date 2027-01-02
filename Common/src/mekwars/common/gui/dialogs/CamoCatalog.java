/*
 * Copyright (C) 2027 The MegaMek Team. All Rights Reserved.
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

package mekwars.common.gui.dialogs;

import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.TreeMap;
import java.util.function.Function;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import megamek.logging.MMLogger;

/**
 * All camouflage pictures in a folder and its subfolders. Each has a name as the setting of the client has it: the path
 * from the folder, with {@code /} between its parts. The first part is the group, which is mostly a faction.
 */
record CamoCatalog(List<String> camos) {
    private static final MMLogger LOGGER = MMLogger.create(CamoCatalog.class);

    /**
     * @param folder the folder to search
     *
     * @return its pictures in the order of their names
     */
    static CamoCatalog read(Path folder) {
        try (Stream<Path> paths = Files.walk(folder)) {
            return new CamoCatalog(paths.map(path -> folder.relativize(path).toString().replace('\\', '/'))
                                         .filter(name -> name.toLowerCase(Locale.ROOT).matches(".*\\.(png|jpeg|jpg|gif)"))
                                         .sorted(String.CASE_INSENSITIVE_ORDER)
                                         .toList());
        } catch (IOException | UncheckedIOException ex) {
            LOGGER.warn(ex, "Unable to list the camo images in {}. Check that the folder exists.", folder);
            return new CamoCatalog(List.of());
        }
    }

    /** @return the names of the groups, each with the number of its pictures */
    Map<String, Long> getGroups() {
        return camos.stream().map(CamoCatalog::getGroup).filter(group -> !group.isEmpty())
                     .collect(Collectors.groupingBy(Function.identity(),
                           () -> new TreeMap<>(String.CASE_INSENSITIVE_ORDER), Collectors.counting()));
    }

    /**
     * @param group the group to show, or an empty text for all
     * @param words what the player looks for in all groups; if it is not empty, the group does not count
     *
     * @return the pictures whose path has each of the words, or those of the group
     */
    List<String> find(String group, String words) {
        if (words.isBlank()) {
            return group.isEmpty() ? camos : camos.stream().filter(camo -> getGroup(camo).equals(group)).toList();
        }
        List<String> parts = List.of(words.toLowerCase(Locale.ROOT).strip().split("\\s+"));
        return camos.stream().filter(camo -> {
            String path = camo.toLowerCase(Locale.ROOT);
            return parts.stream().allMatch(path::contains);
        }).toList();
    }

    /** @return the first folder in the path of a picture, or an empty text if it is in none */
    static String getGroup(String camo) {
        int end = camo.indexOf('/');
        return (end < 0) ? "" : camo.substring(0, end);
    }

    /** @return the name of a picture without its folders and the type of the file */
    static String getTitle(String camo) {
        String fileName = camo.substring(camo.lastIndexOf('/') + 1);
        int end = fileName.lastIndexOf('.');
        return (end <= 0) ? fileName : fileName.substring(0, end);
    }
}
