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


import java.util.Hashtable;
import java.util.Iterator;
import java.util.StringTokenizer;
import java.util.Vector;

import megamek.logging.MMLogger;
import mekwars.common.campaign.pilot.skills.PilotAbility;
import mekwars.common.campaign.pilot.skills.PilotSkill;
import mekwars.server.campaign.CampaignMain;
import mekwars.server.campaign.pilot.skills.*;

/**
 * All skills that pilots can have. It finds a skill by its number or name, and chooses random ones by the chances in
 * the settings.
 */
public class SPilotSkills {
    private static final Hashtable<Integer, SPilotSkill> pilotSkills = new Hashtable<>();
    private static final MMLogger LOGGER = MMLogger.create(SPilotSkills.class);

    public static void initializePilotSkills() {
        // PilotSkills
        pilotSkills.put(PilotSkill.DodgeManeuverSkillID, (new DodgeManeuverSkill(PilotSkill.DodgeManeuverSkillID)));
        pilotSkills.put(PilotSkill.ManeuveringAceSkillID, (new ManeuveringAceSkill(PilotSkill.ManeuveringAceSkillID)));
        pilotSkills.put(PilotSkill.MeleeSpecialistSkillID,
              (new MeleeSpecialistSkill(PilotSkill.MeleeSpecialistSkillID)));
        pilotSkills.put(PilotSkill.PainResistanceSkillID, (new PainResistanceSkill(PilotSkill.PainResistanceSkillID)));
        pilotSkills.put(PilotSkill.AsTechSkillID, (new AstechSkill(PilotSkill.AsTechSkillID)));
        pilotSkills.put(PilotSkill.NaturalAptitudeGunnerySkillID,
              (new NaturalAptitudeGunnerySkill(PilotSkill.NaturalAptitudeGunnerySkillID)));
        pilotSkills.put(PilotSkill.NaturalAptitudePilotingSkillID,
              (new NaturalAptitudePilotingSkill(PilotSkill.NaturalAptitudePilotingSkillID)));
        pilotSkills.put(PilotSkill.IronManSkillID, (new IronManSkill(PilotSkill.IronManSkillID)));
        pilotSkills.put(PilotSkill.GunneryBallisticSkillID,
              (new GunneryBallisticSkill(PilotSkill.GunneryBallisticSkillID)));
        pilotSkills.put(PilotSkill.GunneryLaserSkillID, (new GunneryLaserSkill(PilotSkill.GunneryLaserSkillID)));
        pilotSkills.put(PilotSkill.GunneryMissileSkillID, (new GunneryMissileSkill(PilotSkill.GunneryMissileSkillID)));
        pilotSkills.put(PilotSkill.TacticalGeniusSkillID, (new TacticalGeniusSkill(PilotSkill.TacticalGeniusSkillID)));
        pilotSkills.put(PilotSkill.WeaponSpecialistSkillID,
              (new WeaponSpecialistSkill(PilotSkill.WeaponSpecialistSkillID)));
        pilotSkills.put(PilotSkill.SurvivalistSkillID, (new SurvivalistSkill(PilotSkill.SurvivalistSkillID)));
        pilotSkills.put(PilotSkill.TraitID, (new TraitSkill(PilotSkill.TraitID)));
        pilotSkills.put(PilotSkill.EnhancedInterfaceID, (new EnhancedInterfaceSkill(PilotSkill.EnhancedInterfaceID)));
        pilotSkills.put(PilotSkill.QuickStudyID, (new QuickStudySkill(PilotSkill.QuickStudyID)));
        pilotSkills.put(PilotSkill.GiftedID, (new GiftedSkill(PilotSkill.GiftedID)));
        pilotSkills.put(PilotSkill.MedTechID, (new MedTechSkill(PilotSkill.MedTechID)));
        pilotSkills.put(PilotSkill.EdgeSkillID, (new EdgeSkill(PilotSkill.EdgeSkillID)));
        pilotSkills.put(PilotSkill.ClanPilotTrainingID, (new ClanPilotTrainingSkill(PilotSkill.ClanPilotTrainingID)));
        pilotSkills.put(PilotSkill.VDNIID, (new VDNI(PilotSkill.VDNIID)));
        pilotSkills.put(PilotSkill.BufferedVDNIID, (new BufferedVDNI(PilotSkill.BufferedVDNIID)));
        pilotSkills.put(PilotSkill.PainShuntID, (new PainShunt(PilotSkill.PainShuntID)));

        // the other abilities of MegaMek need no rules of their own
        for (PilotAbility ability : PilotAbility.values()) {
            if (ability.hasFlatBattleValue()) {
                pilotSkills.put(ability.getId(), new MegaMekAbilitySkill(ability));
            }
        }
    }

    public static SPilotSkill getRandomSkill(SPilot sPilot, int unitType) {
        int total = 0;

        Iterator<SPilotSkill> it = pilotSkills.values().iterator();
        Hashtable<Integer, Integer> skillTable = new Hashtable<>();
        if (sPilot.getSkills().has(PilotSkill.TraitID)) {
            String trait = sPilot.getTraitName();

            if (trait.contains("*")) {
                trait = trait.substring(0, trait.indexOf("*"));
            }

            Vector<String> traitsList = CampaignMain.campaignMain.getFactionTraits(sPilot.getCurrentFaction());
            traitsList.trimToSize();

            for (String traitNames : traitsList) {
                StringTokenizer traitName = new StringTokenizer(traitNames, "*");
                String traitString = traitName.nextToken();
                if (traitString.equalsIgnoreCase(trait)) {
                    while (traitName.hasMoreElements()) {
                        int traitID = Integer.parseInt(traitName.nextToken());
                        int traitMod = Integer.parseInt(traitName.nextToken());
                        skillTable.put(traitID, traitMod);
                    }
                }
            }
        }

        // check for trait mods and add them
        while (it.hasNext()) {
            total += Math.max(0, getChance(it.next(), skillTable, unitType, sPilot));
        }

        if (total == 0) {
            return null;
        }
        /*
         * int rnd = 1; if (total > 1) rnd = getR().nextInt(total) + 1;
         */
        it = pilotSkills.values().iterator();
        Vector<SPilotSkill> skillBuilder = new Vector<>(total, 1);

        try {
            while (it.hasNext()) {
                SPilotSkill skill = it.next();
                int chance = getChance(skill, skillTable, unitType, sPilot);

                for (int pos = 0; pos < chance; pos++) {
                    skillBuilder.add(skill);
                }
                skillBuilder.trimToSize();
            }

            return ownSkill(skillBuilder.elementAt(CampaignMain.campaignMain.getRandomNumber(skillBuilder.size())));
        } catch (Exception ex) {
            LOGGER.error(ex,
                  String.format("Problems during skill earning! Skill Table Size = %s total = %s", skillBuilder.size(), total));
            return null;
        }
    }

    /**
     * @param traitMods what the trait of the pilot adds to the chance, by the ID of the skill
     *
     * @return the chance to gain the skill. A trait does not help with a skill that the pilot has already, or that
     *       is not meant for the type of unit.
     */
    private static int getChance(SPilotSkill skill, Hashtable<Integer, Integer> traitMods, int unitType, SPilot pilot) {
        if (!skill.isMeantFor(unitType)) {
            return 0;
        }

        int chance = skill.getChance(unitType, pilot);
        if ((chance == 0) && pilot.getSkills().has(skill)) {
            return 0;
        }
        return chance + traitMods.getOrDefault(skill.getId(), 0);
    }

    /**
     * Create a skill from a string. Used by CreateUnitCommand.
     */
    public static SPilotSkill getPilotSkill(String skill) {
        for (SPilotSkill pSkill : pilotSkills.values()) {
            if (pSkill.getName().equalsIgnoreCase(skill) || pSkill.getAbbreviation().equalsIgnoreCase(skill)) {
                return ownSkill(pSkill);
            }
        }

        return null;
    }

    /**
     * Skills with levels must not be shared by pilots, so everybody gets a new one.
     *
     * @return a new skill with the lowest level for Edge and Astech, otherwise the same skill
     */
    private static SPilotSkill ownSkill(SPilotSkill skill) {
        if (skill instanceof EdgeSkill) {
            EdgeSkill edge = new EdgeSkill(PilotSkill.EdgeSkillID);
            edge.setLevel(1);
            return edge;
        }
        if (skill instanceof AstechSkill) {
            AstechSkill astech = new AstechSkill(PilotSkill.AsTechSkillID);
            astech.setLevel(-1);
            return astech;
        }
        return skill;
    }

    /**
     * Get a pilot skill by ID number. Used to unstring SPilots in pfiles.
     */
    public static SPilotSkill getPilotSkill(int id) {
        return ownSkill(pilotSkills.get(id));
    }
}
