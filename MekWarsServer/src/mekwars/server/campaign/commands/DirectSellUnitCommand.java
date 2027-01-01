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
import mekwars.server.campaign.RepairShop;

/**
 * Sells a unit directly to another player, without the black market.
 */
public class DirectSellUnitCommand implements Command {

    int accessLevel = 2;
    String syntax = "buyer#seller#unitid#sellPrice";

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

        // Syntax directsellUnit#buyername#sellername#unitid#sellprice
        mekwars.server.campaign.SPlayer p = CampaignMain.campaignMain.getPlayer(Username);

        if (p.mayAcquireWelfareUnits()) {
            CampaignMain.campaignMain.toUser("AM:You may not sell any of you units while you are on welfare.",
                  Username,
                  true);
            return;
        }

        // Acquire needed Data
        String buyer = command.nextToken();
        String seller = command.nextToken();

        int unitid = Integer.parseInt((String) command.nextElement());
        int sellPrice = Integer.parseInt(command.nextToken());
        mekwars.server.campaign.SPlayer pBuyer = CampaignMain.campaignMain.getPlayer(buyer);
        mekwars.server.campaign.SPlayer pSeller = CampaignMain.campaignMain.getPlayer(seller);
        boolean usesTechs = CampaignMain.campaignMain.getBooleanConfig("UseTechnicians");

        if (!CampaignMain.campaignMain.getBooleanConfig("UseDirectSell")) {
            CampaignMain.campaignMain.toUser("AM:Direct Sell is not allowed on this server!", Username, true);
            return;
        }

        if (pSeller == null) {
            CampaignMain.campaignMain.toUser("AM:Selling player (" + seller + ") could not be found.",
                  Username,
                  true);
            return;
        }

        if (pBuyer == null) {
            CampaignMain.campaignMain.toUser("AM:Buying player (" + buyer + ") could not be found.",
                  Username,
                  true);
            return;
        }

        if (sellPrice < 0) {
            CampaignMain.campaignMain.toUser("AM:The price must not be negative.", Username, true);
            return;
        }

        // Only the owner offers a unit, and only the buyer accepts. Names are not case-sensitive.
        boolean confirmedSend = command.hasMoreTokens() && command.nextToken().equals("CONFIRM");
        String expectedSender = confirmedSend ? pBuyer.getName() : pSeller.getName();
        boolean isSamePlayer = pBuyer.getName().equalsIgnoreCase(pSeller.getName());
        if (isSamePlayer || !Username.equalsIgnoreCase(expectedSender)) {
            reportIllegalSale(Username, buyer, seller, unitid);
            return;
        }

        // Newbie House may not send units!
        if (pSeller.getMyHouse().isNewbieHouse()) {
            CampaignMain.campaignMain.toUser("AM:Players in SOL may not direct sell units.", Username, true);
            return;
        }

        // Acquire Unit
        mekwars.server.campaign.SUnit m = pSeller.getUnit(unitid);
        if (m == null) {
            CampaignMain.campaignMain.toUser("AM:Could not find a unit with ID#" + unitid + ".", Username, true);
            return;
        }

        if (Answers.refuseMissingFile(m, Username)) {
            return;
        }

        if (m.getStatus() == Unit.STATUS_FOR_SALE) {
            CampaignMain.campaignMain.toUser("AM:You may not directly sell units already on the open market.",
                  Username,
                  true);
            return;
        }

        if (m.isChristmasUnit() && !CampaignMain.campaignMain.getBooleanConfig("Christmas_AllowDirectSell")) {
            CampaignMain.campaignMain.toUser("AM:You may not sell Christmas units.", Username);
            return;
        }

        // Target has no room?
        if (pBuyer.getFreeBays() < mekwars.server.campaign.SUnit.getHangarSpaceRequired(m, pBuyer.getMyHouse()) && !usesTechs) {
            // on a tech server, can accept units past limit. theyre just marked
            // unmaintained
            CampaignMain.campaignMain.toUser(pBuyer.getName() + " has no room for that unit.", seller, true);
            return;
            // Target is not logged in?
        } else if (!pBuyer.getMyHouse().isLoggedIntoFaction(buyer)) {
            CampaignMain.campaignMain.toUser(pBuyer.getName() +
                                                   " is not logged in. You may only transfer to pSellers who are online.",
                  Username,
                  true);
            return;
            // Same IP address?
        } else if (CampaignMain.campaignMain.getBooleanConfig("IPCheck")) {
            if (CampaignMain.campaignMain.getServer().getIP(pSeller.getName()).toString().equals(
                  CampaignMain.campaignMain.getServer().getIP(pBuyer.getName()).toString())) {
                CampaignMain.campaignMain.toUser(pBuyer.getName() +
                                                       " has the same IP as you do. You can't send him units.",
                      Username,
                      true);
                return;
            }
        }

        if (!pBuyer.hasRoomForUnit(m.getType(), m.getWeightClass())) {
            CampaignMain.campaignMain.toUser(pBuyer.getName() +
                                                   " has no room for another " +
                                                   Unit.getWeightClassDesc(m.getWeightClass()) +
                                                   " " +
                                                   Unit.getTypeClassDesc(m.getType()), Username, true);
            return;
        } else if (m.getStatus() == Unit.STATUS_UNMAINTAINED) {
            CampaignMain.campaignMain.toUser("AM:You may not sell unmaintained Meks.", Username, true);
            return;
        } else if (pSeller.getAmountOfTimesUnitExistsInArmies(m.getId()) > 0 &&
                         pSeller.getDutyStatus() == mekwars.server.campaign.SPlayer.STATUS_ACTIVE) {
            CampaignMain.campaignMain.toUser("AM:You may not sell units which are in active armies.",
                  Username,
                  true);
            return;
        }// end (unit is in armies and player is active)

        for (mekwars.server.campaign.SArmy currA : pSeller.getArmies()) {
            if (currA.isLocked() && currA.getUnit(m.getId()) != null) {
                CampaignMain.campaignMain.toUser("AM:You may not sell units which are in fighting armies.",
                      pSeller.getName(),
                      true);
                return;
            }
        }

        // check transfer charge configuration
        String basePayment = "SellDirect" +
                                   Unit.getWeightClassDesc(m.getWeightClass()) +
                                   Unit.getTypeClassDesc(m.getType()) +
                                   "Price";
        int transferPayment = CampaignMain.campaignMain.getIntegerConfig(basePayment);

        // if the receiver pays, make sure he can afford the transfer without
        // technicians quitting.
        long totalCost = (long) transferPayment + sellPrice;
        if (totalCost >= Integer.MAX_VALUE) {
            CampaignMain.campaignMain.toUser("AM:The price is too high.", Username, true);
            return;
        }
        int costToRecipient = (int) totalCost;

        if (!confirmedSend) {
            pSeller.offerDirectSale(pBuyer.getName(), unitid, sellPrice);
            CampaignMain.campaignMain.toUser(seller +
                                                   " is trying to sell you " +
                                                   StringUtils.aOrAn(m.getModelName(), true) +
                                                   " for " +
                                                   CampaignMain.campaignMain.moneyOrFluMessage(true,
                                                         true,
                                                         costToRecipient) +
                                                   "<br><a href=\"MEKWARS/c directsellunit#" +
                                                   pBuyer.getName() +
                                                   "#" +
                                                   pSeller.getName() +
                                                   "#" +
                                                   unitid +
                                                   "#" +
                                                   sellPrice +
                                                   "#CONFIRM\">Click here to buy</a>", buyer, true);
            return;
        }

        if (!pSeller.takeDirectSaleOffer(pBuyer.getName(), unitid, sellPrice)) {
            reportIllegalSale(Username, buyer, seller, unitid);
            return;
        }

        if (pBuyer.getMoney() < costToRecipient + 1) {
            CampaignMain.campaignMain.toUser("AM:You tried to sell " +
                                                   StringUtils.aOrAn(m.getModelName(), true) +
                                                   " to " +
                                                   pBuyer.getName() +
                                                   ", but they " +
                                                   "cannot afford the payment. Transaction aborted.",
                  seller,
                  true);
            CampaignMain.campaignMain.toUser(seller +
                                                   " tried to sell you " +
                                                   StringUtils.aOrAn(m.getModelName(), true) +
                                                   "; however, you could not " +
                                                   "afford the payment (" +
                                                   CampaignMain.campaignMain.moneyOrFluMessage(true,
                                                         true,
                                                         costToRecipient) +
                                                   ").", pBuyer.getName(), true);
            return;
        }// end if(receiver cant pay)

        // Nothing prevents it from happening, so send the unit
        pBuyer.addMoney(-costToRecipient);
        pSeller.addMoney(sellPrice);

        String result = "AM:The " +
                              m.getModelName() +
                              " was sold to " +
                              pBuyer.getName() +
                              " for " +
                              CampaignMain.campaignMain.moneyOrFluMessage(true, true, costToRecipient);

        if (costToRecipient - sellPrice > 0) {
            result += ".  However your contacts took " +
                            CampaignMain.campaignMain.moneyOrFluMessage(true,
                                  true,
                                  (costToRecipient - sellPrice)) +
                            " for themselves.";
        }

        CampaignMain.campaignMain.toUser(result, seller, true);
        CampaignMain.campaignMain.toUser(pSeller.getName() +
                                               " has sold you " +
                                               StringUtils.aOrAn(m.getModelName(), true) +
                                               " for " +
                                               CampaignMain.campaignMain.moneyOrFluMessage(true,
                                                     true,
                                                     costToRecipient) +
                                               ".", pBuyer.getName(), true);

        pSeller.removeUnit(m.getId(), true);
        RepairShop.receivePurchase(m);
        pBuyer.addUnit(m, true);

        if (p.mayAcquireWelfareUnits()) {
            CampaignMain.campaignMain.doSendModMail("NOTE",
                  Username + " has used the Direct Sell Command and sent themself into welfare.");
        }

    }

    private static void reportIllegalSale(String sender, String buyer, String seller, int unitId) {
        CampaignMain.campaignMain.toUser("AM:Illegal transaction! The staff was alerted!", sender, true);
        CampaignMain.campaignMain.doSendModMail("NOTE",
              sender +
                    " tried to illegally buy a unit from another player<br>Username: " +
                    sender +
                    " Buyer: " +
                    buyer +
                    " Seller: " +
                    seller +
                    " Unitid: " +
                    unitId);
    }

    @Override
    public int getExecutionLevel() {
        return accessLevel;
    }

    @Override
    public void setExecutionLevel(int i) {
        accessLevel = i;
    }

    @Override
    public String getSyntax() {
        return syntax;
    }
}
