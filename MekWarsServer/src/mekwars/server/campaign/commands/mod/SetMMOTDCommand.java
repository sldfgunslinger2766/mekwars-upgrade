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

/**
 * @author Jason Tighe
 */

package mekwars.server.campaign.commands.mod;

import mekwars.server.campaign.CampaignMain;

/**
 * Set a faction's message of the day. Can be of arbitrary length and use HTML.
 * <p>
 * Syntax: /c setmmotd#text
 */
public class SetMMOTDCommand implements mekwars.server.campaign.commands.Command {

    int accessLevel = mekwars.server.MWChatServer.auth.IAuthenticator.MODERATOR;
    String syntax = "Message[Clear to clear]";

    @Override
    public String getSyntax() {return syntax;}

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

        String motd = "";
        try {

            //there may be #'s in HTML. Use all tokens and restore #'s.
            motd = command.nextToken();
            while (command.hasMoreTokens()) {motd += "#" + command.nextToken();}

        } catch (Exception e) {
            CampaignMain.campaignMain.toUser("Improper syntax. Try: /setmmotd text or /setmmotd clear to clear",
                  Username,
                  true);
            return;
        }

        if (motd.trim().equals("") || motd.equalsIgnoreCase("clear")) {
            CampaignMain.campaignMain.getConfig().setProperty("MMOTD", "");
            CampaignMain.campaignMain.toUser("MMOTD cleared.", Username, true);
            return;
        }

        int size = motd.length();
        if (size > 7000) {
            CampaignMain.campaignMain.toUser("MMOTD's may contain up to 7000 charachters. Your message was " +
                                                   size +
                                                   "chars long. Reduce its length and try again.",
                  Username,
                  true);
            return;
        }

        CampaignMain.campaignMain.getConfig().setProperty("MMOTD", motd + "<br>- Set by " + Username);
        CampaignMain.campaignMain.toUser("MMOTD set. Use /c mmotd to review.", Username, true);

    }//end process()

    @Override
    public int getExecutionLevel() {return accessLevel;}

    @Override
    public void setExecutionLevel(int i) {accessLevel = i;}
}//end setMMOTDCommand.java
