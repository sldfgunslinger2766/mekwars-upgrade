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
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.ArrayList;
import java.util.List;
import java.util.Set;

import megamek.common.Player;
import megamek.common.enums.GamePhase;
import megamek.common.game.Game;
import megamek.common.options.OptionsConstants;
import megamek.common.units.BipedMek;
import megamek.common.units.Entity;
import mekwars.common.campaign.operations.BattleRole;
import mekwars.common.campaign.operations.BotSurrenderRule;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

/** Tests when bots give up, and what the end of a round makes of it. */
class BotSurrenderTest {
    private final List<String> chat = new ArrayList<>();
    private final CampaignGameManager manager = new CampaignGameManager((name, isGameMaster) -> {}) {
        @Override
        public void sendServerChat(int connectionId, String message) {}

        @Override
        public void sendServerChat(String message) {
            chat.add(message);
        }

        @Override
        public void transmitAllPlayerUpdates() {}
    };
    private final Game game = manager.getGame();
    private Player hanse;
    private Player bot;
    private Entity unitOfBot;

    @BeforeEach
    void createBattle() {
        hanse = addPlayer(1, "Hanse", 1, false);
        bot = addPlayer(2, "[Bot] Kurita", 2, true);
        addUnit(hanse);
        unitOfBot = addUnit(bot);
        startBattle();
    }

    private Player addPlayer(int id, String name, int team, boolean isBot) {
        Player player = new Player(id, name);
        player.setTeam(team);
        player.setBot(isBot);
        game.addPlayer(id, player);
        manager.setBattleRole(new BattleRole(name, BattleRole.Role.FIGHTER, "secret"));
        return player;
    }

    private Entity addUnit(Player owner) {
        Entity unit = new BipedMek();
        unit.setOwner(owner);
        unit.setId(game.getNextEntityId());
        game.addEntity(unit);
        unit.setDeployed(true);
        return unit;
    }

    private void startBattle() {
        game.setPhase(GamePhase.END);
        game.setCurrentRound(3);
        game.createVictoryConditions();
    }

    private void withdraw(Entity unit) {
        manager.setWithdrawingUnits(unit.getOwner(), Set.of(unit.getId()));
    }

    @Test
    void healthyBotIgnoresAClaim() {
        manager.forceVictory(hanse, false, false);

        assertTrue(manager.handleDefeat(bot, "/defeat"), "MegaMek does not get the answer of the bot");

        assertFalse(manager.victory());
        assertFalse(bot.admitsDefeat());
        assertTrue(chat.getFirst().contains("can still fight"), chat.toString());
    }

    @Test
    void beatenBotGivesUpOnItsOwn() {
        withdraw(unitOfBot);

        assertTrue(manager.victory());
        assertEquals(1, game.getVictoryTeam());
        assertEquals(List.of("[Bot] Kurita admits defeat."), chat);
        assertTrue(manager.victory(), "MegaMek asks again after the reports");
        assertEquals(1, chat.size());
    }

    @Test
    void oneUnitIsEnoughToGoOn() {
        addUnit(bot);
        withdraw(unitOfBot);

        assertFalse(manager.victory());
        assertFalse(game.isForceVictory());
    }

    @Test
    void minimumOfRoundsIsPlayed() {
        withdraw(unitOfBot);
        manager.setBotSurrenderRule(new BotSurrenderRule(4));

        manager.handleDefeat(bot, "/defeat");
        assertFalse(manager.victory());
        assertTrue(chat.getFirst().contains("round 4"), chat.toString());

        game.setCurrentRound(4);
        assertTrue(manager.victory());
    }

    @ParameterizedTest
    @ValueSource(strings = { OptionsConstants.VICTORY_USE_BV_DESTROYED, OptionsConstants.VICTORY_USE_BV_RATIO,
                             OptionsConstants.VICTORY_USE_KILL_COUNT, OptionsConstants.VICTORY_COMMANDER_KILLED,
                             OptionsConstants.VICTORY_USE_OBJECTIVES })
    void conditionsOfMegaMekDecide(String option) {
        withdraw(unitOfBot);
        game.getOptions().getOption(option).setValue(true);

        manager.handleDefeat(bot, "/defeat");
        manager.victory();

        assertFalse(bot.admitsDefeat());
        assertTrue(chat.getFirst().contains("victory conditions"), chat.toString());
    }

    @Test
    void limitOfRoundsDoesNotKeepABeatenBot() {
        withdraw(unitOfBot);
        game.getOptions().getOption(OptionsConstants.VICTORY_USE_GAME_TURN_LIMIT).setValue(true);

        assertTrue(manager.victory());
        assertEquals(1, game.getVictoryTeam());
    }

    @Test
    void oneDefeatOfThePlayerIsEnough() {
        assertTrue(manager.handleDefeat(hanse, "/defeat"));

        assertTrue(manager.victory());
        assertEquals(2, game.getVictoryTeam());
        assertEquals(List.of("Hanse admits defeat."), chat);
    }

    @Test
    void playerCanGiveUpAfterClaimingTheVictory() {
        manager.forceVictory(hanse, false, false);

        manager.handleDefeat(hanse, "/DEFEAT");

        assertTrue(manager.victory());
        assertEquals(2, game.getVictoryTeam());
    }

    @Test
    void playersStillAgreeAmongThemselves() {
        Player theodore = addPlayer(3, "Theodore", 3, false);
        addUnit(theodore);

        assertFalse(manager.handleDefeat(hanse, "/defeat"));
        withdraw(unitOfBot);
        assertFalse(manager.victory());
        assertFalse(game.isForceVictory(), "two sides are left");
    }

    @Test
    void botOfAPlayerFollowsThePlayer() {
        Player theodore = addPlayer(3, "Theodore", 2, false);
        addUnit(theodore);
        manager.forceVictory(hanse, false, false);

        manager.handleDefeat(bot, "/defeat");
        assertFalse(manager.victory());
        assertEquals(List.of(), chat);

        // MegaMek forgets a claim at the end of the round
        manager.forceVictory(hanse, false, false);
        theodore.setAdmitsDefeat(true);
        assertTrue(manager.victory());
        assertTrue(bot.admitsDefeat());
    }

    @Test
    void otherTextsAndTheLoungeAreLeftToMegaMek() {
        assertFalse(manager.handleDefeat(hanse, "defeat"));
        assertFalse(manager.handleDefeat(hanse, "/victory"));
        game.setPhase(GamePhase.LOUNGE);
        assertFalse(manager.handleDefeat(hanse, "/defeat"));
    }
}
