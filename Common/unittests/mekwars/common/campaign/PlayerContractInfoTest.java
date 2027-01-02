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

package mekwars.common.campaign;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Set;

import mekwars.common.campaign.PlayerContractInfo.State;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.ValueSource;

/** Tests what the client knows about a contract. */
class PlayerContractInfoTest {
    private static PlayerContractInfo contract(State state) {
        return new PlayerContractInfo(state, 2, 3, 1, 750, 75, Set.of(7, 12));
    }

    @Test
    void theTextHoldsEverything() {
        assertEquals("RUNNING#2#3#1#750#75#7,12", contract(State.RUNNING).toText());
        for (PlayerContractInfo info : Set.of(contract(State.RUNNING), PlayerContractInfo.NONE)) {
            assertEquals(info, PlayerContractInfo.parse(info.toText()));
        }
    }

    @ParameterizedTest
    @ValueSource(strings = { "", "NONE", "RUNNING#2#3#1#750#75", "PICNIC#2#3#1#750#75#", "RUNNING#2#3#x#750#75#" })
    void wrongTextsHideTheContract(String text) {
        assertFalse(PlayerContractInfo.parse(text).isKnown());
    }

    @ParameterizedTest
    @CsvSource({ "RUNNING, 5, 25", "FULFILLED, 5, 25", "RUNNING, 7, 100", "RUNNING, -1, 25", "SIGNED, 5, 100",
                 "NONE, 5, 100" })
    void theEmployerPaysOnlyForCoveredUnits(State state, int unitId, int price) {
        assertEquals(price, contract(state).getPrice(unitId, 100));
    }

    @Test
    void onlySignedContractsBind() {
        assertTrue(contract(State.SIGNED).isBinding());
        assertTrue(contract(State.RUNNING).isBinding());
        assertFalse(contract(State.FULFILLED).isBinding());
        assertFalse(PlayerContractInfo.NONE.isBinding());
    }
}
