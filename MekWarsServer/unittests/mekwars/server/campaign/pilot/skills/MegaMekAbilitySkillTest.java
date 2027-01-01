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
package mekwars.server.campaign.pilot.skills;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.mock;

import java.util.Arrays;
import java.util.List;
import java.util.stream.Stream;

import megamek.common.equipment.EquipmentType;
import megamek.common.units.BipedMek;
import megamek.common.units.Mek;
import mekwars.common.MegaMekPilotOption;
import mekwars.common.Unit;
import mekwars.common.campaign.pilot.skills.PilotAbility;
import mekwars.server.campaign.TestCampaign;
import mekwars.server.campaign.pilot.SPilot;
import mekwars.server.campaign.pilot.SPilotSkills;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;

/** Tests the skills that only switch on an ability of MegaMek: their settings and the choices of the pilots. */
class MegaMekAbilitySkillTest {
    private static final List<Integer> UNIT_TYPES = List.of(Unit.MEK, Unit.VEHICLE, Unit.INFANTRY, Unit.PROTOMEK,
          Unit.BATTLEARMOR, Unit.AERO);

    private TestCampaign campaign;
    private SPilot pilot;

    @BeforeAll
    static void loadWeapons() {
        EquipmentType.initializeTypes();
    }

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

    static Stream<PilotAbility> abilities() {
        return Arrays.stream(PilotAbility.values()).filter(PilotAbility::hasFlatBattleValue);
    }

    static Stream<PilotAbility> abilitiesWithChoice() {
        return abilities().filter(PilotAbility::hasChoice);
    }

    private static SPilotSkill skill(PilotAbility ability) {
        return SPilotSkills.getPilotSkill(ability.getId());
    }

    private static Mek mekWith(String weapon) throws Exception {
        Mek mek = new BipedMek();
        mek.addEquipment(EquipmentType.get(weapon), Mek.LOC_RIGHT_TORSO);
        return mek;
    }

    private void give(PilotAbility ability) {
        skill(ability).addToPilot(pilot);
        skill(ability).modifyPilot(pilot);
    }

    @ParameterizedTest
    @MethodSource("abilities")
    void chanceIsTheSettingUntilThePilotHasTheAbility(PilotAbility ability) {
        for (int type : UNIT_TYPES) {
            campaign.set(ability.getChanceSetting(type), 7);
        }

        for (int type : UNIT_TYPES) {
            assertEquals(ability.getUnitTypes().contains(type) ? 7 : 0, skill(ability).getChance(type, pilot));
        }
        give(ability);
        assertEquals(0, skill(ability).getChance(ability.getUnitTypes().getFirst(), pilot));
    }

    @ParameterizedTest
    @MethodSource("abilities")
    void battleValueIsTheSetting(PilotAbility ability) {
        campaign.set(ability.getBattleValueSetting(), 25);
        pilot.setAbilityChoice(ability.getId(), "LRM 20");

        assertEquals(25, skill(ability).getBVMod(mock(Mek.class), pilot));
    }

    @ParameterizedTest
    @MethodSource("abilitiesWithChoice")
    void choiceSurvivesSaving(PilotAbility ability) throws Exception {
        assertTrue(skill(ability).choose(mekWith("ISLRM20"), pilot));
        give(ability);
        String choice = pilot.getAbilityChoice(ability.getId());
        assertTrue(pilot.hasAbilityChoice(ability.getId()));

        SPilot loaded = new SPilot("", 0, 0);
        loaded.fromFileFormat(pilot.toFileFormat("#", false), "#");

        assertEquals(choice, loaded.getAbilityChoice(ability.getId()));
        assertEquals(1, loaded.getSkills().size());
        assertEquals(List.of(ability.getOptionName()),
              loaded.getMegaMekOptions().stream().map(MegaMekPilotOption::getMegaMekName).toList());
    }

    @Test
    void choiceIsRandom() {
        doReturn(2).when(campaign.main()).getRandomNumber(anyInt());

        skill(PilotAbility.RANGE_MASTER).choose(null, pilot);

        assertEquals(PilotAbility.Choice.RANGE.getValues().get(2),
              pilot.getAbilityChoice(PilotAbility.RANGE_MASTER.getId()));
    }

    @Test
    void sandblasterChoosesAWeaponThatHitsInClusters() throws Exception {
        SPilotSkill sandblaster = skill(PilotAbility.SANDBLASTER);
        int id = PilotAbility.SANDBLASTER.getId();

        assertFalse(sandblaster.choose(mekWith("ISPPC"), pilot));
        assertFalse(pilot.hasAbilityChoice(id));
        assertTrue(sandblaster.choose(null, pilot), "a pilot without a unit chooses later");
        assertFalse(pilot.hasAbilityChoice(id));

        assertTrue(sandblaster.choose(mekWith("ISLRM20"), pilot));
        assertEquals("LRM 20", pilot.getAbilityChoice(id));
    }

    @Test
    void abilityWithoutItsChoiceCostsNoBattleValue() {
        campaign.set(PilotAbility.SANDBLASTER.getBattleValueSetting(), 25);

        assertEquals(0, skill(PilotAbility.SANDBLASTER).getBVMod(mock(Mek.class), pilot));
    }

    @Test
    void removedAbilityLeavesNothingBehind() {
        skill(PilotAbility.HUMAN_TRO).choose(null, pilot);
        give(PilotAbility.HUMAN_TRO);

        skill(PilotAbility.HUMAN_TRO).removeFromPilot(pilot);

        assertFalse(pilot.hasAbilityChoice(PilotAbility.HUMAN_TRO.getId()));
        assertEquals(0, pilot.getMegaMekOptions().size());
        assertEquals(0, pilot.getSkills().size());
    }
}
