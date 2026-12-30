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
 * Moves a unit from one player to another.
 */
public class AdminTransferCommand implements mekwars.server.campaign.commands.Command {

    int accessLevel = mekwars.server.MWChatServer.auth.IAuthenticator.ADMIN;
    String syntax = "Sending Player#Receiving Player#Unit ID";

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

        String sendingPlayer = null;
        String receivingPlayer = null;
        int mechid = -1;

        try {
            sendingPlayer = (String) command.nextElement();
            receivingPlayer = (String) command.nextElement();
            mechid = Integer.parseInt((String) command.nextElement());
        } catch (Exception e) {
            CampaignMain.campaignMain.toUser("AM:Improper format. Try: /c admintransfer#from#to#id",
                  Username,
                  true);
            return;
        }


        mekwars.server.campaign.SPlayer sender = CampaignMain.campaignMain.getPlayer(sendingPlayer);
        mekwars.server.campaign.SPlayer receiver = CampaignMain.campaignMain.getPlayer(receivingPlayer);

        if (sender == null) {
            CampaignMain.campaignMain.toUser("AM:Sending player could not be found. Try again.", Username, true);
            return;
        }

        if (receiver == null) {
            CampaignMain.campaignMain.toUser("AM:Receiving player could not be found. Try again.",
                  Username,
                  true);
            return;
        }

        mekwars.server.campaign.SUnit m = sender.getUnit(mechid);
        if (m == null) {
            CampaignMain.campaignMain.toUser("AM:Sender doesn't have a unit with ID# " + mechid + ".",
                  Username,
                  true);
            return;
        }

        //passed all the breaks. discuss the transfer.
        CampaignMain.campaignMain.toUser("AM:You transfered " +
                                               sendingPlayer +
                                               "'s " +
                                               m.getModelName() +
                                               " to " +
                                               receiver.getName(), Username, true);
        CampaignMain.campaignMain.toUser("AM:" +
                                               Username +
                                               " forced " +
                                               sendingPlayer +
                                               " to send you a " +
                                               m.getModelName() +
                                               ".", receivingPlayer, true);
        CampaignMain.campaignMain.toUser("AM:" +
                                               Username +
                                               " forced you to send your " +
                                               m.getModelName() +
                                               " to " +
                                               receivingPlayer +
                                               ".", sendingPlayer, true);
        //server.MWLogger.modLog(Username + " transfers a " + m.getModelName() + "from " + sendingPlayer + " to " + receivingPlayer);
        CampaignMain.campaignMain.doSendModMail("NOTE",
              Username + " transfers a " + m.getModelName() + " from " + sendingPlayer + " to " + receivingPlayer);

        //then do it ...
        sender.removeUnit(m.getId(), true);
        receiver.addUnit(m, true);

    }//end process()

    @Override
    public int getExecutionLevel() {return accessLevel;}

    @Override
    public void setExecutionLevel(int i) {accessLevel = i;}

}//end AdminTransfer
