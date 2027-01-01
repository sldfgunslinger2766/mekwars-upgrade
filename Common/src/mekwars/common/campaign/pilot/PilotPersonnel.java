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
package mekwars.common.campaign.pilot;

import megamek.common.battleArmor.BattleArmor;
import megamek.common.options.IOption;
import megamek.common.units.ConvFighter;
import megamek.common.units.Entity;
import megamek.common.units.Infantry;
import megamek.common.units.Jumpship;
import megamek.common.units.LandAirMek;
import megamek.common.units.ProtoMek;
import megamek.common.units.SmallCraft;
import megamek.common.units.Tank;
import mekhq.campaign.personnel.Person;
import mekhq.campaign.personnel.enums.PersonnelRole;
import mekhq.campaign.personnel.skills.Skill;
import mekhq.campaign.personnel.skills.SkillType;
import mekhq.campaign.universe.Factions;
import mekwars.common.MegaMekPilotOption;
import mekwars.common.campaign.pilot.skills.PilotAbility;
import mekwars.common.campaign.pilot.skills.PilotSkill;

/**
 * Connects the pilots of MekWars with the personnel of MekHQ.
 *
 * <p>MekWars keeps and saves its own {@link Pilot}. When code of MekHQ needs a {@link Person}, {@link #createPerson}
 * makes one. It is a copy: changes to it do not reach the pilot. It is not kept for every pilot, because it takes about
 * 20 KB, against thousands of pilots in a campaign. It has no MekHQ {@code Campaign}, so methods that need one (such as
 * {@code awardXP} and {@code writeToXML}) cannot be used.</p>
 */
// TODO (Warchest): one pilot stands for the whole crew of a unit, which is enough for the rules of the Chaos Campaign.
//  Every crew needs a fixed type, and a unit may only take crews of its type. Only units with several pilots (such as tripods
//  and QuadVees) need more than one entry; UnitUtils.createEntityPilot and SUnit.setPilot have to change for them.
public final class PilotPersonnel {
    private static boolean areFactionsLoaded = false;

    private PilotPersonnel() {
    }

    /**
     * Finds the MekHQ role of the pilot of a unit. As long as one pilot stands for the whole crew, this is the role of
     * the one who drives or flies the unit.
     *
     * @param entity the unit
     *
     * @return the role, as MekHQ gives it to the driver of such a unit
     */
    public static PersonnelRole getRole(Entity entity) {
        return switch (entity) {
            case LandAirMek ignored -> PersonnelRole.LAM_PILOT;
            case Tank tank when tank.getMovementMode().isMarine() -> PersonnelRole.VEHICLE_CREW_NAVAL;
            case Tank tank when tank.getMovementMode().isVTOL() -> PersonnelRole.VEHICLE_CREW_VTOL;
            case Tank ignored -> PersonnelRole.VEHICLE_CREW_GROUND;
            case ConvFighter ignored -> PersonnelRole.CONVENTIONAL_AIRCRAFT_PILOT;
            case SmallCraft ignored -> PersonnelRole.VESSEL_PILOT;
            case Jumpship ignored -> PersonnelRole.VESSEL_PILOT;
            case BattleArmor ignored -> PersonnelRole.BATTLE_ARMOUR;
            case Infantry ignored -> PersonnelRole.SOLDIER;
            case ProtoMek ignored -> PersonnelRole.PROTOMEK_PILOT;
            default -> entity.isAerospace() ? PersonnelRole.AEROSPACE_PILOT : PersonnelRole.MEKWARRIOR;
        };
    }

    /**
     * Makes a person of MekHQ from a pilot, with the name, role, gunnery, piloting, wounds and MegaMek abilities.
     * Abilities that only MekWars has, such as Quick Study, are left out.
     *
     * @param pilot       the pilot
     * @param entity      the unit of the pilot, which decides the role and the kind of skills
     * @param factionCode MegaMek's code of the faction, for example FS
     *
     * @return a new person
     */
    public static Person createPerson(Pilot pilot, Entity entity, String factionCode) {
        loadFactions();
        String name = pilot.getName().trim();
        int surnameStart = name.lastIndexOf(' ') + 1;
        Person person = new Person(name.substring(0, surnameStart).trim(), name.substring(surnameStart), null,
              factionCode);
        person.setPrimaryRoleDirect(getRole(entity));
        addSkill(person, SkillType.getGunnerySkillFor(entity), pilot.getGunnery());
        addSkill(person, SkillType.getDrivingSkillFor(entity), pilot.getPiloting());
        person.setHits(pilot.getHits());
        for (MegaMekPilotOption ability : pilot.getMegaMekOptions()) {
            copyAbility(pilot, ability, person);
        }
        return person;
    }

    /** A person asks MekHQ for the faction. MekHQ only reads its factions when a campaign of MekHQ starts. */
    private static synchronized void loadFactions() {
        if (!areFactionsLoaded) {
            areFactionsLoaded = true;
            if (Factions.getInstance().getFactions().isEmpty()) {
                Factions.setInstance(Factions.loadDefault(false));
            }
        }
    }

    private static void addSkill(Person person, String skillName, int value) {
        SkillType type = getSkillType(skillName);
        int level = getLevel(type, value);
        // MekHQ has levels 0 to 10. The bonus keeps values outside of them, such as the 99 of a vacant unit.
        person.addSkill(skillName, new Skill(type, level, type.getTarget() - level - value));
    }

    private static void copyAbility(Pilot pilot, MegaMekPilotOption ability, Person person) {
        IOption option = person.getOptions().getOption(ability.getMegaMekName());
        if (option == null) {
            return;
        }
        switch (option.getType()) {
            case IOption.BOOLEAN -> option.setValue(ability.isValue());
            case IOption.INTEGER -> option.setValue(
                  pilot.getSkills().getPilotSkill(PilotSkill.EdgeSkillID)
                        .getLevel());
            default -> {
                PilotAbility choice = PilotAbility.fromOptionName(ability.getMegaMekName());
                boolean hasChoice = (choice != null) && choice.hasChoice();
                option.setValue(hasChoice ? pilot.getAbilityChoice(choice.getId()) : pilot.getWeapon());
            }
        }
    }

    /**
     * Gives what MekHQ asks for the next better value of a skill.
     *
     * @param skillName the name of the skill in {@link SkillType}
     * @param value     the present value; lower is better
     *
     * @return the cost in experience of MekHQ, 0 or less if the skill cannot improve
     */
    static int getImprovementCost(String skillName, int value) {
        SkillType type = getSkillType(skillName);
        return new Skill(type, getLevel(type, value), 0).getCostToImprove();
    }

    /** MekHQ counts levels upwards from its target number, MekWars keeps the number to roll. */
    private static int getLevel(SkillType type, int value) {
        return Math.clamp(type.getTarget() - value, 0, SkillType.NUM_LEVELS - 1);
    }

    /** MekHQ only fills its list of skills when a campaign of MekHQ starts. */
    private static synchronized SkillType getSkillType(String skillName) {
        if ((SkillType.lookupHash == null) || SkillType.lookupHash.isEmpty()) {
            SkillType.initializeTypes();
        }
        return SkillType.getType(skillName);
    }
}
