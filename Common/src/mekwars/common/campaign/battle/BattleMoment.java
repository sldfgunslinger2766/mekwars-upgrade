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

package mekwars.common.campaign.battle;

import jakarta.annotation.Nonnull;
import megamek.common.enums.GamePhase;

/**
 * When something happened in a battle. Both sides can reach something in the same phase, so the round is not enough.
 *
 * @param round the round, 0 before the first one
 * @param phase the phase; never a phase that only shows a report, see {@link #of}
 */
public record BattleMoment(int round, GamePhase phase) implements Comparable<BattleMoment> {

    /**
     * @param round the round
     * @param phase the phase; a phase that shows the report of another one counts as that one
     *
     * @return the moment
     */
    public static BattleMoment of(int round, GamePhase phase) {
        GamePhase reported = switch (phase) {
            case INITIATIVE_REPORT -> GamePhase.INITIATIVE;
            case TARGETING_REPORT -> GamePhase.TARGETING;
            case MOVEMENT_REPORT -> GamePhase.MOVEMENT;
            case OFFBOARD_REPORT -> GamePhase.OFFBOARD;
            case FIRING_REPORT -> GamePhase.FIRING;
            case PHYSICAL_REPORT -> GamePhase.PHYSICAL;
            case END_REPORT, VICTORY -> GamePhase.END;
            default -> phase;
        };
        return new BattleMoment(round, reported);
    }

    /**
     * @param text the text of {@link #toString()}
     *
     * @return the moment
     *
     * @throws IllegalArgumentException if this is no moment
     */
    static BattleMoment parse(String text) {
        int separator = text.indexOf('.');
        if (separator < 0) {
            throw new IllegalArgumentException("No moment of a battle: " + text);
        }
        return of(Integer.parseInt(text.substring(0, separator)), GamePhase.valueOf(text.substring(separator + 1)));
    }

    @Override
    public int compareTo(@Nonnull BattleMoment other) {
        return (round == other.round) ? phase.compareTo(other.phase) : Integer.compare(round, other.round);
    }

    @Override
    public String toString() {
        return round + "." + phase.name();
    }
}
