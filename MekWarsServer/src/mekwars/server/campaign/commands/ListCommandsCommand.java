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


import mekwars.server.campaign.CampaignMain;

/**
 * Lists the commands that the user may use, with their syntax and the user level they need. A text limits the list to
 * commands with this text in their name.
 */
public class ListCommandsCommand implements Command {

    int accessLevel = mekwars.server.MWChatServer.auth.IAuthenticator.REGISTERED;
    String syntax = "";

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

        java.util.Hashtable<String, mekwars.server.campaign.commands.Command> commandTable = CampaignMain.campaignMain.getServerCommands();
        java.util.Enumeration<String> commands = commandTable.keys();

        String starter = "";

        String[] commandArray = new String[commandTable.size()];
        int x = 0;

        if (command.hasMoreElements()) {starter = command.nextToken();}

        while (commands.hasMoreElements()) {

            String commandName = commands.nextElement();

            if (commandName.equalsIgnoreCase("SendClientDataCommand")) {continue;}
            Command commandMethod = commandTable.get(commandName);

            if (starter.trim().length() > 0) {
                if (userLevel < commandMethod.getExecutionLevel()) {continue;} else if (commandName.toLowerCase()
                                                                                              .indexOf(starter.toLowerCase()) >
                                                                                              -1) {
                    String syntax = commandMethod.getSyntax().trim().length() < 1 ? " " : commandMethod.getSyntax();
                    commandArray[x] = commandName.substring(0, 1) +
                                            commandName.substring(1, commandName.length()).toLowerCase() +
                                            "~" +
                                            syntax +
                                            "~" +
                                            commandMethod.getExecutionLevel();
                } else {continue;}
            } else {
                if (userLevel >= commandMethod.getExecutionLevel()) {
                    String syntax = commandMethod.getSyntax().trim().length() < 1 ? " " : commandMethod.getSyntax();
                    commandArray[x] = commandName.substring(0, 1) +
                                            commandName.substring(1, commandName.length()).toLowerCase() +
                                            "~" +
                                            syntax +
                                            "~" +
                                            commandMethod.getExecutionLevel();
                } else {continue;}
            }
            x++;
        }

        if (x < commandTable.size()) {
            String[] tempArray = new String[x];
            for (int count = 0; count < x; count++) {tempArray[count] = commandArray[count];}
            commandArray = new String[x];
            commandArray = tempArray.clone();
        }

        java.util.Arrays.sort(commandArray);
        StringBuffer result = new StringBuffer("SM|");
        result.append("<table><tr><th>Command Name</th><th>Syntax</th><th>Access Level</th></tr>");

        for (x = 0; x < commandArray.length; x++) {
            java.util.StringTokenizer commandList = new java.util.StringTokenizer(commandArray[x], "~");
            result.append("<tr><td>" +
                                commandList.nextToken() +
                                "</td><td>" +
                                commandList.nextToken() +
                                "</td><td>" +
                                commandList.nextToken() +
                                "</td></tr>");
        }
        result.append("</table>");
        CampaignMain.campaignMain.toUser(result.toString(), Username, false);
    }

    @Override
    public int getExecutionLevel() {return accessLevel;}

    @Override
    public void setExecutionLevel(int i) {accessLevel = i;}

    @Override
    public String getSyntax() {return syntax;}
}
