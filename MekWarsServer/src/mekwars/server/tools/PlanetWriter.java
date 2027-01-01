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
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import jakarta.annotation.Nullable;
import mekwars.common.Planet;

/**
 * Makes {@code planets.xml}. The training world and the factories come from the previous file; all other worlds are
 * new.
 */
final class PlanetWriter {
    private static final String FILE_START = """
          <?xml version="1.0" encoding="UTF-8"?>
          <!DOCTYPE DOCUMENT SYSTEM "planets.dtd">
          """;

    /** The names of the factions in the template of the server, with their codes in MegaMek. */
    private static final Map<String, String> TEMPLATE_FACTIONS = Map.of("Davion", "FS", "Steiner", "LA", "Liao", "CC",
          "Marik", "FWL", "Kurita", "DC", "Comstar", "CS");

    private static final Pattern PLANET = Pattern.compile("[ \t]*<PLANET>.*?</PLANET>", Pattern.DOTALL);
    private static final Pattern FACTORY = Pattern.compile("[ \t]*<UNITFACTORY>.*?</UNITFACTORY>", Pattern.DOTALL);
    /** Old files have this element, which the server does not use any more. */
    private static final Pattern TIME_ZONE = Pattern.compile("\\s*<TIMEZONE>.*?</TIMEZONE>", Pattern.DOTALL);
    private static final Pattern FOUNDER = Pattern.compile("<FOUNDER>([^<]*)</FOUNDER>");
    private static final Pattern OWNER = Pattern.compile("<FACTION>[^<]*</FACTION>");
    private static final Pattern X = Pattern.compile("<XCOOD>([^<]*)</XCOOD>");
    private static final Pattern Y = Pattern.compile("<YCOOD>([^<]*)</YCOOD>");
    private static final Pattern NAME = Pattern.compile("<NAME>([^<]*)</NAME>");

    /** The faction that the server creates for worlds without an owner. */
    private static final String NO_FACTION = "None";

    /** The position of the training world */
    static final double TRAINING_X = -122.32;
    static final double TRAINING_Y = -7.03;

    /** The template is a little larger than the canon map, and its positions are rounded. */
    private static final double TEMPLATE_SCALE = 1.009;
    private static final double MATCHING_DISTANCE = 6.0;

    /**
     * A planet of the previous file.
     *
     * @param name the name
     * @param x    the position in light years
     * @param y    the position in light years
     * @param text the whole element
     */
    record OldPlanet(String name, double x, double y, String text) {}

    private final Map<String, String> factionNames;
    private final MapReport report;

    /**
     * @param factionNames the names of the factions in {@code factions.xml} by MegaMek's code
     * @param report       receives the factories and worlds that could not be kept
     */
    PlanetWriter(Map<String, String> factionNames, MapReport report) {
        this.factionNames = factionNames;
        this.report = report;
    }

    /**
     * Reads the planets of a {@code planets.xml}.
     *
     * @param template the text of the file
     *
     * @return its planets
     */
    static List<OldPlanet> readPlanets(String template) {
        List<OldPlanet> planets = new ArrayList<>();
        Matcher planet = PLANET.matcher(template.replace("\r\n", "\n"));
        while (planet.find()) {
            String text = planet.group();
            planets.add(new OldPlanet(find(NAME, text).replace("&amp;", "&"), Double.parseDouble(find(X, text)),
                  Double.parseDouble(find(Y, text)), text));
        }
        return planets;
    }

    private static String find(Pattern pattern, String text) {
        Matcher matcher = pattern.matcher(text);
        return matcher.find() ? matcher.group(1).trim() : "0";
    }

    /**
     * Writes the file.
     *
     * @param worlds          the worlds of the map; their owners must be in the faction names
     * @param removedWorlds   worlds that have no owner on this map; their factories are lost
     * @param biomes          the biomes of each world with their share in percent
     * @param oldPlanets      the planets of the previous file
     * @param trainingFaction the name of the faction for new players
     *
     * @return the text of {@code planets.xml}
     */
    String write(List<MapWorld> worlds, List<MapWorld> removedWorlds, Map<MapWorld, Map<String, Integer>> biomes,
          List<OldPlanet> oldPlanets, String trainingFaction) {
        Map<String, List<String>> factories = findFactories(worlds, removedWorlds, oldPlanets);
        StringBuilder text = new StringBuilder(FILE_START).append("""
              <!-- Made by the map generator from the data of MegaMek, (C) The MegaMek Team, CC BY-NC-SA 4.0
                https://creativecommons.org/licenses/by-nc-sa/4.0/ -->
              <DOCUMENT>
              \t<MEGAMEKNETPLANETDATA>
              """);
        text.append(getTrainingWorld(oldPlanets, trainingFaction, CanonSystemReader.TRAINING_WORLD))
              .append('\n');
        for (MapWorld world : worlds) {
            appendWorld(text, world, biomes.get(world), factories.getOrDefault(world.name(), List.of()));
        }
        text.append("\t</MEGAMEKNETPLANETDATA>\n</DOCUMENT>\n");
        return text.toString();
    }

    /**
     * Writes a file with the training world and the free planets of a server for single player factions.
     *
     * @param worlds          the free planets
     * @param trainingFaction the name of the faction for new players
     * @param trainingWorld   the name of its planet
     *
     * @return the text of {@code planets.xml}
     */
    static String writeSandbox(List<SandboxMap.World> worlds, String trainingFaction, String trainingWorld) {
        StringBuilder text = new StringBuilder(FILE_START).append("<DOCUMENT>\n\t<MEGAMEKNETPLANETDATA>\n");
        text.append(getTrainingWorld(List.of(), trainingFaction, trainingWorld)).append('\n');
        for (SandboxMap.World world : worlds) {
            text.append("\t\t<PLANET>\n");
            XmlText.append(text, 3, "NAME", world.name());
            XmlText.append(text, 3, "COMPPRODUCTION", world.production());
            text.append("\t\t\t<WAREHOUSE>\n");
            XmlText.append(text, 4, "SIZE", world.warehouses());
            text.append("\t\t\t</WAREHOUSE>\n");
            XmlText.append(text, 3, "XCOOD", String.format(Locale.ROOT, "%.2f", world.x()));
            XmlText.append(text, 3, "YCOOD", String.format(Locale.ROOT, "%.2f", world.y()));
            text.append("\t\t\t<INFLUENCE>\n\t\t\t\t<INF>\n");
            XmlText.append(text, 5, "FACTION", NO_FACTION);
            XmlText.append(text, 5, "AMOUNT", 100);
            text.append("\t\t\t\t</INF>\n\t\t\t</INFLUENCE>\n\t\t\t<CONTINENT>\n");
            XmlText.append(text, 4, "TERRAIN", world.terrain());
            XmlText.append(text, 4, "ADVTERRAIN", world.climate());
            XmlText.append(text, 4, "SIZE", 100);
            text.append("\t\t\t</CONTINENT>\n");
            XmlText.append(text, 3, "ORIGINALOWNER", NO_FACTION);
            text.append("\t\t</PLANET>\n");
        }
        return text.append("\t</MEGAMEKNETPLANETDATA>\n</DOCUMENT>\n").toString();
    }

    private void appendWorld(StringBuilder text, MapWorld world, Map<String, Integer> biomes, List<String> factories) {
        text.append("\t\t<PLANET>\n");
        XmlText.append(text, 3, "NAME", world.name());
        XmlText.append(text, 3, "COMPPRODUCTION", world.isConnector() ? 0 : 100);
        XmlText.append(text, 3, "XCOOD", String.format(Locale.ROOT, "%.2f", world.x()));
        XmlText.append(text, 3, "YCOOD", String.format(Locale.ROOT, "%.2f", world.y()));
        text.append("\t\t\t<INFLUENCE>\n");
        getInfluence(world).forEach((faction, amount) -> {
            text.append("\t\t\t\t<INF>\n");
            XmlText.append(text, 5, "FACTION", faction);
            XmlText.append(text, 5, "AMOUNT", amount);
            text.append("\t\t\t\t</INF>\n");
        });
        text.append("\t\t\t</INFLUENCE>\n");
        factories.forEach(factory -> text.append(factory).append('\n'));
        biomes.forEach((biome, share) -> {
            text.append("\t\t\t<CONTINENT>\n");
            XmlText.append(text, 4, "TERRAIN", BiomeTerrainWriter.getTerrainName(biome));
            XmlText.append(text, 4, "ADVTERRAIN", ClimateWriter.getClimateName(world.name(), biome));
            XmlText.append(text, 4, "SIZE", share);
            text.append("\t\t\t</CONTINENT>\n");
        });
        XmlText.append(text, 3, "ORIGINALOWNER",
              world.isConnector() ? NO_FACTION : factionNames.get(world.owners().getFirst()));
        if (world.isConnector()) {
            XmlText.append(text, 3, "CONQUERABLE", false);
            text.append("\t\t\t<PLANETOPFLAGS>\n");
            XmlText.append(text, 4, "OPKEY", Planet.CONNECTOR_FLAG);
            XmlText.append(text, 4, "OPNAME", Planet.CONNECTOR_FLAG_NAME);
            text.append("\t\t\t</PLANETOPFLAGS>\n");
        }
        text.append("\t\t</PLANET>\n");
    }

    /** Owners of a disputed world get equal parts. */
    private Map<String, Integer> getInfluence(MapWorld world) {
        if (world.isConnector()) {
            return Map.of(NO_FACTION, 100);
        }
        Map<String, Integer> weights = new LinkedHashMap<>();
        world.owners().forEach(owner -> weights.put(factionNames.get(owner), 1));
        return MapWorld.toPercent(weights);
    }

    private static String getTrainingWorld(List<OldPlanet> oldPlanets, String trainingFaction, String name) {
        for (OldPlanet planet : oldPlanets) {
            if (planet.name().equalsIgnoreCase(name)) {
                return OWNER.matcher(planet.text())
                      .replaceAll(Matcher.quoteReplacement("<FACTION>" + trainingFaction + "</FACTION>"));
            }
        }
        StringBuilder text = new StringBuilder("\t\t<PLANET>\n");
        XmlText.append(text, 3, "NAME", name);
        text.append("""
              \t\t\t<COMPPRODUCTION>100</COMPPRODUCTION>
              \t\t\t<XCOOD>%s</XCOOD>
              \t\t\t<YCOOD>%s</YCOOD>
              \t\t\t<INFLUENCE>
              \t\t\t\t<INF>
              """.formatted(TRAINING_X, TRAINING_Y));
        XmlText.append(text, 5, "FACTION", trainingFaction);
        text.append("""
              \t\t\t\t\t<AMOUNT>100</AMOUNT>
              \t\t\t\t</INF>
              \t\t\t</INFLUENCE>
              \t\t\t<CONTINENT>
              \t\t\t\t<TERRAIN>Plains</TERRAIN>
              \t\t\t\t<ADVTERRAIN>temperate</ADVTERRAIN>
              \t\t\t\t<SIZE>100</SIZE>
              \t\t\t</CONTINENT>
              \t\t</PLANET>""");
        return text.toString();
    }

    /** Finds the new world of each old factory, and lists the old worlds that the map does not have. */
    private Map<String, List<String>> findFactories(List<MapWorld> worlds, List<MapWorld> removedWorlds,
          List<OldPlanet> oldPlanets) {
        // removed worlds take part, so that their factories do not move to a neighbor
        List<MapWorld> allWorlds = new ArrayList<>(worlds);
        allWorlds.addAll(removedWorlds);
        Set<MapWorld> withoutOwner = new HashSet<>(removedWorlds);
        Map<String, MapWorld> worldsByName = new LinkedHashMap<>();
        allWorlds.forEach(world -> worldsByName.put(world.name().toLowerCase(Locale.ROOT), world));
        Map<String, List<String>> result = new LinkedHashMap<>();
        for (OldPlanet planet : oldPlanets) {
            if (planet.name().equalsIgnoreCase(CanonSystemReader.TRAINING_WORLD)) {
                continue;
            }
            MapWorld world = worldsByName.get(planet.name().toLowerCase(Locale.ROOT));
            boolean isSameName = world != null;
            if (!isSameName) {
                world = findNearest(allWorlds, planet.x() / TEMPLATE_SCALE, planet.y() / TEMPLATE_SCALE);
                report.addOldWorld(planet.name(),
                      ((world == null) || withoutOwner.contains(world)) ? null : world.name());
            }
            boolean canHaveFactories = (world != null) && !world.isConnector() && !withoutOwner.contains(world);
            Matcher factory = FACTORY.matcher(planet.text());
            while (factory.find()) {
                if (!canHaveFactories) {
                    report.addLostFactory(planet.name());
                } else {
                    result.computeIfAbsent(world.name(), key -> new ArrayList<>())
                          .add(replaceFounder(factory.group(), world));
                    report.addFactory(world.name());
                }
            }
        }
        return result;
    }

    private static @Nullable MapWorld findNearest(List<MapWorld> worlds, double x, double y) {
        MapWorld nearest = null;
        double shortestDistance = MATCHING_DISTANCE;
        for (MapWorld world : worlds) {
            if (world.isConnector()) {
                continue;
            }
            double distance = Math.hypot(world.x() - x, world.y() - y);
            if (distance < shortestDistance) {
                nearest = world;
                shortestDistance = distance;
            }
        }
        return nearest;
    }

    /** The founder decides which build tables a factory uses. It must be a faction of the new file. */
    private String replaceFounder(String factory, MapWorld world) {
        String oldFounder = find(FOUNDER, factory);
        String founder = factionNames.get(TEMPLATE_FACTIONS.getOrDefault(oldFounder, ""));
        if (founder == null) {
            founder = factionNames.containsValue(oldFounder) ? oldFounder : factionNames.get(world.owners().getFirst());
        }
        return FOUNDER.matcher(TIME_ZONE.matcher(factory).replaceAll(""))
              .replaceAll(Matcher.quoteReplacement("<FOUNDER>" + founder + "</FOUNDER>"));
    }
}
