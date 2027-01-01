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
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assertions.fail;

import java.io.IOException;
import java.util.Iterator;
import java.util.List;
import java.util.Random;
import java.util.Set;
import java.util.function.IntSupplier;

import mekwars.common.campaign.fronts.FrontState.Outcome;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

/** Tests the course of a campaign on the fronts that come with the server. */
class FrontCampaignTest {
    private static final FrontRules BEST_OF_THREE = new FrontRules(2, 5, true, 4, 3);
    private static final IntSupplier NO_DIE = () -> fail("Nothing to roll");

    private static FrontCampaign open(String front, FrontRules rules) throws IOException {
        return new FrontCampaign(SuppliedFrontsTest.read(front), rules);
    }

    private static FrontCampaign open(String front) throws IOException {
        return open(front, FrontRules.STANDARD);
    }

    private static IntSupplier dice(Integer... results) {
        Iterator<Integer> iterator = List.of(results).iterator();
        return iterator::next;
    }

    private static FrontState win(FrontCampaign campaign, FrontState state) {
        return campaign.finishBattle(state, "Assault", FrontSide.INVADER);
    }

    private static FrontState lose(FrontCampaign campaign, FrontState state) {
        return campaign.finishBattle(state, "Assault", FrontSide.DEFENDER);
    }

    @Test
    void theInvaderWinsWithBothObjectives() throws IOException {
        FrontCampaign wolf = open("ClanWolf");
        FrontState state = wolf.begin();
        assertEquals("NewPannonianPlains", state.region());

        state = win(wolf, state);
        assertFalse(state.isReadyForBattle());
        assertEquals(List.of("GolijaPalisades", "PozoristuMountains"), state.choices());
        FrontState choosing = state;
        assertThrows(IllegalArgumentException.class, () -> wolf.choose(choosing, "NewPannonianPlains"));
        assertThrows(IllegalStateException.class, () -> win(wolf, choosing));

        state = win(wolf, wolf.choose(state, "PozoristuMountains"));
        assertEquals("GolijaPalisades", state.region());
        state = win(wolf, state);

        assertEquals(Outcome.INVADER_WINS, state.outcome());
        assertEquals(Set.of("GolijaPalisades", "PozoristuMountains"), state.objectives());
    }

    @Test
    void theFirstRegionEndsTheCampaign() throws IOException {
        FrontCampaign wolf = open("ClanWolf");
        assertEquals(Outcome.DEFENDER_WINS, lose(wolf, wolf.begin()).outcome());

        FrontState state = win(wolf, wolf.choose(win(wolf, wolf.begin()), "GolijaPalisades"));
        state = lose(wolf, state);
        assertEquals("NewPannonianPlains", state.region());
        assertTrue(state.isReturn());
        assertEquals(Outcome.DRAW, lose(wolf, state).outcome());

        // an objective is kept, so there is nothing to choose
        assertEquals("PozoristuMountains", win(wolf, state).region());
    }

    @Test
    void fiveRegionsWithoutAWinnerAreADraw() throws IOException {
        FrontCampaign viper = open("ClanSteelViper");
        FrontState state = win(viper, viper.begin());
        state = lose(viper, win(viper, state));
        assertEquals("DevilsBath", state.region());
        state = win(viper, state);
        assertEquals(Outcome.RUNNING, state.outcome());

        assertEquals(Outcome.DRAW, win(viper, state).outcome());
    }

    @Test
    void theWayToAnObjectiveCanLeadThroughAnOldOne() throws IOException {
        FrontCampaign viper = open("ClanSteelViper", new FrontRules(1, 20, true, 4, 3));
        FrontState state = win(viper, win(viper, win(viper, viper.begin())));
        assertEquals("KellySprings", state.region());
        state = win(viper, lose(viper, lose(viper, state)));
        assertEquals("KoziceRanchStation", state.region());

        assertEquals(Outcome.INVADER_WINS, win(viper, win(viper, state)).outcome());
    }

    @Test
    void someFrontsNeedAWonRetreatForADraw() throws IOException {
        FrontCampaign cats = open("ClanNovaCat", new FrontRules(1, 20, true, 4, 3));
        FrontState state = win(cats, cats.choose(win(cats, cats.begin()), "SouthwestLosiije"));
        state = lose(cats, state);

        assertEquals(Outcome.DEFENDER_WINS, lose(cats, state).outcome());
        state = lose(cats, cats.finishBattle(state, "Retreat", FrontSide.INVADER));
        assertEquals(Outcome.DRAW, lose(cats, state).outcome());
    }

    @Test
    void momentumMovesWithTheRegions() throws IOException {
        FrontCampaign viper = open("ClanSteelViper", new FrontRules(1, 20, true, 4, 3));
        FrontTrack assault = viper.front().tracks().get("Assault");
        FrontState state = win(viper, win(viper, viper.begin()));
        assertEquals(1, state.momentum());
        assertEquals(FrontSide.INVADER, viper.rollAttacker(state, assault, dice(4)));
        assertEquals(FrontSide.DEFENDER, viper.rollAttacker(state, assault, dice(5)));

        state = lose(viper, state);
        assertEquals(0, state.momentum());
        assertEquals(FrontSide.INVADER, viper.rollAttacker(state, assault, dice(3)));
        assertEquals(FrontSide.DEFENDER, viper.rollAttacker(state, assault, dice(4)));

        // from the last region two steps back
        state = lose(viper, lose(viper, win(viper, win(viper, state))));
        assertEquals("DevilsBath", state.region());
        assertEquals(-1, state.momentum());
        assertEquals(FrontSide.DEFENDER, viper.rollAttacker(state, assault, dice(4)));
        assertEquals(FrontSide.INVADER, viper.rollAttacker(state, assault, dice(5)));
    }

    @Test
    void someTracksHaveAFixedAttacker() throws IOException {
        FrontCampaign falcon = open("ClanJadeFalcon");
        FrontTrack retreat = falcon.rollTrack(falcon.begin(), NO_DIE);

        assertEquals("RetreatOfTheFalcons", retreat.key());
        assertEquals(FrontSide.DEFENDER, falcon.rollAttacker(falcon.begin(), retreat, NO_DIE));
    }

    @Test
    void fixedTracksComeFirstOrLast() throws IOException {
        FrontCampaign falcon = open("ClanJadeFalcon", BEST_OF_THREE);
        FrontState state = win(falcon, falcon.begin());
        assertEquals("Strike", falcon.rollTrack(state, dice(2)).key());
        state = win(falcon, state);
        assertEquals("PreznoRiver", state.region());
        assertEquals("Assault", falcon.rollTrack(state, dice(2)).key());

        state = lose(falcon, win(falcon, state));
        assertEquals("CrossingTheStreams", falcon.rollTrack(state, NO_DIE).key());

        state = falcon.finishBattle(state, "CrossingTheStreams", null);
        assertEquals("PreznoRiver", state.region());
        assertEquals("Assault", falcon.rollTrack(state, dice(2)).key());
    }

    @Test
    void aRegionRemembersWhyTheFrontReturns() throws IOException {
        FrontCampaign cats = open("ClanNovaCat");
        assertEquals("BrokenLanding", cats.rollTrack(cats.begin(), NO_DIE).key());
        FrontState state = lose(cats, cats.choose(win(cats, cats.begin()), "SoutheastLosiije"));
        assertEquals("ParkAndRide", cats.rollTrack(state, NO_DIE).key());

        state = cats.choose(win(cats, state), "SoutheastLosiije");
        assertEquals("Breakthrough", cats.rollTrack(state, dice(2)).key());
    }

    @Test
    void someTracksArePlayedOnlyOnce() throws IOException {
        FrontCampaign viper = open("ClanSteelViper", BEST_OF_THREE);
        FrontState state = win(viper, win(viper, viper.begin()));
        assertEquals("DezgraDemolition", viper.rollTrack(state, dice(1)).key());

        state = viper.finishBattle(state, "DezgraDemolition", FrontSide.INVADER);

        assertEquals("Flank", viper.rollTrack(state, dice(1, 1, 3)).key());
        assertEquals("Breakthrough", viper.rollTrack(state, () -> 1).key());
    }

    @Test
    void whoGivesUpLoses() throws IOException {
        FrontCampaign wolf = open("ClanWolf");
        assertEquals(Outcome.INVADER_WINS, wolf.giveUp(wolf.begin(), FrontSide.INVADER).outcome());
        assertEquals(Outcome.DRAW, wolf.giveUp(wolf.begin(), null).outcome());
        assertEquals(500, wolf.getHighestCost(wolf.choose(win(wolf, wolf.begin()), "GolijaPalisades")) - 100);
        FrontState begin = wolf.begin();
        assertTrue(wolf.getCheapestTrack(begin).cost() <= wolf.getHighestCost(begin));
    }

    /** Plays many campaigns at random: every one must end, and never get stuck. */
    @ParameterizedTest
    @ValueSource(strings = { "ClanSmokeJaguar", "ClanDiamondShark", "ClanGhostBear", "ClanSteelViper", "ClanNovaCat",
                             "ClanJadeFalcon", "ClanWolf" })
    void everyCampaignEnds(String front) throws IOException {
        Random random = new Random(3052);
        for (FrontRules rules : List.of(FrontRules.STANDARD, BEST_OF_THREE)) {
            FrontCampaign campaign = open(front, rules);
            for (int game = 0; game < 500; game++) {
                FrontState state = campaign.begin();
                int battles = 0;
                while (state.outcome() == Outcome.RUNNING) {
                    if (!state.choices().isEmpty()) {
                        state = campaign.choose(state, state.choices().get(random.nextInt(state.choices().size())));
                    }
                    FrontTrack track = campaign.rollTrack(state, () -> random.nextInt(6) + 1);
                    campaign.rollAttacker(state, track, () -> random.nextInt(6) + 1);
                    state = campaign.finishBattle(state, track.key(),
                          random.nextBoolean() ? FrontSide.INVADER : FrontSide.DEFENDER);
                    battles++;
                }
                assertTrue(battles <= (rules.regionLimit() * ((2 * rules.winsPerRegion()) - 1)), "battles " + battles);
            }
        }
    }

    @ParameterizedTest
    @CsvSource({ "0, 5, 4, 3", "1, 0, 4, 3", "1, 5, 7, 3", "1, 5, 4, -1" })
    void impossibleRulesAreRefused(int wins, int limit, int momentum, int balanced) {
        assertThrows(IllegalArgumentException.class, () -> new FrontRules(wins, limit, true, momentum, balanced));
    }
}
