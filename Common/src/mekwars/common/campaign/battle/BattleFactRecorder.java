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

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.TreeMap;

import jakarta.annotation.Nullable;
import megamek.common.OffBoardDirection;
import megamek.common.enums.GamePhase;
import megamek.common.game.Game;
import megamek.common.interfaces.IEntityRemovalConditions;
import megamek.common.units.EjectedCrew;
import megamek.common.units.Entity;
import mekwars.common.campaign.battle.UnitFacts.State;

/**
 * Notes on the host of a battle what happens to the units, and when. MegaMek only knows their present state.
 * <p>
 * MegaMek announces a phase after the damage of the phase before is done, but before it removes the destroyed units. So
 * all units are looked at then, and what is new belongs to the phase before.
 */
public class BattleFactRecorder {
    private final Map<Integer, UnitFacts> units = new TreeMap<>();
    /** The units in the last report to the campaign server */
    private final Map<Integer, UnitFacts> reported = new TreeMap<>();
    /** The battle that is fought, or the last one; {@code null} before the first */
    private Game game;
    private boolean isRecording = false;
    /** Whether the campaign server does not know yet that this is a new battle */
    private boolean isNew = false;
    private int round = 0;
    private boolean isOver = false;
    private boolean isForced = false;

    /**
     * Looks at all units. Call this when MegaMek announces a phase.
     *
     * @param currentGame the battle
     * @param oldPhase    the phase that has ended
     * @param newPhase    the phase that begins
     *
     * @return what the campaign server does not know yet; empty if there is nothing
     */
    public synchronized Optional<BattleFacts> changePhase(Game currentGame, GamePhase oldPhase, GamePhase newPhase) {
        if (newPhase.isExchange()) {
            // the players have left the lounge
            begin(currentGame);
            isNew = true;
            return Optional.empty();
        }
        if (newPhase.isLounge() || newPhase.isUnknown() || newPhase.isSelection()) {
            isRecording = false;
            return Optional.empty();
        }
        if (!isRecording || (game != currentGame)) {
            // a saved battle goes on
            begin(currentGame);
        }

        round = game.getRoundCount();
        isOver = newPhase.isVictory();
        isForced = isOver && game.isForceVictory();
        lookAtUnits(BattleMoment.of(round, oldPhase));
        return takeNews();
    }

    private void begin(Game newGame) {
        game = newGame;
        isRecording = true;
        isNew = false;
        units.clear();
        reported.clear();
    }

    private void lookAtUnits(BattleMoment now) {
        for (Entity unit : game.getEntitiesVector()) {
            if (!(unit instanceof EjectedCrew)) {
                boolean isDestroyed = unit.isDestroyed() || unit.isDoomed();
                note(unit, isDestroyed ? State.DESTROYED : getPresentState(unit), now);
            } else if (unit.isDestroyed() || unit.isDoomed()) {
                notePilotKilled((EjectedCrew) unit);
            }
        }
        for (Entity unit : game.getOutOfGameEntitiesVector()) {
            UnitFacts known = units.get(unit.getId());
            if (unit instanceof EjectedCrew crew) {
                if (crew.isDestroyed()) {
                    notePilotKilled(crew);
                }
            } else if ((known == null) || !known.state().isGone()) {
                // the unit was removed before this host has loaded the battle
                noteRemoval(unit, now);
            } else if (isPilotKilled(unit) && !known.isPilotKilled()) {
                units.put(unit.getId(), withKilledPilot(known));
            }
        }
    }

    private static State getPresentState(Entity unit) {
        return (unit.isDeployed() && !unit.isOffBoard()) ? State.ON_MAP : State.OFF_MAP;
    }

    /**
     * Notes that a unit takes no more part in the battle. It is reported with the next phase.
     *
     * @param unit the unit that MegaMek has removed
     */
    public synchronized void remove(Entity unit) {
        if (isRecording && !(unit instanceof EjectedCrew)) {
            noteRemoval(unit, BattleMoment.of(game.getRoundCount(), game.getPhase()));
        }
    }

    private void noteRemoval(Entity unit, BattleMoment now) {
        UnitFacts known = units.get(unit.getId());
        if ((known != null) && (known.state() == State.DESTROYED)) {
            return;
        }
        switch (unit.getRemovalCondition()) {
            case IEntityRemovalConditions.REMOVE_IN_RETREAT, IEntityRemovalConditions.REMOVE_PUSHED ->
                  note(unit, State.LEFT, now);
            case IEntityRemovalConditions.REMOVE_CAPTURED -> note(unit, State.CAPTURED, now);
            case IEntityRemovalConditions.REMOVE_NEVER_JOINED -> {
                // squadrons and the like only change their form
            }
            default -> note(unit, State.DESTROYED, now);
        }
    }

    private void note(Entity unit, State state, BattleMoment now) {
        UnitFacts known = units.get(unit.getId());
        BattleMoment crippledSince = null;
        if (unit.isCrippled(true)) {
            crippledSince = ((known == null) || (known.crippledSince() == null)) ? now : known.crippledSince();
        }
        BattleMoment goneSince = null;
        if (state.isGone()) {
            goneSince = ((known == null) || (known.state() != state)) ? now : known.goneSince();
        }
        // MegaMek replaces it by the edge over which a unit flees
        int start = (known == null) ? unit.getStartingPos() : known.start();
        OffBoardDirection edge = (state == State.LEFT) ? unit.getRetreatedDirection() : OffBoardDirection.NONE;
        boolean isPilotKilled = isPilotKilled(unit) || ((known != null) && known.isPilotKilled());
        units.put(unit.getId(), new UnitFacts(unit.getId(), getCampaignId(unit), unit.getOwner().getName(),
              unit.getOwner().getTeam(), unit.getInitialBV(), start, state, edge, unit.isCommander(),
              isPilotKilled, crippledSince, goneSince));
    }

    private static boolean isPilotKilled(Entity unit) {
        return (unit.getCrew() != null) && (unit.getCrew().isDead() || unit.getCrew().isDoomed());
    }

    private void notePilotKilled(EjectedCrew crew) {
        UnitFacts ride = units.get(crew.getOriginalRideId());
        if ((ride != null) && !ride.isPilotKilled()) {
            units.put(ride.gameId(), withKilledPilot(ride));
        }
    }

    private static UnitFacts withKilledPilot(UnitFacts unit) {
        return new UnitFacts(unit.gameId(), unit.campaignId(), unit.owner(), unit.team(), unit.battleValue(),
              unit.start(), unit.state(), unit.edge(), unit.isCommander(), true, unit.crippledSince(),
              unit.goneSince());
    }

    /** MegaMek gives units that do not come from the campaign a name instead of a number. */
    private static int getCampaignId(Entity unit) {
        try {
            return unit.getExternalId();
        } catch (NumberFormatException ex) {
            return -1;
        }
    }

    private Optional<BattleFacts> takeNews() {
        List<UnitFacts> news = new ArrayList<>();
        for (UnitFacts unit : units.values()) {
            if (!unit.equals(reported.get(unit.gameId()))) {
                news.add(unit);
            }
        }
        if (units.isEmpty() || (news.isEmpty() && !isOver)) {
            return Optional.empty();
        }
        BattleFacts facts = new BattleFacts(isNew, round, isOver, isForced, news);
        isNew = false;
        reported.putAll(units);
        return Optional.of(facts);
    }

    /**
     * @return all about the battle that is fought, or the last one; {@code null} if nothing is known. To repeat it
     *       before the result of the battle, in case a message was lost.
     */
    @Nullable
    public synchronized BattleFacts getAll() {
        return units.isEmpty() ? null : new BattleFacts(false, round, isOver, isForced, List.copyOf(units.values()));
    }
}
