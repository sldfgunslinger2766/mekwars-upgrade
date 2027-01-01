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

package mekwars.server.campaign.operations;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyBoolean;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.List;
import java.util.Map;
import java.util.Properties;
import java.util.TreeMap;
import java.util.Vector;

import mekwars.common.campaign.operations.DefaultOperation;
import mekwars.common.campaign.operations.Operation;
import mekwars.server.campaign.ImmunityThread;
import mekwars.server.campaign.SHouse;
import mekwars.server.campaign.SPlanet;
import mekwars.server.campaign.SPlayer;
import mekwars.server.campaign.SUnit;
import mekwars.server.campaign.TestCampaign;
import mekwars.server.campaign.bot.BotPlayerManager;
import mekwars.server.campaign.chaos.PlayerPoints;
import mekwars.server.campaign.months.PlayerMonth;
import mekwars.server.campaign.operations.newopmanager.I_OperationManager;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/** Tests the list of running battles: who takes part, what it costs, and how battles are cancelled. */
class OperationManagerTest {
    private final BotPlayerManager bots = mock(BotPlayerManager.class);
    private final SHouse house = mock(SHouse.class);
    private TestCampaign campaign;
    private OperationManager manager;
    private SPlayer hanse;
    private SPlayer theodore;

    @BeforeEach
    void createManager() {
        campaign = new TestCampaign();
        doReturn(bots).when(campaign.main()).getBotPlayerManager();
        doReturn(new ImmunityThread()).when(campaign.main()).getImmunityThread();
        doNothing().when(campaign.main()).sendPlayerStatusUpdate(any(), anyBoolean());
        manager = new OperationManager() {
            @Override
            public void loadOperations() {
                // the tests add their own operations
            }
        };
        doReturn(manager).when(campaign.main()).getOpsManager();
        hanse = campaign.mockPlayer("Hanse", house);
        theodore = campaign.mockPlayer("Theodore", house);
        addOperation();
    }

    @AfterEach
    void restoreCampaign() {
        campaign.close();
    }

    @Test
    void attackerPaysForTheAttack() {
        Operation operation = addOperation("AttackerCostMoney", 10, "AttackerCostInfluence", 20,
              "AttackerCostReward", 30);
        ShortOperation battle = battle(0, ShortOperation.STATUS_WAITING);
        SPlanet target = mock(SPlanet.class);
        when(target.getName()).thenReturn("Galtor");
        when(battle.getTargetWorld()).thenReturn(target);

        manager.addShortOperation(battle, hanse, operation);

        assertSame(battle, manager.getRunningOps().get(0));
        verify(hanse).addMoney(-10);
        verify(hanse).addInfluence(-20);
        verify(hanse).addReward(-30);
        verify(bots).onAttack(battle);
        assertTrue(campaign.messages().getLast().contains("Galtor"));
    }

    @Test
    void cancelledBattleGivesTheCostsBack() {
        addOperation("AttackerCostMoney", 10, "AttackerCostInfluence", 20, "AttackerCostReward", 30,
              "DefenderCostMoney", 1, "DefenderCostInfluence", 2, "DefenderCostReward", 3);
        ShortOperation battle = battle(0, ShortOperation.STATUS_WAITING);

        manager.terminateOperation(battle, I_OperationManager.TERM_NO_POSSIBLE_DEFENDERS, null);

        verify(hanse).addMoney(10);
        verify(hanse).addInfluence(20);
        verify(hanse).addReward(30);
        verify(theodore).addMoney(1);
        verify(theodore).addInfluence(2);
        verify(theodore).addReward(3);
        verify(hanse).lockArmy(-1);
        verify(theodore).lockArmy(-1);
        verify(battle).terminateChickenThreads();
        assertTrue(manager.getRunningOps().isEmpty());
        assertTrue(campaign.messages().getFirst().contains("no potential defenders"));
    }

    @Test
    void cancelledBattleGivesTheWarchestPointsBackInsteadOfTheCosts() {
        campaign.set("CampaignSystem", "ChaosCampaign");
        addOperation("AttackerCostMoney", 10);
        ShortOperation battle = battle(0, ShortOperation.STATUS_WAITING);
        when(battle.getWarchestPayments()).thenReturn(new TreeMap<>(Map.of("hanse", 200)));
        PlayerPoints points = new PlayerPoints();
        points.load("wc:0:800:0:0:-:0:200");
        when(hanse.getPoints()).thenReturn(points);
        when(hanse.getUnits()).thenReturn(new Vector<>());
        when(hanse.getPlayerMonth()).thenReturn(new PlayerMonth());

        manager.terminateOperation(battle, I_OperationManager.TERM_NO_POSSIBLE_DEFENDERS, null);

        assertEquals(1000, points.getWarchestPoints(0));
        verify(hanse, never()).addMoney(anyInt());
    }

    @Test
    void runningBattleEndsOnlyForGoodReasons() {
        ShortOperation battle = battle(0, ShortOperation.STATUS_IN_PROGRESS);

        manager.terminateOperation(battle, I_OperationManager.TERM_NO_ATTACKERS, null);
        assertEquals(1, manager.getRunningOps().size());

        manager.terminateOperation(battle, I_OperationManager.TERM_TERM_COMMAND, hanse);
        assertTrue(manager.getRunningOps().isEmpty());
        verify(hanse).setFighting(false);
        verify(theodore).setFighting(false);
        assertTrue(campaign.messages().getFirst().contains("by Hanse"));
    }

    @Test
    void battleEndsEvenIfAPlayerNoLongerExists() {
        ShortOperation battle = battle(0, ShortOperation.STATUS_IN_PROGRESS);
        doReturn(null).when(campaign.main()).getPlayer("theodore");

        manager.terminateOperation(battle, I_OperationManager.TERM_BOT_HOST_ENDED, null);

        assertTrue(manager.getRunningOps().isEmpty());
        verify(hanse).setFighting(false);
        verify(theodore, never()).setFighting(false);
    }

    /** The result of a battle can fail halfway, and then nothing else would let the players go. */
    @Test
    void forcedEndOfAFailedReportReleasesThePlayers() {
        ShortOperation battle = battle(0, ShortOperation.STATUS_REPORTING);

        manager.terminateOperation(battle, I_OperationManager.TERM_REPORT_ING_ERROR, null, true);

        assertTrue(manager.getRunningOps().isEmpty());
        verify(hanse).setFighting(false);
        verify(theodore).setFighting(false);
    }

    @Test
    void finishedBattleIsNotCancelled() {
        for (int status : new int[] { ShortOperation.STATUS_REPORTING, ShortOperation.STATUS_FINISHED }) {
            ShortOperation battle = battle(0, status);
            manager.terminateOperation(battle, I_OperationManager.TERM_TERM_COMMAND, hanse);
            assertEquals(1, manager.getRunningOps().size());
        }
        manager.terminateOperation(null, I_OperationManager.TERM_TERM_COMMAND, hanse);
        verify(hanse, never()).lockArmy(anyInt());
    }

    @Test
    void battleOfAPlayerIsFound() {
        ShortOperation finished = battle(0, ShortOperation.STATUS_FINISHED);
        assertNull(manager.getShortOpForPlayer(hanse));
        assertEquals(-1, manager.playerIsAnAttacker(hanse));

        ShortOperation running = battle(1, ShortOperation.STATUS_IN_PROGRESS);
        assertSame(running, manager.getShortOpForPlayer(hanse));
        assertEquals(1, manager.playerIsAnAttacker(hanse));
        assertEquals(1, manager.playerIsADefender(theodore));
        assertEquals(-1, manager.playerIsADefender(hanse));
        assertEquals(2, manager.getFreeShortID());
        manager.getRunningOps().remove(0, finished);
        assertEquals(0, manager.getFreeShortID());
    }

    @Test
    void attackWithoutPossibleDefendersEnds() {
        ShortOperation open = battle(0, ShortOperation.STATUS_WAITING);
        ShortOperation forTheBot = battle(1, ShortOperation.STATUS_WAITING);
        ShortOperation others = battle(2, ShortOperation.STATUS_WAITING);
        others.getChickenThreads().put("melissa", mock(OpsChickenThread.class));
        when(bots.takeOver(forTheBot)).thenReturn(true);

        manager.removePlayerFromAllPossibleDefenderLists("Theodore", true);

        verify(open).removePossibleDefender("Theodore", true);
        assertEquals(List.of(1, 2), List.copyOf(manager.getRunningOps().keySet()));
    }

    @Test
    void attackWithoutAttackersEnds() {
        battle(0, ShortOperation.STATUS_WAITING);
        ShortOperation joined = battle(1, ShortOperation.STATUS_WAITING);
        ShortOperation running = battle(2, ShortOperation.STATUS_IN_PROGRESS);

        manager.removePlayerFromAllAttackerLists(hanse, joined, false);
        assertEquals(List.of(1, 2), List.copyOf(manager.getRunningOps().keySet()), "the player joins battle 1");

        manager.removePlayerFromAllAttackerLists(hanse, null, true);
        assertEquals(List.of(2), List.copyOf(manager.getRunningOps().keySet()));
        verify(running, never()).removeAttacker(any());
    }

    @Test
    void finishedBattlesAreShownForAWhile() {
        assertEquals("", manager.tick());
        ShortOperation battle = battle(0, ShortOperation.STATUS_FINISHED);
        when(battle.getInfo(anyBoolean(), anyBoolean())).thenReturn("Hanse won");
        when(battle.decrementShowsToClear()).thenReturn(false, true);

        assertTrue(manager.tick().contains("Hanse won"));
        assertEquals(1, manager.getRunningOps().size());
        assertTrue(manager.tick().contains("Hanse won"));
        assertTrue(manager.getRunningOps().isEmpty());
        assertEquals("", manager.tick());
    }

    @Test
    void cancelledBattleClearsTheTeam() {
        manager.terminateOperation(battle(0, ShortOperation.STATUS_WAITING), I_OperationManager.TERM_NO_ATTACKERS,
              null);

        assertTrue(campaign.messages().contains("hanse: PL|STN|-1"), campaign.messages().toString());
        assertTrue(campaign.messages().contains("theodore: PL|STN|-1"), campaign.messages().toString());
    }

    @Test
    void capturedUnitsReturnOnce() {
        addOperation("AttackerUnitsTakenBeforeFightStarts", true);
        ShortOperation battle = battle(0, ShortOperation.STATUS_WAITING);
        campaign.mockPlayer("Melissa", house);
        battle.getDefenders().put("melissa", 1);
        SUnit captured = mock(SUnit.class);
        battle.preCapturedUnits = new Vector<>(List.of(captured));
        doReturn(house).when(campaign.main()).getHouseForPlayer(any());

        manager.terminateOperation(battle, I_OperationManager.TERM_NO_ATTACKERS, null);

        verify(house, times(1)).addUnit(captured, true);
    }

    @Test
    void capturedUnitsReturnToThePlanetIfNobodyDefends() {
        addOperation("AttackerUnitsTakenBeforeFightStarts", true);
        ShortOperation battle = battle(0, ShortOperation.STATUS_WAITING);
        battle.getDefenders().clear();
        SPlanet planet = mock(SPlanet.class);
        when(planet.getOwner()).thenReturn(house);
        when(battle.getTargetWorld()).thenReturn(planet);
        SUnit captured = mock(SUnit.class);
        battle.preCapturedUnits = new Vector<>(List.of(captured));

        manager.terminateOperation(battle, I_OperationManager.TERM_NO_ATTACKERS, null);

        verify(house, times(1)).addUnit(captured, true);
    }

    private Operation addOperation(Object... values) {
        Properties properties = new Properties();
        for (int i = 0; i + 1 < values.length; i += 2) {
            properties.setProperty((String) values[i], String.valueOf(values[i + 1]));
        }
        Operation operation = new Operation("Raid", new DefaultOperation(), properties);
        manager.getOperations().put("Raid", operation);
        return operation;
    }

    /** Creates a running battle in which Hanse attacks Theodore. */
    private ShortOperation battle(int id, int status) {
        TreeMap<String, Integer> attackers = new TreeMap<>();
        attackers.put("hanse", 1);
        TreeMap<String, Integer> defenders = new TreeMap<>();
        defenders.put("theodore", 1);
        TreeMap<String, OpsChickenThread> threads = new TreeMap<>();
        ShortOperation battle = mock(ShortOperation.class);
        when(battle.getShortID()).thenReturn(id);
        when(battle.getName()).thenReturn("Raid");
        when(battle.getStatus()).thenReturn(status);
        when(battle.getAttackers()).thenReturn(attackers);
        when(battle.getDefenders()).thenReturn(defenders);
        when(battle.getChickenThreads()).thenReturn(threads);
        doAnswer(call -> {
            TreeMap<String, Integer> all = new TreeMap<>(attackers);
            all.putAll(defenders);
            return all;
        }).when(battle).getAllPlayersAndArmies();
        doAnswer(call -> battle.getAllPlayersAndArmies().keySet()).when(battle).getAllPlayerNames();
        doAnswer(call -> battle.getAllPlayerNames().contains(call.<SPlayer>getArgument(0).getName().toLowerCase()))
              .when(battle).hasPlayer(any());
        doAnswer(call -> attackers.remove(call.<SPlayer>getArgument(0).getName().toLowerCase()))
              .when(battle).removeAttacker(any());
        manager.getRunningOps().put(id, battle);
        assertFalse(battle.isFromReserve());
        return battle;
    }
}
