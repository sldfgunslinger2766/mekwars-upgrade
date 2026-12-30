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

/**
 * Refuses the contract that another player offered to a mercenary.
 */
public class RefuseContractCommand implements Command {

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

        boolean contractCancelled = false;
        String receivingPlayerName = "";
        boolean offeringPlayerFound = false;
        String offeringPlayerName = command.nextToken();

        for (int i = 0; i < CampaignMain.campaignMain.getUnresolvedContracts().size(); i++) {
            mekwars.server.campaign.mercenaries.ContractInfo info = CampaignMain.campaignMain.getUnresolvedContracts()
                                                                  .get(i);
            if (info.getOfferingPlayerName().equalsIgnoreCase(offeringPlayerName)) {
                offeringPlayerFound = true;
                //MWLogger.mainLog("CANCEL: Offering player found set to true");
                //if contract belong to offering player, check to see if it is for this player.
                receivingPlayerName = info.getPlayerName();
                if (CampaignMain.campaignMain.getPlayer(receivingPlayerName) ==
                          CampaignMain.campaignMain.getPlayer(Username)) {//player can kill contract offer
                    CampaignMain.campaignMain.getUnresolvedContracts().remove(i);
                    contractCancelled = true;
                    CampaignMain.campaignMain.toUser("AM:You refused the contract offered by " +
                                                           offeringPlayerName, Username, true);
                    CampaignMain.campaignMain.toUser(Username + " refused your contract offer",
                          offeringPlayerName,
                          true);
                    CampaignMain.campaignMain.getUnresolvedContracts().trimToSize();
                    break;
                }//end if (contract is offered to player attempting to cancel)
            }//end if(contract offered by proper player)
        }//end for loop
        if (contractCancelled == false) {
            if (offeringPlayerFound == false) {//not found
                CampaignMain.campaignMain.toUser("AM:This player has no outstanding contracts", Username, true);
            } else {//contract is for someone else
                CampaignMain.campaignMain.toUser("AM:This player has not offered you a contract.",
                      Username,
                      true);
            }
        }//end if contract not cancelled.
    }//end process

    @Override
    public int getExecutionLevel() {return accessLevel;}

    @Override
    public void setExecutionLevel(int i) {accessLevel = i;}

    @Override
    public String getSyntax() {return syntax;}
}
