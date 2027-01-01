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
package mekwars.common.chaos;

import java.util.Set;
import java.util.TreeSet;
import java.util.stream.Collectors;

/**
 * Whether a player still chooses the force for the start of the campaign. The server saves it with the player, and sends it to
 * the client in the same form.
 *
 * @param isOpen      {@code true} as long as the player can take units and give them back
 * @param fromOthers  the IDs of the units that come from the build tables of other factions
 */
public record StartForceState(boolean isOpen, Set<Integer> fromOthers) {
    /** The player has begun the campaign, or the server has no such forces. */
    public static final StartForceState CLOSED = new StartForceState(false, Set.of());

    private static final String OPEN = "open";
    private static final String SEPARATOR = ":";

    /** Copies the IDs. */
    public StartForceState {
        fromOthers = Set.copyOf(fromOthers);
    }

    /** @return a force without units, which the player can choose now */
    public static StartForceState open() {
        return new StartForceState(true, Set.of());
    }

    /**
     * @param unitId the ID of a unit that the player has taken from the tables of another faction
     *
     * @return the new state
     */
    public StartForceState with(int unitId) {
        Set<Integer> units = new TreeSet<>(fromOthers);
        units.add(unitId);
        return new StartForceState(isOpen, units);
    }

    /**
     * @param unitId the ID of a unit that the player has given back
     *
     * @return the new state
     */
    public StartForceState without(int unitId) {
        Set<Integer> units = new TreeSet<>(fromOthers);
        units.remove(unitId);
        return new StartForceState(isOpen, units);
    }

    /** @return the text for the file of the player and for the client */
    public String toText() {
        String units = new TreeSet<>(fromOthers).stream().map(String::valueOf).collect(Collectors.joining(","));
        return (isOpen ? OPEN : "closed") + SEPARATOR + units;
    }

    /**
     * @param text the result of {@link #toText()}
     *
     * @return the state
     *
     * @throws IllegalArgumentException if it is damaged
     */
    public static StartForceState parse(String text) {
        String[] parts = text.split(SEPARATOR, -1);
        Set<Integer> units = new TreeSet<>();
        if ((parts.length > 1) && !parts[1].isEmpty()) {
            for (String unit : parts[1].split(",")) {
                units.add(Integer.valueOf(unit));
            }
        }
        return new StartForceState(OPEN.equals(parts[0]), units);
    }
}
