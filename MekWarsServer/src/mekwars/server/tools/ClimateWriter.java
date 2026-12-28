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
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;

import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.dataformat.yaml.YAMLFactory;
import mekhq.campaign.mission.scenarios.TerrainConditionsOdds;

/**
 * Makes the entries for {@code advterr.xml}, one for each continent, from the climate of a world and MekHQ's odds for
 * weather, wind and light.
 */
final class ClimateWriter {
    private static final Path ODDS = Path.of("data", "terrainconditionsodds", "TerrainConditionsOddsManifest.yaml");

    // The server rolls the conditions of a group one after another until one happens, in this order.
    private static final Map<String, String> LIGHT = orderedMap(
          "duskChance", "LIGHT_DUSK",
          "nightchance", "LIGHT_FULL_MOON",
          "moonlessNightChance", "LIGHT_MOONLESS",
          "pitchBlackChance", "LIGHT_PITCH_BLACK",
          "glareChance", "LIGHT_GLARE",
          "solarFlareChance", "LIGHT_SOLAR_FLARE");
    private static final Map<String, String> WEATHER = orderedMap(
          "lightRainfallChance", "WEATHER_LIGHT_RAIN",
          "moderateRainFallChance", "WEATHER_MOD_RAIN",
          "heavyRainfallChance", "WEATHER_HEAVY_RAIN",
          "downPourChance", "WEATHER_DOWNPOUR",
          // the server expects this spelling
          "ligthSnowfallChance", "WEATHER_LIGHT_SNOW",
          "moderateSnowFallChance", "WEATHER_MOD_SNOW",
          "heavysnowfallchance", "WEATHER_HEAVY_SNOW",
          "sleetchance", "WEATHER_SLEET",
          "iceStormChance", "WEATHER_ICE_STORM",
          "lightHailChance", "WEATHER_LIGHT_HAIL",
          "HeavyHailChance", "WEATHER_HEAVY_HAIL",
          "gustingRainChance", "WEATHER_GUSTING_RAIN",
          "snowFlurriesChance", "WEATHER_SNOW_FLURRIES",
          "lightningStormChance", "WEATHER_LIGHTNING_STORM");
    private static final Map<String, String> WIND = orderedMap(
          "lightWindChance", "WIND_LIGHT_GALE",
          "moderateWindsChance", "WIND_MOD_GALE",
          "strongWindsChance", "WIND_STRONG_GALE",
          "stormWindsChance", "WIND_STORM",
          "tornadoF13WindChance", "WIND_TORNADO_F1_TO_F3",
          "tornadoF4WindChance", "WIND_TORNADO_F4");
    private static final Map<String, String> FOG = orderedMap(
          "lightFogChance", "FOG_LIGHT",
          "heavyFogChance", "FOG_HEAVY");
    private static final Map<String, String> SAND = orderedMap("blowingSandChance", "BLOWING_SAND");
    private static final Map<String, String> INTERFERENCE = orderedMap("emiChance", "EMI");

    /** The name of MekHQ's weather odds for deserts, badlands and other dry land. */
    private static final String DRY_WEATHER = "dry";

    private static final Set<String> RAIN = Set.of("WEATHER_LIGHT_RAIN", "WEATHER_MOD_RAIN", "WEATHER_HEAVY_RAIN",
          "WEATHER_DOWNPOUR", "WEATHER_GUSTING_RAIN");
    private static final Set<String> SNOW = Set.of("WEATHER_LIGHT_SNOW", "WEATHER_MOD_SNOW", "WEATHER_HEAVY_SNOW",
          "WEATHER_SLEET", "WEATHER_ICE_STORM", "WEATHER_SNOW_FLURRIES");
    /** The mean temperature above which it does not snow. */
    private static final int WARMEST_SNOW = 20;
    /** The mean temperature below which it does not rain. */
    private static final int COLDEST_RAIN = -10;

    private static final int TEMPERATURE_RANGE = 15;
    private static final int NIGHT_COOLING = 10;

    private final List<TerrainConditionsOdds> odds;

    /**
     * Reads the odds from {@code data/terrainconditionsodds} in the current folder.
     *
     * @throws IOException if the file is missing or cannot be read
     */
    ClimateWriter() throws IOException {
        if (!Files.exists(ODDS)) {
            throw new IOException(FactionGeneratorMessages.get("error.noMapData", ODDS.toAbsolutePath()));
        }
        ObjectMapper mapper = new ObjectMapper(new YAMLFactory());
        JsonNode entries = mapper.readTree(ODDS.toFile()).path("terrainConditionsOdds");
        odds = mapper.convertValue(entries, new TypeReference<>() {});
    }

    private static Map<String, String> orderedMap(String... keysAndValues) {
        Map<String, String> result = new LinkedHashMap<>();
        for (int index = 0; index + 1 < keysAndValues.length; index += 2) {
            result.put(keysAndValues[index], keysAndValues[index + 1]);
        }
        return result;
    }

    /**
     * @param world the name of a world
     * @param biome the biome of one of its continents, for example {@code HotHillsDry}
     *
     * @return the name of the continent's entry in {@code advterr.xml}, for example {@code Tikonov Hot Hills Dry Climate}
     */
    static String getClimateName(String world, String biome) {
        return world + " " + BiomeTerrainWriter.getDisplayName(biome) + " Climate";
    }

    /**
     * Appends the entry for one continent. Its weather, wind and light depend on the biome, all else on the world.
     *
     * @param text  receives the {@code ADVANCEDTERRAIN} element
     * @param world the world
     * @param biome the biome of the continent
     */
    void append(StringBuilder text, MapWorld world, String biome) {
        text.append("\t<ADVANCEDTERRAIN>\n");
        XmlText.append(text, 2, "NAME", getClimateName(world.name(), biome));
        XmlText.append(text, 2, "effectTerrain", true);
        XmlText.append(text, 2, "lowtemp", world.temperature() - TEMPERATURE_RANGE);
        XmlText.append(text, 2, "hitemp", world.temperature() + TEMPERATURE_RANGE);
        XmlText.append(text, 2, "nightmod", world.isAirless() ? 0 : NIGHT_COOLING);
        XmlText.append(text, 2, "gravity", String.format(Locale.ROOT, "%.2f", world.gravity()));
        XmlText.append(text, 2, "atmosphere", world.pressure().ordinal());
        if (!world.isAirless()) {
            XmlText.append(text, 2, "atmosphericTaint", world.taint().name());
        }
        appendChances(text, LIGHT, getOdds("Light", biome));
        appendChances(text, INTERFERENCE, getOdds("EMI", biome));
        if (!world.isAirless()) {
            appendChances(text, WEATHER, removeImpossibleWeather(getOdds("Weather", biome), world.temperature()));
            appendChances(text, WIND, getOdds("Wind", biome));
            appendChances(text, FOG, getOdds("Fog", biome));
            if (isDry(biome)) {
                appendChances(text, SAND, getOdds("BlowingSand", biome));
            }
        }
        text.append("\t</ADVANCEDTERRAIN>\n");
    }

    private Map<String, Integer> getOdds(String type, String biome) {
        for (TerrainConditionsOdds entry : odds) {
            if (entry.type.equals(type) && entry.terrain.contains(biome)) {
                return entry.odds;
            }
        }
        return Map.of();
    }

    /** MekHQ has some blowing sand everywhere, even in jungles and at sea. Here it needs dry land. */
    private boolean isDry(String biome) {
        return odds.stream()
              .filter(entry -> entry.type.equals("Weather") && entry.terrain.contains(biome))
              .anyMatch(entry -> entry.name.equals(DRY_WEATHER));
    }

    private static Map<String, Integer> removeImpossibleWeather(Map<String, Integer> weather, int temperature) {
        Map<String, Integer> result = new LinkedHashMap<>(weather);
        if (temperature > WARMEST_SNOW) {
            result.keySet().removeAll(SNOW);
        }
        if (temperature < COLDEST_RAIN) {
            result.keySet().removeAll(RAIN);
        }
        return result;
    }

    private static void appendChances(StringBuilder text, Map<String, String> order, Map<String, Integer> weights) {
        getChances(order, weights).forEach((name, chance) -> {
            if (chance > 0) {
                XmlText.append(text, 2, name, chance);
            }
        });
    }

    /**
     * Converts odds, of which one happens, to chances that the server rolls one after another.
     *
     * @param order   the names of the elements in the order of the rolls, with the conditions they stand for
     * @param weights the odds of all conditions, including the one for normal conditions
     *
     * @return the chance of each element, in tenths of a percent
     */
    static Map<String, Integer> getChances(Map<String, String> order, Map<String, Integer> weights) {
        int remaining = weights.values().stream().mapToInt(Integer::intValue).sum();
        Map<String, Integer> chances = new LinkedHashMap<>();
        for (Map.Entry<String, String> condition : order.entrySet()) {
            int weight = weights.getOrDefault(condition.getValue(), 0);
            chances.put(condition.getKey(), (remaining == 0) ? 0 : Math.round((1000f * weight) / remaining));
            remaining -= weight;
        }
        return chances;
    }
}
