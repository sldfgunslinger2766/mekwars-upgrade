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

package mekwars.common.campaign;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.RETURNS_DEEP_STUBS;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.io.File;

import mekwars.common.campaign.clientutils.protocol.IClient;
import mekwars.common.util.ComponentToCritsConverter;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/** Tests the black market of the client and the other campaign messages. */
class CCampaignTest {
    private final IClient client = mock(IClient.class, RETURNS_DEEP_STUBS);
    private CCampaign campaign;

    @BeforeEach
    void createCampaign() {
        File folder = new File(IClient.CAMPAIGN_PATH);
        boolean existed = folder.exists();
        when(client.getServerConfigs(anyString())).thenReturn("true");
        campaign = new CCampaign(client);
        if (!existed) {
            folder.deleteOnExit();
        }
    }

    @Test
    void marketUnitsAreListedChangedAndRemoved() {
        campaign.setBMData("1*101*Atlas*atlas.mtf*5*1000*false*0*Mek*Assault$2*102*Locust*locust.mtf*3*200*true*250*Mek*Light");
        assertEquals(2, campaign.getBlackMarket().size());
        CBMUnit atlas = campaign.getBlackMarket().get(1);
        assertEquals("Atlas", atlas.getModelName());
        assertEquals("Assault Mek", atlas.getHiddenUnitDescription());
        assertEquals(1000, atlas.getMinBid());

        campaign.changeBMUnit("1*101*Atlas*atlas.mtf*4*1500*false*1600*Mek*Assault");
        assertEquals(1600, campaign.getBlackMarket().get(1).getBid());

        campaign.removeBMUnit("2");
        assertNull(campaign.getBlackMarket().get(2));
        campaign.addBMUnit("3*103*Jenner*jenner.mtf*5*400*false*0*Mek*Light");
        assertEquals(2, campaign.getBlackMarket().size());
    }

    @Test
    void componentConvertersAreReadFromTheServer() {
        campaign.setComponentConverter("Gyro#2#0#3#Sensors#1#1#0");

        ComponentToCritsConverter gyro = campaign.getComponentConverter().get("Gyro");
        assertEquals(2, gyro.getMinCritLevel());
        assertEquals(3, gyro.getComponentUsedWeight());
        assertEquals(2, campaign.getComponentConverter().size());
        verify(client).setWaiting(false);
    }
}
