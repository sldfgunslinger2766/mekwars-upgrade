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
package mekwars.server.util.discord;

import java.io.IOException;
import java.net.URI;
import java.net.URLEncoder;
import java.net.http.HttpClient;
import java.net.http.HttpRequest;
import java.net.http.HttpResponse;
import java.nio.charset.StandardCharsets;
import java.time.Duration;

import megamek.logging.MMLogger;
import mekwars.server.campaign.CampaignMain;

/**
 * Provides integration with a Discord webhook.  Status messages and Operation outcome can be sent to the webhook.
 *
 * @author Spork
 *
 */
public class DiscordMessageHandler {
    private static final MMLogger LOGGER = MMLogger.create(DiscordMessageHandler.class);
    private static final Duration TIMEOUT = Duration.ofSeconds(10);
    private String webhookAddress = "";

    public DiscordMessageHandler() {
        if (!CampaignMain.campaignMain.getBooleanConfig("DiscordEnable")) {
            return;
        }
        webhookAddress = CampaignMain.campaignMain.getConfig("DiscordWebHookAddress");
    }

    /**
     * Post a message to the webhook
     *
     * @param message the message to send
     */
    public void post(String message) {
        if ((webhookAddress == null) || webhookAddress.isBlank()) {
            return;
        }

        try (HttpClient httpClient = HttpClient.newBuilder().connectTimeout(TIMEOUT).build()) {
            String form = "content=" + URLEncoder.encode(message, StandardCharsets.UTF_8);
            HttpRequest request = HttpRequest.newBuilder(URI.create(webhookAddress))
                                        .timeout(TIMEOUT)
                                        .header("Content-Type", "application/x-www-form-urlencoded")
                                        .POST(HttpRequest.BodyPublishers.ofString(form))
                                        .build();
            httpClient.send(request, HttpResponse.BodyHandlers.discarding());
        } catch (IOException | IllegalArgumentException e) {
            LOGGER.error(e, "Unable to send the message to Discord. Check DiscordWebHookAddress.");
        } catch (InterruptedException e) {
            Thread.currentThread().interrupt();
        }
    }
}
