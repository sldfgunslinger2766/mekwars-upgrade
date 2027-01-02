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

package mekwars.common.gui.panels;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.RETURNS_DEEP_STUBS;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockConstruction;
import static org.mockito.Mockito.when;

import java.util.Vector;
import javax.swing.SwingUtilities;

import mekwars.common.campaign.CPlayer;
import mekwars.common.campaign.clientutils.protocol.IClient;
import mekwars.common.gui.adapters.MekTableMouseAdapter;
import org.junit.jupiter.api.Test;
import org.mockito.MockedConstruction;

/** Tests that the headquarters shows its new content after a change of the settings, such as another camouflage. */
class CHQPanelTest {
    @Test
    void newContentIsLaidOutAgain() throws Exception {
        IClient client = mock(IClient.class, RETURNS_DEEP_STUBS);
        when(client.getServerConfigs(anyString())).thenReturn("false");
        when(client.getConfigParam(anyString())).thenReturn("10");
        CPlayer player = mock(CPlayer.class, RETURNS_DEEP_STUBS);
        when(player.getArmies()).thenReturn(new Vector<>());
        when(player.getHangar()).thenReturn(new Vector<>());
        when(player.getMyHouse().getName()).thenReturn("Davion");
        when(client.getPlayer()).thenReturn(player);

        SwingUtilities.invokeAndWait(() -> {
            // the real one prepares dragging, which needs a screen
            MockedConstruction<MekTableMouseAdapter> mouse = mockConstruction(MekTableMouseAdapter.class);
            CHQPanel panel = new CHQPanel(client);
            panel.setSize(800, 600);
            panel.validate();
            panel.doLayout();

            panel.reinitialize();
            assertFalse(panel.isValid(), "The window has to lay out the panel");
            panel.doLayout();
            assertTrue(panel.getComponent(0).getWidth() > 0);
            mouse.close();
        });
    }
}
