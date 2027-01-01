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

package mekwars.common.campaign.fronts;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;
import java.util.function.IntSupplier;
import java.util.stream.Stream;

import jakarta.annotation.Nullable;
import mekwars.common.campaign.fronts.FrontState.Outcome;

/**
 * The course of a campaign on a front: which track is played, who attacks, and what the result changes. It only calculates;
 * it knows no players, files or battles.
 *
 * @param front the front
 * @param rules the rules of the operator
 */
public record FrontCampaign(Front front, FrontRules rules) {
    /** So often an unusable result is rolled again, before the first usable track is taken. */
    private static final int REROLLS = 100;

    /** @return the state at the beginning, in which the invader may have to choose a region */
    public FrontState begin() {
        FrontState empty = new FrontState("", front.starts(), false, false, 0, 0, 0, 0, 1, Set.of(), Set.of(), Set.of(),
              Set.of(), Set.of(), Outcome.RUNNING);
        return (front.starts().size() == 1) ? enter(empty, front.starts().getFirst(), false) : empty;
    }

    /**
     * Moves the front into the region that the invader has chosen.
     *
     * @param state  the present state
     * @param region the key of the region
     *
     * @return the next state
     *
     * @throws IllegalArgumentException if the invader cannot choose this region now
     */
    public FrontState choose(FrontState state, String region) {
        if ((state.outcome() != Outcome.RUNNING) || !state.choices().contains(region)) {
            throw new IllegalArgumentException("Not a possible region: " + region);
        }
        return enter(state, region, false);
    }

    private static FrontState enter(FrontState state, String region, boolean isAfterLoss) {
        return new FrontState(region, List.of(), isAfterLoss, state.visited().contains(region), 0, 0, 0,
              state.regionsDone(), state.momentum(), state.objectives(), with(state.visited(), region), state.played(),
              state.playedHere(), state.won(), state.outcome());
    }

    /**
     * Finds the track of the next battle.
     *
     * @param state the present state, which needs a region
     * @param die   rolls 1D6
     *
     * @return the track
     */
    public FrontTrack rollTrack(FrontState state, IntSupplier die) {
        FrontRegion region = getRegion(state);
        boolean isFirst = state.battles() == 0;
        boolean isLast = (state.invaderWins() == (rules.winsPerRegion() - 1))
                               && (state.defenderWins() == (rules.winsPerRegion() - 1));
        for (FixedTrack fixed : region.fixedTracks()) {
            if ((fixed.isLast() ? isLast : isFirst) && isFulfilled(fixed, state)) {
                return front.tracks().get(fixed.track());
            }
        }
        List<FrontTrack> table = region.tracks().stream().map(front.tracks()::get).toList();
        for (int roll = 0; roll < REROLLS; roll++) {
            FrontTrack track = table.get(die.getAsInt() - 1);
            if (isPossible(track, region, state)) {
                return track;
            }
        }
        return table.stream().filter(track -> isPossible(track, region, state)).findFirst().orElse(table.getFirst());
    }

    private static boolean isPossible(FrontTrack track, FrontRegion region, FrontState state) {
        return !track.isOnlyOnce() || !state.playedHere().contains(getPlayedKey(region, track));
    }

    private static String getPlayedKey(FrontRegion region, FrontTrack track) {
        return region.key() + "/" + track.key();
    }

    private static boolean isFulfilled(FixedTrack fixed, FrontState state) {
        boolean hasObjective = !state.objectives().isEmpty();
        return switch (fixed.condition()) {
            case FIRST_VISIT -> !state.isReturn();
            case AFTER_LOSS -> state.isAfterLoss();
            case WITH_OBJECTIVE -> hasObjective;
            case RETURN_WITH_OBJECTIVE -> state.isReturn() && hasObjective;
            case NOT_PLAYED -> !state.played().contains(fixed.track());
        };
    }

    /**
     * Finds out who attacks. Call it after the track is known, because some tracks have a fixed attacker.
     *
     * @param state the present state
     * @param track the track
     * @param die   rolls 1D6; not used for a fixed attacker
     *
     * @return the attacker
     */
    public FrontSide rollAttacker(FrontState state, FrontTrack track, IntSupplier die) {
        if (track.fixedAttacker() != null) {
            return track.fixedAttacker();
        }
        int roll = die.getAsInt();
        if (!rules.hasMomentum() || (state.momentum() == 0)) {
            return (roll <= rules.balancedChance()) ? FrontSide.INVADER : FrontSide.DEFENDER;
        }
        FrontSide holder = (state.momentum() > 0) ? FrontSide.INVADER : FrontSide.DEFENDER;
        return (roll <= rules.momentumChance()) ? holder : holder.getOpponent();
    }

    /**
     * Notes the result of a battle, and moves the front if the region is decided.
     *
     * @param state  the present state, which needs a region
     * @param track  the key of the track that was played
     * @param winner the winner, or {@code null} if nobody has won; then the region needs one more battle
     *
     * @return the next state
     */
    public FrontState finishBattle(FrontState state, String track, @Nullable FrontSide winner) {
        FrontRegion region = getRegion(state);
        FrontTrack playedTrack = front.tracks().get(track);
        if (playedTrack == null) {
            throw new IllegalArgumentException("Unknown track: " + track);
        }
        int invaderWins = state.invaderWins() + ((winner == FrontSide.INVADER) ? 1 : 0);
        int defenderWins = state.defenderWins() + ((winner == FrontSide.DEFENDER) ? 1 : 0);
        Set<String> playedHere = playedTrack.isOnlyOnce() ?
                                       with(state.playedHere(), getPlayedKey(region, playedTrack)) : state.playedHere();
        Set<String> won = (winner == FrontSide.INVADER) ? with(state.won(), track) : state.won();
        FrontState next = new FrontState(state.region(), List.of(), state.isAfterLoss(), state.isReturn(), invaderWins,
              defenderWins, state.battles() + 1, state.regionsDone(), state.momentum(), state.objectives(),
              state.visited(), with(state.played(), track), playedHere, won, Outcome.RUNNING);
        if (invaderWins >= rules.winsPerRegion()) {
            return winRegion(next, region);
        }
        return (defenderWins >= rules.winsPerRegion()) ? loseRegion(next, region) : next;
    }

    private FrontState winRegion(FrontState state, FrontRegion region) {
        Set<String> objectives = region.isObjective() ? with(state.objectives(), region.key()) : state.objectives();
        FrontState next = decide(state, FrontSide.INVADER, objectives);
        if (objectives.size() == front.countObjectives()) {
            return end(next, Outcome.INVADER_WINS);
        }
        if (region.afterWin().isEmpty() || isLimitReached(next)) {
            return end(next, Outcome.DRAW);
        }
        // an objective that the invader already has is only worth a battle if the way to the next one leads through it
        List<String> choices = new ArrayList<>(region.afterWin());
        choices.removeAll(objectives);
        if (choices.isEmpty()) {
            choices.addAll(region.afterWin());
        }
        if (choices.size() == 1) {
            return enter(next, choices.getFirst(), false);
        }
        return new FrontState("", choices, false, false, 0, 0, 0, next.regionsDone(), next.momentum(), next.objectives(),
              next.visited(), next.played(), next.playedHere(), next.won(), next.outcome());
    }

    private FrontState loseRegion(FrontState state, FrontRegion region) {
        FrontState next = decide(state, FrontSide.DEFENDER, state.objectives());
        if (region.afterLoss().isEmpty()) {
            boolean isDrawPossible = front.drawTrack().isEmpty() || next.won().contains(front.drawTrack());
            return end(next,
                  (!next.objectives().isEmpty() && isDrawPossible) ? Outcome.DRAW : Outcome.DEFENDER_WINS);
        }
        return isLimitReached(next) ? end(next, Outcome.DRAW) : enter(next, region.afterLoss(), true);
    }

    private boolean isLimitReached(FrontState state) {
        return state.regionsDone() >= rules.regionLimit();
    }

    private static FrontState decide(FrontState state, FrontSide winner, Set<String> objectives) {
        int momentum = Math.clamp(state.momentum() + ((winner == FrontSide.INVADER) ? 1 : -1), -1, 1);
        return new FrontState(state.region(), List.of(), state.isAfterLoss(), state.isReturn(), state.invaderWins(),
              state.defenderWins(), state.battles(), state.regionsDone() + 1, momentum, objectives, state.visited(),
              state.played(), state.playedHere(), state.won(), state.outcome());
    }

    private static FrontState end(FrontState state, Outcome outcome) {
        return new FrontState(state.region(), List.of(), state.isAfterLoss(), state.isReturn(), state.invaderWins(),
              state.defenderWins(), state.battles(), state.regionsDone(), state.momentum(), state.objectives(),
              state.visited(), state.played(), state.playedHere(), state.won(), outcome);
    }

    /**
     * Ends the campaign because a side cannot go on, for example without warchest points.
     *
     * @param state  the present state
     * @param winner the side that is left, or {@code null} if both give up
     *
     * @return the last state
     */
    public FrontState giveUp(FrontState state, @Nullable FrontSide winner) {
        if (state.outcome() != Outcome.RUNNING) {
            return state;
        }
        if (winner == null) {
            return end(state, Outcome.DRAW);
        }
        return end(state, (winner == FrontSide.INVADER) ? Outcome.INVADER_WINS : Outcome.DEFENDER_WINS);
    }

    /** @return the highest cost of a track in the present region, which players should know before they are ready */
    public int getHighestCost(FrontState state) {
        return getTracks(state).stream().mapToInt(FrontTrack::cost).max().orElse(0);
    }

    /** @return the track with the lowest cost in the present region: who cannot pay it cannot fight there */
    public FrontTrack getCheapestTrack(FrontState state) {
        return getTracks(state).stream().min(Comparator.comparingInt(FrontTrack::cost)).orElseThrow();
    }

    private List<FrontTrack> getTracks(FrontState state) {
        FrontRegion region = getRegion(state);
        return Stream.concat(region.tracks().stream(), region.fixedTracks().stream().map(FixedTrack::track))
                     .map(front.tracks()::get).toList();
    }

    private FrontRegion getRegion(FrontState state) {
        if (!state.isReadyForBattle()) {
            throw new IllegalStateException("No battle is possible now");
        }
        return front.regions().get(state.region());
    }

    private static Set<String> with(Set<String> set, String key) {
        Set<String> result = new TreeSet<>(set);
        result.add(key);
        return result;
    }
}
