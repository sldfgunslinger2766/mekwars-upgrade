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

package mekwars.common.campaign.operations;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.verify;

import mekwars.common.campaign.clientutils.protocol.IClient;
import mekwars.common.commands.ClientCommandFactory;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

/** Tests the message that tells a host who may be the game master. */
class GameMasterPermissionTest {
    @ParameterizedTest
    @ValueSource(booleans = { true, false })
    void hostReceivesThePermission(boolean isPermitted) {
        IClient host = mock(IClient.class);
        GameMasterPermission permission = new GameMasterPermission("Some Player", isPermitted);
        ClientCommandFactory.create(GameMasterPermission.TOKEN, host).execute(permission.toMessage());
        verify(host).setGameMasterPermission(permission);
    }

    @Test
    void messageHasAFixedForm() {
        assertEquals("GMP|Referee|true", new GameMasterPermission("Referee", true).toMessage());
    }

    @ParameterizedTest
    @ValueSource(strings = { "", "Referee", "Referee|", "Referee|1", "|" })
    void invalidMessagePermitsNobody(String message) {
        assertFalse(GameMasterPermission.parse(message).isPermitted());
    }
}
