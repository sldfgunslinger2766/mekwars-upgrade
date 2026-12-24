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

package mekwars.server.campaign.util;

import java.io.File;

import mekwars.common.AdvancedTerrain;
import mekwars.common.Continent;
import mekwars.common.Influences;
import mekwars.common.PlanetEnvironments;
import mekwars.common.UnitFactory;
import megamek.logging.MMLogger;
import mekwars.server.campaign.CampaignMain;

public class XMLPlanetDataParser implements XMLDataResponder {
    private static final MMLogger LOGGER = MMLogger.create(XMLPlanetDataParser.class);
    public java.util.TreeMap<Integer, AdvancedTerrain> AdvTerrTreeMap = new java.util.TreeMap<Integer, AdvancedTerrain>();
    String lastElement = "";
    String lastInfFaction = "";
    String Name = "";
    String MFName = null;
    String MFSize = null;
    String MFFounder = null;
    String XCood = null;
    String YCood = null;
    int Income;
    int MFTicksUntilRefresh = 0;
    int MFRefreshSpeed = 100;
    int Type = 0;
    String buildTableFolder = "0";
    int accessLevel = 0;
    java.util.HashMap<Integer, Integer> Influence = new java.util.HashMap<Integer, Integer>();// House
    // ID,
    // Amount
    java.util.Vector<mekwars.server.campaign.SPlanet> planets = new java.util.Vector<mekwars.server.campaign.SPlanet>(1, 1);
    java.util.Vector<UnitFactory> unitFactories = new java.util.Vector<UnitFactory>(1, 1);
    boolean conquerable = true;
    int xmap = 1;
    int ymap = 1;
    int xboard = 16;
    int yboard = 17;
    int lowtemp = 25;
    int hitemp = 25;
    double gravity = 1.0;
    boolean vacuum = false;
    int nightchance = 0;
    int nightmod = 0;
    int minVisibility = 100;
    int maxVisibility = 100;
    int blizzardChance = 0;
    int blowingSandChance = 0;
    int heavySnowfallChance = 0;
    int lightRainfallChance = 0;
    int heavyRainfallChance = 0;
    int moderateWindsChance = 0;
    int highWindsChance = 0;
    boolean map = false;
    String mapname = "";
    String aterrainName = "";
    int CompProduction = 0;
    int Warehousesize = 0;
    boolean inWarehouse = false;
    boolean inContinent = false;
    boolean hasAdvancedTerrain = false;
    int terrainProb = 0;
    String terrainName = "";
    String advTerrainName = "";
    String OriginalOwner = CampaignMain.campaignMain.getConfig("NewbieHouseName");
    String OpFlag = "";
    String OpName = "";
    boolean isHomeWorld = false;
    boolean singlePlayerFactions = CampaignMain.campaignMain.getBooleanConfig("AllowSinglePlayerFactions");
    private String filename;
    private String Description = "";
    private PlanetEnvironments PlanEnv = new PlanetEnvironments();
    private AdvancedTerrain AdvTerr = null;
    private java.util.TreeMap<String, String> OpFlags = new java.util.TreeMap<String, String>();
    private int counter = 1;

    public XMLPlanetDataParser(String filename) {

        this.filename = filename;
        try {
            XMLDataReader.read(new File(filename), this);
        } catch (Exception ex) {
            LOGGER.error(ex, "");
        }
    }

    public static String newLineToBR(String data) {
        java.util.StringTokenizer tokened = new java.util.StringTokenizer(data, "\n");
        String result = new String();
        while (tokened.hasMoreElements()) {
            result += tokened.nextElement();
            if (tokened.hasMoreElements()) {
                result += "<BR>";
            }
        }
        return result;
    }

    public java.util.Vector<mekwars.server.campaign.SPlanet> getPlanets() {
        return planets;
    }

    @Override
    public void recordElementStart(String name) {
        // MWLogger.mainLog(prefix+"Element: "+name);
        lastElement = name;
        if (name.equalsIgnoreCase("WAREHOUSE")) {
            inWarehouse = true;
        }
        if (name.equalsIgnoreCase("CONTINENT")) {
            inContinent = true;
        }

        /*
         * if (attr!=null) { Enumeration e = attr.keys();
         * System.out.print(prefix); String conj = ""; while
         * (e.hasMoreElements()) { Object k = e.nextElement();
         * System.out.print(conj+k+" = "+attr.get(k)); conj = ", "; }
         * MWLogger.mainLog(""); } prefix = prefix+" ";
         */
    }

    @Override
    public void recordElementEnd(String name) {

        if (name.equalsIgnoreCase("TIMEZONE")) {
            LOGGER.error("planets.xml contains TIMEZONE field. No longer necessary!");
        }

        if (name.equalsIgnoreCase("UNITFACTORY")) {
            if (MFName != null && MFFounder != null && MFSize != null) {

                // if (Type == 0)
                // Type = Unit.MEK;

                mekwars.server.campaign.SUnitFactory mf = new mekwars.server.campaign.SUnitFactory(MFName,
                      null,
                      MFSize,
                      MFFounder,
                      MFTicksUntilRefresh,
                      MFRefreshSpeed,
                      Type,
                      buildTableFolder,
                      accessLevel);
                unitFactories.add(mf);

                // RESET VARIABLES
                MFName = null;
                MFSize = null;
                MFFounder = null;
                MFTicksUntilRefresh = 0;
                MFRefreshSpeed = 100;
                Type = 0;
                buildTableFolder = "0";
                accessLevel = 0;
            }
        }
        if (name.equalsIgnoreCase("CONTINENT")) {
            //TODO remove this later MDR
            LOGGER.info("continent to try and add is: " +
                                   terrainProb +
                                   "% " +
                                   terrainName +
                                   "[" +
                                   CampaignMain.campaignMain.getData().getTerrainByName(terrainName).getId() +
                                   "]"
                                   +
                                   "(" +
                                   advTerrainName +
                                   "[" +
                                   CampaignMain.campaignMain.getData()
                                         .getAdvancedTerrainByName(advTerrainName)
                                         .getId() +
                                   "])");

            Continent cont = new Continent(terrainProb,
                  CampaignMain.campaignMain.getData().getTerrainByName(terrainName),
                  CampaignMain.campaignMain.getData().getAdvancedTerrainByName(advTerrainName));
            PlanEnv.add(cont);
            terrainProb = 0;
            terrainName = "";
            advTerrainName = "";
            inContinent = false;
        }

        if (name.equalsIgnoreCase("OPNAME")) {
            OpFlags.put(OpFlag, OpName);
            OpFlag = "";
            OpName = "";
        }

        if (name.equalsIgnoreCase("PLANET")) {
            LOGGER.info("PLANET READ");
            mekwars.server.campaign.SPlanet p;
            p = new mekwars.server.campaign.SPlanet(counter++,
                  Name,
                  null,
                  Income,
                  CompProduction,
                  Double.parseDouble(XCood),
                  Double.parseDouble(YCood));
            for (int i = 0; i < unitFactories.size(); i++) {
                mekwars.server.campaign.SUnitFactory MF = (mekwars.server.campaign.SUnitFactory) unitFactories.get(i);
                MF.setPlanet(p);
            }
            p.setUnitFactories(unitFactories);
            p.setEnvironments(PlanEnv);
            p.setDescription(Description);
            p.setBaysProvided(Warehousesize);
            LOGGER.info("Influence: " + Influence);
            // This has to be called last since the Bays provided are added to
            // the faction then for instance
            p.setInfluence(new Influences(Influence));
            p.setConquerable(conquerable);
            p.setMapSize(new java.awt.Dimension(xmap, ymap));
            p.setBoardSize(new java.awt.Dimension(xboard, yboard));
            /*
             * for ( Integer id: AdvTerrTreeMap.keySet() ){
             * p.getAdvancedTerrain().put(id,AdvTerrTreeMap.get(id)); }
             */
            if (singlePlayerFactions &&
                      !OriginalOwner.equalsIgnoreCase(CampaignMain.campaignMain.getConfig("NewbieHouseName"))) {
                p.setOriginalOwner("None");
            } else {
                p.setOriginalOwner(OriginalOwner);
            }
            p.setPlanetFlags(OpFlags);
            p.setHomeWorld(isHomeWorld);

            planets.add(p);

            // RESET VARIABLES
            conquerable = true;
            Name = null;
            Income = 0;
            XCood = null;
            YCood = null;
            Influence = new java.util.HashMap<Integer, Integer>();
            OpFlags.clear();
            unitFactories = new java.util.Vector<UnitFactory>(1, 1);
            Description = "";
            PlanEnv = new PlanetEnvironments();
            Warehousesize = 0;
            CompProduction = 0;
            hasAdvancedTerrain = false;
            xboard = -1;
            yboard = -1;
            nightchance = 0;
            nightmod = 0;
            map = false;
            mapname = "";
            aterrainName = "";
            advTerrainName = "";
            gravity = 1.0;
            vacuum = false;
            lowtemp = 25;
            hitemp = 25;
            ymap = -1;
            xmap = -1;
            isHomeWorld = false;
            minVisibility = 100;
            maxVisibility = 100;
            blizzardChance = 0;
            blowingSandChance = 0;
            heavySnowfallChance = 0;
            lightRainfallChance = 0;
            heavyRainfallChance = 0;
            moderateWindsChance = 0;
            highWindsChance = 0;

            OriginalOwner = CampaignMain.campaignMain.getConfig("NewbieHouseName");
            AdvTerr = null;
            AdvTerrTreeMap.clear();

        }
        if (name.equalsIgnoreCase("WAREHOUSE")) {
            inWarehouse = false;
        }
    }

    @Override
    public void recordCharData(String charData) {
        if (!charData.equalsIgnoreCase("")) {
            LOGGER.info(lastElement + " --> " + charData);
        } else {
            lastElement = "";
        }

        if (lastElement.equalsIgnoreCase("NAME")) {
            Name = charData;
            LOGGER.info(Name);
        } else if (lastElement.equalsIgnoreCase("INCOME")) {
            Income = Integer.parseInt(charData);
        } else if (lastElement.equalsIgnoreCase("XCOOD")) {
            XCood = charData;
        } else if (lastElement.equalsIgnoreCase("YCOOD")) {
            YCood = charData;
        } else if (lastElement.equalsIgnoreCase("WAREHOUSE")) {
            Warehousesize = Integer.parseInt(charData);
        } else if (lastElement.equalsIgnoreCase("FACTION")) {
            lastInfFaction = charData;
            if (singlePlayerFactions &&
                      !lastInfFaction.equalsIgnoreCase(CampaignMain.campaignMain.getConfig("NewbieHouseName"))) {
                lastInfFaction = "None";
            }
        } else if (lastElement.equalsIgnoreCase("AMOUNT")) {
            mekwars.server.campaign.SHouse h = CampaignMain.campaignMain.getHouseFromPartialString(lastInfFaction, null);
            if (h != null) {
                Influence.put(h.getId(), Integer.parseInt(charData));
                LOGGER.info("Parsed: " + h.toString() + " - " + charData);
            } else {
                LOGGER.info("ERROR READING FACTION: " + lastInfFaction);
            }
        } else if (lastElement.equalsIgnoreCase("FACTORYNAME")) {
            MFName = charData;
        } else if (lastElement.equalsIgnoreCase("FOUNDER")) {
            MFFounder = charData;
        } else if (lastElement.equalsIgnoreCase("SIZE")) {
            if (inWarehouse) {
                Warehousesize = Integer.parseInt(charData);
            } else if (inContinent) {
                terrainProb = Integer.parseInt(charData);
            } else {
                MFSize = charData;
            }
        } else if (lastElement.equalsIgnoreCase("TICKSUNTILREFRESH")) {
            MFTicksUntilRefresh = Integer.parseInt(charData);
        } else if (lastElement.equalsIgnoreCase("REFRESHSPEED")) {
            MFRefreshSpeed = Integer.parseInt(charData);
        } else if (lastElement.equalsIgnoreCase("TYPE")) {
            if (charData.equalsIgnoreCase("VEHICLE")) {
                Type = Type + UnitFactory.BUILD_VEHICLES;
            } else if (charData.equalsIgnoreCase("INFANTRY")) {
                Type = Type + UnitFactory.BUILD_INFANTRY;
            } else if (charData.equalsIgnoreCase("BATTLEARMOR")) {
                Type = Type + UnitFactory.BUILD_BATTLEARMOR;
            } else if (charData.equalsIgnoreCase("PROTOMEK")) {
                Type = Type + UnitFactory.BUILD_PROTOMEKS;
            } else if (charData.equalsIgnoreCase("AERO")) {
                Type = Type + UnitFactory.BUILD_AERO;
            } else {
                Type = Type + UnitFactory.BUILD_MEK;
            }
        } else if (lastElement.equalsIgnoreCase("COMPPRODUCTION")) {
            CompProduction = Integer.parseInt(charData);
        } else if (lastElement.equalsIgnoreCase("CONQUERABLE")) {
            conquerable = Boolean.parseBoolean(charData);
        } else if (lastElement.equalsIgnoreCase("TERRAIN")) {
            terrainName = charData;
        } else if (lastElement.equalsIgnoreCase("ADVTERRAIN")) {
            advTerrainName = charData;
        } else if (lastElement.endsWith("XMAP")) {
            xmap = Integer.parseInt(charData);
        } else if (lastElement.endsWith("YMAP")) {
            ymap = Integer.parseInt(charData);
        } else if (lastElement.endsWith("XBOARD")) {
            xboard = Integer.parseInt(charData);
        } else if (lastElement.endsWith("YBOARD")) {
            yboard = Integer.parseInt(charData);
        } else if (lastElement.endsWith("LOWTEMP")) {
            lowtemp = Integer.parseInt(charData);
        } else if (lastElement.endsWith("HITEMP")) {
            hitemp = Integer.parseInt(charData);
        } else if (lastElement.endsWith("GRAVITY")) {
            gravity = Double.parseDouble(charData);
        } else if (lastElement.endsWith("VACUUM")) {
            vacuum = Boolean.parseBoolean(charData);
        } else if (lastElement.endsWith("MAP")) {
            map = Boolean.parseBoolean(charData);
        } else if (lastElement.endsWith("NIGHTCHANCE")) {
            nightchance = Integer.parseInt(charData);
        } else if (lastElement.endsWith("NIGHTMOD")) {
            nightmod = Integer.parseInt(charData);
        } else if (lastElement.endsWith("MAPNAME")) {
            mapname = charData;
        } else if (lastElement.endsWith("TERRAINNAME")) {
            aterrainName = charData;
        } else if (lastElement.endsWith("ORIGINALOWNER")) {
            OriginalOwner = charData;
        } else if (lastElement.endsWith("OPKEY")) {
            OpFlag = charData;
        } else if (lastElement.endsWith("OPNAME")) {
            OpName = charData;
        } else if (lastElement.endsWith("HOMEWORLD")) {
            isHomeWorld = Boolean.parseBoolean(charData);
        } else if (lastElement.endsWith("BUILDTABLEFOLDER")) {
            buildTableFolder = charData;
        } else if (lastElement.endsWith("ACCESSLEVEL")) {
            accessLevel = Integer.parseInt(charData);
        } else if (lastElement.endsWith("MINVISIBILITY")) {
            minVisibility = Integer.parseInt(charData);
        } else if (lastElement.endsWith("MAXVISIBILITY")) {
            maxVisibility = Integer.parseInt(charData);
        } else if (lastElement.endsWith("BLIZZARDCHANCE")) {
            blizzardChance = Integer.parseInt(charData);
        } else if (lastElement.endsWith("BLOWINGSANDCHANCE")) {
            blowingSandChance = Integer.parseInt(charData);
        } else if (lastElement.endsWith("HEAVYSNOWFALLCHANCE")) {
            heavySnowfallChance = Integer.parseInt(charData);
        } else if (lastElement.endsWith("LIGHTRAINFALLCHANCE")) {
            lightRainfallChance = Integer.parseInt(charData);
        } else if (lastElement.endsWith("HEAVYRAINFALLCHANCE")) {
            heavyRainfallChance = Integer.parseInt(charData);
        } else if (lastElement.endsWith("MODERATEWINDSCHANCE")) {
            moderateWindsChance = Integer.parseInt(charData);
        } else if (lastElement.endsWith("HIGHWINDSCHANCE")) {
            highWindsChance = Integer.parseInt(charData);
        }

    }

}
