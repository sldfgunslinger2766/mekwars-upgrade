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

/**
 * Sets or clears the text that is shown with the name of a player.
 */
public class FluffCommand implements mekwars.server.campaign.commands.Command {

    int accessLevel = mekwars.server.MWChatServer.auth.IAuthenticator.ADMIN;
    String syntax = "Player Name#[fluff text][blank to clear]";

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

        mekwars.server.campaign.SPlayer p = null;
        String fluff = "";

        try {
            p = CampaignMain.campaignMain.getPlayer(command.nextToken());
        } catch (Exception e) {
            CampaignMain.campaignMain.toUser(
                  "AM:Improper command. Try: /c fluff#PlayerName#text to set text or /c fluff#PlayerName to clear",
                  Username,
                  true);
            return;
        }

        try {
            fluff = command.nextToken();
        } catch (Exception e) {
            fluff = null;
        }

        if (p == null) {
            CampaignMain.campaignMain.toUser("AM:Couldn't find a player with that name.", Username, true);
            return;
        }

        //set the text
        if (fluff != null) {
            if (fluff.indexOf("~") > 0 ||
                      fluff.indexOf("$") > 0 ||
                      fluff.indexOf("#") > 0 ||
                      fluff.indexOf("|") > 0) {
                CampaignMain.campaignMain.toUser(
                      "AM:Illegal characters in the fluff text try again without '|','$','#', or '~' characters",
                      Username,
                      true);
                return;
            }

            p.setFluffText(fluff);
            CampaignMain.campaignMain.toUser("AM:New fluff text for " + p.getName() + ": " + fluff,
                  Username,
                  true);
            CampaignMain.campaignMain.toUser("AM:" + Username + " set your fluff to: " + fluff,
                  p.getName(),
                  true);
            //server.MWLogger.modLog(Username + " set " + p.getName() + "'s fluff to '" + fluff + "'.");
            CampaignMain.campaignMain.doSendModMail("NOTE",
                  Username + " set " + p.getName() + "'s fluff to '" + fluff + "'.");
        }

        //no text, so remove fluff
        else {
            p.setFluffText("");
            CampaignMain.campaignMain.toUser("AM:Removed fluff from " + p.getName() + ".", Username, true);
            CampaignMain.campaignMain.toUser("AM:" + Username + " removed your fluff text.", p.getName(), true);
            //server.MWLogger.modLog(Username + " removed " + p.getName() + "'s fluff.");
            CampaignMain.campaignMain.doSendModMail("NOTE", Username + " removed " + p.getName() + "'s fluff.");
        }

        CampaignMain.campaignMain.doSendToAllOnlinePlayers("PI|FT|" + p.getName() + "|" + p.getFluffText(),
              false);
    }

    @Override
    public int getExecutionLevel() {return accessLevel;}

    @Override
    public void setExecutionLevel(int i) {accessLevel = i;}
}
