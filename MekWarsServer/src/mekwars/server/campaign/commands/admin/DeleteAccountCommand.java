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
import mekwars.server.campaign.SinglePlayerFactions;
import mekwars.server.campaign.saves.PlayerFiles;

/**
 * Deletes the account of a player. The units of the player can be scrapped with it.
 */
public class DeleteAccountCommand implements mekwars.server.campaign.commands.Command {

    int accessLevel = mekwars.server.MWChatServer.auth.IAuthenticator.ADMIN;
    String syntax = "Name#ScrapUnits[true/false]";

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
        boolean scrapUnits;

        try {
            p = CampaignMain.campaignMain.getPlayer(command.nextToken());
            scrapUnits = Boolean.parseBoolean(command.nextToken());
        } catch (Exception e) {
            CampaignMain.campaignMain.toUser("Improper command. Try: /c deleteaccount#Name#ScrapUnits",
                  Username,
                  true);
            return;
        }

        if (p == null) {
            CampaignMain.campaignMain.toUser("Couldn't find a player with that name.", Username, true);
            return;
        }

        if (p.getDutyStatus() > mekwars.server.campaign.SPlayer.STATUS_RESERVE) {
            CampaignMain.campaignMain.toUser("Fighting and active players may not be deleted.", Username, true);
            return;
        }

        //non-null player, delete the account
        mekwars.server.campaign.SHouse faction = p.getMyHouse();
        faction.removePlayer(p, !scrapUnits);

        //delete the pfile
        PlayerFiles.delete(p.getName());

        CampaignMain.campaignMain.toUser("You deleted " + p.getName() + "'s account.", Username, true);
        CampaignMain.campaignMain.toUser(Username + " deleted your account.", p.getName(), true);
        CampaignMain.campaignMain.doSendModMail("NOTE", Username + " deleted " + p.getName() + "'s account.");
        //server.MWLogger.modLog(Username + " deleted " + p.getName() + "'s account.");
        CampaignMain.campaignMain.doLogoutPlayer(p.getName(), false);  //Baruk Khazad! 20151110
        if (CampaignMain.campaignMain.getServer()
                  .getClient(mekwars.server.MWChatServer.MWChatServer.clientKey(p.getName())) != null) {
            CampaignMain.campaignMain.getServer().killClient(p.getName(), Username);
        }

        SinglePlayerFactions.dissolveIfEmpty(faction, p.getName());

    }//end process()

    @Override
    public int getExecutionLevel() {return accessLevel;}

    @Override
    public void setExecutionLevel(int i) {accessLevel = i;}

}
