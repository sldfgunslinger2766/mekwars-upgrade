/*
 * Copyright (C) 2027 The MegaMek Team. All Rights Reserved.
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
package mekwars.common.gui;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import mekwars.common.campaign.clientutils.protocol.IClient;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/** Tests the title of the main window. */
class CMainFrameTest {
    private final IClient client = mock(IClient.class);
    private final GUIClientConfig config = mock(GUIClientConfig.class);

    @BeforeEach
    void createClient() {
        when(client.getConfig()).thenReturn(config);
        when(client.getConfigParam("CAMPAIGN_SERVER_NAME")).thenReturn("MekWars Server");
        when(client.getServerConfigs("ServerName")).thenReturn("Succession Wars");
    }

    @Test
    void titleIsTheNameOfTheServer() {
        assertEquals("Succession Wars", CMainFrame.createTitle(client));
    }

    @Test
    void versionIsShownIfChosen() {
        when(config.isParam(CMainFrame.VERSION_SETTING)).thenReturn(true);
        assertEquals("Succession Wars (MekWars client " + IClient.CLIENT_VERSION + ")", CMainFrame.createTitle(client));
    }

    @Test
    void olderServerHasTheNameFromTheClient() {
        when(client.getServerConfigs("ServerName")).thenReturn("-1");
        assertEquals("MekWars Server", CMainFrame.createTitle(client));
    }
}
