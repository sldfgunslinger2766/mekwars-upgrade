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
import mekwars.server.campaign.util.scheduler.MWScheduler;

/**
 * A command that takes a player out of active status.
 *
 * @version 2016.10.06
 */
public class DeactivateCommand implements Command {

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
        if (p == null) {
            CampaignMain.campaignMain.toUser("AM:Null player. Big Failure. Report to admin immediately.",
                  Username,
                  true);
            return;
        }

        int currentStatus = p.getDutyStatus();
        if (currentStatus == mekwars.server.campaign.SPlayer.STATUS_RESERVE) {
            CampaignMain.campaignMain.toUser("AM:You're already on reserve duty.", Username, true);
            return;
        }

        if (currentStatus == mekwars.server.campaign.SPlayer.STATUS_FIGHTING) {
            CampaignMain.campaignMain.toUser("AM:You're currently fighting! You cannot go into the reserve!",
                  Username,
                  true);
            return;
        }

        if (System.currentTimeMillis() - p.getActiveSince() <
                  Long.parseLong(CampaignMain.campaignMain.getConfig("MinActiveTime")) * 1000) {
            CampaignMain.campaignMain.toUser(
                  "AM:You haven't even reached the front yet! (Must meet minimum activity requirement before deactivating)",
                  Username,
                  true);
            return;
        }

        // Stop the Activity Jobs
        MWScheduler.getInstance().deactivateUser(p.getName());

        p.setActive(false);
        p.leechCount = 0;
        CampaignMain.campaignMain.toUser("AM:[*] You've left active duty and are now in reserve.",
              Username,
              true);

        /*
         * Note: Old code to stop offensive tasks was here. This is handled
         * elsewhere now (in SHouse.doLogout and SPlayer.setActive).
         */

        CampaignMain.campaignMain.sendPlayerStatusUpdate(p,
              !Boolean.parseBoolean(CampaignMain.campaignMain.getConfig("HideActiveStatus")));
    }//end process()

    @Override
    public int getExecutionLevel() {return accessLevel;}

    @Override
    public void setExecutionLevel(int i) {accessLevel = i;}

    @Override
    public String getSyntax() {return syntax;}

}//end DeactivateCommand class
