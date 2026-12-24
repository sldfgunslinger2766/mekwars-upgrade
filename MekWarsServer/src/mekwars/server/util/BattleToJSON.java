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

package mekwars.server.util;

import megamek.logging.MMLogger;
import mekwars.server.campaign.CampaignMain;

//@salient - so for now this will be basic, it wont handle salvage or draw games.
public class BattleToJSON {
    private static final MMLogger LOGGER = MMLogger.create(BattleToJSON.class);
    private static String jsonString = "";

    private static boolean skipComma = false;

    public static void writeToFile(
          mekwars.server.campaign.operations.ShortOperation theOp,
          java.util.TreeMap<Integer, mekwars.server.campaign.operations.OperationEntity> livingUnitsMap,
          java.util.TreeMap<Integer, mekwars.server.campaign.operations.OperationEntity> deadUnitsMap,
          boolean gameEndedInDraw) {
        //I could just randomly pick a winner...
        if (gameEndedInDraw) {
            LOGGER.error("BattleToJSON - Draw games are not saved to JSON");
            return;
        }

        //    	String datetime = "8-22-12"; //need to look this up, theOp has a function that returns a long of time of match
        java.util.Date opDate = new java.util.Date(); //I tried using theOP get time value, didnt seem to work. so
        //i think this will return the current time
        //currently only supports 1v1 , so take first entry of each tree
        mekwars.server.campaign.SPlayer winner = theOp.getWinners().firstEntry().getValue();
        mekwars.server.campaign.SPlayer loser = theOp.getLosers().firstEntry().getValue();

        startJson();
        stringJson("datetime", opDate.toString());
        stringJson("winner", winner.getName());
        stringJson("loser", loser.getName());
        stringJson("faction_won", winner.getMyHouse().getName());
        stringJson("faction_lost", loser.getMyHouse().getName());
        stringJson("location", theOp.getTargetWorld().getName());
        startArray("units");

        for (mekwars.server.campaign.operations.OperationEntity currOpEnt : livingUnitsMap.values()) {
            // load the player and unit
            String ownerName = currOpEnt.getOwnerName().toLowerCase();
            mekwars.server.campaign.SPlayer owner = CampaignMain.campaignMain.getPlayer(ownerName);
            /*
             * There is a note in short resolver that some sort of bug would cause null owners.
             * Not sure if it was ever resolved. Leaving the check here just in case.
             */
            if (owner == null) {
                LOGGER.error("Null _owner_ while processing post-game salvage for "
                                      +
                                      " Attack #" +
                                      theOp.getShortID() +
                                      ". Needed to find Player: " +
                                      ownerName +
                                      " Unit #"
                                      +
                                      currOpEnt.getID() +
                                      "/Type: " +
                                      currOpEnt.getType());
                continue;
            }

            mekwars.server.campaign.SUnit currUnit = owner.getUnit(currOpEnt.getID());

            startArrayObject();
            intJson("unit_id", currUnit.getId());
            stringJson("owner", owner.getName());
            stringJson("chassis", currUnit.getEntity().getChassis().trim());
            String modelName = currUnit.getEntity().getModel().trim();
            modelName = modelName.replaceAll("\"", "\\\\\"");
            stringJson("model", modelName);
            intJson("type", currUnit.getType());
            intJson("battle_value", currUnit.getBaseBV());
            intJson("value", (int) currUnit.getEntity().getCost(true));
            stringJson("status", "alive");
            stringJson("destroyed_by", "");
            closeObject();
        }

        for (mekwars.server.campaign.operations.OperationEntity currOpEnt : deadUnitsMap.values()) {
            // load the player and unit
            String ownerName = currOpEnt.getOwnerName().toLowerCase();
            mekwars.server.campaign.SPlayer owner = CampaignMain.campaignMain.getPlayer(ownerName);
            /*
             * There is a note in short resolver that some sort of bug would cause null owners.
             * Not sure if it was ever resolved. Leaving the check here just in case.
             */
            if (owner == null) {
                LOGGER.error("Null _owner_ while processing BattleToJson "
                                      +
                                      " Attack #" +
                                      theOp.getShortID() +
                                      ". Needed to find Player: " +
                                      ownerName +
                                      " Unit #"
                                      +
                                      currOpEnt.getID() +
                                      "/Type: " +
                                      currOpEnt.getType());
                continue;
            }

            mekwars.server.campaign.SUnit currUnit = owner.getUnit(currOpEnt.getID());

            startArrayObject();
            intJson("unit_id", currUnit.getId());
            stringJson("owner", owner.getName());
            stringJson("chassis", currUnit.getEntity().getChassis().trim());
            String modelName = currUnit.getEntity().getModel().trim();
            modelName = modelName.replaceAll("\"", "\\\\\"");
            stringJson("model", modelName);
            intJson("type", currUnit.getType());
            intJson("battle_value", currUnit.getBaseBV());
            intJson("value", (int) currUnit.getEntity().getCost(true));
            stringJson("status", "dead");
            if (owner.getName().equalsIgnoreCase(winner.getName())) {
                stringJson("destroyed_by", loser.getName());
            } else {stringJson("destroyed_by", winner.getName());}
            closeObject();
        }

        closeArray();
        endJson();

        java.io.File pathCheck = new java.io.File("data/django/battles");

        //if the path doesn't exist, create it
        if (pathCheck.exists() == false) {
            if (pathCheck.mkdirs() == false) {
                LOGGER.error("error in BattleToJSON, failed to create directories");
                return;
            }
        }

        try {
            //Assuming that getshortID returns a unique ID
            String fileName = opDate.toString().replaceAll(":", "_").replaceAll("\\s", "_");
            java.nio.file.Files.write(java.nio.file.Paths.get("./data/django/battles/" + fileName + ".json"),
                  jsonString.getBytes(),
                  java.nio.file.StandardOpenOption.CREATE,
                  java.nio.file.StandardOpenOption.TRUNCATE_EXISTING);

            LOGGER.debug("SPlayer to json filewrite completed successfully");
        } catch (java.io.IOException e) {
            LOGGER.debug(e, "");
            LOGGER.error(e, "");
        }

        jsonString = ""; //clear for next use
    }

    private static void startJson() {
        skipComma = true;
        jsonString += "{";
    }

    private static void stringJson(String key, String item) {
        String comma = "";

        if (skipComma == false) {comma = ",";} else {skipComma = false;}

        jsonString += comma + "\"" + key + "\":" + "\"" + item + "\"";
    }

    private static void startArray(String key) {
        String comma = "";

        if (skipComma == false) {comma = ",";} else {skipComma = false;}

        jsonString += comma + "\"" + key + "\":" + "[";

        skipComma = true;
    }

    private static void startArrayObject() {
        String comma = "";

        if (skipComma == false) {comma = ",";} else {skipComma = false;}

        jsonString += comma + "{";

        skipComma = true;
    }

    private static void intJson(String key, int item) {
        String comma = "";

        if (skipComma == false) {comma = ",";} else {skipComma = false;}

        jsonString += comma + "\"" + key + "\":" + item;
    }

    private static void closeObject() {
        jsonString += "}";
    }

    private static void closeArray() {
        jsonString += "]";
    }

    private static void endJson() {
        jsonString += "}";
        skipComma = true;
    }

    private static void startObject(String key) {
        String comma = "";

        if (skipComma == false) {comma = ",";} else {skipComma = false;}

        jsonString += comma + "\"" + key + "\":" + "{";

        skipComma = true;
    }

    private static void doubleJson(String key, double item) {
        String comma = "";

        if (skipComma == false) {comma = ",";} else {skipComma = false;}

        jsonString += comma + "\"" + key + "\":" + item;
    }

}
