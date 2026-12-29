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
import java.util.Vector;

import megamek.logging.MMLogger;
import mekwars.common.campaign.pilot.skills.PilotAbility;
import mekwars.common.campaign.pilot.skills.PilotSkill;
import mekwars.server.campaign.CampaignMain;
import mekwars.server.campaign.pilot.skills.*;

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
        pilotSkills.put(PilotSkill.IronManSkillID, (new IronManSkill(PilotSkill.IronManSkillID)));
        pilotSkills.put(PilotSkill.TacticalGeniusSkillID, (new TacticalGeniusSkill(PilotSkill.TacticalGeniusSkillID)));
        pilotSkills.put(PilotSkill.WeaponSpecialistSkillID,
              (new WeaponSpecialistSkill(PilotSkill.WeaponSpecialistSkillID)));
        pilotSkills.put(PilotSkill.EnhancedInterfaceID, (new EnhancedInterfaceSkill(PilotSkill.EnhancedInterfaceID)));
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
        while (it.hasNext()) {
            total += Math.max(0, getChance(it.next(), unitType, sPilot));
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
                int chance = getChance(skill, unitType, sPilot);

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
     * @return the chance to gain the skill, which is 0 if it is not meant for the type of unit
     */
    private static int getChance(SPilotSkill skill, int unitType, SPilot pilot) {
        return skill.isMeantFor(unitType) ? skill.getChance(unitType, pilot) : 0;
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
     * @return a new skill with the lowest level for Edge, otherwise the same skill
     */
    private static SPilotSkill ownSkill(SPilotSkill skill) {
        if (skill instanceof EdgeSkill) {
            EdgeSkill edge = new EdgeSkill(PilotSkill.EdgeSkillID);
            edge.setLevel(1);
            return edge;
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
