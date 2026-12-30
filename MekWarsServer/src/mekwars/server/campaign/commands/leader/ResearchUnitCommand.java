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

import java.io.File;
import java.util.concurrent.ConcurrentHashMap;

import megamek.common.units.Entity;
import mekwars.common.util.StringUtils;
import mekwars.server.campaign.BuildTable;
import mekwars.server.campaign.CampaignMain;
import mekwars.server.campaign.SHouse;
import mekwars.server.campaign.SUnit;

/**
 * Pays for research on a unit, which adds the unit to the build tables of the faction.
 */
public class ResearchUnitCommand implements mekwars.server.campaign.commands.Command {

    // Starting out at mod level this can be lowered as needed
    int accessLevel = mekwars.server.MWChatServer.auth.IAuthenticator.MODERATOR;
    String syntax = "UnitFileName";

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
        mekwars.server.campaign.SHouse house = player.getMyHouse();
        double cost = 0.0;
        double flu = 0.0;
        String unitFileName = command.nextToken();
        Entity ent = mekwars.server.campaign.SUnit.loadMech(unitFileName);
        String buildTableFile;

        if (house.isNewbieHouse()) {
            CampaignMain.campaignMain.toUser("AM:" +
                                                   CampaignMain.campaignMain.getConfig("NewbieHouseName") +
                                                   " cannot research technology!", Username);
            return;
        }

        if (ent.getModel().equals("OMG-UR-FD")) {
            CampaignMain.campaignMain.toUser("AM:Unknown Unit " + unitFileName, Username);
            return;
        }

        int unitTechLevel = house.getTechResearchLevel(ent.getTechLevel());

        if (unitTechLevel > house.getTechResearchLevel()) {
            CampaignMain.campaignMain.toUser("AM:Your faction is unable to research " +
                                                   StringUtils.aOrAn(ent.getShortNameRaw(), true, true) +
                                                   " at this time, as your factions technology level is to low!",
                  Username);
            return;
        }

        buildTableFile = mekwars.server.campaign.BuildTable.getFileName(house.getName(),
              mekwars.server.campaign.SUnit.getWeightClassDesc(
                    mekwars.server.campaign.SUnit.getEntityWeight(ent)),
              mekwars.server.campaign.BuildTable.STANDARD,
              mekwars.server.campaign.SUnit.getEntityType(ent));

        java.io.File unitsFile = new java.io.File(buildTableFile);
        java.util.concurrent.ConcurrentHashMap<String, Integer> unitList = mekwars.server.campaign.BuildTable.loadBuildTable(
              unitsFile);

        if (unitList.containsKey(unitFileName) &&
                  unitList.get(unitFileName) >=
                        CampaignMain.campaignMain.getIntegerConfig("MaxUnitResearchPoints")) {
            CampaignMain.campaignMain.toUser("AM:Sorry you've researched this unit as much as possible.",
                  Username);
            return;
        }

        cost = CampaignMain.campaignMain.getDoubleConfig("BaseResearchCost");
        if (unitTechLevel > 1) {
            cost *= CampaignMain.campaignMain.getDoubleConfig("ResearchTechLevelCostModifer") * unitTechLevel;
        }
        cost *= CampaignMain.campaignMain.getDoubleConfig("ResearchCostModifier" +
                                                                mekwars.server.campaign.SUnit.getTypeClassDesc(
                                                                      mekwars.server.campaign.SUnit.getEntityType(ent)));
        cost *= CampaignMain.campaignMain.getDoubleConfig("ResearchCostModifier" +
                                                                mekwars.server.campaign.SUnit.getWeightClassDesc(
                                                                      mekwars.server.campaign.SUnit.getEntityWeight(ent)));

        cost = Math.round(cost);

        flu = CampaignMain.campaignMain.getDoubleConfig("BaseResearchFlu");
        if (unitTechLevel > 1) {
            flu *= CampaignMain.campaignMain.getDoubleConfig("ResearchTechLevelFluModifer") * unitTechLevel;
        }
        flu *= CampaignMain.campaignMain.getDoubleConfig("ResearchFluModifier" +
                                                               mekwars.server.campaign.SUnit.getTypeClassDesc(
                                                                     mekwars.server.campaign.SUnit.getEntityType(ent)));
        flu *= CampaignMain.campaignMain.getDoubleConfig("ResearchFluModifier" +
                                                               mekwars.server.campaign.SUnit.getWeightClassDesc(
                                                                     mekwars.server.campaign.SUnit.getEntityWeight(ent)));

        flu = Math.round(flu);

        if (player.getMoney() < cost) {
            CampaignMain.campaignMain.toUser("AM:You need " +
                                                   CampaignMain.campaignMain.moneyOrFluMessage(true,
                                                         true,
                                                         (int) cost) +
                                                   " to research " +
                                                   StringUtils.aOrAn(ent.getShortNameRaw(), true, true) +
                                                   ".", Username);
            return;
        }

        if (player.getInfluence() < flu) {
            CampaignMain.campaignMain.toUser("AM:You need " +
                                                   CampaignMain.campaignMain.moneyOrFluMessage(false,
                                                         true,
                                                         (int) flu) +
                                                   " to research " +
                                                   StringUtils.aOrAn(ent.getShortNameRaw(), true, true) +
                                                   ".", Username);
            return;
        }

        cost = Math.max(0, cost);
        flu = Math.max(0, flu);

        player.addMoney((int) -cost);
        player.addInfluence((int) -flu);

        addResearch(house, ent, BuildTable.STANDARD, unitFileName);
        addResearch(house, ent, BuildTable.REWARD, unitFileName);

        CampaignMain.campaignMain.toUser("AM:You research " +
                                               StringUtils.aOrAn(ent.getShortNameRaw(), true, true) +
                                               " for " +
                                               CampaignMain.campaignMain.moneyOrFluMessage(true,
                                                     true,
                                                     (int) cost) +
                                               " and " +
                                               CampaignMain.campaignMain.moneyOrFluMessage(false,
                                                     true,
                                                     (int) flu), Username);
        CampaignMain.campaignMain.doSendHouseMail(house,
              "NOTE",
              Username + " has researched " + StringUtils.aOrAn(ent.getShortNameRaw(), true, true) + ".");
    }

    /**
     * Makes a unit more frequent in one table of the faction. A faction without a table of its own gets a copy of the
     * one for all factions, which stays as it is.
     */
    private static void addResearch(SHouse house, Entity entity, String folder, String unitFileName) {
        String weightClass = SUnit.getWeightClassDesc(SUnit.getEntityWeight(entity));
        int type = SUnit.getEntityType(entity);
        File currentTable = new File(BuildTable.getFileName(house.getName(), weightClass, folder, type));
        if (folder.equals(BuildTable.REWARD) && !currentTable.exists()) {
            // rewards would be nothing but this unit
            return;
        }

        ConcurrentHashMap<String, Integer> units = BuildTable.loadBuildTable(currentTable);
        units.merge(unitFileName, 1, Integer::sum);
        BuildTable.saveBuildTableFile(BuildTable.getFactionFile(house.getName(), weightClass, folder, type), units);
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
