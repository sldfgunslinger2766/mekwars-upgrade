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

import mekwars.common.util.StringUtils;
import mekwars.server.campaign.CampaignMain;
import mekwars.server.campaign.pilot.SPilot;


/**
 * Renames the pilot of a unit.
 */
public class NamePilotCommand implements Command {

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

        int unitid = -1;
        String name = "";

        try {
            unitid = Integer.parseInt((String) command.nextElement());
            name = (String) command.nextElement();
        } catch (Exception e) {
            CampaignMain.campaignMain.toUser("AM:Improper syntx. Try: /c namepilot#unitid#newname",
                  Username,
                  true);
            return;
        }

        //check validity of name
        if (name.length() > 30) {name = name.substring(0, 30);}

        if (StringUtils.hasBadChars(name, true).trim().length() > 0) {
            CampaignMain.campaignMain.toUser(StringUtils.hasBadChars(name, true).trim(), Username);
            return;
        }

        //check player
        mekwars.server.campaign.SPlayer p = CampaignMain.campaignMain.getPlayer(Username);
        if (p == null) {
            CampaignMain.campaignMain.toUser("AM:Null player while naming pilot. Report to an admin.",
                  Username,
                  true);
            return;
        }

        //fetch unit
        mekwars.server.campaign.SUnit u = p.getUnit(unitid);
        if (u == null) {
            CampaignMain.campaignMain.toUser("AM:Could not find a unit with ID#" + unitid + ".", Username, true);
            return;
        }

        //fetch pilot
        SPilot pilot = (SPilot) u.getPilot();
        if (pilot == null) {
            CampaignMain.campaignMain.toUser("AM:Unit #" + unitid + " has a null pilot. Report this to an admin.",
                  Username,
                  true);
            return;
        }

        //make sure pilot isn't Vacant (99/99)
        if (pilot.getName().toLowerCase().startsWith("vacant")) {
            CampaignMain.campaignMain.toUser("AM:There is no pilot in that unit! It is vacant!", Username, true);
            return;
        }

        //checks passed. change name,
        pilot.setName(name);
        p.setSave();
        CampaignMain.campaignMain.toUser("AM:The pilot of the " +
                                               u.getModelName() +
                                               " (#" +
                                               unitid +
                                               ") was renamed. New name: " +
                                               name +
                                               ".", Username, true);
        CampaignMain.campaignMain.toUser("PL|UU|" + u.getId() + "|" + u.toClientText(), Username, false);

    }//end process()

    @Override
    public int getExecutionLevel() {return accessLevel;}

    @Override
    public void setExecutionLevel(int i) {accessLevel = i;}

    @Override
    public String getSyntax() {return syntax;}
}//end NamePilotCommand
