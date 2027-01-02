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

package mekwars.server.campaign.contracts;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Set;

import mekwars.common.chaos.ContractTerms;
import mekwars.common.chaos.ContractType;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

/** Tests how a contract goes on, and how it is saved. */
class PlayerContractTest {
    private static final ContractTerms TERMS = new ContractTerms(ContractType.RAID, 1, 500, 490, 75, 501, 250, 750, 100, 50);

    private static PlayerContract sign(Integer... battles) {
        return PlayerContract.sign(12, TERMS, List.of(battles), Set.of(7, 103));
    }

    @Test
    void aContractGoesThroughItsMonths() {
        PlayerContract contract = sign(0, 2, 1);
        assertEquals(0, contract.month());
        assertEquals(0, contract.battlesLeft());
        assertEquals(3, contract.length());

        contract = contract.withNextMonth();
        assertEquals(0, contract.battlesLeft());
        contract = contract.withNextMonth().withBattle().withVictory();
        assertEquals(1, contract.battlesLeft());
        contract = contract.withBattle();
        assertEquals(0, contract.battlesLeft());
        assertEquals(1, contract.victories());
        assertFalse(contract.isFulfilled());

        contract = contract.withNextMonth();
        assertFalse(contract.isFulfilled());
        assertTrue(contract.withBattle().isFulfilled());
        assertTrue(contract.withoutBattlesLeft().isFulfilled());
        assertThrows(IllegalStateException.class, contract.withoutBattlesLeft()::withNextMonth);
    }

    @Test
    void aQuietLastMonthFulfillsTheContract() {
        assertTrue(sign(1, 0).withNextMonth().withNextMonth().isFulfilled());
        assertFalse(sign(0, 0).withNextMonth().isFulfilled());
        assertFalse(sign(0).isFulfilled());
    }

    @Test
    void noBattleCountsBeyondTheSchedule() {
        PlayerContract quiet = sign(0, 1).withNextMonth();

        assertThrows(IllegalStateException.class, quiet::withBattle);
    }

    @Test
    void unitsAreCoveredAfterTheirFirstRepair() {
        PlayerContract contract = sign(1);
        assertFalse(contract.isCovered(7));
        assertTrue(contract.isCovered(8));
        assertSame(contract, contract.withUnit(8, true));

        contract = contract.withUnit(7, true).withUnit(8, false);

        assertTrue(contract.isCovered(7));
        assertFalse(contract.isCovered(8));
        assertFalse(contract.isCovered(103));
    }

    @Test
    void everythingIsSaved() {
        PlayerContract begun = sign(0, 2, 1).withNextMonth().withNextMonth().withBattle().withVictory().withPay(751);

        assertEquals("1:RAID:1:12:0-2-1:2:1:500:490:75:501:250:750:100:50:751:1:7,103", begun.toText());
        assertEquals(begun, PlayerContract.parse(begun.toText()));
        PlayerContract withoutUnits = begun.withUnit(7, true).withUnit(103, true);
        assertEquals(withoutUnits, PlayerContract.parse(withoutUnits.toText()));
        assertEquals(begun, PlayerContract.parse(begun.toText() + ":later"));
    }

    @ParameterizedTest
    @ValueSource(strings = { "", "1", "2:RAID:1:12:0-2-1:2:1:500:490:75:501:250:750:100:50:751:1:",
                             "1:PICNIC:1:12:0-2-1:2:1:500:490:75:501:250:750:100:50:751:1:",
                             "1:RAID:0:12:0-2-1:2:1:500:490:75:501:250:750:100:50:751:1:",
                             "1:RAID:1:12::0:0:500:490:75:501:250:750:100:50:751:1:",
                             "1:RAID:1:12:0-2-1:4:0:500:490:75:501:250:750:100:50:751:1:",
                             "1:RAID:1:12:0-2-1:2:3:500:490:75:501:250:750:100:50:751:1:",
                             "1:RAID:1:12:0-2-1:2:1:500:490:75:501:250:750:101:50:751:1:",
                             "1:RAID:1:12:0-2-1:2:1:500:490:75:501:250:750:100:50:751:1:x" })
    void damagedTextsAreRefused(String text) {
        assertThrows(IllegalArgumentException.class, () -> PlayerContract.parse(text));
    }
}
