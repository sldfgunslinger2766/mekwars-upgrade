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
import com.fasterxml.jackson.databind.node.ObjectNode;
import megamek.logging.MMLogger;

//@salient - util class saves SPlayer as simple json file
//			 for use with discord bot
/**
 * Writes the data of a player to a JSON file in {@code data/discord/players}, for a Discord bot.
 */
public class SPlayerToJSON {
    private static final MMLogger LOGGER = MMLogger.create(SPlayerToJSON.class);
    private static final ObjectMapper MAPPER = new ObjectMapper();

    public static void writeToFile(mekwars.server.campaign.SPlayer player) {
        ObjectNode json = MAPPER.createObjectNode();
        json.put("myLogo", String.valueOf(player.getMyLogo()));
        json.put("name", String.valueOf(player.getName()));
        json.put("discordID", String.valueOf(player.getDiscordID()));
        json.put("house", String.valueOf(player.getMyHouse().getName()));
        json.put("fluffText", String.valueOf(player.getFluffText()));
        json.put("subFaction", String.valueOf(player.getSubFaction().getName()));
        json.put("rating", player.getRating());
        json.put("experience", player.getExperience());
        json.put("money", player.getMoney());
        json.put("influence", player.getInfluence());
        json.put("rewardPoints", player.getReward());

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
