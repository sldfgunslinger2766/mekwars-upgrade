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
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

import megamek.common.units.Tank;
import mekwars.common.Unit;
import mekwars.common.chaos.ContractTerms;
import mekwars.common.chaos.ContractType;
import mekwars.common.chaos.TrainingState;
import mekwars.server.campaign.PilotQueues;
import mekwars.server.campaign.SPersonalPilotQueues;
import mekwars.server.campaign.SPlayer;
import mekwars.server.campaign.SUnit;
import mekwars.server.campaign.bot.BotPlayers;
import mekwars.server.campaign.chaos.PilotCare;
import mekwars.server.campaign.chaos.PilotMarket;
import mekwars.server.campaign.chaos.PilotTraining;
import mekwars.server.campaign.chaos.UnitOffers;
import mekwars.server.campaign.contracts.PlayerContract;
import mekwars.server.campaign.months.CampaignMonths;
import mekwars.server.campaign.months.PlayerMonth;
import mekwars.server.campaign.pilot.SPilot;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

/** Tests hiring and healing pilots for support points, and months without a battle. */
class PilotMarketCommandsTest extends CommandTestBase {
    private static final String HEAVY_MEK = Unit.MEK + "#" + Unit.HEAVY;

    private final SPersonalPilotQueues barracks = new SPersonalPilotQueues();
    private final PilotQueues queues = mock(PilotQueues.class);
    private SUnit unit;
    private SPilot cara;
    private int supportPoints = 1000;

    @BeforeEach
    void createPilots() {
        campaign.set("CampaignSystem", "ChaosCampaign").set("AllowPersonalPilotQueues", true)
              .set("AllowPlayerToBuyPilotsFromHouseWhenPoolIsFull", true)
              .set("MaxAllowedPilotsInQueueToBuyFromHouse", 5).set("PilotRetirementAllowed", true)
              .set("EarlyRetirementAllowed", true).set("TotalSkillForFreeRetirement", 5)
              .set("CostPerLevelToRetireEarly", 10).set("RetiredPilotTakesMechChance", 100)
              .set("UseCampaignMonths", false).set("AllowPilotDamageToTransfer", false)
              .set("AmountOfDamagePerPilotHit", 3);
        unit = giveUnit(hanse);
        cara = (SPilot) unit.getPilot();
        cara.setPilotId(77);
        doAnswer(call -> when(unit.getPilot()).thenReturn(call.getArgument(0))).when(unit).setPilot(any());
        when(davion.getPilotQueues()).thenReturn(queues);
        when(queues.createPilot(anyInt(), anyInt()))
              .thenAnswer(call -> new SPilot("Ann", call.getArgument(0), call.getArgument(1)));
        when(davion.getNewPilot(Unit.MEK)).thenAnswer(call -> new SPilot("Bea", 4, 5));
        when(hanse.getPersonalPilotQueue()).thenReturn(barracks);
        when(hanse.getUnitOffers()).thenReturn(new UnitOffers());
        when(hanse.getMoney()).thenReturn(0);
        when(hanse.getSupportPoints()).thenAnswer(call -> supportPoints);
        when(hanse.addSupportPoints(anyInt())).thenAnswer(call -> {
            supportPoints += call.<Integer>getArgument(0);
            return call.getArgument(0);
        });
    }

    /** Clicks on the last link of a command. */
    private void accept(Command command, String part) {
        Matcher link = Pattern.compile("MEKWARS/c \\w+#([^\"]*" + part + "[^\"]*)\"")
                             .matcher(String.join("\n", campaign.messages()));
        String arguments = null;
        while (link.find()) {
            arguments = link.group(1);
        }
        send(command, arguments, hanse);
    }

    @Test
    void playersChooseAPilotForTheBarracks() {
        send(new BuyPilotsFromHouseCommand(), HEAVY_MEK, hanse);
        assertMessage("buypilotsfromhouse#0#2#hire#GREEN#100\"");
        assertMessage("buypilotsfromhouse#0#2#hire#VETERAN#300\"");
        assertTrue(barracks.getPilotQueue(Unit.MEK, Unit.HEAVY).isEmpty());

        accept(new BuyPilotsFromHouseCommand(), "VETERAN");

        assertEquals(700, supportPoints);
        assertEquals(3, barracks.getPilotQueue(Unit.MEK, Unit.HEAVY).getFirst().getGunnery());
        assertMessage("PL|AP2PPQ|0|2|Ann");
        verify(hanse, never()).addMoney(anyInt());
    }

    @Test
    void protoMekPilotsAreOnlyGreen() {
        send(new BuyPilotsFromHouseCommand(), Unit.PROTOMEK + "#" + Unit.LIGHT, hanse);

        assertMessage("#GREEN#500\"");
        assertFalse(campaign.messages().stream().anyMatch(message -> message.contains("#REGULAR#")));
    }

    @Test
    void aPilotOfTheFactionStaysTheSame() {
        campaign.set("ChaosCrewChoice", "Random");
        send(new BuyPilotsFromHouseCommand(), HEAVY_MEK, hanse);
        send(new BuyPilotsFromHouseCommand(), HEAVY_MEK, hanse);
        verify(davion, times(1)).getNewPilot(Unit.MEK);

        accept(new BuyPilotsFromHouseCommand(), "hire");

        assertEquals("Bea", barracks.getPilotQueue(Unit.MEK, Unit.HEAVY).getFirst().getName());
        assertEquals(800, supportPoints);
    }

    @Test
    void poorPlayersHireNobody() {
        supportPoints = 99;
        send(new BuyPilotsFromHouseCommand(), HEAVY_MEK, hanse);
        accept(new BuyPilotsFromHouseCommand(), "GREEN");

        assertEquals(99, supportPoints);
        assertTrue(barracks.getPilotQueue(Unit.MEK, Unit.HEAVY).isEmpty());
    }

    @Test
    void theSuccessorOfADismissedPilotIsPaid() {
        campaign.set("AllowPersonalPilotQueues", false);
        send(new RetirePilotCommand(), "5", hanse);
        assertSame(cara, unit.getPilot());
        send(new RetirePilotCommand(), "5#CONFIRM", hanse);
        assertSame(cara, unit.getPilot());

        accept(new RetirePilotCommand(), "REGULAR");

        assertEquals("Ann", unit.getPilot().getName());
        assertEquals(800, supportPoints);
        verify(davion, never()).getNewPilot(anyInt());
        verify(hanse, never()).removeUnit(anyInt(), any(Boolean.class));
    }

    @Test
    void successorsAreOnlyHiredInTheDowntime() {
        campaign.set("AllowPersonalPilotQueues", false).set("UseCampaignMonths", true).set("AllowSittingOut", false);
        PlayerMonth month = new PlayerMonth();
        month.load("cm:3:false:false:0:0:0:1:0:STANDARD");
        when(hanse.getPlayerMonth()).thenReturn(month);

        send(new RetirePilotCommand(), "5#hire#GREEN#100", hanse);

        assertSame(cara, unit.getPilot());
        assertEquals(1000, supportPoints);
    }

    @Test
    void theSuccessorIsFreeIfTheOperatorWants() {
        campaign.set("AllowPersonalPilotQueues", false).set("ChaosPaidReplacement", false)
              .set("RetiredPilotTakesMechChance", 0);
        send(new RetirePilotCommand(), "5#CONFIRM", hanse);

        assertEquals("Bea", unit.getPilot().getName());
        assertEquals(1000, supportPoints);
    }

    @Test
    void emptyUnitsNeedAHiredCrew() {
        unit.setPilot(new SPilot("Vacant", 99, 99));
        when(unit.hasVacantPilot()).thenAnswer(call -> unit.getPilot().getName().equals("Vacant"));
        send(new HireCrewCommand(), "5", hanse);
        assertTrue(unit.hasVacantPilot());

        accept(new HireCrewCommand(), "VETERAN");
        assertEquals("Ann", unit.getPilot().getName());
        assertEquals(700, supportPoints);
        assertMessage("PL|UU|5|");

        send(new HireCrewCommand(), "5#hire#GREEN#100", hanse);
        assertMessage("already has a crew");
        send(new HireCrewCommand(), "6", hanse);
        assertMessage("You do not have this unit");
        assertEquals(700, supportPoints);
    }

    @Test
    void wrongSyntaxNamesTheRightCommand() {
        send(new HireCrewCommand(), "Atlas", hanse);
        assertMessage("/c hirecrew#");
        send(new HealPilotCommand(), "unit#Cara", hanse);
        assertMessage("/c healpilot#");
    }

    @Test
    void aVehicleGetsItsWholeCrew() {
        campaign.set("ChaosHireVehicleCrew", 60);
        when(unit.getType()).thenReturn(Unit.VEHICLE);
        when(unit.getEntity()).thenReturn(new Tank());
        when(unit.hasVacantPilot()).thenReturn(true);

        send(new HireCrewCommand(), "5", hanse);

        assertMessage("hirecrew#5#hire#GREEN#60\"");
    }

    @Test
    void crewsAreOnlyHiredInTheDowntime() {
        campaign.set("UseCampaignMonths", true).set("AllowSittingOut", false);
        PlayerMonth month = new PlayerMonth();
        month.load("cm:3:false:false:0:0:0:1:0:STANDARD");
        when(hanse.getPlayerMonth()).thenReturn(month);

        assertTrue(CampaignMonths.getRefusal("HIRECREW", List.of("5"), "Hanse").isPresent());
    }

    @Test
    void botsAndOtherCampaignsGetCrewsForFree() {
        assertTrue(PilotMarket.areCrewsHired("Hanse"));
        assertFalse(PilotMarket.areCrewsHired(BotPlayers.NAME_PREFIX + "1"));

        campaign.set("ChaosHiredCrews", false);
        assertFalse(PilotMarket.areCrewsHired("Hanse"));
        campaign.set("CampaignSystem", "Classic").set("ChaosHiredCrews", true);
        assertFalse(PilotMarket.areCrewsHired("Hanse"));
        send(new HireCrewCommand(), "5", hanse);
        assertMessage("Nobody can be hired for SP");
    }

    @Test
    void healingHasAPriceAndALimit() {
        cara.setHits(3);
        send(new HealPilotCommand(), "unit#5", hanse);
        assertEquals(3, cara.getHits());

        accept(new HealPilotCommand(), "pilot#77");
        assertEquals(2, cara.getHits());
        assertEquals(970, supportPoints);

        send(new HealPilotCommand(), "unit#5#30", hanse);
        assertMessage("cannot be healed again in this month");
        assertEquals(2, cara.getHits());
        assertEquals(970, supportPoints);
    }

    @ParameterizedTest(name = "covered: {0}, wounded before the contract: {1}")
    @CsvSource({ "true, false, 1000", "true, true, 970", "false, false, 970" })
    void contractsPayForHealing(boolean isCovered, boolean isOldWound, int pointsLeft) {
        campaign.set("CampaignSystem", "ChaosCampaignMercenaries").set("UseCampaignMonths", true)
              .set("UseContracts", true).set("ContractCoversHealing", isCovered);
        ContractTerms terms = new ContractTerms(ContractType.RAID, 1, 500, 500, 0, 500, 250, 750, 100, 50);
        PlayerContract contract = PlayerContract.sign(1, terms, List.of(1), isOldWound ? Set.of(UNIT) : Set.of())
                                        .withNextMonth();
        when(hanse.getContract()).thenReturn(Optional.of(contract));
        when(hanse.getPlayerMonth()).thenReturn(new PlayerMonth());
        cara.setHits(1);

        send(new HealPilotCommand(), "unit#5#30", hanse);

        assertEquals(0, cara.getHits());
        assertEquals(pointsLeft, supportPoints);
        verify(hanse, times(isOldWound ? 1 : 0)).changeContract(any());
    }

    @Test
    void pilotsInTheBarracksAreHealedToo() {
        SPilot dana = new SPilot("Dana", 4, 5);
        dana.setPilotId(78);
        dana.setHits(1);
        barracks.addPilot(dana, Unit.MEK, Unit.HEAVY);

        send(new HealPilotCommand(), "barracks#" + HEAVY_MEK + "#0", hanse);
        accept(new HealPilotCommand(), "pilot#78");

        assertEquals(0, dana.getHits());
        send(new HealPilotCommand(), "barracks#" + HEAVY_MEK + "#1", hanse);
        assertMessage("barracks#Unit type");
        send(new HealPilotCommand(), "pilot#79", hanse);
        assertMessage("You do not have this pilot");
    }

    @Test
    void nobodyIsHealedAtTheFront() {
        cara.setHits(1);
        when(hanse.getDutyStatus()).thenReturn(SPlayer.STATUS_ACTIVE);
        when(hanse.getAmountOfTimesUnitExistsInArmies(UNIT)).thenReturn(1);

        send(new HealPilotCommand(), "unit#5#30", hanse);

        assertEquals(1, cara.getHits());
    }

    @ParameterizedTest(name = "{0}: wounds are kept: {1}")
    @CsvSource({ "ChaosCampaign, true, 1", "ChaosCampaignMercenaries, true, 1", "Classic, false, 3" })
    void woundsAlwaysStay(String system, boolean areKept, int damagePerWound) {
        campaign.set("CampaignSystem", system);

        assertEquals(areKept, PilotCare.areWoundsKept());
        assertEquals(damagePerWound, PilotCare.getDamagePerWound());
    }

    @Test
    void healingIsSavedWithThePilot() {
        cara.setCurrentFaction("Davion");
        cara.setHits(2);
        cara.healWound("m4");
        SPilot loaded = new SPilot();
        loaded.fromFileFormat(cara.toSaveText("#"), "#");
        assertEquals(1, loaded.getHits());
        assertEquals(1, loaded.getHealedWounds("m4"));
        assertEquals(0, loaded.getHealedWounds("m5"));

        String text = cara.toSaveText("#");
        String olderText = text.substring(0, text.indexOf("#m4"));
        SPilot older = new SPilot();
        older.fromFileFormat(olderText, "#");
        assertEquals(1, older.getHits());
        assertEquals(0, older.getHealedWounds("m4"));
    }

    @Test
    void nobodyHasFoughtInAMonthWithoutABattle() {
        campaign.set("PlayersCanBuyPilotUpgrades", true);
        cara.setTrainingState(TrainingState.FOUGHT.withGunnery());

        PilotTraining.noteIdleMonth(hanse);

        assertEquals(TrainingState.IDLE.withGunnery(), cara.getTrainingState());
        assertMessage("PL|UU|5|");
    }
}
