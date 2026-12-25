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
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.TreeSet;
import java.util.stream.Collectors;

import megamek.common.universe.Faction2;
import megamek.common.universe.Factions2;
import mekhq.campaign.universe.PlanetarySystem;

/**
 * Makes the map of a new campaign from MegaMek's star systems: {@code planets.xml}, and the terrains and climates that
 * it needs in {@code terrain.xml} and {@code advterr.xml}. The owners are the factions of the {@link FactionGenerator}.
 * <p>
 * Worlds of a faction that is not in the generated {@code factions.xml} go to a collective faction, "Periphery", which
 * is added to the file if it is needed.
 */
final class MapGenerator {
    static final String PLANETS = "planets.xml";
    static final String TERRAINS = "terrain.xml";
    static final String CLIMATES = "advterr.xml";
    static final String REPORT = "map-report.md";

    /** MegaMek's code of the collective faction. */
    static final String COLLECTIVE_FACTION = "Periphery";
    static final String COLLECTIVE_ABBREVIATION = "PER";

    /** What happens to worlds whose owners are not among the factions of the campaign. */
    enum OtherWorlds {
        /** They belong to the collective faction. */
        MERGE,
        /** They are not on the map. */
        LEAVE_OUT,
        /** They are on the map like connector systems: nobody owns them, and players do not see them. */
        HIDE
    }

    /**
     * What the map contains.
     *
     * @param year        the game year
     * @param maxDistance the greatest distance from Terra in light years
     * @param minWorlds   factions with fewer worlds are left out, except Clans; 1 to keep all of them
     * @param otherWorlds what happens to the worlds of factions that are left out
     * @param absentKeys  the codes of factions that do not exist in this campaign although MegaMek gives them worlds in
     *                    the year; these worlds belong to an earlier or later owner
     */
    record MapOptions(int year, int maxDistance, int minWorlds, OtherWorlds otherWorlds, Set<String> absentKeys) {
        MapOptions(int year, int maxDistance, int minWorlds, OtherWorlds otherWorlds) {
            this(year, maxDistance, minWorlds, otherWorlds, Set.of());
        }
    }

    /**
     * The generated files.
     *
     * @param factions the factions for {@code factions.xml}
     * @param planets  the text of {@code planets.xml}
     * @param terrains the text of {@code terrain.xml}
     * @param climates the text of {@code advterr.xml}
     * @param report   the notes for the operator
     */
    record GeneratedMap(List<GeneratedFaction> factions, String planets, String terrains, String climates,
          MapReport report) {}

    private MapGenerator() {}

    /**
     * Makes a map. MegaMek's data is read from the current folder.
     *
     * @param systems         MegaMek's star systems
     * @param factions        the factions of the campaign
     * @param options         what the map contains
     * @param template        the folder with the current {@code planets.xml}, {@code terrain.xml} and
     *                        {@code advterr.xml}; their training world, factories, terrains and climates are kept
     * @param trainingFaction the name of the faction for new players
     *
     * @return the texts of the files; nothing is written
     *
     * @throws IOException if a file cannot be read
     */
    static GeneratedMap generate(Collection<PlanetarySystem> systems, List<GeneratedFaction> factions,
          MapOptions options, Path template, String trainingFaction) throws IOException {
        MapReport report = new MapReport();
        List<MapWorld> canonWorlds = new CanonSystemReader(options.year(), report, options.absentKeys(),
              factions.stream().map(GeneratedFaction::key).collect(Collectors.toSet()))
              .read(systems, options.maxDistance());
        List<GeneratedFaction> mapFactions = selectFactions(factions, canonWorlds, options);
        List<MapWorld> removedWorlds = new ArrayList<>();
        List<MapWorld> worlds = assignWorlds(canonWorlds, mapFactions, options.otherWorlds(), removedWorlds, report);

        BiomeTerrainWriter terrainWriter = new BiomeTerrainWriter(report);
        ClimateWriter climateWriter = new ClimateWriter();
        Map<String, String> factionNames = getNames(mapFactions);
        Map<MapWorld, Map<String, Integer>> biomes = new LinkedHashMap<>();
        StringBuilder climates = new StringBuilder();
        Set<String> owners = new HashSet<>();
        for (MapWorld world : worlds) {
            Map<String, Integer> worldBiomes = terrainWriter.getBiomes(world);
            biomes.put(world, worldBiomes);
            worldBiomes.keySet().forEach(biome -> climateWriter.append(climates, world, biome));
            owners.addAll(world.owners());
            if (world.isConnector()) {
                report.countConnector();
                continue;
            }
            report.addWorld(world.owners().stream().map(factionNames::get).toList(),
                  worldBiomes.keySet().stream().map(BiomeTerrainWriter::getTerrainName).toList());
        }
        report.setLandlessFactions(mapFactions.stream()
              .filter(faction -> !owners.contains(faction.key()))
              .map(GeneratedFaction::name)
              .toList());

        String planets = new PlanetWriter(factionNames, report)
              .write(worlds, removedWorlds, biomes, PlanetWriter.readPlanets(read(template.resolve(PLANETS))), trainingFaction);
        String attribution = "<!-- From the map settings of MegaMek, (C) The MegaMek Team, CC BY-NC-SA 4.0\n"
              + "  https://creativecommons.org/licenses/by-nc-sa/4.0/ -->\n";
        String terrains = XmlText.replaceGenerated(read(template.resolve(TERRAINS)), "</MEGAMEKNETTERRAINDATA>",
              attribution + terrainWriter.write());
        String climateFile = XmlText.replaceGenerated(read(template.resolve(CLIMATES)), "</DOCUMENT>",
              climates.toString());

        List<GeneratedFaction> writtenFactions = mapFactions.stream()
              .map(MapGenerator::shortenAbbreviation)
              .toList();
        return new GeneratedMap(writtenFactions, planets, terrains, climateFile, report);
    }

    private static Map<String, String> getNames(List<GeneratedFaction> factions) {
        return factions.stream().collect(Collectors.toMap(GeneratedFaction::key, GeneratedFaction::name));
    }

    private static GeneratedFaction shortenAbbreviation(GeneratedFaction faction) {
        return COLLECTIVE_FACTION.equals(faction.key())
              ? new GeneratedFaction(COLLECTIVE_ABBREVIATION, faction.name(), faction.color(), faction.mercenary())
              : faction;
    }

    private static String read(Path file) throws IOException {
        if (!Files.exists(file)) {
            throw new IOException(FactionGeneratorMessages.get("error.noTemplate", file.toAbsolutePath()));
        }
        return Files.readString(file, StandardCharsets.UTF_8);
    }

    /** Leaves out factions that are too small, and adds the collective faction if some worlds need it. */
    private static List<GeneratedFaction> selectFactions(List<GeneratedFaction> factions, List<MapWorld> worlds,
          MapOptions options) {
        Map<String, Integer> worldCounts = new TreeMap<>();
        worlds.forEach(world -> world.owners().forEach(owner -> worldCounts.merge(owner, 1, Integer::sum)));

        List<GeneratedFaction> result = new ArrayList<>();
        for (GeneratedFaction faction : factions) {
            int count = worldCounts.getOrDefault(faction.key(), 0);
            // Factions without any world, such as mercenaries, are not meant to have some
            boolean isTooSmall = (count > 0) && (count < options.minWorlds());
            if (!isTooSmall || isClan(faction.key())) {
                result.add(faction);
            }
        }
        Set<String> keys = result.stream().map(GeneratedFaction::key).collect(Collectors.toSet());
        boolean isCollectiveNeeded = !keys.contains(COLLECTIVE_FACTION) && !keys.containsAll(worldCounts.keySet());
        if ((options.otherWorlds() == OtherWorlds.MERGE) && isCollectiveNeeded) {
            Faction2 collective = Factions2.getInstance().getFaction(COLLECTIVE_FACTION).orElseThrow();
            result.add(FactionGenerator.convert(collective, collective.getName()));
        }
        return result;
    }

    private static boolean isClan(String key) {
        return Factions2.getInstance().getFaction(key).map(Faction2::isClan).orElse(false);
    }

    /**
     * Gives the worlds to the factions of the campaign.
     *
     * @param removedWorlds receives the worlds that nobody can own any more, with their former owners
     */
    private static List<MapWorld> assignWorlds(List<MapWorld> worlds, List<GeneratedFaction> factions,
          OtherWorlds otherWorlds, List<MapWorld> removedWorlds, MapReport report) {
        Set<String> keys = factions.stream().map(GeneratedFaction::key).collect(Collectors.toSet());
        List<MapWorld> result = new ArrayList<>();
        for (MapWorld world : worlds) {
            Set<String> owners = new TreeSet<>();
            for (String owner : world.owners()) {
                if (keys.contains(owner)) {
                    owners.add(owner);
                } else if (otherWorlds == OtherWorlds.MERGE) {
                    owners.add(COLLECTIVE_FACTION);
                    report.addMergedOwner(owner);
                }
            }
            if (world.isConnector() || !owners.isEmpty()) {
                result.add(world.withOwners(owners, world.isConnector()));
                continue;
            }
            removedWorlds.add(world);
            boolean isHidden = otherWorlds == OtherWorlds.HIDE;
            report.addRemovedWorld(world.name(), world.owners(), isHidden);
            if (isHidden) {
                result.add(world.withOwners(owners, true));
            }
        }
        return result;
    }
}
