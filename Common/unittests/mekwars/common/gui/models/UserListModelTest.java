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

package mekwars.common.gui.models;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.util.ArrayList;
import java.util.List;

import mekwars.common.campaign.CUser;
import mekwars.common.campaign.clientutils.IClientConfig;
import mekwars.common.campaign.clientutils.protocol.IClient;
import mekwars.common.gui.panels.CUserListPanel;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/** Tests which users the list shows, and in what order. */
class UserListModelTest {
    private final IClient client = mock(IClient.class);
    private final List<CUser> users = new ArrayList<>();
    private CUserListModel model;

    @BeforeEach
    void createModel() {
        when(client.getConfig()).thenReturn(mock(IClientConfig.class));
        when(client.getUsers()).thenReturn(users);
        model = new CUserListModel(client);
        model.setSortMode(CUserListPanel.SORT_MODE_NAME);
        model.setSortOrder(CUserListPanel.SORT_ORDER_ASCENDING);
        users.add(new CUser("bob~black~us~0~false"));
        users.add(new CUser("Ann~black~us~0~false"));
        users.add(new CUser("[Dedicated] Host~black~us~0~false"));
        users.add(new CUser("Spy~black~us~100~true"));
    }

    @Test
    void hostsAndHiddenStaffAreNotListed() {
        model.refreshModel();

        assertEquals(List.of("Ann", "bob"), names());
        assertNull(model.getElementAt(2));
    }

    @Test
    void staffSeeHiddenUsersAndHostsCanBeShown() {
        when(client.getUserLevel()).thenReturn(100);
        model.setDedicated(true);
        model.setSortOrder(CUserListPanel.SORT_ORDER_DESCENDING);

        assertEquals(List.of("Spy", "bob", "Ann", "[Dedicated] Host"), names());
    }

    @Test
    void usersWithTheSameExperienceAreSortedByName() {
        users.get(0).setExp(5);
        users.get(1).setExp(5);
        users.add(new CUser("Zed~black~us~0~false"));
        users.getLast().setExp(9);

        model.setSortMode(CUserListPanel.SORT_MODE_EXP);

        assertEquals(List.of("Zed", "Ann", "bob"), names());
    }

    private List<String> names() {
        List<String> names = new ArrayList<>();
        for (int i = 0; i < model.getSize(); i++) {
            names.add(model.getElementAt(i).getName());
        }
        return names;
    }
}
