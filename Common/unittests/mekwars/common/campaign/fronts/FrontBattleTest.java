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

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.util.List;
import java.util.Set;

import mekwars.common.campaign.fronts.FrontBattle.Stage;
import mekwars.common.campaign.fronts.FrontParty.Kind;
import mekwars.common.chaos.ForceRules;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/** Tests the battles of a front, of which several can take place at the same time. */
class FrontBattleTest {
    private Front front;
    private FrontCampaign campaign;
    private FrontSave save;

    @BeforeEach
    void begin() throws IOException {
        front = SuppliedFrontsTest.read("ClanWolf");
        campaign = new FrontCampaign(front, FrontRules.STANDARD);
        save = new FrontSave(front.key(), new FrontParty(Kind.FACTION, 1, "Clan Wolf"),
              new FrontParty(Kind.FACTION, 2, "ComStar"), campaign.rules(), "Star",
              new ForceRules(40_000, 1, 12, 500, 165, true), campaign.begin(), List.of(), 0,
              FrontChoice.NONE);
    }

    private void start(int invader, int defender, int die) {
        save = save.startBattle(campaign, invader, defender, () -> die, 100);
    }

    @Test
    void theDiceDecideTrackAndAttackerBeforeTheArmies() {
        start(11, 21, 3);
        start(12, 22, 5);

        FrontBattle first = save.findBattle(1).orElseThrow();
        assertEquals("Recon", first.track());
        assertEquals(FrontSide.INVADER, first.attacker(), "The invader begins with the momentum and attacks up to 4");
        assertEquals(Stage.FORCES, first.stage());
        assertEquals(21, first.getPlayer(FrontSide.DEFENDER));
        assertEquals(FrontSide.DEFENDER, save.findBattle(2).orElseThrow().attacker());
        assertEquals(2, save.findBattleOf(22).orElseThrow().number());
        assertTrue(save.findBattleOf(99).isEmpty());
    }

    @Test
    void nobodyFightsTwiceAtTheSameTime() {
        start(11, 21, 1);

        assertThrows(IllegalArgumentException.class, () -> start(11, 22, 1));
        assertThrows(IllegalArgumentException.class, () -> start(12, 21, 1));
        assertThrows(IllegalArgumentException.class, () -> start(12, 12, 1));
    }

    @Test
    void aDecidedRegionEndsOnlyBattlesThatAreNotFoughtYet() {
        start(11, 21, 1);
        start(12, 22, 1);
        start(13, 23, 1);
        save = save.withStage(1, Stage.RUNNING, 200).withStage(2, Stage.RUNNING, 200);

        save = save.finishBattle(campaign, 1, FrontSide.INVADER, 200);

        assertEquals(List.of(2), save.battles().stream().map(FrontBattle::number).toList());
        FrontState decided = save.state();
        assertEquals(1, decided.regionsDone());

        save = save.withState(campaign.choose(decided, "GolijaPalisades"));
        FrontState before = save.state();
        save = save.finishBattle(campaign, 2, FrontSide.DEFENDER, 200);
        assertEquals(before, save.state(), "The battle was for another region");
        assertEquals(List.of(), save.battles());
    }

    /** The front can come back to a region while a battle from the first visit is still fought. */
    @Test
    void aBattleFromAnEarlierVisitDoesNotCount() {
        start(11, 21, 1);
        FrontState later = new FrontState("NewPannonianPlains", List.of(), true, true, 0, 0, 0, 2, 0, Set.of(),
              Set.of("NewPannonianPlains"), Set.of(), Set.of(), Set.of(), FrontState.Outcome.RUNNING);
        save = save.withStage(1, Stage.RUNNING, 200).withState(later);

        assertEquals(later, save.finishBattle(campaign, 1, FrontSide.INVADER, 200).state());
    }

    @Test
    void aBattleWithoutAWinnerLeavesTheOthers() {
        start(11, 21, 1);
        start(12, 22, 1);

        save = save.finishBattle(campaign, 1, null, 200);

        assertEquals(1, save.battles().size());
        assertEquals(1, save.state().battles());
    }

    @Test
    void aResultCountsOnlyOnce() {
        start(11, 21, 1);
        save = save.finishBattle(campaign, 1, null, 200);

        assertSame(save, save.finishBattle(campaign, 1, FrontSide.DEFENDER, 200));
    }

    @Test
    void aCancelledBattleChangesNothingAndItsNumberIsNotUsedAgain() {
        FrontState before = save.state();
        start(11, 21, 1);
        save = save.cancelBattle(1);
        start(11, 21, 1);

        assertEquals(before, save.state());
        assertEquals(2, save.battles().getFirst().number());
    }

    @Test
    void afterARestartThePlayersChooseTheirArmiesAgain() {
        start(11, 21, 5);
        FrontBattle before = save.battles().getFirst();

        save = save.withStage(1, Stage.RUNNING, 200).afterRestart(300);

        assertEquals(before.withStage(Stage.FORCES, 300), save.battles().getFirst());
    }

    @Test
    void theEndOfTheCampaignEndsBattlesThatAreNotFoughtYet() {
        start(11, 21, 1);

        save = save.withState(campaign.giveUp(save.state(), null)).withoutObsolete();

        assertEquals(List.of(), save.battles());
        assertThrows(IllegalStateException.class, () -> start(11, 21, 1));
    }

    @Test
    void aTrackThatTheFrontNoLongerHasIsMissing() {
        save = new FrontSave(save.front(), save.invader(), save.defender(), save.rules(), save.size(), save.forces(),
              save.state(), List.of(new FrontBattle(1, 11, 21, "NewPannonianPlains", 0, "Gone", FrontSide.INVADER,
              Stage.FORCES, 0)), 1, FrontChoice.NONE);

        assertEquals(Set.of("Gone"), save.findMissing(front));
    }
}
