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
package mekwars.server.campaign.pilot;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.stream.Stream;

import megamek.common.battleArmor.BattleArmor;
import megamek.common.units.AeroSpaceFighter;
import megamek.common.units.BipedMek;
import megamek.common.units.ConvFighter;
import megamek.common.units.ConvInfantry;
import megamek.common.units.Dropship;
import megamek.common.units.Entity;
import megamek.common.units.EntityMovementMode;
import megamek.common.units.Jumpship;
import megamek.common.units.LandAirMek;
import megamek.common.units.ProtoMek;
import megamek.common.units.Tank;
import megamek.common.units.VTOL;
import mekhq.campaign.personnel.Person;
import mekhq.campaign.personnel.enums.PersonnelRole;
import mekhq.campaign.personnel.skills.SkillType;
import mekwars.common.MegaMekPilotOption;
import mekwars.common.campaign.pilot.PilotPersonnel;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.MethodSource;

/** Tests the persons of MekHQ that are made from pilots. It is here because the server's tests have MekHQ's data. */
class PilotPersonnelTest {
    private static int value(Person person, String skill) {
        return person.getSkill(skill).getFinalSkillValue(person.getSkillModifierData());
    }

    private static Tank vehicle(Tank vehicle, EntityMovementMode movementMode) {
        vehicle.setMovementMode(movementMode);
        return vehicle;
    }

    static Stream<Arguments> units() {
        return Stream.of(Arguments.of(new BipedMek(), PersonnelRole.MEKWARRIOR),
              Arguments.of(new LandAirMek(LandAirMek.GYRO_STANDARD, LandAirMek.COCKPIT_STANDARD, LandAirMek.LAM_STANDARD),
                    PersonnelRole.LAM_PILOT),
              Arguments.of(vehicle(new Tank(), EntityMovementMode.TRACKED), PersonnelRole.VEHICLE_CREW_GROUND),
              Arguments.of(vehicle(new Tank(), EntityMovementMode.NAVAL), PersonnelRole.VEHICLE_CREW_NAVAL),
              Arguments.of(vehicle(new VTOL(), EntityMovementMode.VTOL), PersonnelRole.VEHICLE_CREW_VTOL),
              Arguments.of(new AeroSpaceFighter(), PersonnelRole.AEROSPACE_PILOT),
              Arguments.of(new ConvFighter(), PersonnelRole.CONVENTIONAL_AIRCRAFT_PILOT),
              Arguments.of(new Dropship(), PersonnelRole.VESSEL_PILOT),
              Arguments.of(new Jumpship(), PersonnelRole.VESSEL_PILOT),
              Arguments.of(new BattleArmor(), PersonnelRole.BATTLE_ARMOUR),
              Arguments.of(new ConvInfantry(), PersonnelRole.SOLDIER),
              Arguments.of(new ProtoMek(), PersonnelRole.PROTOMEK_PILOT));
    }

    @ParameterizedTest
    @MethodSource("units")
    void roleAndSkillsFitTheUnit(Entity entity, PersonnelRole role) {
        Person person = PilotPersonnel.createPerson(new SPilot("Cara Liao", 3, 6), entity, "FS");

        assertEquals(role, person.getPrimaryRole());
        assertEquals(3, value(person, SkillType.getGunnerySkillFor(entity)));
        assertEquals(6, value(person, SkillType.getDrivingSkillFor(entity)));
    }

    @ParameterizedTest
    @CsvSource({ "0, 0", "4, 5", "8, 8", "9, 12", "99, 99" })
    void allValuesOfMekWarsAreKept(int gunnery, int piloting) {
        Person person = PilotPersonnel.createPerson(new SPilot("Cara", gunnery, piloting), new BipedMek(), "FS");

        assertEquals(gunnery, value(person, SkillType.S_GUN_MEK));
        assertEquals(piloting, value(person, SkillType.S_PILOT_MEK));
    }

    @Test
    void copiesNameFactionWoundsAndAbilities() {
        SPilot pilot = new SPilot("Cara Maria Liao", 4, 5);
        pilot.setHits(2);
        pilot.addMegaMekOption(new MegaMekPilotOption("dodge_maneuver", true));
        pilot.addMegaMekOption(new MegaMekPilotOption("weapon_specialist", true));
        pilot.setWeapon("AC/20");

        Person person = PilotPersonnel.createPerson(pilot, new BipedMek(), "FS");

        assertEquals("Cara Maria", person.getGivenName());
        assertEquals("Liao", person.getSurname());
        assertEquals("FS", person.getOriginFaction().getShortName());
        assertEquals(2, person.getHits());
        assertTrue(person.getOptions().booleanOption("dodge_maneuver"));
        assertFalse(person.getOptions().booleanOption("iron_man"));
        assertEquals("AC/20", person.getOptions().stringOption("weapon_specialist"));
    }

    @Test
    void copiesTheLevelOfEdge() {
        SPilotSkills.initializePilotSkills();
        SPilot pilot = new SPilot("Cara", 4, 5);
        var edge = SPilotSkills.getPilotSkill("Edge");
        edge.setLevel(3);
        edge.addToPilot(pilot);
        edge.modifyPilot(pilot);

        Person person = PilotPersonnel.createPerson(pilot, new BipedMek(), "FS");

        assertEquals(3, person.getOptions().intOption("edge"));
    }
}
