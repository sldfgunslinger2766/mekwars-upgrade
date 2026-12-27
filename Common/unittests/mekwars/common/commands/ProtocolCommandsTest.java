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

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import mekwars.common.campaign.clientutils.protocol.CConnector;
import mekwars.common.campaign.clientutils.protocol.IClient;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/** Tests the tab-separated messages of the connection: ping and pong. */
class ProtocolCommandsTest {
    private final IClient client = mock(IClient.class);
    private final CConnector connector = mock(CConnector.class);

    @BeforeEach
    void createClient() {
        when(client.getConnector()).thenReturn(connector);
    }

    @Test
    void aPingIsAnsweredWithTheSameStamp() {
        PingPlayerCommand ping = new PingPlayerCommand(client);

        assertTrue(ping.execute("/ping\tAnn\t123"));

        verify(connector).send("/pong\tAnn\t123");
        verify(client).systemMessage("Ping request from Ann");
    }

    @Test
    void aPingOfTheServerIsSilent() {
        assertTrue(new PingPlayerCommand(client).execute("/ping\tserver\t123"));

        verify(connector).send("/pong\tserver\t123");
        verify(client, never()).systemMessage(anyString());
    }

    @Test
    void otherAndIncompleteMessagesAreRefused() {
        PingPlayerCommand ping = new PingPlayerCommand(client);

        assertFalse(ping.execute("/pong\tAnn\t123"));
        assertFalse(ping.execute("/ping"));
        assertFalse(new PongPCmd(client).execute("/ping\tAnn\t1"));
        verify(connector, never()).send(anyString());
    }
}
