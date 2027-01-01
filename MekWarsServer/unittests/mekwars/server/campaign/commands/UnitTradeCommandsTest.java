/*
 * Copyright (C) 2027 The MegaMek Team. All Rights Reserved.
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
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyBoolean;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.nio.file.Path;
import java.util.List;
import java.util.TreeMap;
import java.util.Vector;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import megamek.common.equipment.EquipmentType;
import megamek.common.loaders.MekFileParser;
import megamek.common.units.Entity;
import megamek.common.units.Mek;
import mekwars.common.SubFaction;
import mekwars.common.Unit;
import mekwars.server.campaign.PilotQueues;
import mekwars.server.campaign.SUnit;
import mekwars.server.campaign.SUnitFactory;
import mekwars.server.campaign.chaos.UnitOffers;
import mekwars.server.campaign.chaos.UnitTrade;
import mekwars.server.campaign.operations.OperationManager;
import mekwars.server.campaign.pilot.SPilot;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/** Tests buying and selling for support points, with an Atlas that costs 1000 SP. */
class UnitTradeCommandsTest extends CommandTestBase {
    private static final Path ATLAS = Path.of(System.getProperty("mekwars.unitFiles"), "meks/3039u/Atlas AS7-D.mtf");
    private static final String REQUEST = Unit.HEAVY + "#" + Unit.MEK;

    private final SUnitFactory factory = mock(SUnitFactory.class);
    private final Vector<SUnit> bay = new Vector<>();
    private SUnit unit;
    private Entity atlas;
    private int supportPoints = 5000;

    @BeforeAll
    static void initializeEquipment() {
        EquipmentType.initializeTypes();
    }

    @BeforeEach
    void createFactory() throws Exception {
        campaign.set("CampaignSystem", "ChaosCampaign").set("ChaosBuyIntroductoryPercent", 1000)
              .set("ChaosBuyStandardPercent", 1000).set("AllowPersonalPilotQueues", false).set("InfluenceCeiling", 100)
              .set("Enforce_Subfaction_Factory_Access", false).set("HeavyRefresh", 30).set("UsedPurchaseCostMulti", 0.6)
              .set("ScrapsAllowed", 1).set("UseCampaignMonths", false);
        unit = giveUnit(theodore);
        atlas = new MekFileParser(ATLAS.toFile()).getEntity();
        when(unit.getEntity()).thenReturn(atlas);
        when(unit.getUnitFilename()).thenReturn("Atlas AS7-D.mtf");
        setPilot(new SPilot("Vacant", 99, 99));
        doAnswer(call -> {
            setPilot(call.getArgument(0));
            return null;
        }).when(unit).setPilot(any());

        when(factory.isWithoutFactory()).thenReturn(true);
        when(factory.getFounder()).thenReturn("Davion");
        when(factory.getOrigin()).thenReturn("");
        when(factory.getWeightclass()).thenReturn(Unit.HEAVY);
        when(factory.getRefreshSpeed()).thenReturn(100);
        when(factory.getPPCost(Unit.HEAVY, Unit.MEK)).thenReturn(50);
        when(factory.getMechProduced(anyInt(), any())).thenReturn(new Vector<>(List.of(unit)));
        when(davion.canBuildWithoutFactory(Unit.MEK, Unit.HEAVY)).thenReturn(true);
        when(davion.createWithoutFactory(Unit.HEAVY)).thenReturn(factory);
        when(davion.getPP(Unit.HEAVY, Unit.MEK)).thenReturn(150);
        when(davion.getEntity(Unit.HEAVY, Unit.MEK)).thenReturn(unit);
        Vector<Vector<SUnit>> bays = new Vector<>();
        for (int weight = Unit.LIGHT; weight <= Unit.ASSAULT; weight++) {
            bays.add((weight == Unit.HEAVY) ? bay : new Vector<>());
        }
        when(davion.getHangar(Unit.MEK)).thenReturn(bays);
        when(davion.addUnit(any(), anyBoolean())).thenAnswer(call -> {
            bay.add(call.getArgument(0));
            return "";
        });
        PilotQueues queues = mock(PilotQueues.class);
        when(davion.getPilotQueues()).thenReturn(queues);
        when(queues.createPilot(anyInt(), anyInt()))
              .thenAnswer(call -> new SPilot("Ann", call.getArgument(0), call.getArgument(1)));

        SubFaction everybody = mock(SubFaction.class);
        when(everybody.getConfig(anyString())).thenReturn("true");
        when(hanse.getSubFaction()).thenReturn(everybody);
        when(hanse.mayUse(Unit.HEAVY)).thenReturn(true);
        when(hanse.getMoney()).thenReturn(0);
        when(hanse.getInfluence()).thenReturn(0);
        when(hanse.getUnitOffers()).thenReturn(new UnitOffers());
        when(hanse.getSupportPoints()).thenAnswer(call -> supportPoints);
        when(hanse.addSupportPoints(anyInt())).thenAnswer(call -> {
            supportPoints += call.<Integer>getArgument(0);
            return call.getArgument(0);
        });
    }

    private void setPilot(SPilot pilot) {
        when(unit.getPilot()).thenReturn(pilot);
        when(unit.hasVacantPilot()).thenReturn(pilot.getName().equals("Vacant"));
    }

    /** Clicks on the last link with a certain experience. */
    private void accept(Command command, String experience) {
        Matcher link = Pattern.compile("MEKWARS/c \\w+#(buy#5#" + experience + "#\\d+)\"")
                             .matcher(String.join("\n", campaign.messages()));
        String arguments = null;
        while (link.find()) {
            arguments = link.group(1);
        }
        send(command, arguments, hanse);
    }

    @Test
    void aNewUnitIsOfferedThenBoughtWithTheChosenCrew() {
        send(new RequestCommand(), REQUEST, hanse);

        assertMessage("request#buy#5#GREEN#1100\"");
        assertMessage("request#buy#5#REGULAR#1200\"");
        assertMessage("request#buy#5#VETERAN#1300\"");
        verify(hanse, never()).addUnit(any(), anyBoolean());
        assertEquals(5000, supportPoints);

        accept(new RequestCommand(), "VETERAN");

        verify(hanse).addUnit(unit, true);
        assertEquals(3700, supportPoints);
        assertEquals(3, unit.getPilot().getGunnery());
        assertEquals(4, unit.getPilot().getPiloting());
        verify(davion).addPP(Unit.HEAVY, Unit.MEK, -50, false);
        verify(hanse, never()).addMoney(anyInt());
        verify(hanse, never()).addInfluence(anyInt());

        accept(new RequestCommand(), "VETERAN");
        assertMessage("This offer is over");
        assertEquals(3700, supportPoints);
    }

    @Test
    void askingAgainDoesNotRollAnotherUnit() {
        send(new RequestCommand(), REQUEST, hanse);
        send(new RequestCommand(), REQUEST, hanse);

        verify(factory, times(1)).getMechProduced(anyInt(), any());
    }

    @Test
    void nobodyPaysMoreThanWasShown() {
        send(new RequestCommand(), REQUEST, hanse);
        campaign.set("ChaosHireGreenPercent", 400);

        accept(new RequestCommand(), "GREEN");

        verify(hanse, never()).addUnit(any(), anyBoolean());
        assertMessage("request#buy#5#GREEN#1400\"");
        send(new RequestCommand(), "buy#5#GREEN#x", hanse);
        assertMessage("This offer is over");
    }

    @Test
    void poorPlayersAndFactionsGetNothing() {
        supportPoints = 1099;
        send(new RequestCommand(), REQUEST, hanse);
        accept(new RequestCommand(), "GREEN");
        assertMessage("you only have 1,099");

        when(davion.getPP(Unit.HEAVY, Unit.MEK)).thenReturn(49);
        send(new RequestCommand(), REQUEST, hanse);
        assertMessage("does not have the components");

        verify(hanse, never()).addUnit(any(), anyBoolean());
        assertEquals(1099, supportPoints);
    }

    @Test
    void ownBarracksMeanUnitsWithoutPilots() {
        campaign.set("AllowPersonalPilotQueues", true);
        send(new RequestCommand(), REQUEST, hanse);
        accept(new RequestCommand(), "GREEN");

        assertTrue(unit.hasVacantPilot());
        assertEquals(4000, supportPoints);
    }

    @Test
    void operatorsCanLetTheFactionSendAnyCrew() {
        campaign.set("ChaosCrewChoice", "Random");
        when(davion.getNewPilot(Unit.MEK)).thenReturn(new SPilot("Bea", 4, 5));
        send(new RequestCommand(), REQUEST, hanse);
        accept(new RequestCommand(), "GREEN");

        assertEquals("Bea", unit.getPilot().getName());
        assertEquals(3800, supportPoints);
    }

    @Test
    void aUsedUnitStaysInTheBayUntilItIsBought() {
        send(new RequestDonatedCommand(), REQUEST, hanse);
        assertTrue(bay.contains(unit));
        verify(davion, never()).removeUnit(any(), anyBoolean());

        accept(new RequestDonatedCommand(), "GREEN");

        verify(davion).removeUnit(unit, true);
        verify(hanse).addUnit(unit, true);
        assertEquals(5000 - 600 - 100, supportPoints);
    }

    @Test
    void usedUnitsAreNeverCheaperThanTheySell() {
        campaign.set("UsedPurchaseCostMulti", 0.1);
        send(new RequestDonatedCommand(), REQUEST, hanse);
        accept(new RequestDonatedCommand(), "GREEN");

        assertEquals(5000 - 500 - 100, supportPoints);
    }

    @Test
    void sellingPaysHalfAndLessForDamage() {
        sellable();
        send(new ScrapCommand(), "5", hanse);
        assertMessage("scrap#5#CONFIRM");
        assertEquals(5000, supportPoints);
        verify(hanse, never()).removeUnit(anyInt(), anyBoolean());

        send(new ScrapCommand(), "5#CONFIRM", hanse);
        assertEquals(5500, supportPoints);
        verify(hanse).removeUnit(UNIT, true);

        atlas.setArmor(1, Mek.LOC_HEAD);
        when(hanse.getScrapsThisTick()).thenReturn(9);
        send(new ScrapCommand(), "5#CONFIRM", hanse);
        assertEquals(5750, supportPoints);
        verify(hanse, never()).addMoney(anyInt());
    }

    @Test
    void sellingCanBeForbiddenAndGivingAwayIsFree() {
        sellable();
        campaign.set("ScrapsAllowed", 0);
        send(new ScrapCommand(), "5#CONFIRM", hanse);
        verify(hanse, never()).removeUnit(anyInt(), anyBoolean());

        campaign.set("DonationsAllowed", 5).set("DonationCostMultiplier", 1).set("CrewsStayWithUnits", false);
        when(davion.getPriceForUnit(Unit.HEAVY, Unit.MEK)).thenReturn(200);
        send(new DonateCommand(), "5", hanse);
        verify(hanse).removeUnit(UNIT, true);
        verify(hanse, never()).addMoney(anyInt());
        assertEquals(5000, supportPoints);
    }

    @Test
    void damagedUnitsCannotBeSoldInDebt() {
        sellable();
        campaign.set("ChaosDebtSellDamaged", false);
        when(hanse.getWarchestPoints()).thenReturn(-100);
        atlas.setArmor(1, Mek.LOC_HEAD);

        send(new ScrapCommand(), "5#CONFIRM", hanse);

        assertEquals(5000, supportPoints);
        verify(hanse, never()).removeUnit(anyInt(), anyBoolean());
        assertMessage("can only sell undamaged units");
    }

    private void sellable() {
        when(hanse.getUnit(UNIT)).thenReturn(unit);
        setPilot(new SPilot("Cara", 4, 5));
        OperationManager operations = mock(OperationManager.class);
        when(operations.getScrapThreads()).thenReturn(new TreeMap<>());
        doReturn(operations).when(campaign.main()).getOpsManager();
    }

    @Test
    void anotherConfigurationCostsAQuarterOfTheTonnage() {
        assertEquals(25, UnitTrade.getReconfigurePrice(unit, 100));
        supportPoints = 11;
        assertFalse(UnitTrade.payReconfiguration(hanse, unit, 50));
        supportPoints = 12;
        assertTrue(UnitTrade.payReconfiguration(hanse, unit, 50));
        assertEquals(0, supportPoints);
    }

    @Test
    void classicCampaignsHaveNoOffers() {
        campaign.set("CampaignSystem", "Classic");
        assertFalse(UnitTrade.isEnabled());
        assertFalse(UnitTrade.isOrder("buy"));
    }
}
