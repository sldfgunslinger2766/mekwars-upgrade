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

package mekwars.server.campaign.commands;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyBoolean;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.List;
import java.util.Set;
import java.util.TreeMap;
import java.util.TreeSet;
import java.util.Vector;

import mekwars.common.Influences;
import mekwars.common.campaign.operations.Operation;
import mekwars.server.campaign.SArmy;
import mekwars.server.campaign.SPlanet;
import mekwars.server.campaign.SPlayer;
import mekwars.server.campaign.bot.BotPlayerManager;
import mekwars.server.campaign.chaos.PlayerPoints;
import mekwars.server.campaign.months.PlayerMonth;
import mekwars.server.campaign.operations.OperationManager;
import mekwars.server.campaign.operations.OpsChickenThread;
import mekwars.server.campaign.operations.ShortOperation;
import mekwars.server.campaign.util.scheduler.MWScheduler;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.MockedStatic;

/** Tests the commands with which players begin, join and cancel battles. Attack 3 is a raid of Hanse. */
class BattleCommandsTest extends CommandTestBase {
    private final Operation raid = mock(Operation.class);
    private final ShortOperation attack = mock(ShortOperation.class);
    private final BotPlayerManager bots = mock(BotPlayerManager.class);
    private OperationManager operations;
    private SArmy hanseArmy;
    private SArmy theodoreArmy;

    @BeforeEach
    void createAttack() {
        operations = campaign.operations();
        campaign.set("MinActiveTime", 60);
        when(raid.getName()).thenReturn("Raid");
        when(operations.getOperation("Raid")).thenReturn(raid);
        TreeMap<Integer, ShortOperation> running = new TreeMap<>();
        running.put(3, attack);
        when(operations.getRunningOps()).thenReturn(running);
        when(operations.playerIsAnAttacker(any())).thenReturn(-1);
        when(operations.playerIsADefender(any())).thenReturn(-1);
        when(attack.getName()).thenReturn("Raid");
        when(attack.getShortID()).thenReturn(3);
        when(attack.getStatus()).thenReturn(ShortOperation.STATUS_WAITING);
        when(attack.getInitiator()).thenReturn(hanse);
        TreeMap<String, Integer> attackers = new TreeMap<>();
        attackers.put("hanse", 1);
        when(attack.getAttackers()).thenReturn(attackers);
        when(attack.getDefenders()).thenReturn(new TreeMap<>());
        when(attack.getChickenThreads()).thenReturn(new TreeMap<>());
        when(attack.claimDefense()).thenReturn(true);
        doReturn(bots).when(campaign.main()).getBotPlayerManager();
        doReturn(mock(SPlanet.class)).when(campaign.main()).getPlanetFromPartialString(eq("Galax"), any());
        doNothing().when(campaign.main()).sendPlayerStatusUpdate(any(), anyBoolean());
        for (SPlayer player : new SPlayer[] { hanse, melissa, theodore }) {
            when(player.getDutyStatus()).thenReturn(SPlayer.STATUS_ACTIVE);
        }
        hanseArmy = army(hanse);
        theodoreArmy = army(theodore);
    }

    private static SArmy army(SPlayer owner) {
        SArmy army = mock(SArmy.class);
        when(army.getID()).thenReturn(1);
        when(army.getBV()).thenReturn(1000);
        when(army.getOpponents()).thenReturn(new Vector<>());
        when(owner.getArmy(1)).thenReturn(army);
        return army;
    }

    @Test
    void attackIsCheckedByTheOperationManager() {
        send(new AttackCommand(), "Raid#1#Galax", hanse);

        verify(operations).validateShortAttack(eq(hanse), eq(hanseArmy), eq(raid), any(), eq(-1), eq(false));
        verify(hanse).setTeamNumber(1);
    }

    @Test
    void attackIsRefused() {
        for (String attempt : new String[] { "", "Unknown#1#Galax", "Raid#x#Galax", "Raid#2#Galax", "Raid#1" }) {
            send(new AttackCommand(), attempt, hanse);
        }
        when(hanse.getActiveSince()).thenReturn(System.currentTimeMillis());
        send(new AttackCommand(), "Raid#1#Galax", hanse);
        when(hanse.getActiveSince()).thenReturn(0L);
        when(hanseArmy.isDisabled()).thenReturn(true);
        send(new AttackCommand(), "Raid#1#Galax", hanse);
        when(hanse.getDutyStatus()).thenReturn(SPlayer.STATUS_FIGHTING);
        send(new AttackCommand(), "Raid#1#Galax", hanse);

        verify(operations, never()).validateShortAttack(any(), any(), any(), any(), anyInt(), anyBoolean());
        verify(hanse, never()).setTeamNumber(anyInt());
    }

    @Test
    void invitedPlayerDefendsAndPays() {
        invite();
        when(raid.getIntValue("DefenderCostMoney")).thenReturn(20);

        send(new DefendCommand(), "3#1#0", theodore);

        verify(attack).addDefender(theodore, theodoreArmy, "");
        verify(theodore).addMoney(-20);
        verify(theodore).setTeamNumber(2);
    }

    @Test
    void defenderNeedsAndPaysWarchestPoints() {
        campaign.set("ChaosAllowDebt", false);
        campaign.set("CampaignSystem", "ChaosCampaign");
        invite();
        when(raid.getIntValue("DefenderCostWarchest")).thenReturn(300);
        when(raid.getIntValue("DefenderCostMoney")).thenReturn(20);
        PlayerPoints points = new PlayerPoints();
        points.load("wc:0:299:0:0:-:0");
        when(theodore.getPoints()).thenReturn(points);
        when(theodore.getUnits()).thenReturn(new Vector<>());
        when(theodore.getPlayerMonth()).thenReturn(new PlayerMonth());
        when(theodore.getWarchestPoints()).thenAnswer(call -> points.getWarchestPoints(0));

        send(new DefendCommand(), "3#1#0", theodore);
        verify(attack, never()).addDefender(any(), any(), anyString());
        verify(attack, never()).claimDefense();
        assertMessage("You do not have enough WP");

        points.load("wc:0:350:0:0:-:0");
        send(new DefendCommand(), "3#1#0", theodore);
        verify(attack).addDefender(theodore, theodoreArmy, "");
        verify(theodore, never()).addMoney(anyInt());
        assertEquals(50, points.getWarchestPoints(0));
        assertEquals(300, points.getBattleDeposit());
    }

    @Test
    void onlyOneSideDefends() {
        invite();
        when(attack.claimDefense()).thenReturn(false);
        send(new DefendCommand(), "3#1#0", theodore);
        when(attack.claimDefense()).thenReturn(true);
        when(bots.isBotOnly(any(), any(), any())).thenReturn(true);
        send(new DefendCommand(), "3#1#0", theodore);
        when(bots.isBotOnly(any(), any(), any())).thenReturn(false);
        when(attack.getStatus()).thenReturn(ShortOperation.STATUS_IN_PROGRESS);
        send(new DefendCommand(), "3#1#0", theodore);

        verify(attack, never()).addDefender(any(), any(), anyString());
    }

    private ShortOperation fightBot() {
        ShortOperation battle = mock(ShortOperation.class);
        when(battle.getName()).thenReturn("Raid");
        when(battle.isBotBattle()).thenReturn(true);
        when(battle.getStatus()).thenReturn(ShortOperation.STATUS_IN_PROGRESS);
        when(operations.getShortOpForPlayer(theodore)).thenReturn(battle);
        when(theodore.getDutyStatus()).thenReturn(SPlayer.STATUS_FIGHTING);
        return battle;
    }

    @Test
    void playerLeavesABotForAPlayer() {
        invite();
        fightBot();
        send(new DefendCommand(), "3#1#0", theodore);
        verify(bots, never()).leaveBattle(any());

        when(raid.getBooleanValue("LeaveBotBattleAllowed")).thenReturn(true);
        when(bots.leaveBattle(theodore)).thenReturn(true);
        send(new DefendCommand(), "3#1#0", theodore);

        verify(bots).leaveBattle(theodore);
        verify(attack).addDefender(theodore, theodoreArmy, "");
    }

    @Test
    void battleWithTheBotGoesOnIfSomebodyElseDefends() {
        invite();
        fightBot();
        when(raid.getBooleanValue("LeaveBotBattleAllowed")).thenReturn(true);
        when(attack.claimDefense()).thenReturn(false);

        send(new DefendCommand(), "3#1#0", theodore);

        verify(bots, never()).leaveBattle(any());
    }

    @Test
    void decidedBattleWithABotCannotBeLeft() {
        invite();
        fightBot();
        when(raid.getBooleanValue("LeaveBotBattleAllowed")).thenReturn(true);

        send(new DefendCommand(), "3#1#0", theodore);

        verify(attack).releaseDefense();
        verify(attack, never()).addDefender(any(), any(), anyString());
    }

    @Test
    void uninvitedArmyMustFit() {
        send(new DefendCommand(), "3#1#0", theodore);
        assertMessage("BV's do not match");
        verify(attack, never()).addDefender(any(), any(), anyString());

        theodoreArmy.getOpponents().add(hanseArmy);
        send(new DefendCommand(), "3#1#0", theodore);
        verify(attack).addDefender(theodore, theodoreArmy, "");
    }

    @Test
    void battleIsCancelledIfAllAgree() {
        when(attack.getStatus()).thenReturn(ShortOperation.STATUS_IN_PROGRESS);
        TreeSet<String> players = new TreeSet<>(List.of("hanse", "theodore"));
        TreeSet<String> cancelled = new TreeSet<>();
        when(attack.getAllPlayerNames()).thenReturn(players);
        when(attack.getCancelledPlayers()).thenReturn(cancelled);

        send(new TerminateCommand(), "3", melissa);
        send(new TerminateCommand(), "3", hanse);
        verify(operations, never()).terminateOperation(any(), anyInt(), any());

        send(new TerminateCommand(), "3", theodore);
        verify(operations).terminateOperation(attack, OperationManager.TERM_TERM_COMMAND, theodore);
    }

    @Test
    void freeForAllBeginsWithEnoughPlayers() {
        when(raid.getBooleanValue("FreeForAllOperation")).thenReturn(true);
        when(raid.getIntValue("MinNumberOfPlayers")).thenReturn(3);
        attack.getDefenders().put("theodore", 1);
        send(new CommenceOperationCommand(), "3#CONFIRM", theodore);
        send(new CommenceOperationCommand(), "3#CONFIRM", hanse);
        verify(attack, never()).changeStatus(anyInt());

        attack.getDefenders().put("melissa", 1);
        send(new CommenceOperationCommand(), "3#CONFIRM", hanse);
        verify(attack).changeStatus(ShortOperation.STATUS_IN_PROGRESS);
    }

    @Test
    void playerReturnsToTheReserveAfterAWhile() {
        when(hanse.getActiveSince()).thenReturn(System.currentTimeMillis());
        send(new DeactivateCommand(), "", hanse);
        when(hanse.getDutyStatus()).thenReturn(SPlayer.STATUS_FIGHTING);
        when(hanse.getActiveSince()).thenReturn(0L);
        send(new DeactivateCommand(), "", hanse);
        verify(hanse, never()).setActive(anyBoolean());

        when(hanse.getDutyStatus()).thenReturn(SPlayer.STATUS_ACTIVE);
        MWScheduler scheduler = mock(MWScheduler.class);
        try (MockedStatic<MWScheduler> schedulers = mockStatic(MWScheduler.class)) {
            schedulers.when(MWScheduler::getInstance).thenReturn(scheduler);
            send(new DeactivateCommand(), "", hanse);
        }
        verify(scheduler).deactivateUser("Hanse");
        verify(hanse).setActive(false);
    }

    @Test
    void lockedCampaignStopsActivation() {
        campaign.set("CampaignLock", true);
        when(hanse.getDutyStatus()).thenReturn(SPlayer.STATUS_RESERVE);

        send(new ActivateCommand(), "", hanse);

        assertMessage("currently locked");
        verify(hanse, never()).setActive(anyBoolean());
    }

    // The next test shows an error in the program. It expects the right behavior and is to be enabled with the fix.

    @Test
    void alliesJoinWithTheirOwnArmy() {
        SArmy melissaArmy = army(melissa);
        when(operations.getShortOpForPlayer(hanse)).thenReturn(attack);
        when(attack.checkTeam(anyInt(), anyInt(), anyBoolean())).thenReturn("");

        send(new JoinAttackCommand(), "Hanse#1", melissa);

        verify(attack).addAttacker(melissa, melissaArmy, "");
    }

    /** Makes Davion a protected single player faction, which attacks a planet of Kurita. */
    private void protectAttackers() {
        when(davion.isSinglePlayerFaction()).thenReturn(true);
        when(davion.getProtectedUntil()).thenReturn(Long.MAX_VALUE);
        when(melissa.getHouseFightingFor()).thenReturn(davion);
        when(kurita.getId()).thenReturn(2);
        Influences influences = mock(Influences.class);
        when(influences.getHouses()).thenReturn(Set.of(kurita));
        when(influences.getInfluence(2)).thenReturn(100);
        SPlanet target = mock(SPlanet.class);
        when(target.getInfluence()).thenReturn(influences);
        when(attack.getTargetWorld()).thenReturn(target);
        campaign.set("ProtectionEndsWithAttack", true);
    }

    @Test
    void joiningAnAttackEndsTheProtection() {
        protectAttackers();
        army(melissa);
        when(operations.getShortOpForPlayer(hanse)).thenReturn(attack);
        when(attack.checkTeam(anyInt(), anyInt(), anyBoolean())).thenReturn("");

        send(new JoinAttackCommand(), "Hanse#1", melissa);

        verify(davion).setProtectedUntil(0);
    }

    @Test
    void joiningTheTeamOfTheAttackersEndsTheProtection() {
        protectAttackers();
        SArmy melissaArmy = army(melissa);
        melissaArmy.getOpponents().add(hanseArmy);
        when(raid.getBooleanValue("TeamOperation")).thenReturn(true);
        when(attack.getAttackersTeam()).thenReturn(1);

        send(new DefendCommand(), "3#1#1", melissa);

        verify(attack).addAttacker(melissa, melissaArmy, "");
        verify(davion).setProtectedUntil(0);
    }

    @Test
    void alliesPayWarchestPointsLikeTheAttacker() {
        campaign.set("ChaosAllowDebt", false);
        campaign.set("CampaignSystem", "ChaosCampaign");
        army(melissa);
        when(operations.getShortOpForPlayer(hanse)).thenReturn(attack);
        when(raid.getIntValue("AttackerCostWarchest")).thenReturn(300);
        PlayerPoints points = new PlayerPoints();
        points.load("wc:0:299:0:0:-:0");
        when(melissa.getPoints()).thenReturn(points);
        when(melissa.getUnits()).thenReturn(new Vector<>());
        when(melissa.getPlayerMonth()).thenReturn(new PlayerMonth());
        when(melissa.getWarchestPoints()).thenAnswer(call -> points.getWarchestPoints(0));

        send(new JoinAttackCommand(), "Hanse#1", melissa);
        verify(attack, never()).addAttacker(any(), any(), anyString());

        points.load("wc:0:300:0:0:-:0");
        send(new JoinAttackCommand(), "Hanse#1", melissa);
        verify(attack).addAttacker(eq(melissa), any(), anyString());
        assertEquals(0, points.getWarchestPoints(0));
    }

    /** Asks Theodore to defend with the army 1. */
    private void invite() {
        OpsChickenThread invitation = mock(OpsChickenThread.class);
        when(invitation.getArmies()).thenReturn(new Vector<>(List.of(theodoreArmy)));
        attack.getChickenThreads().put("theodore", invitation);
    }
}
