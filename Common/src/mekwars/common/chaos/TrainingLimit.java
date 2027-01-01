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

package mekwars.common.chaos;

import java.util.Optional;

/** How much a pilot can learn between two battles. The operator chooses one for the server. */
public enum TrainingLimit {
    /** Pilots can train as often as their player can pay for it. */
    NONE("None"),
    /** Gunnery and piloting improve by one step each; nothing limits special abilities. */
    ONE_STEP("OneStep"),
    /**
     * As {@link #ONE_STEP}, but a pilot can learn a special ability only instead of these steps, and only after having
     * fought in the last battle.
     */
    SKILLS_OR_ABILITY("SkillsOrAbility");

    private final String key;

    TrainingLimit(String key) {
        this.key = key;
    }

    /** @return the name in the settings, which never changes */
    public String getKey() {
        return key;
    }

    /**
     * Finds a choice by its name in the settings.
     *
     * @param key the name
     *
     * @return the choice, or empty if the name is unknown
     */
    public static Optional<TrainingLimit> find(String key) {
        for (TrainingLimit limit : values()) {
            if (limit.key.equals(key)) {
                return Optional.of(limit);
            }
        }
        return Optional.empty();
    }

    /**
     * @param state what the pilot has done since the last battle
     *
     * @return {@code true} if the pilot can improve gunnery now
     */
    public boolean isGunneryPossible(TrainingState state) {
        return isSkillPossible(state.hasTrainedGunnery(), state);
    }

    /**
     * @param state what the pilot has done since the last battle
     *
     * @return {@code true} if the pilot can improve piloting now
     */
    public boolean isPilotingPossible(TrainingState state) {
        return isSkillPossible(state.hasTrainedPiloting(), state);
    }

    private boolean isSkillPossible(boolean isTrained, TrainingState state) {
        return switch (this) {
            case NONE -> true;
            case ONE_STEP -> !isTrained;
            case SKILLS_OR_ABILITY -> !isTrained && !state.hasTrainedAbility();
        };
    }

    /**
     * @param state what the pilot has done since the last battle
     *
     * @return {@code true} if the pilot can learn a special ability, or its next level, now
     */
    public boolean isAbilityPossible(TrainingState state) {
        return (this != SKILLS_OR_ABILITY) || (state.hasFought() && !state.hasTrained());
    }
}
