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

import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.mockito.Mockito.mock;

import mekwars.common.campaign.clientutils.protocol.IClient;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

/** Tests that every message token of the protocol has a handler. */
class ClientCommandFactoryTest {
    private final IClient client = mock(IClient.class);

    @ParameterizedTest
    @ValueSource(strings = { "APE", "ARD", "BM", "BT", "CC", "CH", "CS", "DMML", "FSM", "GMEP", "GMP", "GO", "HS",
                             "BSR", "HUL", "KI", "LPU", "NU", "OP", "PE", "PF", "PI", "PL", "PM", "PS", "RBP", "RG", "RUD",
                             "SAS", "SBT", "SL", "SM", "SP", "SSC", "UC", "UG", "US" })
    void everyTokenHasAHandler(String token) {
        assertNotNull(ClientCommandFactory.create(token, client));
    }

    @ParameterizedTest
    @ValueSource(strings = { "TL", "XX", "", "pl" })
    void otherTokensAreIgnored(String token) {
        assertNull(ClientCommandFactory.create(token, client));
    }

    @Test
    void everyMessageGetsItsOwnHandler() {
        assertNotSame(ClientCommandFactory.create("SM", client),
              ClientCommandFactory.create("SM", client));
    }
}
