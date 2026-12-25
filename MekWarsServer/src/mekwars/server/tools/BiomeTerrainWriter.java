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
import java.util.LinkedHashMap;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.TreeSet;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Stream;

import mekhq.campaign.digitalGM.stratCon.biome.StratConBiome;
import mekhq.campaign.digitalGM.stratCon.biome.StratConBiomeManifest;
import mekhq.campaign.digitalGM.stratCon.biome.StratConTerrainCategory;

/**
 * Makes a terrain of MekWars from each biome of MekHQ, with MegaMek's map settings for that biome, and decides which
 * biomes a world has.
 */
final class BiomeTerrainWriter {
    private static final Path MAP_SETTINGS = Path.of("data", "mapgen");
    private static final Path BIOMES = Path.of("data", "stratconbiomedefinitions", "StratConBiomeManifest.json");
    private static final Pattern SETTING = Pattern.compile("<([A-Z]+)>([^<]*)</\\1>");
    /** MekWars has other names for two settings. */
    private static final Map<String, String> RENAMED_SETTINGS =
          Map.of("CLIFFS", "CLIFFPROB", "CRATEPROB", "CRATERPROB");
    /** The size of the map comes from the operation. */
    private static final Set<String> UNUSED_SETTINGS = Set.of("WIDTH", "HEIGHT");
    /** MekWars does not start from 0 for these settings, so each environment must have them. */
    private static final List<String> REQUIRED_SETTINGS = List.of("CRATERPROB", "CRATERMINNUM", "CRATERMAXNUM",
          "CRATERMINRADIUS", "CRATERMAXRADIUS", "HILLYNESS", "HILLELEVATIONRANGE", "HILLINVERTPROB", "WATERMINSPOTS",
          "WATERMAXSPOTS", "WATERMINHEXES", "WATERMAXHEXES", "WATERDEEPPROB", "FORESTMINSPOTS", "FORESTMAXSPOTS",
          "FORESTMINHEXES", "FORESTMAXHEXES", "FORESTHEAVYPROB", "ROUGHMINSPOTS", "ROUGHMAXSPOTS", "ROUGHMINHEXES",
          "ROUGHMAXHEXES", "ROADPROB", "RIVERPROB", "CLIFFPROB");
    /** A ground battle needs land. */
    private static final String OPEN_OCEAN = "OpenOcean";

    private static final double KELVIN = 273.15;
    private static final int BASE_WEIGHT = 10;

    private final StratConBiomeManifest manifest;
    private final MapReport report;

    /**
     * @param report receives the map settings that no terrain uses
     *
     * @throws IOException if MekHQ's biomes or MegaMek's map settings are missing
     */
    BiomeTerrainWriter(MapReport report) throws IOException {
        for (Path required : List.of(MAP_SETTINGS, BIOMES)) {
            if (!Files.exists(required)) {
                throw new IOException(FactionGeneratorMessages.get("error.noMapData", required.toAbsolutePath()));
            }
        }
        manifest = StratConBiomeManifest.getInstance();
        this.report = report;
    }

    /**
     * @param biome the name in MekHQ, for example {@code HotHillsDry}
     *
     * @return the name of the terrain, for example {@code Hot Hills Dry Region}. The last word keeps it apart from the
     *       terrains of the template.
     */
    static String getTerrainName(String biome) {
        return getDisplayName(biome) + " Region";
    }

    /**
     * @param biome the name in MekHQ, for example {@code HotHillsDry}
     *
     * @return the same name with spaces, for example {@code Hot Hills Dry}
     */
    static String getDisplayName(String biome) {
        return biome.replaceAll("(?<=[a-z])(?=[A-Z])", " ");
    }

    /**
     * Decides how much of a world each biome covers. The temperature selects the biomes, as in MekHQ. More water makes
     * coasts and wet biomes larger, and more people make cities larger.
     *
     * @param world the world
     *
     * @return the biomes with their share in percent, which add up to 100
     */
    Map<String, Integer> getBiomes(MapWorld world) {
        TreeMap<Integer, StratConBiome> bands = manifest.getTempMap(
              world.isAirless() ? StratConBiomeManifest.AIRLESS_BIOME : StratConBiomeManifest.TERRAN_BIOME);
        int kelvin = (int) Math.max(0, Math.round(world.temperature() + KELVIN));
        Map<String, Integer> weights = new LinkedHashMap<>();
        for (String biome : bands.floorEntry(kelvin).getValue().allowedTerrainTypes) {
            weights.put(biome, getWeight(biome, world));
        }
        return MapWorld.toPercent(weights);
    }

    private int getWeight(String biome, MapWorld world) {
        StratConTerrainCategory category = manifest.getTerrainCategory(biome);
        int tenthOfWater = world.water() / 10;
        if (category == StratConTerrainCategory.OCEAN) {
            return tenthOfWater;
        }
        if (category == StratConTerrainCategory.URBAN) {
            // 1 for up to a million people, 4 for a billion
            return (int) Math.max(1, Math.log10(Math.max(1, world.population())) - 5);
        }
        boolean isDry = (category == StratConTerrainCategory.BARREN) || biome.endsWith("Dry");
        boolean isWet = (category == StratConTerrainCategory.VEGETATION) || biome.endsWith("Wet");
        if (isDry && !world.isAirless()) {
            return BASE_WEIGHT + 5 - tenthOfWater;
        }
        return isWet ? (BASE_WEIGHT - 5 + tenthOfWater) : BASE_WEIGHT;
    }

    /**
     * Writes the terrains of all biomes.
     *
     * @return the {@code TERRAIN} elements for {@code terrain.xml}
     *
     * @throws IOException if the map settings cannot be read
     */
    String write() throws IOException {
        Set<String> biomes = new LinkedHashSet<>();
        for (String category : List.of(StratConBiomeManifest.TERRAN_BIOME, StratConBiomeManifest.AIRLESS_BIOME)) {
            for (StratConBiome band : manifest.getTempMap(category).values()) {
                biomes.addAll(band.allowedTerrainTypes);
            }
        }

        Set<String> unusedMaps = new TreeSet<>();
        try (Stream<Path> files = Files.list(MAP_SETTINGS)) {
            files.map(file -> file.getFileName().toString())
                  .filter(name -> name.endsWith(".xml"))
                  .forEach(name -> unusedMaps.add(name.substring(0, name.length() - ".xml".length())));
        }

        StringBuilder text = new StringBuilder();
        for (String biome : biomes) {
            // the list names a map twice to make it more likely
            Map<String, Integer> maps = new LinkedHashMap<>();
            for (String map : manifest.getMapTypesForTerrain(biome).mapTypes) {
                if (!map.startsWith(OPEN_OCEAN)) {
                    maps.merge(map, 1, Integer::sum);
                }
            }
            unusedMaps.removeAll(maps.keySet());
            text.append("\t\t<TERRAIN>\n");
            XmlText.append(text, 3, "NAME", getTerrainName(biome));
            for (Map.Entry<String, Integer> map : maps.entrySet()) {
                appendEnvironment(text, map.getKey(), map.getValue());
            }
            text.append("\t\t</TERRAIN>\n");
        }
        report.setUnusedMaps(unusedMaps);
        return text.toString();
    }

    private static void appendEnvironment(StringBuilder text, String map, int probability) throws IOException {
        String settings = Files.readString(MAP_SETTINGS.resolve(map + ".xml"), StandardCharsets.UTF_8);
        text.append("\t\t\t<ENVIRONMENT>\n\t\t\t\t<!-- ").append(map).append(" -->\n");
        XmlText.append(text, 4, "ENVIRONMENTPROBABILITY", probability);
        for (Map.Entry<String, String> setting : convertSettings(settings).entrySet()) {
            XmlText.append(text, 4, setting.getKey(), setting.getValue());
        }
        text.append("\t\t\t</ENVIRONMENT>\n");
    }

    /**
     * Converts MegaMek's map settings to those of an environment in {@code terrain.xml}.
     *
     * @param settings the text of a file from {@code data/mapgen}
     *
     * @return the names and values of the elements
     */
    static Map<String, String> convertSettings(String settings) {
        Map<String, String> result = new LinkedHashMap<>();
        REQUIRED_SETTINGS.forEach(name -> result.put(name, "0"));
        Matcher setting = SETTING.matcher(settings);
        while (setting.find()) {
            String name = RENAMED_SETTINGS.getOrDefault(setting.group(1), setting.group(1));
            String value = setting.group(2).trim();
            if (!UNUSED_SETTINGS.contains(name) && !value.isEmpty()) {
                result.put(name, value);
            }
        }
        return result;
    }
}
