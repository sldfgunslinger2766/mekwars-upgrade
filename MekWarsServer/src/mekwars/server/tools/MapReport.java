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

import java.util.Collection;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.TreeSet;

import org.jspecify.annotations.Nullable;

/**
 * Collects what an operator should know about a generated map, and writes it as a Markdown file.
 */
final class MapReport {
    private final Map<String, Integer> worldsByFaction = new TreeMap<>();
    private final Map<String, Integer> worldsByBiome = new TreeMap<>();
    private final Map<String, Integer> mergedOwners = new TreeMap<>();
    private final Map<String, Integer> otherOwners = new TreeMap<>();
    private final Map<String, Integer> factories = new TreeMap<>();
    private final Set<String> lostFactories = new TreeSet<>();
    private final Set<String> renamedWorlds = new LinkedHashSet<>();
    private final Set<String> missingValues = new LinkedHashSet<>();
    private final Set<String> movedWorlds = new TreeSet<>();
    private final Set<String> lostWorlds = new TreeSet<>();
    private final Set<String> leftOutWorlds = new TreeSet<>();
    private final Set<String> hiddenWorlds = new TreeSet<>();
    private Collection<String> unusedMaps = List.of();
    private Collection<String> landlessFactions = List.of();
    private int worldCount;
    private int abandonedCount;
    private int connectorCount;

    void countAbandonedWorld() {
        abandonedCount++;
    }

    void countConnector() {
        connectorCount++;
    }

    void addRenamedWorld(String canonName, String name) {
        renamedWorlds.add("%s: %s".formatted(canonName, name));
    }

    void addMissingValue(String world, String value, Object replacement) {
        missingValues.add("%s: %s, %s".formatted(world, value, replacement));
    }

    void addMergedOwner(String owner) {
        mergedOwners.merge(owner, 1, Integer::sum);
    }

    /**
     * @param owner      the codes of the owners in MegaMek, of which at least one does not exist in the campaign
     * @param otherOwner the codes of the earlier or later owners, which now have the world
     */
    void addOtherOwner(String owner, String otherOwner) {
        otherOwners.merge("%s \u2192 %s".formatted(owner, otherOwner), 1, Integer::sum);
    }

    /**
     * @param world    a world that no faction of the campaign can own
     * @param owners   the codes of its owners in MegaMek
     * @param isHidden {@code true} if it stays on the map as a system that players do not see
     */
    void addRemovedWorld(String world, Collection<String> owners, boolean isHidden) {
        (isHidden ? hiddenWorlds : leftOutWorlds).add("%s: %s".formatted(world, String.join(", ", owners)));
    }

    void addFactory(String world) {
        factories.merge(world, 1, Integer::sum);
    }

    void addLostFactory(String world) {
        lostFactories.add(world);
    }

    /**
     * @param oldWorld a world of the previous map that has no namesake
     * @param newWorld the world at the same place, or {@code null} if there is none
     */
    void addOldWorld(String oldWorld, @Nullable String newWorld) {
        if (newWorld == null) {
            lostWorlds.add(oldWorld);
        } else {
            movedWorlds.add("%s: %s".formatted(oldWorld, newWorld));
        }
    }

    void addWorld(Collection<String> owners, Collection<String> biomes) {
        worldCount++;
        owners.forEach(owner -> worldsByFaction.merge(owner, 1, Integer::sum));
        biomes.forEach(biome -> worldsByBiome.merge(biome, 1, Integer::sum));
    }

    void setUnusedMaps(Collection<String> maps) {
        unusedMaps = maps;
    }

    void setLandlessFactions(Collection<String> factions) {
        landlessFactions = factions;
    }

    /**
     * @return the number of worlds on the map, without the training world and the hidden systems
     */
    int getWorldCount() {
        return worldCount;
    }

    /**
     * @return the number of systems that players do not see: connector systems and hidden worlds
     */
    int getConnectorCount() {
        return connectorCount;
    }

    /**
     * @param year the game year of the map
     *
     * @return the text of the report
     */
    String write(int year) {
        StringBuilder text = new StringBuilder();
        text.append("# ").append(FactionGeneratorMessages.get("map.title", String.valueOf(year))).append("\n\n");
        text.append(FactionGeneratorMessages.get("map.summary", worldCount, connectorCount - hiddenWorlds.size(), abandonedCount))
              .append("\n\n");
        text.append(FactionGeneratorMessages.get("map.year", String.valueOf(year))).append('\n');
        appendCounts(text, "map.factions", worldsByFaction);
        appendList(text, "map.landless", landlessFactions);
        appendCounts(text, "map.otherOwner", otherOwners);
        appendCounts(text, "map.merged", mergedOwners);
        appendList(text, "map.leftOut", leftOutWorlds);
        appendList(text, "map.hidden", hiddenWorlds);
        appendCounts(text, "map.biomes", worldsByBiome);
        appendCounts(text, "map.factories", factories);
        appendList(text, "map.lostFactories", lostFactories);
        appendList(text, "map.moved", movedWorlds);
        appendList(text, "map.lost", lostWorlds);
        appendList(text, "map.renamed", renamedWorlds);
        appendList(text, "map.missing", missingValues);
        appendList(text, "map.unusedMaps", unusedMaps);
        return text.toString();
    }

    private static void appendCounts(StringBuilder text, String titleKey, Map<String, Integer> counts) {
        appendList(text, titleKey, counts.entrySet().stream()
              .map(entry -> "%s: %d".formatted(entry.getKey(), entry.getValue()))
              .toList());
    }

    private static void appendList(StringBuilder text, String titleKey, Collection<String> lines) {
        if (!lines.isEmpty()) {
            text.append("\n## ").append(FactionGeneratorMessages.get(titleKey)).append("\n\n");
            lines.forEach(line -> text.append("- ").append(line).append('\n'));
        }
    }
}
