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

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.io.IOException;
import java.net.InetAddress;
import java.net.InetSocketAddress;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Properties;
import java.util.UUID;
import java.util.concurrent.CopyOnWriteArrayList;

import com.sun.net.httpserver.HttpServer;
import megamek.common.options.OptionsConstants;
import megamek.common.units.BipedMek;
import megamek.common.units.Entity;
import mekwars.server.campaign.SUnit;
import mekwars.server.campaign.TestCampaign;
import mekwars.server.util.discord.DiscordMessageHandler;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/** Tests small services: countries of addresses, quirks of units, the identity for the tracker, and Discord. */
class ServerServicesTest {
    @TempDir
    private Path folder;
    private TestCampaign campaign;

    @BeforeEach
    void createCampaign() {
        campaign = new TestCampaign();
    }

    @AfterEach
    void restoreCampaign() {
        campaign.close();
    }

    @Test
    void countryOfAnAddressIsFound() throws IOException {
        Path addresses = Files.writeString(folder.resolve("ip.txt"),
              "US:4.0.0.0/8\nDE:62.96.0.0/16\nFR:80.10.0.0/16\n");
        Path names = Files.writeString(folder.resolve("names.txt"), "US United States\nDE Germany\nFR France\n");
        IpCountry countries = new IpCountry(addresses.toString(), names.toString());

        assertEquals("United States", countries.seachIpCountry("4.200.1.1"));
        assertEquals("Germany", countries.seachIpCountry("62.96.255.1"));
        assertEquals("France", countries.seachIpCountry("80.10.0.1"));
        assertEquals("Unknown", countries.seachIpCountry("62.97.0.1"));
        assertEquals("Moon", countries.seachIpCountry("nonsense"));
    }

    @Test
    void quirksAreListed() {
        Entity entity = new BipedMek();
        SUnit unit = mock(SUnit.class);
        when(unit.getEntity()).thenReturn(entity);
        QuirkHandler handler = QuirkHandler.getInstance();
        campaign.set("EnableQuirks", true);

        assertFalse(handler.hasQuirks(unit));
        assertEquals("None!None", handler.returnQuirkSave(unit));

        entity.getQuirks().getOption(OptionsConstants.QUIRK_POS_COMMAND_MEK).setValue(true);
        assertTrue(handler.hasQuirks(unit));
        assertEquals(OptionsConstants.QUIRK_POS_COMMAND_MEK, handler.returnQuirkList(unit));
        assertTrue(handler.returnQuirkSave(unit).endsWith("!" + OptionsConstants.QUIRK_POS_COMMAND_MEK));

        campaign.set("EnableQuirks", false);
        assertEquals(" ", handler.returnQuirkSave(unit));
    }

    @Test
    void serverKeepsItsIdentityForTheTracker() {
        Properties settings = new Properties();
        doReturn(settings).when(campaign.main()).getConfig();
        when(campaign.server().getCampaign()).thenReturn(campaign.main());
        campaign.set("TrackerUUID", UUID.randomUUID());
        new TrackerThread(campaign.server());
        verify(campaign.server(), never()).saveConfigs();

        campaign.set("TrackerUUID", "0");
        new TrackerThread(campaign.server());
        verify(campaign.server()).saveConfigs();
        assertDoesNotThrow(() -> UUID.fromString(settings.getProperty("TrackerUUID")));
    }

    @Test
    void messagesReachDiscordOnlyIfItIsEnabled() throws IOException {
        List<String> posts = new CopyOnWriteArrayList<>();
        HttpServer discord = HttpServer.create(new InetSocketAddress(InetAddress.getLoopbackAddress(), 0), 0);
        discord.createContext("/hook", exchange -> {
            posts.add(new String(exchange.getRequestBody().readAllBytes(), StandardCharsets.UTF_8));
            exchange.sendResponseHeaders(204, -1);
            exchange.close();
        });
        discord.start();
        try {
            campaign.set("DiscordWebHookAddress", "http://127.0.0.1:" + discord.getAddress().getPort() + "/hook");
            campaign.set("DiscordEnable", false);
            new DiscordMessageHandler().post("silent");
            campaign.set("DiscordEnable", true);
            new DiscordMessageHandler().post("Hanse & Melissa");

            assertEquals(List.of("content=Hanse+%26+Melissa"), posts);
            campaign.set("DiscordWebHookAddress", "no address");
            assertDoesNotThrow(() -> new DiscordMessageHandler().post("lost"));
        } finally {
            discord.stop(0);
        }
    }
}
