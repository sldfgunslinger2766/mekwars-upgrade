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

package mekwars.server.campaign.chaos;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.util.HashMap;
import java.util.Map;
import java.util.Properties;
import java.util.Vector;

import mekwars.common.campaign.operations.DefaultOperation;
import mekwars.common.campaign.operations.Operation;
import mekwars.common.chaos.BattleRules.Outcome;
import mekwars.server.campaign.SHouse;
import mekwars.server.campaign.SPlayer;
import mekwars.server.campaign.TestCampaign;
import mekwars.server.campaign.months.PlayerMonth;
import mekwars.server.campaign.operations.ShortOperation;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/** Tests how players pay warchest points for battles, and get them back. */
class BattlePointsTest {
    private static final int START = 1000;
    private static final Outcome VICTORY = new Outcome(true, 1000, 0, 1000, 0, false);

    private final Properties values = new Properties();
    private final Operation raid = new Operation("Raid", new DefaultOperation(), values);
    private final PlayerPoints points = new PlayerPoints();
    private TestCampaign campaign;
    private SPlayer hanse;

    @BeforeEach
    void createPlayer() {
        campaign = new TestCampaign().set("CampaignSystem", "ChaosCampaign");
        hanse = campaign.mockPlayer("Hanse", mock(SHouse.class));
        when(hanse.getPoints()).thenReturn(points);
        when(hanse.getUnits()).thenReturn(new Vector<>());
        when(hanse.getPlayerMonth()).thenReturn(new PlayerMonth());
        when(hanse.getWarchestPoints()).thenAnswer(call -> points.getWarchestPoints(START));
        when(hanse.addWarchestPoints(anyInt()))
              .thenAnswer(call -> points.addWarchestPoints(call.getArgument(0), START));
    }

    @AfterEach
    void restoreCampaign() {
        campaign.close();
    }

    private static ShortOperation battle(int id) {
        Map<String, Integer> payments = new HashMap<>();
        ShortOperation battle = mock(ShortOperation.class);
        when(battle.getShortID()).thenReturn(id);
        when(battle.getWarchestPayments()).thenReturn(payments);
        return battle;
    }

    private void assertPoints(int warchestPoints, int deposit) {
        assertEquals(warchestPoints, points.getWarchestPoints(START));
        assertEquals(deposit, points.getBattleDeposit());
    }

    @Test
    void aCancelledBattleReturnsExactlyWhatWasPaid() {
        ShortOperation battle = battle(1);
        BattlePoints.pay(hanse, battle, raid, true);
        assertPoints(800, 200);

        campaign.set("ChaosBattleCost", 900);
        BattlePoints.refundAll(battle);
        BattlePoints.refundAll(battle);

        assertPoints(START, 0);
    }

    @Test
    void nobodyGetsMoreBackThanTheyHad() {
        campaign.set("ChaosAllowDebt", false);
        points.addWarchestPoints(-850, START);
        ShortOperation battle = battle(1);

        assertFalse(BattlePoints.canAttack(hanse, raid));
        BattlePoints.pay(hanse, battle, raid, true);
        assertPoints(0, 150);
        BattlePoints.refund(hanse, battle);

        assertPoints(150, 0);
    }

    @Test
    void thePaymentOfAnotherBattleStays() {
        ShortOperation first = battle(1);
        ShortOperation second = battle(2);
        BattlePoints.pay(hanse, first, raid, true);
        campaign.set("ChaosBattleCost", 300);
        BattlePoints.pay(hanse, second, raid, false);
        assertPoints(500, 500);

        BattlePoints.refund(hanse, first);

        assertPoints(700, 300);
    }

    @Test
    void aDefenderCanUseThePaymentOfTheirOwnAttack() {
        campaign.set("ChaosAllowDebt", false);
        campaign.set("ChaosBattleCost", 600);
        BattlePoints.pay(hanse, battle(1), raid, true);

        assertFalse(BattlePoints.canAttack(hanse, raid));
        assertTrue(BattlePoints.canJoin(hanse, raid));
        values.setProperty("TeamOperation", "true");
        assertFalse(BattlePoints.canJoin(hanse, raid));
    }

    @Test
    void aRestartOfTheServerReturnsThePayment() {
        BattlePoints.pay(hanse, battle(1), raid, true);
        String saved = points.toSaveText();
        points.load("wc:1:1:0:0:-:0");
        points.load(saved);
        assertPoints(800, 200);

        ShortOperation running = battle(1);
        when(campaign.operations().getShortOpForPlayer(hanse)).thenReturn(running);
        BattlePoints.returnLostPayment(hanse);
        assertPoints(800, 200);

        when(campaign.operations().getShortOpForPlayer(hanse)).thenReturn(null);
        BattlePoints.returnLostPayment(hanse);
        BattlePoints.returnLostPayment(hanse);
        assertPoints(START, 0);
    }

    @Test
    void pointsSavedBeforeBattlesCostAnythingStillLoad() {
        points.load("wc:7:300:2:150:m3:40");

        assertEquals(7, points.getSupportPoints(0));
        assertPoints(300, 0);
    }

    @Test
    void aBattleWithAResultKeepsThePaymentAndPaysTheRewards() {
        ShortOperation battle = battle(1);
        BattlePoints.pay(hanse, battle, raid, true);

        String text = BattlePoints.reward(hanse, battle, raid, new Outcome(true, 1000, 0, 1000, 0, false), 100);

        assertEquals("You earned 200 WP (victory 100, own units kept 100).", text);
        assertPoints(START, 0);
        // a staff member who cancels it afterwards returns nothing
        BattlePoints.refundAll(battle);
        assertPoints(START, 0);
    }

    @Test
    void battlesAgainstBotsPayTheirShare() {
        campaign.set("ChaosBotRewardPercent", 50);
        ShortOperation battle = battle(1);
        when(battle.isBotBattle()).thenReturn(true);

        BattlePoints.reward(hanse, battle, raid, new Outcome(true, 1000, 0, 1000, 1000, false), 100);

        assertPoints(START + 150, 0);
    }

    @Test
    void aBattleOnAFrontCostsWhatItsTrackCosts() {
        ShortOperation battle = battle(1);
        BattlePoints.payTrack(hanse, battle, raid, 400);
        assertPoints(600, 400);
        BattlePoints.refundAll(battle);
        assertPoints(START, 0);

        assertTrue(BattlePoints.getTrackRefusal(hanse, raid, 1000).isEmpty());
        campaign.set("ChaosAllowDebt", false);
        assertTrue(BattlePoints.getTrackRefusal(hanse, raid, 1001).orElseThrow().contains("The track costs"));
        campaign.set("ChaosAllowDebt", true);
        assertTrue(BattlePoints.getTrackRefusal(hanse, raid, 1001).isEmpty());

        values.setProperty("NoDestructionMode", "true");
        assertEquals(0, BattlePoints.getTrackCost(raid, 400));
        values.setProperty("NoDestructionMode", "false");
        campaign.set("CampaignSystem", "Classic");
        assertEquals(0, BattlePoints.getTrackCost(raid, 400));
    }

    @Test
    void battlesWithoutDestructionAreFree() {
        values.setProperty("NoDestructionMode", "true");
        points.addWarchestPoints(-START, START);

        assertTrue(BattlePoints.canAttack(hanse, raid));
        BattlePoints.pay(hanse, battle(1), raid, true);

        assertPoints(0, 0);
    }

    @Test
    void defendersKnowTheCostBeforehand() {
        campaign.set("ChaosBattleCost", 600).set("ChaosBothSidesPay", true);
        assertEquals("<br>This battle costs you 600 WP. You have 1,000 WP.", BattlePoints.describeCost(hanse, raid));
        assertEquals("|WP=600", BattlePoints.getCostMessage(raid));

        campaign.set("ChaosBothSidesPay", false);
        assertEquals("", BattlePoints.describeCost(hanse, raid));
        assertEquals("", BattlePoints.getCostMessage(raid));

        values.setProperty("TeamOperation", "true");
        assertEquals("|WPMAX=600", BattlePoints.getCostMessage(raid));
        assertTrue(BattlePoints.describeCost(hanse, raid).contains("up to 600 WP"));

        campaign.set("CampaignSystem", "Classic");
        assertEquals("", BattlePoints.getCostMessage(raid));
    }

    @Test
    void classicCampaignsKeepTheirCosts() {
        values.setProperty("AttackerCostMoney", "30");
        assertEquals(0, BattlePoints.getClassicCost(raid, "AttackerCostMoney"));

        campaign.set("CampaignSystem", "Classic");
        assertEquals(30, BattlePoints.getClassicCost(raid, "AttackerCostMoney"));
        assertTrue(BattlePoints.canAttack(hanse, raid));
        BattlePoints.pay(hanse, battle(1), raid, true);
        assertFalse(points.isUsed());
    }

    @Test
    void aBattleOnDebtCanBeCancelled() {
        points.addWarchestPoints(-950, START);
        assertTrue(BattlePoints.canAttack(hanse, raid));
        ShortOperation battle = battle(1);
        BattlePoints.pay(hanse, battle, raid, true);
        assertPoints(-150, 200);
        assertTrue(campaign.messages().getLast().contains("owe 150 WP"), campaign.messages().toString());

        PlayerPoints loaded = new PlayerPoints();
        loaded.load(points.toSaveText());
        assertEquals(-150, loaded.getWarchestPoints(START));

        BattlePoints.refund(hanse, battle);
        assertPoints(50, 0);
        assertTrue(BattlePoints.canAttack(hanse, raid));
    }

    @Test
    void oneWarchestPointOfDebtIsNotANewPlayer() {
        points.load("wc:5:-1:0:0:-:0:0:1:0:false");
        assertPoints(-1, 0);
        points.load("wc:5:-1:0:0:-:0:0");
        assertPoints(START, 0);
        PlayerPoints unused = new PlayerPoints();
        unused.load(new PlayerPoints().toSaveText());
        assertFalse(unused.isUsed());
    }

    @Test
    void rewardsPayTheDebtOffButNoSecondBattleInARowIsPossible() {
        points.addWarchestPoints(-START, START);
        fight(new Outcome(false, 1000, 900, 1000, 0, false));
        assertPoints(-200, 0);
        assertFalse(BattlePoints.canAttack(hanse, raid));
        assertFalse(BattlePoints.canJoin(hanse, raid));
        assertTrue(BattlePoints.getRefusal("cannotJoin").contains("at most 1."));

        campaign.set("ChaosDebtBattles", 2);
        assertTrue(BattlePoints.canAttack(hanse, raid));
        fight(VICTORY);
        assertPoints(-200, 0);
        assertFalse(BattlePoints.canAttack(hanse, raid));

        points.addWarchestPoints(500, START);
        fight(VICTORY);
        assertPoints(300, 0);
        campaign.set("ChaosDebtBattles", 1);
        points.addWarchestPoints(-300, START);
        assertTrue(BattlePoints.canAttack(hanse, raid));
    }

    @Test
    void nothingElseLeadsToDebt() {
        assertEquals(-START, points.addWarchestPoints(-5000, START));
        BattlePoints.pay(hanse, battle(1), raid, true);
        assertEquals(0, points.addWarchestPoints(-5000, START));
        assertPoints(-200, 200);
    }

    @Test
    void afterSittingOutInDebtTheNextBattlePaysHalf() {
        points.addWarchestPoints(-START, START);
        fight(new Outcome(false, 1000, 900, 1000, 0, false));
        campaign.set("ChaosDebtSkipOnce", true);
        assertTrue(BattlePoints.getSkipRefusal(hanse).isEmpty());

        BattlePoints.noteSkip(hanse);
        points.load(points.toSaveText());

        assertTrue(BattlePoints.canAttack(hanse, raid));
        fight(VICTORY);
        assertPoints(-300, 0);
        assertTrue(BattlePoints.getSkipRefusal(hanse).isPresent());
        points.addWarchestPoints(600, START);
        fight(VICTORY);
        assertPoints(300, 0);
        assertTrue(BattlePoints.getSkipRefusal(hanse).isEmpty());
    }

    @Test
    void sittingOutWithoutDebtCostsNothing() {
        BattlePoints.noteSkip(hanse);
        fight(VICTORY);
        assertPoints(START, 0);

        campaign.set("ChaosDebtSkipOnly", true);
        assertTrue(BattlePoints.getSkipRefusal(hanse).isPresent());
        campaign.set("CampaignSystem", "Classic");
        assertTrue(BattlePoints.getSkipRefusal(hanse).isEmpty());
    }

    @Test
    void theOperatorCanForbidRepairsAndSalesInDebt() {
        points.load("wc:5:-100:0:0:-:0:0:1:0:false");
        assertFalse(BattlePoints.isRepairForbidden(hanse));
        assertFalse(BattlePoints.isSaleForbidden(hanse, true));

        campaign.set("ChaosDebtRepairs", false).set("ChaosDebtSellDamaged", false).set("UseCampaignMonths", true);
        assertTrue(BattlePoints.isRepairForbidden(hanse));
        assertTrue(BattlePoints.isSaleForbidden(hanse, true));
        assertFalse(BattlePoints.isSaleForbidden(hanse, false));

        PlayerMonth skipped = new PlayerMonth();
        skipped.load("cm:3:true:true:0:0:0:0:0:STANDARD");
        when(hanse.getPlayerMonth()).thenReturn(skipped);
        assertFalse(BattlePoints.isRepairForbidden(hanse));

        points.addWarchestPoints(100, START);
        when(hanse.getPlayerMonth()).thenReturn(new PlayerMonth());
        assertFalse(BattlePoints.isRepairForbidden(hanse));
        assertFalse(BattlePoints.isSaleForbidden(hanse, true));
    }

    private void fight(Outcome outcome) {
        ShortOperation battle = battle(1);
        BattlePoints.pay(hanse, battle, raid, true);
        BattlePoints.reward(hanse, battle, raid, outcome, 100);
    }
}
