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

/*
 * MekWars - Copyright (C) 2004
 *
 * Derived from MegaMekNET (http://www.sourceforge.net/projects/megameknet)
 *
 * This program is free software; you can redistribute it and/or modify it under the terms of the GNU General Public License as published by the Free Software
 * Foundation; either version 2 of the License, or (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful, but WITHOUT ANY WARRANTY; without even the implied warranty of MERCHANTABILITY or FITNESS FOR
 * A PARTICULAR PURPOSE. See the GNU General Public License for more details.
 */

package mekwars.server.campaign.commands;

import java.util.function.UnaryOperator;

import mekwars.common.Unit;
import mekwars.common.campaign.pilot.PilotUpgradeCost;
import mekwars.common.campaign.pilot.skills.PilotSkill;
import mekwars.server.campaign.CampaignMain;
import mekwars.server.campaign.pilot.SPilot;
import mekwars.server.campaign.pilot.SPilotSkills;
import mekwars.server.campaign.pilot.skills.SPilotSkill;
import mekwars.server.campaign.pilot.skills.TraitSkill;
import mekwars.server.campaign.pilot.skills.WeaponSpecialistSkill;

public class PromotePilotCommand implements Command {

    int accessLevel = 0;
    String syntax = "promotepilot#unitid#skill";

    @Override
    public void process(java.util.StringTokenizer command, String Username) {

        if (accessLevel != 0) {
            int userLevel = CampaignMain.campaignMain.getServer().getUserLevel(Username);
            if (userLevel < getExecutionLevel()) {
                CampaignMain.campaignMain.toUser("AM:Insufficient access level for command. Level: " +
                                                       userLevel +
                                                       ". Required: " +
                                                       accessLevel +
                                                       ".", Username, true);
                return;
            }
        }

        mekwars.server.campaign.SUnit unit;
        mekwars.server.campaign.SPlayer player = CampaignMain.campaignMain.getPlayer(Username);
        String skill;
        int cost = 0;
        SPilot pilot;
        SPilotSkill ps = null;
        boolean isNextLevel = false;

        if (!player.getMyHouse().getBooleanConfig("PlayersCanBuyPilotUpgrades")) {
            return;
        }

        try {
            unit = player.getUnit(Integer.parseInt(command.nextToken()));
            skill = command.nextToken();
        } catch (Exception ex) {
            CampaignMain.campaignMain.toUser("AM:Improper format. Try: /c " + syntax, Username);
            return;
        }

        if (unit == null) {
            CampaignMain.campaignMain.toUser("AM:Cannot find that unit!", Username);
            return;
        }

        if (unit.hasVacantPilot()) {
            CampaignMain.campaignMain.toUser("AM:Unit " + unit.getModelName() + " has no pilot to promote!",
                  Username);
            return;
        }

        pilot = (SPilot) unit.getPilot();
        UnaryOperator<String> settings = player.getMyHouse()::getConfig;

        if (player.getMyHouse().getIntegerConfig("MaxPilotUpgrades") >= 0 &&
                  pilot.getSkills().size() >= player.getMyHouse().getIntegerConfig("MaxPilotUpgrades")) {
            CampaignMain.campaignMain.toUser("AM:" + pilot.getName() + " already has the maximum allowed skills",
                  Username,
                  true);
            return;
        }

        if (skill.trim().length() < 1) {
            CampaignMain.campaignMain.toUser("AM:A skill needs to be provided", Username, true);
            return;
        }

        //start code section 1 of 2 - Baruk Khazad! 20150929
        //disallow Promotion if unit is in army and player is not in reserve
        //this code belongs in both PromotePilotCommand.java and DemotePilotCommand.java
        boolean isInArmy = false;
        for (mekwars.server.campaign.SArmy currA : player.getArmies()) {
            if (currA.isUnitInArmy(unit)) {
                isInArmy = true;
                break;
            }
        }
        if (isInArmy && player.getDutyStatus() != mekwars.server.campaign.SPlayer.STATUS_RESERVE) {
            CampaignMain.campaignMain.toUser(
                  "AM:Your pilot is on patrol or fighting and needs to return to base for this training.",
                  Username,
                  true);
            return;
        }
        //end code section 1 of 2 - Baruk Khazad! 20150929

        if ((skill.equalsIgnoreCase("gunnery") && (pilot.getGunnery() <= 0))
                  || (skill.equalsIgnoreCase("piloting") && (pilot.getPiloting() <= 0))) {
            CampaignMain.campaignMain.toUser("AM:" + pilot.getName() + " cannot get any better.", Username);
            return;
        }

        if (skill.equalsIgnoreCase("gunnery")) {
            int gun = pilot.getGunnery();
            int piloting = pilot.getPiloting();

            if (pilot.getSkills().has(PilotSkill.NaturalAptitudeGunnerySkillID)) {
                gun++;
            }

            if (pilot.getSkills().has(PilotSkill.NaturalAptitudePilotingSkillID)) {
                piloting++;
            }

            if (piloting - (gun - 1) > 1 && player.getMyHouse().getBooleanConfig("PilotsMustLevelEvenly")) {
                CampaignMain.campaignMain.toUser(
                      "AM:You must evenly level your pilots skills. Try leveling piloting first.",
                      Username);
                return;
            }

            cost = PilotUpgradeCost.forSkill(pilot, pilot.getGunnery(), pilot.getPiloting(), true,
                  unit.getEntity(), settings);

        } else if (skill.equalsIgnoreCase("piloting")) {
            int gun = pilot.getGunnery();
            int piloting = pilot.getPiloting();

            if (pilot.getSkills().has(PilotSkill.NaturalAptitudeGunnerySkillID)) {
                gun++;
            }

            if (pilot.getSkills().has(PilotSkill.NaturalAptitudePilotingSkillID)) {
                piloting++;
            }

            if (gun - (piloting - 1) > 1 && player.getMyHouse().getBooleanConfig("PilotsMustLevelEvenly")) {
                CampaignMain.campaignMain.toUser(
                      "AM:You must evenly level your pilots skills. Try leveling gunnery first.",
                      Username);
                return;
            }

            cost = PilotUpgradeCost.forSkill(pilot, pilot.getGunnery(), pilot.getPiloting(), false,
                  unit.getEntity(), settings);

        } else {
            ps = SPilotSkills.getPilotSkill(skill);
            if (ps == null) {
                CampaignMain.campaignMain.toUser("AM:There is no skill " + skill + ".", Username);
                return;
            }

            skill = ps.getName();
            if (pilot.getSkills().has(ps.getId())) {
                isNextLevel = true;
                // Astech only has levels with the advanced repair
                if ((ps.getId() == PilotSkill.AsTechSkillID)
                          && (pilot.getSkills().getPilotSkill(PilotSkill.AsTechSkillID).getLevel() >= 0)) {

                    ps = (SPilotSkill) pilot.getSkills().getPilotSkill(PilotSkill.AsTechSkillID);
                    if (ps.getLevel() >= 2) {
                        CampaignMain.campaignMain.toUser("AM:You cannot raise your pilots AstechSkill any higher!",
                              Username);
                        return;
                    }

                    cost = player.getMyHouse()
                                 .getIntegerConfig("chancefor" +
                                                         ps.getAbbreviation() +
                                                         "for" +
                                                         Unit.getTypeClassDesc(unit.getType()));
                    cost *= ps.getLevel() + 2;
                } else if (ps.getId() == PilotSkill.EdgeSkillID) {
                    ps = (SPilotSkill) pilot.getSkills().getPilotSkill(PilotSkill.EdgeSkillID);
                    if (ps.getLevel() >= player.getMyHouse().getIntegerConfig("MaxEdgeChanges")) {
                        CampaignMain.campaignMain.toUser("AM:You cannot raise your pilots Edge any higher!",
                              Username);
                        return;
                    }
                    cost = player.getMyHouse()
                                 .getIntegerConfig("chancefor" +
                                                         ps.getAbbreviation() +
                                                         "for" +
                                                         Unit.getTypeClassDesc(unit.getType()));
                    cost *= ps.getLevel() + 1;
                } else {
                    CampaignMain.campaignMain.toUser("AM:Your pilot already has that skill!", Username);
                    return;
                }
            } else {
                cost = player.getMyHouse()
                             .getIntegerConfig("chancefor" +
                                                     ps.getAbbreviation() +
                                                     "for" +
                                                     Unit.getTypeClassDesc(unit.getType()));
            }

        }

        cost = PilotUpgradeCost.withDiscount(pilot, cost, settings);
        boolean isPaidWithCBills = PilotUpgradeCost.isPaidWithCBills(settings);
        if (isPaidWithCBills) {
            cost = PilotUpgradeCost.toCBills(cost, settings);
        }

        if (cost <= 0) {
            CampaignMain.campaignMain.toUser("AM:" + pilot.getName() + " can not purchase that skill", Username);
            return;
        }

        if (isPaidWithCBills && (player.getMoney() < cost)) {
            CampaignMain.campaignMain.toUser("AM:You need " +
                                                   CampaignMain.campaignMain.moneyOrFluMessage(true, true, cost) +
                                                   " to train " +
                                                   pilot.getName() +
                                                   ".", Username);
            return;
        }

        if (!isPaidWithCBills && (pilot.getExperience() < cost)) {
            CampaignMain.campaignMain.toUser("AM:" +
                                                   pilot.getName() +
                                                   " does not have enough experience to purchase that skill",
                  Username);
            return;
        }

        if (skill.equalsIgnoreCase("gunnery")) {
            pilot.setGunnery(pilot.getGunnery() - 1);
        } else if (skill.equalsIgnoreCase("piloting")) {
            pilot.setPiloting(pilot.getPiloting() - 1);
        } else {
            // special accomidation for WS and Trait
            if (ps instanceof WeaponSpecialistSkill) {
                ((WeaponSpecialistSkill) ps).assignWeapon(unit.getEntity(), pilot);
            } else if (ps instanceof TraitSkill) {
                ((TraitSkill) ps).assignTrait(pilot);
            }

            if (isNextLevel) {
                ps.setLevel(ps.getLevel() + 1);
            } else {
                ps.addToPilot(pilot);
                ps.modifyPilot(pilot);
            }
        }

        if (isPaidWithCBills) {
            player.addMoney(-cost);
        } else {
            pilot.setExperience(pilot.getExperience() - cost);
        }

        unit.setPilot(pilot);

        CampaignMain.campaignMain.toUser("AM:Skill " +
                                               skill +
                                               " purchased for pilot " +
                                               pilot.getName() +
                                               " for " +
                                               (isPaidWithCBills ?
                                                      CampaignMain.campaignMain.moneyOrFluMessage(true, true, cost) :
                                                      cost + " exp") +
                                               ".", Username);
        CampaignMain.campaignMain.toUser("PL|UU|" + unit.getId() + "|" + unit.toString(true), Username, false);
        //start code section 2 of 2 - Baruk Khazad! 20150929
        // correct the BV of any army which contains the unit
        for (mekwars.server.campaign.SArmy currA : player.getArmies()) {
            if (currA.isUnitInArmy(unit)) {
                currA.setBV(0);
                CampaignMain.campaignMain.toUser("PL|SAD|" + currA.toString(true, "%"), player.getName(), false);
                CampaignMain.campaignMain.getOpsManager().checkOperations(currA, true);
            }
        }
        //end code section 2 of 2 - Baruk Khazad! 20150929

    }// end process()

    @Override
    public int getExecutionLevel() {
        return accessLevel;
    }

    @Override
    public void setExecutionLevel(int i) {
        accessLevel = i;
    }

    @Override
    public String getSyntax() {
        return syntax;
    }

}
