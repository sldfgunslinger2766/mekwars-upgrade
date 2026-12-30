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

import mekwars.common.util.StringUtils;
import mekwars.server.campaign.CampaignMain;


/**
 * Names an army. The name {@code clear} removes it.
 */
public class NameArmyCommand implements Command {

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

        mekwars.server.campaign.SPlayer p = CampaignMain.campaignMain.getPlayer(Username);
        if (p == null) {
            CampaignMain.campaignMain.toUser("AM:Null Player while renaming army. Report This!.", Username, true);
            return;
        }

        int aid = -1;
        String name = null;
        try {
            aid = Integer.parseInt((String) command.nextElement());
            name = (String) command.nextElement();
        } catch (Exception e) {
            CampaignMain.campaignMain.toUser("AM:Improper format. Try: /c namearmy#ID#Name", Username, true);
            return;
        }

        mekwars.server.campaign.SArmy army = p.getArmy(aid);
        if (army == null) {
            CampaignMain.campaignMain.toUser("AM:Could not find an Army #" + aid + ".", Username, true);
            return;
        }

        if (name.length() > 50) {name = name.substring(0, 50);}

        if (StringUtils.hasBadChars(name).trim().length() > 0) {
            CampaignMain.campaignMain.toUser(StringUtils.hasBadChars(name), Username);
            return;
        }

        //check for a clear
        if (name.equals("clear")) {name = " ";}

        //set the name
        army.setName(name);

        //check to see if this is a silent rename (new army). if not, tell player.
        if (command.hasMoreElements()) {
            String silent = (String) command.nextElement();
            if (!silent.equals("SILENT")) {
                CampaignMain.campaignMain.toUser("AM:Army " + army.getID() + " renamed.", Username, true);
            }
        }

    }//end process()

    @Override
    public int getExecutionLevel() {return accessLevel;}

    @Override
    public void setExecutionLevel(int i) {accessLevel = i;}

    @Override
    public String getSyntax() {return syntax;}
}//end NameArmyCommand.java
