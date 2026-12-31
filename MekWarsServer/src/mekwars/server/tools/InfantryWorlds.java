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
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.function.Predicate;

import jakarta.annotation.Nullable;

/**
 * Chooses the worlds where infantry is raised. MegaMek's unit files do not name a world for infantry, because every
 * population can provide it.
 *
 * @param worlds       the worlds that players see, without the one of the training faction
 * @param capitals     the names of the capitals on the map by the name of the faction; factions without one are missing
 */
record InfantryWorlds(Collection<World> worlds, Map<String, String> capitals) {
    /** Which worlds get factories for infantry. The name of the constant is part of the key of its text. */
    enum Choice {
        /** One world for each faction: its capital, or another world if the capital is not its own. */
        CAPITALS,
        /** All worlds that belong to a faction. */
        ALL,
        /** No world. */
        NONE
    }

    /** Why a faction gets the factory on this world. The name of the constant is part of the key of its text. */
    enum Reason {
        /** The world is the capital, and belongs to the faction. */
        CAPITAL,
        /** The faction does not own its capital. This is the world with the most people that it owns. */
        OWN_WORLD,
        /** The faction only has a part of some worlds. The factory works when a faction gets the majority there. */
        SHARED_WORLD
    }

    /**
     * A world of the map.
     *
     * @param name       the name
     * @param population the number of people; 0 if it is not known
     * @param influence  the influence by the name of the faction
     */
    record World(String name, long population, Map<String, Integer> influence) {
        /**
         * The server gives the factories of a world only to a faction that has more influence than any other, and by
         * default at least half of it.
         *
         * @return the name of this faction, or {@code null} if there is none
         */
        @Nullable String findOwner() {
            int total = influence.values().stream().mapToInt(Integer::intValue).sum();
            List<Map.Entry<String, Integer>> sorted = influence.entrySet().stream()
                                                            .sorted(Map.Entry.<String, Integer>comparingByValue().reversed())
                                                            .toList();
            if (sorted.isEmpty()) {
                return null;
            }
            int most = sorted.getFirst().getValue();
            boolean isTied = (sorted.size() > 1) && (sorted.get(1).getValue() == most);
            boolean isMajority = (most > 0) && ((most * 2) >= total);
            return (isMajority && !isTied) ? sorted.getFirst().getKey() : null;
        }
    }

    /**
     * A new factory.
     *
     * @param world   the name of the world
     * @param faction the name of the founder
     * @param reason  why it is there
     */
    record Site(String world, String faction, Reason reason) {}

    /**
     * @param factions the names of the factions of the campaign
     *
     * @return one site for each faction that has a world; never two on the same world
     */
    List<Site> findCapitals(Collection<String> factions) {
        List<Site> sites = new ArrayList<>();
        List<String> withoutOwnWorld = new ArrayList<>();
        Set<String> usedWorlds = new HashSet<>();
        for (String faction : factions) {
            String capital = capitals.get(faction);
            String largest = findLargest(world -> faction.equals(world.findOwner()));
            if (largest == null) {
                withoutOwnWorld.add(faction);
                continue;
            }
            boolean ownsCapital = worlds.stream()
                                        .anyMatch(world -> world.name().equals(capital)
                                                                 && faction.equals(world.findOwner()));
            sites.add(ownsCapital ? new Site(capital, faction, Reason.CAPITAL)
                            : new Site(largest, faction, Reason.OWN_WORLD));
        }
        // last, so that they do not take a world from its owner
        sites.forEach(site -> usedWorlds.add(site.world()));
        for (String faction : withoutOwnWorld) {
            String shared = findLargest(world -> (world.influence().getOrDefault(faction, 0) > 0)
                                                       && !usedWorlds.contains(world.name()));
            if (shared != null) {
                usedWorlds.add(shared);
                sites.add(new Site(shared, faction, Reason.SHARED_WORLD));
            }
        }
        return sites;
    }

    /**
     * @param factions the names of the factions of the campaign
     *
     * @return a site on each world that one of the factions owns
     */
    List<Site> findAll(Collection<String> factions) {
        List<Site> sites = new ArrayList<>();
        for (World world : worlds) {
            String owner = world.findOwner();
            if ((owner != null) && factions.contains(owner)) {
                boolean isCapital = world.name().equals(capitals.get(owner));
                sites.add(new Site(world.name(), owner, isCapital ? Reason.CAPITAL : Reason.OWN_WORLD));
            }
        }
        return sites;
    }

    /** @return the name of the world with the most people, or the first name of several */
    private @Nullable String findLargest(Predicate<World> condition) {
        return worlds.stream()
                     .filter(condition)
                     .min(Comparator.comparingLong(World::population).reversed().thenComparing(World::name))
                     .map(World::name)
                     .orElse(null);
    }
}
