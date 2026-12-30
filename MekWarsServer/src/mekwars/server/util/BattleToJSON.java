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

import com.fasterxml.jackson.databind.ObjectMapper;
import com.fasterxml.jackson.databind.node.ArrayNode;
import com.fasterxml.jackson.databind.node.ObjectNode;
import megamek.logging.MMLogger;
import mekwars.server.campaign.CampaignMain;

//@salient - so for now this will be basic, it wont handle salvage or draw games.
/**
 * Writes the result of a battle to a JSON file in {@code data/django/battles}, for use by other programs. This only
 * works for battles of two players that did not end in a draw.
 */
public class BattleToJSON {
    private static final MMLogger LOGGER = MMLogger.create(BattleToJSON.class);
    private static final ObjectMapper MAPPER = new ObjectMapper();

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

        ObjectNode json = MAPPER.createObjectNode();
        json.put("datetime", opDate.toString());
        json.put("winner", winner.getName());
        json.put("loser", loser.getName());
        json.put("faction_won", winner.getMyHouse().getName());
        json.put("faction_lost", loser.getMyHouse().getName());
        json.put("location", theOp.getTargetWorld().getName());
        ArrayNode units = json.putArray("units");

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

            ObjectNode unit = units.addObject();
            unit.put("unit_id", currUnit.getId());
            unit.put("owner", owner.getName());
            unit.put("chassis", currUnit.getEntity().getChassis().trim());
            unit.put("model", currUnit.getEntity().getModel().trim());
            unit.put("type", currUnit.getType());
            unit.put("battle_value", currUnit.getBaseBV());
            unit.put("value", (int) currUnit.getEntity().getCost(true));
            unit.put("status", "alive");
            unit.put("destroyed_by", "");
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

            ObjectNode unit = units.addObject();
            unit.put("unit_id", currUnit.getId());
            unit.put("owner", owner.getName());
            unit.put("chassis", currUnit.getEntity().getChassis().trim());
            unit.put("model", currUnit.getEntity().getModel().trim());
            unit.put("type", currUnit.getType());
            unit.put("battle_value", currUnit.getBaseBV());
            unit.put("value", (int) currUnit.getEntity().getCost(true));
            unit.put("status", "dead");
            if (owner.getName().equalsIgnoreCase(winner.getName())) {
                unit.put("destroyed_by", loser.getName());
            } else {
                unit.put("destroyed_by", winner.getName());
            }
        }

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
                  json.toString().getBytes(java.nio.charset.StandardCharsets.UTF_8),
                  java.nio.file.StandardOpenOption.CREATE,
                  java.nio.file.StandardOpenOption.TRUNCATE_EXISTING);

            LOGGER.debug("SPlayer to json filewrite completed successfully");
        } catch (java.io.IOException e) {
            LOGGER.debug(e, "");
            LOGGER.error(e, "");
        }
    }
}
