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


import java.text.MessageFormat;
import java.util.ResourceBundle;

import mekwars.server.campaign.CampaignMain;
import mekwars.server.campaign.SinglePlayerFactions;
import mekwars.server.campaign.chaos.StartForce;

/**
 * Moves a player to another faction, whatever the rules for defections are. This is the only way to put a second player
 * into a single player faction.
 */
public class ForcedDefectCommand implements mekwars.server.campaign.commands.Command {
    private static final ResourceBundle MESSAGES =
          ResourceBundle.getBundle("mekwars.server.campaign.commands.messages");

    int accessLevel = mekwars.server.MWChatServer.auth.IAuthenticator.ADMIN;
    String syntax = "Player Name#Faction Name";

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

        //vars
        mekwars.server.campaign.SPlayer p = null;
        mekwars.server.campaign.SHouse h = null;

        //see if the player is online
        boolean playerOnline = false;

        try {

            String name = command.nextToken();
            playerOnline = CampaignMain.campaignMain.isLoggedIn(name);

            p = CampaignMain.campaignMain.getPlayer(name);
            h = CampaignMain.campaignMain.getHouseFromPartialString(command.nextToken(), null);

        } catch (Exception e) {
            CampaignMain.campaignMain.toUser("AM:Improper command. Try: /c forceddefect#player#faction",
                  Username,
                  true);
            return;
        }

        if (p == null) {
            CampaignMain.campaignMain.toUser("AM:Couldn't find a player with that name.", Username, true);
            return;
        }

        if (h == null) {
            CampaignMain.campaignMain.toUser("AM:Couldn't find a faction with that name.", Username, true);
            return;
        }

        //make the move
        String clientVersion = p.getPlayerClientVersion();
        mekwars.server.campaign.SHouse oldFaction = p.getMyHouse();
        oldFaction.removeLeader(p.getName());
        p.getMyHouse().removePlayer(p, false);
        p.setMyHouse(h);
        p.setSubFaction(h.getZeroLevelSubFaction());
        if (oldFaction.isNewbieHouse() && !h.isNewbieHouse()) {
            StartForce.begin(p);
        }
        if (h.isSinglePlayerFaction() && !h.hasLeaders()) {
            // the faction belongs to this player now
            h.addLeader(p.getName());
        }

        //log the player into his new faction
        if (playerOnline) {
            CampaignMain.campaignMain.getPlayer(p.getName());
            CampaignMain.campaignMain.doLoginPlayer(p.getName());
        }

        //send appropraite messages
        CampaignMain.campaignMain.toUser("AM:" + Username + " forced you to defect to " + h.getName(),
              p.getName(),
              true);
        CampaignMain.campaignMain.toUser("AM:You forced " + p.getName() + " to defect to " + h.getName(),
              Username,
              true);
        CampaignMain.campaignMain.doSendModMail("NOTE",
              Username + " forced " + p.getName() + " to defect to " + h.getName());
        p.setPlayerClientVersion(clientVersion);
        CampaignMain.campaignMain.forceSavePlayer(p);

        // an administrator may want to bring the player back, so the faction stays
        if (!oldFaction.equals(h) && SinglePlayerFactions.isLastPlayer(oldFaction, p.getName())) {
            CampaignMain.campaignMain.toUser("AM:" + MessageFormat.format(MESSAGES.getString("faction.leftEmpty"),
                  oldFaction.getName()), Username, true);
        }

    }

    @Override
    public int getExecutionLevel() {return accessLevel;}

    @Override
    public void setExecutionLevel(int i) {accessLevel = i;}
}
