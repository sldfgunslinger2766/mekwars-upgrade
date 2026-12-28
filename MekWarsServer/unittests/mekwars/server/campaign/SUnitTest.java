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

package mekwars.server.campaign;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.CALLS_REAL_METHODS;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.when;

import java.util.Properties;
import java.util.Random;
import java.util.Vector;

import megamek.client.Client;
import megamek.common.game.Game;
import megamek.common.units.BipedMek;
import megamek.common.units.Entity;
import megamek.common.units.Tank;
import mekwars.common.CampaignData;
import mekwars.common.Unit;
import mekwars.common.campaign.operations.DefaultOperation;
import mekwars.common.campaign.operations.Operation;
import mekwars.common.campaign.targetsystems.TargetSystem;
import mekwars.server.campaign.pilot.SPilot;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.mockito.MockedStatic;

/** Tests the units of players: their text in the saved campaign, their upkeep, and what they may be used for. */
class SUnitTest {
    private final CampaignData previousData = CampaignData.cd;
    private TestCampaign campaign;

    @BeforeEach
    void createCampaign() {
        campaign = new TestCampaign().set("UseAdvanceRepair", false).set("UseSimpleRepair", false);
        CampaignData.cd = campaign.main().getData();
        Client megaMek = mock(Client.class);
        when(megaMek.getGame()).thenReturn(new Game());
        doReturn(megaMek).when(campaign.main()).getMegaMekClient();
        doReturn(new Vector<String>()).when(campaign.main()).getSupportUnits();
    }

    @AfterEach
    void restoreCampaign() {
        campaign.close();
        CampaignData.cd = previousData;
    }

    @Test
    void savedUnitIsTheSame() {
        SUnit unit = unit(17, createMek());
        unit.setStatus(Unit.STATUS_UNMAINTAINED);
        unit.setProducer("Built by Davion");
        unit.setLastCombatPilot(4);
        unit.setRepairCosts(5, 60);
        unit.setChristmasUnit(true);
        unit.getPilot().setExperience(33);
        ((SPilot) unit.getPilot()).setPilotId(9);
        String text = unit.toString(false);

        SUnit loaded = load(text);

        assertEquals(17, loaded.getId());
        assertEquals("Test.mtf", loaded.getUnitFilename());
        assertEquals("TST-1", loaded.getModelName());
        assertEquals(Unit.MEK, loaded.getType());
        assertEquals(Unit.MEDIUM, loaded.getWeightClass());
        assertEquals(Unit.STATUS_UNMAINTAINED, loaded.getStatus());
        assertEquals("Built by Davion", loaded.getProducer());
        assertEquals("Hanse", loaded.getPilot().getName());
        assertEquals(3, loaded.getPilot().getGunnery());
        assertEquals(33, loaded.getExperience());
        assertEquals(4, loaded.getLastCombatPilot());
        assertEquals(5, loaded.getCurrentRepairCost());
        assertEquals(60, loaded.getLifeTimeRepairCost());
        assertTrue(loaded.isChristmasUnit());
        assertEquals(unit, loaded);
        assertEquals(text, loaded.toString(false));
        assertEquals(18, campaign.main().getCurrentUnitID(), "the next new unit gets a free number");
    }

    @Test
    void unitsWithOtherPilotsAreDifferent() {
        SUnit unit = unit(17, createMek());
        SUnit other = unit(17, createMek());
        assertEquals(unit, other);

        other.setPilot(new SPilot("Melissa", 5, 5));

        assertNotEquals(unit, other);
        assertFalse(unit.equals(null));
        assertNotEquals(unit, new Object());
    }

    @Test
    void betterPilotsRaiseTheBattleValue() {
        campaign.set("ElitePilotsBVMod", false).set("FastHoverBVMod", 0);
        SUnit unit = unit(17, createMek());
        int battleValue = unit.getBV();
        assertTrue(battleValue > 0);

        unit.setPilot(new SPilot("Melissa", 1, 1));

        assertTrue(unit.getBV() > battleValue);
    }

    @Test
    void neglectedUnitsLoseMaintenance() {
        campaign.set("BaseUnmaintainedLevel", 75).set("UnmaintainedPenalty", 10);
        SUnit unit = unit(17, createMek());
        unit.setMaintenanceLevel(100);

        unit.setUnmaintainedStatus();
        assertEquals(Unit.STATUS_UNMAINTAINED, unit.getStatus());
        assertEquals(75, unit.getMaintenanceLevel());
        unit.setUnmaintainedStatus();
        assertEquals(65, unit.getMaintenanceLevel());
    }

    @Test
    void hangarSpaceDependsOnTheFaction() {
        campaign.set("TechsForHeavyMek", 4).set("NonFactionUnitsIncreasedTechs", 1.5).set("FootInfTakeNoBays", true);
        SHouse house = mock(SHouse.class);
        when(house.getIntegerConfig("TechsForHeavyMek")).thenReturn(6);

        assertEquals(4, SUnit.getHangarSpaceRequired(Unit.MEK, Unit.HEAVY, 0, "A", null));
        assertEquals(6, SUnit.getHangarSpaceRequired(Unit.MEK, Unit.HEAVY, 0, "A", house));
        assertEquals(5, SUnit.getHangarSpaceRequired(Unit.MEK, Unit.HEAVY, -1, "A", house));
        assertEquals(0, SUnit.getHangarSpaceRequired(Unit.MEK, Unit.HEAVY, -9, "A", house));
        assertEquals(9, SUnit.getHangarSpaceRequired(Unit.MEK, Unit.HEAVY, 0, "A", false, house));
        assertEquals(0, SUnit.getHangarSpaceRequired(Unit.PROTOMEK, Unit.LIGHT, 0, "A", house));
        assertEquals(0, SUnit.getHangarSpaceRequired(Unit.INFANTRY, Unit.LIGHT, 0, "Foot Platoon", house));
    }

    @ParameterizedTest
    @CsvSource({"MeksMayBeSoldOnBM, ForceProduceAndCaptureMeks, " + Unit.MEK,
          "VehsMayBeSoldOnBM, ForceProduceAndCaptureVees, " + Unit.VEHICLE,
          "InfantryMayBeSoldOnBM, ForceProduceAndCaptureInfs, " + Unit.INFANTRY,
          "ProtosMayBeSoldOnBM, ForceProduceAndCaptureProtos, " + Unit.PROTOMEK,
          "BAMayBeSoldOnBM, ForceProduceAndCaptureBAs, " + Unit.BATTLEARMOR,
          "AerosMayBeSoldOnBM, ForceProduceAndCaptureAeros, " + Unit.AERO})
    void eachTypeHasItsOwnSettings(String market, String capture, int type) {
        SUnit unit = new SUnit();
        unit.setType(type);
        for (boolean isAllowed : new boolean[] { true, false }) {
            campaign.set(market, isAllowed);
            Properties values = new Properties();
            values.setProperty(capture, String.valueOf(isAllowed));

            assertEquals(isAllowed, SUnit.mayBeSoldOnMarket(unit));
            assertEquals(isAllowed,
                  unit.canBeCapturedInOperation(new Operation("Raid", new DefaultOperation(), values)));
        }
    }

    @Test
    void vehiclesHaveChassisAndModelAsName() {
        Tank tank = new Tank();
        tank.setChassis("Manticore");
        tank.setModel("Heavy");
        tank.setWeight(60);

        SUnit unit = unit(3, tank);

        assertEquals(Unit.VEHICLE, unit.getType());
        assertEquals("Manticore Heavy", unit.getModelName());
        unit.setWeightClass(-1);
        assertEquals(Unit.HEAVY, unit.getWeightClass());
    }

    @Test
    void bannedTargetingSystemIsNotInstalled() {
        campaign.main().getData().getBannedTargetingSystems().add(TargetSystem.TS_TYPE_LONG);
        SUnit unit = unit(17, createMek());
        String text = unit.toString(false);

        unit.setTargetSystem(TargetSystem.TS_TYPE_LONG);

        assertEquals(text, unit.toString(false));
    }

    private static Entity createMek() {
        BipedMek mek = new BipedMek();
        mek.setChassis("Tester");
        mek.setModel("TST-1");
        mek.setWeight(50);
        mek.setOriginalWalkMP(5);
        mek.autoSetInternal();
        for (int location = 0; location < mek.locations(); location++) {
            mek.initializeArmor(10, location);
        }
        return mek;
    }

    private static SUnit unit(int id, Entity entity) {
        SUnit unit = new SUnit();
        unit.setUnitFilename("Test.mtf");
        unit.setEntity(entity);
        unit.init();
        unit.setId(id);
        unit.setWeightClass(Unit.MEDIUM);
        unit.setProducer("Nobody");
        unit.setPilot(new SPilot("Hanse", 3, 4));
        return unit;
    }

    @Test
    void newUnitGetsTheWeightClassOfItsEntity() {
        Entity entity = createMek();
        doReturn(new Random(1)).when(campaign.main()).getRandom();
        doReturn(null).when(campaign.main()).getHouseFromPartialString(any(), any());
        try (MockedStatic<SUnit> units = mockStatic(SUnit.class, CALLS_REAL_METHODS);
              MockedStatic<SPilot> pilots = mockStatic(SPilot.class, CALLS_REAL_METHODS)) {
            units.when(() -> SUnit.loadMech(anyString())).thenReturn(entity);
            pilots.when(() -> SPilot.getRandomPilotName(any())).thenReturn("Kai");

            assertEquals(Unit.MEDIUM, SUnit.create("Test.mtf", "Merry Christmas!", 4, 5, null, "").getWeightClass());
        }
    }

    @Test
    void wrongWeightClassesOfSavedUnitsAreCorrected() {
        SUnit present = unit(17, createMek());
        present.setWeightClass(Unit.HEAVY);
        assertEquals(Unit.HEAVY, load(present.toString(false)).getWeightClass(), "other units keep their class");
        present.setChristmasUnit(true);
        assertEquals(Unit.MEDIUM, load(present.toString(false)).getWeightClass());

        Entity superHeavy = createMek();
        superHeavy.setWeight(150);
        SUnit unit = unit(18, superHeavy);
        unit.setWeightClass(Unit.LIGHT);
        assertEquals(Unit.ASSAULT, load(unit.toString(false), superHeavy).getWeightClass());
    }

    private static SUnit load(String text) {
        return load(text, createMek());
    }

    private static SUnit load(String text, Entity entity) {
        SUnit unit = new SUnit();
        try (MockedStatic<SUnit> units = mockStatic(SUnit.class, CALLS_REAL_METHODS)) {
            units.when(() -> SUnit.loadMech(anyString())).thenReturn(entity);
            unit.fromString(text);
        }
        return unit;
    }
}
