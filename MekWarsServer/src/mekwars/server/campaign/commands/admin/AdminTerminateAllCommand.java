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
 * Cancels all operations that are neither finished nor reporting their result.
 */
public class AdminTerminateAllCommand implements mekwars.server.campaign.commands.Command {

    int accessLevel = mekwars.server.MWChatServer.auth.IAuthenticator.ADMIN;
    String syntax = "";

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

        //get the player
        mekwars.server.campaign.SPlayer tp = CampaignMain.campaignMain.getPlayer(Username);
        if (tp == null) {
            CampaignMain.campaignMain.toUser("Null player. Report this immediately!", Username, true);
            return;
        }

        //determine which should cancel
        java.util.ArrayList<mekwars.server.campaign.operations.ShortOperation> opsToCancel = new java.util.ArrayList<mekwars.server.campaign.operations.ShortOperation>();
        for (mekwars.server.campaign.operations.ShortOperation currO : CampaignMain.campaignMain.getOpsManager()
                                                                     .getRunningOps()
                                                                     .values()) {
            if (currO.getStatus() != mekwars.server.campaign.operations.ShortOperation.STATUS_REPORTING &&
                      currO.getStatus() != mekwars.server.campaign.operations.ShortOperation.STATUS_FINISHED) {
                opsToCancel.add(currO);
            }
        }

        //do the cancelling
        for (mekwars.server.campaign.operations.ShortOperation currO : opsToCancel) {
            CampaignMain.campaignMain.getOpsManager()
                  .terminateOperation(currO, mekwars.server.campaign.operations.OperationManager.TERM_TERM_COMMAND, tp);
        }

        //MWLogger.modLog(Username + " terminated all unfinished games.");
        CampaignMain.campaignMain.doSendToAllOnlinePlayers(Username + " terminated all unfinished games.", true);
        CampaignMain.campaignMain.doSendModMail("NOTE", Username + " terminated all unfinished games.");

    }//end process()

    @Override
    public int getExecutionLevel() {return accessLevel;}

    @Override
    public void setExecutionLevel(int i) {accessLevel = i;}
}//end AdminTerminateAllCommand
