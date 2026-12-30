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

//refreshfactory#planet#factory#useflu(true/false)
/**
 * Refreshes a factory, so that it can produce again at once. The player pays with reward points or influence, if the
 * server allows this.
 */
public class RefreshFactoryCommand implements Command {

    int accessLevel = mekwars.server.MWChatServer.auth.IAuthenticator.GUEST;
    String syntax = "";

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

        mekwars.server.campaign.SPlayer player = CampaignMain.campaignMain.getPlayer(Username);
        String planetName;
        String factoryName;
        boolean useFlu = false; //@salient

        try {
            planetName = command.nextToken();
            factoryName = command.nextToken();
            if (command.hasMoreTokens()) {useFlu = Boolean.parseBoolean(command.nextToken());}
        } catch (Exception e) {
            CampaignMain.campaignMain.toUser(
                  "AM:Improper format. Try: /c refreshfactory#planetname#factoryname#useflu(true/false)",
                  Username,
                  true);
            return;
        }

        if (!CampaignMain.campaignMain.getBooleanConfig("AllowFactoryRefreshForRewards") && !useFlu) {
            CampaignMain.campaignMain.toUser("AM:You may not use " +
                                                   CampaignMain.campaignMain.getConfig("RPShortName") +
                                                   " to refresh a factory on this server.", Username, true);
            return;
        }

        if (CampaignMain.campaignMain.getIntegerConfig("FluToRefreshFactory") == 0 && useFlu) {
            CampaignMain.campaignMain.toUser("AM:You may not use " +
                                                   CampaignMain.campaignMain.getConfig("FluShortName") +
                                                   " to refresh a factory on this server.", Username, true);
            return;
        }

        mekwars.server.campaign.SPlanet p = (mekwars.server.campaign.SPlanet) CampaignMain.campaignMain.getData()
                                                                    .getPlanetByName(planetName);
        if (p == null) {
            CampaignMain.campaignMain.toUser("AM:Could not find planet: " + planetName + ".", Username, true);
            return;
        }

        mekwars.server.campaign.SUnitFactory uf = (mekwars.server.campaign.SUnitFactory) CampaignMain.campaignMain.getData()
                                                                               .getFactoryByName(p, factoryName);
        if (uf == null) {
            CampaignMain.campaignMain.toUser("AM:Could not find factory: " + factoryName + ".", Username, true);
            return;
        }

        if (!player.getMyHouse().equals(p.getOwner())) {
            CampaignMain.campaignMain.toUser("AM:Your faction does not own " + p.getName() + ".", Username, true);
            return;
        }

        // the lock of an administrator works through the ticks, so a refresh would end it
        if (uf.isLocked()) {
            CampaignMain.campaignMain.toUser("AM:" + uf.getName() + " is locked by the staff.", Username, true);
            return;
        }

        if (uf.getTicksUntilRefresh() <= 0) {
            CampaignMain.campaignMain.toUser("AM:" + uf.getName() + " is ready already.", Username, true);
            return;
        }

        int rpCost = CampaignMain.campaignMain.getIntegerConfig("RewardPointToRefreshFactory");
        int fluCost = CampaignMain.campaignMain.getIntegerConfig("FluToRefreshFactory");
        int playerRP = player.getReward();
        int playerFlu = player.getInfluence();

        if (playerRP < rpCost && !useFlu) {
            CampaignMain.campaignMain.toUser(rpCost +
                                                   " " +
                                                   CampaignMain.campaignMain.getConfig("RPLongName") +
                                                   " required to refresh " +
                                                   uf.getName() +
                                                   ". You only have " +
                                                   playerRP +
                                                   ".", Username, true);
            return;
        }

        if (playerFlu < fluCost && useFlu) {
            CampaignMain.campaignMain.toUser(fluCost +
                                                   " " +
                                                   CampaignMain.campaignMain.getConfig("FluLongName") +
                                                   " required to refresh " +
                                                   uf.getName() +
                                                   ". You only have " +
                                                   playerFlu +
                                                   ".", Username, true);
            return;
        }

        if (!useFlu) {player.addReward(-rpCost);} else {player.addInfluence(-fluCost);}

        int ticksToRemove = uf.getTicksUntilRefresh();
        String refresh = uf.addRefresh(-ticksToRemove, true);//use get and add instead of set b/c add sends HS update

        CampaignMain.campaignMain.doSendToAllOnlinePlayers(player.getMyHouse(), "HS|" + refresh, false);

        CampaignMain.campaignMain.toUser("AM:You refreshed " + uf.getName() + " on planet " + p.getName(),
              Username,
              true);
        CampaignMain.campaignMain.doSendHouseMail(player.getMyHouse(),
              "NOTE",
              player.getName() + " refreshed " + uf.getName() + " on planet " + p.getName());
    }

    @Override
    public int getExecutionLevel() {return accessLevel;}

    @Override
    public void setExecutionLevel(int i) {accessLevel = i;}

    @Override
    public String getSyntax() {return syntax;}
}
