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
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.Vector;

import megamek.common.SimpleTechLevel;
import megamek.common.units.Entity;
import mekwars.common.campaign.WarchestInfo;
import mekwars.server.campaign.SUnit;
import mekwars.server.campaign.chaos.PlayerPoints;
import mekwars.server.campaign.chaos.WarchestExchange;
import mekwars.server.campaign.months.PlayerMonth;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

/** Tests the exchange of warchest points and support points. */
class ExchangePointsCommandTest extends CommandTestBase {
    private final PlayerPoints points = new PlayerPoints();

    @BeforeEach
    void createForce() {
        campaign.set("CampaignSystem", "ChaosCampaign").set("UseCampaignMonths", true);
        when(hanse.getPoints()).thenReturn(points);
        when(hanse.getPlayerMonth()).thenReturn(new PlayerMonth());
        when(hanse.getWarchestPoints()).thenAnswer(call -> points.getWarchestPoints(1000));
        when(hanse.getSupportPoints()).thenAnswer(call -> points.getSupportPoints(0));
        when(hanse.addWarchestPoints(anyInt())).thenAnswer(call -> points.addWarchestPoints(call.getArgument(0), 1000));
        when(hanse.addSupportPoints(anyInt())).thenAnswer(call -> points.addSupportPoints(call.getArgument(0), 0));
        giveForce(8, SimpleTechLevel.STANDARD);
    }

    private void giveForce(int size, SimpleTechLevel level) {
        Vector<SUnit> units = new Vector<>();
        for (int i = 0; i < size; i++) {
            Entity entity = mock(Entity.class);
            when(entity.getStaticTechLevel()).thenReturn(level);
            SUnit unit = mock(SUnit.class);
            when(unit.getEntity()).thenReturn(entity);
            units.add(unit);
        }
        when(hanse.getUnits()).thenReturn(units);
    }

    private void exchange(String parameters) {
        send(new ExchangePointsCommand(), parameters, hanse);
    }

    private void assertBalance(int warchestPoints, int supportPoints) {
        assertEquals(warchestPoints, points.getWarchestPoints(0));
        assertEquals(supportPoints, points.getSupportPoints(0));
    }

    @Test
    void rateIsNumberOfLancesTimesTechnology() {
        // two lances, and the modifier of rating A
        assertEquals(new WarchestInfo(1000, 400, 400, 100), WarchestExchange.describe(hanse));

        exchange("support#60#240");

        assertMessage("You exchanged 60 WP for 240 SP");
        assertBalance(940, 240);
        assertEquals(40, WarchestExchange.describe(hanse).left());
    }

    @Test
    void theRateCanBeFixedForTheClansAndOthers() {
        campaign.set("ChaosFixedExchangeRate", true).set("ChaosForceSize", "Binary");
        assertEquals(new WarchestInfo(1000, 2000, 2000, 100), WarchestExchange.describe(hanse));
        when(davion.isClan()).thenReturn(true);
        assertEquals(new WarchestInfo(1000, 1000, 1000, 100), WarchestExchange.describe(hanse));

        exchange("support#10#100");
        assertBalance(990, 100);

        // the fixed rate leaves no traces for the other one
        campaign.set("ChaosFixedExchangeRate", false);
        giveForce(4, SimpleTechLevel.INTRO);
        assertEquals(new WarchestInfo(990, 50, 50, 90), WarchestExchange.describe(hanse));
    }

    @Test
    void supportPointsExpireWithABattle() {
        exchange("support#60#240");
        points.addSupportPoints(3, 0);

        WarchestExchange.expireSupportPoints(hanse);
        assertBalance(940, 243);

        campaign.set("ChaosSupportPointsExpire", true).set("ChaosAllowSupportToWarchest", false);
        WarchestExchange.expireSupportPoints(hanse);
        assertBalance(1000, 0);
        assertMessage("have become 60 WP");
    }

    @Test
    void limitCountsForEachMonth() {
        exchange("support#100#400");
        exchange("support#1#4");

        assertMessage("only exchange 0 more WP");
        assertBalance(900, 400);

        PlayerMonth next = new PlayerMonth();
        next.load("cm:2:true:false");
        when(hanse.getPlayerMonth()).thenReturn(next);
        exchange("support#100#400");
        assertBalance(800, 800);
    }

    @Test
    void withoutCampaignMonthsTheLimitCountsForTheCalendarMonth() {
        campaign.set("UseCampaignMonths", false);

        exchange("support#100#400");
        exchange("support#100#400");

        assertBalance(900, 400);
    }

    @Test
    void simplerUnitsDoNotMakeWarchestPointsCheaper() {
        exchange("support#100#400");
        giveForce(4, SimpleTechLevel.INTRO);

        // the rate is worse now, but not the price for buying back
        assertEquals(new WarchestInfo(900, 100, 400, 0), WarchestExchange.describe(hanse));
        exchange("warchest#100#100");
        assertMessage("would be 400 SP now");
        assertBalance(900, 400);

        exchange("warchest#100#400");
        assertBalance(1000, 0);
    }

    @Test
    void buyingBackCanBeForbidden() {
        campaign.set("ChaosAllowSupportToWarchest", false);
        exchange("support#100#400");

        exchange("warchest#10#40");

        assertMessage("cannot be exchanged for warchest points");
        assertBalance(900, 400);
    }

    @ParameterizedTest
    @ValueSource(strings = { "support#0#0", "support#-5#-20", "support#1001#4004", "warchest#1#4", "warchest#-1#-4", "x#1#4",
                             "support#1", "support#a#4", "support#2000000000#-294967296" })
    void impossibleExchangesChangeNothing(String parameters) {
        campaign.set("ChaosWarchestPointsPerMonth", 1_000_000);

        exchange(parameters);

        verify(hanse, never()).addWarchestPoints(anyInt());
        verify(hanse, never()).addSupportPoints(anyInt());
    }

    @Test
    void playerWithoutUnitsHasNoRateYet() {
        when(hanse.getUnits()).thenReturn(new Vector<>());

        exchange("support#100#100");

        assertMessage("You need units first");
        assertEquals(0, WarchestExchange.describe(hanse).getMostToSupport());
    }

    @Test
    void mercenariesHaveNoWarchestPoints() {
        campaign.set("CampaignSystem", "ChaosCampaignMercenaries");

        exchange("support#100#400");

        assertMessage("does not use warchest points");
        assertEquals(WarchestInfo.NONE, WarchestExchange.describe(hanse));
    }

    @Test
    void pointsAreSavedAndDamagedOnesAreIgnored() {
        exchange("support#60#240");
        PlayerPoints loaded = new PlayerPoints();
        loaded.load(points.toSaveText());

        assertEquals(points.toSaveText(), loaded.toSaveText());
        assertEquals(940, loaded.getWarchestPoints(5));

        PlayerPoints damaged = new PlayerPoints();
        damaged.load("wc:1:x");
        damaged.load("wc:1:x:3:4:5:6");
        assertFalse(damaged.isUsed());
    }
}
