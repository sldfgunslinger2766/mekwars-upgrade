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
package mekwars.common.campaign.pilot.skills;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;

import megamek.common.options.IOption;
import megamek.common.units.Crew;
import mekwars.common.MegaMekPilotOption;
import mekwars.common.Unit;
import mekwars.common.campaign.pilot.Pilot;
import mekwars.common.util.UnitUtils;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.EnumSource;
import org.junit.jupiter.params.provider.ValueSource;

/** Tests that the abilities fit MegaMek and the forms of the messages and settings. */
class PilotAbilityTest {
    /** The abbreviations of the skills that only MekWars has. */
    private static final Set<String> MEKWARS_ONLY = Set.of("AT", "NAG", "NAP", "GB", "GL", "GM", "SV", "TN", "QS", "GT",
          "MT");

    private static Crew convert(Pilot pilot, String optionName) {
        pilot.addMegaMekOption(new MegaMekPilotOption(optionName, true));
        Unit unit = new Unit();
        unit.setPilot(pilot);
        return UnitUtils.createEntityPilot(unit);
    }

    @ParameterizedTest
    @EnumSource(PilotAbility.class)
    void everyAbilityReachesMegaMek(PilotAbility ability) {
        Pilot pilot = new Pilot("Kai", 4, 5);
        pilot.setWeapon("PPC");
        pilot.getSkills().add(new PilotSkill(ability.getId(), ability.getDisplayName(), 1, ability.getAbbreviation()));
        String choice = switch (ability.getChoice()) {
            case NONE -> "";
            case WEAPON -> "LRM 20";
            default -> ability.getChoice().getValues().getLast();
        };
        if (ability.hasChoice()) {
            pilot.setAbilityChoice(ability.getId(), choice);
        }

        IOption option = convert(pilot, ability.getOptionName()).getOptions().getOption(ability.getOptionName());

        assertTrue(option.booleanValue(), "MegaMek must treat the ability as switched on");
        if (ability.hasChoice()) {
            assertEquals(choice, option.stringValue());
        }
        assertFalse(ability.getDescription().isBlank());
    }

    @ParameterizedTest
    @EnumSource(value = PilotAbility.class, names = {"GUNNERY_SPECIALIZATION", "RANGE_MASTER", "SANDBLASTER",
          "ENVIRONMENTAL_SPECIALIST", "HUMAN_TRO"})
    void abilityWithoutItsChoiceIsOff(PilotAbility ability) {
        IOption option = convert(new Pilot("Kai", 4, 5), ability.getOptionName()).getOptions()
                               .getOption(ability.getOptionName());

        assertFalse(option.booleanValue());
    }

    @ParameterizedTest
    @ValueSource(strings = {"no_such_option", "pain_shunt"})
    void optionsThatMegaMekDoesNotKnowAreSkipped(String optionName) {
        Pilot pilot = new Pilot("Kai", 4, 5);
        pilot.addMegaMekOption(new MegaMekPilotOption(optionName, true));

        assertTrue(convert(pilot, "iron_man").getOptions().booleanOption("iron_man"));
    }

    @Test
    void weaponSkillsImproveOnlyTheGunneryOfTheirWeapons() {
        Crew crew = convert(new Pilot("Kai", 4, 5), PilotSkill.GUNNERY_LASER_OPTION);

        assertEquals(List.of(4, 3, 4, 4),
              List.of(crew.getGunnery(), crew.getGunneryL(), crew.getGunneryM(), crew.getGunneryB()));
        assertEquals(3, convert(new Pilot("Kai", 4, 5), PilotSkill.GUNNERY_MISSILE_OPTION).getGunneryM());
        assertEquals(3, convert(new Pilot("Kai", 4, 5), PilotSkill.GUNNERY_BALLISTIC_OPTION).getGunneryB());
        assertEquals(0, convert(new Pilot("Kai", 0, 5), PilotSkill.GUNNERY_LASER_OPTION).getGunneryL());
    }

    @Test
    void namesAreUniqueAndFitTheMessagesAndSettings() {
        Set<Object> seen = new HashSet<>();
        for (PilotAbility ability : PilotAbility.values()) {
            String abbreviation = ability.getAbbreviation();
            assertTrue(seen.add(ability.getId()), ability.name());
            assertTrue(seen.add(ability.getOptionName()), ability.name());
            assertTrue(seen.add("name " + ability.getDisplayName().toLowerCase(Locale.ROOT)), ability.name());
            assertTrue(seen.add("short " + abbreviation.toLowerCase(Locale.ROOT)), ability.name());
            assertTrue(seen.add(ability.getBattleValueSetting()), ability.name());
            assertFalse(abbreviation.contains("for"), ability.name());
            assertFalse(MEKWARS_ONLY.contains(abbreviation), ability.name());
            assertFalse(ability.getDisplayName().matches(".*[#$|*,%].*"), ability.name());
        }
    }

    @Test
    void settingsHaveTheFormsThatTheServerUses() {
        assertEquals("chanceforJJforVehicle", PilotAbility.JUMPING_JACK.getChanceSetting(Unit.VEHICLE));
        assertEquals("JumpingJackBaseBVMod", PilotAbility.JUMPING_JACK.getBattleValueSetting());
        assertEquals(List.of(), PilotAbility.CLAN_PILOT_TRAINING.getUnitTypes());
    }
}
