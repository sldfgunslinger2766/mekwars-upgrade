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
package mekwars.server.campaign.chaos;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayDeque;
import java.util.Deque;
import java.util.HashSet;
import java.util.Locale;
import java.util.Set;
import java.util.stream.Stream;

import megamek.logging.MMLogger;
import mekwars.common.House;
import mekwars.common.Unit;
import mekwars.common.util.BuildTableFile;
import mekwars.common.util.BuildTableLine;
import mekwars.common.util.UnitFileNames;
import mekwars.server.campaign.CampaignMain;
import mekwars.server.campaign.SUnit;

/** Finds units in the build tables of a faction, together with all tables to which these refer. */
final class FactionTables {
    private static final MMLogger LOGGER = MMLogger.create(FactionTables.class);
    private static final Path FOLDER = Path.of("data", "buildtables", "standard");

    private FactionTables() {}

    /**
     * @param name a name that a player has sent
     *
     * @return {@code true} if it is a faction or the common table, so that it cannot lead to other files
     */
    static boolean isTable(String name) {
        Stream<String> factions = CampaignMain.campaignMain.getData().getAllHouses().stream().map(House::getName);
        return Stream.concat(Stream.of("Common"), factions).anyMatch(known -> known.strip().equalsIgnoreCase(name.strip()));
    }

    /**
     * @param table the name of a faction, or of another table
     * @param unit  the unit
     *
     * @return {@code true} if the faction can build the unit
     */
    static boolean contains(String table, SUnit unit) {
        String type = (unit.getType() == Unit.MEK) ? "" : Unit.getTypeClassDesc(unit.getType());
        String ending = "_" + Unit.getWeightClassDesc(unit.getWeightClass()) + type + ".txt";
        Set<String> known = new HashSet<>();
        Deque<String> open = new ArrayDeque<>();
        open.add(table.strip());
        while (!open.isEmpty()) {
            String name = open.remove();
            Path file = FOLDER.resolve(name + ending);
            if (!known.add(name.toLowerCase(Locale.ROOT)) || !Files.exists(file)) {
                continue;
            }
            try {
                for (BuildTableLine line : BuildTableFile.read(file).lines()) {
                    if (line.isTable()) {
                        open.add(line.name());
                    } else if (unit.getUnitFilename().strip().equals(UnitFileNames.toFileName(line.name()))) {
                        return true;
                    }
                }
            } catch (IOException exception) {
                LOGGER.error(exception, "Unable to read the build table {}. Its units cannot be chosen.", file);
            }
        }
        return false;
    }
}
