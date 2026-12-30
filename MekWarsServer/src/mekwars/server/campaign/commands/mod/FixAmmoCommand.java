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

import java.util.List;

import megamek.common.equipment.AmmoMounted;
import megamek.common.equipment.AmmoType;
import megamek.common.units.Entity;
import mekwars.common.util.StringUtils;
import mekwars.server.campaign.CampaignMain;

/**
 * @author Helge Richter
 */
public class FixAmmoCommand implements mekwars.server.campaign.commands.Command {

    int accessLevel = mekwars.server.MWChatServer.auth.IAuthenticator.MODERATOR;
    String syntax = "Player Name#Unit ID";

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

        String targetName;
        mekwars.server.campaign.SPlayer target = null;
        int unitID;

        try {
            targetName = command.nextToken();
            unitID = Integer.parseInt(command.nextToken());
        } catch (Exception ex) {
            CampaignMain.campaignMain.toUser("AM:Invalid Syntax: /FixAmmo Player#UnitID", Username);
            return;
        }

        target = CampaignMain.campaignMain.getPlayer(targetName);

        if (target == null) {
            CampaignMain.campaignMain.toUser("AM:Target player could not be found. Try again.", Username, true);
            return;
        }

        //non null target, so attempt the scrap
        mekwars.server.campaign.SUnit m = target.getUnit(unitID);

        //break out if the player doesn't have a unit with that id
        if (m == null) {
            CampaignMain.campaignMain.toUser("AM:Target player doesn't have a unit with ID# " + unitID + ".",
                  Username,
                  true);
            return;
        }

        fixAmmo(m);
        //tell the player the unit has been fixed
        CampaignMain.campaignMain.toUser(targetName + "'s " + m.getModelName() + "'s ammo has been fixed.",
              Username,
              true);
        CampaignMain.campaignMain.toUser(Username +
                                               " has fixed the ammo on your " +
                                               m.getModelName() +
                                               " (ID#" +
                                               m.getId() +
                                               ")", targetName, true);
        CampaignMain.campaignMain.doSendModMail("NOTE",
              Username +
                    " fixed the ammo on " +
                    StringUtils.aOrAn(m.getModelName(), true) +
                    " belonging to " +
                    targetName);
        target.setSave();
        target.checkAndUpdateArmies(m);
        CampaignMain.campaignMain.toUser("PL|UU|" + m.getId() + "|" + m.toClientText(), targetName, false);
    }

    @Override
    public int getExecutionLevel() {return accessLevel;}

    @Override
    public void setExecutionLevel(int i) {accessLevel = i;}

    /**
     * If the units ammo is different from the baseline entity the ammo is fixed.
     *
     * @param unit
     */
    private void fixAmmo(mekwars.server.campaign.SUnit unit) {
        Entity baseLine = null;
        Entity en = unit.getEntity();

        baseLine = mekwars.server.campaign.SUnit.loadMech(unit.getUnitFilename());

        List<AmmoMounted> baseLineAmmo = baseLine.getAmmo();
        List<AmmoMounted> currentAmmo = en.getAmmo();

        if (baseLineAmmo.size() < 1) {unit.getEntity().getAmmo().clear();}

        for (int pos = 0; pos < baseLineAmmo.size(); pos++) {
            AmmoType baseAmmo = (AmmoType) baseLineAmmo.get(pos).getType();
            AmmoType ammo = (AmmoType) currentAmmo.get(pos).getType();

            if (!ammo.getInternalName().startsWith(baseAmmo.getInternalName())) {
                currentAmmo.get(pos).changeAmmoType(baseAmmo);
            }
        }
    }

}//end ModFullRepairCommand
