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

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import megamek.common.interfaces.IEntityRemovalConditions;
import mekwars.common.Unit;
import mekwars.server.campaign.TestCampaign;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

/** Tests how the server reads the state of a unit in the report about a battle. */
class OperationEntityTest {
    private TestCampaign campaign;

    @BeforeEach
    void createCampaign() {
        campaign = new TestCampaign().set("UseAdvanceRepair", false).set("UsePartsRepair", false)
              .set("ForceSalvage", true);
    }

    @AfterEach
    void restoreCampaign() {
        campaign.close();
    }

    @Test
    void readsAMek() {
        OperationEntity unit = new OperationEntity(
              "12*[Team]~ Hanse *2*0*" + Unit.MEK + "*7~8*true*9*3*4*5*6*7*1*2*Atlas AS7-D.mtf*17");

        assertEquals(12, unit.getID());
        assertEquals("Hanse", unit.getOwnerName());
        assertEquals(2, unit.getPilothits());
        assertEquals(List.of(7, 8), unit.getKills());
        assertTrue(unit.isPilotUnconscious());
        assertEquals(9, unit.getCTint());
        assertEquals(3, unit.getHDint());
        assertEquals(4, unit.getLLint());
        assertEquals(5, unit.getRLint());
        assertEquals(6, unit.getLAint());
        assertEquals(7, unit.getRAint());
        assertEquals(1, unit.getGyrohits());
        assertEquals(2, unit.getCockpitType());
        assertEquals("Atlas AS7-D.mtf", unit.getUnitFileName());
        assertEquals(17, unit.getOffBoardRange());
        assertTrue(unit.isOffBoard());
    }

    @Test
    void readsTheDamageForAdvancedRepair() {
        campaign.set("UseAdvanceRepair", true);

        OperationEntity unit = new OperationEntity(
              "12*Hanse*0*0*" + Unit.MEK + "* *false*9*3*4*5*6*7*0*0*damage*Atlas AS7-D.mtf");

        assertEquals("damage", unit.getUnitDamage());
        assertEquals("Atlas AS7-D.mtf", unit.getUnitFileName());
        assertEquals(List.of(), unit.getKills());
        assertFalse(unit.isOffBoard());
    }

    @ParameterizedTest(name = "type {0}, center {1}: salvage {2}")
    @CsvSource({ Unit.MEK + ", 9, true", Unit.QUAD + ", 1, true", Unit.MEK + ", 0, false", Unit.VEHICLE + ", 9, false" })
    void onlyAMekWithACenterTorsoCanBeRecovered(int type, int center, boolean isSalvage) {
        campaign.set("ForceSalvage", false);
        OperationEntity unit = new OperationEntity("12*Hanse*0*" + IEntityRemovalConditions.REMOVE_DEVASTATED + "*" + type
                                                         + "* *false*" + center + "*3*4*5*6*7*0*0*Atlas AS7-D.mtf*0");
        assertFalse(unit.isSalvagable());

        unit.recoverMek();

        assertEquals(isSalvage, unit.isSalvagable());
        assertFalse(unit.isLiving());
    }

    @ParameterizedTest(name = "center {0}, legs {1} and {2}, gyro {3}: living {4}, salvage {5}")
    @CsvSource({
          "9, 5, 5, 0, true, true",
          "9, 0, 5, 0, false, true",
          "9, 5, 0, 0, false, true",
          "9, 5, 5, 2, false, true",
          "9, 5, 5, 1, true, true",
          "0, 5, 5, 0, false, false"
    })
    void mekMustStandToSurvive(int center, int leftLeg, int rightLeg, int gyro, boolean living, boolean salvage) {
        OperationEntity unit = new OperationEntity("1*Hanse*0*0*%d* *false*%d*3*%d*%d*6*7*%d*0*a.mtf"
              .formatted(Unit.MEK, center, leftLeg, rightLeg, gyro));

        assertEquals(living, unit.isLiving());
        assertEquals(salvage, unit.isSalvagable());
        assertEquals((leftLeg == 0) || (rightLeg == 0), unit.isLegged());
        assertEquals(gyro >= 2, unit.isGyroed());
    }

    @Test
    void quadStandsOnThreeLegs() {
        String text = "1*Hanse*0*0*" + Unit.QUAD + "* *false*9*3*%d*%d*6*7*0*0*a.mtf";

        assertTrue(new OperationEntity(text.formatted(0, 5)).isLiving());
        assertFalse(new OperationEntity(text.formatted(0, 0)).isLiving());
        assertTrue(new OperationEntity(text.formatted(0, 0)).isLegged());
    }

    @Test
    void fallenMekSurvivesWithoutForcedSalvage() {
        campaign.set("ForceSalvage", false);

        assertTrue(new OperationEntity("1*Hanse*0*0*" + Unit.MEK + "* *false*9*3*0*0*6*7*2*0*a.mtf").isLiving());
    }

    @ParameterizedTest(name = "salvage {0}, immobile {1}")
    @CsvSource({ "true, false", "false, true", "true, true", "false, false" })
    void readsAVehicle(boolean salvage, boolean immobile) {
        OperationEntity unit = new OperationEntity(
              "3*Hanse*1*0*%d* *%s*%s*true*a.blk*8".formatted(Unit.VEHICLE, salvage, immobile));

        assertEquals(!immobile, unit.isLiving());
        assertEquals(salvage, unit.isSalvagable());
        assertTrue(unit.isCrewDead());
        assertEquals("a.blk", unit.getUnitFileName());
        assertEquals(8, unit.getOffBoardRange());
    }

    @ParameterizedTest(name = "removed for reason {0}: living {1}")
    @CsvSource({
          IEntityRemovalConditions.REMOVE_DEVASTATED + ", false",
          IEntityRemovalConditions.REMOVE_EJECTED + ", false",
          IEntityRemovalConditions.REMOVE_SALVAGEABLE + ", false",
          IEntityRemovalConditions.REMOVE_IN_RETREAT + ", true",
          IEntityRemovalConditions.REMOVE_PUSHED + ", true"
    })
    void reasonOfTheRemovalDecides(int reason, boolean living) {
        OperationEntity unit = new OperationEntity("Hanse", 1, reason, 5, 5, true);

        assertEquals(living, unit.isLiving());
    }

    @Test
    void nothingIsLeftOfADevastatedUnit() {
        campaign.set("UsePartsRepair", true);

        assertFalse(new OperationEntity("Hanse", 1, IEntityRemovalConditions.REMOVE_DEVASTATED, 5, 5, true)
              .isSalvagable());
        assertTrue(new OperationEntity("Hanse", 1, IEntityRemovalConditions.REMOVE_SALVAGEABLE, 0, 5, true)
              .isSalvagable());
    }

    /** Only the Repair Shop can repair units other than Meks and vehicles. */
    @Test
    void readsTheDamageOfAllUnitsForTheRepairShop() {
        String infantry = "3*Hanse*1*0*" + Unit.INFANTRY + "* *%%-0%20%-%%-%%-*8";
        String fighter = "3*Hanse*1*0*" + Unit.AERO + "* *true*false*false*%%-%%-%%-%%-SI%3%-*a.blk";
        String vehicle = "3*Hanse*1*0*" + Unit.VEHICLE + "* *true*false*false*%%-%%-%%-%%-SENSORS%1%-*a.blk";

        campaign.set("CampaignSystem", "ChaosCampaign");
        assertEquals("%%-0%20%-%%-%%-", new OperationEntity(infantry).getUnitDamage());
        assertEquals(8, new OperationEntity(infantry).getOffBoardRange());
        assertEquals("%%-%%-%%-%%-SI%3%-", new OperationEntity(fighter).getUnitDamage());
        assertEquals("a.blk", new OperationEntity(fighter).getUnitFileName());
        assertEquals("%%-%%-%%-%%-SENSORS%1%-", new OperationEntity(vehicle).getUnitDamage());

        campaign.set("CampaignSystem", "Classic").set("UseAdvanceRepair", true);
        assertEquals("", new OperationEntity(infantry).getUnitDamage());
        assertEquals("", new OperationEntity(fighter).getUnitDamage());
        assertEquals("a.blk", new OperationEntity(fighter).getUnitFileName());
        assertEquals("%%-%%-%%-%%-", new OperationEntity(vehicle).getUnitDamage());
    }

    @Test
    void aCrewOnFootHasNoDamage() {
        campaign.set("CampaignSystem", "ChaosCampaign");

        assertEquals(8, new OperationEntity("3*Hanse*1*0*" + Unit.INFANTRY + "* *8").getOffBoardRange());
    }
}
