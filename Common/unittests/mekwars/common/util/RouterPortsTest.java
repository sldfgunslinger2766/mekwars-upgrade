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
package mekwars.common.util;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.HashMap;
import java.util.Map;
import java.util.concurrent.TimeUnit;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

/** Tests which ports are opened and closed, with a router that only exists here. */
class RouterPortsTest {
    private static final int PORT = 2346;
    private static final String HERE = "192.168.1.10";
    private static final String OTHER = "192.168.1.11";

    @TempDir
    private Path folder;
    private Path record;
    private final FakeRouter router = new FakeRouter();
    private boolean isPortUnused = true;

    private static final class FakeRouter implements RouterPorts.Router {
        private final Map<Integer, String> rules = new HashMap<>();
        private boolean isAvailable = true;
        private boolean isRefusing = false;

        @Override
        public boolean isAvailable() {
            return isAvailable;
        }

        @Override
        public boolean isMapped(int port) {
            return rules.containsKey(port);
        }

        @Override
        public boolean isMappedHere(int port) {
            return HERE.equals(rules.get(port));
        }

        @Override
        public boolean open(int port) {
            if (!isRefusing) {
                rules.put(port, HERE);
            }
            return !isRefusing;
        }

        @Override
        public boolean close(int port) {
            if (!isRefusing) {
                rules.remove(port);
            }
            return !isRefusing;
        }

        @Override
        public String getExternalAddress() {
            return "203.0.113.5";
        }

        @Override
        public String getLocalAddress() {
            return HERE;
        }
    }

    @BeforeEach
    void setRecord() {
        record = folder.resolve("ports.txt");
    }

    private RouterPorts createPorts() {
        return new RouterPorts(record, router, port -> isPortUnused);
    }

    @Test
    void opensAndCloses() {
        RouterPorts ports = createPorts();
        assertEquals(RouterPorts.Result.OPENED, ports.open(PORT));
        assertTrue(router.isMappedHere(PORT));
        assertTrue(Files.exists(record));
        ports.close(PORT);
        assertFalse(router.isMapped(PORT));
        assertFalse(Files.exists(record));
    }

    @Test
    void keepsTheRuleOfTheUser() {
        router.rules.put(PORT, HERE);
        RouterPorts ports = createPorts();
        assertEquals(RouterPorts.Result.ALREADY_OPEN, ports.open(PORT));
        ports.close(PORT);
        ports.closeAll();
        assertTrue(router.isMappedHere(PORT));
    }

    @Test
    void doesNotTakeThePortOfAnotherComputer() {
        router.rules.put(PORT, OTHER);
        RouterPorts ports = createPorts();
        assertEquals(RouterPorts.Result.OCCUPIED, ports.open(PORT));
        ports.closeAll();
        assertEquals(OTHER, router.rules.get(PORT));
    }

    @Test
    void doesNotCloseAPortThatAnotherComputerGotSince() {
        RouterPorts ports = createPorts();
        ports.open(PORT);
        router.rules.put(PORT, OTHER);
        ports.close(PORT);
        assertEquals(OTHER, router.rules.get(PORT));
    }

    @Test
    void reportsARouterThatRefusesOrDoesNotAnswer() {
        router.isRefusing = true;
        assertEquals(RouterPorts.Result.REFUSED, createPorts().open(PORT));
        assertFalse(Files.exists(record));
        router.isAvailable = false;
        assertEquals(RouterPorts.Result.NO_ROUTER, createPorts().open(PORT));
    }

    @Test
    void closesEverythingAtTheEndAndOpensNothingMore() {
        RouterPorts ports = createPorts();
        ports.open(PORT);
        ports.open(PORT + 1);
        ports.closeAll();
        assertTrue(router.rules.isEmpty());
        assertEquals(RouterPorts.Result.REFUSED, ports.open(PORT));
    }

    @Test
    void closesWhatAKilledProgramLeftOpen() {
        createPorts().open(PORT);
        createPorts().closeLeftovers();
        assertFalse(router.isMapped(PORT));
        assertFalse(Files.exists(record));
    }

    @Test
    void leavesAPortThatAnotherProgramUsesNow() {
        createPorts().open(PORT);
        isPortUnused = false;
        createPorts().closeLeftovers();
        assertTrue(router.isMappedHere(PORT));
    }

    @Test
    void takesOverThePortThatItLeftOpen() {
        createPorts().open(PORT);
        RouterPorts ports = createPorts();
        assertEquals(RouterPorts.Result.OPENED, ports.open(PORT));
        ports.close(PORT);
        assertFalse(router.isMapped(PORT));
    }

    @Test
    void triesAgainAtTheNextStartIfClosingFails() {
        RouterPorts ports = createPorts();
        ports.open(PORT);
        router.isRefusing = true;
        ports.close(PORT);
        router.isRefusing = false;
        createPorts().closeLeftovers();
        assertFalse(router.isMapped(PORT));
    }

    @Test
    void opensPortsAgainAfterARestartOfTheRouter() {
        RouterPorts ports = createPorts();
        ports.open(PORT);
        router.rules.clear();
        ports.reopen();
        assertTrue(router.isMappedHere(PORT));
    }

    @Test
    void ignoresADamagedRecord() throws IOException {
        Files.writeString(record, "abc\n99999\n-1\n" + PORT + "\n");
        router.rules.put(PORT, HERE);
        createPorts().closeLeftovers();
        assertTrue(router.rules.isEmpty());
    }

    @Test
    void worksInItsOwnThreadInOrder() throws Exception {
        RouterPorts ports = createPorts();
        ports.openLater(PORT);
        ports.closeLater(PORT);
        assertEquals(RouterPorts.Result.OPENED, ports.openLater(PORT + 1).get(10, TimeUnit.SECONDS));
        assertEquals(Map.of(PORT + 1, HERE), router.rules);
        ports.closeAll();
        assertEquals(RouterPorts.Result.REFUSED, ports.openLater(PORT).get(10, TimeUnit.SECONDS));
    }

    @ParameterizedTest
    @CsvSource({ "203.0.113.5, true", "100.63.0.1, true", "100.64.0.1, false", "100.127.1.1, false", "100.128.0.1, true",
                 "10.1.1.1, false", "172.16.0.1, false", "192.168.0.1, false", "127.0.0.1, false", "0.0.0.0, false",
                 ", false" })
    void knowsPublicAddresses(String address, boolean isPublic) {
        assertEquals(isPublic, RouterPorts.isPublic(address));
    }

    @ParameterizedTest
    @CsvSource({ "true, true", "YES, true", "On, true", "false, false", "NO, false", "-1, false", ", false" })
    void readsTheSetting(String value, boolean isOn) {
        assertEquals(isOn, RouterPorts.isOn(value));
    }
}
