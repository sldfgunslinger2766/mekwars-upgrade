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
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.verifyNoInteractions;
import static org.mockito.Mockito.when;

import java.util.Vector;

import mekwars.common.CampaignData;
import mekwars.common.campaign.CCampaign;
import mekwars.common.campaign.clientutils.IClientConfig;
import mekwars.common.campaign.clientutils.protocol.IClient;
import mekwars.common.gui.panels.CCommPanel;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

/** Tests the messages that are passed on to the client with little work of their own. */
class SimpleCommandsTest {
    private final IClient client = mock(IClient.class);
    private final IClientConfig config = mock(IClientConfig.class);
    private final CCampaign campaign = mock(CCampaign.class);

    @BeforeEach
    void createClient() {
        when(client.getConfig()).thenReturn(config);
        when(client.getCampaign()).thenReturn(campaign);
    }

    @Test
    void numbersAndTextArePassedOn() {
        new ChangeStatusCommand(client).execute("CS|3");
        new GameMapEdgePlacementCommand(client).execute("GMEP|5");
        new GameMapEdgePlacementCommand(client).execute("GMEP|west");
        new FSM(client).execute("FSM|Server restarts");
        new SAS(client).execute("SAS|hello");
        new KickIdelersCommand(client).execute("KI|x");

        verify(client).changeStatus(3);
        verify(client).setPlayerStartingEdge(5);
        verify(client).setPlayerStartingEdge(0);
        verify(client).systemMessage("Server restarts");
        verify(client).serverSend("CH|hello");
        verify(client).sendChat("/c logout");
    }

    @Test
    void serverSettingsComeInPairs() {
        new SetServerConfigCommand(client).execute("SSC|CampaignYear|3025|Name|Test");

        verify(client).setServerConfigs("CampaignYear", "3025");
        verify(client).setServerConfigs("Name", "Test");
    }

    @Test
    void bannedTargetingSystemsReplaceTheOldOnes() {
        CampaignData data = mock(CampaignData.class);
        when(client.getData()).thenReturn(data);
        when(data.getBannedTargetingSystems()).thenReturn(new Vector<>());

        new SetBannedTargetingSystemsCommand(client).execute("SBT|1|0|x|3");

        Vector<Integer> bans = new Vector<>();
        bans.add(1);
        bans.add(3);
        verify(data).setBannedTargetingSystems(bans);
    }

    @ParameterizedTest(name = "{0}")
    @CsvSource({ "BM|AD|list, true", "BM|XX|list, false", "BM|AD, false" })
    void theMarketListIsReplaced(String message, boolean replaced) {
        new BM(client).execute(message);

        verify(campaign, times(replaced ? 1 : 0)).setBMData("list");
    }

    @Test
    void marketUnitsAreAddedAndRemoved() {
        new BM(client).execute("BM|AU|new");
        new BM(client).execute("BM|CU|changed");
        new BM(client).execute("BM|RU|7");

        verify(campaign).addBMUnit("new");
        verify(campaign).changeBMUnit("changed");
        verify(campaign).removeBMUnit("7");
    }

    @Test
    void campaignMessagesGoToTheCampaign() {
        new CampaignCommand(client).execute("CC|NT|1|false");
        new PS(client).execute("PS|data");

        verify(campaign).decodeCommand("CC|NT|1|false");
        verify(campaign).decodeCommand("PS|data");
        verify(client).refreshGUI(IClient.REFRESH_STATUS);
    }

    @Test
    void messagesOfTheServerAreShownWhereTheUserWantsThem() {
        new SM(client).execute("SM|first");
        when(config.isParam("MAIN_CHANNEL_MISC")).thenReturn(true);
        new SM(client).execute("SM|second");
        new SM(client).execute("SM");

        verify(client).addToChat("first", CCommPanel.CHANNEL_MISC);
        verify(client).addToChat("second");
    }

    @Test
    void aPopUpCanReplaceTheChat() {
        when(config.isParam("POPUP_ON_MESSAGE")).thenReturn(true);

        new SP(client).execute("SP|news");

        verify(client).showInfoWindow("news");
        verify(client, never()).addToChat("news", CCommPanel.CHANNEL_MISC);
    }

    @Test
    void theLogOfAHostMayContainTheDelimiter() {
        when(client.doEscape("a|b")).thenReturn("a|b");

        new DedicatedHostLogCommand(client).execute("DMML|host|a|b");
        new DedicatedHostLogCommand(client).execute("DMML|host");

        verify(client).addToChat("a|b", CCommPanel.CHANNEL_MISC);
    }

    @Test
    void anUnchangedListOfTablesAsksForNothing() {
        new BuildTableCommand(client).execute("BT|VS");
        verify(client).setWaiting(false);

        new BuildTableCommand(client).execute("BT|LS|emptyfolder");
        verify(client, never()).sendChat(anyString());
        verifyNoInteractions(campaign);
    }
}
