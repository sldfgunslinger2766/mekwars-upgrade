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
 * MekWars - Copyright (C) 2008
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

import mekwars.server.MWChatServer.auth.IAuthenticator;
import mekwars.server.campaign.CampaignMain;
import mekwars.server.util.discord.DiscordMessageHandler;

/**
 * Test for developers: it can send a test message to Discord.
 */
public class CodeTestCommand implements Command {

    final int ACTION_START = 0;
    final int ACTION_STOP = 1;
    int accessLevel = IAuthenticator.ADMIN;
    String syntax = "start or stop";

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


        int action;

        if (!command.hasMoreTokens()) {
            CampaignMain.campaignMain.toUser("AM: invalid syntax: try /codetest start or /codetest stop",
                  Username,
                  false);
            return;
        }

        String s = command.nextToken();

        if (s.equalsIgnoreCase("start")) {
            action = ACTION_START;
        } else if (s.equalsIgnoreCase("stop")) {
            action = ACTION_STOP;
        } else {
            CampaignMain.campaignMain.toUser("AM: invalid syntax: try /codetest start or /codetest stop",
                  Username,
                  false);
            return;
        }

        switch (action) {
            case ACTION_START:

                DiscordMessageHandler handler = new DiscordMessageHandler();
                handler.post("This is a test of the Comstar broadcast system");

                break;
            case ACTION_STOP:
                //			try {
                //				CampaignMain.cm.getScheduler().unscheduleJob(new TriggerKey("trigger1", "group1"));
                //				Scheduler sc = CampaignMain.cm.getScheduler();
                //				for (String group : sc.getJobGroupNames()) {
                //					for(JobKey jobKey : sc.getJobKeys(jobGroupEquals(group))) {
                //						CampaignMain.cm.doSendModMail("SERVER", "Found Job Identified by: " + jobKey);
                //					}
                //				}
                //
                //			} catch (SchedulerException e) {
                //				MWLogger.errLog(e);
                //			}
                break;
        }
    }

    @Override
    public int getExecutionLevel() {return 200;}

    @Override
    public void setExecutionLevel(int i) {}

    @Override
    public String getSyntax() {return syntax;}
}
