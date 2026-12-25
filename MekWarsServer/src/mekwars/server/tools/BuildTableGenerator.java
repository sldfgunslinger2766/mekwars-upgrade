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

import java.util.ArrayList;
import java.util.Collection;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.TreeMap;
import java.util.function.UnaryOperator;

import mekwars.common.Unit;
import mekwars.common.util.BuildTableFile;
import mekwars.common.util.BuildTableLine;

/**
 * Makes the build tables for the factions of a campaign.
 * <ul>
 * <li>{@code standard} has what factories make: a table for each faction, type and weight class.</li>
 * <li>{@code reward} has the same tables for units that players get for reward points. Their equipment can be better.</li>
 * <li>The Common tables have the units that are common in the Inner Sphere. The server uses them for factions without a
 * table of their own.</li>
 * <li>The Rare tables have what factions have beyond the Common tables. The black market sells the units of those in
 * {@code rare}, and the tables for welfare units can refer to those in {@code standard}.</li>
 * </ul>
 */
final class BuildTableGenerator {
    /** The tables for factions without their own. */
    static final String COMMON = "Common";
    /** The tables of the black market. */
    static final String RARE = "Rare";
    /** The collective faction of the map generator, and what MegaMek calls it. */
    private static final Map<String, String> OTHER_KEYS = Map.of("PER", "Periphery");
    /** MegaMek's code for the Inner Sphere in general. */
    private static final String INNER_SPHERE = "IS";
    /** Before this year the Clans are unknown in the Inner Sphere, so nobody there sells their units. */
    private static final int CLAN_INVASION = 3049;
    /** A smaller chance is left out, as the weights are whole numbers. */
    private static final double SMALLEST_WEIGHT = 0.5;
    /** Tiny differences in the sum of the chances must not decide how a half is rounded. */
    private static final double ROUNDING_TOLERANCE = 1.0e-6;

    private final UnitSource source;
    private final Settings settings;
    private final UnaryOperator<String> unitNames;
    private final Map<String, String> knownUnitNames = new HashMap<>();
    private final Map<UnitSource.Query, Map<String, Double>> knownChances = new HashMap<>();
    private final Map<String, List<String>> tables = new TreeMap<>();

    /**
     * A faction of the campaign.
     *
     * @param name the name in the campaign, which is also that of its tables
     * @param key  MegaMek's code; it is the abbreviation in {@code factions.xml}
     */
    record CampaignFaction(String name, String key) {}

    /**
     * What to generate.
     *
     * @param year          the game year
     * @param unitTypes     the types of units, for example {@link Unit#MEK}
     * @param quality       the quality of the units from factories, see {@link UnitSource.Query#quality()}
     * @param rewardQuality the quality of reward units
     * @param totalWeight   about what the weights in a table add up to
     */
    record Settings(int year, List<Integer> unitTypes, int quality, int rewardQuality, int totalWeight) {}

    /**
     * The generated tables.
     *
     * @param tables              the lines of each table by its path below the folder of the build tables
     * @param factionTables       the number of standard tables by faction
     * @param factionsWithoutData the factions that MegaMek has no units for, and that use the Common tables
     */
    record Result(Map<String, List<String>> tables, Map<String, Integer> factionTables,
          List<String> factionsWithoutData) {}

    /**
     * @param source    says which units the factions have
     * @param settings  what to generate
     * @param unitNames finds the name of a unit for its file
     */
    BuildTableGenerator(UnitSource source, Settings settings, UnaryOperator<String> unitNames) {
        this.source = source;
        this.settings = settings;
        this.unitNames = unitNames;
    }

    /**
     * Makes all tables.
     *
     * @param factions the factions of the campaign
     *
     * @return the tables
     */
    Result generate(Collection<CampaignFaction> factions) {
        List<CampaignFaction> knownFactions = new ArrayList<>();
        List<String> factionsWithoutData = new ArrayList<>();
        for (CampaignFaction faction : factions) {
            String key = OTHER_KEYS.getOrDefault(faction.key(), faction.key());
            if (source.hasFaction(key)) {
                knownFactions.add(new CampaignFaction(faction.name(), key));
            } else {
                factionsWithoutData.add(faction.name());
            }
        }

        Map<String, Integer> factionTables = new TreeMap<>();
        for (int unitType : settings.unitTypes()) {
            for (int weightClass : getWeightClasses(unitType)) {
                for (CampaignFaction faction : knownFactions) {
                    boolean isAdded = addTable("standard", faction.name(), unitType, weightClass,
                          getChances(faction.key(), unitType, weightClass, settings.quality()));
                    factionTables.merge(faction.name(), isAdded ? 1 : 0, Integer::sum);
                    addTable("reward", faction.name(), unitType, weightClass,
                          getChances(faction.key(), unitType, weightClass, settings.rewardQuality()));
                }
                addSharedTables(knownFactions, unitType, weightClass);
            }
        }
        return new Result(tables, factionTables, factionsWithoutData);
    }

    private void addSharedTables(List<CampaignFaction> factions, int unitType, int weightClass) {
        Map<String, Double> common = getChances(INNER_SPHERE, unitType, weightClass, settings.quality());
        addTable("standard", COMMON, unitType, weightClass, common);
        addTable("reward", COMMON, unitType, weightClass,
              getChances(INNER_SPHERE, unitType, weightClass, settings.rewardQuality()));

        Map<String, Double> rare = new TreeMap<>();
        for (CampaignFaction faction : factions) {
            if ((settings.year() >= CLAN_INVASION) || !source.isClan(faction.key())) {
                getChances(faction.key(), unitType, weightClass, settings.rewardQuality())
                      .forEach((unit, chance) -> rare.merge(unit, chance, Double::sum));
            }
        }
        rare.keySet().removeAll(common.keySet());
        Map<String, Double> rareOrCommon = rare.isEmpty() ? common : rare;
        // welfare tables can refer to the one in standard
        addTable("standard", RARE, unitType, weightClass, rareOrCommon);
        addTable("reward", RARE, unitType, weightClass, rareOrCommon);
        addTable("rare", RARE, unitType, weightClass, rareOrCommon);
        addTable("rare", COMMON, unitType, weightClass, common);
    }

    private Map<String, Double> getChances(String faction, int unitType, int weightClass, int quality) {
        return knownChances.computeIfAbsent(new UnitSource.Query(faction, unitType, weightClass, quality),
              source::getChances);
    }

    /** Infantry has no weight classes, so all of it is light. */
    private static List<Integer> getWeightClasses(int unitType) {
        return (unitType == Unit.INFANTRY) ? List.of(Unit.LIGHT)
                     : List.of(Unit.LIGHT, Unit.MEDIUM, Unit.HEAVY, Unit.ASSAULT);
    }

    private boolean addTable(String folder, String producer, int unitType, int weightClass,
          Map<String, Double> chances) {
        List<BuildTableLine> lines = toLines(chances);
        if (lines.isEmpty()) {
            return false;
        }
        String title = producer +
                             "_" +
                             Unit.getWeightClassDesc(weightClass) +
                             ((unitType == Unit.MEK) ? "" : Unit.getTypeClassDesc(unitType));
        tables.put(folder + "/" + title + ".txt", BuildTableFile.toRat(title, lines));
        return true;
    }

    /** @return the units with whole numbers as weights, the most common ones first */
    private List<BuildTableLine> toLines(Map<String, Double> chances) {
        double sum = chances.values().stream().mapToDouble(Double::doubleValue).sum();
        // in a table with very many units each of them can be rare
        double largest = chances.values().stream().mapToDouble(Double::doubleValue).max().orElse(0);
        double factor = Math.max(settings.totalWeight() / sum, SMALLEST_WEIGHT / largest);
        List<BuildTableLine> lines = new ArrayList<>();
        chances.forEach((file, chance) -> {
            int weight = (int) Math.round((chance * factor) + ROUNDING_TOLERANCE);
            if (weight > 0) {
                lines.add(new BuildTableLine(weight, knownUnitNames.computeIfAbsent(file, unitNames), false));
            }
        });
        lines.sort(Comparator.comparingInt(BuildTableLine::weight).reversed()
                         .thenComparing(line -> line.name().toLowerCase(Locale.ROOT)));
        return lines;
    }
}
