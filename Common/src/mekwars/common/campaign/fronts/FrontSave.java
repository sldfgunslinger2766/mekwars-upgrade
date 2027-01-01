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
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.TreeSet;
import java.util.function.IntSupplier;

import jakarta.annotation.Nullable;
import mekwars.common.campaign.fronts.FrontBattle.Stage;
import mekwars.common.campaign.fronts.FrontState.Outcome;
import mekwars.common.chaos.ForceRules;

/**
 * Everything that the server saves of a campaign on a front. The rules are those from its beginning: what the operator
 * changes later counts for the next campaign.
 *
 * @param front    the key of the front
 * @param invader  who fights as the invader
 * @param defender who fights as the defender
 * @param rules    the rules of the front
 * @param size     the name of the size of the forces
 * @param forces   the rules for the size of the forces
 * @param state    how the campaign stands
 * @param battles  the battles that have no result yet, each player at most in one
 * @param lastBattle the number of the latest battle
 * @param choice     how the choice of the next region stands; {@link FrontChoice#NONE} while there is nothing to choose
 */
public record FrontSave(String front, FrontParty invader, FrontParty defender, FrontRules rules, String size,
                        ForceRules forces, FrontState state, List<FrontBattle> battles, int lastBattle,
                        FrontChoice choice) {
    /** Refuses a campaign that nobody could go on with. */
    public FrontSave {
        battles = List.copyOf(battles);
        choice = state.choices().isEmpty() ? FrontChoice.NONE : choice;
        if (!state.choices().containsAll(choice.votes().values())) {
            throw new IllegalArgumentException("Votes for a region that cannot be chosen on the front " + front);
        }
        Set<Integer> fighting = new HashSet<>();
        Set<Integer> numbers = new HashSet<>();
        for (FrontBattle battle : battles) {
            boolean isPossible = fighting.add(battle.invader()) && fighting.add(battle.defender())
                                       && numbers.add(battle.number()) && (battle.number() <= lastBattle);
            if (!isPossible) {
                throw new IllegalArgumentException("Battle " + battle.number() + " of the front " + front
                                                         + " is not possible");
            }
        }
        boolean isRunning = state.outcome() == Outcome.RUNNING;
        boolean hasPlace = state.region().isEmpty() != state.choices().isEmpty();
        boolean isNegative = (state.invaderWins() < 0) || (state.defenderWins() < 0) || (state.battles() < 0)
                                   || (state.regionsDone() < 0);
        boolean isDecided = (state.invaderWins() >= rules.winsPerRegion())
                                  || (state.defenderWins() >= rules.winsPerRegion());
        boolean isMomentumPossible = Math.abs(state.momentum()) <= 1;
        if (invader.isSame(defender) || isNegative || !isMomentumPossible || (isRunning && (!hasPlace || isDecided))) {
            throw new IllegalArgumentException("This state of the front " + front + " is not possible");
        }
    }

    /**
     * @param side a side
     *
     * @return who fights on it
     */
    public FrontParty getParty(FrontSide side) {
        return (side == FrontSide.INVADER) ? invader : defender;
    }

    /**
     * @param next the new state
     *
     * @return the same campaign in the new state
     */
    public FrontSave withState(FrontState next) {
        return new FrontSave(front, invader, defender, rules, size, forces, next, battles, lastBattle, choice);
    }

    /**
     * Gives a party its new name.
     *
     * @param party the party with the new name
     *
     * @return the same campaign with it
     */
    public FrontSave withName(FrontParty party) {
        return new FrontSave(front, invader.isSame(party) ? party : invader, defender.isSame(party) ? party : defender,
              rules, size, forces, state, battles, lastBattle, choice);
    }

    private FrontSave withBattles(FrontState next, List<FrontBattle> nextBattles) {
        return new FrontSave(front, invader, defender, rules, size, forces, next, nextBattles, lastBattle, choice);
    }

    /**
     * Rolls the dice for a battle between two players who are ready.
     *
     * @param course   the rules of this campaign
     * @param invading the permanent number of the player who fights for the invader
     * @param opposing the permanent number of the player who fights for the defender
     * @param die      rolls 1D6
     * @param now      the present time in milliseconds
     *
     * @return the campaign with the new battle, which is the last one in the list
     *
     * @throws IllegalArgumentException if one of them already fights on this front
     * @throws IllegalStateException    if no battle is possible now
     */
    public FrontSave startBattle(FrontCampaign course, int invading, int opposing, IntSupplier die, long now) {
        FrontTrack track = course.rollTrack(state, die);
        FrontSide attacker = course.rollAttacker(state, track, die);
        int number = lastBattle + 1;
        List<FrontBattle> nextBattles = new ArrayList<>(battles);
        nextBattles.add(new FrontBattle(number, invading, opposing, state.region(), state.regionsDone(), track.key(),
              attacker, Stage.FORCES, now));
        return new FrontSave(front, invader, defender, rules, size, forces, state, nextBattles, number, choice);
    }

    /**
     * Notes the vote of a player for the next region.
     *
     * @param player the permanent number of the player
     * @param region the key of the region
     *
     * @return the campaign with this vote
     *
     * @throws IllegalArgumentException if the invader cannot choose this region now
     */
    public FrontSave withVote(int player, String region) {
        if (!state.choices().contains(region)) {
            throw new IllegalArgumentException("Not a possible region: " + region);
        }
        return new FrontSave(front, invader, defender, rules, size, forces, state, battles, lastBattle,
              choice.withVote(player, region));
    }

    /**
     * @param number the number of a battle
     *
     * @return the battle, or nothing if it has a result or was cancelled
     */
    public Optional<FrontBattle> findBattle(int number) {
        return battles.stream().filter(battle -> battle.number() == number).findFirst();
    }

    /**
     * @param player the permanent number of a player
     *
     * @return the battle of the player, or nothing
     */
    public Optional<FrontBattle> findBattleOf(int player) {
        return battles.stream().filter(battle -> battle.hasPlayer(player)).findFirst();
    }

    /**
     * Moves a battle to another stage. Nothing changes if the battle no longer exists.
     *
     * @param number the number of the battle
     * @param stage  the stage
     * @param now    the present time in milliseconds
     *
     * @return the campaign with the battle in this stage
     */
    public FrontSave withStage(int number, Stage stage, long now) {
        return withBattles(state, battles.stream()
                                        .map(battle -> (battle.number() == number) ? battle.withStage(stage, now) : battle)
                                        .toList());
    }

    /**
     * Notes the result of a battle. If it no longer counts for the region, only the battle ends. If it decides the region,
     * all battles end that are not being fought yet, because their track belongs to this region.
     *
     * @param course the rules of this campaign
     * @param number the number of the battle
     * @param winner the winner, or {@code null} if nobody has won
     * @param now    the present time in milliseconds
     *
     * @return the next state of the campaign; the same one if the battle no longer exists
     */
    public FrontSave finishBattle(FrontCampaign course, int number, @Nullable FrontSide winner, long now) {
        Optional<FrontBattle> finished = findBattle(number);
        if (finished.isEmpty()) {
            return this;
        }
        FrontBattle battle = finished.get();
        FrontState next = battle.isCounting(state) ? course.finishBattle(state, battle.track(), winner) : state;
        List<FrontBattle> left = battles.stream().filter(other -> other.number() != number).toList();
        boolean isNewChoice = state.choices().isEmpty() && !next.choices().isEmpty();
        FrontChoice nextChoice = isNewChoice ? new FrontChoice(battle.invader(), now, Map.of()) : choice;
        return new FrontSave(front, invader, defender, rules, size, forces, next, left, lastBattle, nextChoice)
                     .withoutObsolete();
    }

    /**
     * Ends battles that are not being fought yet and no longer count, after the front has moved or the campaign has ended.
     *
     * @return the campaign without them
     */
    public FrontSave withoutObsolete() {
        return withBattles(state, battles.stream()
                                        .filter(battle -> (battle.stage() == Stage.RUNNING) || battle.isCounting(state))
                                        .toList());
    }

    /**
     * Ends a battle without a result, as if it had never been prepared.
     *
     * @param number the number of the battle
     *
     * @return the campaign without it
     */
    public FrontSave cancelBattle(int number) {
        return withBattles(state, battles.stream().filter(battle -> battle.number() != number).toList());
    }

    /**
     * After a restart of the server nobody fights any more, because the server does not save battles that are fought. Both
     * players choose their armies again, for the same track and with the same attacker.
     *
     * @param now the present time in milliseconds
     *
     * @return the campaign as it goes on after the restart
     */
    public FrontSave afterRestart(long now) {
        return withBattles(state, battles.stream().map(battle -> battle.withStage(Stage.FORCES, now)).toList())
                     .withoutObsolete();
    }

    /**
     * Compares the campaign with the description of its front, which the operator may have changed in the meantime.
     *
     * @param description the front
     *
     * @return the keys of regions and tracks that the campaign needs and the front no longer has
     */
    public Set<String> findMissing(Front description) {
        Set<String> regions = new TreeSet<>(state.choices());
        regions.addAll(state.objectives());
        regions.addAll(state.visited());
        if (!state.region().isEmpty()) {
            regions.add(state.region());
        }
        Set<String> tracks = new TreeSet<>(state.played());
        tracks.addAll(state.won());
        battles.forEach(battle -> {
            regions.add(battle.region());
            tracks.add(battle.track());
        });
        regions.removeAll(description.regions().keySet());
        tracks.removeAll(description.tracks().keySet());

        Set<String> missing = new TreeSet<>(regions);
        missing.addAll(tracks);
        // a region that is no objective any more would count for a victory that the front does not know
        state.objectives().stream().filter(description.regions()::containsKey)
              .filter(region -> !description.regions().get(region).isObjective()).forEach(missing::add);
        return missing;
    }
}
