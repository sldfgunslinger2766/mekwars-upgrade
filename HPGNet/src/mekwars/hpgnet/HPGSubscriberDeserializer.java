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
 * MekWars - Copyright (C) 2018
 *
 * Original author - Bob Eldred (spork@mekwars.org)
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

package mekwars.hpgnet;

import java.lang.reflect.Type;
import java.text.ParseException;
import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;
import java.util.Locale;

import com.google.gson.JsonArray;
import com.google.gson.JsonDeserializationContext;
import com.google.gson.JsonDeserializer;
import com.google.gson.JsonElement;
import com.google.gson.JsonObject;
import com.google.gson.JsonParseException;
import megamek.logging.MMLogger;

/**
 *
 * A class to deserialize HPGSubscriber objects.  We need a custom deserializer because JSON doesn't know how to deal
 * with the EvictingQueues used in the object
 *
 * @author Spork
 * @version 1.0
 *
 *
 */

public class HPGSubscriberDeserializer implements JsonDeserializer<HPGSubscriber> {
    /** The format of the dates in the saved files. */
    static final String DATE_FORMAT = "yyyy-MM-dd'T'HH:mm:ssZ";

    private static final MMLogger LOGGER = MMLogger.create(HPGSubscriberDeserializer.class);

    @Override
    public HPGSubscriber deserialize(JsonElement json, Type typeOfT, JsonDeserializationContext context)
          throws JsonParseException {
        final JsonObject obj = json.getAsJsonObject();
        final String name = (obj.get("name") == null || obj.get("name").isJsonNull()) ?
                                  "" :
                                  obj.get("name").getAsString();
        final String url = (obj.get("url") == null || obj.get("url").isJsonNull()) ? "" : obj.get("url").getAsString();
        final String desc = (obj.get("description") == null || obj.get("description").isJsonNull()) ?
                                  "" :
                                  obj.get("description").getAsString();
        final int maxPlayers = obj.get("maxPlayers") == null ? 0 : obj.get("maxPlayers").getAsInt();
        final int maxGames = obj.get("maxGames") == null ? 0 : obj.get("maxGames").getAsInt();
        final int port = obj.get("port") == null ? 0 : obj.get("port").getAsInt();
        final String ipAddress = (obj.get("ipAddress") == null || obj.get("ipAddress").isJsonNull()) ?
                                       "" :
                                       obj.get("ipAddress").getAsString();
        final String domain = (obj.get("domain") == null || obj.get("domain").isJsonNull()) ?
                                    "" :
                                    obj.get("domain").getAsString();
        final String version = (obj.get("MWVersion") == null || obj.get("MWVersion").isJsonNull()) ?
                                     "" :
                                     obj.get("MWVersion").getAsString();
        final String uuid = (obj.get("uuid") == null || obj.get("uuid").isJsonNull()) ?
                                  "" :
                                  obj.get("uuid").getAsString();
        final String password = (obj.get("password") == null || obj.get("password").isJsonNull()) ?
                                      "" :
                                      obj.get("password").getAsString();
        final boolean isLegacy = obj.get("isLegacy") == null || obj.get("isLegacy").getAsBoolean();
        final String lastUpdated = (obj.get("lastUpdated") == null || obj.get("lastUpdated").isJsonNull()) ?
                                         "" :
                                         obj.get("lastUpdated").getAsString();
        final int totalGames = obj.get("totalGames") == null ? 0 : obj.get("totalGames").getAsInt();

        final JsonArray historicalPlayersArray = obj.get("historicalPlayers").getAsJsonArray();
        final JsonArray historicalGamesArray = obj.get("historicalGames").getAsJsonArray();

        final HPGSubscriber sub = new HPGSubscriber();
        sub.setName(name);
        sub.setUrl(url);
        sub.setDescription(desc);
        sub.setPort(port);
        sub.setIpAddress(ipAddress);
        sub.setDomain(domain);
        sub.setMWVersion(version);
        sub.setMaxPlayers(maxPlayers);
        sub.setMaxGames(maxGames);
        sub.setTotalGames(totalGames);

        sub.setLegacy(isLegacy);
        if (isLegacy) {
            sub.setUuid(null);
            sub.setPassword(null);
        } else {
            sub.setUuid(uuid);
            sub.setPassword(password);
        }

        for (int i = 0; i < historicalPlayersArray.size(); i++) {
            final JsonElement e = historicalPlayersArray.get(i);
            sub.addHistoricalPlayersElement(e.getAsInt());
        }

        for (int i = 0; i < historicalGamesArray.size(); i++) {
            final JsonElement e = historicalGamesArray.get(i);
            sub.addHistoricalGamesElement(e.getAsInt());
        }

        final JsonElement historicalCompletedGames = obj.get("historicalCompletedGames");
        // older files do not have this list
        if ((historicalCompletedGames != null) && historicalCompletedGames.isJsonArray()) {
            for (JsonElement games : historicalCompletedGames.getAsJsonArray()) {
                sub.addHistoricalCompletedGamesElement(games.getAsInt());
            }
        }

        sub.setLastUpdated(readDate(lastUpdated));

        return sub;
    }

    /**
     * Reads the date of a saved server. Older files have it in the default format of the Java version of that time, with
     * or without a second comma, and with different spaces before AM or PM.
     *
     * @param text the saved date
     *
     * @return the date, or now if it cannot be read: a server that is gone is removed later in any case
     */
    private static Date readDate(String text) {
        String withNormalSpaces = text.replace('\u202f', ' ').replace('\u00a0', ' ');
        for (String format : List.of(DATE_FORMAT, "MMM d, yyyy, h:mm:ss a", "MMM d, yyyy h:mm:ss a")) {
            try {
                return new SimpleDateFormat(format, Locale.US).parse(withNormalSpaces);
            } catch (ParseException e) {
                LOGGER.trace("The date {} does not have the format {}", text, format);
            }
        }
        LOGGER.warn("Cannot read the date {} of a saved server. It counts as updated now.", text);
        return new Date();
    }

}
