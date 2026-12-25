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

import java.time.LocalDate;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import mekhq.campaign.universe.Planet;
import mekhq.campaign.universe.PlanetarySystem;

/**
 * Finds the star systems that unit files name as places of production. The files have the names of systems or planets,
 * often followed by a place in parentheses: {@code Huntress (Phan City)}.
 */
final class FactoryWorldFinder {
    /** Worlds can have other names in other centuries. */
    private static final int FIRST_CENTURY = 2300;
    private static final int LAST_CENTURY = 3200;
    private static final int CENTURY = 100;

    private static final Pattern PARENTHESES = Pattern.compile("\\s*\\([^()]*\\)?\\s*$");
    private static final Pattern LIST_SEPARATOR = Pattern.compile("\\s*,\\s*|\\s+/\\s+");
    private static final Pattern PLACE = Pattern.compile("\\(([^()]+)\\)\\s*$");
    /** The number of a planet, as in "Sirius V". Systems and unit files do not always have it. */
    private static final Pattern PLANET_NUMBER = Pattern.compile("\\s+[IVX]+$");
    /** Names in unit files that are written differently than in the star systems. */
    private static final Map<String, String> SPELLINGS = Map.of("new vandenberg", "new vandenburg");
    /** The home system; it is meant if several systems have a planet named Mars. */
    private static final String HOME_SYSTEM = "Terra";
    /** MegaMek marks the world of the Clans if another one has the same name. */
    private static final String CLAN_MARK = "(Clan)";

    private final Map<String, Set<String>> systemsByName = new HashMap<>();
    private final Map<String, Set<String>> systemsByShortName = new HashMap<>();
    private final Map<String, Set<String>> systemsByNameWithoutNumber = new HashMap<>();
    private final Map<String, Set<String>> systemsByPlanet = new HashMap<>();

    /**
     * The result of a search.
     *
     * @param systemIds the systems that were found
     * @param unknown   the names that no system has
     * @param ambiguous the names that several systems have
     */
    record Result(Set<String> systemIds, Set<String> unknown, Set<String> ambiguous) {}

    /**
     * @param systems MegaMek's star systems
     * @param year    the game year; the names of this year are known, and those at the start of each century
     */
    FactoryWorldFinder(Collection<PlanetarySystem> systems, int year) {
        List<LocalDate> dates = new ArrayList<>(List.of(LocalDate.of(year, 1, 1)));
        for (int century = FIRST_CENTURY; century <= LAST_CENTURY; century += CENTURY) {
            dates.add(LocalDate.of(century, 1, 1));
        }
        for (PlanetarySystem system : systems) {
            if (system.isConnector() || (system.getPrimaryPlanet() == null)) {
                continue;
            }
            Set<String> names = new TreeSet<>(Set.of(system.getId()));
            dates.forEach(date -> names.add(system.getName(date)));
            for (String name : names) {
                add(systemsByName, name, system);
                add(systemsByShortName, removePlace(name), system);
                add(systemsByNameWithoutNumber, removeNumber(removePlace(name)), system);
                // for example Wernke (Talon)
                add(systemsByPlanet, getPlace(name), system);
            }
            for (Planet planet : system.getPlanets()) {
                dates.forEach(date -> add(systemsByPlanet, planet.getName(date), system));
            }
        }
    }

    private static void add(Map<String, Set<String>> index, String name, PlanetarySystem system) {
        index.computeIfAbsent(toKey(name), key -> new TreeSet<>()).add(system.getId());
    }

    /** Unit files and systems do not always agree on accents, capital letters and spaces. */
    private static String toKey(String name) {
        String key = FactionGenerator.toSafePlanetName(name).toLowerCase(Locale.ROOT).replaceAll("\\s+", " ");
        return SPELLINGS.getOrDefault(key, key);
    }

    private static String removePlace(String name) {
        return PARENTHESES.matcher(name).replaceFirst("");
    }

    private static String getPlace(String name) {
        Matcher matcher = PLACE.matcher(name);
        return matcher.find() ? matcher.group(1) : "";
    }

    private static String removeNumber(String name) {
        return PLANET_NUMBER.matcher(name).replaceFirst("");
    }

    /**
     * Finds the systems for the text of a unit file.
     *
     * @param text   the name of a world, or several names separated by commas
     * @param isClan {@code true} for a Clan unit; it decides between two worlds with the same name
     *
     * @return the systems
     */
    Result find(String text, boolean isClan) {
        Result result = new Result(new TreeSet<>(), new TreeSet<>(), new TreeSet<>());
        for (String name : LIST_SEPARATOR.split(text)) {
            if (name.isBlank()) {
                continue;
            }
            Set<String> systems = select(findCandidates(name), isClan);
            if (systems.isEmpty()) {
                result.unknown().add(name);
            } else if (systems.size() > 1) {
                result.ambiguous().add(name);
            } else {
                result.systemIds().addAll(systems);
            }
        }
        return result;
    }

    /** Tries the closest matches first. */
    private Set<String> findCandidates(String name) {
        String shortName = removePlace(name);
        Set<String> systems = find(systemsByName, name);
        if (systems.isEmpty()) {
            systems = find(systemsByName, shortName);
        }
        if (systems.isEmpty()) {
            systems = find(systemsByShortName, shortName);
        }
        if (systems.isEmpty()) {
            systems = find(systemsByNameWithoutNumber, removeNumber(shortName));
        }
        if (systems.isEmpty()) {
            // for example Haven (Colleen), a planet and its system
            systems = find(systemsByShortName, getPlace(name));
        }
        if (systems.isEmpty()) {
            systems = find(systemsByPlanet, shortName);
            return systems.contains(HOME_SYSTEM) ? Set.of(HOME_SYSTEM) : systems;
        }
        return systems;
    }

    private static Set<String> find(Map<String, Set<String>> index, String name) {
        String key = toKey(name);
        return key.isEmpty() ? Set.of() : index.getOrDefault(key, Set.of());
    }

    private static Set<String> select(Set<String> candidates, boolean isClan) {
        if (candidates.size() < 2) {
            return candidates;
        }
        Set<String> selected = new TreeSet<>(candidates);
        selected.removeIf(system -> system.endsWith(CLAN_MARK) != isClan);
        return selected.isEmpty() ? candidates : selected;
    }
}
