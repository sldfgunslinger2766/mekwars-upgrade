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
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Locale;
import java.util.Set;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import mekwars.common.Unit;

/**
 * Knows which build tables a campaign has, and so which factories can make units.
 *
 * @param titles the titles of the tables in lower case, for example {@code federated suns_lightvehicle}
 */
record FactoryTables(Set<String> titles) {
    private static final String EXTENSION = ".txt";

    /**
     * Finds the tables that factories use.
     *
     * @param folder the folder {@code buildtables} of the campaign; it does not have to exist
     *
     * @return the tables
     *
     * @throws IOException if the folder cannot be read
     */
    static FactoryTables load(Path folder) throws IOException {
        Path standard = folder.resolve("standard");
        if (Files.notExists(standard)) {
            return new FactoryTables(Set.of());
        }
        try (Stream<Path> files = Files.list(standard)) {
            return new FactoryTables(files.map(file -> file.getFileName().toString().toLowerCase(Locale.ROOT))
                                           .filter(name -> name.endsWith(EXTENSION))
                                           .map(name -> name.substring(0, name.length() - EXTENSION.length()))
                                           .collect(Collectors.toUnmodifiableSet()));
        }
    }

    /**
     * @param unitType a type of unit, for example {@link Unit#MEK}
     *
     * @return {@code true} if any faction has a table for this type. If not, the tables are not made yet, and nothing is
     *       known about the units of the factions.
     */
    boolean hasType(int unitType) {
        return Stream.of(Unit.LIGHT, Unit.MEDIUM, Unit.HEAVY, Unit.ASSAULT)
                     .map(weightClass -> getSuffix(unitType, weightClass))
                     .anyMatch(suffix -> titles.stream().anyMatch(title -> title.endsWith(suffix)));
    }

    /**
     * @param founder     the name of the faction
     * @param unitType    the type of the units
     * @param weightClass the weight class of the units
     *
     * @return {@code true} if a factory of the faction finds a table, which can also be the Common one
     */
    boolean hasUnits(String founder, int unitType, int weightClass) {
        String suffix = getSuffix(unitType, weightClass);
        return titles.contains(founder.toLowerCase(Locale.ROOT) + suffix)
                     || titles.contains(BuildTableGenerator.COMMON.toLowerCase(Locale.ROOT) + suffix);
    }

    /** The server finds a table by its file name in the same way. */
    private static String getSuffix(int unitType, int weightClass) {
        String type = (unitType == Unit.MEK) ? "" : Unit.getTypeClassDesc(unitType);
        return ("_" + Unit.getWeightClassDesc(weightClass) + type).toLowerCase(Locale.ROOT);
    }
}
