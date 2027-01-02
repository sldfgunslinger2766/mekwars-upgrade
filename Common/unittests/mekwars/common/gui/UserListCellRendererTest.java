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
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.awt.Component;
import java.util.ArrayList;
import java.util.List;
import javax.swing.JLabel;
import javax.swing.JList;

import mekwars.common.campaign.CPlayer;
import mekwars.common.campaign.CUser;
import mekwars.common.campaign.clientutils.IClientConfig;
import mekwars.common.campaign.clientutils.protocol.IClient;
import mekwars.common.gui.models.CUserListModel;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

/** Tests what the list beside the main window says about a user. */
class UserListCellRendererTest {
    private final CUser user = mock(CUser.class);
    private final IClientConfig config = mock(IClientConfig.class);
    private UserListCellRenderer renderer;

    @BeforeEach
    void showOneUser() {
        when(user.getName()).thenReturn("Ann");
        when(user.getHouse()).thenReturn("Davion");
        when(user.getRGBColor()).thenReturn(java.awt.Color.BLUE);
        when(user.getStatus()).thenReturn(IClient.STATUS_RESERVE);
        when(config.getParam(anyString())).thenReturn("");
        when(config.isParam("USER_LIST_IMAGE")).thenReturn(true);
        CPlayer player = mock(CPlayer.class);
        when(player.getHouse()).thenReturn("Davion");
        when(player.getAdminExcludes()).thenReturn(new ArrayList<>());
        when(player.getPlayerExcludes()).thenReturn(new ArrayList<>());
        IClient client = mock(IClient.class);
        when(client.getConfig()).thenReturn(config);
        when(client.getPlayer()).thenReturn(player);
        CUserListModel model = mock(CUserListModel.class);
        when(model.getClient()).thenReturn(client);
        when(model.getUser(0)).thenReturn(user);
        renderer = new UserListCellRenderer(model);
        renderer.setLoggedIn(true);
    }

    private List<String> texts() {
        renderer.getListCellRendererComponent(new JList<>(), user, 0, false, false);
        List<String> texts = new ArrayList<>();
        for (Component part : renderer.getComponents()) {
            if (part.isVisible()) {
                texts.add(((JLabel) part).getText());
            }
        }
        return texts;
    }

    @ParameterizedTest
    @CsvSource({ "2, Garrison", "3, \u25CF Looking For PvP Game", "4, Fighting" })
    void factionAndStateAreBelowTheName(int status, String state) {
        when(user.getStatus()).thenReturn(status);

        assertEquals(List.of("Ann", "Davion", state), texts());
    }

    @Test
    void usersOutsideTheCampaignHaveNoFaction() {
        when(user.getStatus()).thenReturn(IClient.STATUS_LOGGED_OUT);

        assertEquals(List.of("Ann", "Not Logged In"), texts());
    }

    @Test
    void playerWhoIsNotLoggedInSeesOnlyNames() {
        renderer.setLoggedIn(false);

        assertEquals(List.of("Ann"), texts());
    }

    @Test
    void mutedUsersAndStaffAreMarked() {
        when(config.getParam("IGNORE_PUBLIC")).thenReturn("Bob, ann");
        when(config.getParam("IGNORE_HOUSE")).thenReturn("Ann");
        assertEquals("Ann [muted+]", texts().getFirst());

        when(user.getUserLevel()).thenReturn(200);
        assertEquals("@ Ann", texts().getFirst());
    }
}
