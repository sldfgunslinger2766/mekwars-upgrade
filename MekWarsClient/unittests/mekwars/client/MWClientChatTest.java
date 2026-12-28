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

package mekwars.client;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.contains;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockConstruction;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.List;
import java.util.TreeMap;
import java.util.Vector;

import mekwars.client.gui.commands.IGUICommand;
import mekwars.common.campaign.CPlayer;
import mekwars.common.campaign.clientutils.protocol.IClient;
import mekwars.common.commands.IProtCommand;
import mekwars.common.gui.GUIClientConfig;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.NullSource;
import org.junit.jupiter.params.provider.ValueSource;
import org.mockito.MockedConstruction;

/** Tests what the client does with chat input, ignore lists and messages of the server. */
class MWClientChatTest {
    private final MWClient client = ClientFixture.client();
    private final GUIClientConfig config = mock(GUIClientConfig.class);

    @BeforeEach
    void setUp() {
        ClientFixture.set(client, "Config", config);
        ClientFixture.set(client, "Users",
              List.of(ClientFixture.user("Alice", 2, false), ClientFixture.user("Moderator", 100, false),
                    ClientFixture.user("Albert", 2, true), ClientFixture.user("Alfred", 100, true),
                    ClientFixture.user("Me", 2, false)));
        ClientFixture.set(client, "IgnorePublic", new Vector<String>());
        ClientFixture.set(client, "IgnoreHouse", new Vector<String>());
        ClientFixture.set(client, "IgnorePrivate", new Vector<String>());
        CPlayer player = mock(CPlayer.class);
        when(player.getName()).thenReturn("Me");
        ClientFixture.set(client, "myPlayer", player);
        ClientFixture.set(client, "GUICommands", new TreeMap<String, IGUICommand>());
        doNothing().when(client).sendChat(anyString());
        doNothing().when(client).addToChat(anyString(), anyInt(), any());
    }

    @Test
    void listsOfNamesLoseBlanksAndEmptyEntries() {
        assertEquals(List.of("Alice", "Bob Smith"), client.splitString(" Alice , ,, Bob Smith ,", ","));
        assertTrue(client.splitString("", ",").isEmpty());
    }

    @Test
    void ignoreListsAreReadFromTheSettings() {
        when(config.getParam("IGNOREPUBLIC")).thenReturn("alice, Moderator");
        client.setIgnorePublic();

        assertTrue(client.isIgnored(" Alice ", IClient.IGNORE_PUBLIC));
        assertFalse(client.isIgnored("Alice", IClient.IGNORE_HOUSE));
        assertFalse(client.isIgnored("Alice", IClient.IGNORE_PRIVATE));
        assertFalse(client.isIgnored("Alice", 99));
    }

    @Test
    void staffCannotBeIgnored() {
        when(config.getParam("IGNOREPRIVATE")).thenReturn("Moderator");
        client.setIgnorePrivate();

        assertFalse(client.isIgnored("Moderator", IClient.IGNORE_PRIVATE));
    }

    @Test
    void keyWordsAreFoundInAnyCase() {
        when(config.getParam("KEYWORDS")).thenReturn("Atlas, ,raid");
        client.setKeyWords();

        assertTrue(client.hasKeyWords("Who wants to RAID today?"));
        assertTrue(client.hasKeyWords("my atlas"));
        assertFalse(client.hasKeyWords("nothing of interest"));
    }

    @Test
    void completionOffersSortedNamesForTheLastWord() {
        assertEquals(List.of("Albert", "Alice"), client.getPartialUser("hello al"));
        assertEquals(List.of("Moderator"), client.getPartialUser("  mo"));
    }

    @Test
    void completionHidesInvisibleUsersOfAHigherLevel() {
        List<String> names = client.getPartialUser("Al");

        assertFalse(names.contains("Alfred"));
        assertTrue(names.contains("Albert"));
    }

    @Test
    void completionNeedsAWord() {
        assertEquals(null, client.getPartialUser("   "));
    }

    @Test
    void unknownSlashCommandsGoToTheCampaign() {
        client.processGUIInput("/attack#Raid#1");

        verify(client).sendChat("/attack#Raid#1");
    }

    @Test
    void commandsOfTheClientAreNotSent() {
        IGUICommand command = mock(IGUICommand.class);
        when(command.check("ping")).thenReturn(true);
        when(command.execute("ping Alice")).thenReturn(true);
        doReturn(command).when(client).getGUICommand("ping");

        client.processGUIInput("/ping Alice");

        verify(command).execute("ping Alice");
        verify(client, never()).sendChat(anyString());
    }

    @Test
    void ownChatIsSentAndShownWithNameAndAddon() {
        ClientFixture.set(client, "myUsername", "Me");
        when(config.getParam("CHATFONTCOLOR")).thenReturn("black");
        doReturn("false").when(client).getServerConfigs("Enable_Bot_Chat");

        client.processGUIInput("hello");

        verify(client).sendChat("hello");
        verify(client).addToChat(contains("Me</b></font><b>:</b> hello"), anyInt(), any());
    }

    @Test
    void protocolMessagesGoToTheirCommand() {
        IProtCommand command = mock(IProtCommand.class);
        when(command.check("ping")).thenReturn(true);
        when(command.execute(anyString())).thenReturn(true);
        doReturn(command).when(client).getProtCommand("ping");

        client.processIncoming("/ping\t12");

        verify(command).execute(eq("ping\t12"));
    }

    @Test
    void messagesWithoutThePrefixAreDropped() {
        client.processIncoming("ping\t12");

        verify(client, never()).getProtCommand(anyString());
    }

    @Test
    void theNameAndPasswordOfTheLoginWinOverTheSettings() {
        ClientFixture.set(client, "myUsername", "Me");
        ClientFixture.set(client, "password", "secret");
        when(config.getParam("NAME")).thenReturn("Configured");

        assertEquals("Me", client.getConfigParam("NAME:"));
        assertEquals("secret", client.getConfigParam("NAMEPASSWORD"));
        assertEquals("", client.getConfigParam("MISSING"));
    }

    @Test
    void unknownUsersGetTheChatColor() {
        when(config.getParam("CHATFONTCOLOR")).thenReturn("#123456");

        assertEquals("#123456", client.getUser("Nobody").getHtmlColor());
        assertEquals("Alice", client.getUser("ALICE").getName());
    }

    @Test
    void aHostRefusesWrongPortsAndNumbersOfPlayers() {
        ClientFixture.set(client, "myDedOwners", "Alice");
        ClientFixture.set(client, "myUsername", "Me");
        ClientFixture.set(client, "myPort", 2346);
        doNothing().when(client).setConfig();

        client.parseDedDataInput("PM|Alice|port 70000");
        client.parseDedDataInput("PM|Alice|players abc");
        client.parseDedDataInput("PM|Alice|players -3");
        verify(config, never()).setParam(anyString(), anyString());

        client.parseDedDataInput("PM|Alice|players 6");
        verify(config).setParam("MAXPLAYERS", "6");
    }

    @ParameterizedTest
    @NullSource
    @ValueSource(strings = { "", " " })
    void eventsWithoutASoundPlayNone(String filename) {
        try (MockedConstruction<AePlayWave> players = mockConstruction(AePlayWave.class)) {
            client.doPlaySound(filename);
            assertEquals(0, players.constructed().size());

            client.doPlaySound("data/sounds/call.wav");
            assertEquals(1, players.constructed().size());
        }
    }
}
