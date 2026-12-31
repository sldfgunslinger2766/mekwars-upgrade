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
 * MekWars - Copyright (C) 2007
 *
 * Original author - jtighe (torren@users.sourceforge.net)
 *
 * This program is free software; you can redistribute it and/or modify it under
 * the terms of the GNU General Public License as published by the Free Software
 * Foundation; either version 2 of the License, or (at your option) any later
 * version.
 *
 * This program is distributed in the hope that it will be useful, but WITHOUT
 * FOR A PARTICULAR PURPOSE. See the GNU General Public License for more
 * details.
 */

package mekwars.server.campaign.commands.leader;

import java.util.ResourceBundle;

import megamek.common.TechConstants;
import mekwars.common.UnitFactory;
import mekwars.common.util.StringUtils;
import mekwars.server.campaign.CampaignMain;

/**
 * Buys a new factory for the faction on one of its planets. The player pays for it with money and influence.
 */
public class PurchaseFactoryCommand implements mekwars.server.campaign.commands.Command {
    private static final ResourceBundle MESSAGES =
          ResourceBundle.getBundle("mekwars.server.campaign.commands.messages");

    // Starting out at mod level this can be lowered as needed
    int accessLevel = mekwars.server.MWChatServer.auth.IAuthenticator.MODERATOR;
    String syntax = "Factory Name#Type#Weight#Planet";

    @Override
    public String getSyntax() {
        return syntax;
    }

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
        mekwars.server.campaign.SPlanet planet;
        mekwars.server.campaign.SHouse house;
        double cost = 0.0;
        double flu = 0.0;
        int type = mekwars.server.campaign.SUnit.MEK;
        int weight = mekwars.server.campaign.SUnit.LIGHT;
        String name = "";
        int buildType = UnitFactory.BUILD_MEK;

        name = command.nextToken();
        // the name is saved between separators and shown in HTML
        boolean hasBrackets = (name.indexOf('<') != -1) || (name.indexOf('>') != -1);
        if (hasBrackets || !StringUtils.hasBadChars(name).isEmpty()) {
            CampaignMain.campaignMain.toUser("AM:" + MESSAGES.getString("factory.badName"), Username, true);
            return;
        }
        type = Integer.parseInt(command.nextToken());
        weight = Integer.parseInt(command.nextToken());
        planet = CampaignMain.campaignMain.getPlanetFromPartialString(command.nextToken(), null);
        house = player.getMyHouse();

        if (planet == null) {
            CampaignMain.campaignMain.toUser("Unable to find planet.", Username);
            return;
        }

        if (house.isNewbieHouse()) {
            CampaignMain.campaignMain.toUser(CampaignMain.campaignMain.getConfig("NewbieHouseName") +
                                                   " cannot purchase new factories!", Username);
            return;
        }

        if (type == mekwars.server.campaign.SUnit.BATTLEARMOR && house.getTechLevel() < TechConstants.T_IS_TW_ALL) {
            CampaignMain.campaignMain.toUser(
                  "Your factions tech level is not high enough to purchase Battle Armor factories",
                  Username);
            return;
        }

        if (type == mekwars.server.campaign.SUnit.PROTOMEK && house.getTechLevel() < TechConstants.T_CLAN_TW) {
            CampaignMain.campaignMain.toUser(
                  "Your factions tech level is not high enough to purchase ProtoMek factories",
                  Username);
            return;
        }

        if (!planet.isOwner(house.getId())) {
            CampaignMain.campaignMain.toUser("You do not own " + planet.getName(), Username);
            return;
        }

        String buildTable = mekwars.server.campaign.BuildTable.getFileName("Common",
              mekwars.server.campaign.SUnit.getWeightClassDesc(weight),
              mekwars.server.campaign.BuildTable.STANDARD,
              type);

        if (!new java.io.File(buildTable).exists()) {
            CampaignMain.campaignMain.toUser("Sorry but That type of factory cannot be built.", Username);
            return;
        }

        switch (type) {
            case mekwars.server.campaign.SUnit.MEK:
                buildType = UnitFactory.BUILD_MEK;
                break;
            case mekwars.server.campaign.SUnit.INFANTRY:
                buildType = UnitFactory.BUILD_INFANTRY;
                break;
            case mekwars.server.campaign.SUnit.VEHICLE:
                buildType = UnitFactory.BUILD_VEHICLES;
                break;
            case mekwars.server.campaign.SUnit.BATTLEARMOR:
                buildType = UnitFactory.BUILD_BATTLEARMOR;
                break;
            case mekwars.server.campaign.SUnit.PROTOMEK:
                buildType = UnitFactory.BUILD_PROTOMEKS;
                break;
            case mekwars.server.campaign.SUnit.AERO:
                buildType = UnitFactory.BUILD_AERO;
                break;
        }

        cost = CampaignMain.campaignMain.getDoubleConfig("NewFactoryBaseCost");
        cost *= CampaignMain.campaignMain.getDoubleConfig("NewFactoryCostModifier" +
                                                                mekwars.server.campaign.SUnit.getWeightClassDesc(weight));
        cost *= CampaignMain.campaignMain.getDoubleConfig("NewFactoryCostModifier" +
                                                                mekwars.server.campaign.SUnit.getTypeClassDesc(type));

        cost = Math.round(cost);

        flu = CampaignMain.campaignMain.getDoubleConfig("NewFactoryBaseFlu");
        flu *= CampaignMain.campaignMain.getDoubleConfig("NewFactoryFluModifier" +
                                                               mekwars.server.campaign.SUnit.getWeightClassDesc(weight));
        flu *= CampaignMain.campaignMain.getDoubleConfig("NewFactoryFluModifier" +
                                                               mekwars.server.campaign.SUnit.getTypeClassDesc(type));

        flu = Math.round(flu);

        if (player.getMoney() < cost) {
            CampaignMain.campaignMain.toUser("AM:You need " +
                                                   CampaignMain.campaignMain.moneyOrFluMessage(true,
                                                         true,
                                                         (int) cost) +
                                                   " to purchase a factory.", Username);
            return;
        }

        if (player.getInfluence() < flu) {
            CampaignMain.campaignMain.toUser("AM:You need " +
                                                   CampaignMain.campaignMain.moneyOrFluMessage(false,
                                                         true,
                                                         (int) flu) +
                                                   " to purchase a factory.", Username);
            return;
        }

        cost = Math.max(0, cost);
        flu = Math.max(0, flu);

        player.addMoney((int) -cost);
        player.addInfluence((int) -flu);

        mekwars.server.campaign.SUnitFactory fac = new mekwars.server.campaign.SUnitFactory(name,
              planet,
              mekwars.server.campaign.SUnit.getWeightClassDesc(weight),
              house.getName(),
              0,
              CampaignMain.campaignMain.getIntegerConfig("BaseFactoryRefreshRate"),
              buildType,
              mekwars.server.campaign.BuildTable.STANDARD,
              0);
        java.util.Vector<UnitFactory> uf = planet.getUnitFactories();
        uf.add(fac);
        fac.setPlanet(planet);
        planet.setOwner(null, house, true);

        house.updated();
        planet.updated();

        CampaignMain.campaignMain.toUser("AM:You have purchased a factory, " +
                                               name +
                                               ", on planet " +
                                               planet.getName() +
                                               " for " +
                                               CampaignMain.campaignMain.moneyOrFluMessage(true,
                                                     true,
                                                     (int) cost) +
                                               " and " +
                                               CampaignMain.campaignMain.moneyOrFluMessage(false,
                                                     true,
                                                     (int) flu), Username, true);
        CampaignMain.campaignMain.doSendHouseMail(house,
              "NOTE",
              Username + " has purchased a factory, " + name + ", on planet " + planet.getName() + ".");
    }

    @Override
    public int getExecutionLevel() {
        return accessLevel;
    }

    @Override
    public void setExecutionLevel(int i) {
        accessLevel = i;
    }
}// end RequestSubFactionPromotionCommand class
