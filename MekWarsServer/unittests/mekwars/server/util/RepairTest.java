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

package mekwars.server.util;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.atLeastOnce;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.Collections;
import java.util.List;
import java.util.Vector;

import megamek.common.units.BipedMek;
import megamek.common.units.Mek;
import mekwars.common.campaign.pilot.skills.PilotSkill;
import mekwars.common.util.UnitUtils;
import mekwars.server.campaign.SHouse;
import mekwars.server.campaign.SPlayer;
import mekwars.server.campaign.SUnit;
import mekwars.server.campaign.TestCampaign;
import mekwars.server.campaign.pilot.SPilot;
import mekwars.server.campaign.pilot.skills.AstechSkill;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/** Tests the repair of units by technicians. */
class RepairTest {
    private static final int UNIT = 5;
    private static final int ARMOR = 20;

    private final BipedMek entity = new BipedMek();
    private final SUnit unit = mock(SUnit.class);
    private final RepairTrackingThread jobs = new RepairTrackingThread(1000);
    private TestCampaign campaign;
    private SPlayer hanse;

    @BeforeEach
    void createDamagedUnit() {
        campaign = new TestCampaign().set("TimeForEachRepairPoint", 0).set("UsePartsRepair", false)
                         .set("UseAdvanceRepair", false).set("UseSimpleRepair", false)
                         .set("DisableTechAdvancement", true).set("ChanceTechDiesOnFailedRepair", 0);
        entity.setWeight(50);
        entity.autoSetInternal();
        for (int location = 0; location < entity.locations(); location++) {
            entity.initializeArmor(ARMOR, location);
        }
        entity.setArmor(ARMOR - 10, Mek.LOC_LEFT_ARM);
        when(unit.getEntity()).thenReturn(entity);
        when(unit.getPilot()).thenReturn(new SPilot("Hanse", 4, 5));
        SHouse house = mock(SHouse.class);
        hanse = campaign.mockPlayer("Hanse", house);
        when(hanse.getUnit(UNIT)).thenReturn(unit);
        when(hanse.getDutyStatus()).thenReturn(SPlayer.STATUS_RESERVE);
        when(hanse.getTotalTechs()).thenReturn(new Vector<>(List.of(3, 3, 3, 3)));
    }

    @AfterEach
    void restoreCampaign() {
        campaign.close();
    }

    @Test
    void goodRollRepairsAllArmor() {
        roll(6);
        jobs.getRepairList().add(repairArm());
        verify(hanse).addAvailableTechs(UnitUtils.TECH_GREEN, -1);

        jobs.checkRepairs();

        assertEquals(ARMOR, entity.getArmor(Mek.LOC_LEFT_ARM));
        assertTrue(jobs.getRepairList().isEmpty());
        verify(hanse).addAvailableTechs(UnitUtils.TECH_GREEN, 1);
    }

    @Test
    void badRollRepairsOnePoint() {
        roll(1);

        assertTrue(repairArm().finishRepair());

        assertEquals(ARMOR - 9, entity.getArmor(Mek.LOC_LEFT_ARM));
    }

    @Test
    void repairOfUnitsInActiveArmiesWaits() {
        when(hanse.getAmountOfTimesUnitExistsInArmies(UNIT)).thenReturn(1);
        when(hanse.getDutyStatus()).thenReturn(SPlayer.STATUS_ACTIVE);

        assertFalse(repairArm().finishRepair());
    }

    @Test
    void repairTakesItsTime() {
        campaign.set("TimeForEachRepairPoint", 100);
        jobs.getRepairList().add(repairArm());

        jobs.checkRepairs();

        assertEquals(1, jobs.getRepairList().size());
        assertTrue(jobs.isBeingRepaired(UNIT, UnitUtils.LOC_LEFT_ARM, UnitUtils.LOC_FRONT_ARMOR, true));
        assertFalse(jobs.isBeingRepaired(UNIT + 1, UnitUtils.LOC_LEFT_ARM, UnitUtils.LOC_FRONT_ARMOR, true));
        assertTrue(jobs.unitRepairTimes(UNIT).contains("external armor LA ETA: "));
        assertNull(jobs.unitRepairTimes(UNIT + 1));
    }

    @Test
    void restartedThreadFinishesTheRepairsOfTheOldOne() throws InterruptedException {
        roll(6);
        Repair repair = repairArm();
        // the threads wait so long that only this test checks the repairs
        campaign.set("TimeForEachRepairPoint", 1000).set("UseAdvanceRepair", true);
        assertTrue(campaign.main().isUsingAdvanceRepair());
        RepairTrackingThread old = campaign.main().getRTT();
        RepairTrackingThread restarted = null;
        try {
            old.getRepairList().add(repair);
            old.interrupt();
            old.join(10_000);
            assertEquals(Thread.State.TERMINATED, old.getState());

            campaign.main().restartRTT();

            restarted = campaign.main().getRTT();
            assertNotSame(old, restarted);
            assertTrue(restarted.isAlive());
            assertEquals(List.of(repair), restarted.getRepairList());

            restarted.checkRepairs();

            assertEquals(ARMOR, entity.getArmor(Mek.LOC_LEFT_ARM));
            assertTrue(restarted.getRepairList().isEmpty());
            verify(hanse).addAvailableTechs(UnitUtils.TECH_GREEN, 1);
        } finally {
            old.interrupt();
            if (restarted != null) {
                restarted.interrupt();
            }
        }
    }

    @Test
    void stoppedRepairFreesTheTechnician() {
        campaign.set("TimeForEachRepairPoint", 100);
        jobs.getRepairList().add(repairArm());

        jobs.stopRepair(UNIT, UnitUtils.LOC_LEFT_ARM, UnitUtils.LOC_FRONT_ARMOR, true);

        assertTrue(jobs.getRepairList().isEmpty());
        verify(hanse).addAvailableTechs(UnitUtils.TECH_GREEN, 1);
        assertEquals(ARMOR - 10, entity.getArmor(Mek.LOC_LEFT_ARM), "the damage is as before");
    }

    @Test
    void simpleRepairFixesEverything() {
        roll(3);
        entity.setInternal(1, Mek.LOC_LEFT_LEG);

        assertTrue(simpleRepair().finishRepair());

        for (int location = 0; location < entity.locations(); location++) {
            assertEquals(entity.getOArmor(location), entity.getArmor(location));
            assertEquals(entity.getOInternal(location), entity.getInternal(location));
        }
    }

    @Test
    void onlyTheTechnicianWithTheGoodRollIsPromoted() {
        campaign.set("DisableTechAdvancement", false);
        Repair repair = simpleRepair();
        // the first two dice are not used; the next two promote the first technician; all others are average
        doReturn(2, 2, 5, 5, 2).when(campaign.main()).getRandomNumber(6);

        repair.finishRepair();

        verify(hanse).addTotalTechs(UnitUtils.TECH_GREEN, -1);
        verify(hanse).addTotalTechs(UnitUtils.TECH_REG, 1);
        // nobody was taken out for the repair, so the available ones change like the total
        verify(hanse).addAvailableTechs(UnitUtils.TECH_GREEN, -1);
        verify(hanse).addAvailableTechs(UnitUtils.TECH_REG, 1);
        verify(hanse, never()).addTotalTechs(eq(UnitUtils.TECH_VET), anyInt());
    }

    private void roll(int number) {
        doReturn(number - 1).when(campaign.main()).getRandomNumber(6);
    }

    private Repair repairArm() {
        return RepairTrackingThread.Repair(hanse, UNIT, true, UnitUtils.LOC_LEFT_ARM, UnitUtils.LOC_FRONT_ARMOR,
              UnitUtils.TECH_GREEN, 0, 0, false);
    }

    private Repair simpleRepair() {
        return simpleRepair(UnitUtils.TECH_GREEN);
    }

    private Repair simpleRepair(int techType) {
        return RepairTrackingThread.Repair(hanse, UNIT, new Vector<>(Collections.nCopies(7, techType)), 0, false);
    }

    @Test
    void pilotIsFreeAfterACompleteRepair() {
        campaign.set("DisableTechAdvancement", false);
        // the worst roll, after which technicians retire
        roll(1);

        assertTrue(simpleRepair(UnitUtils.TECH_PILOT).finishRepair());

        verify(unit, atLeastOnce()).setPilotIsRepairing(false);
        verify(hanse, never()).addTotalTechs(anyInt(), anyInt());
    }

    @Test
    void pilotsLearnFromACompleteRepair() {
        campaign.set("DisableTechAdvancement", false).set("UseAdvanceRepair", true);
        AstechSkill astech = new AstechSkill(PilotSkill.AsTechSkillID);
        astech.setLevel(0);
        SPilot pilot = new SPilot("Kai", 4, 5);
        pilot.getSkills().add(astech);
        when(unit.getPilot()).thenReturn(pilot);
        roll(6);

        assertTrue(simpleRepair(UnitUtils.TECH_PILOT).finishRepair());

        assertEquals(2, astech.getLevel(), "two dice cannot reach more");
        verify(hanse, never()).addTotalTechs(anyInt(), anyInt());
    }

    @Test
    void stoppedCompleteRepairGivesNoTechnician() {
        jobs.getRepairList().add(simpleRepair());

        jobs.stopAllRepairJobs(UNIT, hanse);

        assertTrue(jobs.getRepairList().isEmpty());
        verify(unit).setPilotIsRepairing(false);
        verify(hanse, never()).addAvailableTechs(anyInt(), anyInt());
    }
}
