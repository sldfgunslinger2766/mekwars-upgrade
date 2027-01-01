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

package mekwars.server.campaign.commands.mod;

import mekwars.common.CampaignData;
import mekwars.common.House;
import mekwars.server.campaign.CampaignMain;


/**
 * Sets or clears the announcement that the players of a faction, or of all factions, see.
 */
public class AnnounceCommand implements mekwars.server.campaign.commands.Command {
    int accessLevel = mekwars.server.MWChatServer.auth.IAuthenticator.MODERATOR;
    String syntax = "Set for Faction: /announce [FactionName]#Message ('clear' to unset)<br>Set for all Factions: /announce All#Message ('clear' to unset)";

    @Override
    public void process(java.util.StringTokenizer command, String Username) {
        if (accessLevel != 0) {
            int userLevel = CampaignMain.campaignMain.getServer().getUserLevel(Username);
            if (userLevel < getExecutionLevel()) {
                CampaignMain.campaignMain.toUser(
                      "AM:Insufficient access level for command. Level: "
                            + userLevel + ". Required: " + accessLevel
                            + ".", Username, true);
                return;
            }
        }
        if (!command.hasMoreTokens()) {
            CampaignMain.campaignMain.toUser("Invalid Sytax: <br>" + getSyntax(), Username, true);
            return;
        }

        String scope = command.nextToken();
        if (scope.equalsIgnoreCase("all")) {
            // Set for all factions
            String announcement = "";
            try {
                //there may be #'s in HTML. Use all tokens and restore #'s.
                announcement = command.nextToken();
                while (command.hasMoreTokens()) {announcement += "#" + command.nextToken();}
            } catch (Exception e) {
                CampaignMain.campaignMain.toUser("AM:nvalid Syntax: <br> " + getSyntax(), Username, true);
                return;
            }
            if (announcement.trim().isEmpty() || announcement.trim().equalsIgnoreCase("clear")) {
                announcement = "";
            }
            for (House h : CampaignData.cd.getAllHouses()) {
                mekwars.server.campaign.SHouse house = (mekwars.server.campaign.SHouse) h;
                house.setAnnouncement(announcement);
            }
            CampaignMain.campaignMain.toUser("Announcement set for all factions.", Username, true);

        } else {
            // Set for a single faction
            mekwars.server.campaign.SHouse h = (mekwars.server.campaign.SHouse) CampaignMain.campaignMain.getData()
                                                                      .getHouseByName(scope);
            if (h == null) {
                CampaignMain.campaignMain.toUser("Invalid Syntax: <br> " + getSyntax(), Username, true);
            }
            String announcement = "";
            try {
                //there may be #'s in HTML. Use all tokens and restore #'s.
                announcement = command.nextToken();
                while (command.hasMoreTokens()) {announcement += "#" + command.nextToken();}
            } catch (Exception e) {
                CampaignMain.campaignMain.toUser("AM:nvalid Syntax: <br> " + getSyntax(), Username, true);
                return;
            }
            mekwars.server.campaign.SPlayer p = CampaignMain.campaignMain.getPlayer(Username);
            if (announcement.trim().isEmpty() || announcement.trim().equalsIgnoreCase("clear")) {
                p.getMyHouse().setAnnouncement("");
                CampaignMain.campaignMain.toUser("AM:" + scope + " announcement cleared.", Username, true);
                return;
            }
            p.getMyHouse().setAnnouncement(announcement + "<p> -- Set by " + p.getName());
            CampaignMain.campaignMain.toUser("AM:MOTD set. Use /c motd to review.", Username, true);
        }
    }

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
