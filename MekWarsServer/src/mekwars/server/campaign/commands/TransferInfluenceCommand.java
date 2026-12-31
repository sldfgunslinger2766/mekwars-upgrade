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
 * MekWars - Copyright (C) 200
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
 * @author Salient
 */

package mekwars.server.campaign.commands;


import mekwars.server.campaign.CampaignMain;

/**
 * Gives influence to another player.
 */
public class TransferInfluenceCommand implements Command {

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

        mekwars.server.campaign.SPlayer player = CampaignMain.campaignMain.getPlayer(Username);
        mekwars.server.campaign.SHouse house = player.getMyHouse();

        if (player.getMyHouse().isNewbieHouse()) {
            CampaignMain.campaignMain.toUser("AM:You may not transfer " +
                                                   CampaignMain.campaignMain.getConfig("FluLongName") +
                                                   " while in a training faction.", Username, true);
            return;
        }

        //Acquire needed Data
        String targetPlayer;
        int amount;

        try {
            targetPlayer = (String) command.nextElement();
            amount = Integer.parseInt((String) command.nextElement());
        } catch (Exception e) {
            CampaignMain.campaignMain.toUser(
                  "AM:Improper format. Try: /c transferinfluencepoints#TargetPlayer#amount",
                  Username,
                  true);
            return;
        }

        mekwars.server.campaign.SPlayer targetplayer = CampaignMain.campaignMain.getPlayer(targetPlayer);

        if (targetplayer == null) {
            CampaignMain.campaignMain.toUser("AM:Could not find a player named " + targetPlayer + ".",
                  Username,
                  true);
            return;
        }

        //no negative amounts
        if (amount < 1) {
            CampaignMain.campaignMain.toUser("AM:You must transfer at least 1 " +
                                                   CampaignMain.campaignMain.getConfig("FluLongName") +
                                                   ".", Username, true);
            return;
        }
        if (amount > player.getInfluence()) {
            CampaignMain.campaignMain.toUser("AM:You do not have enough " +
                                                   CampaignMain.campaignMain.getConfig("FluLongName") +
                                                   " to transfer.", Username, true);
            return;
        }

        // check for same-ip interaction
        boolean ipcheck = Boolean.parseBoolean(house.getConfig("IPCheck"));
        if (ipcheck && CampaignMain.campaignMain.getServer().getIP(player.getName()).toString().equals(
              CampaignMain.campaignMain.getServer().getIP(targetplayer.getName()).toString())) {
            CampaignMain.campaignMain.toUser("AM:" +
                                                   targetplayer.getName() +
                                                   " has the same IP as you do. You can't send them " +
                                                   CampaignMain.campaignMain.getConfig("FluLongName") +
                                                   ".", Username, true);
            return;
        }

        // if the player is neither in the faction of the target, nor fighting for that faction
        if (!targetplayer.getHouseFightingFor().equals(player.getMyHouse()) &&
                  !targetplayer.getMyHouse().equals(player.getMyHouse())) {
            CampaignMain.campaignMain.toUser("AM:" +
                                                   targetplayer.getName() +
                                                   " is not from your faction! You can't send them " +
                                                   CampaignMain.campaignMain.getConfig("FluLongName") +
                                                   ".", Username, true);
            return;
        }

        if (!Boolean.parseBoolean(CampaignMain.campaignMain.getConfig("AllowFluTransfer"))) {
            CampaignMain.campaignMain.toUser("AM:This feature has been disabled by the server operators.",
                  Username,
                  true);
            return;
        }

        //do the transfer
        player.addInfluence(-amount);
        targetplayer.addInfluence(amount);
        CampaignMain.campaignMain.toUser("AM:You've transferred " +
                                               amount +
                                               " " +
                                               CampaignMain.campaignMain.getConfig("FluLongName") +
                                               " to " +
                                               targetplayer.getName(), Username, true);
        CampaignMain.campaignMain.toUser("AM:" +
                                               player.getName() +
                                               " sends you " +
                                               amount +
                                               " " +
                                               CampaignMain.campaignMain.getConfig("FluLongName") +
                                               ".", targetPlayer, true);

    }

    @Override
    public int getExecutionLevel() {return accessLevel;}

    @Override
    public void setExecutionLevel(int i) {accessLevel = i;}

    @Override
    public String getSyntax() {return syntax;}
}
