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
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.intThat;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.spy;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.Collections;
import java.util.List;
import java.util.Properties;
import java.util.Vector;

import megamek.common.equipment.EquipmentType;
import megamek.common.units.BipedMek;
import megamek.common.units.Mek;
import mekwars.common.util.UnitUtils;
import mekwars.server.campaign.DefaultTestOptions;
import mekwars.server.campaign.SPlayer;
import mekwars.server.campaign.SUnit;
import mekwars.server.util.RepairTrackingThread;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

/** Tests the orders to repair units and to take parts from them. */
class RepairCommandsTest extends CommandTestBase {
    private static final int ARMOR = 20;
    /** One point of front armor of the left arm, by green technicians, without another try. */
    private static final String LEFT_ARM = UNIT + "#" + Mek.LOC_LEFT_ARM + "#" + UnitUtils.LOC_FRONT_ARMOR + "#true#"
                                                 + UnitUtils.TECH_GREEN;

    private final BipedMek entity = new BipedMek();
    private final RepairTrackingThread jobs = spy(new RepairTrackingThread(1000));
    private SUnit unit;

    @BeforeEach
    void createDamagedUnit() {
        campaign.set("TimeForEachRepairPoint", 60).set("UsePartsRepair", false).set("GreenTechRepairCost", 10)
              .set("UseRealRepairCosts", false).set("DisallowFreshUnitSalvage", false);
        entity.setWeight(50);
        entity.autoSetInternal();
        entity.setArmorType(EquipmentType.T_ARMOR_STANDARD);
        for (int location = 0; location < entity.locations(); location++) {
            entity.initializeArmor(ARMOR, location);
        }
        campaign.set("CostPointStandard", 2);
        unit = giveUnit(hanse);
        when(unit.getEntity()).thenReturn(entity);
        when(hanse.getAvailableTechs()).thenReturn(new Vector<>(List.of(1, 1, 1, 1)));
        doReturn(Thread.State.RUNNABLE).when(jobs).getState();
        doReturn(jobs).when(campaign.main()).getRTT();
    }

    private void damage(int location) {
        entity.setArmor(ARMOR - 1, location);
    }

    /** Orders the repair of everything, with the same technicians and the same roll. */
    private void repairAll(int techType, int roll) {
        String orders = String.join("#", Collections.nCopies(6, techType + "#" + roll));
        send(new SimpleRepairCommand(), UNIT + "#" + orders, hanse);
    }

    @Test
    void repairBeginsAndIsPaid() {
        damage(Mek.LOC_LEFT_ARM);
        int cost = campaign.main().getRepairCost(entity, Mek.LOC_LEFT_ARM, UnitUtils.LOC_FRONT_ARMOR,
              UnitUtils.TECH_GREEN, true, 0);

        send(new RepairUnitCommand(), LEFT_ARM + "#0#0#false", hanse);

        assertEquals(12, cost);
        verify(hanse).addMoney(-cost);
        verify(unit).addRepairCost(cost);
        assertEquals(1, jobs.getRepairList().size());
        assertMessage("Repairs have begun on the external armor(LA)");

        send(new RepairUnitCommand(), LEFT_ARM + "#0#0#false", hanse);
        assertMessage("already being repaired");
        assertEquals(1, jobs.getRepairList().size());
    }

    @Test
    void repairIsRefused() {
        damage(Mek.LOC_LEFT_ARM);
        String order = LEFT_ARM + "#0#0#false";

        send(new RepairUnitCommand(), "6" + order.substring(1), hanse);
        assertMessage("You do not have a unit with ID#6");

        when(hanse.getAvailableTechs()).thenReturn(new Vector<>(List.of(0, 1, 1, 1)));
        send(new RepairUnitCommand(), order, hanse);
        assertMessage("You do not have any Green techs");

        when(hanse.getDutyStatus()).thenReturn(SPlayer.STATUS_ACTIVE);
        when(hanse.getAmountOfTimesUnitExistsInArmies(UNIT)).thenReturn(1);
        send(new RepairUnitCommand(), order, hanse);
        assertMessage("in an active army");

        when(hanse.isUnitInLockedArmy(UNIT)).thenReturn(true);
        send(new RepairUnitCommand(), order, hanse);
        assertMessage("currently in combat");

        when(hanse.isUnitInLockedArmy(UNIT)).thenReturn(false);
        when(hanse.getMoney()).thenReturn(1);
        send(new RepairUnitCommand(), order, hanse);
        assertMessage("You do not have enough");

        assertTrue(jobs.getRepairList().isEmpty());
        verify(hanse, never()).addMoney(anyInt());
    }

    @Test
    void salvageBeginsAndIsPaid() {
        send(new SalvageUnitCommand(), LEFT_ARM + "#false", hanse);

        assertMessage("Work has begun on the external armor(LA)");
        assertEquals(1, jobs.getRepairList().size());
        verify(hanse).addMoney(anyInt());
    }

    @Test
    void salvageOfNewUnitsCanBeForbidden() {
        campaign.set("DisallowFreshUnitSalvage", true);

        send(new SalvageUnitCommand(), LEFT_ARM + "#false", hanse);

        assertMessage("You may not salvage undamaged units");
        assertTrue(jobs.getRepairList().isEmpty());
    }

    @Test
    void wholeUnitIsRepaired() {
        damage(Mek.LOC_LEFT_ARM);

        repairAll(UnitUtils.TECH_GREEN, 7);

        assertMessage("Repairs have begone on your Orion");
        assertEquals(1, jobs.getRepairList().size());
        assertTrue(jobs.getRepairList().get(0).getEndTime() > System.currentTimeMillis() + 30_000);
    }

    @Test
    void samePointCostsTheSameEverywhere() {
        entity.setArmor(ARMOR - 10, Mek.LOC_HEAD);
        int head = costOfAll();
        entity.setArmor(ARMOR, Mek.LOC_HEAD);
        entity.setArmor(ARMOR - 10, Mek.LOC_LEFT_LEG);

        assertEquals(costOfAll(), head);
    }

    private int costOfAll() {
        Vector<Integer> techs = new Vector<>(Collections.nCopies(7, UnitUtils.TECH_GREEN));
        Vector<Integer> rolls = new Vector<>(Collections.nCopies(7, 7));
        return campaign.main().getTotalRepairCosts(entity, techs, rolls, 0, davion);
    }

    @Test
    void workTimeFromTheClientHasALimit() {
        damage(Mek.LOC_LEFT_ARM);
        when(hanse.getMoney()).thenReturn(1_000_000);

        send(new RepairUnitCommand(), LEFT_ARM + "#0#-60#false", hanse);

        assertEquals(1, jobs.getRepairList().size());
        assertTrue(jobs.getRepairList().get(0).getEndTime() > System.currentTimeMillis() + 60_000);
        verify(hanse, never()).addMoney(intThat(amount -> amount > 0));
    }

    @Test
    void unknownTechniciansRepairNothing() {
        damage(Mek.LOC_LEFT_ARM);

        send(new RepairUnitCommand(), LEFT_ARM.substring(0, LEFT_ARM.lastIndexOf('#')) + "#6#0#0#false", hanse);
        repairAll(6, 7);

        assertTrue(jobs.getRepairList().isEmpty());
    }

    @Test
    void rollFromTheClientIsChecked() {
        damage(Mek.LOC_LEFT_ARM);

        when(hanse.getMoney()).thenReturn(1_000_000);

        repairAll(UnitUtils.TECH_GREEN, -60);

        assertTrue(jobs.getRepairList().stream()
                         .allMatch(repair -> repair.getEndTime() > System.currentTimeMillis() + 30_000));
    }

    @Test
    void intactArmorCostsNothing() {
        assertEquals(0, costOfAll());
    }

    @Test
    void playersSeeOnlyTheRepairsOfTheirUnits() {
        damage(Mek.LOC_LEFT_ARM);
        repairAll(UnitUtils.TECH_GREEN, 7);

        send(new DisplayUnitRepairJobsCommand(), String.valueOf(UNIT), theodore);
        assertMessage("Theodore: FSM|You do not have a unit with ID#5");

        send(new DisplayUnitRepairJobsCommand(), String.valueOf(UNIT), hanse);
        assertMessage("is undergoing a complete repair cycle");
    }

    @Test
    void pilotIsOnlyBusyIfTheRepairBegins() {
        damage(Mek.LOC_LEFT_ARM);
        int pilotId = unit.getPilot().getPilotId();
        when(unit.getLastCombatPilot()).thenReturn(pilotId);
        when(hanse.getAvailableTechs()).thenReturn(new Vector<>(List.of(0, 0, 0, 0)));
        send(new SimpleRepairCommand(), UNIT + "#4#7" + "#0#7".repeat(5), hanse);
        assertMessage("You do not have any Green techs");
        verify(unit, never()).setPilotIsRepairing(true);

        repairAll(UnitUtils.TECH_PILOT, 7);

        verify(unit).setPilotIsRepairing(true);
        assertEquals(1, jobs.getRepairList().size());
    }

    /** The armor of three places is 1 + 3 + 2 points, and the repair of each place is also paid once. */
    @ParameterizedTest(name = "technician {0}: {1}")
    @CsvSource({ "0, 42", "1, 45", "2, 48", "3, 51" })
    void everyPlaceAndTechnicianHasItsPrice(int techType, int cost) {
        campaign.set("RegTechRepairCost", 11).set("VetTechRepairCost", 12).set("EliteTechRepairCost", 13);
        entity.initializeRearArmor(ARMOR, Mek.LOC_CENTER_TORSO);
        entity.setArmor(ARMOR - 1, Mek.LOC_LEFT_ARM);
        entity.setArmor(ARMOR - 3, Mek.LOC_CENTER_TORSO);
        entity.setArmor(ARMOR - 2, Mek.LOC_CENTER_TORSO, true);
        // the first element is not used, and a roll of 2 has no surcharge
        Vector<Integer> techs = new Vector<>(Collections.nCopies(7, techType));
        int techWork = 3 * (10 + techType) * (UnitUtils.techBaseRoll(techType) - 1 - 2);

        assertEquals(cost + techWork, campaign.main().getTotalRepairCosts(entity, techs,
              new Vector<>(Collections.nCopies(7, 2)), 0, hanse.getMyHouse()));
    }

    @Test
    void costsAreSettingsOfTheServer() {
        Properties settings = DefaultTestOptions.create();

        for (int tech = UnitUtils.TECH_GREEN; tech <= UnitUtils.TECH_ELITE; tech++) {
            assertTrue(settings.containsKey(UnitUtils.techConfigName(tech) + "TechRepairCost"));
            assertTrue(settings.containsKey("RewardPointsFor" + UnitUtils.techConfigName(tech)));
        }
        for (int armor : new int[] { EquipmentType.T_ARMOR_STANDARD, EquipmentType.T_ARMOR_FERRO_FIBROUS,
                                     EquipmentType.T_ARMOR_REACTIVE, EquipmentType.T_ARMOR_REFLECTIVE,
                                     EquipmentType.T_ARMOR_HARDENED, EquipmentType.T_ARMOR_LIGHT_FERRO,
                                     EquipmentType.T_ARMOR_HEAVY_FERRO, EquipmentType.T_ARMOR_STEALTH }) {
            entity.setArmorType(armor);
            String setting = "CostPoint" + UnitUtils.getArmorShortName(entity, Mek.LOC_LEFT_ARM);
            assertTrue(settings.containsKey(setting), setting);
        }
    }

    @Test
    void regularTechniciansAreNotFree() {
        campaign.set("AllowRegTechsToBeHired", true).set("RegTechHireCost", 25).set("UseAdvanceRepair", true);

        send(new HireTechsCommand(), "2#" + UnitUtils.TECH_REG, hanse);

        assertMessage("You've hired 2 Regular technicians!");
        verify(hanse).addMoney(-50);
    }

    @ParameterizedTest
    @CsvSource({ "1, 7", "2, 8" })
    void rewardPointsPayForBetterTechnicians(int techType, int cost) {
        campaign.set("AllowTechsForRewards", true).set("UseAdvanceRepair", true).set("RewardPointsForReg", 7)
              .set("RewardPointsForVet", 8);
        when(hanse.getReward()).thenReturn(10);

        send(new UseRewardPointsCommand(), "0#" + techType, hanse);

        verify(hanse).addReward(-cost);
        verify(hanse).addTotalTechs(techType, 1);
    }
}
