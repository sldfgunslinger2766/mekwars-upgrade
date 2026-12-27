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

import static org.mockito.Mockito.RETURNS_DEEP_STUBS;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;

import mekwars.common.campaign.clientutils.protocol.IClient;
import mekwars.common.gui.panels.CHSPanel;
import org.junit.jupiter.api.Test;

/** Tests the changes of the faction status page. */
class FactionStatusCommandTest {
    private final IClient client = mock(IClient.class, RETURNS_DEEP_STUBS);
    private final CHSPanel panel = client.getMainFrame().getMainPanel().getHSPanel();
    private final FactionStatusScreenUpdateCommand command = new FactionStatusScreenUpdateCommand(client);

    @Test
    void severalChangesComeInOneMessage() {
        command.execute("HS|FN|Davion|AU|unit|RF|factory|FR|x");

        verify(panel).setFactionName("Davion");
        verify(panel).addFactionUnit("unit");
        verify(panel).removeFactionFactory("factory");
        verify(panel).clearFactories();
        verify(panel).updateDisplay();
    }

    @Test
    void clearingEndsWithoutRedrawing() {
        command.execute("HS|CA|x|FN|Davion");

        verify(panel).clearHouseStatusData();
        verify(panel, never()).setFactionName("Davion");
        verify(panel, never()).updateDisplay();
    }
}
