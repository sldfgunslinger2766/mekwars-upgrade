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
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.stream.Collectors;
import java.util.stream.Stream;

import megamek.common.units.EntityWeightClass;
import megamek.common.units.UnitType;
import megamek.common.util.BuildingBlock;
import mekwars.common.Unit;

/**
 * What a unit file of MegaMek says about the production of the unit.
 *
 * @param unitType    the type in MekWars, for example {@link Unit#MEK}, or {@link #NO_TYPE}
 * @param typeName    the type as it is in the file
 * @param weightClass the weight class in MekWars, for example {@link Unit#LIGHT}
 * @param year        the year in which the unit was introduced, or 0 if it is not known
 * @param isClan      {@code true} if the unit has a Clan chassis
 * @param sites       where the unit is made
 */
record UnitFile(int unitType, String typeName, int weightClass, int year, boolean isClan, List<Site> sites) {
    /** The type of units that no factory of MekWars can make, such as buildings. */
    static final int NO_TYPE = -1;

    private static final String MEK_EXTENSION = ".mtf";
    private static final String BLOCK_EXTENSION = ".blk";
    /** Separates the manufacturers, and in the same order their worlds. */
    private static final String SEPARATOR = "\\|";
    /** The first weight class that MekWars has too; the others follow in the same order. */
    private static final int FIRST_WEIGHT_CLASS = EntityWeightClass.WEIGHT_LIGHT;

    /**
     * A place of production.
     *
     * @param manufacturer the company, or an empty text
     * @param world        the text for the primary factory: usually a world, sometimes with a place on it
     */
    record Site(String manufacturer, String world) {}

    /**
     * Reads all unit files in a folder and the folders below it.
     *
     * @param folder the folder
     *
     * @return the units, in the order of their paths
     *
     * @throws IOException if a file cannot be read
     */
    static List<UnitFile> readAll(Path folder) throws IOException {
        List<Path> files;
        try (Stream<Path> found = Files.walk(folder)) {
            files = found.filter(file -> isMekFile(file) || hasExtension(file, BLOCK_EXTENSION)).sorted().toList();
        }
        List<UnitFile> units = new ArrayList<>();
        for (Path file : files) {
            units.add(read(file));
        }
        return units;
    }

    /**
     * Reads a unit file.
     *
     * @param file the file; its extension is {@code .mtf} for Meks, and {@code .blk} for everything else
     *
     * @return the unit
     *
     * @throws IOException if the file cannot be read
     */
    static UnitFile read(Path file) throws IOException {
        return isMekFile(file) ? readMek(file) : readBlocks(file);
    }

    private static boolean isMekFile(Path file) {
        return hasExtension(file, MEK_EXTENSION);
    }

    private static boolean hasExtension(Path file, String extension) {
        return file.getFileName().toString().toLowerCase(Locale.ROOT).endsWith(extension);
    }

    private static UnitFile readMek(Path file) throws IOException {
        // some old files are not UTF-8, which this way of reading accepts
        String text = new String(Files.readAllBytes(file), StandardCharsets.UTF_8);
        Map<String, String> values = text.lines()
              .filter(line -> line.indexOf(':') > 0)
              .map(line -> line.split(":", 2))
              .collect(Collectors.toMap(parts -> parts[0].trim().toLowerCase(Locale.ROOT), parts -> parts[1].trim(),
                    (first, second) -> first));
        double tonnage = parseNumber(values.getOrDefault("mass", ""));
        return new UnitFile(Unit.MEK, "Mek", toWeightClass(Unit.MEK, tonnage),
              (int) parseNumber(values.getOrDefault("era", "")), isClan(values.getOrDefault("techbase", "")),
              toSites(values.getOrDefault("manufacturer", ""), values.getOrDefault("primaryfactory", "")));
    }

    private static UnitFile readBlocks(Path file) throws IOException {
        BuildingBlock blocks;
        try (InputStream input = Files.newInputStream(file)) {
            blocks = new BuildingBlock(input);
        }
        String typeName = getText(blocks, "UnitType");
        int unitType = toUnitType(typeName);
        int weightClass = (unitType == Unit.BATTLEARMOR)
              ? limitWeightClass((int) parseNumber(getText(blocks, "weightclass")))
              : toWeightClass(unitType, parseNumber(getText(blocks, "tonnage")));
        return new UnitFile(unitType, typeName, weightClass, (int) parseNumber(getText(blocks, "year")),
              isClan(getText(blocks, "type")),
              toSites(getText(blocks, "manufacturer"), getText(blocks, "primaryFactory")));
    }

    private static String getText(BuildingBlock blocks, String name) {
        return blocks.getDataAsString(name)[0].trim();
    }

    private static double parseNumber(String text) {
        try {
            return Double.parseDouble(text);
        } catch (NumberFormatException exception) {
            return 0;
        }
    }

    private static boolean isClan(String techBase) {
        return techBase.startsWith("Clan") || techBase.contains("Clan Chassis");
    }

    /**
     * Finds the type of factory for a unit. These are the types of {@link Unit#getEntityType}, except that
     * buildings and handheld weapons have none, because players cannot have them.
     *
     * @param typeName the type in a {@code .blk} file, as in MegaMek's {@code MekFileParser}
     *
     * @return the type in MekWars, or {@link #NO_TYPE}
     */
    static int toUnitType(String typeName) {
        return switch (typeName) {
            // CHECKSTYLE IGNORE ForbiddenWords FOR 1 LINES
            case "Mek", "Mech" -> Unit.MEK;
            case "Tank", "Naval", "Surface", "Hydrofoil", "VTOL", "SupportTank", "LargeSupportTank", "SupportVTOL" ->
                  Unit.VEHICLE;
            case "Infantry" -> Unit.INFANTRY;
            // CHECKSTYLE IGNORE ForbiddenWords FOR 1 LINES
            case "ProtoMek", "ProtoMech" -> Unit.PROTOMEK;
            case "BattleArmor" -> Unit.BATTLEARMOR;
            case "Aero", "AeroSpaceFighter", "ConvFighter", "FixedWingSupport", "SmallCraft", "Dropship", "Jumpship",
                 "Warship", "SpaceStation" -> Unit.AERO;
            default -> NO_TYPE;
        };
    }

    private static int toWeightClass(int unitType, double tonnage) {
        int megaMekType = switch (unitType) {
            case Unit.MEK -> UnitType.MEK;
            case Unit.VEHICLE -> UnitType.TANK;
            case Unit.PROTOMEK -> UnitType.PROTOMEK;
            // large spacecraft are heavy, the highest class of fighters and of their build tables
            case Unit.AERO -> UnitType.AEROSPACE_FIGHTER;
            default -> UnitType.INFANTRY;
        };
        return limitWeightClass(EntityWeightClass.getWeightClass(tonnage, UnitType.getTypeName(megaMekType)));
    }

    /** MekWars has four weight classes: ultralight units are light, and superheavy ones are assault units. */
    private static int limitWeightClass(int megaMekWeightClass) {
        return Math.clamp(megaMekWeightClass - FIRST_WEIGHT_CLASS, Unit.LIGHT, Unit.ASSAULT);
    }

    /**
     * Pairs the manufacturers with the worlds.
     *
     * @param manufacturers the companies, separated by {@code |}
     * @param worlds        the worlds of these companies in the same order; one company can also have several worlds
     *
     * @return the places of production
     */
    static List<Site> toSites(String manufacturers, String worlds) {
        String[] companies = manufacturers.split(SEPARATOR);
        String[] places = worlds.split(SEPARATOR);
        List<Site> sites = new ArrayList<>();
        for (int index = 0; index < places.length; index++) {
            if (!places[index].isBlank()) {
                String company = companies[Math.min(index, companies.length - 1)];
                sites.add(new Site(company.trim(), places[index].trim()));
            }
        }
        return sites;
    }
}
