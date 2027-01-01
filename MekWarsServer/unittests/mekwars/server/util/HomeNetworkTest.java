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
package mekwars.server.util;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.timeout;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.net.InetAddress;
import java.util.List;
import java.util.concurrent.CompletableFuture;

import mekwars.common.util.RouterPorts;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

/** Tests what a server in a home network opens, and which addresses it gives to players. */
class HomeNetworkTest {
    private static final String ROUTER = "203.0.113.5";
    private static final String COMPUTER = "192.168.1.10";

    private final RouterPorts routerPorts = mock(RouterPorts.class);
    private final HomeNetwork network = new HomeNetwork(routerPorts);

    private void start(String setting, String externalAddress) {
        when(routerPorts.openLater(anyInt())).thenReturn(CompletableFuture.completedFuture(RouterPorts.Result.OPENED));
        when(routerPorts.getExternalAddress()).thenReturn(externalAddress);
        when(routerPorts.getLocalAddress()).thenReturn(COMPUTER);
        network.start(setting, List.of(2347, 4867));
    }

    private String getAddress(String host, String player) throws Exception {
        return network.getAddressFor(host, InetAddress.getByName(player));
    }

    @Test
    void opensThePortsOfServerAndBattles() {
        start("true", ROUTER);
        network.openBattlePort(2360);
        network.closeBattlePort(2360);
        verify(routerPorts).openLater(2347);
        verify(routerPorts).openLater(4867);
        verify(routerPorts).openLater(2360);
        verify(routerPorts).closeLater(2360);
    }

    @ParameterizedTest
    @CsvSource({ "false", "-1" })
    void opensNothingIfItIsOff(String setting) throws Exception {
        start(setting, ROUTER);
        network.openBattlePort(2360);
        network.closeBattlePort(2360);
        verify(routerPorts, never()).openLater(anyInt());
        verify(routerPorts, never()).closeLater(anyInt());
        assertEquals(COMPUTER, getAddress(COMPUTER, "198.51.100.7"));
        assertNull(network.getLocalAddress());
    }

    @ParameterizedTest
    @CsvSource({
          // a host at home, for a player in the internet, at home, and at the server itself
          "192.168.1.20, 198.51.100.7, 203.0.113.5", "192.168.1.20, 192.168.1.30, 192.168.1.20",
          "192.168.1.20, 127.0.0.1, 192.168.1.20",
          // a host on the computer of the server
          "127.0.0.1, 198.51.100.7, 203.0.113.5", "127.0.0.1, 192.168.1.30, 192.168.1.10",
          "127.0.0.1, 127.0.0.1, 127.0.0.1",
          // a host in the internet, and one that sends nonsense
          "198.51.100.9, 192.168.1.30, 198.51.100.9", "198.51.100.9, 198.51.100.7, 198.51.100.9",
          "host.invalid, 198.51.100.7, host.invalid" })
    void givesEachPlayerTheRightAddress(String host, String player, String expected) throws Exception {
        start("true", ROUTER);
        // the addresses are read in another thread
        awaitAddress();
        assertEquals(expected, getAddress(host, player));
        assertEquals(COMPUTER, network.getLocalAddress());
    }

    private void awaitAddress() throws Exception {
        long end = System.nanoTime() + 10_000_000_000L;
        while (!ROUTER.equals(getAddress(COMPUTER, "198.51.100.7")) && (System.nanoTime() < end)) {
            Thread.sleep(5);
        }
    }

    @Test
    void doesNotUseAnAddressThatTheProviderShares() throws Exception {
        start("true", "100.70.1.1");
        verify(routerPorts, timeout(10_000)).getLocalAddress();
        assertEquals(COMPUTER, getAddress(COMPUTER, "198.51.100.7"));
    }
}
