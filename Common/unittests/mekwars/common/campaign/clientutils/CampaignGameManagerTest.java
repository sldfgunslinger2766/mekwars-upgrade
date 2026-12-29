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

package mekwars.common.campaign.clientutils;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;

import megamek.common.Player;
import megamek.common.game.Game;
import megamek.common.units.BipedMek;
import megamek.common.units.Entity;
import mekwars.common.campaign.operations.BattleRole;
import mekwars.common.campaign.operations.GameMasterPermission;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

/** Tests who can be the game master of a battle. */
class CampaignGameManagerTest {
    private final Player referee = new Player(0, "Referee");
    private final Player attacker = new Player(1, "Attacker");
    private final List<String> reports = new ArrayList<>();
    private CampaignGameManager manager;

    @BeforeEach
    void createGame() {
        manager = createManager();
        Game game = (Game) manager.getGame();
        game.addPlayer(0, referee);
        game.addPlayer(1, attacker);
        addUnit(game, attacker);
    }

    private CampaignGameManager createManager() {
        return new CampaignGameManager((playerName, isGameMaster) -> reports.add(playerName + " " + isGameMaster)) {
            @Override
            public void sendServerChat(int connectionId, String message) {
                reports.add("chat " + connectionId);
            }

            @Override
            public void sendServerChat(String message) {}

            @Override
            public void transmitAllPlayerUpdates() {}
        };
    }

    private static void addUnit(Game game, Player owner) {
        Entity unit = new BipedMek();
        unit.setOwner(owner);
        unit.setId(game.getNoOfEntities());
        game.addEntity(unit);
    }

    private void permit(String playerName, boolean isPermitted) {
        manager.setGameMasterPermission(new GameMasterPermission(playerName, isPermitted));
    }

    @Test
    void nobodyIsPermittedAtFirst() {
        manager.startGameMasterVote(referee);
        assertNull(manager.getGameMaster());
        assertEquals(List.of("chat 0"), reports);
    }

    @Test
    void permittedPlayerGetsTheRoleWithoutVote() {
        permit("REFEREE", true);
        manager.startGameMasterVote(referee);
        assertTrue(referee.isGameMaster());
        assertNull(manager.getGameMasterPoll());
        assertEquals(List.of("Referee true"), reports);
    }

    @Test
    void permissionIsOnlyForOnePlayer() {
        permit("Referee", true);
        manager.startGameMasterVote(attacker);
        assertFalse(attacker.isGameMaster());
    }

    @Test
    void playerWithUnitsIsRefused() {
        permit("Attacker", true);
        manager.startGameMasterVote(attacker);
        manager.setGameMaster(attacker, true);
        assertFalse(attacker.isGameMaster());
        assertEquals(List.of("chat 1", "chat 1"), reports);
    }

    @Test
    void roleEndsWithThePermission() {
        permit("Referee", true);
        manager.startGameMasterVote(referee);
        permit("Attacker", false);
        assertTrue(referee.isGameMaster());
        permit("Referee", false);
        assertFalse(referee.isGameMaster());
        manager.startGameMasterVote(referee);
        assertFalse(referee.isGameMaster());
        assertEquals(List.of("Referee true", "Referee false", "chat 0"), reports);
    }

    @Test
    void playerCanGiveUpTheRole() {
        permit("Referee", true);
        manager.startGameMasterVote(referee);
        manager.setGameMaster(referee, false);
        assertFalse(referee.isGameMaster());
        assertEquals(List.of("Referee true", "Referee false"), reports);
    }

    @Test
    void gameMasterWithNewUnitsLosesTheRole() {
        permit("Referee", true);
        manager.startGameMasterVote(referee);
        manager.revokeInvalidGameMaster();
        assertTrue(referee.isGameMaster());
        addUnit((Game) manager.getGame(), referee);
        manager.revokeInvalidGameMaster();
        assertFalse(referee.isGameMaster());
    }

    @Test
    void gameMasterOfALoadedGameNeedsAPermission() {
        // MegaMek saves the role with the player
        referee.setGameMaster(true);
        permit("Referee", false);
        assertFalse(referee.isGameMaster());
    }

    @ParameterizedTest
    @CsvSource(nullValues = "-", value = {
          "/reset, command.gameMaster", "/KICK 1, command.gameMaster", "/load battle, command.forbidden",
          "/localload battle, command.forbidden", "/save ../../battle, command.fileName",
          "/localsave C:\\battle folder, command.fileName", "/save battle_1.sav, -", "/save, -", "/defeat, -",
          "/victory, -", "Hello /reset, -" })
    void fightersRunHarmlessCommands(String text, String refusal) {
        manager.setBattleRole(new BattleRole("Attacker", BattleRole.Role.FIGHTER, "secret"));

        assertEquals(refusal, manager.findCommandRefusal(attacker, text));
    }

    @ParameterizedTest
    @ValueSource(strings = { "/roll", "/who", "/help", "/reset", "/victory", "/gm", "/unknown", "/" })
    void observersRunNoCommands(String text) {
        manager.setBattleRole(new BattleRole("Referee", BattleRole.Role.OBSERVER, "secret"));

        assertEquals("command.observer", manager.findCommandRefusal(referee, text));
        assertNull(manager.findCommandRefusal(referee, "Good luck"));
    }

    @Test
    void observerWithPermissionBecomesGameMasterAndRunsCommands() {
        manager.setBattleRole(new BattleRole("Referee", BattleRole.Role.OBSERVER, "secret"));
        permit("Referee", true);
        assertNull(manager.findCommandRefusal(referee, "/gm"));
        assertEquals("command.observer", manager.findCommandRefusal(referee, "/roll"));

        manager.startGameMasterVote(referee);

        assertNull(manager.findCommandRefusal(referee, "/kick 1"));
        assertEquals("command.forbidden", manager.findCommandRefusal(referee, "/load battle"));
    }

    @Test
    void onlyAnnouncedPlayersMayJoin() {
        assertFalse(manager.mayJoin("Attacker", "secret"));
        manager.setBattleRole(new BattleRole("attacker", BattleRole.Role.FIGHTER, "secret"));
        assertTrue(manager.mayJoin("Attacker", "secret"));
        assertFalse(manager.mayJoin("Attacker", "guess"));
        assertFalse(manager.mayJoin("Attacker", ""));
        assertFalse(manager.isObserver(attacker));
        manager.setBattleRole(new BattleRole("Attacker", BattleRole.Role.NONE, "secret"));
        assertFalse(manager.mayJoin("Attacker", "secret"));
    }

    @Test
    void botsAreNoObservers() {
        attacker.setBot(true);
        assertFalse(manager.isObserver(attacker));
        assertNull(manager.findCommandRefusal(attacker, "/defeat"));
    }
}
