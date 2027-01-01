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

package mekwars.server.campaign.bot;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyBoolean;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.Map;
import java.util.Properties;
import java.util.ResourceBundle;
import java.util.TreeMap;

import mekwars.common.campaign.operations.DefaultOperation;
import mekwars.common.campaign.operations.Operation;
import mekwars.server.campaign.SHouse;
import mekwars.server.campaign.SPlanet;
import mekwars.server.campaign.SPlayer;
import mekwars.server.campaign.TestCampaign;
import mekwars.server.campaign.operations.OpsChickenThread;
import mekwars.server.campaign.operations.ShortOperation;
import mekwars.server.campaign.operations.newopmanager.I_OperationManager;
import mekwars.server.util.HomeNetwork;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.MockedStatic;

/** Tests when bots announce that they defend. The battles themselves are not started. */
class BotPlayerManagerTest {
    private final SHouse davion = mock(SHouse.class);
    private final SHouse kurita = mock(SHouse.class);
    private final SPlanet planet = mock(SPlanet.class);
    private final Operation raid = new Operation("Raid", new DefaultOperation(), new Properties());
    private TestCampaign campaign;
    private MockedStatic<BotPlayers> players;
    private BotPlayerManager manager;
    private SPlayer hanse;
    private ShortOperation battle;

    @BeforeEach
    void createManager() {
        campaign = new TestCampaign().set("BotDefenseEnabled", true).set("BotDefendsAfterTimeout", false)
                         .set("BotDefendsWithoutOpponents", false).set("BotAttackerMayChoose", false)
                         .set("BotOnlyOperations", "").set("BotDefenseDelay", 90);
        when(campaign.server().getConfigParam("SERVER_PORT")).thenReturn("2350");
        when(campaign.server().getConfigParam("DATA_PORT")).thenReturn("4867");
        when(campaign.operations().getOperation("Raid")).thenReturn(raid);
        when(kurita.getName()).thenReturn("Kurita");
        players = mockStatic(BotPlayers.class);
        players.when(() -> BotPlayers.isSuitable(raid)).thenReturn(true);
        players.when(() -> BotPlayers.findDefender(planet, davion)).thenReturn(kurita);
        hanse = campaign.mockPlayer("Hanse", davion);
        battle = battle(7);
        manager = new BotPlayerManager(campaign.main());
    }

    @AfterEach
    void restoreCampaign() {
        players.close();
        campaign.close();
    }

    @Test
    void operatorDecidesWhetherBotsReplaceOpponents() {
        assertFalse(manager.isReplacingOpponents(raid, planet, hanse));
        campaign.set("BotDefendsWithoutOpponents", true);
        assertTrue(manager.isReplacingOpponents(raid, planet, hanse));
        assertFalse(manager.isBotOnly(raid, planet, hanse));
        campaign.set("BotOnlyOperations", "Assault$Raid").set("BotDefendsWithoutOpponents", false);
        assertTrue(manager.isBotOnly(raid, planet, hanse));
        assertTrue(manager.isReplacingOpponents(raid, planet, hanse));
        campaign.set("BotDefenseEnabled", false);
        assertFalse(manager.isBotOnly(raid, planet, hanse));
        assertFalse(manager.isReplacingOpponents(raid, planet, hanse));
    }

    @Test
    void attackerIsToldWhatHappens() {
        manager.onAttack(battle);
        assertEquals("Hanse: " + BotMessages.get("immediate", "7", "Kurita"), campaign.messages().getFirst());

        campaign.messages().clear();
        campaign.set("BotDefendsAfterTimeout", true).set("BotAttackerMayChoose", true);
        ShortOperation open = battle(8);
        open.getChickenThreads().put("theodore", mock(OpsChickenThread.class));
        manager.onAttack(open);
        assertEquals("Hanse: " + BotMessages.get("timer", "8", "90", "Kurita"), campaign.messages().getFirst());
        assertEquals("Hanse: " + BotMessages.get("choice", "8", "Kurita"), campaign.messages().getLast());
    }

    @Test
    void attackFromTheReserveIsNoTaskForABot() {
        when(battle.isFromReserve()).thenReturn(true);

        manager.onAttack(battle);

        assertTrue(campaign.messages().isEmpty());
        assertFalse(manager.takeOver(battle));
    }

    @Test
    void takesOverWhenAllDefendersAreGone() {
        assertFalse(manager.takeOver(battle));
        campaign.set("BotDefendsAfterTimeout", true);
        assertTrue(manager.takeOver(battle));
        when(battle.getStatus()).thenReturn(ShortOperation.STATUS_IN_PROGRESS);
        assertFalse(manager.takeOver(battle));
    }

    @Test
    void onlyTheAttackerMayChoose() {
        when(campaign.operations().getRunningOps()).thenReturn(new TreeMap<>(Map.of(7, battle)));
        campaign.mockPlayer("Theodore", kurita);

        manager.choose(7, "Theodore");
        manager.choose(99, "Hanse");
        manager.choose(7, "Hanse");
        assertEquals("Theodore: " + BotMessages.get("notYourAttack"), campaign.messages().getFirst());
        assertEquals("Hanse: " + BotMessages.get("notYourAttack"), campaign.messages().get(1));
        assertEquals("Hanse: " + BotMessages.get("choiceDisabled"), campaign.messages().getLast());

        campaign.set("BotAttackerMayChoose", true);
        manager.choose(7, "hanse");
        assertEquals(3, campaign.messages().size(), "the request is accepted");
    }

    @Test
    void reportsAboutBotBattlesNeedTheRightHost() {
        assertTrue(manager.isReportAccepted(battle, "Anybody"));
        when(battle.isBotBattle()).thenReturn(true);
        assertFalse(manager.isReportAccepted(battle, "Anybody"));
        when(battle.isBotBattle()).thenReturn(false);
        assertFalse(manager.isReportAccepted(battle, "[Dedicated] Bot-1"), "the player has left its battle");
    }

    @Test
    void leftBattleIsCancelled() {
        when(battle.isBotBattle()).thenReturn(true);
        when(battle.getStatus()).thenReturn(ShortOperation.STATUS_IN_PROGRESS);
        when(campaign.operations().getShortOpForPlayer(hanse)).thenReturn(battle);
        when(campaign.operations().getOperation("Raid")).thenReturn(
              new Operation("Raid", new DefaultOperation(), settings("LeaveBotBattleAllowed", "true")));
        when(hanse.getDutyStatus()).thenReturn(SPlayer.STATUS_ACTIVE);

        assertTrue(manager.leaveBattle(hanse));

        verify(campaign.operations()).terminateOperation(battle, I_OperationManager.TERM_LEFT_BOT, null);
    }

    private static Properties settings(String key, String value) {
        Properties settings = new Properties();
        settings.setProperty(key, value);
        return settings;
    }

    @Test
    void hostHasTimeToReadItsUnitsAfterTheSignOn() {
        assertFalse(BotPlayerManager.isLate(301_000, 1_000, 0, 300));
        assertTrue(BotPlayerManager.isLate(301_001, 1_000, 0, 300));
        assertFalse(BotPlayerManager.isLate(500_000, 1_000, 200_000, 300));
        assertTrue(BotPlayerManager.isLate(500_001, 1_000, 200_000, 300));
    }

    @Test
    void battleWithAFailedReportIsEndedAfterAWhile() {
        when(battle.getStatus()).thenReturn(ShortOperation.STATUS_REPORTING);

        assertTrue(manager.waitForReport(battle, 1_000, 16_000));
        verify(campaign.operations(), never()).terminateOperation(any(), anyInt(), any(), anyBoolean());

        assertTrue(manager.waitForReport(battle, 1_000, 16_001));
        verify(campaign.operations()).terminateOperation(battle, I_OperationManager.TERM_REPORT_ING_ERROR, null, true);
    }

    @Test
    void battleWithoutAReportIsNotEndedByWaiting() {
        when(battle.getStatus()).thenReturn(ShortOperation.STATUS_IN_PROGRESS);

        assertFalse(manager.waitForReport(battle, 1_000, 60_000));
        verify(campaign.operations(), never()).terminateOperation(any(), anyInt(), any(), anyBoolean());
    }

    @Test
    void addressOfTheHostsCanBeSet() {
        campaign.set("BotHostAddress", "127.0.0.1");
        assertEquals("127.0.0.1", manager.getHostAddress());
        campaign.set("BotHostAddress", "");
        assertFalse(manager.getHostAddress().isEmpty());

        // computers with several networks often have another address for their own name
        HomeNetwork network = mock(HomeNetwork.class);
        when(network.getLocalAddress()).thenReturn("192.168.1.10");
        manager.getHosts().setHomeNetwork(network);
        assertEquals("192.168.1.10", manager.getHostAddress());
        campaign.set("BotHostAddress", "127.0.0.1");
        assertEquals("127.0.0.1", manager.getHostAddress());
    }

    @Test
    void allTextsCanBeFormatted() {
        for (String key : ResourceBundle.getBundle("mekwars.server.campaign.bot.messages").keySet()) {
            String text = BotMessages.get(key, "a", "b", "c", "d");
            assertFalse(text.contains("{"), key + ": " + text);
        }
    }

    private ShortOperation battle(int id) {
        ShortOperation operation = mock(ShortOperation.class);
        when(operation.getShortID()).thenReturn(id);
        when(operation.getName()).thenReturn("Raid");
        when(operation.getStatus()).thenReturn(ShortOperation.STATUS_WAITING);
        when(operation.getTargetWorld()).thenReturn(planet);
        when(operation.getInitiator()).thenReturn(hanse);
        when(operation.getAttackers()).thenReturn(new TreeMap<>(Map.of("hanse", 1)));
        when(operation.getChickenThreads()).thenReturn(new TreeMap<>());
        return operation;
    }
}
