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
 * @author jtighe This Command is used bye server admins to change config items on the fly while the server is
 *       still running.
 *
 */
package mekwars.server.campaign.commands.admin;

import mekwars.server.campaign.CampaignMain;
import mekwars.server.campaign.util.ChristmasHandler;
import mekwars.server.campaign.util.scheduler.MWScheduler;

/**
 * Allows the administrator to change configs.  Used by Server Config dialog.
 * <p>
 * Starting at v2016.10.26, added some catches for specific config changes to restart services that would otherwise
 * require a server restart
 *
 * @version 2016.10.26
 */
public class AdminChangeServerConfigCommand implements mekwars.server.campaign.commands.Command {

    int accessLevel = mekwars.server.MWChatServer.auth.IAuthenticator.ADMIN;
    String syntax = "config#arg";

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

        //get config var and new setting
        String config = command.nextToken();
        String arg = command.nextToken();

        //make setting change
        CampaignMain.campaignMain.getConfig().setProperty(config, arg);

        // Check for Schedule changes here
        if (config.equalsIgnoreCase("Christmas_StartDate")) {
            ChristmasHandler.getInstance().reschedule();
        } else if (config.equalsIgnoreCase("Christmas_EndDate")) {
            ChristmasHandler.getInstance().reschedule();
        } else if (config.equalsIgnoreCase("Scheduler_FactionSave")) {

        } else if (config.equalsIgnoreCase("Scheduler_PlayerActivity_flu")) {
            MWScheduler.getInstance().rescheduleAllActivePlayers();
        } else if (config.equalsIgnoreCase("Scheduler_PlayerActivity_comps")) {
            MWScheduler.getInstance().rescheduleAllActivePlayers();
        } else if (config.equalsIgnoreCase("Christmas_Units_Method_OneOfEach")) {
            if (arg.equalsIgnoreCase("true")) {
                ChristmasHandler.getInstance().setUnitMethod(ChristmasHandler.UNIT_METHOD_ONEOFEACH);
            }
        } else if (config.equalsIgnoreCase("Christmas_Units_Method_XOfEach")) {
            if (arg.equalsIgnoreCase("true")) {
                ChristmasHandler.getInstance().setUnitMethod(ChristmasHandler.UNIT_METHOD_XOFEACH);
            }
        } else if (config.equalsIgnoreCase("Christmas_Units_Method_XTotal")) {
            if (arg.equalsIgnoreCase("true")) {
                ChristmasHandler.getInstance().setUnitMethod(ChristmasHandler.UNIT_METHOD_XTOTAL);
            }
        } else if (config.equalsIgnoreCase("Christmas_Units_X")) {
            ChristmasHandler.getInstance().setNumberOfUnits(Integer.parseInt(arg));
        } else if (config.equalsIgnoreCase("Celebrate_Christmas")) {
            ChristmasHandler.getInstance().setCelebrateChristmas(Boolean.parseBoolean(arg));
        } else if (config.equalsIgnoreCase("TrackerResetUUID")) {
            CampaignMain.campaignMain.getConfig()
                  .setProperty("TrackerUUID", java.util.UUID.randomUUID().toString());
            CampaignMain.campaignMain.getConfig().setProperty("TrackerResetUUID", "false");
        }

        //NOTE:
        //NO MODMAIL for setting changes. Server Config GUI would spam too much.

    }//end process

    @Override
    public int getExecutionLevel() {return accessLevel;}

    @Override
    public void setExecutionLevel(int i) {accessLevel = i;}
}
