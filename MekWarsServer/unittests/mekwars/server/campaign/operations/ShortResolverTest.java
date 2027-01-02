/*
 * Copyright (C) 2026-2027 The MegaMek Team. All Rights Reserved.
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
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.AdditionalMatchers.gt;
import static org.mockito.AdditionalMatchers.lt;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyBoolean;
import static org.mockito.ArgumentMatchers.anyDouble;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.RETURNS_DEEP_STUBS;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Properties;
import java.util.Set;
import java.util.TreeMap;
import java.util.Vector;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.UnaryOperator;

import megamek.common.CriticalSlot;
import megamek.common.SimpleTechLevel;
import megamek.common.interfaces.IEntityRemovalConditions;
import megamek.common.units.BipedMek;
import megamek.common.units.Mek;
import mekwars.common.Unit;
import mekwars.common.campaign.operations.DefaultOperation;
import mekwars.common.campaign.operations.Operation;
import mekwars.common.chaos.ContractTerms;
import mekwars.common.chaos.ContractType;
import mekwars.common.chaos.RepairTime;
import mekwars.server.campaign.ImmunityThread;
import mekwars.server.campaign.SArmy;
import mekwars.server.campaign.SHouse;
import mekwars.server.campaign.SPlanet;
import mekwars.server.campaign.SPlayer;
import mekwars.server.campaign.SUnit;
import mekwars.server.campaign.TestCampaign;
import mekwars.server.campaign.chaos.PlayerPoints;
import mekwars.server.campaign.contracts.PlayerContract;
import mekwars.server.campaign.months.PlayerMonth;
import mekwars.server.campaign.pilot.SPilot;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.InOrder;

/**
 * Tests what a battle report does to the campaign. Hanse of Davion attacks with unit 1, and Romano of Liao defends with
 * the units 2 and 3. All units are Meks with BV 1500.
 */
class ShortResolverTest {
    private static final int SURVIVED = IEntityRemovalConditions.REMOVE_UNKNOWN;
    private static final int SALVAGE = IEntityRemovalConditions.REMOVE_SALVAGEABLE;
    private static final int DESTROYED = IEntityRemovalConditions.REMOVE_DEVASTATED;

    private final Properties settings = new Properties();
    private final Operation operation = new Operation("Raid", new DefaultOperation(), settings);
    private TestCampaign campaign;
    private ShortOperation battle;
    private SPlanet planet;
    private SHouse davion;
    private SHouse liao;
    private SPlayer hanse;
    private SPlayer romano;
    private SArmy attackers;
    private SArmy defenders;

    @BeforeEach
    void startBattle() {
        campaign = new TestCampaign();
        doNothing().when(campaign.main()).sendPlayerStatusUpdate(any(), anyBoolean());
        doNothing().when(campaign.main()).addGamesCompleted(anyInt());
        doNothing().when(campaign.main())
              .addMechStat(any(), anyInt(), anyInt(), anyInt(), anyInt(), anyInt());
        doReturn(mock(ImmunityThread.class)).when(campaign.main()).getImmunityThread();
        when(campaign.operations().getOperation("Raid")).thenReturn(operation);
        when(campaign.operations().getScrapThreads()).thenReturn(new TreeMap<>());

        davion = house("Davion");
        liao = house("Liao");
        hanse = campaign.mockPlayer("Hanse", davion);
        romano = campaign.mockPlayer("Romano", liao);
        attackers = army(hanse, 11);
        defenders = army(romano, 12);
        addUnit(hanse, 1);
        addUnit(romano, 2);
        addUnit(romano, 3);

        planet = mock(SPlanet.class, RETURNS_DEEP_STUBS);
        when(planet.getNameAsColoredLink()).thenReturn("Tikonov");
        when(planet.isConquerable()).thenReturn(true);
        battle = mock(ShortOperation.class);
        battle.preCapturedUnits = new Vector<>();
        when(battle.getName()).thenReturn("Raid");
        when(battle.getStatus()).thenReturn(ShortOperation.STATUS_IN_PROGRESS);
        when(battle.getAttackers()).thenReturn(new TreeMap<>(Map.of("hanse", 11)));
        when(battle.getDefenders()).thenReturn(new TreeMap<>(Map.of("romano", 12)));
        when(battle.getAllPlayersAndArmies()).thenReturn(new TreeMap<>(Map.of("hanse", 11, "romano", 12)));
        when(battle.getAllPlayerNames()).thenReturn(List.of("hanse", "romano"));
        when(battle.getWinners()).thenReturn(new TreeMap<>());
        when(battle.getLosers()).thenReturn(new TreeMap<>());
        when(battle.getUnitsInProgress()).thenReturn(new TreeMap<>());
        when(battle.getPilotsInProgress()).thenReturn(new TreeMap<>());
        when(battle.getTargetWorld()).thenReturn(planet);
        when(battle.getReporter()).thenReturn(mock(OperationReporter.class));
    }

    @AfterEach
    void restoreCampaign() {
        campaign.close();
    }

    @Test
    void battleEndsForBothPlayers() {
        resolve("Hanse", unit(1, "Hanse", SURVIVED), unit(2, "Romano", SURVIVED));

        verify(battle).changeStatus(ShortOperation.STATUS_REPORTING);
        verify(battle).changeStatus(ShortOperation.STATUS_FINISHED);
        verify(attackers).setLocked(false);
        verify(defenders).setLocked(false);
        verify(hanse).setFighting(false);
        verify(romano).setFighting(false);
        assertEquals(List.of("hanse"), List.copyOf(battle.getWinners().keySet()));
        assertEquals(List.of("romano"), List.copyOf(battle.getLosers().keySet()));
        assertTrue(messageTo("hanse").contains("You  defeated Romano"), messageTo("hanse"));
        assertTrue(messageTo("romano").contains("You were defeated by Hanse"), messageTo("romano"));
    }

    @Test
    void reportOfAFinishedBattleIsIgnored() {
        when(battle.getStatus()).thenReturn(ShortOperation.STATUS_FINISHED);

        resolve("Hanse", unit(1, "Hanse", SURVIVED), unit(2, "Romano", DESTROYED));

        verify(romano, never()).removeUnit(anyInt(), anyBoolean());
        assertEquals(List.of(), campaign.messages());
    }

    /** The settings of attackers and defenders are the same here, so that only the result makes a difference. */
    @ParameterizedTest(name = "{0} wins")
    @CsvSource({ "Hanse", "Romano" })
    void winnerAndLoserGetTheirPay(String winner) {
        for (String side : List.of("Attacker", "Defender")) {
            for (String kind : List.of("CBills", "Influence", "Experience")) {
                set("Base" + side + "Pay" + kind, 100);
                set(side + "WinModifier" + kind + "Flat", 20);
                set(side + "WinModifier" + kind + "Percent", 50);
                set(side + "LossModifier" + kind + "Flat", 40);
                set(side + "LossModifier" + kind + "Percent", 50);
            }
        }
        set("RPForAttacker", 1);
        set("RPForDefender", 1);
        set("RPForWinner", 6);
        set("RPForLoser", 2);

        resolve(winner, unit(1, "Hanse", SURVIVED), unit(2, "Romano", SURVIVED));

        SPlayer winningPlayer = winner.equals("Hanse") ? hanse : romano;
        SPlayer losingPlayer = winner.equals("Hanse") ? romano : hanse;
        verify(winningPlayer).addMoney(180);
        verify(winningPlayer).addInfluence(180);
        verify(winningPlayer).addExperience(180, false);
        verify(winningPlayer).addReward(7);
        verify(losingPlayer).addMoney(30);
        verify(losingPlayer).addInfluence(30);
        verify(losingPlayer).addExperience(30, false);
        verify(losingPlayer).addReward(3);
    }

    private void useWarchestPoints() {
        campaign.set("CampaignSystem", "ChaosCampaign").set("DisconnectionPayPercentage", 50);
        when(battle.getWarchestPayments()).thenReturn(new TreeMap<>(Map.of("hanse", 200, "romano", 200)));
        for (SPlayer player : List.of(hanse, romano)) {
            when(player.getPoints()).thenReturn(new PlayerPoints());
            when(player.getPlayerMonth()).thenReturn(new PlayerMonth());
            when(player.getUnits()).thenReturn(new Vector<>());
        }
        SUnit first = hanse.getUnit(1);
        SUnit second = romano.getUnit(2);
        SUnit third = romano.getUnit(3);
        when(attackers.getUnits()).thenReturn(new Vector<>(List.of(first)));
        when(defenders.getUnits()).thenReturn(new Vector<>(List.of(second, third)));
    }

    @Test
    void warchestPointsReplaceTheClassicPay() {
        useWarchestPoints();
        set("BaseAttackerPayCBills", 100);
        set("BaseAttackerPayInfluence", 100);
        set("BaseAttackerPayExperience", 100);
        set("RPForAttacker", 5);
        when(hanse.getCurrentTechPayment()).thenReturn(30);

        // Romano loses one of two units, so each side reaches the limit of 50 %
        resolve("Hanse", unit(1, "Hanse", SURVIVED), unit(2, "Romano", DESTROYED), unit(3, "Romano", SURVIVED));

        verify(hanse).addWarchestPoints(300);
        verify(romano).addWarchestPoints(100);
        verify(hanse).addExperience(100, false);
        verify(hanse, never()).addMoney(anyInt());
        verify(hanse, never()).addInfluence(anyInt());
        verify(hanse, never()).addReward(anyInt());
        verify(hanse, never()).doFireUnpaidTechnicians(anyInt());
        assertTrue(messageTo("hanse").contains("You earned 300 WP"), messageTo("hanse"));
        assertTrue(battle.getWarchestPayments().isEmpty());
    }

    @Test
    void salvageOfBothSidesCountsAsLossesAndBuildingsPay() {
        useWarchestPoints();
        when(battle.getTotalBuildings()).thenReturn(5);
        when(battle.getMinBuildings()).thenReturn(3);

        resolve("Romano", unit(1, "Hanse", SALVAGE), unit(2, "Romano", SURVIVED), unit(3, "Romano", SURVIVED), "BL*2");

        // only the buildings for Hanse; victory, losses and own units for Romano
        verify(hanse).addWarchestPoints(100);
        verify(romano).addWarchestPoints(300);
    }

    @Test
    void battleWithoutDestructionReturnsTheWarchestPoints() {
        useWarchestPoints();
        set("NoDestructionMode", true);
        hanse.getPoints().load("wc:0:800:0:0:-:0:200");

        resolve("Hanse", unit(1, "Hanse", SURVIVED), unit(2, "Romano", DESTROYED), unit(3, "Romano", SURVIVED));

        assertEquals(1000, hanse.getPoints().getWarchestPoints(0));
        verify(hanse, never()).addWarchestPoints(anyInt());
    }

    @Test
    void playerWhoDisconnectsGetsFewerWarchestPoints() {
        useWarchestPoints();
        // otherwise a unit of the player who is away is destroyed or salvaged
        campaign.set("DisconnectionAddUnitsDestroyed", 0).set("DisconnectionAddUnitsSalvage", 0);

        new ShortResolver().resolveShortAttack(operation, battle, "Hanse", "Romano");

        verify(hanse).addWarchestPoints(200);
        verify(romano).addWarchestPoints(50);
    }

    @Test
    void playersWithoutPayLearnThat() {
        resolve("Hanse", unit(1, "Hanse", SURVIVED), unit(2, "Romano", SURVIVED));

        verify(hanse, never()).addMoney(anyInt());
        assertTrue(messageTo("hanse").contains("You received no pay"), messageTo("hanse"));
    }

    @Test
    void techniciansArePaidFromTheEarnings() {
        set("BaseAttackerPayCBills", 100);
        when(hanse.getCurrentTechPayment()).thenReturn(30);

        resolve("Hanse", unit(1, "Hanse", SURVIVED), unit(2, "Romano", SURVIVED));

        verify(hanse).addMoney(70);
    }

    @Test
    void destroyedAndRemainingBuildingsArePaid() {
        when(battle.getTotalBuildings()).thenReturn(5);
        when(battle.getMinBuildings()).thenReturn(3);
        set("AttackerMoneyPerBuilding", 10);
        set("DefenderMoneyPerBuilding", 10);

        resolve("Romano", unit(1, "Hanse", SURVIVED), unit(2, "Romano", SURVIVED), "BL*2");

        verify(hanse).addMoney(30);
        verify(romano).addMoney(20);
        assertTrue(messageTo("hanse").contains("You managed to destroy 3 out of 5 facilities!"), messageTo("hanse"));
    }

    @Test
    void attackerIsNotPaidForTooFewBuildings() {
        when(battle.getTotalBuildings()).thenReturn(5);
        when(battle.getMinBuildings()).thenReturn(3);
        set("AttackerMoneyPerBuilding", 10);
        set("BaseAttackerPayCBills", 50);

        resolve("Romano", unit(1, "Hanse", SURVIVED), unit(2, "Romano", SURVIVED), "BL*3");

        verify(hanse).addMoney(50);
        assertTrue(messageTo("hanse").contains("You only managed to destroy 2 out of 5"), messageTo("hanse"));
    }

    @Test
    void winnerSalvagesUnitOfTheLoser() {
        roll(49);
        set("BaseAttackerPayCBills", 100);
        SUnit salvaged = romano.getUnit(2);

        resolve("Hanse", unit(1, "Hanse", SURVIVED), unit(2, "Romano", SALVAGE));

        verify(romano).removeUnit(2, false);
        verify(hanse).addUnit(salvaged, true);
        // the repair costs 1500 / 150 BV and 15% more for a unit of an enemy
        verify(hanse).addMoney(100 - 12);
        assertTrue(messageTo("romano").contains("Hanse recovered your Mek 2"), messageTo("romano"));
    }

    @ParameterizedTest(name = "{0}, crews are hired: {1}, empty: {2}")
    @CsvSource({ "ChaosCampaign, true, true", "ChaosCampaign, false, false", "Classic, true, false" })
    void aSalvagedUnitHasNoCrew(String system, boolean areHired, boolean isEmpty) {
        roll(49);
        campaign.set("CampaignSystem", system).set("ChaosHiredCrews", areHired).set("AllowPersonalPilotQueues", false);
        for (SPlayer player : List.of(hanse, romano)) {
            when(player.getUnits()).thenReturn(new Vector<>());
            when(player.getPoints()).thenReturn(new PlayerPoints());
        }
        SUnit salvaged = romano.getUnit(2);

        resolve("Hanse", unit(1, "Hanse", SURVIVED), unit(2, "Romano", SALVAGE));

        verify(hanse).addUnit(salvaged, true);
        verify(salvaged, times(isEmpty ? 1 : 0)).setPilot(argThat(pilot -> "Vacant".equals(pilot.getName())));
        assertEquals(isEmpty, messageTo("hanse").contains("The unit has no crew until you hire one."));
    }

    @Test
    void loserCanRecoverAUnit() {
        roll(50);
        set("BaseDefenderPayCBills", 100);

        resolve("Hanse", unit(1, "Hanse", SURVIVED), unit(2, "Romano", SALVAGE));

        verify(romano, never()).removeUnit(anyInt(), anyBoolean());
        verify(hanse, never()).addUnit(any(SUnit.class), anyBoolean());
        // the repair of an own unit costs 25% less
        verify(romano).addMoney(100 - 8);
    }

    @Test
    void winnerAlwaysRecoversOwnUnits() {
        roll(99);

        resolve("Hanse", unit(1, "Hanse", SALVAGE), unit(2, "Romano", SURVIVED));

        verify(hanse, never()).removeUnit(anyInt(), anyBoolean());
        assertTrue(messageTo("hanse").contains("You recovered your Mek 1"), messageTo("hanse"));
    }

    @Test
    void costOfRepairIsNotMoreThanThePay() {
        roll(49);
        set("BaseAttackerPayCBills", 5);

        resolve("Hanse", unit(1, "Hanse", SURVIVED), unit(2, "Romano", SALVAGE));

        verify(hanse).addMoney(0);
    }

    @Test
    void destroyedUnitIsLostAndCompensated() {
        campaign.set("FlatMaxUnitLossPayment", 1000);

        resolve("Hanse", unit(1, "Hanse", SURVIVED), unit(2, "Romano", DESTROYED));

        verify(romano).removeUnit(2, false);
        verify(hanse, never()).addUnit(any(SUnit.class), anyBoolean());
        // half of the price of 200
        verify(romano).addMoney(100);
        assertTrue(messageTo("romano").contains("Your Mek 2 was utterly destroyed"), messageTo("romano"));
    }

    @Test
    void salvagedUnitIsCompensatedLess() {
        campaign.set("FlatMaxUnitLossPayment", 1000);
        roll(49);

        resolve("Hanse", unit(1, "Hanse", SURVIVED), unit(2, "Romano", SALVAGE));

        verify(romano).addMoney(50);
    }

    @Test
    void compensationHasALimit() {
        campaign.set("FlatMaxUnitLossPayment", 60);

        resolve("Hanse", unit(1, "Hanse", SURVIVED), unit(2, "Romano", DESTROYED));

        verify(romano).addMoney(60);
    }

    @Test
    void nobodyLosesUnitsWithoutDestruction() {
        set("NoDestructionMode", true);

        resolve("Hanse", unit(1, "Hanse", SALVAGE), unit(2, "Romano", DESTROYED), unit(3, "Romano", SALVAGE));

        verify(hanse, never()).removeUnit(anyInt(), anyBoolean());
        verify(romano, never()).removeUnit(anyInt(), anyBoolean());
    }

    @Test
    void pilotsGainExperienceAndKills() {
        set("BaseUnitXP", 3);
        set("WinnerBonusUnitXP", 2);
        set("DefenderBonusUnitXP", 1);
        set("KillBonusUnitXP", 5);
        set("HousePilotsCheckLevelUp", false);

        resolve("Hanse", unit(1, "Hanse", SURVIVED, "2"), unit(2, "Romano", DESTROYED), unit(3, "Romano", SURVIVED));

        verify(hanse.getUnit(1).getPilot()).setExperience(3 + 2 + 5);
        verify(hanse.getUnit(1).getPilot()).addKill(1);
        verify(romano.getUnit(3).getPilot()).setExperience(3 + 1);
    }

    @Test
    void attackerConquersPartOfThePlanet() {
        set("AttackerBaseConquestAmount", 10);
        set("ConquestAmountCap", 100);

        resolve("Hanse", unit(1, "Hanse", SURVIVED), unit(2, "Romano", SURVIVED));

        verify(planet).doGainInfluence(davion, liao, 10, false);
    }

    @Test
    void defeatedAttackerConquersNothing() {
        set("AttackerBaseConquestAmount", 10);
        set("ConquestAmountCap", 100);

        resolve("Romano", unit(1, "Hanse", SURVIVED), unit(2, "Romano", SURVIVED));

        verify(planet, never()).doGainInfluence(any(), any(), gt(0), anyBoolean());
    }

    @Test
    void ratingChangesOnlyWithAWinner() {
        when(hanse.getRating()).thenReturn(1600.0);
        when(romano.getRating()).thenReturn(1600.0);

        resolve("DRAW", unit(1, "Hanse", SURVIVED), unit(2, "Romano", SURVIVED));
        verify(hanse, never()).setRating(anyDouble());
        assertTrue(messageTo("hanse").contains("The match on Tikonov ended in a draw!"), messageTo("hanse"));

        battle.getWinners().clear();
        battle.getLosers().clear();
        resolve("Hanse", unit(1, "Hanse", SURVIVED), unit(2, "Romano", SURVIVED));
        verify(hanse).setRating(gt(1600.0));
        verify(romano).setRating(lt(1600.0));
    }

    /** The first format is that of the operation editor, the second one that of old files. */
    @ParameterizedTest
    @ValueSource(strings = { "Conqueror#true#1#$Guardian#true#2#$Both#false#3#$Nobody#true#0#$Veteran#true$",
                             "Conqueror true 1$Guardian true 2$Both false 3$Nobody true 0$Veteran true" })
    void winnerGetsTheFlagsOfTheOperation(String flags) {
        set("WinnerFlags", flags);

        resolve("Hanse", unit(1, "Hanse", SURVIVED), unit(2, "Romano", SURVIVED));

        assertEquals(List.of("Hanse: PF|SF|Conqueror|true|", "Hanse: PF|SF|Both|false|", "Hanse: PF|SF|Veteran|true|"),
              flagMessages());
        InOrder order = inOrder(hanse);
        order.verify(hanse).setFlagStatus("Conqueror", true);
        order.verify(hanse).setFlagStatus("Both", false);
        order.verify(hanse).setFlagStatus("Veteran", true);
        // the flags are kept only if the player is saved after them
        order.verify(hanse).setSave();
        verify(hanse, never()).setFlagStatus(eq("Guardian"), anyBoolean());
        verify(hanse, never()).setFlagStatus(eq("Nobody"), anyBoolean());
        verify(romano, never()).setFlagStatus(anyString(), anyBoolean());
    }

    private List<String> flagMessages() {
        return campaign.messages().stream().filter(message -> message.contains("PF|SF|")).toList();
    }

    @Test
    void damagedFlagsDoNotStopTheResult() {
        set("WinnerFlags", "$Name$#true#1#$Value#maybe#1#$Side#true#x#$ $Good#true#1#$");

        resolve("Hanse", unit(1, "Hanse", SURVIVED), unit(2, "Romano", SURVIVED));

        assertEquals(List.of("Hanse: PF|SF|Good|true|"), flagMessages());
        verify(hanse).setFighting(false);
        verify(battle).changeStatus(ShortOperation.STATUS_FINISHED);
    }

    @Test
    void recoveredUnitsGoBackToTheFactionOfTheDefender() {
        SUnit stolen = addUnit(hanse, 9);
        battle.preCapturedUnits.add(stolen);

        resolve("Romano", unit(1, "Hanse", SURVIVED), unit(2, "Romano", SURVIVED));

        verify(hanse).removeUnit(9, false);
        verify(liao).addUnit(stolen, true);
        assertTrue(campaign.messages().contains("romano: You managed to recover the following unit Mek 9."),
              campaign.messages().toString());
    }

    @Test
    void battleOpensTheDowntimeOfBothPlayers() {
        useMonths();

        resolve("Hanse", unit(1, "Hanse", SURVIVED), unit(2, "Romano", SURVIVED));

        for (SPlayer player : List.of(hanse, romano)) {
            assertTrue(player.getPlayerMonth().isDowntime());
            verify(player).setFighting(false, true);
            verify(player, never()).setFighting(false);
            verify(player, never()).setActive(false);
        }
    }

    @Test
    void firstOfTwoBattlesIsFollowedByAPauseInReserve() {
        useMonths();
        campaign.set("BattlesPerMonth", 2);
        for (SPlayer player : List.of(hanse, romano)) {
            player.getPlayerMonth().load("cm:3:false:false:0:1:0:2:0");
        }

        resolve("Hanse", unit(1, "Hanse", SURVIVED), unit(2, "Romano", SURVIVED));

        for (SPlayer player : List.of(hanse, romano)) {
            assertTrue(player.getPlayerMonth().isPause());
            assertEquals(1, player.getPlayerMonth().getBattlesLeft());
            verify(player).setFighting(false, true);
        }
    }

    @Test
    void bothSidesHaveTheSameTimeForRepairs() {
        useMonths();
        campaign.set("BattlesPerMonth", 2).set("CampaignSystem", "ChaosCampaign").set("RepairTimeRoll", true);
        // the first roll is an eleven, and any other would be a two
        doReturn(5, 4, 0).when(campaign.main()).getRandomNumber(6);
        for (SPlayer player : List.of(hanse, romano)) {
            player.getPlayerMonth().load("cm:3:false:false:0:1:0:2:0");
            when(player.getUnits()).thenReturn(new Vector<>());
            when(player.getPoints()).thenReturn(new PlayerPoints());
        }

        new ShortResolver().resolveShortAttack(operation, battle, "Hanse", "Romano");

        assertEquals(RepairTime.EXTENDED, hanse.getPlayerMonth().getRepairTime());
        assertEquals(RepairTime.EXTENDED, romano.getPlayerMonth().getRepairTime());
    }

    @Test
    void battleWithoutDestructionTakesNoTime() {
        useMonths();
        set("NoDestructionMode", true);

        resolve("Hanse", unit(1, "Hanse", SURVIVED), unit(2, "Romano", SURVIVED));

        assertFalse(hanse.getPlayerMonth().isDowntime());
        verify(hanse).setFighting(false);
    }

    @Test
    void disconnectionOpensTheDowntimeOfBothPlayers() {
        useMonths();

        new ShortResolver().resolveShortAttack(operation, battle, "Hanse", "Romano");

        assertTrue(hanse.getPlayerMonth().isDowntime());
        assertTrue(romano.getPlayerMonth().isDowntime());
        verify(hanse).setFighting(false, true);
    }

    /** Turns on contracts. Both players have one battle left in this month of theirs. */
    private Map<SPlayer, AtomicReference<PlayerContract>> useContracts() {
        useMonths();
        campaign.set("CampaignSystem", "ChaosCampaignMercenaries").set("UseContracts", true);
        ContractTerms terms = new ContractTerms(ContractType.RAID, 1, 500, 500, 0, 500, 250, 750, 100, 50);
        Map<SPlayer, AtomicReference<PlayerContract>> contracts = new HashMap<>();
        for (SPlayer player : List.of(hanse, romano)) {
            AtomicReference<PlayerContract> contract = new AtomicReference<>(
                  PlayerContract.sign(1, terms, List.of(1, 1), Set.of()).withNextMonth());
            contracts.put(player, contract);
            when(player.getPoints()).thenReturn(new PlayerPoints());
            when(player.getUnits()).thenReturn(new Vector<>());
            when(player.addSupportPoints(anyInt())).thenAnswer(call -> call.getArgument(0));
            when(player.getContract()).thenAnswer(call -> Optional.of(contract.get()));
            doAnswer(call -> {
                UnaryOperator<PlayerContract> change = call.getArgument(0);
                contract.updateAndGet(change);
                return null;
            }).when(player).changeContract(any());
        }
        SUnit first = hanse.getUnit(1);
        SUnit second = romano.getUnit(2);
        when(attackers.getUnits()).thenReturn(new Vector<>(List.of(first)));
        when(defenders.getUnits()).thenReturn(new Vector<>(List.of(second)));
        return contracts;
    }

    @Test
    void contractsPayBeforeTheMonthCountsTheBattle() {
        Map<SPlayer, AtomicReference<PlayerContract>> contracts = useContracts();

        resolve("Hanse", unit(1, "Hanse", SURVIVED), unit(2, "Romano", DESTROYED));

        verify(hanse).addSupportPoints(500);
        verify(romano).addSupportPoints(250);
        assertEquals(1, contracts.get(hanse).get().victories());
        assertEquals(0, contracts.get(romano).get().victories());
        assertEquals(0, contracts.get(hanse).get().battlesLeft());
        assertTrue(hanse.getPlayerMonth().isDowntime());
        assertTrue(messageTo("hanse").contains("Your contract pays 500 SP"), messageTo("hanse"));
        assertFalse(messageTo("hanse").contains("You received no pay"), messageTo("hanse"));
    }

    @Test
    void contractsPayLessAfterADisconnection() {
        Map<SPlayer, AtomicReference<PlayerContract>> contracts = useContracts();
        campaign.set("DisconnectionPayPercentage", 50);

        new ShortResolver().resolveShortAttack(operation, battle, "Hanse", "Romano");

        verify(hanse).addSupportPoints(500);
        assertTrue(contracts.get(romano).get().earned() <= 125);
        assertEquals(0, contracts.get(romano).get().battlesLeft());
    }

    /** The winner gets SP, and the unit of the enemy leaves the campaign; the pilot stays with the owner. */
    @Test
    void theEmployerTakesTheSalvageOfTheEnemy() {
        useContracts();
        set("BaseAttackerSalvagePercent", 0);
        giveEntity(hanse.getUnit(1), 1000);
        giveEntity(romano.getUnit(2), 1600);

        resolve("Hanse", unit(1, "Hanse", SALVAGE), unit(2, "Romano", SALVAGE));

        // a quarter of the BV: half of it is the selling price, and the share is 50 percent
        verify(hanse).addSupportPoints(400);
        verify(hanse).addSupportPoints(500);
        verify(hanse, never()).addUnit(any(SUnit.class), anyBoolean());
        verify(hanse, never()).removeUnit(anyInt(), anyBoolean());
        verify(romano).removeUnit(2, false);
        assertTrue(messageTo("hanse").contains("Your share: 400 SP"), messageTo("hanse"));
        assertTrue(messageTo("romano").contains("has taken your"), messageTo("romano"));
        assertFalse(messageTo("romano").contains("utterly destroyed"), messageTo("romano"));
    }

    @ParameterizedTest(name = "draw: {0}")
    @CsvSource({ "true", "false" })
    void everybodyKeepsTheirUnitsWithoutARightToSalvage(boolean isDraw) {
        Map<SPlayer, AtomicReference<PlayerContract>> contracts = useContracts();
        set("BaseAttackerSalvagePercent", 100);
        set("BaseDefenderSalvagePercent", 100);
        if (!isDraw) {
            // a battle beyond those of the contract
            contracts.get(hanse).updateAndGet(PlayerContract::withoutBattlesLeft);
        }

        resolve(isDraw ? "DRAW" : "Hanse", unit(1, "Hanse", SALVAGE), unit(2, "Romano", SALVAGE));

        verify(hanse, never()).removeUnit(anyInt(), anyBoolean());
        verify(romano, never()).removeUnit(anyInt(), anyBoolean());
        assertTrue(messageTo("romano").contains("You recovered your"), messageTo("romano"));
    }

    @Test
    void theRulesOfTheOperationCanProtectTheUnits() {
        useContracts();
        set("DefenderAlwaysSalvagesOwnUnits", true);

        resolve("Hanse", unit(1, "Hanse", SURVIVED), unit(2, "Romano", SALVAGE));

        verify(romano, never()).removeUnit(anyInt(), anyBoolean());
        verify(hanse).addSupportPoints(500);
    }

    private static void giveEntity(SUnit unit, int battleValue) {
        Mek mek = mock(Mek.class);
        when(mek.calculateBattleValue(true, true)).thenReturn(battleValue);
        when(mek.getWeight()).thenReturn(50.0);
        when(mek.getStaticTechLevel()).thenReturn(SimpleTechLevel.STANDARD);
        when(unit.getEntity()).thenReturn(mek);
    }

    @Test
    void trainingBattlesDoNotBelongToTheContract() {
        Map<SPlayer, AtomicReference<PlayerContract>> contracts = useContracts();
        set("NoDestructionMode", true);

        resolve("Hanse", unit(1, "Hanse", SURVIVED), unit(2, "Romano", DESTROYED));

        verify(hanse, never()).addSupportPoints(anyInt());
        assertEquals(1, contracts.get(hanse).get().battlesLeft());
    }

    /** Turns on campaign months; both players are ready for battle. */
    private void useMonths() {
        campaign.set("UseCampaignMonths", true).set("ForcedDeactivation", true);
        for (SPlayer player : List.of(hanse, romano)) {
            PlayerMonth month = new PlayerMonth();
            month.load("cm:3:false:false");
            when(player.getPlayerMonth()).thenReturn(month);
        }
    }

    @Test
    void playerWhoDisconnectsGetsLessPay() {
        campaign.set("DisconnectionPayPercentage", 50);
        set("BaseAttackerPayCBills", 100);
        set("BaseDefenderPayCBills", 100);

        new ShortResolver().resolveShortAttack(operation, battle, "Hanse", "Romano");

        verify(hanse).addMoney(100);
        verify(romano).addMoney(50);
        verify(battle).changeStatus(ShortOperation.STATUS_FINISHED);
    }

    /** The server resolves all battles with the same resolver, so it must not mix them up. */
    @Test
    void unitOfAMissingPlayerDoesNotGoToTheWinnerOfThePreviousBattle() {
        campaign.set("DisconnectionAddUnitsDestroyed", 0).set("DisconnectionAddUnitsSalvage", 1);
        roll(0);
        SUnit lost = unit(2);
        when(romano.getUnit(2)).thenReturn(lost);
        when(defenders.getUnits()).thenReturn(new Vector<>(List.of(lost)));
        SPlayer victor = campaign.mockPlayer("Victor", davion);
        ShortOperation previous = mock(ShortOperation.class);
        when(previous.getStatus()).thenReturn(ShortOperation.STATUS_FINISHED);
        when(previous.getWinners()).thenReturn(new TreeMap<>(Map.of("victor", victor)));
        ShortResolver resolver = new ShortResolver();
        resolver.resolveShortAttack(operation, previous, "");

        resolver.resolveShortAttack(operation, battle, "Hanse", "Romano");

        verify(victor, never()).addUnit(any(SUnit.class), anyBoolean());
        verify(romano).removeUnit(2, false);
        verify(hanse).addUnit(lost, true);
        verify(battle).changeStatus(ShortOperation.STATUS_FINISHED);
    }

    @Test
    void winningAttackerSalvagesWithTheChanceOfAttackers() {
        roll(50);
        set("BaseAttackerSalvagePercent", 100);
        set("BaseDefenderSalvagePercent", 0);

        resolve("Hanse", unit(1, "Hanse", SURVIVED), unit(2, "Romano", SALVAGE));

        verify(romano).removeUnit(2, false);
    }

    @Test
    void repairOfEveryUnitCostsMoney() {
        roll(49);
        set("BaseAttackerPayCBills", 100);

        resolve("Hanse", unit(1, "Hanse", SURVIVED), unit(2, "Romano", SALVAGE), unit(3, "Romano", SALVAGE));

        verify(hanse).addMoney(100 - 12 - 12);
    }

    @Test
    void bonusForAKillDependsOnTheVictim() {
        set("KillBonusUnitXP", 0);
        set("KillBonusXPforBV", 100);
        set("HousePilotsCheckLevelUp", false);
        when(romano.getUnit(2).getBVForMatch()).thenReturn(800);

        resolve("Hanse", unit(1, "Hanse", SURVIVED, "2"), unit(2, "Romano", DESTROYED));

        verify(hanse.getUnit(1).getPilot()).setExperience(8);
    }

    @ParameterizedTest(name = "{0} wins")
    @CsvSource({ "Hanse, Romano, Beaten", "Romano, Hanse, Repelled" })
    void loserGetsTheFlagsOfTheOwnSide(String winner, String loser, String flag) {
        set("LoserFlags", "Beaten#true#2#$Repelled#true#1#$");

        resolve(winner, unit(1, "Hanse", SURVIVED), unit(2, "Romano", SURVIVED));

        assertEquals(List.of(loser + ": PF|SF|" + flag + "|true|"), flagMessages());
        SPlayer losingPlayer = loser.equals("Hanse") ? hanse : romano;
        verify(losingPlayer).setFlagStatus(flag, true);
        verify(losingPlayer, times(1)).setFlagStatus(anyString(), anyBoolean());
    }

    @Test
    void battleEndsIfAllStolenUnitsAreLost() {
        battle.preCapturedUnits.add(unit(9));

        resolve("Romano", unit(1, "Hanse", SURVIVED), unit(2, "Romano", SURVIVED));

        assertTrue(campaign.messages().contains("romano: You did not manage to recover any of the stolen units!"));
        verify(battle).changeStatus(ShortOperation.STATUS_FINISHED);
    }

    @Test
    void artilleryOfTheLoserOffTheMapIsOverrun() {
        campaign.set("ArtilleryOffBoardOverRun", 100).set("OffBoardChanceOfCapture", 0);
        String offBoardRange = "*20";

        resolve("Hanse", unit(1, "Hanse", SURVIVED), unit(2, "Romano", SURVIVED) + offBoardRange);

        verify(romano).removeUnit(2, false);
    }

    @Test
    void bonusForAKillCountsAlsoIfBothUnitsAreLost() {
        set("KillBonusUnitXP", 0);
        set("KillBonusXPforBV", 100);
        set("HousePilotsCheckLevelUp", false);
        when(hanse.getUnit(1).getBVForMatch()).thenReturn(800);
        SPilot killer = (SPilot) romano.getUnit(2).getPilot();
        doAnswer(call -> when(hanse.getUnit(1)).thenReturn(null)).when(hanse).removeUnit(1, false);

        resolve("Hanse", unit(1, "Hanse", DESTROYED), unit(2, "Romano", DESTROYED, "1"));

        verify(killer).setExperience(8);
    }

    @Test
    void ownerLearnsOnceAboutTheNewPilotOfARecoveredUnit() {
        roll(99);
        SPilot newPilot = liao.getNewPilot(Unit.MEK);
        when(newPilot.getName()).thenReturn("Tormano");
        SUnit recovered = romano.getUnit(2);
        doAnswer(call -> when(recovered.getPilot()).thenReturn(newPilot)).when(recovered).setPilot(newPilot);
        String deadPilot = unit(2, "Romano", SALVAGE).replaceFirst("Romano\\*0", "Romano*6");

        resolve("Hanse", unit(1, "Hanse", SURVIVED), deadPilot);

        String message = messageTo("romano");
        assertEquals(2, message.split("New Pilot: Tormano", -1).length, message);
    }

    @ParameterizedTest
    @CsvSource({"0, 0", "1, 1"})
    void unitWithoutEngineIsScrappedOnlyWithAChance(int chance, int lost) {
        roll(0);
        set("EnginedUnitsScrappedChance", chance);
        BipedMek mek = new BipedMek();
        for (int slot = 0; slot < 3; slot++) {
            CriticalSlot engine = new CriticalSlot(CriticalSlot.TYPE_SYSTEM, Mek.SYSTEM_ENGINE);
            engine.setHit(true);
            mek.setCritical(Mek.LOC_CENTER_TORSO, slot, engine);
        }
        when(romano.getUnit(2).getEntity()).thenReturn(mek);

        resolve("Romano", unit(1, "Hanse", SURVIVED), unit(2, "Romano", SALVAGE));

        verify(romano, times(lost)).removeUnit(2, false);
    }

    @Test
    void playersWithoutPaySeeTheReportAboutBuildings() {
        when(battle.getTotalBuildings()).thenReturn(5);
        when(battle.getMinBuildings()).thenReturn(3);

        resolve("Romano", unit(1, "Hanse", SURVIVED), unit(2, "Romano", SURVIVED), "BL*2");

        assertTrue(messageTo("hanse").contains("You managed to destroy 3 out of 5 facilities!"), messageTo("hanse"));
        assertTrue(messageTo("hanse").contains("You received no pay"), messageTo("hanse"));
    }

    private void set(String name, Object value) {
        settings.setProperty(name, String.valueOf(value));
    }

    /** Sets the result of all random numbers. */
    private void roll(int number) {
        doReturn(number).when(campaign.main()).getRandomNumber(anyInt());
    }

    private void resolve(String winner, String... units) {
        new ShortResolver().resolveShortAttack(operation, battle, winner + "#" + String.join("#", units));
    }

    /** Returns the long message about the battle. */
    private String messageTo(String player) {
        return campaign.messages().stream()
                     .filter(message -> message.startsWith(player + ": ") && message.contains("<br>"))
                     .findFirst().orElse("no message in " + campaign.messages());
    }

    private static String unit(int id, String owner, int removalReason) {
        return unit(id, owner, removalReason, "~");
    }

    /** Makes the part of the report about a Mek without damage, as MegaMek games send it. */
    private static String unit(int id, String owner, int removalReason, String kills) {
        return id + "*" + owner + "*0*" + removalReason + "*" + Unit.MEK + "*" + kills
                     + "*false*20*3*10*10*8*8*0*0*Mek.mtf";
    }

    private static SHouse house(String name) {
        SPilot newPilot = pilot();
        SHouse house = mock(SHouse.class);
        when(house.getName()).thenReturn(name);
        when(house.isConquerable()).thenReturn(true);
        when(house.getColoredNameAsLink()).thenReturn(name);
        when(house.getColoredAbbreviation(anyBoolean())).thenReturn("");
        when(house.getPriceForUnit(anyInt(), anyInt())).thenReturn(200);
        when(house.getNewPilot(anyInt())).thenReturn(newPilot);
        when(house.getConfig(anyString())).thenReturn("");
        return house;
    }

    private static SArmy army(SPlayer player, int id) {
        String name = player.getName();
        SArmy army = mock(SArmy.class);
        when(army.getID()).thenReturn(id);
        when(army.getPlayerName()).thenReturn(name);
        when(army.getBV()).thenReturn(1500);
        when(army.getUnits()).thenReturn(new Vector<>());
        when(player.getArmy(id)).thenReturn(army);
        when(player.getArmies()).thenReturn(new Vector<>(List.of(army)));
        when(player.getColoredName()).thenReturn(name);
        return army;
    }

    private static SUnit addUnit(SPlayer player, int id) {
        SUnit unit = unit(id);
        when(player.getUnit(id)).thenReturn(unit);
        return unit;
    }

    private static SUnit unit(int id) {
        SPilot pilot = pilot();
        SUnit unit = mock(SUnit.class);
        when(unit.getId()).thenReturn(id);
        when(unit.getType()).thenReturn(Unit.MEK);
        when(unit.getModelName()).thenReturn("Mek " + id);
        when(unit.getUnitFilename()).thenReturn("Mek.mtf");
        when(unit.getBV()).thenReturn(1500);
        when(unit.getBVForMatch()).thenReturn(1500);
        when(unit.getEntity()).thenReturn(new BipedMek());
        when(unit.getPilot()).thenReturn(pilot);
        when(unit.isSinglePilotUnit()).thenReturn(true);
        return unit;
    }

    private static SPilot pilot() {
        SPilot pilot = mock(SPilot.class, RETURNS_DEEP_STUBS);
        when(pilot.getName()).thenReturn("Pilot");
        return pilot;
    }
}
