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

import megamek.logging.MMLogger;


public class XMLFactionDataParser implements XMLDataResponder {
    private static final MMLogger LOGGER = MMLogger.create(XMLFactionDataParser.class);

    String lastElement = "";
    String lastInfFaction = "";
    String Name = null;
    String Color = "#00FF00";
    String Abbreviation = null;
    String Logo = null;
    String houseColor = "#000000";

    int Money = 0;
    int BaseGunner = 4;
    int BasePilot = 5;
    int idcounter = 0;

    boolean isMercenary = false;
    boolean canConquer = true;
    boolean inHouseAttacks = false;
    boolean canDefectFrom = true;
    boolean canDefectTo = true;
    boolean isNewbie = false;

    java.util.Vector<mekwars.server.campaign.SHouse> Factions = new java.util.Vector<mekwars.server.campaign.SHouse>(1, 1);

    private String Filename;


    public XMLFactionDataParser(String Filename) {

        this.Filename = Filename;
        try {
            XMLDataReader.read(new File(Filename), this);
        } catch (Exception ex) {
            LOGGER.error(ex, "");
        }
    }


	/*  public void characters(char characters[],int start, int length)
	 {
	 String charData = (new String(characters,start,length)).trim();
	 if (!charData.equalsIgnoreCase(""))
	 MWLogger.mainLog(lastElement + " --> " + charData);
	 else
	 lastElement = "";
	 if (lastElement.equalsIgnoreCase("NAME"))
	 name = charData;
	 else if (lastElement.equalsIgnoreCase("MONEY"))
	 Money = Integer.parseInt(charData);
	 else if (lastElement.equalsIgnoreCase("COLOR"))
	 Color = charData;
	 else if (lastElement.equalsIgnoreCase("ABBREVIATION"))
	 Abbreviation = charData;
	 else if (lastElement.equalsIgnoreCase("LOGO"))
	 Logo = charData;
	 else if (lastElement.equalsIgnoreCase("ISMERCENARY"))
	 isMercenary = Boolean.parseBoolean(charData).booleanValue();
	 }*/

    public void endElement(String uri, String localName, String rawName) {
        if (rawName.equalsIgnoreCase("FACTION")) {
			/*
			 MWLogger.mainLog("FACTION READ");
			 SHouse h;
			 if (this.isMercenary)
			 h = new MercHouse(name,Color,BaseGunner,BasePilot,Abbreviation,myCampaign.getR(),myCampaign);
			 else
			 h = new SHouse(name,Color,BaseGunner,BasePilot,Abbreviation,myCampaign.getR(),myCampaign);
			 if (Logo != null)
			 h.setLogo(Logo);
			 h.setInHouseAttacks(inHouseAttacks);
			 h.setConquerable(canConquer);
			 //RESET VARIABLES
			  this.name = null;
			  this.Money = 0;
			  this.Color = "#00FF00";
			  this.Abbreviation = null;
			  this.isMercenary = false;
			  this.Logo = null;
			  this.BaseGunner=4;
			  this.BasePilot=5;
			  this.inHouseAttacks = false;
			  this.canConquer = true;
			  Factions.add(h);*/
        }
    }

    public java.util.Vector<mekwars.server.campaign.SHouse> getFactions() {
        return Factions;
    }



    @Override
    public void recordElementStart(String name) {
        LOGGER.info("Element: " + name);
        lastElement = name;
		/*        if (attr!=null) {
		 Enumeration e = attr.keys();
		 System.out.print(prefix);
		 String conj = "";
		 while (e.hasMoreElements()) {
		 Object k = e.nextElement();
		 System.out.print(conj+k+" = "+attr.get(k));
		 conj = ", ";
		 }
		 MWLogger.mainLog("");
		 }
		 prefix = prefix+"  ";*/
    }

    @Override
    public void recordElementEnd(String name) {
        if (name.equalsIgnoreCase("FACTION")) {
            LOGGER.info("FACTION READ");
            mekwars.server.campaign.SHouse h;
            // search for an unused ID
            idcounter++;
            if (this.isMercenary) {
                h = new mekwars.server.campaign.mercenaries.MercHouse(idcounter,
                      Name,
                      Color,
                      BaseGunner,
                      BasePilot,
                      Abbreviation);
            } else if (this.isNewbie) {
                h = new mekwars.server.campaign.NewbieHouse(idcounter, Name, Color, BaseGunner, BasePilot, Abbreviation);
            } else {h = new mekwars.server.campaign.SHouse(idcounter, Name, Color, BaseGunner, BasePilot, Abbreviation);}

            if (Logo != null) {h.setLogo(Logo);}
            h.setInHouseAttacks(inHouseAttacks);
            h.setConquerable(this.canConquer);
            h.setHousePlayerColors(houseColor);
            //RESET VARIABLES
            this.Name = null;
            this.Money = 0;
            this.Color = "#00FF00";
            this.isMercenary = false;
            this.isNewbie = false;
            this.Abbreviation = null;
            this.Logo = null;
            this.BaseGunner = 4;
            this.BasePilot = 5;
            this.canConquer = true;
            this.inHouseAttacks = false;
            this.canDefectFrom = true;
            this.canDefectTo = true;
            this.houseColor = "#000000";

            Factions.add(h);
        }
    }

    @Override
    public void recordCharData(String charData) {
        if (!charData.equalsIgnoreCase("")) {LOGGER.info(lastElement + " --> " + charData);} else {
            lastElement = "";
        }
        if (lastElement.equalsIgnoreCase("NAME")) {Name = charData;} else if (lastElement.equalsIgnoreCase("MONEY")) {
            Money = Integer.parseInt(charData);
        } else if (lastElement.equalsIgnoreCase("COLOR")) {Color = charData;} else if (lastElement.equalsIgnoreCase(
              "ABBREVIATION")) {
            Abbreviation = charData;
        } else if (lastElement.equalsIgnoreCase("LOGO")) {Logo = charData;} else if (lastElement.equalsIgnoreCase(
              "BASEGUNNER")) {
            BaseGunner = Integer.parseInt(charData);
        } else if (lastElement.equalsIgnoreCase("BASEPILOT")) {
            BasePilot = Integer.parseInt(charData);
        } else if (lastElement.equalsIgnoreCase("ISMERCENARY")) {
            isMercenary = Boolean.parseBoolean(charData);
        } else if (lastElement.equalsIgnoreCase("CONQUERABLE")) {
            canConquer = Boolean.parseBoolean(charData);
        } else if (lastElement.equalsIgnoreCase("INHOUSEATTACKS")) {
            inHouseAttacks = Boolean.parseBoolean(charData);
        } else if (lastElement.equalsIgnoreCase("HOUSEPLAYERCOLOR")) {
            houseColor = charData;
        } else if (lastElement.equalsIgnoreCase("DEFECTTO")) {
            canDefectTo = Boolean.parseBoolean(charData);
        } else if (lastElement.equalsIgnoreCase("DEFECTFROM")) {
            canDefectFrom = Boolean.parseBoolean(charData);
        } else if (lastElement.equalsIgnoreCase("ISNEWBIE")) {isNewbie = Boolean.parseBoolean(charData);}
    }




}
