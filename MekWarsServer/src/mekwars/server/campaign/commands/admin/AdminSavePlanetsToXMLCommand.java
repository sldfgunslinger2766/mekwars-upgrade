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

import mekwars.common.Continent;
import mekwars.common.House;
import mekwars.common.Planet;
import mekwars.common.Unit;
import mekwars.common.UnitFactory;
import megamek.logging.MMLogger;
import mekwars.server.campaign.CampaignMain;

public class AdminSavePlanetsToXMLCommand implements mekwars.server.campaign.commands.Command {
    private static final MMLogger LOGGER = MMLogger.create(AdminSavePlanetsToXMLCommand.class);
    int accessLevel = mekwars.server.MWChatServer.auth.IAuthenticator.ADMIN;
    String syntax = "";

    public String getSyntax() {
        return syntax;
    }

    public void process(java.util.StringTokenizer command, String Username) {

        // access level check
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
            java.io.FileOutputStream out = new java.io.FileOutputStream("./campaign/saveplanets.xml");
            java.io.PrintStream p = new java.io.PrintStream(out);
            p.println("<?xml version=\"1.0\" encoding=\"UTF-8\"?><!DOCTYPE DOCUMENT SYSTEM \"planets.dtd\">");
            p.println("<DOCUMENT>");
            p.println("<MEGAMEKNETPLANETDATA>");

            for (Planet planets : CampaignMain.campaignMain.getData().getAllPlanets()) {
                mekwars.server.campaign.SPlanet planet = (mekwars.server.campaign.SPlanet) planets;
                p.println("	<PLANET>");
                p.println("		<NAME>" + planet.getName() + "</NAME>");
                p.println("		<COMPPRODUCTION>" + planet.getCompProduction() + "</COMPPRODUCTION>");
                p.println("		<XCOOD>" + planet.getPosition().x + "</XCOOD>");
                p.println("		<YCOOD>" + planet.getPosition().y + "</YCOOD>");
                p.println("		<INFLUENCE>");
                for (House flu : planet.getInfluence().getHouses()) {
                    p.println("			<INF>");
                    mekwars.server.campaign.SHouse faction = (mekwars.server.campaign.SHouse) flu;
                    p.println("				<FACTION>" + faction.getName() + "</FACTION>");
                    p.println("				<AMOUNT>" +
                                    planet.getInfluence().getInfluence(faction.getId()) +
                                    "</AMOUNT>");
                    p.println("			</INF>");
                }
                p.println("		</INFLUENCE>");
                p.print("       <ORIGINALOWNER>");
                p.print(planet.getOriginalOwner());
                p.println("</ORIGINALOWNER>");
                for (UnitFactory UF : planet.getUnitFactories()) {
                    p.println("		<UNITFACTORY>");
                    mekwars.server.campaign.SUnitFactory factory = (mekwars.server.campaign.SUnitFactory) UF;
                    p.println("			<FACTORYNAME>" + factory.getName() + "</FACTORYNAME>");
                    p.println("			<SIZE>" + factory.getSize() + "</SIZE>");
                    p.println("			<FOUNDER>" + factory.getFounder() + "</FOUNDER>");
                    p.println("			<BUILDTABLEFOLDER>" + factory.getBuildTableFolder().substring(
                          mekwars.server.campaign.BuildTable.STANDARD.length()) + "</BUILDTABLEFOLDER>");
                    if (factory.canProduce(Unit.MEK)) {
                        p.println("			<TYPE>Mek</TYPE>");
                    }
                    if (factory.canProduce(Unit.INFANTRY)) {
                        p.println("			<TYPE>Infantry</TYPE>");
                    }
                    if (factory.canProduce(Unit.VEHICLE)) {
                        p.println("			<TYPE>Vehicle</TYPE>");
                    }
                    if (factory.canProduce(Unit.PROTOMEK)) {
                        p.println("         <TYPE>PROTOMEK</TYPE>");
                    }
                    if (factory.canProduce(Unit.BATTLEARMOR)) {
                        p.println("         <TYPE>BATTLEARMOR</TYPE>");
                    }
                    if (factory.canProduce(Unit.AERO)) {
                        p.println("         <TYPE>AERO</TYPE>");
                    }
                    p.println("		</UNITFACTORY>");
                }

                for (Continent pe : planet.getEnvironments().toArray()) {
                    p.println("		<CONTINENT>");
                    p.println("			<TERRAIN>" + pe.getEnvironment().getName() + "</TERRAIN>");
                    p.println("			<ADVTERRAIN>" + pe.getAdvancedTerrain().getName() + "</ADVTERRAIN>");
                    p.println("			<SIZE>" + pe.getSize() + "</SIZE>");
                    p.println("		</CONTINENT>");
                }
                p.println("     <WAREHOUSE>" + planet.getBaysProvided() + "</WAREHOUSE>");
                if (planet.getPlanetFlags().size() > 0) {
                    p.println("     <PLANETOPFLAGS>");
                    for (String key : planet.getPlanetFlags().keySet()) {
                        p.println("          <OPKEY>" + key + "</OPKEY>");
                        p.println("          <OPNAME>" + planet.getPlanetFlags().get(key) + "</OPNAME>");
                    }
                    p.println("     </PLANETOPFLAGS>");
                }
                p.println("     <HOMEWORLD>" + planet.isHomeWorld() + "</HOMEWORLD>");
                p.println("	</PLANET>");
            }
            p.println("</MEGAMEKNETPLANETDATA>");
            p.println("</DOCUMENT>");
            p.close();
            out.close();
        } catch (Exception ex) {
            LOGGER.error(ex, "");
        }
        CampaignMain.campaignMain.toUser("XML saved!", Username, true);
        CampaignMain.campaignMain.doSendModMail("NOTE", Username + " has saved the universe to XML");

    }

    public int getExecutionLevel() {
        return accessLevel;
    }

    public void setExecutionLevel(int i) {
        accessLevel = i;
    }
}
