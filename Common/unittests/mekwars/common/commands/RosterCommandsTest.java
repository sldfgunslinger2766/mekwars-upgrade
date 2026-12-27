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

package mekwars.common.commands;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.ArrayList;
import java.util.List;
import java.util.TreeMap;

import mekwars.common.MMGame;
import mekwars.common.campaign.CPlayer;
import mekwars.common.campaign.CUser;
import mekwars.common.campaign.clientutils.IClientConfig;
import mekwars.common.campaign.clientutils.protocol.IClient;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/** Tests the messages about the users who are online and the open games. */
class RosterCommandsTest {
    private final IClient client = mock(IClient.class);
    private final List<CUser> users = new ArrayList<>();
    private final TreeMap<String, MMGame> servers = new TreeMap<>();

    @BeforeEach
    void createClient() {
        CPlayer player = mock(CPlayer.class);
        when(player.getName()).thenReturn("Me");
        when(client.getPlayer()).thenReturn(player);
        when(client.getConfig()).thenReturn(mock(IClientConfig.class));
        when(client.getUsers()).thenReturn(users);
        when(client.getServers()).thenReturn(servers);
        when(client.getUser(anyString())).thenAnswer(call -> users.stream()
              .filter(user -> user.getName().equalsIgnoreCase(call.getArgument(0)))
              .findFirst()
              .orElse(new CUser()));
    }

    @Test
    void theListOfUsersReplacesTheOldOne() {
        users.add(new CUser("Old~black~de~0~false"));

        new UsersCommand(client).execute("US|Ann~red~de~2~false|Bob~blue~us~0~false");

        assertEquals(List.of("Ann", "Bob"), users.stream().map(CUser::getName).toList());
        verify(client).refreshGUI(IClient.REFRESH_USERLIST);
    }

    @Test
    void aUserWhoSignsOnAgainIsListedOnce() {
        new NewUserCommand(client).execute("NU|Ann~red~de~2~false");
        new NewUserCommand(client).execute("NU|ann~red~de~3~false");

        assertEquals(1, users.size());
        assertEquals(3, users.getFirst().getUserLevel());
    }

    @Test
    void aUserWhoLeavesIsRemoved() {
        new UsersCommand(client).execute("US|Ann~red~de~2~false|Bob~blue~us~0~false");

        new UserGoneCommand(client).execute("UG|Ann~red~de~2~false");

        assertEquals("Bob", users.getFirst().getName());
        assertEquals(1, users.size());
        verify(client, never()).addToChat(anyString());
    }

    @Test
    void colorAndStatusOfAUserChange() {
        new UsersCommand(client).execute("US|Ann~red~de~2~false");

        new UserColorCommand(client).execute("UC|Ann|#123456");
        new UserColorCommand(client).execute("UC|Nobody|#000000");
        new PI(client).execute("PI|CS|Ann|3");
        new PI(client).execute("PI|EX|Ann|250");

        assertEquals("#123456", users.getFirst().getHtmlColor());
        assertEquals(IClient.STATUS_ACTIVE, users.getFirst().getStatus());
        assertEquals(250, users.getFirst().getExp());
    }

    @Test
    void gamesAreOpenedChangedAndClosed() {
        ServerListCommand command = new ServerListCommand(client);

        command.execute("SL|NG|Host~127.0.0.1~2346~8~0.51~My game~Ann");
        command.execute("SL|JG|Host|Bob");
        command.execute("SL|LG|Host|Ann");
        command.execute("SL|SHS|Unknown|Running");
        MMGame game = servers.get("Host");
        assertNotNull(game);
        assertEquals(List.of("Bob"), new ArrayList<>(game.getCurrentPlayers()));

        command.execute("SL|CG|Host");
        assertEquals(0, servers.size());
    }

}
