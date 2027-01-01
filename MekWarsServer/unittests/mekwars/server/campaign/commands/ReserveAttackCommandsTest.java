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
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doCallRealMethod;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockConstruction;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.ArrayList;
import java.util.List;
import java.util.Vector;

import mekwars.common.Influences;
import mekwars.common.campaign.operations.Operation;
import mekwars.server.campaign.SArmy;
import mekwars.server.campaign.SPlanet;
import mekwars.server.campaign.SPlayer;
import mekwars.server.campaign.bot.BotPlayerManager;
import mekwars.server.campaign.months.PlayerMonth;
import mekwars.server.campaign.operations.OperationManager;
import mekwars.server.campaign.operations.ShortOperation;
import mekwars.server.campaign.operations.ShortValidator;
import mekwars.server.campaign.util.ExclusionList;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.MockedConstruction;

/** Tests attacks that players in reserve propose to each other: Hanse wants to attack Theodore on Galax. */
class ReserveAttackCommandsTest extends CommandTestBase {
    private static final String PROPOSAL = "Raid#1#Galax#Theodore";
    private static final String ANSWER = "Hanse#1#1#Raid#Galax";

    private final Operation raid = mock(Operation.class);
    private OperationManager operations;
    private SArmy hanseArmy;

    @BeforeEach
    void createArmies() {
        campaign.set("AllowAttackFromReserve", true).set("AttackFromReserveSleepTime", 10)
              .set("AttackFromReserveResponseTime", 5).set("CampaignLock", false).set("IPCheck", false)
              .set("DisableAFRIfOverHangarLimits", false);
        operations = campaign.operations();
        ShortValidator validator = mock(ShortValidator.class);
        when(operations.getShortValidator()).thenReturn(validator);
        when(validator.validateShortDefender(any(), any(), any(), any())).thenReturn(new ArrayList<>());
        when(operations.getOperation("Raid")).thenReturn(raid);
        when(operations.playerIsAnAttacker(any())).thenReturn(-1);
        when(operations.playerIsADefender(any())).thenReturn(-1);
        when(operations.getFreeShortID()).thenReturn(7);
        when(raid.getName()).thenReturn("Raid");

        SPlanet galax = mock(SPlanet.class);
        Influences influences = mock(Influences.class);
        when(galax.getName()).thenReturn("Galax");
        when(galax.getInfluence()).thenReturn(influences);
        when(influences.getInfluence(anyInt())).thenReturn(50);
        doReturn(galax).when(campaign.main()).getPlanetFromPartialString(eq("Galax"), any());

        hanseArmy = army(hanse);
        army(melissa);
        army(theodore);
        when(hanseArmy.matches(any(), any())).thenReturn(true);
        for (SPlayer player : List.of(hanse, melissa, theodore)) {
            ExclusionList excluded = new ExclusionList();
            when(player.getExclusionList()).thenReturn(excluded);
            doCallRealMethod().when(player).setReserveProposal(any());
            when(player.getReserveProposal()).thenCallRealMethod();
            when(player.takeReserveProposal(any())).thenCallRealMethod();
        }
    }

    private static SArmy army(SPlayer owner) {
        SArmy army = mock(SArmy.class);
        when(army.getID()).thenReturn(1);
        when(army.getBV()).thenReturn(1000);
        when(army.getUnits()).thenReturn(new Vector<>());
        when(owner.getArmy(1)).thenReturn(army);
        when(owner.getArmies()).thenReturn(new Vector<>(List.of(army)));
        return army;
    }

    @Test
    void proposalReachesTheOtherPlayer() {
        send(new AttackFromReserveCommand(), PROPOSAL, hanse);

        assertMessage("Hanse: AM:Your attack proposal was sent to Theodore");
        assertMessage("MEKWARS/c acceptattackfromreserve#Hanse#1#1#Raid#Galax");
        verify(hanse).setLastAttackFromReserve(anyLong());
    }

    @Test
    void theOtherPlayerKnowsTheCost() {
        campaign.set("CampaignSystem", "ChaosCampaign").set("ChaosBattleCost", 600).set("ChaosBothSidesPay", true);
        when(raid.getIntValue(any())).thenReturn(-1);
        when(hanse.getWarchestPoints()).thenReturn(600);
        when(theodore.getWarchestPoints()).thenReturn(700);

        send(new AttackFromReserveCommand(), PROPOSAL, hanse);

        assertMessage("This battle costs you 600 WP. You have 700 WP.");
    }

    @Test
    void proposalIsRefused() {
        for (String attempt : List.of("Unknown#1#Galax#Theodore", "Raid#x#Galax#Theodore", "Raid#2#Galax#Theodore",
              "Raid#1#Galax#Unknown", "Raid#1#Galax#Hanse")) {
            send(new AttackFromReserveCommand(), attempt, hanse);
        }
        assertMessage("You cannot attack yourself");
        when(hanse.getLastAttackFromReserve()).thenReturn(System.currentTimeMillis());
        send(new AttackFromReserveCommand(), PROPOSAL, hanse);
        assertMessage("once every 10 mins");
        when(hanse.getLastAttackFromReserve()).thenReturn(0L);
        theodore.getExclusionList().addExclude(true, "Hanse");
        send(new AttackFromReserveCommand(), PROPOSAL, hanse);
        assertMessage("A moderator-added no play");
        campaign.set("AllowAttackFromReserve", false);
        send(new AttackFromReserveCommand(), PROPOSAL, hanse);
        assertMessage("not allowed in this campaign");

        verify(hanse, never()).setLastAttackFromReserve(anyLong());
    }

    @Test
    void acceptedProposalBeginsTheBattle() {
        propose();
        when(raid.getIntValue("DefenderCostMoney")).thenReturn(20);

        assertEquals(1, battlesAfterAnswer(theodore));

        verify(hanse).setActive(true);
        verify(theodore).setActive(true);
        verify(theodore).addMoney(-20);
        assertMessage("You are now defending Attack #7");
    }

    @Test
    void playersInADowntimeCannotBeAttackedOrAttack() {
        propose();
        campaign.set("UseCampaignMonths", true);
        PlayerMonth ready = new PlayerMonth();
        ready.load("cm:2:false:false");
        PlayerMonth downtime = new PlayerMonth();

        // the attacker sits out after the proposal
        when(hanse.getPlayerMonth()).thenReturn(downtime);
        when(theodore.getPlayerMonth()).thenReturn(ready);
        assertEquals(0, battlesAfterAnswer(theodore));
        assertMessage("Theodore: AM:Hanse has a downtime");

        when(hanse.getPlayerMonth()).thenReturn(ready);
        when(theodore.getPlayerMonth()).thenReturn(downtime);
        when(hanse.getLastAttackFromReserve()).thenReturn(0L);
        send(new AttackFromReserveCommand(), PROPOSAL, hanse);
        assertMessage("Hanse: AM:Theodore has a downtime");
    }

    @Test
    void proposalExpires() {
        propose();
        when(hanse.getLastAttackFromReserve()).thenReturn(System.currentTimeMillis() - 6 * 60_000);

        assertEquals(0, battlesAfterAnswer(theodore));

        assertMessage("this offer has expired");
    }

    @Test
    void proposalIsAcceptedOnlyOnce() {
        propose();

        assertEquals(1, battlesAfterAnswer(theodore));
        assertEquals(0, battlesAfterAnswer(theodore));
        assertMessage("There is no such proposal for you");
    }

    @Test
    void anotherBattleThanProposedIsRefused() {
        when(operations.getOperation("Siege")).thenReturn(raid);
        when(hanse.getArmy(2)).thenReturn(hanseArmy);
        propose();

        assertEquals(0, battlesAfterAnswer(theodore, "Hanse#2#1#Raid#Galax"));
        assertEquals(0, battlesAfterAnswer(theodore, "Hanse#1#1#Siege#Galax"));
        assertEquals(1, battlesAfterAnswer(theodore));
    }

    @Test
    void onlyTheInvitedPlayerDeclines() {
        propose();

        send(new DeclineAttackFromReserveCommand(), "Hanse", melissa);
        assertTrue(campaign.messages().stream().noneMatch(text -> text.contains("has declined")));

        send(new DeclineAttackFromReserveCommand(), "Hanse", theodore);
        assertMessage("Hanse: AM:Theodore has declined your proposal");
        assertEquals(0, battlesAfterAnswer(theodore));
    }

    @Test
    void invitedPlayerLeavesABattleWithABot() {
        BotPlayerManager bots = mock(BotPlayerManager.class);
        doReturn(bots).when(campaign.main()).getBotPlayerManager();
        ShortOperation battle = mock(ShortOperation.class);
        when(battle.getName()).thenReturn("Raid");
        when(battle.isBotBattle()).thenReturn(true);
        when(battle.getStatus()).thenReturn(ShortOperation.STATUS_IN_PROGRESS);
        when(operations.getShortOpForPlayer(theodore)).thenReturn(battle);
        when(theodore.getDutyStatus()).thenReturn(SPlayer.STATUS_FIGHTING);
        propose();

        assertEquals(0, battlesAfterAnswer(theodore));
        verify(bots, never()).leaveBattle(any());

        when(raid.getBooleanValue("LeaveBotBattleAllowed")).thenReturn(true);
        assertEquals(0, battlesAfterAnswer(theodore), "the battle has just been decided");

        when(bots.leaveBattle(theodore)).thenReturn(true);
        assertEquals(0, battlesAfterAnswer(theodore), "the proposal has been answered");
        verify(bots, times(1)).leaveBattle(theodore);

        when(hanse.getLastAttackFromReserve()).thenReturn(0L);
        propose();
        assertEquals(1, battlesAfterAnswer(theodore));
    }

    /** Hanse proposes a battle to Theodore, just now. */
    private void propose() {
        send(new AttackFromReserveCommand(), PROPOSAL, hanse);
        when(hanse.getLastAttackFromReserve()).thenReturn(System.currentTimeMillis());
    }

    /** Lets a player accept the proposal of Hanse and counts the battles that this begins. */
    private int battlesAfterAnswer(SPlayer player) {
        return battlesAfterAnswer(player, ANSWER);
    }

    private int battlesAfterAnswer(SPlayer player, String answer) {
        try (MockedConstruction<ShortOperation> battles = mockConstruction(ShortOperation.class)) {
            send(new AcceptAttackFromReserveCommand(), answer, player);
            return battles.constructed().size();
        }
    }

    // The next tests show errors in the program. They expect the right behavior and are to be enabled with the fixes.

    @Test
    void onlyTheInvitedPlayerAccepts() {
        propose();

        assertEquals(0, battlesAfterAnswer(melissa));
    }

    @Test
    void attackerInABattleGetsNoSecondOne() {
        propose();
        when(hanse.getDutyStatus()).thenReturn(SPlayer.STATUS_FIGHTING);

        assertEquals(0, battlesAfterAnswer(theodore));
        assertTrue(campaign.messages().stream().noneMatch(text -> text.contains("You are now defending")));
    }
}
