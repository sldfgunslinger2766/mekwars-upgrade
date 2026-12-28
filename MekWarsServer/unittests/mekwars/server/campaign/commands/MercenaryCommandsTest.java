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

package mekwars.server.campaign.commands;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.CALLS_REAL_METHODS;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.Hashtable;
import java.util.Vector;

import mekwars.server.campaign.SPlayer;
import mekwars.server.campaign.commands.mod.TerminateContractCommand;
import mekwars.server.campaign.mercenaries.ContractInfo;
import mekwars.server.campaign.mercenaries.MercHouse;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/** Tests the contracts between players and mercenaries. Natasha is a mercenary. */
class MercenaryCommandsTest extends CommandTestBase {
    private final Vector<ContractInfo> offers = new Vector<>();
    private MercHouse mercenaries;
    private SPlayer natasha;

    @BeforeEach
    void createMercenaries() {
        mercenaries = mock(MercHouse.class, CALLS_REAL_METHODS);
        mercenaries.setOutstandingContracts(new Hashtable<>());
        doReturn("Mercenaries").when(mercenaries).getName();
        doReturn(true).when(mercenaries).isLoggedIntoFaction(anyString());
        natasha = player("Natasha", mercenaries);
        doReturn(offers).when(campaign.main()).getUnresolvedContracts();
        doReturn(davion).when(campaign.main()).getHouseFromPartialString(eq("Davion"), any());
        campaign.set("MinContractEXP", 50);
    }

    @Test
    void contractIsOfferedAndAccepted() {
        send(new OfferContractCommand(), "Natasha#101#60#exp", hanse);
        assertEquals(1, offers.size());

        send(new AcceptContractCommand(), "Hanse", natasha);

        assertTrue(offers.isEmpty());
        assertEquals(davion, mercenaries.getHouseFightingFor(natasha));
        verify(natasha).addMoney(50);
        verify(hanse).addMoney(-101);
    }

    @Test
    void offersHaveRules() {
        send(new OfferContractCommand(), "Natasha#1#60#exp", hanse);
        send(new OfferContractCommand(), "Natasha#100#49#exp", hanse);
        send(new OfferContractCommand(), "Natasha#1001#60#exp", hanse);
        send(new OfferContractCommand(), "Melissa#100#60#exp", hanse);
        send(new OfferContractCommand(), "Natasha#100#60#exp", natasha);
        assertTrue(offers.isEmpty());

        send(new OfferContractCommand(), "Natasha#100#5#land", hanse);
        assertEquals(ContractInfo.CONTRACT_LAND, offers.getFirst().getType());
    }

    @Test
    void offerIsRefusedOrWithdrawn() {
        send(new OfferContractCommand(), "Natasha#100#60#exp", hanse);
        send(new RefuseContractCommand(), "Hanse", melissa);
        assertEquals(1, offers.size());
        send(new RefuseContractCommand(), "Hanse", natasha);
        assertTrue(offers.isEmpty());

        send(new OfferContractCommand(), "Natasha#100#60#exp", hanse);
        send(new CancelOfferCommand(), "", hanse);
        assertTrue(offers.isEmpty());
        verify(natasha, never()).addMoney(anyInt());
    }

    @Test
    void endedContractIsPaidBackByHalf() {
        ContractInfo contract = contract();
        mercenaries.setContract(contract, natasha);

        send(new TerminateContractCommand(), "Natasha", hanse);

        verify(hanse).addMoney(50);
        assertMessage("Hanse: Hanse abrogated your contract with Natasha. Funds returned from escrow");
        assertMessage("Natasha: Hanse abrogated your contract with Davion.");
        assertNull(mercenaries.getContractInfo(natasha));
        assertEquals(mercenaries, mercenaries.getHouseFightingFor(natasha));
    }

    @Test
    void contractIsSavedAndLoaded() {
        ContractInfo contract = contract();
        contract.setEarnedAmount(12);
        ContractInfo loaded = new ContractInfo();
        loaded.fromString(contract.toString());

        assertEquals(contract.toString(), loaded.toString());
        assertEquals(12, loaded.getEarnedAmount());
        assertEquals(100, loaded.getPayment());
        assertEquals("natasha", loaded.getPlayerName());
        assertEquals(davion, loaded.getEmployingHouse());
    }

    @Test
    void employerStillNeedsTheMoney() {
        send(new OfferContractCommand(), "Natasha#1000#60#exp", hanse);
        when(hanse.getMoney()).thenReturn(0);

        send(new AcceptContractCommand(), "Hanse", natasha);

        verify(natasha, never()).addMoney(anyInt());
    }

    private ContractInfo contract() {
        ContractInfo contract = new ContractInfo(60, 100, davion, "Natasha", ContractInfo.CONTRACT_EXP);
        contract.setOfferingPlayer(hanse);
        return contract;
    }
}
