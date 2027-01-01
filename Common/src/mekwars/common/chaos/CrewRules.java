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

import java.util.EnumMap;
import java.util.List;
import java.util.Map;

import mekwars.common.chaos.PriceRules.Crew;
import mekwars.common.chaos.PriceRules.Experience;

/**
 * Which personnel players can hire. {@link PriceRules} has the prices.
 *
 * @param isChosenByPlayer     {@code true} if players choose the experience of a crew, {@code false} if the faction sends any
 *                             crew, whose skill decides the price
 * @param skills               the skills of new personnel for each experience
 * @param hasExperiencedTroops {@code true} if infantry and ProtoMek pilots can be better than green, too
 * @param isReplacementPaid    {@code true} if the player pays for the successor of a dismissed pilot like for a new crew,
 *                             {@code false} if the faction sends one for free; only without own barracks
 * @param isEveryCrewHired     {@code true} if only the force at the start of the campaign has crews, and players hire all
 *                             others, {@code false} if the faction sends them for free
 */
public record CrewRules(boolean isChosenByPlayer, Map<Experience, Skills> skills, boolean hasExperiencedTroops,
                        boolean isReplacementPaid, boolean isEveryCrewHired) {
    /**
     * The skills of new personnel, where a lower number is better.
     *
     * @param gunnery  the gunnery skill
     * @param piloting the piloting skill
     */
    public record Skills(int gunnery, int piloting) {}

    /** Refuses missing skills, and copies the map. */
    public CrewRules {
        skills = Map.copyOf(new EnumMap<>(skills));
        if (skills.size() != Experience.values().length) {
            throw new IllegalArgumentException("The skills of an experience are missing");
        }
    }

    /**
     * @param crew the kind of personnel
     *
     * @return the experience that it can have, without looking at the prices
     */
    public List<Experience> getPossible(Crew crew) {
        boolean isLimited = switch (crew) {
            case PROTOMEK_PILOT, FOOT_INFANTRY, MOTORIZED_INFANTRY, JUMP_INFANTRY -> !hasExperiencedTroops;
            case MEK_PILOT, FIGHTER_PILOT, VEHICLE_CREW, BATTLE_ARMOR -> false;
        };
        return isLimited ? List.of(Experience.GREEN) : List.of(Experience.values());
    }

    /**
     * Finds the experience of a crew that the player did not choose. The sum of both skills decides.
     *
     * @param crew     the kind of personnel
     * @param gunnery  its gunnery skill
     * @param piloting its piloting skill
     *
     * @return the best experience that it reaches
     */
    public Experience getExperience(Crew crew, int gunnery, int piloting) {
        Experience best = Experience.GREEN;
        for (Experience experience : getPossible(crew)) {
            Skills needed = skills.get(experience);
            if ((gunnery + piloting) <= (needed.gunnery() + needed.piloting())) {
                best = experience;
            }
        }
        return best;
    }
}
