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

/*
 * MekWars - Copyright (C) 2004
 *
 * Derived from MegaMekNET (http://www.sourceforge.net/projects/megameknet)
 *
 * This program is free software; you can redistribute it and/or modify it
 * under the terms of the GNU General Public License as published by the Free
 * Software Foundation; either version 2 of the License, or (at your option)
 * any later version.
 *
 * This program is distributed in the hope that it will be useful, but
 * WITHOUT ANY WARRANTY; without even the implied warranty of MERCHANTABILITY
 * or FITNESS FOR A PARTICULAR PURPOSE. See the GNU General Public License
 * for more details.
 */

/*
 * Created on 13.04.2004
 *
 */
package mekwars.server.campaign;

import java.io.File;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.InvalidPathException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Function;

import megamek.logging.MMLogger;
import mekwars.common.Unit;
import mekwars.common.util.BuildTableFile;
import mekwars.common.util.BuildTableLine;
import mekwars.common.util.UnitFileNames;


/**
 * Class which read in tables and returns random filenames.
 * <p>
 * The BuildTable class does NOT construct any units. Factories or direct building (welfare, rewards) are used to create
 * actual SUnits and add them to players.
 * <p>
 * {@link BuildTableFile} describes the files.
 *
 * Original author: Helge Richter
 */

public class BuildTable {
    private static final MMLogger LOGGER = MMLogger.create(BuildTable.class);

    //VARIABLES
    public static final String STANDARD = "standard";
    public static final String RARE = "rare";
    public static final String REWARD = "reward";
    public static final String TECH = "tech";
    /** In the maps of this class, marks an entry that is the table of another producer. */
    public static final String TABLE_MARK = "@";
    /** The file of the placeholder that is made when a table does not lead to a unit. */
    private static final String ERROR_UNIT = "Error OMG URFD.mtf";
    /** The number of tables to go through before giving up, for tables that only refer to each other. */
    private static final int MAX_TABLES = 1000;

    //NO CONSTRUCTOR. ALL METHODS STATIC

    /**
     * Method which randomly selects a unit to build (filename), given a producer, unit size, mode (rare, etc) and other
     * necessary data. This is used for all standard factory production.
     *
     * @param unitProducer the faction whose table is used first
     * @param size         the weight class, for example {@code Light}
     * @param type_id      the type of the unit, for example {@link Unit#MEK}
     * @param dir          the folder of the tables, for example {@link #STANDARD}
     *
     * @return the unit file
     */
    public static String getUnitFilename(String unitProducer, String size, int type_id, String dir) {
        return drawUnit(new File(getFileName(unitProducer, size, dir, type_id)),
              producer -> new File(getFileName(producer, size, dir, type_id)));
    }

    /**
     * @param unitFile what {@link #getUnitFilename} returned
     *
     * @return {@code true} if there was no table with a unit
     */
    public static boolean isErrorUnit(String unitFile) {
        return ERROR_UNIT.equals(unitFile);
    }

    /**
     * Draws an entry from a table, and goes on with another table as long as the entry is one.
     *
     * @param firstTable the table to start with
     * @param tables     finds the table of a producer
     *
     * @return the unit file
     */
    private static String drawUnit(File firstTable, Function<String, File> tables) {
        File file = firstTable;
        for (int count = 0; count < MAX_TABLES; count++) {
            List<BuildTableLine> lines = readLines(file);
            int totalWeight = lines.stream().mapToInt(BuildTableLine::weight).sum();
            if (totalWeight < 1) {
                return ERROR_UNIT;
            }
            BuildTableLine line = getLine(lines, CampaignMain.campaignMain.getRandomNumber(totalWeight));
            if (!line.isTable()) {
                return UnitFileNames.toFileName(line.name());
            }
            file = tables.apply(line.name());
        }
        LOGGER.error("The build table {} refers only to other tables. Add units to it.", firstTable);
        return ERROR_UNIT;
    }

    private static BuildTableLine getLine(List<BuildTableLine> lines, int number) {
        int rest = number;
        for (BuildTableLine line : lines) {
            rest -= line.weight();
            if (rest < 0) {
                return line;
            }
        }
        return lines.getLast();
    }

    /**
     * Reads the entries of a table. Units have the name that is in the file, see {@link UnitFileNames#toFileName}.
     *
     * @param file the table
     *
     * @return the entries; empty if the file cannot be read
     */
    public static List<BuildTableLine> readLines(File file) {
        try {
            BuildTableFile table = BuildTableFile.read(file.toPath());
            if (!table.problems().isEmpty()) {
                LOGGER.warn("Correct these lines of the build table {}: {}", file, table.problems());
            }
            return table.lines();
        } catch (IOException | InvalidPathException exception) {
            LOGGER.error(exception, "Unable to read the build table {}", file);
            return List.of();
        }
    }

    /**
     * Reads the units of a table, without those of the tables that it refers to.
     *
     * @param file the table
     *
     * @return the unit files
     *
     * @throws IOException if the file cannot be read
     */
    public static List<String> readUnitFiles(File file) throws IOException {
        return BuildTableFile.read(file.toPath())
                     .lines()
                     .stream()
                     .filter(line -> !line.isTable())
                     .map(line -> UnitFileNames.toFileName(line.name()))
                     .toList();
    }

    /**
     * @param faction The Faction (i.e. - founder, Davion)
     * @param weightclass The weight class (i.e. - Light)
     * @param dir     The Directory (i.e. - standard, rare)
     * @param Type    The Type of Entity (i.e. - Unit.MEK, Unit.VEHICLE)
     *
     * @return the Productionlist
     */
    public static String getFileName(String faction, String weightclass, String dir, int Type) {
        /*
         * Build the Filename, using patterns:
         * FACTION_SIZE.txt or FACTION_SIZE&TYPE.txt
         *  ex: Davion_Assault.txt
         *  ex: Marik_LightVehicle
         *  ex: WardenClan_HeavyBattleArmor.txt
         *  ex: FadeFalcon_MediumProtoMek.txt
         *
         * and the path, the same way: ./data/buildtables/YEAR/
         *  ex: ./data/buildtables/3025/
         *  ex: ./data/buildtables/3130/
         */
        String addon = "";
        if (Type != Unit.MEK) {addon = Unit.getTypeClassDesc(Type);}
        String result = "./data/buildtables/" + dir + "/" + faction + "_" + weightclass + addon + ".txt";
        if (!new java.io.File(result).exists()) {
            if (!result.trim().toLowerCase().endsWith(".txt")) {
                LOGGER.error("Unable to find build table file " +
                                      result +
                                      " using ./data/buildtables/" +
                                      dir +
                                      "/Common_" +
                                      weightclass +
                                      addon +
                                      ".txt");
            }
            result = "./data/buildtables/" + dir + "/Common_" + weightclass + addon + ".txt";
        }
        return result;
    }

    /**
     * @param faction     the name of the faction
     * @param weightClass the weight class, for example "Light"
     * @param folder      the folder, for example {@link #STANDARD}
     * @param type        the type of the units, for example {@link Unit#MEK}
     *
     * @return the file for the faction's own table. Unlike {@link #getFileName}, it is never the table for all factions,
     *       and it may not exist
     */
    public static File getFactionFile(String faction, String weightClass, String folder, int type) {
        String suffix = (type == Unit.MEK) ? "" : Unit.getTypeClassDesc(type);
        return new File("./data/buildtables/" + folder + "/" + faction + "_" + weightClass + suffix + ".txt");
    }

    /**
     * Method which randomly selects a unit to build (filename), given only a filename. This is used only to produce
     * welfare units.
     *
     * @param unitFileName the path of the table; the tables that it refers to are in the same folder
     *
     * @return the unit file
     */
    public static String getUnitFilename(String unitFileName) {
        File table = new File(unitFileName);
        String suffix = BuildTableFile.getClassSuffix(BuildTableFile.getTitle(table.toPath()));
        return drawUnit(table, producer -> new File(table.getParentFile(), producer + suffix + ".txt"));
    }

    public static String getTechFileName(String faction, String weightclass, int Type) {
        /*
         * Build the Filename, using patterns:
         * FACTION_SIZE.txt or FACTION_SIZE&TYPE.txt
         *  ex: Davion_Assault.txt
         *  ex: Marik_LightVehicle
         *  ex: WardenClan_HeavyBattleArmor.txt
         *  ex: FadeFalcon_MediumProtoMek.txt
         *
         * and the path, the same way: ./data/buildtables/YEAR/
         *  ex: ./data/buildtables/3025/
         *  ex: ./data/buildtables/3130/
         */
        String addon = "";
        if (Type != Unit.MEK) {addon = Unit.getTypeClassDesc(Type);}
        String result = "./data/buildtables/" +
                              mekwars.server.campaign.BuildTable.TECH +
                              "/" +
                              faction +
                              "_" +
                              weightclass +
                              addon +
                              ".txt";
        if (!new java.io.File(result).exists()) {
            result = "";
        }
        return result;
    }

    public static void saveBuildTableFile(String name, String folder,
          java.util.concurrent.ConcurrentHashMap<String, Integer> unitHolder) {
        java.io.File prodFile = new java.io.File("./data/buildtables/" + folder + "/" + name);

        mekwars.server.campaign.BuildTable.saveBuildTableFile(prodFile, unitHolder);
    }

    /**
     * Writes a table in the syntax of MegaMek. A file that is there in the old syntax keeps it.
     *
     * @param file       the file of the table
     * @param unitHolder the entries as in {@link #loadBuildTable(File)}
     */
    public static void saveBuildTableFile(File file, ConcurrentHashMap<String, Integer> unitHolder) {
        try {
            Path path = file.toPath();
            boolean isOldSyntax = Files.exists(path) && isOldSyntax(BuildTableFile.read(path));
            List<BuildTableLine> lines = new ArrayList<>();
            for (Map.Entry<String, Integer> entry : unitHolder.entrySet()) {
                String name = entry.getKey();
                boolean isTable = name.startsWith(TABLE_MARK);
                if (isTable) {
                    name = name.substring(TABLE_MARK.length());
                } else if (!isOldSyntax) {
                    name = UnitFileNames.toUnitName(name);
                }
                lines.add(new BuildTableLine(entry.getValue(), name, isTable));
            }
            List<String> text = isOldSyntax ? BuildTableFile.toOldSyntax(lines)
                                      : BuildTableFile.toRat(BuildTableFile.getTitle(path), lines);
            Files.write(path, text, StandardCharsets.UTF_8);
        } catch (IOException exception) {
            LOGGER.error(exception, "Unable to write the build table {}", file);
        }
    }

    private static boolean isOldSyntax(BuildTableFile table) {
        return !table.isRat() && !table.lines().isEmpty();
    }

    /**
     * Reads the entries of a table.
     *
     * @param prodFile the file of the table
     *
     * @return the weights by unit file, or by {@link #TABLE_MARK} and producer for other tables; empty if the file cannot
     *       be read
     */
    public static ConcurrentHashMap<String, Integer> loadBuildTable(File prodFile) {
        ConcurrentHashMap<String, Integer> unitHolder = new ConcurrentHashMap<>();
        for (BuildTableLine line : readLines(prodFile)) {
            String key = line.isTable() ? (TABLE_MARK + line.name()) : UnitFileNames.toFileName(line.name());
            unitHolder.merge(key, line.weight(), Integer::sum);
        }
        return unitHolder;
    }
}
