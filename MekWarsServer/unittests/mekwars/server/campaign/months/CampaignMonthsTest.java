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

package mekwars.server.campaign.months;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.List;
import java.util.StringTokenizer;
import java.util.Vector;

import megamek.common.CriticalSlot;
import megamek.common.units.Entity;
import megamek.common.units.Mek;
import mekwars.common.util.UnitUtils;
import mekwars.server.campaign.SHouse;
import mekwars.server.campaign.SPlayer;
import mekwars.server.campaign.SUnit;
import mekwars.server.campaign.TestCampaign;
import mekwars.server.campaign.chaos.PlayerPoints;
import mekwars.server.campaign.commands.EndMonthCommand;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

/** Tests the campaign months of a player: downtime, being ready for battle, and what is possible in each. */
class CampaignMonthsTest {
    private final TestCampaign campaign = new TestCampaign().set("UseCampaignMonths", true)
                                              .set("AllowSittingOut", true);
    private final PlayerMonth month = new PlayerMonth();
    private SPlayer hanse;

    @BeforeEach
    void createPlayer() {
        hanse = campaign.mockPlayer("Hanse", mock(SHouse.class));
        when(hanse.getPlayerMonth()).thenReturn(month);
        when(hanse.getDutyStatus()).thenReturn(SPlayer.STATUS_RESERVE);
    }

    @AfterEach
    void restoreCampaign() {
        campaign.close();
    }

    private boolean isRefused(String command, String... arguments) {
        return CampaignMonths.getRefusal(command, List.of(arguments), "Hanse").isPresent();
    }

    private void assertLastText(String part) {
        String text = campaign.messages().stream().filter(message -> message.contains("AM:")).reduce((a, b) -> b)
                            .orElse("no message");
        assertTrue(text.contains(part), text);
    }

    @Test
    void newPlayersPrepareInMonthOneAndFightInMonthTwo() {
        assertTrue(month.isDowntime());
        assertEquals(1, month.getNumber());
        assertFalse(isRefused("SELL"));
        assertTrue(isRefused("ACTIVATE"));
        assertFalse(CampaignMonths.isReadyForBattle(hanse));

        CampaignMonths.advance(hanse);

        assertEquals(2, month.getNumber());
        assertTrue(CampaignMonths.isReadyForBattle(hanse));
        assertFalse(isRefused("ACTIVATE"));
        assertTrue(isRefused("sell"));
        assertTrue(campaign.messages().contains("Hanse: PL|SCM|2#false#true#1#false#STANDARD"), campaign.messages().toString());
        verify(hanse).setSave();
    }

    @Test
    void monthsCannotBeCollected() {
        CampaignMonths.advance(hanse);
        CampaignMonths.advance(hanse);

        assertEquals(2, month.getNumber());
        assertLastText("already in month 2");
    }

    @Test
    void battleOpensADowntimeInTheSameMonth() {
        CampaignMonths.advance(hanse);

        assertTrue(CampaignMonths.endBattle(hanse, false, CampaignMonths.rollRepairTime()));

        assertTrue(month.isDowntime());
        assertEquals(2, month.getNumber());
        assertLastText("advance to month 3");
    }

    @Test
    void botsAndBattlesWithoutEffectsHaveNoDowntime() {
        CampaignMonths.advance(hanse);
        assertFalse(CampaignMonths.endBattle(hanse, true, CampaignMonths.rollRepairTime()));
        assertFalse(month.isDowntime());

        assertFalse(CampaignMonths.endBattle(campaign.mockPlayer("[Bot] Davion", mock(SHouse.class)), false, CampaignMonths.rollRepairTime()));
    }

    @Test
    void sittingOutIsPossibleOnceBetweenTwoBattles() {
        CampaignMonths.sitOut(hanse);
        assertLastText("already have a downtime");

        CampaignMonths.advance(hanse);
        CampaignMonths.sitOut(hanse);
        assertTrue(month.isDowntime());
        CampaignMonths.advance(hanse);
        CampaignMonths.sitOut(hanse);
        assertFalse(month.isDowntime());
        assertLastText("already sat out");

        CampaignMonths.endBattle(hanse, false, CampaignMonths.rollRepairTime());
        CampaignMonths.advance(hanse);
        CampaignMonths.sitOut(hanse);
        assertTrue(month.isDowntime());
    }

    @ParameterizedTest
    @ValueSource(ints = { SPlayer.STATUS_ACTIVE, SPlayer.STATUS_FIGHTING, SPlayer.STATUS_LOGGED_OUT })
    void sittingOutNeedsReserve(int status) {
        CampaignMonths.advance(hanse);
        when(hanse.getDutyStatus()).thenReturn(status);

        CampaignMonths.sitOut(hanse);

        assertFalse(month.isDowntime());
    }

    @Test
    void sittingOutInDebtHasItsOwnRules() {
        PlayerPoints points = new PlayerPoints();
        points.load("wc:5:-100:0:0:-:0:0:1:0:false");
        when(hanse.getPoints()).thenReturn(points);
        when(hanse.getUnits()).thenReturn(new Vector<>());
        SHouse davion = mock(SHouse.class);
        when(hanse.getMyHouse()).thenReturn(davion);
        campaign.set("CampaignSystem", "ChaosCampaign").set("ChaosDebtSkipOnly", true);
        CampaignMonths.advance(hanse);
        CampaignMonths.sitOut(hanse);
        assertFalse(month.isDowntime());
        assertTrue(campaign.messages().getLast().contains("less than 0 WP"), campaign.messages().toString());

        when(hanse.getWarchestPoints()).thenReturn(-100);
        CampaignMonths.sitOut(hanse);
        assertTrue(month.isDowntime());
        assertTrue(campaign.messages().stream().anyMatch(text -> text.contains("pays only 50%")));
    }

    @Test
    void operatorCanForbidSittingOut() {
        campaign.set("AllowSittingOut", false);
        CampaignMonths.advance(hanse);

        CampaignMonths.sitOut(hanse);

        assertFalse(month.isDowntime());
        assertLastText("not allowed");
        assertTrue(campaign.messages().contains("Hanse: PL|SCM|2#false#false#1#false#STANDARD"), campaign.messages().toString());
    }

    @Test
    void withoutTheSettingEverythingIsPossible() {
        campaign.set("UseCampaignMonths", false);

        assertFalse(isRefused("ACTIVATE"));
        assertFalse(isRefused("SELL"));
        assertTrue(CampaignMonths.isReadyForBattle(hanse));
        assertFalse(CampaignMonths.endBattle(hanse, false, CampaignMonths.rollRepairTime()));
        CampaignMonths.sendMonth(hanse);
        assertEquals(List.of(), campaign.messages());

        CampaignMonths.advance(hanse);
        CampaignMonths.sitOut(hanse);
        CampaignMonths.describe(hanse);
        assertEquals(1, month.getNumber());
        verify(hanse, never()).setSave();
    }

    @Test
    void descriptionFitsTheState() {
        CampaignMonths.describe(hanse);
        assertLastText("Month 1, downtime");
        CampaignMonths.advance(hanse);
        CampaignMonths.describe(hanse);
        assertLastText("sit out");
    }

    @Test
    void otherCommandsAndUnknownSendersAreNotRefused() {
        assertFalse(isRefused("MAIL"));
        CampaignMonths.advance(hanse);
        assertFalse(isRefused("MAIL"));
        assertTrue(CampaignMonths.getRefusal("SELL", List.of(), "[Dedicated] Host").isEmpty());
    }

    @Test
    void savedMonthIsRead() {
        PlayerMonth saved = new PlayerMonth();
        saved.advance(1);
        saved.sitOut();

        month.load(saved.toSaveText());

        assertTrue(PlayerMonth.isSaveText(saved.toSaveText()));
        assertEquals(2, month.getNumber());
        assertTrue(month.isDowntime());
        assertTrue(month.hasSatOut());
    }

    @ParameterizedTest
    @ValueSource(strings = { "cm:", "cm:x:true:true", "cm:0:false:false", "cm:5", "cm:5:false",
                             "cm:5:false:false:0:1:0:0:1", "cm:5:false:false:0:1:0:x:1", "cm:5:false:false:0:1:0:1:1:SLOW",
                             "cm:5:true:false:0:1:0:2:0" })
    void damagedMonthChangesNothing(String text) {
        assertDoesNotThrow(() -> month.load(text));

        assertEquals(1, month.getNumber());
        assertTrue(month.isDowntime());
    }

    @Test
    void secondOfTwoBattlesOpensTheDowntime() {
        startMonthWithBattles(2);
        assertEquals(2, month.getBattlesLeft());

        assertTrue(CampaignMonths.endBattle(hanse, false, CampaignMonths.rollRepairTime()));
        assertTrue(month.isPause());
        assertFalse(month.isDowntime());
        assertEquals(1, month.getBattlesLeft());
        assertLastText("Battles left in this month: 1");
        assertTrue(campaign.messages().contains("Hanse: PL|SCM|2#false#false#1#true#STANDARD"), campaign.messages().toString());
        assertTrue(CampaignMonths.isReadyForBattle(hanse));
        assertFalse(isRefused("ACTIVATE"));

        assertTrue(CampaignMonths.endBattle(hanse, false, CampaignMonths.rollRepairTime()));
        assertTrue(month.isDowntime());
        assertFalse(month.isPause());
        assertEquals(0, month.getBattlesLeft());

        CampaignMonths.advance(hanse);
        assertEquals(3, month.getNumber());
        assertEquals(2, month.getBattlesLeft());
        assertFalse(month.isPause());
    }

    @Test
    void trainingBattlesDoNotCount() {
        startMonthWithBattles(2);

        assertFalse(CampaignMonths.endBattle(hanse, true, CampaignMonths.rollRepairTime()));

        assertEquals(2, month.getBattlesLeft());
        assertFalse(month.isPause());
    }

    @Test
    void monthWithoutBattlesIsADowntime() {
        startMonthWithBattles(0);

        assertEquals(2, month.getNumber());
        assertTrue(month.isDowntime());
        assertFalse(month.hasSatOut());
        assertTrue(isRefused("ACTIVATE"));
        assertFalse(isRefused("SELL"));
        assertLastText("it has no battle");

        startMonthWithBattles(1);
        assertEquals(3, month.getNumber());
        assertFalse(month.isDowntime());
    }

    @ParameterizedTest
    @ValueSource(strings = { "", "x", "-1", "11" })
    void impossibleNumberOfBattlesIsOne(String battles) {
        campaign.set("BattlesPerMonth", battles);

        assertEquals(1, CampaignMonths.getBattlesPerMonth(hanse));
    }

    @Test
    void lowerNumberCountsAfterTheNextBattle() {
        startMonthWithBattles(3);
        campaign.set("BattlesPerMonth", 1);
        assertEquals(3, month.getBattlesLeft());

        CampaignMonths.endBattle(hanse, false, CampaignMonths.rollRepairTime());

        assertTrue(month.isDowntime());
    }

    @Test
    void higherNumberCountsFromTheNextMonth() {
        startMonthWithBattles(1);
        campaign.set("BattlesPerMonth", 3);

        CampaignMonths.endBattle(hanse, false, CampaignMonths.rollRepairTime());

        assertTrue(month.isDowntime());
    }

    @Test
    void onlyAmmunitionAndArmorArePossibleInAPause() {
        startMonthWithBattles(2);
        assertTrue(isRefused("RELOADALLAMMO", "5"));
        CampaignMonths.endBattle(hanse, false, CampaignMonths.rollRepairTime());

        for (String command : List.of("ReloadAllAmmo", "SETUNITAMMO", "SETUNITAMMOBYCRIT")) {
            assertFalse(isRefused(command, "5"), command);
        }
        for (String command : List.of("REPOD", "SALVAGEUNIT", "BUYPARTS", "SELL", "HIRETECHS", "PROMOTEPILOT",
              "EXCHANGEPOINTS", "REPAIRUNIT", "SIMPLEREPAIR")) {
            assertTrue(isRefused(command), command);
        }
        assertLastRefusal("end the month");

        String front = String.valueOf(UnitUtils.LOC_FRONT_ARMOR);
        assertFalse(isRefused("REPAIRUNIT", "5", "1", front, "true", "0"));
        assertFalse(isRefused("REPAIRUNIT", "5", "1", String.valueOf(UnitUtils.LOC_REAR_ARMOR), "true", "0"));
        assertTrue(isRefused("REPAIRUNIT", "5", "1", String.valueOf(UnitUtils.LOC_INTERNAL_ARMOR), "true", "0"));
        assertTrue(isRefused("REPAIRUNIT", "5", "1", "2", "false", "0"));

        when(hanse.getDutyStatus()).thenReturn(SPlayer.STATUS_ACTIVE);
        assertTrue(isRefused("REPAIRUNIT", "5", "1", front, "true", "0"));
        assertTrue(isRefused("RELOADALLAMMO", "5"));
    }

    @Test
    void completeRepairNeedsAUnitWithOnlyArmorDamage() {
        startMonthWithBattles(2);
        CampaignMonths.endBattle(hanse, false, CampaignMonths.rollRepairTime());
        Entity entity = mock(Mek.class);
        SUnit unit = mock(SUnit.class);
        when(unit.getEntity()).thenReturn(entity);
        when(hanse.getUnit(5)).thenReturn(unit);
        when(entity.getTotalOInternal()).thenReturn(50);

        when(entity.getTotalInternal()).thenReturn(50);
        assertFalse(isRefused("SIMPLEREPAIR", "5", "0"));
        assertTrue(isRefused("SIMPLEREPAIR", "6", "0"));

        when(entity.getTotalInternal()).thenReturn(49);
        assertTrue(isRefused("SIMPLEREPAIR", "5", "0"));

        CriticalSlot slot = mock(CriticalSlot.class);
        when(slot.isDamaged()).thenReturn(true);
        when(entity.getTotalInternal()).thenReturn(50);
        when(entity.locations()).thenReturn(1);
        when(entity.getNumberOfCriticalSlots(0)).thenReturn(1);
        when(entity.getCritical(0, 0)).thenReturn(slot);
        assertTrue(isRefused("SIMPLEREPAIR", "5", "0"));
    }

    @Test
    void monthCanEndEarlyAfterABattle() {
        startMonthWithBattles(3);
        CampaignMonths.endEarly(hanse);
        assertFalse(month.isDowntime());
        assertLastText("only end a month early after a battle");

        CampaignMonths.endBattle(hanse, false, CampaignMonths.rollRepairTime());
        when(hanse.getDutyStatus()).thenReturn(SPlayer.STATUS_ACTIVE);
        CampaignMonths.endEarly(hanse);
        assertFalse(month.isDowntime());
        CampaignMonths.advance(hanse);
        assertEquals(2, month.getNumber());
        assertLastText("can still fight");

        when(hanse.getDutyStatus()).thenReturn(SPlayer.STATUS_RESERVE);
        new EndMonthCommand().process(new StringTokenizer(""), "Hanse");
        assertTrue(month.isDowntime());
        assertFalse(month.hasSatOut());
        assertEquals(0, month.getBattlesLeft());
        CampaignMonths.endEarly(hanse);
        assertLastText("already have a downtime");
    }

    @Test
    void sittingOutInAPauseOnlyEndsTheMonth() {
        campaign.set("AllowSittingOut", false);
        startMonthWithBattles(2);
        CampaignMonths.endBattle(hanse, false, CampaignMonths.rollRepairTime());

        CampaignMonths.sitOut(hanse);

        assertTrue(month.isDowntime());
        assertFalse(month.hasSatOut());
    }

    @Test
    void pauseIsSavedAndOlderFilesHaveOneBattle() {
        startMonthWithBattles(3);
        CampaignMonths.endBattle(hanse, false, CampaignMonths.rollRepairTime());
        PlayerMonth loaded = new PlayerMonth();
        loaded.load(month.toSaveText());
        assertTrue(loaded.isPause());
        assertEquals(2, loaded.getBattlesLeft());
        assertEquals(month.toSaveText(), loaded.toSaveText());

        for (String old : List.of("cm:5:false:false", "cm:5:false:false:0:1:0")) {
            loaded.load(old);
            assertEquals(1, loaded.getBattlesLeft());
            assertFalse(loaded.isPause());
        }
        loaded.load("cm:5:true:false:0:1:0");
        assertEquals(0, loaded.getBattlesLeft());
        assertTrue(loaded.isDowntime());
    }

    private void startMonthWithBattles(int battles) {
        campaign.set("BattlesPerMonth", battles);
        CampaignMonths.advance(hanse);
    }

    private void assertLastRefusal(String part) {
        String text = CampaignMonths.getRefusal("SELL", List.of(), "Hanse").orElse("not refused");
        assertTrue(text.contains(part), text);
    }
}
