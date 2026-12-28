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

package mekwars.client.gui.commands;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.contains;
import static org.mockito.ArgumentMatchers.matches;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import mekwars.client.MWClient;
import mekwars.common.campaign.clientutils.protocol.CConnector;
import mekwars.common.gui.GUIClientConfig;
import org.junit.jupiter.api.Test;

/** Tests how commands typed in the chat line are recognized and sent. */
class GuiCommandTest {
    private final MWClient client = mock(MWClient.class);
    private final CConnector connector = mock(CConnector.class);

    private PingGCmd ping() {
        when(client.getConnector()).thenReturn(connector);
        return new PingGCmd(client);
    }

    @Test
    void pingSendsTheTargetWithTheTime() {
        assertTrue(ping().execute("ping Alice"));

        verify(connector).send(matches("/ping\tAlice\t\\d+"));
    }

    @Test
    void otherCommandsAreRefused() {
        assertFalse(ping().execute("pong Alice"));

        verify(connector, never()).send(anyString());
    }

    @Test
    void nameAndPrefixAreRemovedFromTheInput() {
        PingGCmd command = ping();

        assertTrue(command.check("/ping"));
        assertFalse(command.check("pin"));
        assertEquals("Alice", command.decompose("/ping  Alice"));
        assertEquals("Alice", command.decompose("ping Alice"));
    }

    @Test
    void mailWithoutACommaShowsHowToWriteIt() {
        when(client.getConnector()).thenReturn(connector);
        when(client.getConfig()).thenReturn(mock(GUIClientConfig.class));

        assertFalse(new MailGCmd(client).execute("mail Alice"));

        verify(client).addToChat(contains("/mail name, message"));
        verify(connector, never()).send(anyString());
    }
}
