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

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Properties;
import java.util.TreeMap;

import mekwars.common.campaign.operations.DefaultOperation;
import mekwars.common.campaign.operations.Operation;
import mekwars.server.campaign.ImmunityThread;
import mekwars.server.campaign.NewbieHouse;
import mekwars.server.campaign.SHouse;
import mekwars.server.campaign.SPlanet;
import mekwars.server.campaign.SPlayer;
import mekwars.server.campaign.SUnit;
import mekwars.server.campaign.TestCampaign;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

/** Tests what happens around battles: scrapping, disconnections, immunity, and the unfinished long operations. */
class OperationThreadsTest {
    private final SHouse house = mock(SHouse.class);
    private TestCampaign campaign;
    private SPlayer hanse;

    @BeforeEach
    void createPlayer() {
        campaign = new TestCampaign().set("TimeToSelectSalvage", 0);
        hanse = campaign.mockPlayer("Hanse", house);
        when(hanse.getColoredName()).thenReturn("Hanse");
        when(hanse.getDutyStatus()).thenReturn(SPlayer.STATUS_RESERVE);
    }

    @AfterEach
    void restoreCampaign() {
        campaign.close();
    }

    @Test
    void scrapIsWorthNoMoreThanTheMaximum() {
        OpsScrapThread thread = new OpsScrapThread("Hanse");
        SUnit cheap = unit(1);
        SUnit expensive = unit(2);
        thread.addScrappableUnit(1, 30);
        thread.addScrappableUnit(2, 200);
        thread.setMaxPayment(100);

        thread.scrapUnit(1);

        verify(expensive).setScrappableFor(70);
        thread.scrapUnit(99);
        assertEquals(1, campaign.messages().size());

        thread.stopScrap();
        verify(expensive).setScrappableFor(-1);
        assertTrue(thread.isFinished());
        assertDoesNotThrow(() -> thread.scrapUnit(cheap.getId()));
    }

    @Test
    void defendersSeeTheWarchestPointsOfABattle() {
        campaign.set("CampaignSystem", "ChaosCampaign").set("ChaosBattleCost", 600).set("ChaosBothSidesPay", true);
        Operation raid = new Operation("Raid", new DefaultOperation(), new Properties());
        when(campaign.operations().getOperation("Raid")).thenReturn(raid);
        when(hanse.getWarchestPoints()).thenReturn(700);
        OpsChickenThread thread = new OpsChickenThread(hanse, 7, "Raid", "Attack!");

        assertTrue(thread.generateAttackLinks().contains("This battle costs you 600 WP. You have 700 WP."));
        assertEquals("CC|AT|7|-1|WP=600", thread.generateAttackDialogCall());

        campaign.set("CampaignSystem", "Classic");
        assertFalse(thread.generateAttackLinks().contains("WP"));
        assertEquals("CC|AT|7|-1", thread.generateAttackDialogCall());
    }

    @Test
    void disconnectionNeedsTwoPlayers() {
        assertThrows(NullPointerException.class, () -> new OpsDisconnectionThread(1, "Theodore", null, 0));
        assertThrows(NullPointerException.class, () -> new OpsDisconnectionThread(1, "null", "Hanse", 0));

        OpsDisconnectionThread thread = new OpsDisconnectionThread(1, "Theodore", "Hanse", 0);
        assertFalse(thread.playerHasReturned());
        thread.playerReturned(true, 65_000);
        assertTrue(thread.playerHasReturned());
        assertEquals(List.of("Theodore: Hanse returned. He was offline for 1 min, 5 sec."), campaign.messages());
    }

    @ParameterizedTest
    @CsvSource({ "1, false", "2, true", "3, true" })
    @Timeout(30)
    void freeForAllBeginsWithTheMinimumOfPlayers(int defenders, boolean begins) throws InterruptedException {
        Operation operation = mock(Operation.class);
        when(operation.getBooleanValue("FreeForAllOperation")).thenReturn(true);
        when(operation.getIntValue("MinNumberOfPlayers")).thenReturn(3);
        when(operation.getIntValue("TimeToNondefensePenalty")).thenReturn(1);
        when(campaign.operations().getOperation("Brawl")).thenReturn(operation);
        ShortOperation battle = mock(ShortOperation.class);
        when(battle.getAttackers()).thenReturn(players(1));
        when(battle.getDefenders()).thenReturn(players(defenders));
        when(campaign.operations().getRunningOps()).thenReturn(new TreeMap<>(Map.of(7, battle)));

        OpsChickenThread thread = new OpsChickenThread(hanse, 7, "Brawl", "");
        thread.start();
        thread.join();

        verify(battle, times(begins ? 1 : 0)).changeStatus(ShortOperation.STATUS_IN_PROGRESS);
        verify(campaign.operations(), times(begins ? 0 : 1))
              .terminateOperation(battle, OperationManager.TERM_NO_POSSIBLE_DEFENDERS, null);
    }

    private static TreeMap<String, Integer> players(int count) {
        TreeMap<String, Integer> players = new TreeMap<>();
        for (int i = 0; i < count; i++) {
            players.put("Player " + i, 1);
        }
        return players;
    }

    @Test
    void playersAreImmuneAfterABattle() {
        ImmunityThread thread = new ImmunityThread();
        campaign.set("ImmunityTime", 0);
        thread.addImmunePlayer(hanse);
        assertFalse(thread.isImmune(hanse));

        campaign.set("ImmunityTime", 60);
        thread.addImmunePlayer(hanse);
        assertTrue(thread.isImmune(hanse));
        thread.removeImmunity(hanse);
        assertFalse(thread.isImmune(hanse));

        SPlayer bot = campaign.mockPlayer("[Bot] Davion", house);
        thread.addImmunePlayer(bot);
        assertFalse(thread.isImmune(bot));
    }

    @Test
    void newPlayersMayResetTheirUnitsWhileImmune() {
        campaign.set("ImmunityTime", 60).set("NumResetsWhileImmune", 2);
        NewbieHouse training = mock(NewbieHouse.class);
        when(training.isNewbieHouse()).thenReturn(true);
        when(hanse.getMyHouse()).thenReturn(training);
        ImmunityThread thread = new ImmunityThread();

        thread.addImmunePlayer(hanse);
        verify(training).addResetPlayer(hanse, 2);
        thread.removeImmunity(hanse);
        verify(training).removeResetPlayer(hanse);
    }

    @Test
    void longOperationNeedsMoney() {
        OperationManager manager = mock(OperationManager.class);
        LongValidator validator = new LongValidator(manager);
        Properties values = new Properties();
        values.setProperty("LHouseLaunchMoney", "10");
        values.setProperty("LPlayerLaunchMoney", "5");
        values.setProperty("LPlayerLaunchExp", "7");
        Operation operation = new Operation("War", new DefaultOperation(), values);
        SPlanet planet = mock(SPlanet.class);
        when(house.getMoney()).thenReturn(10);
        when(hanse.getMoney()).thenReturn(4);
        when(hanse.getExperience()).thenReturn(7);

        assertEquals(List.of(LongValidator.LFAILS_PLAYERMONEY),
              validator.validateLongOp(hanse, house, planet, operation));
        assertTrue(validator.failuresToString(new ArrayList<>(List.of(LongValidator.LFAILS_PLAYERMONEY)))
              .contains("your funds are insufficient"));

        when(manager.hasLongOnPlanet(any(), any())).thenReturn(true);
        assertEquals(List.of(LongValidator.LFAILS_ALREADYTARGETTED),
              validator.validateLongOp(hanse, house, planet, operation));
    }

    // The next tests show errors in the program. They expect the right behavior and are to be enabled with the fix.

    @Test
    void allScrapTogetherIsWorthNoMoreThanTheMaximum() {
        OpsScrapThread thread = new OpsScrapThread("Hanse");
        for (int id = 1; id <= 3; id++) {
            unit(id);
            thread.addScrappableUnit(id, 40);
        }
        thread.setMaxPayment(100);

        thread.scrapUnit(1);
        thread.scrapUnit(2);

        verify(hanse.getUnit(3)).setScrappableFor(20);
    }

    @Test
    void allReasonsAreNamed() {
        String text = new LongValidator(mock(OperationManager.class)).failuresToString(
              new ArrayList<>(List.of(LongValidator.LFAILS_PLAYERMONEY, LongValidator.LFAILS_RANGE)));

        assertTrue(text.contains("your funds are insufficient"), text);
        assertTrue(text.contains("out of range"), text);
    }

    @Test
    void battlesCanBeAddedToALongOperation() {
        LongOperation war = new LongOperation("War", mock(SPlanet.class), 1, house, house, 3);
        war.setStatus(LongOperation.STATUS_OPINPROGRESS);
        ShortOperation battle = mock(ShortOperation.class);

        assertDoesNotThrow(() -> war.addShortOp(battle));
        assertEquals(List.of(battle), war.getActiveShortops());
    }

    private SUnit unit(int id) {
        SUnit unit = mock(SUnit.class);
        when(unit.getId()).thenReturn(id);
        when(hanse.getUnit(id)).thenReturn(unit);
        return unit;
    }
}
