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

import mekwars.server.campaign.SHouse;
import mekwars.server.campaign.SPlayer;
import mekwars.server.campaign.TestCampaign;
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

    private boolean isRefused(String command) {
        return CampaignMonths.getRefusal(command, "Hanse").isPresent();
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
        assertTrue(campaign.messages().contains("Hanse: PL|SCM|2#false#true"), campaign.messages().toString());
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

        assertTrue(CampaignMonths.endBattle(hanse, false));

        assertTrue(month.isDowntime());
        assertEquals(2, month.getNumber());
        assertLastText("advance to month 3");
    }

    @Test
    void botsAndBattlesWithoutEffectsHaveNoDowntime() {
        CampaignMonths.advance(hanse);
        assertFalse(CampaignMonths.endBattle(hanse, true));
        assertFalse(month.isDowntime());

        assertFalse(CampaignMonths.endBattle(campaign.mockPlayer("[Bot] Davion", mock(SHouse.class)), false));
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

        CampaignMonths.endBattle(hanse, false);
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
    void operatorCanForbidSittingOut() {
        campaign.set("AllowSittingOut", false);
        CampaignMonths.advance(hanse);

        CampaignMonths.sitOut(hanse);

        assertFalse(month.isDowntime());
        assertLastText("not allowed");
        assertTrue(campaign.messages().contains("Hanse: PL|SCM|2#false#false"), campaign.messages().toString());
    }

    @Test
    void withoutTheSettingEverythingIsPossible() {
        campaign.set("UseCampaignMonths", false);

        assertFalse(isRefused("ACTIVATE"));
        assertFalse(isRefused("SELL"));
        assertTrue(CampaignMonths.isReadyForBattle(hanse));
        assertFalse(CampaignMonths.endBattle(hanse, false));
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
        assertTrue(CampaignMonths.getRefusal("SELL", "[Dedicated] Host").isEmpty());
    }

    @Test
    void savedMonthIsRead() {
        PlayerMonth saved = new PlayerMonth();
        saved.advance();
        saved.sitOut();

        month.load(saved.toSaveText());

        assertTrue(PlayerMonth.isSaveText(saved.toSaveText()));
        assertEquals(2, month.getNumber());
        assertTrue(month.isDowntime());
        assertTrue(month.hasSatOut());
    }

    @ParameterizedTest
    @ValueSource(strings = { "cm:", "cm:x:true:true", "cm:0:false:false", "cm:5", "cm:5:false" })
    void damagedMonthChangesNothing(String text) {
        assertDoesNotThrow(() -> month.load(text));

        assertEquals(1, month.getNumber());
        assertTrue(month.isDowntime());
    }
}
