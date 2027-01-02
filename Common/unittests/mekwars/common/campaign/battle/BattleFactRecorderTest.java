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

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.Vector;

import megamek.common.OffBoardDirection;
import megamek.common.Player;
import megamek.common.enums.GamePhase;
import megamek.common.game.Game;
import megamek.common.interfaces.IEntityRemovalConditions;
import megamek.common.units.Crew;
import megamek.common.units.EjectedCrew;
import megamek.common.units.Entity;
import megamek.common.units.Tank;
import mekwars.common.campaign.battle.UnitFacts.State;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/** Tests what the host of a battle notes about the units, with the phases in the order of MegaMek. */
class BattleFactRecorderTest {
    private final BattleFactRecorder recorder = new BattleFactRecorder();
    private final Game game = mock(Game.class);
    private final List<Entity> inGame = new ArrayList<>();
    private final Vector<Entity> outOfGame = new Vector<>();
    private final Entity first = tank(1, "101");
    private final Entity second = tank(2, "102");

    @BeforeEach
    void beginBattle() {
        doAnswer(call -> List.copyOf(inGame)).when(game).getEntitiesVector();
        when(game.getOutOfGameEntitiesVector()).thenReturn(outOfGame);
        inGame.add(first);
        inGame.add(second);
        assertTrue(change(GamePhase.LOUNGE, GamePhase.EXCHANGE).isEmpty());
    }

    private static Entity tank(int id, String campaignId) {
        Player owner = mock(Player.class);
        when(owner.getName()).thenReturn("Hanse");
        when(owner.getTeam()).thenReturn(1);
        Tank tank = mock(Tank.class);
        when(tank.getId()).thenReturn(id);
        when(tank.getExternalId()).thenAnswer(call -> Integer.parseInt(campaignId));
        when(tank.getOwner()).thenReturn(owner);
        Crew crew = mock(Crew.class);
        when(tank.getCrew()).thenReturn(crew);
        when(tank.isDeployed()).thenReturn(true);
        when(tank.getRetreatedDirection()).thenReturn(OffBoardDirection.NONE);
        when(tank.getInitialBV()).thenReturn(900);
        return tank;
    }

    private Optional<BattleFacts> change(GamePhase oldPhase, GamePhase newPhase) {
        when(game.getPhase()).thenReturn(newPhase);
        return recorder.changePhase(game, oldPhase, newPhase);
    }

    private void remove(Entity unit, int condition) {
        inGame.remove(unit);
        outOfGame.add(unit);
        when(unit.getRemovalCondition()).thenReturn(condition);
        recorder.remove(unit);
    }

    private UnitFacts find(int id) {
        return recorder.getAll().units().stream().filter(unit -> unit.gameId() == id).findFirst().orElseThrow();
    }

    private static BattleMoment moment(int round, GamePhase phase) {
        return new BattleMoment(round, phase);
    }

    @Test
    void theFirstReportHasAllUnits() {
        BattleFacts facts = change(GamePhase.EXCHANGE, GamePhase.INITIATIVE).orElseThrow();

        assertTrue(facts.isNew());
        assertEquals(2, facts.units().size());
        assertEquals(new UnitFacts(1, 101, "Hanse", 1, 900, 0, State.ON_MAP, OffBoardDirection.NONE, false, false, null,
              null), facts.units().getFirst());
    }

    @Test
    void onlyNewsAreReported() {
        change(GamePhase.EXCHANGE, GamePhase.INITIATIVE);
        assertTrue(change(GamePhase.INITIATIVE, GamePhase.MOVEMENT).isEmpty());

        when(second.isCrippled(true)).thenReturn(true);
        when(game.getRoundCount()).thenReturn(3);
        BattleFacts facts = change(GamePhase.FIRING, GamePhase.FIRING_REPORT).orElseThrow();

        assertFalse(facts.isNew());
        assertEquals(List.of(2), facts.units().stream().map(UnitFacts::gameId).toList());
        assertEquals(moment(3, GamePhase.FIRING), facts.units().getFirst().crippledSince());
    }

    @Test
    void aUnitThatWorksAgainIsNotCrippled() {
        when(first.isCrippled(true)).thenReturn(true);
        change(GamePhase.FIRING, GamePhase.FIRING_REPORT);
        when(first.isCrippled(true)).thenReturn(false);
        change(GamePhase.END, GamePhase.END_REPORT);
        assertNull(find(1).crippledSince(), "its only weapon was jammed");

        when(game.getRoundCount()).thenReturn(4);
        when(first.isCrippled(true)).thenReturn(true);
        change(GamePhase.PHYSICAL, GamePhase.PHYSICAL_REPORT);
        assertEquals(moment(4, GamePhase.PHYSICAL), find(1).crippledSince());
    }

    @Test
    void aDestroyedUnitBelongsToThePhaseInWhichItWasHit() {
        when(game.getRoundCount()).thenReturn(2);
        when(first.isDoomed()).thenReturn(true);
        change(GamePhase.FIRING, GamePhase.FIRING_REPORT);
        when(game.getPhase()).thenReturn(GamePhase.PHYSICAL);
        remove(first, IEntityRemovalConditions.REMOVE_SALVAGEABLE);
        change(GamePhase.PHYSICAL, GamePhase.PHYSICAL_REPORT);

        assertEquals(State.DESTROYED, find(1).state());
        assertEquals(moment(2, GamePhase.FIRING), find(1).goneSince());
    }

    @Test
    void aUnitThatLeavesHasItsEdge() {
        change(GamePhase.EXCHANGE, GamePhase.INITIATIVE);
        when(game.getRoundCount()).thenReturn(6);
        when(game.getPhase()).thenReturn(GamePhase.MOVEMENT);
        when(first.getRetreatedDirection()).thenReturn(OffBoardDirection.SOUTH);
        remove(first, IEntityRemovalConditions.REMOVE_IN_RETREAT);
        change(GamePhase.MOVEMENT, GamePhase.MOVEMENT_REPORT);

        assertEquals(State.LEFT, find(1).state());
        assertEquals(OffBoardDirection.SOUTH, find(1).edge());
        assertEquals(moment(6, GamePhase.MOVEMENT), find(1).goneSince());
    }

    @Test
    void capturedAndUndeployedUnitsAreNotOnTheMap() {
        when(second.isDeployed()).thenReturn(false);
        change(GamePhase.EXCHANGE, GamePhase.INITIATIVE);
        remove(first, IEntityRemovalConditions.REMOVE_CAPTURED);

        assertEquals(State.CAPTURED, find(1).state());
        assertEquals(State.OFF_MAP, find(2).state());
    }

    @Test
    void thePilotCanDieAfterLeavingTheUnit() {
        change(GamePhase.EXCHANGE, GamePhase.INITIATIVE);
        remove(first, IEntityRemovalConditions.REMOVE_EJECTED);
        EjectedCrew crew = mock(EjectedCrew.class);
        when(crew.getOriginalRideId()).thenReturn(1);
        inGame.add(crew);
        change(GamePhase.FIRING, GamePhase.FIRING_REPORT);
        assertFalse(find(1).isPilotKilled());

        when(crew.isDoomed()).thenReturn(true);
        BattleFacts facts = change(GamePhase.PHYSICAL, GamePhase.PHYSICAL_REPORT).orElseThrow();

        assertEquals(1, facts.units().size());
        assertTrue(facts.units().getFirst().isPilotKilled());
        assertEquals(2, recorder.getAll().units().size(), "the crew is no unit");
    }

    @Test
    void unitsOfBotsHaveNoNumberInTheCampaign() {
        Entity ofBot = tank(3, "b7c1");
        inGame.add(ofBot);
        change(GamePhase.EXCHANGE, GamePhase.INITIATIVE);

        assertEquals(-1, find(3).campaignId());
        assertEquals(900, find(3).battleValue());
    }

    @Test
    void theEndIsReportedWithoutOtherNews() {
        change(GamePhase.EXCHANGE, GamePhase.INITIATIVE);
        when(game.getRoundCount()).thenReturn(9);
        when(game.isForceVictory()).thenReturn(true);

        BattleFacts facts = change(GamePhase.END_REPORT, GamePhase.VICTORY).orElseThrow();

        assertEquals(new BattleFacts(false, 9, true, true, List.of()), facts);
        change(GamePhase.VICTORY, GamePhase.LOUNGE);
        assertEquals(2, recorder.getAll().units().size(), "the result can be reported later");
    }

    @Test
    void aLoadedBattleIsNotNew() {
        when(second.getRemovalCondition()).thenReturn(IEntityRemovalConditions.REMOVE_DEVASTATED);
        inGame.remove(second);
        outOfGame.add(second);
        BattleFactRecorder ofNewHost = new BattleFactRecorder();

        BattleFacts facts = ofNewHost.changePhase(game, GamePhase.MOVEMENT, GamePhase.FIRING).orElseThrow();

        assertFalse(facts.isNew());
        assertEquals(State.DESTROYED, facts.units().get(1).state());
    }

    @Test
    void nothingIsNotedInTheLounge() {
        change(GamePhase.EXCHANGE, GamePhase.LOUNGE);
        remove(first, IEntityRemovalConditions.REMOVE_UNKNOWN);

        assertNull(recorder.getAll());
    }
}
