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

/*
 * Created on 14.04.2004
 *
 */
package mekwars.server.campaign.commands.admin;

import mekwars.common.UnitFactory;
import mekwars.server.campaign.CampaignMain;
import mekwars.server.campaign.commands.Answers;


/**
 * @author Helge Richter
 *
 */

public class AdminCreateFactoryCommand implements mekwars.server.campaign.commands.Command {

    int accessLevel = mekwars.server.MWChatServer.auth.IAuthenticator.ADMIN;
    String syntax = "planet name#factory name#size#faction#type#subfolder#SubfactionAccessLevel";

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
        mekwars.server.campaign.SPlanet planet = CampaignMain.campaignMain.getPlanetFromPartialString(command.nextToken(),
              Username);
        if (planet == null) {
            return;
        }
        String name = command.nextToken();
        if (!Answers.checkFactoryName(name, Username)) {
            return;
        }
        String size = command.nextToken();
        String faction = command.nextToken();
        String buildTableFolder = "0";
        int accessLevel = 0;

        int type = Integer.parseInt(command.nextToken());

        if (command.hasMoreElements()) {buildTableFolder = command.nextToken();}
        if (command.hasMoreElements()) {accessLevel = Integer.parseInt(command.nextToken());}

        mekwars.server.campaign.SUnitFactory fac = new mekwars.server.campaign.SUnitFactory(name,
              planet,
              size,
              faction,
              0,
              100,
              type,
              buildTableFolder,
              accessLevel);

        fac.setID(java.util.UUID.randomUUID().toString());

        java.util.Vector<UnitFactory> uf = planet.getUnitFactories();
        uf.add(fac);
        fac.setPlanet(planet);
        if (planet.getOwner() != null) {
            planet.getOwner().removePlanet(planet);
            planet.getOwner().addPlanet(planet);
            planet.getOwner().sendFactoryStatus();
        }
        planet.updated();

        CampaignMain.campaignMain.toUser("Factory created!", Username, true);

        CampaignMain.campaignMain.doSendModMail("NOTE",
              Username + " has created factory " + fac.getName() + " on planet " + planet.getName());

    }

    @Override
    public int getExecutionLevel() {return accessLevel;}

    @Override
    public void setExecutionLevel(int i) {accessLevel = i;}
}
