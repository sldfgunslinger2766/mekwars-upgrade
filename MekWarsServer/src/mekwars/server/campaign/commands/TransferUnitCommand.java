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

import mekwars.common.Unit;
import mekwars.common.util.StringUtils;
import mekwars.server.campaign.CampaignMain;
import mekwars.server.campaign.chaos.SupportEconomy;

/**
 * Gives a unit to another player.
 */
public class TransferUnitCommand implements Command {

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

        //Acquire needed Data
        String targetPlayer;
        int unitid;
        try {
            targetPlayer = (String) command.nextElement();
            unitid = Integer.parseInt((String) command.nextElement());
        } catch (Exception e) {
            CampaignMain.campaignMain.toUser("AM:Improper format. Try: /c transferunit#TargetPlayer#UnitID",
                  Username,
                  true);
            return;
        }

        mekwars.server.campaign.SPlayer targetplayer = CampaignMain.campaignMain.getPlayer(targetPlayer);
        mekwars.server.campaign.SPlayer player = CampaignMain.campaignMain.getPlayer(Username);
        mekwars.server.campaign.SHouse house = player.getMyHouse();
        boolean usesTechs = CampaignMain.campaignMain.getBooleanConfig("UseTechnicians") &&
                                  !CampaignMain.campaignMain.isUsingAdvanceRepair();

        //Newbie House may not send units!
        if (house.isNewbieHouse()) {
            CampaignMain.campaignMain.toUser("AM:Players in SOL may not transfer units.", Username, true);
            return;
        }

        if (player.mayAcquireWelfareUnits()) {
            CampaignMain.campaignMain.toUser("AM:You may not transfer any of your units while you are on welfare.",
                  Username,
                  true);
            return;
        }

        if (targetplayer == null) {
            CampaignMain.campaignMain.toUser("AM:Could not find target player.", Username, true);
            return;
        }

        //No unit?
        mekwars.server.campaign.SUnit m = player.getUnit(unitid);
        if (m == null) {
            CampaignMain.campaignMain.toUser("AM:You do not own Unit #" + unitid + ".", Username, true);
            return;
        }

        if (Answers.refuseMissingFile(m, Username)) {
            return;
        }

        if (m.getStatus() == Unit.STATUS_FOR_SALE) {
            CampaignMain.campaignMain.toUser("AM:Units that are for sale on the Market may not be transferred.",
                  Username,
                  true);
            return;
        }

        //unit is in armies, and player is active/fighting
        if (player.getAmountOfTimesUnitExistsInArmies(unitid) > 0 &&
                  player.getDutyStatus() >= mekwars.server.campaign.SPlayer.STATUS_ACTIVE) {
            CampaignMain.campaignMain.toUser("AM:You may not tranfer units which are in active armies.",
                  Username,
                  true);
            return;
        }

        //for (SArmy currA : player.getArmies()) {
        //	if (currA.getUnit(unitid) != null && currA.isLocked()) {
        //		CampaignMain.cm.toUser("You may not transfer units which are in fighting armies.", Username, true);
        //		return;
        //	}
        //}

        //Not the same faction?
        if (!targetplayer.getMyHouse().equals(player.getMyHouse()) &&
                  !targetplayer.getMyHouse().getHouseFightingFor(targetplayer).equals(player.getMyHouse())) {
            CampaignMain.campaignMain.toUser("AM:" +
                                                   targetplayer.getName() +
                                                   " is not in your faction. You cannot send him units.",
                  Username,
                  true);
            return;
            //Target has no room?
        } else if (targetplayer.getFreeBays() <
                         mekwars.server.campaign.SUnit.getHangarSpaceRequired(m, targetplayer.getMyHouse()) && !usesTechs) {
            //on a tech server, can accept units past limit. theyre just marked unmaintained
            CampaignMain.campaignMain.toUser("AM:" + targetplayer.getName() + " has no room for that unit.",
                  Username,
                  true);
            return;
            //Target is not logged in?
        } else if (!targetplayer.getMyHouse().isLoggedIntoFaction(targetplayer.getName())) {
            CampaignMain.campaignMain.toUser("AM:" +
                                                   targetplayer.getName() +
                                                   " is not logged in. You may only transfer to players who are online.",
                  Username,
                  true);
            return;
            //Same IP address?
        } else if (Boolean.parseBoolean(house.getConfig("IPCheck"))) {
            if (CampaignMain.campaignMain.getServer().getIP(player.getName()).toString().equals(
                  CampaignMain.campaignMain.getServer().getIP(targetplayer.getName()).toString())) {
                CampaignMain.campaignMain.toUser("AM:" +
                                                       targetplayer.getName() +
                                                       " has the same IP as you do. You can't send him units.",
                      Username,
                      true);
                return;
            }
        }

        if (!targetplayer.hasRoomForUnit(m.getType(), m.getWeightClass())) {
            CampaignMain.campaignMain.toUser("AM:Sorry, " +
                                                   targetplayer.getName() +
                                                   " already has the maximum number of " +
                                                   Unit.getWeightClassDesc(m.getWeightClass()) +
                                                   " " +
                                                   Unit.getTypeClassDesc(m.getType()) +
                                                   "s", Username);
            return;
        }

        if (m.isChristmasUnit() && !CampaignMain.campaignMain.getBooleanConfig("Christmas_AllowTransfer")) {
            CampaignMain.campaignMain.toUser("AM:No re-gifting!", Username);
            return;
        }

        //check transfer charge configuration
        float transferPayment = Float.parseFloat(house.getConfig("TransferPayment"));
        int senderCost = Math.round(transferPayment * player.getCurrentTechPayment());
        int receiverCost = Math.round(transferPayment * targetplayer.getCurrentTechPayment());

        String modName = m.getModelName();

        //if the sender pays, make sure he can afford the transfer without technicians quitting.
        if (!Boolean.parseBoolean(house.getConfig("SenderPaysOnTransfer"))) {senderCost = 0;}
        if (senderCost > player.getMoney()) {
            CampaignMain.campaignMain.toUser("AM:You tried to send " +
                                                   StringUtils.aOrAn(modName, true) +
                                                   " to " +
                                                   targetPlayer +
                                                   ", but you cannot afford the transfer payment (" +
                                                   CampaignMain.campaignMain.moneyOrFluMessage(true,
                                                         true,
                                                         senderCost) +
                                                   ").", Username, true);
            return;
        }

        //if the receiver pays, make sure he can afford the transfer without technicians quitting.
        if (!Boolean.parseBoolean(house.getConfig("ReceiverPaysOnTransfer"))) {receiverCost = 0;}
        if (receiverCost > targetplayer.getMoney()) {
            CampaignMain.campaignMain.toUser("AM:You tried to send " +
                                                   StringUtils.aOrAn(modName, true) +
                                                   " to " +
                                                   targetPlayer +
                                                   ", but he cannot afford the transfer payment. Transfer aborted.",
                  Username,
                  true);
            CampaignMain.campaignMain.toUser("AM:" +
                                                   Username +
                                                   " tried to send you " +
                                                   StringUtils.aOrAn(modName, true) +
                                                   "; however, you cannot afford the tech payment the transfer would trigger (" +
                                                   CampaignMain.campaignMain.moneyOrFluMessage(true,
                                                         true,
                                                         receiverCost) +
                                                   ").", targetPlayer, true);
            return;
        }

        //check for confirmation
        boolean confirmedSend = false;
        if (command.hasMoreElements() && command.nextToken().equals("CONFIRM")) {confirmedSend = true;}

        //load the configurable
        int scrapLevel = Integer.parseInt(house.getConfig("TransferScrapLevel"));

        if (m.getMaintenanceLevel() <= scrapLevel && !confirmedSend) {
            CampaignMain.campaignMain.toUser("AM:The unit you are trying to tranfer is not well maintained." +
                                                   " Equipment which is already in a poor state of repair may be" +
                                                   " irreparably damaged in transit.<br>" +
                                                   " <a href=\"MEKWARS/c transferunit#" +
                                                   targetplayer.getName() +
                                                   "#" +
                                                   unitid +
                                                   "#CONFIRM\">Click here to send the unit anyway</a>",
                  Username,
                  true);
            return;
        } else if (m.getMaintenanceLevel() <= scrapLevel && confirmedSend) {
            int rnd = CampaignMain.campaignMain.getRandomNumber(100) + 1;
            if (rnd > m.getMaintenanceLevel()) {

                //if scrapping costs bills, subtract the appropriate amount.
                int mechscrapprice = 0;
                if ((house.getIntegerConfig("ScrapsAllowed") > 0) && !SupportEconomy.isEnabled()) {
                    mechscrapprice = (int) (player.getMyHouse().getPriceForUnit(m.getWeightClass(), m.getType()) *
                                                  Double.parseDouble(house.getConfig("ScrapCostMultiplier")));
                    if (player.getMoney() < mechscrapprice) {mechscrapprice = player.getMoney();}
                    player.addMoney(-mechscrapprice);
                }

                //remove all flu, even if scrapping is free
                int flutolose = player.getInfluence();
                player.addInfluence(-flutolose);

                String toSend = "AM:The " + modName + " didn't survive transit intact. HQ is displeased (";
                if (mechscrapprice > 0) {
                    toSend += CampaignMain.campaignMain.moneyOrFluMessage(true, false, -mechscrapprice, true) +
                                    ", ";
                }
                toSend += CampaignMain.campaignMain.moneyOrFluMessage(false, false, -flutolose, true) + ").";
                CampaignMain.campaignMain.toUser(toSend, player.getName(), true);

                CampaignMain.campaignMain.toUser("AM:" +
                                                       player.getName() +
                                                       " tried to send you a " +
                                                       modName +
                                                       ", but it didn't survive the trip.",
                      targetplayer.getName(),
                      true);
                player.removeUnit(m.getId(), true);
                return;
            }
        }//end if(badly maintained and transfer confirmed)

        //send messages to the players, and take money if need be.
        String toSender = "AM:You transferred the " + modName + " to " + targetplayer.getName() + ".";
        if (senderCost > 0) {
            toSender += " Paid " +
                              CampaignMain.campaignMain.moneyOrFluMessage(true, false, senderCost) +
                              " to your technicians.";
            player.addMoney(-senderCost);
        }

        String toReceiver = "AM:" + Username + " sent you " + StringUtils.aOrAn(modName, true) + ".";
        if (receiverCost > 0) {
            toReceiver += "Paid " +
                                CampaignMain.campaignMain.moneyOrFluMessage(true, false, receiverCost) +
                                " to your technicians.";
            targetplayer.addMoney(-receiverCost);
        }

        CampaignMain.campaignMain.toUser(toSender, Username, true);
        CampaignMain.campaignMain.toUser(toReceiver, targetPlayer, true);

        //actual unit transfer
        player.removeUnit(m.getId(), true);
        targetplayer.addUnit(m, true);

        //check to see if this put the player into welfare
        if (player.mayAcquireWelfareUnits()) {
            CampaignMain.campaignMain.doSendModMail("NOTE",
                  Username + " has used the Transfer Unit Command to send himself into welfare.");
        }

    }

    @Override
    public int getExecutionLevel() {return accessLevel;}

    @Override
    public void setExecutionLevel(int i) {accessLevel = i;}

    @Override
    public String getSyntax() {return syntax;}
}
