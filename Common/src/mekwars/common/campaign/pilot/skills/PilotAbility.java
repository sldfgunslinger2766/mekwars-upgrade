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

import java.util.Arrays;
import java.util.Collections;
import java.util.Comparator;
import java.util.List;

import jakarta.annotation.Nullable;
import megamek.common.options.IOption;
import megamek.common.options.OptionsConstants;
import megamek.common.options.PilotOptions;
import megamek.common.units.Crew;
import mekwars.common.Unit;

/**
 * All abilities of MegaMek that a pilot can have, each with the option that switches it on. The skills that only
 * MekWars has, such as Astech and Trait, are not part of this list; {@link PilotSkill} has their IDs.
 * <p>
 * The settings of the server, the windows of the client and of the administrators and the skills of the server come
 * from this list, so a new ability of MegaMek only needs a new entry here. Do not use the abbreviations of the skills
 * that only MekWars has (AT, NAG, NAP, GB, GL, GM, SV, TN, QS, GT and MT). An abbreviation must not contain "for",
 * because it is a part of the names of the settings.
 */
public enum PilotAbility {
    // Abilities with rules of their own for the battle value
    DODGE_MANEUVER(PilotSkill.DodgeManeuverSkillID, OptionsConstants.PILOT_DODGE_MANEUVER, "Dodge Maneuver", "DM",
          Types.MEK),
    MELEE_SPECIALIST(PilotSkill.MeleeSpecialistSkillID, OptionsConstants.PILOT_MELEE_SPECIALIST, "Melee Specialist",
          "MS", Types.MEK),
    PAIN_RESISTANCE(PilotSkill.PainResistanceSkillID, OptionsConstants.MISC_PAIN_RESISTANCE, "Pain Resistance", "PR",
          Types.MEK),
    MANEUVERING_ACE(PilotSkill.ManeuveringAceSkillID, OptionsConstants.PILOT_MANEUVERING_ACE, "Maneuvering Ace", "MA",
          Types.ALL),
    TACTICAL_GENIUS(PilotSkill.TacticalGeniusSkillID, OptionsConstants.MISC_TACTICAL_GENIUS, "Tactical Genius", "TG",
          Types.ALL),
    WEAPON_SPECIALIST(PilotSkill.WeaponSpecialistSkillID, OptionsConstants.GUNNERY_WEAPON_SPECIALIST,
          "Weapon Specialist", "WS", Types.ALL),
    IRON_MAN(PilotSkill.IronManSkillID, OptionsConstants.MISC_IRON_MAN, "Iron Man", "IM", Types.MEK),
    ENHANCED_INTERFACE(PilotSkill.EnhancedInterfaceID, OptionsConstants.MD_EI_IMPLANT, "Enhanced Interface", "EI",
          Types.ALL),
    EDGE(PilotSkill.EdgeSkillID, OptionsConstants.EDGE, "Edge", "ED", Types.MEK),
    CLAN_PILOT_TRAINING(PilotSkill.ClanPilotTrainingID, OptionsConstants.UNOFFICIAL_CLAN_PILOT_TRAINING,
          "Clan Pilot Training", "CPT", Types.NONE),
    VDNI(PilotSkill.VDNIID, OptionsConstants.MD_VDNI, "VDNI", "VDNI", Types.MEK_VEHICLE_AERO),
    BUFFERED_VDNI(PilotSkill.BufferedVDNIID, OptionsConstants.MD_BVDNI, "Buffered VDNI", "BVDNI",
          Types.MEK_VEHICLE_AERO),
    PAIN_SHUNT(PilotSkill.PainShuntID, OptionsConstants.MD_PAIN_SHUNT, "Pain Shunt", "PS", Types.ALL_BUT_PROTOMEK),

    // Movement and piloting
    ANIMAL_MIMICRY(25, OptionsConstants.PILOT_ANIMAL_MIMIC, "Animal Mimicry", "AM", Types.MEK_PROTOMEK, Choice.NONE),
    CROSS_COUNTRY(26, OptionsConstants.PILOT_CROSS_COUNTRY, "Cross-Country", "CC", Types.VEHICLE, Choice.NONE),
    HEAVY_LIFTER(27, OptionsConstants.PILOT_HVY_LIFTER, "Heavy Lifter", "HL", Types.MEK_PROTOMEK, Choice.NONE),
    HOPPING_JACK(28, OptionsConstants.PILOT_HOPPING_JACK, "Hopping Jack", "HJ", Types.MEK_VEHICLE_PROTOMEK,
          Choice.NONE),
    JUMPING_JACK(29, OptionsConstants.PILOT_JUMPING_JACK, "Jumping Jack", "JJ", Types.MEK_VEHICLE_PROTOMEK,
          Choice.NONE),
    HOT_DOG(30, OptionsConstants.PILOT_HOT_DOG, "Hot Dog", "HD", Types.MEK_AERO, Choice.NONE),
    MELEE_MASTER(31, OptionsConstants.PILOT_MELEE_MASTER, "Melee Master", "MM", Types.MEK_PROTOMEK, Choice.NONE),
    SHAKY_STICK(32, OptionsConstants.PILOT_SHAKY_STICK, "Shaky Stick", "SS", Types.VEHICLE_AERO, Choice.NONE),
    FOREST_RANGER(33, OptionsConstants.PILOT_TM_FOREST_RANGER, "Terrain Master: Forest Ranger", "TMFR", Types.GROUND,
          Choice.NONE),
    FROGMAN(34, OptionsConstants.PILOT_TM_FROGMAN, "Terrain Master: Frogman", "TMF", Types.MEK_PROTOMEK, Choice.NONE),
    MOUNTAINEER(35, OptionsConstants.PILOT_TM_MOUNTAINEER, "Terrain Master: Mountaineer", "TMM", Types.GROUND,
          Choice.NONE),
    NIGHTWALKER(36, OptionsConstants.PILOT_TM_NIGHTWALKER, "Terrain Master: Nightwalker", "TMN", Types.GROUND,
          Choice.NONE),
    SWAMP_BEAST(37, OptionsConstants.PILOT_TM_SWAMP_BEAST, "Terrain Master: Swamp Beast", "TMS", Types.GROUND,
          Choice.NONE),
    ZWEIHANDER(38, OptionsConstants.PILOT_ZWEIHANDER, "Zweihander", "ZW", Types.MEK, Choice.NONE),
    G_TOLERANCE(39, OptionsConstants.PILOT_ATOW_G_TOLERANCE, "G-Tolerance", "GTL", Types.AERO, Choice.NONE),
    WIND_WALKER(40, OptionsConstants.PILOT_WIND_WALKER, "Wind Walker", "WW", Types.FLYING, Choice.NONE),

    // Gunnery
    BLOOD_STALKER(41, OptionsConstants.GUNNERY_BLOOD_STALKER, "Blood Stalker", "BS", Types.ALL, Choice.NONE),
    CLUSTER_HITTER(42, OptionsConstants.GUNNERY_CLUSTER_HITTER, "Cluster Hitter", "CH", Types.ALL, Choice.NONE),
    CLUSTER_MASTER(43, OptionsConstants.GUNNERY_CLUSTER_MASTER, "Cluster Master", "CM", Types.ALL, Choice.NONE),
    GOLDEN_GOOSE(44, OptionsConstants.GUNNERY_GOLDEN_GOOSE, "Golden Goose", "GG", Types.AERO, Choice.NONE),
    GUNNERY_SPECIALIZATION(45, OptionsConstants.GUNNERY_SPECIALIST, "Gunnery Specialization", "GS", Types.ALL,
          Choice.WEAPON_KIND),
    MULTI_TASKER(46, OptionsConstants.GUNNERY_MULTI_TASKER, "Multi-Tasker", "MTK", Types.ALL, Choice.NONE),
    OBLIQUE_ARTILLERYMAN(47, OptionsConstants.GUNNERY_OBLIQUE_ARTILLERY, "Oblique Artilleryman", "OAR", Types.GROUND,
          Choice.NONE),
    OBLIQUE_ATTACKER(48, OptionsConstants.GUNNERY_OBLIQUE_ATTACKER, "Oblique Attacker", "OAT", Types.GROUND,
          Choice.NONE),
    RANGE_MASTER(49, OptionsConstants.GUNNERY_RANGE_MASTER, "Range Master", "RM", Types.ALL, Choice.RANGE),
    SANDBLASTER(50, OptionsConstants.GUNNERY_SANDBLASTER, "Sandblaster", "SB", Types.ALL, Choice.WEAPON),
    SNIPER(51, OptionsConstants.GUNNERY_SNIPER, "Sniper", "SN", Types.ALL, Choice.NONE),

    // Miscellaneous
    EAGLES_EYES(52, OptionsConstants.MISC_EAGLE_EYES, "Eagle's Eyes", "EE", Types.ALL, Choice.NONE),
    ENVIRONMENTAL_SPECIALIST(53, OptionsConstants.MISC_ENV_SPECIALIST, "Environmental Specialist", "ES", Types.ALL,
          Choice.ENVIRONMENT),
    FORWARD_OBSERVER(54, OptionsConstants.MISC_FORWARD_OBSERVER, "Forward Observer", "FO", Types.ALL, Choice.NONE),
    HUMAN_TRO(55, OptionsConstants.MISC_HUMAN_TRO, "Human TRO", "HT", Types.ALL, Choice.UNIT_KIND),
    COMBAT_SENSE(56, OptionsConstants.ATOW_COMBAT_SENSE, "Combat Sense", "CS", Types.ALL, Choice.NONE),
    COMBAT_PARALYSIS(57, OptionsConstants.ATOW_COMBAT_PARALYSIS, "Combat Paralysis", "CP", Types.ALL, Choice.NONE),
    FOOT_CAVALRY(58, OptionsConstants.INFANTRY_FOOT_CAV, "Foot Cavalry", "FC", Types.INFANTRY, Choice.NONE),
    URBAN_GUERRILLA(59, OptionsConstants.INFANTRY_URBAN_GUERRILLA, "Urban Guerrilla", "UG", Types.INFANTRY,
          Choice.NONE),

    // Unofficial
    SOME_LIKE_IT_HOT(60, OptionsConstants.UNOFFICIAL_SOME_LIKE_IT_HOT, "Some Like It Hot", "SLH", Types.MEK_AERO,
          Choice.NONE),
    WEATHERED(61, OptionsConstants.UNOFFICIAL_WEATHERED, "Weathered", "WE", Types.ALL, Choice.NONE),
    ALL_WEATHER(62, OptionsConstants.UNOFFICIAL_ALL_WEATHER, "All Weather", "AW", Types.ALL, Choice.NONE),
    BLIND_FIGHTER(63, OptionsConstants.UNOFFICIAL_BLIND_FIGHTER, "Blind Fighter", "BF", Types.ALL, Choice.NONE),
    SENSOR_GEEK(64, OptionsConstants.UNOFFICIAL_SENSOR_GEEK, "Sensor Geek", "SG", Types.ALL, Choice.NONE),
    SMALL_PILOT(65, OptionsConstants.UNOFFICIAL_SMALL_PILOT, "Small Pilot", "SP", Types.MEK_AERO, Choice.NONE);

    /** The value of a choice that is not made yet. MegaMek treats an ability with it as switched off. */
    public static final String NO_CHOICE = "None";

    /** What a pilot has to choose for an ability. */
    public enum Choice {
        /** The ability needs no choice. */
        NONE,
        /** A weapon of the unit that hits in clusters. */
        WEAPON,
        /** A kind of weapons. */
        WEAPON_KIND(Crew.SPECIAL_ENERGY, Crew.SPECIAL_BALLISTIC, Crew.SPECIAL_MISSILE),
        /** A range band. */
        RANGE(Crew.RANGEMASTER_MEDIUM, Crew.RANGEMASTER_LONG, Crew.RANGEMASTER_EXTREME),
        /** A condition of the planet. MegaMek does not offer hail to the player either. */
        ENVIRONMENT(Crew.ENVIRONMENT_SPECIALIST_FOG, Crew.ENVIRONMENT_SPECIALIST_LIGHT,
              Crew.ENVIRONMENT_SPECIALIST_RAIN, Crew.ENVIRONMENT_SPECIALIST_SNOW, Crew.ENVIRONMENT_SPECIALIST_WIND),
        /** A kind of units. */
        UNIT_KIND(Crew.HUMAN_TRO_MEK, Crew.HUMAN_TRO_AERO, Crew.HUMAN_TRO_VEE, Crew.HUMAN_TRO_BA);

        private final List<String> values;

        Choice(String... values) {
            this.values = List.of(values);
        }

        /** @return the values that MegaMek accepts, empty for {@link #NONE} and {@link #WEAPON} */
        public List<String> getValues() {
            return values;
        }
    }

    /** The unit types that have a setting for an ability. */
    private static final class Types {
        private static final List<Integer> NONE = List.of();
        private static final List<Integer> ALL = List.of(Unit.MEK, Unit.VEHICLE, Unit.INFANTRY, Unit.PROTOMEK,
              Unit.BATTLEARMOR, Unit.AERO);
        private static final List<Integer> ALL_BUT_PROTOMEK = List.of(Unit.MEK, Unit.VEHICLE, Unit.INFANTRY,
              Unit.BATTLEARMOR, Unit.AERO);
        private static final List<Integer> GROUND = List.of(Unit.MEK, Unit.VEHICLE, Unit.INFANTRY, Unit.PROTOMEK,
              Unit.BATTLEARMOR);
        /** Vehicles are VTOLs and WiGEs here, and ProtoMeks gliders. */
        private static final List<Integer> FLYING = List.of(Unit.MEK, Unit.VEHICLE, Unit.PROTOMEK, Unit.AERO);
        private static final List<Integer> MEK = List.of(Unit.MEK);
        private static final List<Integer> MEK_AERO = List.of(Unit.MEK, Unit.AERO);
        private static final List<Integer> MEK_PROTOMEK = List.of(Unit.MEK, Unit.PROTOMEK);
        private static final List<Integer> MEK_VEHICLE_AERO = List.of(Unit.MEK, Unit.VEHICLE, Unit.AERO);
        private static final List<Integer> MEK_VEHICLE_PROTOMEK = List.of(Unit.MEK, Unit.VEHICLE, Unit.PROTOMEK);
        private static final List<Integer> VEHICLE = List.of(Unit.VEHICLE);
        private static final List<Integer> VEHICLE_AERO = List.of(Unit.VEHICLE, Unit.AERO);
        private static final List<Integer> INFANTRY = List.of(Unit.INFANTRY);
        private static final List<Integer> AERO = List.of(Unit.AERO);
    }

    private final int id;
    private final String optionName;
    private final String displayName;
    private final String abbreviation;
    private final List<Integer> unitTypes;
    private final Choice choice;
    private final boolean flatBattleValue;

    /** Creates an ability whose choices and battle value have rules of their own in the server. */
    PilotAbility(int id, String optionName, String displayName, String abbreviation, List<Integer> unitTypes) {
        this(id, optionName, displayName, abbreviation, unitTypes, Choice.NONE, false);
    }

    /** Creates an ability that adds the flat value of a setting to the battle value. */
    PilotAbility(int id, String optionName, String displayName, String abbreviation, List<Integer> unitTypes,
          Choice choice) {
        this(id, optionName, displayName, abbreviation, unitTypes, choice, true);
    }

    PilotAbility(int id, String optionName, String displayName, String abbreviation, List<Integer> unitTypes,
          Choice choice, boolean flatBattleValue) {
        this.id = id;
        this.optionName = optionName;
        this.displayName = displayName;
        this.abbreviation = abbreviation;
        this.unitTypes = unitTypes;
        this.choice = choice;
        this.flatBattleValue = flatBattleValue;
    }

    /** @return the ability with this ID, or {@code null} if there is none */
    public static @Nullable PilotAbility fromId(int id) {
        return Arrays.stream(values()).filter(ability -> ability.id == id).findFirst().orElse(null);
    }

    /** @return the ability that this option of MegaMek switches on, or {@code null} if there is none */
    public static @Nullable PilotAbility fromOptionName(String optionName) {
        return Arrays.stream(values())
                     .filter(ability -> ability.optionName.equalsIgnoreCase(optionName))
                     .findFirst()
                     .orElse(null);
    }

    /** @return all abilities in the order of their names, for windows and tables */
    public static List<PilotAbility> sortedByName() {
        return Arrays.stream(values()).sorted(Comparator.comparing(PilotAbility::getDisplayName)).toList();
    }

    /** @return the number that stands for the ability in saved pilots and messages, see {@link PilotSkill#getId()} */
    public int getId() {
        return id;
    }

    /** @return the name of the option in MegaMek */
    public String getOptionName() {
        return optionName;
    }

    /** @return the name that players see and that commands accept */
    public String getDisplayName() {
        return displayName;
    }

    /** @return the short name, which commands accept too */
    public String getAbbreviation() {
        return abbreviation;
    }

    /** @return what the ability does, in the words of MegaMek. The lines are separated by {@code \n}. */
    public String getDescription() {
        IOption option = MegaMekOptions.ALL.getOption(optionName);
        return (option == null) ? "" : option.getDescription();
    }

    /** @return the unit types whose pilots can have the ability, such as {@link Unit#MEK}, as the settings allow */
    public List<Integer> getUnitTypes() {
        return Collections.unmodifiableList(unitTypes);
    }

    /** @return what the pilot has to choose for the ability */
    public Choice getChoice() {
        return choice;
    }

    /** @return {@code true} if the pilot has to choose something for the ability */
    public boolean hasChoice() {
        return choice != Choice.NONE;
    }

    /** @return {@code true} if the ability adds the value of {@link #getBattleValueSetting()} to the battle value */
    public boolean hasFlatBattleValue() {
        return flatBattleValue;
    }

    /**
     * @param unitType the type, such as {@link Unit#MEK}
     *
     * @return the name of the setting with the chance to gain the ability, or with its price if players buy abilities
     */
    public String getChanceSetting(int unitType) {
        return "chancefor" + abbreviation + "for" + Unit.getTypeClassDesc(unitType);
    }

    /** @return the name of the setting for {@link #hasFlatBattleValue()}, such as {@code JumpingJackBaseBVMod} */
    public String getBattleValueSetting() {
        return displayName.replaceAll("[^A-Za-z]", "") + "BaseBVMod";
    }

    /** Creates the options of MegaMek only when a description is needed. */
    private static final class MegaMekOptions {
        private static final PilotOptions ALL = new PilotOptions();
    }
}
