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
import java.util.List;
import java.util.Random;

/**
 * Invents the free planets of a server for single player factions. They belong to nobody, and have warehouses and
 * production, but no factories, so that players have something to conquer.
 */
final class SandboxMap {
    /** The production of the first planet of a new faction */
    static final int FULL_PRODUCTION = 1000;

    /** As near as the server puts the planets of new factions, in light-years */
    static final double SHORTEST_DISTANCE = 10;
    /** Within the range of operations, which is 30 by default */
    static final double LONGEST_DISTANCE = 25;
    static final int MOST_PLANETS = 100;

    private static final int PERCENT = 100;
    private static final List<String> BEGINNINGS = List.of("Al", "Bren", "Cor", "Dra", "Er", "Fen", "Gal", "Hel", "Ix",
          "Jor", "Kel", "Lor", "Mar", "Nov", "Or", "Pel", "Quin", "Ros", "Sel", "Tor", "Ul", "Ver", "Wes", "Zan");
    private static final List<String> ENDINGS = List.of("adar", "beth", "dessa", "eron", "gard", "hollow", "ister",
          "mere", "nova", "ondo", "reach", "thia", "una", "wick");
    /** Terrains of the template, each with a climate for it */
    private static final List<Landscape> LANDSCAPES = List.of(new Landscape("Plains", "temperate"),
          new Landscape("Pastoral Hills", "temperate Windy"), new Landscape("forested,hilly", "temperate"),
          new Landscape("Jungle", "Tropical"), new Landscape("Jungle Hills", "Tropical Hot"),
          new Landscape("Hot Desert", "Arid Hot"), new Landscape("Desert Hills", "Arid"),
          new Landscape("mountainous,hilly", "Arid Cold"), new Landscape("Snowfield", "Snowy"),
          new Landscape("Cold Mountains", "Snowy Cold"), new Landscape("Lunar", "Moon void"),
          new Landscape("Volcanic", "Volcanic Ash"));

    private record Landscape(String terrain, String climate) {}

    /**
     * A free planet.
     *
     * @param name       the name
     * @param x          the position in light-years
     * @param y          the position in light-years
     * @param terrain    the name of its only terrain
     * @param climate    the name of the climate
     * @param warehouses the warehouses
     * @param production the production of components
     */
    record World(String name, double x, double y, String terrain, String climate, int warehouses, int production) {}

    private SandboxMap() {}

    /**
     * Invents planets around the training world. The first one is in reach of it. All others are in reach of another free
     * planet, so that there is a way between all of them. None is too near.
     *
     * @param count         the number of planets, at most {@link #MOST_PLANETS}
     * @param mostResources the most that a planet can have, in percent of the first planet of a new faction
     * @param warehouses    the warehouses of the first planet of a new faction
     * @param random        decides
     *
     * @return the planets
     */
    static List<World> create(int count, int mostResources, int warehouses, Random random) {
        List<double[]> positions = new ArrayList<>();
        positions.add(new double[] { PlanetWriter.TRAINING_X, PlanetWriter.TRAINING_Y });
        List<String> names = new ArrayList<>();
        List<World> worlds = new ArrayList<>();
        while (worlds.size() < count) {
            // nobody can attack from the training world
            double[] neighbor = worlds.isEmpty() ? positions.getFirst()
                                      : pick(positions.subList(1, positions.size()), random);
            double angle = random.nextDouble() * 2 * Math.PI;
            double distance = random.nextDouble(SHORTEST_DISTANCE, LONGEST_DISTANCE);
            double x = round(neighbor[0] + (distance * Math.cos(angle)));
            double y = round(neighbor[1] + (distance * Math.sin(angle)));
            String name = pick(BEGINNINGS, random) + pick(ENDINGS, random);
            boolean isTooNear = positions.stream()
                                      .anyMatch(other -> Math.hypot(other[0] - x, other[1] - y) < SHORTEST_DISTANCE);
            if (isTooNear || names.contains(name)) {
                continue;
            }
            positions.add(new double[] { x, y });
            names.add(name);
            Landscape landscape = pick(LANDSCAPES, random);
            worlds.add(new World(name, x, y, landscape.terrain(), landscape.climate(),
                  getResources(warehouses, mostResources, random),
                  getResources(FULL_PRODUCTION, mostResources, random)));
        }
        return worlds;
    }

    private static int getResources(int full, int mostResources, Random random) {
        int most = (full * mostResources) / PERCENT;
        return (most == 0) ? 0 : random.nextInt(1, most + 1);
    }

    private static <T> T pick(List<T> list, Random random) {
        return list.get(random.nextInt(list.size()));
    }

    private static double round(double coordinate) {
        return Math.round(coordinate * 100) / 100.0;
    }
}
