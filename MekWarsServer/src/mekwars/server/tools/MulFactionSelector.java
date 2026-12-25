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
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Set;
import java.util.TreeSet;
import java.util.function.Function;
import java.util.stream.Collectors;

import megamek.common.universe.Faction2;
import org.jspecify.annotations.Nullable;

/**
 * Selects the factions of a campaign from the Master Unit List. The list decides which factions exist in the game year
 * and what they are called. The key and the color come from MegaMek, because its planets and units use the same keys.
 */
final class MulFactionSelector {
    /** For factions that MegaMek does not have. */
    private static final String DEFAULT_COLOR = "#c0c0c0";
    /** MegaMek's mercenary commands, which it does not mark as mercenaries, have keys like {@code MERC.WD}. */
    private static final String MERCENARY_COMMAND_PREFIX = "MERC.";

    /**
     * The factions for a campaign.
     *
     * @param factions   the factions, sorted by name
     * @param absentKeys the keys of the factions of the Master Unit List that do not exist in the game year
     * @param notes      texts for the operator about factions that need a look
     */
    record Selection(List<GeneratedFaction> factions, Set<String> absentKeys, List<String> notes) {}

    private final MulFactionList list;
    private final Map<String, Faction2> megaMekFactions;
    private final int year;

    /**
     * @param list            the Master Unit List
     * @param megaMekFactions the factions and commands of MegaMek
     * @param year            the game year
     */
    MulFactionSelector(MulFactionList list, Collection<Faction2> megaMekFactions, int year) {
        this.list = list;
        this.megaMekFactions = megaMekFactions.stream()
              .collect(Collectors.toMap(Faction2::getKey, Function.identity(), (first, second) -> first));
        this.year = year;
    }

    /**
     * Selects the factions of the game year.
     * <p>
     * Some factions of the Master Unit List are one and the same for MegaMek, such as the Lyran Commonwealth and the
     * Lyran Alliance. If both exist in the year, the campaign gets the one that began later.
     *
     * @return the factions
     */
    Selection select() {
        List<String> notes = new ArrayList<>();
        if (list.isSupplied()) {
            notes.add(FactionGeneratorMessages.get("report.mul.supplied", MulFactionList.ADDRESS));
        }
        Map<MulFaction, String> keys = findKeys();
        Map<String, MulFaction> selected = new HashMap<>();
        List<MulFaction> byAge = list.factions().stream()
              .sorted(Comparator.comparingInt(MulFaction::firstYear))
              .toList();
        for (MulFaction faction : byAge) {
            if (faction.isActiveInYear(year)) {
                MulFaction older = selected.put(keys.get(faction), faction);
                if (older != null) {
                    notes.add(FactionGeneratorMessages.get("report.mul.same", older.name(), faction.name()));
                }
            }
        }

        List<GeneratedFaction> factions = new ArrayList<>();
        selected.forEach((key, faction) -> factions.add(convert(faction, key)));
        factions.sort(Comparator.comparing(GeneratedFaction::name));
        List<String> unknownNames = factions.stream()
              .filter(faction -> !megaMekFactions.containsKey(faction.key()))
              .map(GeneratedFaction::name)
              .toList();
        if (!unknownNames.isEmpty()) {
            notes.add(FactionGeneratorMessages.get("report.mul.unknown", String.join(", ", unknownNames)));
        }
        Set<String> absentKeys = new TreeSet<>(keys.values());
        absentKeys.removeAll(selected.keySet());
        return new Selection(factions, absentKeys, notes);
    }

    private Map<MulFaction, String> findKeys() {
        Map<MulFaction, String> keys = new HashMap<>();
        Set<String> usedKeys = new HashSet<>(list.keys().values());
        for (MulFaction faction : list.factions()) {
            String key = list.keys().get(faction.page());
            if (key == null) {
                // the faction is newer than the supplied list
                key = findKeyByName(faction.name());
            }
            if (key == null) {
                key = makeKey(faction, usedKeys);
            }
            usedKeys.add(key);
            keys.put(faction, key);
        }
        return keys;
    }

    private @Nullable String findKeyByName(String name) {
        return megaMekFactions.values().stream()
              .filter(faction -> faction.getName(year).equalsIgnoreCase(name)
                    || faction.getName().equalsIgnoreCase(name))
              .map(Faction2::getKey)
              .min(Comparator.naturalOrder())
              .orElse(null);
    }

    /** Makes a key that no other faction has, neither here nor in MegaMek. */
    private String makeKey(MulFaction faction, Set<String> usedKeys) {
        String letters = faction.abbreviation().replaceAll("[^A-Za-z0-9]", "").toUpperCase(Locale.ROOT);
        String abbreviation = letters.isEmpty() ? "MUL" : letters;
        String key = abbreviation;
        for (int number = 2; megaMekFactions.containsKey(key) || usedKeys.contains(key); number++) {
            key = abbreviation + number;
        }
        return key;
    }

    private GeneratedFaction convert(MulFaction faction, String key) {
        String name = FactionGenerator.toSafeName(faction.name());
        Faction2 megaMekFaction = megaMekFactions.get(key);
        if (megaMekFaction == null) {
            return new GeneratedFaction(key, name, DEFAULT_COLOR, false);
        }
        GeneratedFaction converted = FactionGenerator.convert(megaMekFaction, name);
        boolean isMercenary = converted.mercenary() || key.startsWith(MERCENARY_COMMAND_PREFIX);
        return new GeneratedFaction(key, name, converted.color(), isMercenary);
    }
}
