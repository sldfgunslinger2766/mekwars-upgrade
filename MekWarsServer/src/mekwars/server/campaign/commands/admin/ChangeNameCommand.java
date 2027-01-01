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

import java.util.ArrayList;
import java.util.List;

import mekwars.common.campaign.fronts.FrontParty;
import mekwars.common.util.StringUtils;
import mekwars.server.campaign.CampaignMain;
import mekwars.server.campaign.PlayerNames;
import mekwars.server.campaign.mercenaries.ContractInfo;
import mekwars.server.campaign.mercenaries.MercHouse;
import mekwars.server.campaign.saves.PlayerFiles;
import mekwars.server.campaign.saves.SaveGroup;

/**
 * Renames a player who is in reserve, including the account and the saved file.
 */
public class ChangeNameCommand implements mekwars.server.campaign.commands.Command {

    int accessLevel = mekwars.server.MWChatServer.auth.IAuthenticator.ADMIN;
    String syntax = "Old Name#New Name";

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

        //variables
        String oldName = "";
        String newName = "";

        try {
            oldName = command.nextToken();
            newName = command.nextToken();
        } catch (Exception e) {
            CampaignMain.campaignMain.toUser("Improper command. Try: /c changename#oldname#newname",
                  Username,
                  true);
            return;
        }


        mekwars.server.campaign.SPlayer p = CampaignMain.campaignMain.getPlayer(oldName);
        if (p == null) {
            CampaignMain.campaignMain.toUser("Couldn't find player with name " + oldName, Username, true);
            return;
        }

        if (p.getDutyStatus() != mekwars.server.campaign.SPlayer.STATUS_RESERVE) {
            CampaignMain.campaignMain.toUser("You may only rename players who are in reserve.", Username, true);
            return;
        }

        String refusal = PlayerNames.getRefusal(newName);
        if ((refusal == null) && !StringUtils.hasBadChars(newName).isBlank()) {
            refusal = "The name has characters that are not allowed.";
        }
        if (refusal != null) {
            CampaignMain.campaignMain.toUser("AM:The name '" + newName + "' is not allowed. " + refusal,
                  Username,
                  true);
            return;
        }

        // The same name in other letters is the same file and the same player.
        boolean isSamePlayer = newName.equalsIgnoreCase(p.getName());
        boolean isTaken = !isSamePlayer
                                && (PlayerFiles.exists(newName) || (CampaignMain.campaignMain.getPlayer(newName) != null));
        if (isTaken) {
            CampaignMain.campaignMain.toUser("AM:There is already a player with the name '" + newName + "'.",
                  Username,
                  true);
            return;
        }

        //old player exists. nuke him in the faction, then re-add with a new name.
        CampaignMain.campaignMain.doLogoutPlayer(oldName);//logout, for safety ...
        mekwars.server.campaign.SHouse faction = p.getMyHouse();
        boolean isOwner = faction.isSinglePlayerFaction() && faction.isLeader(p.getName());
        // removing the player would end the contract
        ContractInfo contract = null;
        if (faction instanceof MercHouse mercenaries) {
            contract = mercenaries.getContractInfo(p);
            mercenaries.endContract(p);
        }
        faction.removePlayer(p, false);//delete account. dont dupe the units.

        // first save the player with the new name, then delete the file with the old one
        String savedName = p.getName();
        p.setName(newName);
        if (isOwner) {
            faction.addLeader(newName);
        }
        if (contract != null) {
            contract.setPlayerName(newName);
            ((MercHouse) faction).setContract(contract, p);
        }
        renameEmployer(savedName, newName);
        CampaignMain.campaignMain.forceSavePlayer(p);
        CampaignMain.campaignMain.getFronts().rename(new FrontParty(FrontParty.Kind.PLAYER, p.getPlayerId(), newName));
        if (!isSamePlayer && PlayerFiles.exists(newName)) {
            PlayerFiles.delete(savedName);
        }

        CampaignMain.campaignMain.toUser("You changed " + oldName + "'s name to '" + newName + "'.",
              Username,
              true);
        CampaignMain.campaignMain.doSendModMail("NOTE",
              Username + " changed " + oldName + "'s name to '" + newName + "'.");
        CampaignMain.campaignMain.toUser(Username +
                                               " changed your name from '" +
                                               oldName +
                                               "' name to '" +
                                               newName +
                                               "'. Quit and re-join " +
                                               "for the change to take full effect.", oldName, true);

    }//end process()

    /** Changes the name in the contracts that the player has offered, which would otherwise be lost. */
    private static void renameEmployer(String oldName, String newName) {
        List<ContractInfo> contracts = new ArrayList<>(CampaignMain.campaignMain.getUnresolvedContracts());
        for (MercHouse mercenaries : CampaignMain.campaignMain.getMercHouses()) {
            contracts.addAll(mercenaries.getOutstandingContracts().values());
            SaveGroup.addFaction(mercenaries);
        }
        for (ContractInfo contract : contracts) {
            if (oldName.equalsIgnoreCase(contract.getOfferingPlayerName())) {
                contract.setOfferingPlayerName(newName);
            }
        }
    }

    @Override
    public int getExecutionLevel() {return accessLevel;}

    @Override
    public void setExecutionLevel(int i) {accessLevel = i;}

}
