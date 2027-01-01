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
import megamek.logging.MMLogger;
import mekwars.server.campaign.CampaignMain;

// AdminLockPlanet#Planet#factory#true/false
/**
 * Locks a factory by giving it a very long refresh time, or unlocks it again.
 */
public class AdminLockFactoryCommand implements mekwars.server.campaign.commands.Command {
    private static final MMLogger LOGGER = MMLogger.create(AdminLockFactoryCommand.class);

    int accessLevel = mekwars.server.MWChatServer.auth.IAuthenticator.ADMIN;
    String syntax = "Planet#factory#true/false";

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

        try {
            mekwars.server.campaign.SPlanet p = (mekwars.server.campaign.SPlanet) CampaignMain.campaignMain.getData()
                                                                        .getPlanetByName(command.nextToken());
            if (p == null) {
                CampaignMain.campaignMain.toUser("Unknown planet!", Username, true);
                return;
            }

            mekwars.server.campaign.SUnitFactory uf = (mekwars.server.campaign.SUnitFactory) CampaignMain.campaignMain.getData()
                                                                                   .getFactoryByName(p,
                                                                                         command.nextToken());
            if (uf == null) {
                CampaignMain.campaignMain.toUser("Unknown factory!", Username, true);
                return;
            }

            boolean lock;
            if (command.hasMoreElements()) {lock = Boolean.parseBoolean(command.nextToken());} else {
                if (uf.isLocked()) {lock = false;} else {lock = true;}
            }
            uf.setLock(lock);

            if (lock) {

                //set 9999 miniticks so factory can be used. use add instead of set so HSUpdates are sent.
                int currMiniTicks = uf.getTicksUntilRefresh();
                uf.addRefresh(9999 - currMiniTicks, true);

                //send messages
                CampaignMain.campaignMain.toUser("You locked " + uf.getName() + " on planet " + p.getName(),
                      Username,
                      true);
                //server.MWLogger.modLog(Username + " has locked "+ uf.getName()+" on planet "+p.getName());
                CampaignMain.campaignMain.doSendModMail("NOTE",
                      Username + " has locked " + uf.getName() + " on planet " + p.getName());

            } else {

                //reset miniticks so factory can be used. use add instead of set so HSUpdates are sent.
                int miniTicksToRemove = uf.getTicksUntilRefresh();
                uf.addRefresh(-miniTicksToRemove, true);

                //send messages
                CampaignMain.campaignMain.toUser("You unlocked " + uf.getName() + " on planet " + p.getName(),
                      Username,
                      true);
                //server.MWLogger.modLog(Username + " has unlocked "+ uf.getName()+" on planet "+p.getName());
                CampaignMain.campaignMain.doSendModMail("NOTE",
                      Username + " has unlocked " + uf.getName() + " on planet " + p.getName());
            }

        } catch (Exception ex) {
            CampaignMain.campaignMain.toUser(
                  "Command failed. Make sure format was: /c adminlockfactory#planetname#factoryname",
                  Username,
                  true);
            LOGGER.error(ex, "");
        }

    }

    @Override
    public int getExecutionLevel() {return accessLevel;}

    @Override
    public void setExecutionLevel(int i) {accessLevel = i;}
}
