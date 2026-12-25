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
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

import jakarta.annotation.Nullable;
import megamek.client.ratgenerator.FactionRecord;
import megamek.client.ratgenerator.ModelRecord;
import megamek.client.ratgenerator.RATGenerator;
import megamek.client.ratgenerator.SalvageChance;
import megamek.client.ratgenerator.UnitTable;
import megamek.common.loaders.MekSummary;
import megamek.common.loaders.MekSummaryCache;
import megamek.common.units.EntityMovementMode;
import megamek.common.units.EntityWeightClass;
import megamek.common.units.UnitType;
import mekwars.common.Unit;
import mekwars.common.util.UnitFileNames;

/**
 * Takes the units of a faction from the random assignment tables of MegaMek's force generator.
 */
final class ForceGeneratorSource implements UnitSource {
    /** As in the force generator, salvage is somewhat older than the units of the faction itself. */
    private static final int SALVAGE_AGE = 5;
    private static final long LOAD_TIMEOUT_MILLISECONDS = 300_000;
    private static final long POLL_MILLISECONDS = 100;
    private static final List<EntityMovementMode> GROUND_AND_VTOL = List.of(EntityMovementMode.TRACKED,
          EntityMovementMode.WHEELED, EntityMovementMode.HOVER, EntityMovementMode.WIGE, EntityMovementMode.VTOL);

    private final RATGenerator generator;
    private final int year;
    private final boolean hasVtols;

    private ForceGeneratorSource(RATGenerator generator, int year, boolean hasVtols) {
        this.generator = generator;
        this.year = year;
        this.hasVtols = hasVtols;
    }

    /**
     * Loads the units and the force generator, which takes up to a few minutes when MegaMek has no unit cache yet.
     *
     * @param year     the game year
     * @param hasVtols {@code true} to have VTOLs among the vehicles
     *
     * @return the source
     *
     * @throws IOException if the data of the force generator cannot be loaded
     */
    static ForceGeneratorSource load(int year, boolean hasVtols) throws IOException {
        // The force generator only waits for a moment, and has no units if they are not there by then
        MekSummaryCache.getInstance().getAllMeks();
        RATGenerator generator = RATGenerator.getInstance();
        long end = System.currentTimeMillis() + LOAD_TIMEOUT_MILLISECONDS;
        while (!generator.isInitialized() && (System.currentTimeMillis() < end)) {
            try {
                Thread.sleep(POLL_MILLISECONDS);
            } catch (InterruptedException exception) {
                Thread.currentThread().interrupt();
                throw new IOException(exception);
            }
        }
        if (!generator.isInitialized() || generator.getEraSet().isEmpty()) {
            throw new IOException(FactionGeneratorMessages.get("unitTables.noData"));
        }
        generator.loadYear(year);
        return new ForceGeneratorSource(generator, year, hasVtols);
    }

    @Override
    public boolean hasFaction(String faction) {
        FactionRecord record = generator.getFaction(faction);
        return (record != null) && record.isActiveInYear(year);
    }

    @Override
    public boolean isClan(String faction) {
        FactionRecord record = generator.getFaction(faction);
        return (record != null) && record.isClan();
    }

    @Override
    public Map<String, Double> getChances(Query query) {
        FactionRecord faction = generator.getFaction(query.faction());
        if (faction == null) {
            return Map.of();
        }
        String rating = getRating(faction, query.quality());
        UnitTable table = findTable(faction, faction, year, rating, query);
        if (!table.hasUnits()) {
            return Map.of();
        }
        SalvageChance salvage = table.getSalvageChance();
        Map<Map<String, Double>, Double> salvageTables = new HashMap<>();
        for (Map.Entry<FactionRecord, Double> source : salvage.factionWeights().entrySet()) {
            Map<String, Double> units =
                  toChances(findTable(source.getKey(), faction, year - SALVAGE_AGE, rating, query));
            // the force generator picks another faction if one has no units
            if (!units.isEmpty()) {
                salvageTables.merge(units, source.getValue(), Double::sum);
            }
        }
        return addSalvage(toChances(table), salvageTables, salvage.percent() / 100);
    }

    /**
     * Puts the salvage into the table, because MekWars does not roll for it separately.
     *
     * @param ownUnits      the chances of the faction's own units
     * @param salvageTables the tables of the factions that the salvage comes from, with their weights
     * @param salvageChance the chance that a unit is salvage, from 0 to 1
     *
     * @return the chances of all units
     */
    static Map<String, Double> addSalvage(Map<String, Double> ownUnits, Map<Map<String, Double>, Double> salvageTables,
          double salvageChance) {
        double totalWeight = salvageTables.values().stream().mapToDouble(Double::doubleValue).sum();
        if (totalWeight <= 0) {
            return ownUnits;
        }
        Map<String, Double> result = new TreeMap<>();
        ownUnits.forEach((unit, chance) -> result.put(unit, chance * (1 - salvageChance)));
        salvageTables.forEach((units, weight) -> units.forEach(
              (unit, chance) -> result.merge(unit, chance * salvageChance * weight / totalWeight, Double::sum)));
        return result;
    }

    private UnitTable findTable(FactionRecord faction, FactionRecord user, int tableYear, @Nullable String rating,
          Query query) {
        List<EntityMovementMode> movementModes =
              (hasVtols && (query.unitType() == Unit.VEHICLE)) ? GROUND_AND_VTOL : List.of();
        return UnitTable.findTable(faction, getMegaMekType(query.unitType()), tableYear, rating,
              getMegaMekWeights(query.unitType(), query.weightClass()), ModelRecord.NETWORK_NONE, movementModes,
              List.of(), 0, user);
    }

    private static Map<String, Double> toChances(UnitTable table) {
        double total = 0;
        for (int index = 0; index < table.getNumEntries(); index++) {
            total += table.getEntryWeight(index);
        }
        Map<String, Double> result = new TreeMap<>();
        for (int index = 0; index < table.getNumEntries(); index++) {
            MekSummary unit = table.getMekSummary(index);
            if (unit != null) {
                result.merge(UnitFileNames.toFileName(unit), table.getEntryWeight(index) / total, Double::sum);
            }
        }
        return result;
    }

    /** @return the name that the faction has for the quality, for example C or Second Line; {@code null} for any */
    private static @Nullable String getRating(FactionRecord faction, int quality) {
        List<String> ratings = faction.getRatingLevelSystem();
        if ((quality == ANY_QUALITY) || (ratings.size() < 2)) {
            return null;
        }
        // the ratings go from the worst to the best
        return ratings.get(Math.round((quality - 1) * (ratings.size() - 1) / (BEST_QUALITY - 1.0f)));
    }

    private static int getMegaMekType(int unitType) {
        return switch (unitType) {
            case Unit.MEK -> UnitType.MEK;
            case Unit.VEHICLE -> UnitType.TANK;
            case Unit.INFANTRY -> UnitType.INFANTRY;
            case Unit.BATTLEARMOR -> UnitType.BATTLE_ARMOR;
            case Unit.PROTOMEK -> UnitType.PROTOMEK;
            case Unit.AERO -> UnitType.AEROSPACE_FIGHTER;
            default -> throw new IllegalArgumentException("Unknown unit type " + unitType);
        };
    }

    /** MekWars has four weight classes: ultralight units are light, and superheavy ones are assault units. */
    private static List<Integer> getMegaMekWeights(int unitType, int weightClass) {
        if (unitType == Unit.INFANTRY) {
            return List.of();
        }
        return switch (weightClass) {
            case Unit.LIGHT -> List.of(EntityWeightClass.WEIGHT_ULTRA_LIGHT, EntityWeightClass.WEIGHT_LIGHT);
            case Unit.MEDIUM -> List.of(EntityWeightClass.WEIGHT_MEDIUM);
            case Unit.HEAVY -> List.of(EntityWeightClass.WEIGHT_HEAVY);
            case Unit.ASSAULT -> List.of(EntityWeightClass.WEIGHT_ASSAULT, EntityWeightClass.WEIGHT_SUPER_HEAVY);
            default -> throw new IllegalArgumentException("Unknown weight class " + weightClass);
        };
    }
}
