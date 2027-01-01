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

/**
 * What a pilot has done since the last battle of the player. It decides the price of training, and whether the pilot can
 * train at all, see {@link TrainingLimit}.
 *
 * @param hasFought          {@code true} if the pilot took part in that battle
 * @param hasTrainedGunnery  {@code true} if the pilot has improved gunnery since then
 * @param hasTrainedPiloting {@code true} if the pilot has improved piloting since then
 * @param hasTrainedAbility  {@code true} if the pilot has learned a special ability since then
 */
public record TrainingState(boolean hasFought, boolean hasTrainedGunnery, boolean hasTrainedPiloting,
                            boolean hasTrainedAbility) {
    /** A pilot who has not fought and not trained, for example a new one. */
    public static final TrainingState IDLE = new TrainingState(false, false, false, false);
    /** A pilot who comes out of a battle. */
    public static final TrainingState FOUGHT = new TrainingState(true, false, false, false);

    private static final int FOUGHT_BIT = 1;
    private static final int GUNNERY_BIT = 2;
    private static final int PILOTING_BIT = 4;
    private static final int ABILITY_BIT = 8;

    /**
     * Reads the number in saved files and messages.
     *
     * @param number the result of {@link #toNumber()}; older files have 0 here
     *
     * @return the state
     */
    public static TrainingState fromNumber(int number) {
        if (number < 0) {
            return IDLE;
        }
        return new TrainingState((number & FOUGHT_BIT) != 0, (number & GUNNERY_BIT) != 0, (number & PILOTING_BIT) != 0,
              (number & ABILITY_BIT) != 0);
    }

    /** @return the number for {@link #fromNumber} */
    public int toNumber() {
        return (hasFought ? FOUGHT_BIT : 0) + (hasTrainedGunnery ? GUNNERY_BIT : 0)
                     + (hasTrainedPiloting ? PILOTING_BIT : 0) + (hasTrainedAbility ? ABILITY_BIT : 0);
    }

    /** @return {@code true} if the pilot has trained anything since the last battle */
    public boolean hasTrained() {
        return hasTrainedGunnery || hasTrainedPiloting || hasTrainedAbility;
    }

    /** @return the state after a month without a battle; the limit for training still counts until the next battle */
    public TrainingState withoutBattle() {
        return new TrainingState(false, hasTrainedGunnery, hasTrainedPiloting, hasTrainedAbility);
    }

    /** @return the state after a step of gunnery */
    public TrainingState withGunnery() {
        return new TrainingState(hasFought, true, hasTrainedPiloting, hasTrainedAbility);
    }

    /** @return the state after a step of piloting */
    public TrainingState withPiloting() {
        return new TrainingState(hasFought, hasTrainedGunnery, true, hasTrainedAbility);
    }

    /** @return the state after learning a special ability */
    public TrainingState withAbility() {
        return new TrainingState(hasFought, hasTrainedGunnery, hasTrainedPiloting, true);
    }
}
