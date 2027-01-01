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
package mekwars.server.campaign.fronts;

import java.util.function.IntSupplier;
import java.util.function.UnaryOperator;

import jakarta.annotation.Nullable;
import mekwars.common.campaign.fronts.Front;
import mekwars.common.campaign.fronts.FrontBattle;
import mekwars.common.campaign.fronts.FrontBattle.Stage;
import mekwars.common.campaign.fronts.FrontCampaign;
import mekwars.common.campaign.fronts.FrontChoice;
import mekwars.common.campaign.fronts.FrontParty;
import mekwars.common.campaign.fronts.FrontSave;
import mekwars.common.campaign.fronts.FrontSaveXml;
import mekwars.common.campaign.fronts.FrontSide;
import mekwars.common.campaign.fronts.FrontState;
import mekwars.common.campaign.fronts.FrontState.Outcome;
import mekwars.server.campaign.saves.SaveGroup;

/**
 * A campaign on a front, as the server plays it. Each change is saved, together with everything else that the same
 * {@link SaveGroup} changes. Several threads can use it.
 */
public final class SFront {
    private final Front front;
    private final FrontCampaign campaign;
    private FrontSave save;

    /**
     * @param front the description of the front
     * @param save  the campaign, which fits to the front
     */
    SFront(Front front, FrontSave save) {
        this.front = front;
        this.save = save;
        this.campaign = new FrontCampaign(front, save.rules());
    }

    /** @return the description of the front */
    public Front getFront() {
        return front;
    }

    /** @return the course of the campaign, with the rules from its beginning */
    public FrontCampaign getCampaign() {
        return campaign;
    }

    /** @return the sides, the rules and the state at this moment */
    public synchronized FrontSave getSave() {
        return save;
    }

    /** @return {@code true} if the campaign has not ended */
    public boolean isRunning() {
        return getSave().state().outcome() == Outcome.RUNNING;
    }

    /** @return the content of its file. Call it while this object is locked */
    public String toText() {
        return FrontSaveXml.write(getSave());
    }

    /**
     * Moves the front into the region that the invader has chosen.
     *
     * @param region the key of the region
     *
     * @throws IllegalArgumentException if the invader cannot choose this region now
     */
    public void choose(String region) {
        changeState(state -> campaign.choose(state, region));
    }

    /**
     * Notes the vote of a player for the next region.
     *
     * @param player the permanent number of the player
     * @param region the key of the region
     *
     * @throws IllegalArgumentException if the invader cannot choose this region now
     */
    void vote(int player, String region) {
        change(current -> current.withVote(player, region));
    }

    /** Changes when the present choice began, in milliseconds since 1970. */
    void setChoiceSince(long time) {
        change(current -> new FrontSave(current.front(), current.invader(), current.defender(), current.rules(),
              current.size(), current.forces(), current.state(), current.battles(), current.lastBattle(),
              new FrontChoice(current.choice().winner(), time, current.choice().votes())));
    }

    /**
     * Rolls the track and the attacker for two players who are ready.
     *
     * @param invader  the permanent number of the player who fights for the invader
     * @param defender the permanent number of the player who fights for the defender
     * @param die      rolls 1D6
     *
     * @return the battle
     *
     * @throws IllegalArgumentException if one of them already fights on this front
     * @throws IllegalStateException    if no battle is possible now
     */
    public FrontBattle startBattle(int invader, int defender, IntSupplier die) {
        return change(current -> current.startBattle(campaign, invader, defender, die, System.currentTimeMillis()))
                     .battles().getLast();
    }

    /**
     * Notes that a battle has come to another stage.
     *
     * @param number the number of the battle
     * @param stage  the stage
     */
    public void setStage(int number, Stage stage) {
        setStageAt(number, stage, System.currentTimeMillis());
    }

    /** The same with a time, in milliseconds since 1970. */
    void setStageAt(int number, Stage stage, long time) {
        change(current -> current.withStage(number, stage, time));
    }

    /**
     * Ends a battle without a result.
     *
     * @param number the number of the battle
     */
    public void cancelBattle(int number) {
        change(current -> current.cancelBattle(number));
    }

    /**
     * Notes the result of a battle, which can move the front and end other battles.
     *
     * @param number the number of the battle
     * @param winner the winner, or {@code null} if nobody has won
     */
    public void finishBattle(int number, @Nullable FrontSide winner) {
        change(current -> current.finishBattle(campaign, number, winner, System.currentTimeMillis()));
    }

    /**
     * Ends the campaign early. One that has ended stays as it is.
     *
     * @param winner the winner, or {@code null} for a draw
     */
    public void end(@Nullable FrontSide winner) {
        changeState(state -> campaign.giveUp(state, winner));
    }

    /**
     * Gives a side its new name.
     *
     * @param party the side with its new name; nothing happens if it does not fight here
     */
    void rename(FrontParty party) {
        FrontSave before = getSave();
        if (before.invader().isSame(party) || before.defender().isSame(party)) {
            change(current -> current.withName(party));
        }
    }

    /**
     * Ends battles that do not count any more and are not being fought.
     *
     * @return the campaign without them
     */
    FrontSave dropObsolete() {
        return change(FrontSave::withoutObsolete);
    }

    private void changeState(UnaryOperator<FrontState> action) {
        change(current -> current.withState(action.apply(current.state())).withoutObsolete());
    }

    private FrontSave change(UnaryOperator<FrontSave> action) {
        try (SaveGroup group = SaveGroup.begin()) {
            // not locked while files are written, because other threads hold locks there and wait for this one
            FrontSave next;
            synchronized (this) {
                next = action.apply(save);
                save = next;
            }
            SaveGroup.addFront(this);
            return next;
        }
    }
}
