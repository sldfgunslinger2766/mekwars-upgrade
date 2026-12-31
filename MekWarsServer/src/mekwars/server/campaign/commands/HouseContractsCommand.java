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
 * Original Author - Nathan Morris (urgru@verizon.net)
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

import mekwars.server.campaign.CampaignMain;

/**
 * Shows the contracts of mercenaries who are online. Mercenaries see who employs the players of their faction; other
 * players see the mercenaries who fight for theirs.
 */
public class HouseContractsCommand implements Command {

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

        StringBuilder toSend = new StringBuilder();
        int count = 0;

        mekwars.server.campaign.SPlayer player = CampaignMain.campaignMain.getPlayer(Username);

        //if a merc, show everyone's employers
        if (player.getMyHouse().isMercHouse()) {

            //store the merchouse
            mekwars.server.campaign.SHouse ourH = player.getMyHouse();

            //employed players
            toSend.append("Employed: <br>");
            for (mekwars.server.campaign.SPlayer currP : ourH.getAllOnlinePlayers().values()) {
                if (!ourH.getHouseFightingFor(currP).equals(ourH)) {
                    toSend.append(currP.getName() + ": " + ourH.getHouseFightingFor(currP).getColoredName() + "<br>");
                    count++;
                }
            }

            //if none employed, say so.
            if (count == 0) {toSend.append("- NONE<br><br>");} else {toSend.append("<br>");}

            //unemployed players
            count = 0;//reset count
            toSend.append("Unemployed: <br>");
            for (mekwars.server.campaign.SPlayer currP : ourH.getAllOnlinePlayers().values()) {
                if (ourH.getHouseFightingFor(currP).equals(ourH)) {
                    toSend.append(currP.getName() + ": " + ourH.getHouseFightingFor(currP).getColoredName() + "<br>");
                    count++;
                }
            }

            //if none unemployed, say so.
            if (count == 0) {toSend.append("- NONE<br>");}

            //send the string
            CampaignMain.campaignMain.toUser(toSend.toString(), Username, true);
            return;

        }//end if(merc)

        //not a merc, therefor must be is a normal faction member
        toSend.append("Mercenaries employed by your faction: <br>");

        //get merc factions, loop through
        java.util.Vector<mekwars.server.campaign.mercenaries.MercHouse> mh = CampaignMain.campaignMain.getMercHouses();
        for (mekwars.server.campaign.mercenaries.MercHouse searchHouse : mh) {
            for (mekwars.server.campaign.SPlayer currP : searchHouse.getAllOnlinePlayers().values()) {
                if (searchHouse.getHouseFightingFor(currP).equals(player.getMyHouse())) {
                    toSend.append(" - " + currP.getName() + "<br>");
                    count++;
                }
            }
        }

        //if none unemployed, say so.
        if (count == 0) {toSend.append("- NONE<br>");}

        CampaignMain.campaignMain.toUser(toSend.toString(), Username, true);

    }//end process()

    @Override
    public int getExecutionLevel() {return accessLevel;}

    @Override
    public void setExecutionLevel(int i) {accessLevel = i;}

    @Override
    public String getSyntax() {return syntax;}
}
