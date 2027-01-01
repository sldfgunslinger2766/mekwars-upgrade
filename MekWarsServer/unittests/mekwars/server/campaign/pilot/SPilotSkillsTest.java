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
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.util.List;
import java.util.Vector;
import java.util.stream.IntStream;
import java.util.stream.Stream;

import megamek.common.units.Mek;
import mekwars.common.MegaMekPilotOption;
import mekwars.common.Unit;
import mekwars.common.campaign.pilot.skills.PilotAbility;
import mekwars.common.campaign.pilot.skills.PilotSkill;
import mekwars.server.campaign.SHouse;
import mekwars.server.campaign.TestCampaign;
import mekwars.server.campaign.pilot.skills.SPilotSkill;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.Arguments;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.MethodSource;
import org.junit.jupiter.params.provider.ValueSource;

/** Tests what all pilot skills have in common, and the choice of a new skill. */
class SPilotSkillsTest {
    private static final List<Integer> UNIT_TYPES = List.of(Unit.MEK, Unit.VEHICLE, Unit.INFANTRY, Unit.PROTOMEK,
          Unit.BATTLEARMOR, Unit.AERO);
    private static final String ALL = "MEK VEHICLE INFANTRY PROTOMEK BATTLEARMOR AERO";

    private TestCampaign campaign;
    private SPilot pilot;

    @BeforeEach
    void setUp() {
        campaign = new TestCampaign();
        doReturn(null).when(campaign.main()).getHouseFromPartialString(any(), any());
        SPilotSkills.initializePilotSkills();
        pilot = new SPilot("Kai", 4, 5);
    }

    @AfterEach
    void tearDown() {
        campaign.close();
    }

    private static int type(String name) {
        return switch (name) {
            case "MEK" -> Unit.MEK;
            case "VEHICLE" -> Unit.VEHICLE;
            case "INFANTRY" -> Unit.INFANTRY;
            case "PROTOMEK" -> Unit.PROTOMEK;
            case "BATTLEARMOR" -> Unit.BATTLEARMOR;
            default -> Unit.AERO;
        };
    }

    private void chanceEverywhere(SPilotSkill skill, int chance) {
        for (int type : UNIT_TYPES) {
            campaign.set("chancefor" + skill.getAbbreviation() + "for" + Unit.getTypeClassDesc(type), chance);
        }
    }

    static Stream<Arguments> unitTypesOfSkills() {
        String mek = "MEK";
        return Stream.of(Arguments.of("Dodge Maneuver", mek),
              Arguments.of("Melee Specialist", mek),
              Arguments.of("Pain Resistance", mek),
              Arguments.of("Iron Man", mek),
              Arguments.of("Survivalist", mek),
              Arguments.of("Edge", mek),
              Arguments.of("Enhanced Interface", mek),
              Arguments.of("VDNI", "MEK VEHICLE"),
              Arguments.of("Buffered VDNI", "MEK VEHICLE"),
              Arguments.of("Med Tech", "MEK PROTOMEK AERO"),
              Arguments.of("Pain Shunt", "MEK VEHICLE INFANTRY BATTLEARMOR AERO"),
              Arguments.of("Astech", ALL),
              Arguments.of("Maneuvering Ace", ALL),
              Arguments.of("Natural Aptitude: Gunnery", ALL),
              Arguments.of("Natural Aptitude: Piloting", ALL),
              Arguments.of("Tactical Genius", ALL),
              Arguments.of("Gunnery/Ballistic", ALL),
              Arguments.of("Gunnery/Laser", ALL),
              Arguments.of("Gunnery/Missile", ALL),
              Arguments.of("Weapon Specialist", ALL),
              Arguments.of("Gifted", ALL),
              Arguments.of("Quick Study", ALL),
              Arguments.of("Trait", ALL));
    }

    @ParameterizedTest
    @MethodSource("unitTypesOfSkills")
    void chanceIsTheSettingForTheUnitTypesOfTheSkill(String name, String types) {
        SPilotSkill skill = SPilotSkills.getPilotSkill(name);
        chanceEverywhere(skill, 7);

        List<Integer> withChance = UNIT_TYPES.stream().filter(type -> skill.getChance(type, pilot) == 7).toList();
        List<Integer> expected = Stream.of(types.split(" ")).map(SPilotSkillsTest::type).sorted().toList();

        assertEquals(expected, withChance.stream().sorted().toList());
    }

    @ParameterizedTest
    @MethodSource("unitTypesOfSkills")
    void factionSettingsReplaceTheCampaignSettings(String name) {
        SPilotSkill skill = SPilotSkills.getPilotSkill(name);
        chanceEverywhere(skill, 7);
        SHouse house = mock(SHouse.class);
        when(house.getIntegerConfig("chancefor" + skill.getAbbreviation() + "forMek")).thenReturn(33);
        doReturn(house).when(campaign.main()).getHouseFromPartialString(any(), any());

        assertEquals(33, skill.getChance(Unit.MEK, pilot));
    }

    @ParameterizedTest
    @MethodSource("unitTypesOfSkills")
    void skillIsAddedOnceAndCanBeRemoved(String name) {
        SPilotSkill skill = SPilotSkills.getPilotSkill(name);
        chanceEverywhere(skill, 7);

        skill.addToPilot(pilot);

        assertTrue(pilot.getSkills().has(skill.getId()));
        // edge can be gained again, up to the maximum
        if (skill.getId() != PilotSkill.EdgeSkillID) {
            assertEquals(0, skill.getChance(Unit.MEK, pilot));
        }

        skill.removeFromPilot(pilot);
        assertFalse(pilot.getSkills().has(skill.getId()));
    }

    @Test
    void traitHelpsToGainASkillThatHasNoChanceItself() {
        SPilotSkill dodge = SPilotSkills.getPilotSkill("DM");
        doReturn(new Vector<>(List.of("Agile*" + dodge.getId() + "*10"))).when(campaign.main()).getFactionTraits(any());
        SPilotSkill trait = SPilotSkills.getPilotSkill(PilotSkill.TraitID);
        pilot.setTraitName("Agile");
        trait.addToPilot(pilot);
        unitTypesOfSkills().forEach(
              arguments -> chanceEverywhere(SPilotSkills.getPilotSkill((String) arguments.get()[0]), 0));

        assertEquals(dodge.getId(), SPilotSkills.getRandomSkill(pilot, Unit.MEK).getId());

        dodge.addToPilot(pilot);
        assertNull(SPilotSkills.getRandomSkill(pilot, Unit.MEK), "the pilot has the skill already");
    }

    @Test
    void clanPilotTrainingCannotBeGained() {
        SPilotSkill skill = SPilotSkills.getPilotSkill("CPT");

        assertTrue(UNIT_TYPES.stream().allMatch(type -> skill.getChance(type, pilot) == 0));
    }

    @ParameterizedTest
    @CsvSource({"DM, DodgeManeuverBaseBVMod", "TG, TacticalGeniusBVMod", "EI, EnhancedInterfaceBaseBVMod",
          "ED, EdgeBaseBVMod", "VDNI, VDNIBaseBVMod", "BVDNI, BufferedVDNIBaseBVMod", "PS, PainShuntBaseBVMod"})
    void flatBattleValueModifierComesFromItsSetting(String skill, String setting) {
        campaign.set(setting, 123);

        assertEquals(123, SPilotSkills.getPilotSkill(skill).getBVMod(mock(Mek.class)));
    }

    @ParameterizedTest
    @CsvSource({"DM, DodgeManeuverBaseBVMod", "TG, TacticalGeniusBVMod", "EI, EnhancedInterfaceBaseBVMod",
          "ED, EdgeBaseBVMod", "VDNI, VDNIBaseBVMod", "BVDNI, BufferedVDNIBaseBVMod", "PS, PainShuntBaseBVMod"})
    void factionBattleValueModifierReplacesTheCampaignOne(String skill, String setting) {
        campaign.set(setting, 123);
        SHouse house = mock(SHouse.class);
        when(house.getIntegerConfig(setting)).thenReturn(45);
        doReturn(house).when(campaign.main()).getHouseFromPartialString(any(), any());

        assertEquals(45, SPilotSkills.getPilotSkill(skill).getBVMod(mock(Mek.class), pilot));
    }

    @ParameterizedTest
    @CsvSource({"DM, DodgeManeuverBaseBVMod", "EI, EnhancedInterfaceBaseBVMod", "ED, EdgeBaseBVMod",
          "BVDNI, BufferedVDNIBaseBVMod"})
    void pilotWithoutFactionGetsTheCampaignModifier(String skill, String setting) {
        campaign.set(setting, 123);

        assertEquals(123, SPilotSkills.getPilotSkill(skill).getBVMod(mock(Mek.class), pilot));
    }

    @ParameterizedTest
    @CsvSource({"TG, TacticalGeniusBVMod", "VDNI, VDNIBaseBVMod", "PS, PainShuntBaseBVMod"})
    void pilotWithoutFactionGetsTheCampaignModifierToo(String skill, String setting) {
        campaign.set(setting, 123);

        assertEquals(123, SPilotSkills.getPilotSkill(skill).getBVMod(mock(Mek.class), pilot));
    }

    @ParameterizedTest
    @CsvSource({"AT", "GT", "NAG", "NAP", "QS", "SV", "MT", "TN", "CPT"})
    void skillsWithoutCombatEffectAddNoBattleValue(String skill) {
        Mek unit = mock(Mek.class);

        assertEquals(0, SPilotSkills.getPilotSkill(skill).getBVMod(unit));
        assertEquals(0, SPilotSkills.getPilotSkill(skill).getBVMod(unit, pilot));
    }

    @ParameterizedTest
    @CsvSource({"DM, dodge_maneuver", "MA, maneuvering_ace", "MS, melee_specialist", "PR, pain_resistance",
          "IM, iron_man", "TG, tactical_genius", "GB, gunnery_ballistic", "GL, gunnery_laser",
          "GM, gunnery_missile", "WS, weapon_specialist", "EI, ei_implant", "ED, edge", "VDNI, vdni",
          "BVDNI, bvdni", "PS, artificial_pain_shunt", "CPT, clan_pilot_training"})
    void skillSetsTheOptionOfMegaMek(String skill, String option) {
        SPilotSkills.getPilotSkill(skill).modifyPilot(pilot);

        assertEquals(List.of(option),
              pilot.getMegaMekOptions().stream().map(MegaMekPilotOption::getMegaMekName).toList());
    }

    @Test
    void noSkillIsChosenWithoutAnyChance() {
        IntStream.rangeClosed(1, 24)
              .mapToObj(SPilotSkills::getPilotSkill)
              .forEach(skill -> chanceEverywhere(skill, 0));

        assertNull(SPilotSkills.getRandomSkill(pilot, Unit.MEK));
        assertNull(SPilotSkills.getPilotSkill("no such skill"));
    }

    @Test
    void skillsAreChosenByTheirShareOfTheChances() {
        IntStream.rangeClosed(1, 24)
              .mapToObj(SPilotSkills::getPilotSkill)
              .forEach(skill -> chanceEverywhere(skill, 0));
        chanceEverywhere(SPilotSkills.getPilotSkill("DM"), 3);
        chanceEverywhere(SPilotSkills.getPilotSkill("MS"), 1);
        Vector<SPilotSkill> chosen = new Vector<>();

        for (int roll = 0; roll < 4; roll++) {
            doReturn(roll).when(campaign.main()).getRandomNumber(4);
            chosen.add(SPilotSkills.getRandomSkill(pilot, Unit.MEK));
        }

        assertEquals(3, chosen.stream().filter(skill -> skill.getAbbreviation().equals("DM")).count());
        assertEquals(1, chosen.stream().filter(skill -> skill.getAbbreviation().equals("MS")).count());
    }

    @Test
    void traitOfThePilotRaisesTheChanceOfItsSkills() {
        IntStream.rangeClosed(1, 24)
              .mapToObj(SPilotSkills::getPilotSkill)
              .forEach(skill -> chanceEverywhere(skill, 0));
        chanceEverywhere(SPilotSkills.getPilotSkill("DM"), 1);
        chanceEverywhere(SPilotSkills.getPilotSkill("MS"), 1);
        SPilotSkills.getPilotSkill("TN").addToPilot(pilot);
        pilot.setTraitName("Brawler");
        Vector<String> traits = new Vector<>(List.of("Brawler*" + PilotSkill.MeleeSpecialistSkillID + "*8"));
        doReturn(traits).when(campaign.main()).getFactionTraits(anyString());

        // one share for Dodge Maneuver, nine for Melee Specialist
        Vector<String> chosen = new Vector<>();
        for (int roll = 0; roll < 10; roll++) {
            doReturn(roll).when(campaign.main()).getRandomNumber(10);
            chosen.add(SPilotSkills.getRandomSkill(pilot, Unit.MEK).getAbbreviation());
        }

        assertEquals(9, chosen.stream().filter("MS"::equals).count());
        assertEquals(1, chosen.stream().filter("DM"::equals).count());
    }

    @Test
    void traitDoesNotHelpWithSkillsOfOtherUnitTypes() {
        SPilotSkill dodge = SPilotSkills.getPilotSkill("DM");
        doReturn(new Vector<>(List.of("Agile*" + dodge.getId() + "*10"))).when(campaign.main()).getFactionTraits(any());
        pilot.setTraitName("Agile");
        SPilotSkills.getPilotSkill(PilotSkill.TraitID).addToPilot(pilot);
        unitTypesOfSkills().forEach(
              arguments -> chanceEverywhere(SPilotSkills.getPilotSkill((String) arguments.get()[0]), 0));

        assertNull(SPilotSkills.getRandomSkill(pilot, Unit.VEHICLE));
    }

    @ParameterizedTest
    @EnumSource(PilotAbility.class)
    void everyAbilityHasASkillWithItsNamesAndOption(PilotAbility ability) {
        SPilotSkill skill = SPilotSkills.getPilotSkill(ability.getId());

        assertEquals(ability.getId(), skill.getId());
        assertEquals(ability.getDisplayName(), skill.getName());
        assertEquals(ability.getAbbreviation(), skill.getAbbreviation());
        skill.modifyPilot(pilot);
        assertEquals(ability.getOptionName(), pilot.getMegaMekOptions().get(0).getMegaMekName());
    }

    @ParameterizedTest
    @EnumSource(PilotAbility.class)
    void everySettingOfAnAbilityHasADefault(PilotAbility ability) {
        for (int type : ability.getUnitTypes()) {
            String setting = ability.getChanceSetting(type);
            int chance = campaign.main().getIntegerConfig(setting);
            assertTrue(ability.hasFlatBattleValue() ? (chance == 0) : (chance >= 0), setting);
        }
        if (ability.hasFlatBattleValue()) {
            assertEquals(0, campaign.main().getIntegerConfig(ability.getBattleValueSetting()));
        }
    }

    @ParameterizedTest
    @ValueSource(ints = {2, 5, 6, 9, 10, 11, 14, 15, 17, 18, 19})
    void skillsOfMekWarsStayNextToTheAbilities(int id) {
        assertNotNull(SPilotSkills.getPilotSkill(id));
        assertNull(PilotAbility.fromId(id));
    }
}
