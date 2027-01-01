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


import megamek.common.equipment.AmmoType;
import mekwars.common.util.MunitionUtils;
import mekwars.server.campaign.CampaignMain;

/**
 * Bans a munition for a faction, or lifts the ban.
 */
public class AdminSetHouseAmmoBanCommand implements mekwars.server.campaign.commands.Command {

    int accessLevel = mekwars.server.MWChatServer.auth.IAuthenticator.ADMIN;
    String syntax = "Faction Name#Munition Name";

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

        String faction = "";
        String ammoName = "";
        try {
            faction = command.nextToken();
            ammoName = command.nextToken();
        } catch (Exception ex) {
            CampaignMain.campaignMain.toUser("Invalid syntax. Try: adminsethouseammoban#faction#munitionname",
                  Username,
                  true);
            return;
        }

        mekwars.server.campaign.SHouse h = CampaignMain.campaignMain.getHouseFromPartialString(faction, Username);

        if (h == null) {return;}

        AmmoType.Munitions munition = MunitionUtils.fromName(ammoName);
        if (munition == null) {
            CampaignMain.campaignMain.toUser("Unknown munition: " + ammoName + ".", Username, true);
            return;
        }
        ammoName = CampaignMain.campaignMain.getData().getMunitionsByNumber().getOrDefault(munition, munition.name());

        if (h.getBannedAmmo().remove(munition)) {
            CampaignMain.campaignMain.toUser("Ban on " + ammoName + " lifted for " + h.getName() + ".",
                  Username,
                  true);
            CampaignMain.campaignMain.doSendModMail("NOTE",
                  Username + " lifted the ban on " + ammoName + " for " + h.getName() + ".");
        } else {
            h.getBannedAmmo().add(munition);
            CampaignMain.campaignMain.toUser("Banned " + ammoName + " for " + h.getName() + ".", Username, true);
            CampaignMain.campaignMain.doSendModMail("NOTE",
                  Username + " banned " + ammoName + " for " + h.getName() + ".");
        }

        h.updated();
        CampaignMain.campaignMain.saveBannedAmmo();
    }

    @Override
    public int getExecutionLevel() {return accessLevel;}

    @Override
    public void setExecutionLevel(int i) {accessLevel = i;}
}
