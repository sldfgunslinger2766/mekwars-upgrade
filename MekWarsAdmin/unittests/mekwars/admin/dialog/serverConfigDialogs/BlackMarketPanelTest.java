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

package mekwars.admin.dialog.serverConfigDialogs;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.Mockito.mock;

import java.awt.Component;
import java.awt.Container;
import java.util.stream.Stream;
import javax.swing.JTextField;

import mekwars.common.campaign.clientutils.protocol.IClient;
import org.junit.jupiter.api.Test;

/** Tests the page of the server configuration for the black market. */
class BlackMarketPanelTest {
    private static Stream<Component> allComponents(Container container) {
        return Stream.of(container.getComponents())
                     .flatMap(component -> Stream.concat(Stream.of(component),
                           (component instanceof Container inner) ? allComponents(inner) : Stream.empty()));
    }

    /** The dialog finds the settings by the names of the fields. */
    @Test
    void refillOfPartsHasAField() {
        BlackMarketPanel panel = new BlackMarketPanel(mock(IClient.class));

        assertEquals(1, allComponents(panel)
                              .filter(component -> (component instanceof JTextField)
                                                         && "PartsMarketRefillPercent".equals(component.getName()))
                              .count());
    }
}
