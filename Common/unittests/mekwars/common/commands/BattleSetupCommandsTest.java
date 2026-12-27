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
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyBoolean;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.RETURNS_DEEP_STUBS;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.awt.Dimension;

import mekwars.common.AdvancedTerrain;
import mekwars.common.CampaignFixture;
import mekwars.common.PlanetEnvironment;
import mekwars.common.campaign.Buildings;
import mekwars.common.campaign.clientutils.protocol.CConnector;
import mekwars.common.campaign.clientutils.protocol.IClient;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.ArgumentCaptor;

/** Tests the messages that set up the map, the weather and the buildings of a battle. */
class BattleSetupCommandsTest {
    private final IClient client = mock(IClient.class, RETURNS_DEEP_STUBS);
    private CampaignFixture campaign;

    @BeforeEach
    void createCampaign() {
        campaign = new CampaignFixture();
    }

    @AfterEach
    void restore() {
        campaign.close();
    }

    @Test
    void theEnvironmentAndMapSizeArriveAsSent() {
        PlanetEnvironment sent = new PlanetEnvironment();
        sent.setName("Ridge");
        sent.setCraterProb(12);

        new PlanetEnvironmentCommand(client).execute("PE|" + sent.toString("") + "|32|17|2");

        ArgumentCaptor<PlanetEnvironment> received = ArgumentCaptor.forClass(PlanetEnvironment.class);
        verify(client).setEnvironment(received.capture(), eq(new Dimension(32, 17)),
              eq(2));
        assertEquals("Ridge", received.getValue().getName());
        assertEquals(sent.toString(), received.getValue().toString());
    }

    @Test
    void theWeatherArrivesAsSent() {
        AdvancedTerrain sent = new AdvancedTerrain();
        sent.setDisplayName("Ice");
        sent.setGravity(0.5);
        sent.setTemperature(-30);

        new AdvancedPlanetEnvironmentsCommand(client).execute("APE|" + sent.toStringPlanetaryConditions());

        ArgumentCaptor<AdvancedTerrain> received = ArgumentCaptor.forClass(AdvancedTerrain.class);
        verify(client).setAdvancedTerrain(received.capture());
        assertEquals(sent.toStringPlanetaryConditions(), received.getValue().toStringPlanetaryConditions());
    }

    @Test
    void theBuildingsArriveAsSent() {
        new RandomBuildingPlacementCommand(client).execute("RBP|10|2|1|4|20|40|3|6|");

        ArgumentCaptor<Buildings> received = ArgumentCaptor.forClass(Buildings.class);
        verify(client).setBuildingTemplate(received.capture());
        assertEquals("10|2|1|4|20|40|3|6|", received.getValue().toString());
    }

    @Test
    void aTunnelledMessageIsDecoded() {
        CommPCmd command = new CommPCmd(client);

        command.execute("/comm\t" + CConnector.encode("CH|hello"));
        verify(client).doParseDataInput("CH|hello");

        when(client.isDedicated()).thenReturn(true);
        command.execute("/comm\t" + CConnector.encode("CH|again"));
        verify(client).parseDedDataInput("CH|again");
        verify(client, never()).doParseDataInput("CH|again");
    }

    @Test
    void messagesWithoutContentDoNothing() {
        new FSM(client).execute("FSM");
        new BuildTableCommand(client).execute("BT|??");

        verify(client, never()).systemMessage(anyString());
        verify(client, never()).setWaiting(anyBoolean());
        verify(client, never()).setEnvironment(any(), any(), anyInt());
    }
}
