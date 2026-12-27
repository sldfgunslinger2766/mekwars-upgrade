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

package mekwars.server;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.io.IOException;
import java.net.InetAddress;
import java.nio.file.Files;
import java.nio.file.Path;

import mekwars.server.campaign.SHouse;
import mekwars.server.campaign.SPlayer;
import mekwars.server.campaign.util.WhoToHTML;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/** Tests small texts of the server: the list of players for clients and for the web page. */
class ServerTextsTest {
    @Test
    void clientsGetTheDataOfAPlayer() {
        MWClientInfo player = new MWClientInfo("Hanse", InetAddress.getLoopbackAddress(), 0, 30, true);
        player.setColor("ff00aa");
        player.setCountry("de");
        assertEquals("Hanse~#ff00aa~de~30~true", player.toString());

        player.setColor("red");
        assertEquals("red", player.getColor());
    }

    @Test
    void webPageShowsPlayersInOrder(@TempDir Path folder) throws IOException {
        Path file = folder.resolve("who.html");
        WhoToHTML page = new WhoToHTML(file.toString());
        page.addPlayer(player("Theodore", SPlayer.STATUS_FIGHTING));
        page.addPlayer(player("Hanse", SPlayer.STATUS_ACTIVE));
        page.outputHTML();

        String text = Files.readString(file);
        int hanse = text.indexOf("<span class='DCplayer'>Hanse</span>");
        int theodore = text.indexOf("<span class='DCplayer'>Theodore</span>");
        assertTrue((hanse > 0) && (hanse < theodore), text);
        // active players look like those in reserve, so that nobody learns it
        assertTrue(text.indexOf("reserve_colored.gif") < hanse);
        assertTrue(text.indexOf("fighting_colored.gif") > hanse);
    }

    private static SPlayer player(String name, int status) {
        SPlayer player = mock(SPlayer.class);
        SHouse house = mock(SHouse.class);
        when(house.getAbbreviation()).thenReturn("DC");
        when(player.getName()).thenReturn(name);
        when(player.getDutyStatus()).thenReturn(status);
        when(player.getMyHouse()).thenReturn(house);
        return player;
    }
}
