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

package mekwars.server.campaign.chaos;

import java.util.HashSet;
import java.util.Set;
import java.util.function.BiFunction;

import jakarta.annotation.Nullable;
import mekwars.common.Unit;
import mekwars.common.campaign.pilot.Pilot;
import mekwars.common.campaign.pilot.PilotUpgradeCost;
import mekwars.common.chaos.TrainingState;
import mekwars.server.campaign.CampaignMain;
import mekwars.server.campaign.SArmy;
import mekwars.server.campaign.SPlayer;
import mekwars.server.campaign.SUnit;

/** Notes which pilots have fought, because the others pay more for their training in the Chaos Campaign. */
public final class PilotTraining {
    /** The types of units whose pilots can be in the barracks of a player. */
    static final int[] QUEUE_TYPES = { Unit.MEK, Unit.PROTOMEK, Unit.AERO };

    private PilotTraining() {}

    /**
     * Begins the time for training after a battle: the pilots of the army have fought, all others of the player have not.
     * Call it before units are destroyed or change their owner.
     *
     * @param player the player
     * @param army   the army that has fought
     */
    public static void noteBattle(SPlayer player, SArmy army) {
        if (!PilotUpgradeCost.isPaidWithSupportPoints(player.getMyHouse()::getConfig)) {
            return;
        }
        Set<Integer> unitsInBattle = new HashSet<>();
        army.getUnits().forEach(unit -> unitsInBattle.add(unit.getId()));
        update(player, (unit, state) -> ((unit != null) && unitsInBattle.contains(unit.getId())) ? TrainingState.FOUGHT
                                              : TrainingState.IDLE);
    }

    /**
     * Notes that a month has passed without a battle: no pilot has fought in it.
     *
     * @param player the player
     */
    public static void noteIdleMonth(SPlayer player) {
        if (PilotUpgradeCost.isPaidWithSupportPoints(player.getMyHouse()::getConfig)) {
            update(player, (unit, state) -> state.withoutBattle());
        }
    }

    /** Changes the state of all pilots. The change gets the unit of the pilot, or {@code null} for one in the barracks. */
    private static void update(SPlayer player, BiFunction<SUnit, TrainingState, TrainingState> change) {
        for (SUnit unit : player.getUnits()) {
            if (update(unit.getPilot(), unit, change)) {
                CampaignMain.campaignMain.toUser("PL|UU|" + unit.getId() + "|" + unit.toClientText(), player.getName(),
                      false);
            }
        }
        boolean isQueueChanged = false;
        for (int unitType : QUEUE_TYPES) {
            for (int weightClass = Unit.LIGHT; weightClass <= Unit.ASSAULT; weightClass++) {
                for (Pilot pilot : player.getPersonalPilotQueue().getPilotQueue(unitType, weightClass)) {
                    isQueueChanged |= update(pilot, null, change);
                }
            }
        }
        if (isQueueChanged) {
            CampaignMain.campaignMain.toUser("PL|PPQ|" + player.getPersonalPilotQueue().toClientText(),
                  player.getName(), false);
        }
        player.setSave();
    }

    /** @return {@code true} if the client must learn about it */
    private static boolean update(@Nullable Pilot pilot, @Nullable SUnit unit,
          BiFunction<SUnit, TrainingState, TrainingState> change) {
        if (pilot == null) {
            return false;
        }
        TrainingState before = pilot.getTrainingState();
        pilot.setTrainingState(change.apply(unit, before));
        return !before.equals(pilot.getTrainingState());
    }
}
