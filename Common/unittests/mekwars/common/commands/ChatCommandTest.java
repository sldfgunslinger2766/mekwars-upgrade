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

import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.contains;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import mekwars.common.campaign.CUser;
import mekwars.common.campaign.clientutils.IClientConfig;
import mekwars.common.campaign.clientutils.protocol.IClient;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/** Tests how chat messages of the server are shown. */
class ChatCommandTest {
    private final IClient client = mock(IClient.class);
    private final IClientConfig config = mock(IClientConfig.class);
    private final CH command = new CH(client);

    @BeforeEach
    void createClient() {
        when(client.getConfig()).thenReturn(config);
        when(client.getUsername()).thenReturn("Me");
        when(client.getUser(anyString())).thenReturn(new CUser());
        when(client.doEscape(anyString())).thenAnswer(call -> call.getArgument(0));
        when(client.getConfigParam(anyString())).thenReturn("");
        when(config.getParam(anyString())).thenReturn("");
    }

    @Test
    void systemMessagesAreShownAsTheyAre() {
        command.execute("CH|Welcome");

        verify(client).addToChat("Welcome");
    }

    @Test
    void warningsAreColored() {
        when(client.getConfigParam("SYS_MESSAGE_COLOR")).thenReturn("red");

        command.execute("CH|AM:Not allowed");

        verify(client).addToChat("<font color=\"red\"><b>Not allowed</b></font>");
    }

    @Test
    void aMessageMayContainTheDelimiter() {
        command.execute("CH|Ann|a|b");

        verify(client).addToChat(contains("a|b</font>"));
    }

    @Test
    void ignoredPlayersAreNotShown() {
        when(client.isIgnored("Ann", IClient.IGNORE_PUBLIC)).thenReturn(true);

        command.execute("CH|Ann|hello");

        verify(client, never()).addToChat(anyString());
    }
}
