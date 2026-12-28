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
 * Original author - Jason Tighe (torren@users.sourceforge.net)
 *
 * This program is free software; you can redistribute it and/or modify it under
 * the terms of the GNU General Public License as published by the Free Software
 * Foundation; either version 2 of the License, or (at your option) any later
 * version.
 *
 * This program is distributed in the hope that it will be useful, but WITHOUT
 * ANY WARRANTY; without even the implied warranty of MERCHANTABILITY or FITNESS
 * FOR A PARTICULAR PURPOSE. See the GNU General Public License for more
 * details.
 */

package mekwars.server.campaign.commands;
import megamek.logging.MMLogger;
import mekwars.server.campaign.CampaignMain;

//import java.nio.charset.Charset;
//import java.nio.file.Files;
//import java.nio.file.Paths;
//import java.nio.file.StandardOpenOption;
//import mekwars.server.MWClientInfo;
//import mekwars.server.campaign.SPlayer;


/**
 * used for capturing chat to a file a discord bot can manipulate
 */
public class ChatBotHelperCommand implements Command {
    private static final MMLogger LOGGER = MMLogger.create(ChatBotHelperCommand.class);

    int accessLevel = 0;
    String syntax = "";

    @Override
    public void process(java.util.StringTokenizer command, String Username) {

        if (!accessChecks(Username)) {return;}

        StringBuilder buffer = new StringBuilder();

        //Should be all i need?
        if (command.hasMoreTokens()) {buffer.append(command.nextToken());}

        captureAllChatForBot(Username, buffer.toString());

    }

    @Override
    public int getExecutionLevel() {return accessLevel;}

    @Override
    public void setExecutionLevel(int i) {accessLevel = i;}

    @Override
    public String getSyntax() {return syntax;}

    private Boolean accessChecks(String Username) {
        int userLevel = CampaignMain.campaignMain.getServer().getUserLevel(Username);

        if (userLevel < getExecutionLevel()) {
            CampaignMain.campaignMain.toUser("AM:Insufficient access level for command. Level: " +
                                                   userLevel +
                                                   ". Required: " +
                                                   accessLevel +
                                                   ".", Username, true);
            return false;
        }

        if (!Boolean.parseBoolean(CampaignMain.campaignMain.getConfig("Enable_Bot_Chat"))) {
            CampaignMain.campaignMain.toUser("AM:This command is disabled on this server.", Username, true);
            return false;
        }

        return true;
    }

    private void captureAllChatForBot(String Username, String chatMsg) {
        if (!Boolean.parseBoolean(CampaignMain.campaignMain.getConfig("Enable_Bot_Chat"))) {return;}

        java.io.File file = new java.io.File(CampaignMain.campaignMain.getConfig("Bot_Buffer_Location"));


        try (java.io.FileWriter fw = new java.io.FileWriter(CampaignMain.campaignMain.getConfig(
              "Bot_Buffer_Location"), true);
              java.io.BufferedWriter bw = new java.io.BufferedWriter(fw);
              java.io.PrintWriter out = new java.io.PrintWriter(bw)) {

            out.println(chatMsg);

        } catch (java.io.UnsupportedEncodingException e) {
            LOGGER.error(e, "");
            //CampaignMain.cm.toUser(e.toString(),Username,true);

        } catch (java.io.IOException e) {
            LOGGER.error(e, "");
            //CampaignMain.cm.toUser(e.toString(),Username,true);

        }
    }
}
