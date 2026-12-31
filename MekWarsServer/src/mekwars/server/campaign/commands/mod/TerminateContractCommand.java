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

package mekwars.server.campaign.commands.mod;


import mekwars.server.campaign.CampaignMain;

/**
 * Ends the contract of a mercenary. Half of the payment goes back to the player who offered it, or to the faction if
 * there is no such player.
 */
public class TerminateContractCommand implements mekwars.server.campaign.commands.Command {

    int accessLevel = mekwars.server.MWChatServer.auth.IAuthenticator.MODERATOR;
    String syntax = "Player Name";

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

        //forcibly cancel a mercenary contract, returning escrow funds to hiring faction.
        mekwars.server.campaign.SPlayer p = CampaignMain.campaignMain.getPlayer(command.nextToken());
        mekwars.server.campaign.SHouse faction = p.getMyHouse();

        if (!faction.isMercHouse()) {
            CampaignMain.campaignMain.toUser("Only mercenary players have contracts. Nice try, though.",
                  Username,
                  true);
            return;
        }

        //cast the house and load the contract
        mekwars.server.campaign.mercenaries.MercHouse mercFaction = (mekwars.server.campaign.mercenaries.MercHouse) faction;
        mekwars.server.campaign.mercenaries.ContractInfo contract = mercFaction.getContractInfo(p);

        if (contract == null) {
            CampaignMain.campaignMain.toUser(p.getName() + " has no contract to cancel", Username, true);
            return;
        }

        //contract exists. terminate and return monies.
        int payment = contract.getPayment();
        mekwars.server.campaign.SHouse employer = contract.getEmployingHouse();
        int refund = (int) (payment * .5);

        mekwars.server.campaign.SPlayer contractingPlayer = contract.getOfferingPlayer();
        if (contractingPlayer != null) {
            contractingPlayer.addMoney(refund);
            CampaignMain.campaignMain.toUser(Username +
                                                   " abrogated your contract with "
                                                   +
                                                   p.getName() +
                                                   ". Funds returned from escrow ("
                                                   +
                                                   CampaignMain.campaignMain.moneyOrFluMessage(true,
                                                         true,
                                                         refund,
                                                         true) +
                                                   ").", contractingPlayer.getName(), true);
        } else {contract.getEmployingHouse().setMoney(employer.getMoney() + refund);}

        mercFaction.endContract(p);
        CampaignMain.campaignMain.toUser(Username +
                                               " abrogated your contract with " +
                                               contract.getEmployingHouse().getName() +
                                               ".", p.getName(), true);
        CampaignMain.campaignMain.toUser("You revoked " +
                                               p.getName() +
                                               "'s contract with " +
                                               contract.getEmployingHouse().getName() +
                                               ".", Username, true);

    }//end process()

    @Override
    public int getExecutionLevel() {return accessLevel;}

    @Override
    public void setExecutionLevel(int i) {accessLevel = i;}
}//end TerminateContract
