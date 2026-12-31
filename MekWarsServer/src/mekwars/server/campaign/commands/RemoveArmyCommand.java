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
import mekwars.server.campaign.SPlayer;

/**
 * Dissolves an army. Its units stay in the hangar.
 */
public class RemoveArmyCommand implements Command {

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

        //get the player
        SPlayer p = CampaignMain.campaignMain.getPlayer(Username);

        if (p == null) {
            CampaignMain.campaignMain.toUser(
                  "AM:Null player while removing army. Report this to an admin. Remove fails.",
                  Username,
                  true);
            return;
        }

        //get ID to remove
        int id = -1;
        try {
            id = Integer.parseInt(command.nextToken());
        } catch (Exception e) {
            CampaignMain.campaignMain.toUser("AM:Improper usage. Try: /c removearmy#ID", Username, true);
            return;
        }

        //try to load the army, and check for a null
        mekwars.server.campaign.SArmy toRemove = p.getArmy(id);
        if (toRemove == null) {
            CampaignMain.campaignMain.toUser("AM:No army with that ID. Remove failed.", Username, true);
            return;
        }

        if (CampaignMain.campaignMain.getOpsManager().getShortOpForPlayer(p) != null) {
            CampaignMain.campaignMain.toUser("AM:You may not modify your armies while in a game.",
                  Username,
                  true);
            return;
        }

        if (p.getDutyStatus() == mekwars.server.campaign.SPlayer.STATUS_ACTIVE && toRemove.getAmountOfUnits() != 0) {
            CampaignMain.campaignMain.toUser("AM:You may not modify armies while active.", Username, true);
            return;
        }

        //break outs passed, so remove the army.
        p.removeArmy(id);
        p.setSave();
        p.resetWeightedArmyNumber();
        CampaignMain.campaignMain.toUser("AM:Army #" + id + " was removed.", Username, true);


    }//end process()

    @Override
    public int getExecutionLevel() {return accessLevel;}

    @Override
    public void setExecutionLevel(int i) {accessLevel = i;}

    @Override
    public String getSyntax() {return syntax;}
}
