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

import java.util.ResourceBundle;

import mekwars.common.House;
import mekwars.common.Unit;
import mekwars.server.campaign.CampaignMain;

/**
 * Finds units named OMG-UR-FD among the light Meks of all factions, and removes them. The server uses this unit in
 * place of units that it could not load. They would come back with all their details if their files were restored, so
 * the answer says that they are gone for good.
 */
public class AdminListAndRemoveOMGCommand implements mekwars.server.campaign.commands.Command {
    private static final ResourceBundle MESSAGES =
          ResourceBundle.getBundle("mekwars.server.campaign.commands.admin.messages");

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

        /*
         * We know that OMG's are always light meks, so we can loop
         * through every faction's light mek queue to remove them.
         */
        for (House house : CampaignMain.campaignMain.getData().getAllHouses()) {
            mekwars.server.campaign.SHouse faction = (mekwars.server.campaign.SHouse) house;
            java.util.concurrent.ConcurrentLinkedQueue<mekwars.server.campaign.SUnit> units = new java.util.concurrent.ConcurrentLinkedQueue<mekwars.server.campaign.SUnit>(
                  faction.getHangar(Unit.MEK).elementAt(Unit.LIGHT));
            for (mekwars.server.campaign.SUnit currU : units) {
                if (currU.getModelName().equals("OMG-UR-FD")) {
                    CampaignMain.campaignMain.doSendModMail("NOTE",
                          Username +
                                " removed an OMG from the " +
                                faction.getName() +
                                " bays. Should have been a " +
                                currU.getUnitFilename() +
                                ".");
                    CampaignMain.campaignMain.toUser("Removed an OMG from the " +
                                                           faction.getName() +
                                                           " bays. Should have been a " +
                                                           currU.getUnitFilename() +
                                                           ". " + MESSAGES.getString("removeOmg.gone"),
                          Username,
                          true);
                    faction.getHangar(Unit.MEK).elementAt(Unit.LIGHT).removeElement(currU);
                    CampaignMain.campaignMain.doSendToAllOnlinePlayers(faction,
                          "HS|" + faction.getHSUnitRemovalString(currU),
                          false);
                }
            }//end while(units remain in light mek hangar)
        }//end while(factions remain)

    }//end process()

    @Override
    public int getExecutionLevel() {return accessLevel;}

    @Override
    public void setExecutionLevel(int i) {accessLevel = i;}
}//end AdminListAndRemoveOMGCommand
