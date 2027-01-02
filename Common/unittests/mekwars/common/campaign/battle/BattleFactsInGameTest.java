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
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.when;

import megamek.common.Hex;
import megamek.common.OffBoardDirection;
import megamek.common.Player;
import megamek.common.board.Board;
import megamek.common.board.Coords;
import megamek.common.enums.GamePhase;
import megamek.common.equipment.EquipmentType;
import megamek.common.equipment.IArmorState;
import megamek.common.event.GameListenerAdapter;
import megamek.common.event.GamePhaseChangeEvent;
import megamek.common.event.entity.GameEntityRemoveEvent;
import megamek.common.game.Game;
import megamek.common.moves.MovePath;
import megamek.common.net.packets.Packet;
import megamek.common.units.BipedMek;
import megamek.common.units.Entity;
import megamek.common.units.Mek;
import megamek.server.Server;
import mekwars.common.campaign.battle.UnitFacts.State;
import mekwars.common.campaign.clientutils.CampaignGameManager;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.MockedStatic;

/** Tests the facts about the units with a real game of MegaMek, which decides when units are removed. */
class BattleFactsInGameTest {
    private static final int ROUND = 3;

    private final BattleFactRecorder recorder = new BattleFactRecorder();
    private final CampaignGameManager manager = new CampaignGameManager((playerName, isGameMaster) -> {}) {
        @Override
        public void send(Packet packet) {
            // nobody is connected
        }

        @Override
        public void send(int connectionId, Packet packet) {}

        @Override
        public void sendServerChat(String message) {}
    };
    private final Game game = (Game) manager.getGame();
    /** What the campaign server knows */
    private BattleFacts known;
    /** MegaMek asks its server for a mail service */
    private MockedStatic<Server> servers;
    private Entity first;
    private Entity second;

    @BeforeAll
    static void loadEquipment() {
        EquipmentType.initializeTypes();
    }

    @BeforeEach
    void beginBattle() {
        Server server = mock(Server.class);
        when(server.getGame()).thenReturn(game);
        servers = mockStatic(Server.class);
        servers.when(Server::getServerInstance).thenReturn(server);
        Hex[] hexes = new Hex[16 * 17];
        for (int i = 0; i < hexes.length; i++) {
            hexes[i] = new Hex();
        }
        game.setBoard(new Board(16, 17, hexes));
        first = addMek(0, "Hanse", new Coords(0, 8));
        second = addMek(1, "Theodore", new Coords(8, 16));
        game.addGameListener(new GameListenerAdapter() {
            @Override
            public void gamePhaseChange(GamePhaseChangeEvent event) {
                recorder.changePhase(game, event.getOldPhase(), event.getNewPhase())
                      .map(facts -> BattleFacts.parse(facts.toString()))
                      .ifPresent(facts -> known = (known == null) ? facts : known.add(facts));
            }

            @Override
            public void gameEntityRemove(GameEntityRemoveEvent event) {
                recorder.remove(event.getEntity());
            }
        });
        first.getOwner().setStartingPos(Board.START_E);
        second.getOwner().setStartingPos(Board.START_S);
        game.createVictoryConditions();
        game.setPhase(GamePhase.EXCHANGE);
        game.setPhase(GamePhase.INITIATIVE);
        game.setCurrentRound(ROUND);
    }

    @AfterEach
    void closeServer() {
        servers.close();
    }

    private Entity addMek(int id, String owner, Coords position) {
        Player player = new Player(id, owner);
        player.setTeam(id + 1);
        game.addPlayer(id, player);
        Mek mek = new BipedMek();
        mek.setChassis("Test");
        mek.setModel(owner);
        mek.setWeight(50);
        mek.autoSetInternal();
        for (int location = 0; location < mek.locations(); location++) {
            mek.initializeArmor(8, location);
        }
        mek.setId(id);
        mek.setExternalIdAsString(String.valueOf(100 + id));
        mek.setOwner(player);
        game.addEntity(mek);
        mek.setDeployed(true);
        mek.setPosition(position);
        return mek;
    }

    private UnitFacts find(Entity unit) {
        return known.units().stream().filter(facts -> facts.gameId() == unit.getId()).findFirst().orElseThrow();
    }

    @Test
    void healthyUnitsAreOnTheMap() {
        assertEquals(State.ON_MAP, find(first).state());
        assertEquals(100, find(first).campaignId());
        assertEquals("Theodore", find(second).owner());
        assertNull(find(first).crippledSince());
        assertTrue(known.isNew());
    }

    @Test
    void aUnitDestroyedByFireBelongsToTheFiringPhase() {
        game.setPhase(GamePhase.FIRING);
        manager.destroyEntity(first, "test");
        manager.changePhase(GamePhase.FIRING_REPORT);
        manager.changePhase(GamePhase.PHYSICAL);

        assertNull(game.getEntity(first.getId()), "MegaMek removes it only now");
        assertEquals(State.DESTROYED, find(first).state());
        assertEquals(new BattleMoment(ROUND, GamePhase.FIRING), find(first).goneSince());
        assertEquals(State.ON_MAP, find(second).state());
    }

    @Test
    void aUnitThatLosesASideTorsoIsCrippled() {
        game.setPhase(GamePhase.PHYSICAL);
        second.setArmor(IArmorState.ARMOR_DESTROYED, Mek.LOC_LEFT_TORSO);
        second.setInternal(IArmorState.ARMOR_DESTROYED, Mek.LOC_LEFT_TORSO);
        manager.changePhase(GamePhase.PHYSICAL_REPORT);

        assertEquals(new BattleMoment(ROUND, GamePhase.PHYSICAL), find(second).crippledSince());
        assertEquals(State.ON_MAP, find(second).state());
        assertNull(find(first).crippledSince());
    }

    @Test
    void aUnitThatFleesHasItsEdge() {
        game.setPhase(GamePhase.MOVEMENT);
        manager.processLeaveMap(new MovePath(game, first));
        manager.processLeaveMap(new MovePath(game, second));
        manager.changePhase(GamePhase.MOVEMENT_REPORT);

        assertEquals(State.LEFT, find(first).state());
        assertEquals(OffBoardDirection.WEST, find(first).edge());
        assertEquals(OffBoardDirection.SOUTH, find(second).edge());
        assertEquals(Board.START_E, find(first).start(), "MegaMek forgets it, but it shows that this is the wrong edge");
        assertEquals(Board.START_S, find(second).start());
        assertEquals(new BattleMoment(ROUND, GamePhase.MOVEMENT), find(first).goneSince());
        assertFalse(find(first).isPilotKilled());
    }
}
