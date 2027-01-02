/*
 * Copyright (C) 2027 The MegaMek Team. All Rights Reserved.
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

package mekwars.common.gui.starmap;

import java.awt.geom.Path2D;
import java.awt.geom.Point2D;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.Comparator;
import java.util.Deque;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

/**
 * The territories of the factions on the galactic map, as hexes. A hex belongs to the faction that has enough of the
 * influence on the worlds in it. All positions are in light years, with y going up as on the map.
 */
public final class TerritoryMap {
    /** The height of a hex in light years, as on the map of MekHQ. */
    public static final double HEX_SIZE = 30.0;
    /** The share of the influence in a hex, in percent, that a faction needs by default to own it. */
    public static final int DEFAULT_MAJORITY = 75;

    private static final double COLUMN_WIDTH = (HEX_SIZE * Math.sqrt(3)) / 2;
    private static final double HEX_RADIUS = HEX_SIZE / Math.sqrt(3);
    private static final int SIDES = 6;
    private static final double PERCENT = 100.0;
    /** An empty hex belongs to a faction if this many of the hexes around it do. */
    private static final int NEIGHBORS_TO_CLOSE_GAP = 3;

    /**
     * The influence on a world.
     *
     * @param x      the position in light years
     * @param y      the position in light years
     * @param shares the share of each faction by its number, with 1 for the whole world
     */
    public record World(double x, double y, Map<Integer, Double> shares) {}

    /**
     * The position of a hex.
     *
     * @param column the column; those with an odd number are half a hex higher
     * @param row    the row
     */
    public record Hex(int column, int row) {
        /** @return the center of the hex in light years */
        public Point2D getCenter() {
            return new Point2D.Double(column * COLUMN_WIDTH, (row * HEX_SIZE) + ((column & 1) * HEX_SIZE / 2));
        }

        /**
         * @param side the number of a side, from 0 to 5
         *
         * @return the hex behind the side between the corners {@code side} and {@code side + 1}
         */
        Hex getNeighbor(int side) {
            int odd = column & 1;
            return switch (side) {
                case 0 -> new Hex(column + 1, row + odd);
                case 1 -> new Hex(column, row + 1);
                case 2 -> new Hex(column - 1, row + odd);
                case 3 -> new Hex(column - 1, (row + odd) - 1);
                case 4 -> new Hex(column, row - 1);
                default -> new Hex(column + 1, (row + odd) - 1);
            };
        }

        private Point2D getCorner(int corner) {
            double angle = (Math.PI / 3) * corner;
            Point2D center = getCenter();
            return new Point2D.Double(center.getX() + (HEX_RADIUS * Math.cos(angle)),
                  center.getY() + (HEX_RADIUS * Math.sin(angle)));
        }
    }

    /**
     * All hexes with the same owners.
     *
     * @param owners  the number of the faction, or those of the two strongest factions if the hexes are disputed
     * @param area    the hexes
     * @param outline the border of the hexes
     */
    public record Territory(List<Integer> owners, Path2D area, Path2D outline) {
        /** @return {@code true} if no faction has enough influence to own the hexes */
        public boolean isDisputed() {
            return owners.size() > 1;
        }
    }

    /**
     * The place for the name of a faction.
     *
     * @param faction the number of the faction
     * @param center  the middle of its largest connected territory
     * @param hexes   the number of hexes of this territory
     */
    public record Label(int faction, Point2D center, int hexes) {}

    private final Map<Hex, List<Integer>> owners;
    private final List<Territory> territories;
    private final List<Label> labels;

    private TerritoryMap(Map<Hex, List<Integer>> owners) {
        this.owners = owners;
        territories = createTerritories(owners);
        labels = createLabels(owners);
    }

    /**
     * @param worlds   the worlds with their influence
     * @param majority the share of the influence in a hex, in percent, that a faction needs to own it
     *
     * @return the territories of the factions
     */
    public static TerritoryMap create(Collection<World> worlds, int majority) {
        Map<Hex, Map<Integer, Double>> influence = new HashMap<>();
        for (World world : worlds) {
            Hex hex = findHex(world.x(), world.y());
            world.shares().forEach((faction, share) -> {
                if (share > 0) {
                    influence.computeIfAbsent(hex, key -> new HashMap<>()).merge(faction, share, Double::sum);
                }
            });
        }
        Map<Hex, List<Integer>> owners = new HashMap<>();
        influence.forEach((hex, shares) -> owners.put(hex, findOwners(shares, majority)));
        closeGaps(owners);
        return new TerritoryMap(owners);
    }

    /**
     * @param x a position in light years
     * @param y a position in light years
     *
     * @return the hex at the position
     */
    public static Hex findHex(double x, double y) {
        int nearestColumn = (int) Math.round(x / COLUMN_WIDTH);
        Hex best = null;
        double bestDistance = Double.MAX_VALUE;
        for (int column = nearestColumn - 1; column <= (nearestColumn + 1); column++) {
            int row = (int) Math.round((y - ((column & 1) * HEX_SIZE / 2)) / HEX_SIZE);
            Hex hex = new Hex(column, row);
            double distance = hex.getCenter().distanceSq(x, y);
            if (distance < bestDistance) {
                bestDistance = distance;
                best = hex;
            }
        }
        return best;
    }

    /**
     * Adds the hexes of an area to a grid, each border only once.
     *
     * @param minX the left edge in light years
     * @param minY the lower edge in light years
     * @param maxX the right edge in light years
     * @param maxY the upper edge in light years
     *
     * @return the lines between all hexes of the area
     */
    public static Path2D createGrid(double minX, double minY, double maxX, double maxY) {
        Path2D grid = new Path2D.Double();
        int lastColumn = (int) Math.ceil(maxX / COLUMN_WIDTH) + 1;
        int lastRow = (int) Math.ceil(maxY / HEX_SIZE) + 1;
        for (int column = (int) Math.floor(minX / COLUMN_WIDTH) - 1; column <= lastColumn; column++) {
            for (int row = (int) Math.floor(minY / HEX_SIZE) - 1; row <= lastRow; row++) {
                Hex hex = new Hex(column, row);
                moveTo(grid, hex.getCorner(0));
                for (int corner = 1; corner <= (SIDES / 2); corner++) {
                    lineTo(grid, hex.getCorner(corner));
                }
            }
        }
        return grid;
    }

    /**
     * @param hex a hex
     *
     * @return the number of the faction that owns it, or those of the two strongest factions if it is disputed; empty if
     *       it belongs to nobody
     */
    public List<Integer> getOwners(Hex hex) {
        return owners.getOrDefault(hex, List.of());
    }

    /** @return the territories, first those with one owner */
    public List<Territory> getTerritories() {
        return territories;
    }

    /** @return the places for the names of the factions, the largest territory first */
    public List<Label> getLabels() {
        return labels;
    }

    private static List<Integer> findOwners(Map<Integer, Double> shares, int majority) {
        List<Map.Entry<Integer, Double>> sorted = new ArrayList<>(shares.entrySet());
        sorted.sort(Map.Entry.<Integer, Double>comparingByValue().reversed().thenComparing(Map.Entry.comparingByKey()));
        double total = shares.values().stream().mapToDouble(Double::doubleValue).sum();
        int strongest = sorted.getFirst().getKey();
        if ((sorted.size() == 1) || ((sorted.getFirst().getValue() * PERCENT) >= (total * majority))) {
            return List.of(strongest);
        }
        int second = sorted.get(1).getKey();
        return List.of(Math.min(strongest, second), Math.max(strongest, second));
    }

    /** Gives empty hexes between those of a faction to it, so that its borders have no holes and notches. */
    private static void closeGaps(Map<Hex, List<Integer>> owners) {
        Map<Hex, Map<Integer, Integer>> neighbors = new HashMap<>();
        owners.forEach((hex, hexOwners) -> {
            for (int side = 0; (side < SIDES) && (hexOwners.size() == 1); side++) {
                Hex neighbor = hex.getNeighbor(side);
                if (!owners.containsKey(neighbor)) {
                    neighbors.computeIfAbsent(neighbor, key -> new HashMap<>())
                          .merge(hexOwners.getFirst(), 1, Integer::sum);
                }
            }
        });
        neighbors.forEach((hex, counts) -> {
            int most = Collections.max(counts.values());
            List<Integer> strongest = counts.keySet().stream().filter(faction -> counts.get(faction) == most).toList();
            if ((most >= NEIGHBORS_TO_CLOSE_GAP) && (strongest.size() == 1)) {
                owners.put(hex, strongest);
            }
        });
    }

    private static List<Territory> createTerritories(Map<Hex, List<Integer>> owners) {
        Map<List<Integer>, Territory> result = new HashMap<>();
        owners.forEach((hex, hexOwners) -> {
            Territory territory = result.computeIfAbsent(hexOwners,
                  key -> new Territory(key, new Path2D.Double(), new Path2D.Double()));
            moveTo(territory.area(), hex.getCorner(0));
            for (int side = 0; side < SIDES; side++) {
                if (side > 0) {
                    lineTo(territory.area(), hex.getCorner(side));
                }
                if (!hexOwners.equals(owners.get(hex.getNeighbor(side)))) {
                    moveTo(territory.outline(), hex.getCorner(side));
                    lineTo(territory.outline(), hex.getCorner(side + 1));
                }
            }
            territory.area().closePath();
        });
        return result.values().stream()
                     .sorted(Comparator.comparing(Territory::isDisputed)
                                   .thenComparing(territory -> territory.owners().toString()))
                     .toList();
    }

    private static List<Label> createLabels(Map<Hex, List<Integer>> owners) {
        Map<Integer, List<Hex>> largest = new HashMap<>();
        Set<Hex> visited = new HashSet<>();
        for (Hex start : owners.keySet()) {
            List<Integer> hexOwners = owners.get(start);
            if ((hexOwners.size() == 1) && visited.add(start)) {
                List<Hex> connected = collectConnected(start, owners, visited);
                largest.merge(hexOwners.getFirst(), connected, (a, b) -> (a.size() >= b.size()) ? a : b);
            }
        }
        List<Label> result = new ArrayList<>();
        largest.forEach((faction, hexes) -> result.add(new Label(faction, findMiddle(hexes), hexes.size())));
        result.sort(Comparator.comparingInt(Label::hexes).reversed().thenComparing(Label::faction));
        return List.copyOf(result);
    }

    private static List<Hex> collectConnected(Hex start, Map<Hex, List<Integer>> owners, Set<Hex> visited) {
        List<Hex> connected = new ArrayList<>();
        Deque<Hex> open = new ArrayDeque<>(List.of(start));
        while (!open.isEmpty()) {
            Hex hex = open.pop();
            connected.add(hex);
            for (int side = 0; side < SIDES; side++) {
                Hex neighbor = hex.getNeighbor(side);
                if (owners.get(start).equals(owners.get(neighbor)) && visited.add(neighbor)) {
                    open.push(neighbor);
                }
            }
        }
        return connected;
    }

    private static Point2D findMiddle(List<Hex> hexes) {
        double x = hexes.stream().mapToDouble(hex -> hex.getCenter().getX()).average().orElse(0);
        double y = hexes.stream().mapToDouble(hex -> hex.getCenter().getY()).average().orElse(0);
        // the average of a curved territory can be outside of it
        return hexes.contains(findHex(x, y)) ?
                     new Point2D.Double(x, y) :
                     hexes.stream()
                           .map(Hex::getCenter)
                           .min(Comparator.comparingDouble(center -> center.distanceSq(x, y)))
                           .orElseThrow();
    }

    private static void moveTo(Path2D path, Point2D point) {
        path.moveTo(point.getX(), point.getY());
    }

    private static void lineTo(Path2D path, Point2D point) {
        path.lineTo(point.getX(), point.getY());
    }
}
