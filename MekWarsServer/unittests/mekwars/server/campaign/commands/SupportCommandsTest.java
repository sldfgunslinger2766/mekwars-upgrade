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

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyBoolean;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.LinkedList;

import mekwars.common.Unit;
import mekwars.common.campaign.targetsystems.TargetSystem;
import mekwars.common.util.UnitUtils;
import mekwars.server.campaign.SPlayer;
import mekwars.server.campaign.SUnit;
import mekwars.server.campaign.pilot.SPilot;
import mekwars.server.util.RepairTrackingThread;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/** Tests the commands for technicians, bays, pilots, reward points and transfers of money. */
class SupportCommandsTest extends CommandTestBase {
    @BeforeEach
    void setPrices() {
        campaign.set("MaxTechsToHire", 10).set("CostToBuyNewBay", 50).set("MaxBaysToBuy", 10)
              .set("BaySellBackPrice", 20).set("AllowTechsForRewards", true).set("AllowInfluenceForRewards", true)
              .set("AllowCBillsForRewards", true).set("TechsForARewardPoint", 2).set("InfluenceForARewardPoint", 3)
              .set("CBillsForARewardPoint", 4).set("WelfareCeiling", 100).set("IPCheck", false)
              .set("AllowRPTransfer", true).set("AllowFluTransfer", true).set("AllowPersonalPilotQueues", true)
              .set("MaxAllowedPilotsInQueueToBuyFromHouse", 3).set("CostToBuyNewPilot", 60);
        when(hanse.getTechHiringFee()).thenReturn(30);
        when(hanse.getTechnicians()).thenReturn(4);
        when(hanse.getBaysOwned()).thenReturn(4);
    }

    @Test
    void techniciansCostMoneyAndAreLimited() {
        send(new HireTechsCommand(), "7", hanse);
        send(new HireTechsCommand(), "x", hanse);
        when(hanse.getMoney()).thenReturn(179);
        send(new HireTechsCommand(), "6", hanse);
        verify(hanse, never()).addTechnicians(anyInt());

        when(hanse.getMoney()).thenReturn(180);
        send(new HireTechsCommand(), "6", hanse);
        verify(hanse).addTechnicians(6);
        verify(hanse).addMoney(-180);
    }

    @Test
    void onlyOwnTechniciansAreFired() {
        send(new FireTechsCommand(), "5", hanse);
        when(hanse.getDutyStatus()).thenReturn(SPlayer.STATUS_ACTIVE);
        send(new FireTechsCommand(), "1", hanse);
        verify(hanse, never()).addTechnicians(anyInt());

        when(hanse.getDutyStatus()).thenReturn(SPlayer.STATUS_RESERVE);
        when(hanse.getFreeBays()).thenReturn(-1);
        send(new FireTechsCommand(), "4", hanse);
        verify(hanse).addTechnicians(-4);
        verify(hanse).setRandomUnmaintained();
    }

    @Test
    void baysAreLeasedAndReturned() {
        campaign.set("UseAdvanceRepair", true);
        send(new BuyBaysCommand(), "7", hanse);
        verify(hanse, never()).addBays(anyInt());
        send(new BuyBaysCommand(), "6", hanse);
        verify(hanse).addBays(6);
        verify(hanse).addMoney(-300);

        send(new SellBaysCommand(), "5", hanse);
        verify(hanse, times(1)).addBays(anyInt());
        send(new SellBaysCommand(), "4", hanse);
        verify(hanse).addBays(-4);
        verify(hanse).addMoney(80);
    }

    @Test
    void rewardPointsBuyThings() {
        when(hanse.getReward()).thenReturn(5);
        for (String purchase : new String[] { "0#6", "1#6", "4#6", "0#-1", "1#-1", "4#-1", "5#1" }) {
            send(new UseRewardPointsCommand(), purchase, hanse);
        }
        verify(hanse, never()).addReward(anyInt());

        send(new UseRewardPointsCommand(), "0#5", hanse);
        send(new UseRewardPointsCommand(), "1#5", hanse);
        send(new UseRewardPointsCommand(), "4#5", hanse);
        verify(hanse, times(3)).addReward(-5);
        verify(hanse).addTechnicians(10);
        verify(hanse).addInfluence(15);
        verify(hanse).addMoney(20);
    }

    @Test
    void moneyIsSentWithinTheFaction() {
        send(new TransferMoneyCommand(), "Theodore#10", hanse);
        send(new TransferMoneyCommand(), "Melissa#0", hanse);
        send(new TransferMoneyCommand(), "Melissa#-10", hanse);
        send(new TransferMoneyCommand(), "Melissa#900", hanse);
        verify(hanse, never()).addMoney(anyInt());

        send(new TransferMoneyCommand(), "Melissa#899", hanse);
        verify(hanse).addMoney(-899);
        verify(melissa).addMoney(899);
    }

    @Test
    void pilotsAreBoughtForTheBarracks() {
        when(hanse.getPersonalPilotQueue().getPilotQueue(Unit.MEK, Unit.HEAVY)).thenReturn(new LinkedList<>());
        when(davion.getNewPilot(Unit.MEK)).thenReturn(new SPilot("Cara", 4, 5));
        when(davion.getPilotQueues()).thenReturn(mock());
        when(davion.getPilotQueues().getBasePilotSkill(anyInt())).thenReturn("");
        String heavyMek = Unit.MEK + "#" + Unit.HEAVY + "#";

        send(new BuyPilotsFromHouseCommand(), heavyMek + 4, hanse);
        verify(hanse, never()).addMoney(anyInt());
        send(new BuyPilotsFromHouseCommand(), heavyMek + 3, hanse);
        verify(hanse, times(3)).addMoney(-60);
        verify(hanse.getPersonalPilotQueue(), times(3)).addPilot(any(), anyInt(), anyInt());
    }

    @Test
    void pilotMovesToTheBarracks() {
        SUnit unit = giveUnit(hanse);
        when(hanse.getPersonalPilotQueue().getPilotQueue(Unit.MEK, Unit.HEAVY)).thenReturn(new LinkedList<>());

        send(new ExchangePilotInUnitCommand(), "5", hanse);

        verify(hanse.getPersonalPilotQueue()).addPilot(any(), anyInt());
        verify(unit).setPilot(argThat(pilot -> pilot.getName().equals("Vacant")));
    }

    @Test
    void negativeNumberOfTechniciansIsNotHired() {
        send(new HireTechsCommand(), "-100", hanse);

        verify(hanse, never()).addMoney(3000);
    }

    @Test
    void negativeNumberOfTechniciansIsNotFired() {
        send(new FireTechsCommand(), "-100", hanse);

        verify(hanse, never()).addTechnicians(100);
    }

    @Test
    void negativeNumberOfTrainedTechniciansIsNotTraded() {
        campaign.set("UseAdvanceRepair", true).set("AllowRegTechsToBeHired", true).set("GreenTechHireCost", 25);

        send(new HireTechsCommand(), "-100#" + UnitUtils.TECH_GREEN, hanse);
        send(new HireTechsCommand(), "1#-1", hanse);
        send(new FireTechsCommand(), "-100#" + UnitUtils.TECH_GREEN, hanse);
        send(new FireTechsCommand(), "1#-1", hanse);

        verify(hanse, never()).addMoney(anyInt());
        verify(hanse, never()).addTotalTechs(anyInt(), anyInt());
        verify(hanse, never()).addAvailableTechs(anyInt(), anyInt());
    }

    /** The price of so many would not fit into the number and so be negative or small. */
    @Test
    void hugeNumbersAreNotCheap() {
        campaign.set("MaxTechsToHire", -1).set("MaxBaysToBuy", -1);
        int hugeNumber = 100_000_000;
        send(new HireTechsCommand(), String.valueOf(hugeNumber), hanse);
        campaign.set("UseAdvanceRepair", true).set("AllowRegTechsToBeHired", false).set("GreenTechHireCost", 25);
        send(new HireTechsCommand(), hugeNumber + "#" + UnitUtils.TECH_GREEN, hanse);
        send(new BuyBaysCommand(), String.valueOf(hugeNumber), hanse);

        verify(hanse, never()).addMoney(anyInt());
    }

    @Test
    void negativeNumberOfBaysIsNotTraded() {
        campaign.set("UseAdvanceRepair", true);
        send(new BuyBaysCommand(), "-100", hanse);
        send(new SellBaysCommand(), "-100", hanse);

        verify(hanse, never()).addMoney(anyInt());
    }

    @Test
    void onlyOwnRewardPointsAreSent() {
        when(hanse.getReward()).thenReturn(0);

        send(new TransferRewardPointsCommand(), "Melissa#500", hanse);

        verify(melissa, never()).addReward(500);
    }

    @Test
    void onlyOwnInfluenceIsSent() {
        when(hanse.getInfluence()).thenReturn(0);

        send(new TransferInfluenceCommand(), "Melissa#500", hanse);

        verify(melissa, never()).addInfluence(500);
    }

    @Test
    void pilotIsNotDuplicated() {
        giveUnit(hanse);

        send(new ExchangePilotInUnitCommand(), "5#99", hanse);

        assertMessage("Invalid Pilot");
        verify(hanse.getPersonalPilotQueue(), never()).addPilot(any(), anyInt());
    }

    @Test
    void refusedUnitStaysInTheFaction() {
        campaign.set("UseAdvanceRepair", false);
        SUnit unit = mock(SUnit.class);
        when(davion.getEntity(Unit.HEAVY, Unit.MEK)).thenReturn(unit);
        when(hanse.mayUse(Unit.HEAVY)).thenReturn(true);
        when(hanse.getSubFaction()).thenReturn(mock());
        when(hanse.getSubFaction().getConfig("CanBuyUsedHeavyMek")).thenReturn("false");

        send(new RequestDonatedCommand(), Unit.HEAVY + "#" + Unit.MEK, hanse);

        assertMessage("unable to purchase");
        verify(davion).addUnit(any(), anyBoolean());
    }

    @Test
    void trainedTechniciansAreHiredForTheRepairOfUnits() {
        campaign.set("UseAdvanceRepair", true).set("AllowRegTechsToBeHired", false).set("GreenTechHireCost", 25);

        send(new HireTechsCommand(), "2#" + UnitUtils.TECH_REG, hanse);
        assertMessage("no techs of that skill");
        send(new HireTechsCommand(), "2#" + UnitUtils.TECH_GREEN, hanse);
        verify(hanse).addTotalTechs(UnitUtils.TECH_GREEN, 2);
        verify(hanse).addAvailableTechs(UnitUtils.TECH_GREEN, 2);
        verify(hanse).addMoney(-50);
        assertEquals(1, campaign.messages().stream().filter(text -> text.contains("You've hired")).count());
    }

    @Test
    void repairsOfOthersAreNotStopped() {
        RepairTrackingThread repairs = mock(RepairTrackingThread.class);
        doReturn(repairs).when(campaign.main()).getRTT();
        when(repairs.getState()).thenReturn(Thread.State.RUNNABLE);
        when(repairs.isBeingRepaired(UNIT, 1, 2, false)).thenReturn(true);
        giveUnit(hanse);

        send(new StopRepairJobCommand(), "5#1#2#false", theodore);

        verify(repairs, never()).stopRepair(UNIT, 1, 2, false);
    }

    @Test
    void playerSeesTheTargetingSystemThatIsInstalled() {
        SUnit unit = giveUnit(hanse);
        when(unit.getTargetSystem()).thenReturn(new TargetSystem());

        send(new SetTargetSystemCommand(), UNIT + "#" + TargetSystem.TS_TYPE_LONG, hanse);

        verify(unit).setTargetSystem(TargetSystem.TS_TYPE_LONG);
        assertMessage("Hanse: PL|STS|5|" + TargetSystem.TS_TYPE_STANDARD + "|");
    }

    @Test
    void targetingSystemNeedsAnOwnUnit() {
        assertDoesNotThrow(() -> send(new SetTargetSystemCommand(), "77#1", hanse));

        assertMessage("You do not have a unit with ID#77");
    }
}
