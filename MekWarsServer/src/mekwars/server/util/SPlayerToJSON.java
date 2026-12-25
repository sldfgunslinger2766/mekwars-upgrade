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

//@salient - util class saves SPlayer as simple json file
//			 for use with discord bot
public class SPlayerToJSON {
    private static final MMLogger LOGGER = MMLogger.create(SPlayerToJSON.class);
    private static String jsonString = "";

    private static boolean jsonStart = false;

    public static void writeToFile(mekwars.server.campaign.SPlayer player) {
        startJson();
        stringJson("myLogo", player.getMyLogo());
        stringJson("name", player.getName());
        stringJson("discordID", player.getDiscordID());
        stringJson("house", player.getMyHouse().getName());
        stringJson("fluffText", player.getFluffText());
        stringJson("subFaction", player.getSubFaction().getName());
        doubleJson("rating", player.getRating());
        intJson("experience", player.getExperience());
        intJson("money", player.getMoney());
        intJson("influence", player.getInfluence());
        intJson("rewardPoints", player.getReward());
        endJson();

        java.io.File pathCheck = new java.io.File("data/discord/players");

        //if the path doesn't exist, create it
        if (pathCheck.exists() == false) {
            if (pathCheck.mkdirs() == false) {
                LOGGER.error("error in SPlayerToJSON, failed to create directories");
                return;
            }
        }

        try {
            java.nio.file.Files.write(java.nio.file.Paths.get("./data/discord/players/" + player.getName() + ".json"),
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
        jsonStart = true;
        jsonString += "{";
    }

    private static void stringJson(String key, String item) {
        String comma = "";

        if (jsonStart == false) {comma = ",";} else {jsonStart = false;}

        jsonString += comma + "\"" + key + "\":" + "\"" + item + "\"";
    }

    private static void doubleJson(String key, double item) {
        String comma = "";

        if (jsonStart == false) {comma = ",";} else {jsonStart = false;}

        jsonString += comma + "\"" + key + "\":" + item;
    }

    private static void intJson(String key, int item) {
        String comma = "";

        if (jsonStart == false) {comma = ",";} else {jsonStart = false;}

        jsonString += comma + "\"" + key + "\":" + item;
    }

    private static void endJson() {
        jsonString += "}";
        jsonStart = true;
    }

}
