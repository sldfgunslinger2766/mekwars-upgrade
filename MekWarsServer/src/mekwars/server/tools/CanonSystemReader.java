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
import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.Comparator;
import java.util.HashSet;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;

import megamek.common.planetaryConditions.Atmosphere;
import mekhq.campaign.universe.Faction;
import mekhq.campaign.universe.Factions;
import mekhq.campaign.universe.Planet;
import mekhq.campaign.universe.PlanetarySystem;
import mekhq.campaign.universe.SourceableValue;
import mekhq.campaign.universe.Systems;
import org.jspecify.annotations.Nullable;

/**
 * Reads the star systems of MegaMek for one year. Each system becomes one world, with the climate of its main planet.
 */
final class CanonSystemReader {
    /** The world of the training faction. The server needs a planet with exactly this name. */
    static final String TRAINING_WORLD = "Solaris VII";
    /** MegaMek's system with the world of the training faction. */
    static final String TRAINING_SYSTEM_ID = "Solaris";

    /** The owner of a system that people have left. */
    static final String ABANDONED = "ABN";
    /** Owners that mean that nobody knows or uses the system. */
    private static final Set<String> NO_OWNER = Set.of("UND", "NONE");
    /** Stands for the owner of a system without one. */
    static final String UNKNOWN = "UND";
    private static final int DEFAULT_TEMPERATURE = 15;
    private static final int DEFAULT_WATER = 50;
    /** The limits of MegaMek. */
    private static final int EXTREME_TEMPERATURE = 185;
    private static final double MINIMUM_GRAVITY = 0.1;
    private static final double MAXIMUM_GRAVITY = 10.0;

    /** How far from the game year to look for another owner. */
    private static final int MOST_YEARS_AWAY = 200;

    private final LocalDate date;
    private final MapReport report;
    private final Set<String> absentOwners;
    private final Set<String> campaignOwners;

    /**
     * @param year   the game year; the map shows its first day
     * @param report receives the systems that need a look
     */
    CanonSystemReader(int year, MapReport report) {
        this(year, report, Set.of(), Set.of());
    }

    /**
     * @param year           the game year; the map shows its first day
     * @param report         receives the systems that need a look
     * @param absentOwners   the codes of factions that the campaign does not have in this year although MegaMek gives them
     *                       worlds; {@link #readBySystem} gives these worlds to an earlier or later owner
     * @param campaignOwners the codes of the factions that the campaign has; not used without absent owners
     */
    CanonSystemReader(int year, MapReport report, Set<String> absentOwners, Set<String> campaignOwners) {
        date = LocalDate.of(year, 1, 1);
        this.report = report;
        this.absentOwners = Set.copyOf(absentOwners);
        this.campaignOwners = Set.copyOf(campaignOwners);
    }

    /**
     * Loads MegaMek's systems from {@code data/universe} in the current folder.
     *
     * @return the systems
     *
     * @throws IOException if there are none
     */
    static Collection<PlanetarySystem> loadSystems() throws IOException {
        Path folder = Path.of("data", "universe", "planetary_systems");
        if (!Files.isDirectory(folder)) {
            throw new IOException(FactionGeneratorMessages.get("error.noMapData", folder.toAbsolutePath()));
        }
        Factions.setInstance(Factions.loadDefault(false));
        Systems.setInstance(Systems.loadDefault());
        return Systems.getInstance().getSystems().values();
    }

    /**
     * Selects the systems for a map. Worlds that people have left are not on the map. The system of the training
     * world is left out too, because the map gets that world from the template.
     *
     * @param systems     the systems to choose from
     * @param maxDistance the greatest distance from Terra in light years
     *
     * @return the worlds and the connector systems, sorted by name
     */
    List<MapWorld> read(Collection<PlanetarySystem> systems, int maxDistance) {
        List<MapWorld> worlds = new ArrayList<>(readBySystem(systems, maxDistance).values());
        worlds.sort(Comparator.comparing(MapWorld::name));
        return worlds;
    }

    /**
     * Does the same as {@link #read}, and tells which system each world comes from.
     *
     * @param systems     the systems to choose from
     * @param maxDistance the greatest distance from Terra in light years
     *
     * @return the worlds and the connector systems by the ID of the system
     */
    Map<String, MapWorld> readBySystem(Collection<PlanetarySystem> systems, int maxDistance) {
        List<PlanetarySystem> sorted = systems.stream()
              .filter(system -> system.getPrimaryPlanet() != null)
              .filter(system -> system.getDistanceTo(0, 0) <= maxDistance)
              .filter(system -> !TRAINING_SYSTEM_ID.equals(system.getId()))
              // connector systems come last, so that they do not take the name of a world
              .sorted(Comparator.comparing(PlanetarySystem::isConnector).thenComparing(PlanetarySystem::getId))
              .toList();

        Map<String, MapWorld> worlds = new LinkedHashMap<>();
        Set<String> usedNames = new HashSet<>(Set.of(TRAINING_WORLD.toLowerCase(Locale.ROOT)));
        for (PlanetarySystem system : sorted) {
            List<String> owners = system.isConnector() ? List.of() : readPresentOwners(system);
            if (owners.equals(List.of(ABANDONED))) {
                report.countAbandonedWorld();
                continue;
            }
            worlds.put(system.getId(), readWorld(system, makeUnique(system.getName(date), usedNames), owners));
        }
        return worlds;
    }

    /**
     * Finds out who controls a system on the first day of the year.
     *
     * @param system the system
     *
     * @return MegaMek's codes of the owners in a fixed order; {@link #ABANDONED} alone for a system without people, and
     *       {@link #UNKNOWN} alone if there is no known owner
     */
    List<String> readOwners(PlanetarySystem system) {
        return readOwners(system, date);
    }

    /**
     * Finds the owners. If one of them does not exist in the campaign, the world goes to those who had it before. If the
     * campaign does not have these either, it goes to the next later owner that the campaign has. If there is none, the
     * world keeps the owners it has.
     */
    private List<String> readPresentOwners(PlanetarySystem system) {
        List<String> owners = readOwners(system);
        if (Collections.disjoint(owners, absentOwners)) {
            return owners;
        }
        List<String> otherOwners = findEarlierOwners(system);
        for (int years = 1; (years <= MOST_YEARS_AWAY) && !isInCampaign(otherOwners); years++) {
            otherOwners = readOwners(system, date.plusYears(years));
        }
        if (!isInCampaign(otherOwners)) {
            return owners;
        }
        report.addOtherOwner(String.join(", ", owners), String.join(", ", otherOwners));
        return otherOwners;
    }

    /** @return the last owners before the game year that can have the world; empty if there are none */
    private List<String> findEarlierOwners(PlanetarySystem system) {
        for (int years = 1; years <= MOST_YEARS_AWAY; years++) {
            List<String> owners = readOwners(system, date.minusYears(years));
            boolean isInhabited = !owners.equals(List.of(ABANDONED)) && !owners.equals(List.of(UNKNOWN));
            if (isInhabited && Collections.disjoint(owners, absentOwners)) {
                return owners;
            }
        }
        return List.of();
    }

    private boolean isInCampaign(List<String> owners) {
        return !Collections.disjoint(owners, campaignOwners);
    }

    private static List<String> readOwners(PlanetarySystem system, LocalDate when) {
        Set<String> owners = new TreeSet<>();
        for (Faction faction : system.getFactionSet(when)) {
            owners.add(faction.getShortName());
        }
        owners.removeAll(NO_OWNER);
        return owners.isEmpty() ? List.of(UNKNOWN) : List.copyOf(owners);
    }

    /** The server finds planets by name, and saves each in a file with that name. */
    private String makeUnique(String canonName, Set<String> usedNames) {
        String safeName = FactionGenerator.toSafePlanetName(canonName);
        String name = safeName;
        for (int number = 2; !usedNames.add(name.toLowerCase(Locale.ROOT)); number++) {
            name = "%s %d".formatted(safeName, number);
        }
        if (!name.equals(canonName)) {
            report.addRenamedWorld(canonName, name);
        }
        return name;
    }

    private MapWorld readWorld(PlanetarySystem system, String name, List<String> owners) {
        Planet planet = system.getPrimaryPlanet();
        Integer temperature = getValue(planet.getSourcedTemperature(date));
        if (temperature == null) {
            report.addMissingValue(name, "temperature", DEFAULT_TEMPERATURE);
            temperature = DEFAULT_TEMPERATURE;
        }
        Double gravity = planet.getGravity();
        if (gravity == null) {
            report.addMissingValue(name, "gravity", 1);
            gravity = 1.0;
        }
        Integer water = getValue(planet.getSourcedPercentWater(date));
        if (water == null) {
            report.addMissingValue(name, "water", DEFAULT_WATER);
            water = DEFAULT_WATER;
        }
        Atmosphere pressure = getValue(planet.getSourcedPressure(date));
        if (pressure == null) {
            report.addMissingValue(name, "pressure", Atmosphere.STANDARD);
            pressure = Atmosphere.STANDARD;
        }
        return new MapWorld(name, system.getX(), system.getY(), owners, system.getPopulation(date),
              Math.clamp(temperature, -EXTREME_TEMPERATURE, EXTREME_TEMPERATURE),
              Math.clamp(gravity, MINIMUM_GRAVITY, MAXIMUM_GRAVITY), Math.clamp(water, 0, 100), pressure,
              planet.getAtmosphere(date), system.isConnector());
    }

    private static <T> @Nullable T getValue(@Nullable SourceableValue<T> sourced) {
        return (sourced == null) ? null : sourced.getValue();
    }
}
