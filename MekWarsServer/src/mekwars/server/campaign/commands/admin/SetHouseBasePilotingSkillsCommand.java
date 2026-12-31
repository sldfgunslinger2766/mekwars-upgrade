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
 * MekWars - Copyright (C) 2006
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

import mekwars.common.Unit;
import mekwars.server.campaign.CampaignMain;

//Syntax sethousebasepilotingskills house#pilotType#Skill$Skill
/**
 * Sets the pilot skills that new pilots of a faction receive, for one type of units.
 */
public class SetHouseBasePilotingSkillsCommand implements mekwars.server.campaign.commands.Command {

    int accessLevel = mekwars.server.MWChatServer.auth.IAuthenticator.ADMIN;
    String syntax = "Faction Name#[Mek,Vehicle,Infantry,Proto,BattleArmor,Aero]#PilotingSkill$PilotingSkill";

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

        mekwars.server.campaign.SHouse house;
        int pilotType;
        String skills = "";

        try {
            house = CampaignMain.campaignMain.getHouseFromPartialString(command.nextToken(), Username);
            pilotType = Unit.getTypeIDForName(command.nextToken());
            skills = command.nextToken() + "$";
        } catch (Exception ex) {
            CampaignMain.campaignMain.toUser(syntax, Username);
            return;
        }

        if (house == null) {return;}

        if (pilotType >= Unit.MAX_BUILD || pilotType < 0) {
            CampaignMain.campaignMain.toUser(syntax, Username);
            return;
        }

        house.getPilotQueues().setBasePilotSkill(skills, pilotType);

        house.updated();
        //log, and inform mods.
        CampaignMain.campaignMain.toUser("You added a piloting skill for unit " +
                                               Unit.getTypeClassDesc(pilotType) +
                                               " for house " +
                                               house.getName() +
                                               " to " +
                                               skills, Username);
        CampaignMain.campaignMain.doSendModMail("NOTE",
              Username +
                    " has added a piloting skill for unit " +
                    Unit.getTypeClassDesc(pilotType) +
                    " for house " +
                    house.getName() +
                    " to " +
                    skills +
                    ".");

    }//end process

    @Override
    public int getExecutionLevel() {return accessLevel;}

    @Override
    public void setExecutionLevel(int i) {accessLevel = i;}
}
