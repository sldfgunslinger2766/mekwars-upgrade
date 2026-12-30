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
 * This program is free software; you can redistribute it and/or modify it
 * under the terms of the GNU General Public License as published by the Free
 * Software Foundation; either version 2 of the License, or (at your option)
 * any later version.
 *
 * This program is distributed in the hope that it will be useful, but
 * WITHOUT ANY WARRANTY; without even the implied warranty of MERCHANTABILITY
 * or FITNESS FOR A PARTICULAR PURPOSE. See the GNU General Public License
 * for more details.
 */

package mekwars.server.campaign.commands.admin;

import mekwars.server.campaign.CampaignMain;
import mekwars.server.campaign.pilot.SPilot;
import mekwars.server.campaign.pilot.SPilotSkills;
import mekwars.server.campaign.pilot.skills.SPilotSkill;
import mekwars.server.campaign.pilot.skills.TraitSkill;

// syntanx /c createunit#filename#flavortext#gunnery#pilot#skill1,skill2,skill3
/**
 * Creates a pilot, with given or random skills, in the personal pilot queue of a player.
 */
public class CreatePilotCommand implements mekwars.server.campaign.commands.Command {

    int accessLevel = mekwars.server.MWChatServer.auth.IAuthenticator.ADMIN;
    String syntax = "target player#gunnery#pilot#weightclass#type#skill1,skill2,skill3[Random]";

    @Override
    public String getSyntax() {return syntax;}

    @Override
    public void process(java.util.StringTokenizer command, String Username) {

        //access level check
        int userLevel = CampaignMain.campaignMain.getServer().getUserLevel(Username);
        if (userLevel < getExecutionLevel()) {
            CampaignMain.campaignMain.toUser("AM:Insufficient access level for command. Level: " +
                                                   userLevel +
                                                   ". Required: " +
                                                   accessLevel +
                                                   ".", Username, true);
            return;
        }


        mekwars.server.campaign.SPlayer p = CampaignMain.campaignMain.getPlayer(Username);
        mekwars.server.campaign.SHouse h = p.getMyHouse();

        if (!h.getBooleanConfig("AllowPersonalPilotQueues")) {return;}

        mekwars.server.campaign.SPlayer target;
        String gunnery;
        String piloting;
        int type;
        int weight;

        try {
            target = CampaignMain.campaignMain.getPlayer(command.nextToken());
            gunnery = command.nextToken();
            piloting = command.nextToken();
            type = mekwars.server.campaign.SUnit.getTypeIDForName(command.nextToken());
            weight = mekwars.server.campaign.SUnit.getWeightIDForName(command.nextToken());
        } catch (Exception ex) {
            CampaignMain.campaignMain.toUser(syntax, Username);
            return;
        }

        if (target == null) {
            CampaignMain.campaignMain.toUser("Cannot find target player", Username);
            return;
        }

        if (target.getPersonalPilotQueue().getPilotQueue(type, weight).size() > 0
                  && !h.getBooleanConfig("AllowPlayerToBuyPilotsFromHouseWhenPoolIsFull")) {
            CampaignMain.campaignMain.toUser("AM:" +
                                                   target.getName() +
                                                   " does not have enough room for a new pilot.", Username, true);
            return;
        }

        SPilot pilot = null;
        pilot = new SPilot(SPilot.getRandomPilotName(CampaignMain.campaignMain.getRandom(),
                    target.getMyHouse().getAbbreviation()),
              Integer.parseInt(gunnery),
              Integer.parseInt(piloting));

        pilot.setCurrentFaction("Common");
        if (command.hasMoreTokens()) {
            String skillTokens = command.nextToken();
            java.util.StringTokenizer skillList = new java.util.StringTokenizer(skillTokens, ",");

            while (skillList.hasMoreTokens()) {
                String skill = skillList.nextToken();
                SPilotSkill pSkill = null;
                if (skill.equalsIgnoreCase("random")) {pSkill = SPilotSkills.getRandomSkill(pilot, type);} else {
                    pSkill = SPilotSkills.getPilotSkill(skill);
                }

                if (pSkill != null) {
                    if (pSkill instanceof TraitSkill) {
                        ((TraitSkill) pSkill).assignTrait(pilot);
                    }
                    pSkill.addToPilot(pilot);
                    pSkill.modifyPilot(pilot);
                }
            }
        }

        target.getPersonalPilotQueue().addPilot(pilot, type, weight);
        CampaignMain.campaignMain.toUser("PL|AP2PPQ|" + type + "|" + weight + "|" + pilot.toFileFormat("#", true),
              target.getName(),
              false);

        CampaignMain.campaignMain.toUser("AM:" +
                                               mekwars.server.campaign.SUnit.getWeightClassDesc(weight) +
                                               " " +
                                               mekwars.server.campaign.SUnit.getTypeClassDesc(type) +
                                               " Pilot created: " +
                                               pilot.getName() +
                                               " for " +
                                               target.getName() +
                                               " (" +
                                               gunnery +
                                               "/" +
                                               piloting +
                                               ") [" +
                                               pilot.getSkillString(true) +
                                               "].", Username);
        CampaignMain.campaignMain.toUser("AM:" +
                                               Username +
                                               " has created a " +
                                               mekwars.server.campaign.SUnit.getWeightClassDesc(weight) +
                                               " " +
                                               mekwars.server.campaign.SUnit.getTypeClassDesc(type) +
                                               " pilot for you.  " +
                                               pilot.getName() +
                                               " (" +
                                               gunnery +
                                               "/" +
                                               piloting +
                                               ") [" +
                                               pilot.getSkillString(true) +
                                               "]", target.getName());
        CampaignMain.campaignMain.doSendModMail("NOTE",
              Username +
                    " created a " +
                    mekwars.server.campaign.SUnit.getWeightClassDesc(weight) +
                    " " +
                    mekwars.server.campaign.SUnit.getTypeClassDesc(type) +
                    " pilot for " +
                    target.getName() +
                    ".  " +
                    pilot.getName() +
                    " (" +
                    gunnery +
                    "/" +
                    piloting +
                    ") [" +
                    pilot.getSkillString(true) +
                    "]");
    }

    @Override
    public int getExecutionLevel() {return accessLevel;}

    @Override
    public void setExecutionLevel(int i) {accessLevel = i;}
}
