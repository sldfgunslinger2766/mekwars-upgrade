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

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import mekwars.common.campaign.CPlayer;
import mekwars.common.campaign.clientutils.protocol.IClient;
import mekwars.common.flags.PlayerFlags;
import org.junit.jupiter.api.Test;

/** Tests the messages that change the flags of players. */
class PlayerFlagsCommandTest {
    @Test
    void flagsAreAddedAndSet() {
        IClient client = mock(IClient.class);
        CPlayer player = mock(CPlayer.class);
        PlayerFlags flags = new PlayerFlags();
        PlayerFlags defaults = new PlayerFlags();
        when(client.getPlayer()).thenReturn(player);
        when(player.getFlags()).thenReturn(flags);
        when(player.getDefaultPlayerFlags()).thenReturn(defaults);
        PlayerFlagsCommand command = new PlayerFlagsCommand(client);

        command.execute("PF|AF|rookie|0|false");
        command.execute("PF|SF|rookie|true");

        assertTrue(flags.getFlagStatus("rookie"));
        assertFalse(defaults.getFlagStatus("rookie"));
        command.execute("PF|SSDF|rookie|true");
        assertTrue(defaults.getFlagStatus("rookie"));
        command.execute("PF|DF|rookie");
        assertTrue(flags.getFlagNames().isEmpty());
        verify(player, times(4)).sortHangar();
    }
}
