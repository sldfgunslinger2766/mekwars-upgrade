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

package mekwars.admin.dialog;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.List;

import mekwars.common.CampaignData;
import mekwars.common.House;
import mekwars.common.campaign.CUser;
import mekwars.common.campaign.clientutils.protocol.IClient;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/** Tests which orders the dialog for campaign months sends, and who can give them. */
class CampaignMonthsDialogTest {
    private final IClient client = mock(IClient.class);
    private final CUser carol = mock(CUser.class);
    private boolean isConfirming = true;

    @BeforeEach
    void setUp() {
        CampaignData data = mock(CampaignData.class);
        House davion = mock(House.class);
        when(davion.getName()).thenReturn("Davion");
        when(data.getAllHouses()).thenReturn(List.of(davion));
        when(data.getAccessLevel(anyString()))
              .thenAnswer(call -> call.<String>getArgument(0).startsWith("Admin") ? 200 : 100);
        when(client.getData()).thenReturn(data);
        when(client.getUsername()).thenReturn("Carol");
        when(client.getUser("Carol")).thenReturn(carol);
        when(client.getUsers()).thenReturn(List.of(carol));
        when(client.getServerConfigs("UseCampaignMonths")).thenReturn("true");
        when(carol.getName()).thenReturn("Carol");
        when(carol.getUserLevel()).thenReturn(200);
    }

    private CampaignMonthsDialog.Content open(String playerName) {
        return new CampaignMonthsDialog.Content(client, playerName) {
            @Override
            boolean isConfirmed(String question) {
                return isConfirming;
            }
        };
    }

    @Test
    void ordersForAPlayerAreSent() {
        CampaignMonthsDialog.Content content = open("Hanse");
        content.months.setValue(2);
        content.number.setValue(14);

        content.advance.doClick();
        content.openDowntime.doClick();
        content.setMonth.doClick();
        content.show.doClick();

        verify(client).sendChat("/c modadvancemonth#Hanse#2");
        verify(client).sendChat("/c modopendowntime#Hanse");
        verify(client).sendChat("/c adminsetmonth#Hanse#14");
        verify(client).sendChat("/c modcampaignmonth#Hanse");
    }

    @Test
    void ordersForGroupsAreSent() {
        CampaignMonthsDialog.Content content = open(null);

        content.factionButton.doClick();
        assertFalse(content.openDowntime.isEnabled());
        content.advance.doClick();
        content.everyoneButton.doClick();
        content.advance.doClick();

        verify(client).sendChat("/c adminadvancemonthfaction#Davion#1");
        verify(client).sendChat("/c adminadvancemonthall#1");
    }

    @Test
    void nothingIsSentWithoutConfirmationOrPlayer() {
        isConfirming = false;
        open("Hanse").advance.doClick();
        isConfirming = true;
        open(null).advance.doClick();

        verify(client, never()).sendChat(anyString());
    }

    @Test
    void moderatorsSeeOnlyTheirOrders() {
        when(carol.getUserLevel()).thenReturn(100);
        CampaignMonthsDialog.Content content = open("Hanse");

        assertTrue(content.advance.isEnabled());
        assertFalse(content.everyoneButton.isVisible());
        assertFalse(content.factionButton.getParent().isVisible());
        assertFalse(content.setMonth.isVisible());
    }

    @Test
    void dialogNeedsTheSettingAndTheLevel() {
        assertTrue(CampaignMonthsDialog.isAvailable(client));
        when(client.getServerConfigs("UseCampaignMonths")).thenReturn("false");
        assertFalse(CampaignMonthsDialog.isAvailable(client));
        when(client.getServerConfigs("UseCampaignMonths")).thenReturn("true");
        when(carol.getUserLevel()).thenReturn(2);
        assertFalse(CampaignMonthsDialog.isAvailable(client));
        assertEquals("Carol", open(null).players.getItemAt(0));
    }
}
