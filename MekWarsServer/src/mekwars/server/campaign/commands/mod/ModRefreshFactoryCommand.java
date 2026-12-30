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
 * Original author - Torren (torren@users.sourceforge.net)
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

//modrefreshfactory#planet#factory
/**
 * Refreshes a factory, so that it can produce again at once.
 */
public class ModRefreshFactoryCommand implements mekwars.server.campaign.commands.Command {

    int accessLevel = mekwars.server.MWChatServer.auth.IAuthenticator.MODERATOR;
    String syntax = "Planet Name#Factory Name";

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

        String planetName;
        String factoryName;
        try {
            planetName = command.nextToken();
            factoryName = command.nextToken();
        } catch (Exception e) {
            CampaignMain.campaignMain.toUser("Improper format. Try: /c modrefreshfactory#planetname#factoryname",
                  Username,
                  true);
            return;
        }

        mekwars.server.campaign.SPlanet p = (mekwars.server.campaign.SPlanet) CampaignMain.campaignMain.getData()
                                                                    .getPlanetByName(planetName);
        if (p == null) {
            CampaignMain.campaignMain.toUser("Could not find planet: " + planetName + ".", Username, true);
            return;
        }

        mekwars.server.campaign.SUnitFactory uf = (mekwars.server.campaign.SUnitFactory) CampaignMain.campaignMain.getData()
                                                                               .getFactoryByName(p, factoryName);
        if (uf == null) {
            CampaignMain.campaignMain.toUser("Could not find factory: " + factoryName + ".", Username, true);
            return;
        }

        int ticksToRemove = uf.getTicksUntilRefresh();
        String refresh = uf.addRefresh(-ticksToRemove, true);//use get and add instead of set b/c add sends HS update


        //send update to all players
        if (p.getOwner() != null) {
            CampaignMain.campaignMain.doSendToAllOnlinePlayers(p.getOwner(), "HS|" + refresh, false);
        }

        CampaignMain.campaignMain.doSendModMail("NOTE",
              Username + " has refreshed factory " + uf.getName() + " on planet " + p.getName() + "!");
    }

    @Override
    public int getExecutionLevel() {return accessLevel;}

    @Override
    public void setExecutionLevel(int i) {accessLevel = i;}
}
