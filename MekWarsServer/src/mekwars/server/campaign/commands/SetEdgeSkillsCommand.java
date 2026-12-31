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

package mekwars.server.campaign.commands;


import mekwars.common.campaign.pilot.skills.PilotSkill;
import mekwars.server.campaign.CampaignMain;
import mekwars.server.campaign.pilot.SPilot;
import mekwars.server.campaign.pilot.skills.EdgeSkill;

/**
 * Sets when a pilot with the Edge skill uses it: for through-armor critical hits, knockouts, head hits and explosions.
 */
public class SetEdgeSkillsCommand implements Command {

    int accessLevel = 0;
    String syntax = "";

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

        mekwars.server.campaign.SPlayer p = CampaignMain.campaignMain.getPlayer(Username);

        int unitid = 0;//ID# of the mek which is to set autoeject;
        SPilot pilot = null;
        boolean edge_when_tac = true;
        boolean edge_when_ko = true;
        boolean edge_when_headhit = true;
        boolean edge_when_explosion = true;

        try {
            unitid = Integer.parseInt(command.nextToken());
        }//end try
        catch (NumberFormatException ex) {
            CampaignMain.campaignMain.toUser(
                  "AM:SetEdgeSkills command failed. Check your input. It should be something like this: /c SetEdgeSkills#unitid#true/false#true/false#true/false#true/false",
                  Username,
                  true);
            return;
        }//end catch

        try {
            edge_when_tac = Boolean.parseBoolean(command.nextToken());
            edge_when_ko = Boolean.parseBoolean(command.nextToken());
            edge_when_headhit = Boolean.parseBoolean(command.nextToken());
            edge_when_explosion = Boolean.parseBoolean(command.nextToken());
        }//end try
        catch (Exception ex) {
            CampaignMain.campaignMain.toUser(
                  "AM:SetAutoEject Command failed. Check your input. It should be something like this: /c SetEdgeSkills#unitid#true/false#true/false#true/false#true/false",
                  Username,
                  true);
            return;
        }//end catch

        mekwars.server.campaign.SUnit unit = Answers.findUnit(p, unitid, Username);
        if (unit == null) {
            return;
        }
        pilot = (SPilot) unit.getPilot();

        if (!pilot.getSkills().has(PilotSkill.EdgeSkillID)) {return;}

        ((EdgeSkill) pilot.getSkills().getPilotSkill(PilotSkill.EdgeSkillID)).setTac(edge_when_tac);
        ((EdgeSkill) pilot.getSkills().getPilotSkill(PilotSkill.EdgeSkillID)).setKO(edge_when_ko);
        ((EdgeSkill) pilot.getSkills().getPilotSkill(PilotSkill.EdgeSkillID)).setHeadHit(edge_when_headhit);
        ((EdgeSkill) pilot.getSkills().getPilotSkill(PilotSkill.EdgeSkillID)).setExplosion(edge_when_explosion);

        p.setSave();
        CampaignMain.campaignMain.toUser("PL|UU|" + unit.getId() + "|" + unit.toClientText(), Username, false);

        CampaignMain.campaignMain.toUser("AM:Edge set for " + unit.getModelName(), Username, true);

    }//end process()

    @Override
    public int getExecutionLevel() {return accessLevel;}

    @Override
    public void setExecutionLevel(int i) {accessLevel = i;}

    @Override
    public String getSyntax() {return syntax;}
}//end SetEdgeSkillsCommand class
