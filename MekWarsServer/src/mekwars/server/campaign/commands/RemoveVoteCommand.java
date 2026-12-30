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
import mekwars.server.campaign.votes.Vote;


/**
 * Withdraws a vote that the player has cast for or against somebody.
 */
public class RemoveVoteCommand implements Command {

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

        mekwars.server.campaign.SPlayer castingPlayer = CampaignMain.campaignMain.getPlayer(Username);
        String recipientName = "";//blank string

        try {
            recipientName = command.nextToken();
        }//end try
        catch (NumberFormatException ex) {
            CampaignMain.campaignMain.toUser(
                  "AM:RemoveVote command failed. Check your input. It should be something like this: /c removevote#name",
                  Username,
                  true);
            return;
        }//end catch

        //break out if a player is trying to vote for himself
        if (Username.equalsIgnoreCase(recipientName)) {
            CampaignMain.campaignMain.toUser("AM:You may not vote for youself.", Username, true);
            return;
        }

        //break out if voting isnt enabled on the server
        boolean canVote = Boolean.parseBoolean(CampaignMain.campaignMain.getConfig("VotingEnabled"));
        if (!canVote) {
            CampaignMain.campaignMain.toUser("AM:Voting is disabled on this server.", Username, true);
            return;
        }

        //get all votes cast by the player issuing the command
        java.util.Vector<Vote> castersVotes = CampaignMain.campaignMain.getVoteManager()
                                                    .getAllVotesBy(castingPlayer);

        //break out if the player has no outstanding votes to remove
        if (castersVotes.isEmpty()) {
            CampaignMain.campaignMain.toUser("AM:You have not cast any votes. Removal is impossible.",
                  Username,
                  true);
            return;
        }

        //get the SPlayer who is receiving for the next couple of checks
        mekwars.server.campaign.SPlayer recipientPlayer = CampaignMain.campaignMain.getPlayer(recipientName);

        //break out if the recieving player isnt known
        if (recipientPlayer == null) {
            CampaignMain.campaignMain.toUser("AM:You can't remove a vote for a player who doesn't exist.",
                  Username,
                  true);
            return;
        }

        //break out if player has no votes cast for recipient
        java.util.Enumeration<Vote> e = castersVotes.elements();
        boolean hasVoteForRecipient = false;
        Vote v = null;
        while (e.hasMoreElements() && !hasVoteForRecipient) {
            v = e.nextElement();
            if (v.getRecipient().equalsIgnoreCase(recipientName)) {
                hasVoteForRecipient = true;
            }
        }//end while(more elements)

        /*
         * The last vote drawn from the enumeration has the proper recipient, if
         * hasVoteForRecipient is true, because the loop ends before a replacement
         * element is drawn. If true, attempt to remove the vote. If false, break the
         * bad news to the player.
         */

        if (!hasVoteForRecipient) {
            CampaignMain.campaignMain.toUser("AM:You have not voted for this player.", Username, true);
            return;
        }

        //else if
        boolean voteRemoved = CampaignMain.campaignMain.getVoteManager().removeVote(v);
        if (!voteRemoved) {
            CampaignMain.campaignMain.toUser("AM:There was an error removing the vote. Please contact your " +
                                                   "server admin or file a bug report.", Username, true);
            return;
        }

        //else
        CampaignMain.campaignMain.toUser("AM:Your vote for " + recipientName + " has been removed.",
              Username,
              true);
    }

    @Override
    public int getExecutionLevel() {return accessLevel;}

    @Override
    public void setExecutionLevel(int i) {accessLevel = i;}

    @Override
    public String getSyntax() {return syntax;}
}
