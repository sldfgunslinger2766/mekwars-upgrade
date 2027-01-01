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
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.junit.jupiter.api.Assumptions.assumeTrue;

import java.io.BufferedReader;
import java.io.IOException;
import java.net.InetAddress;
import java.net.NetworkInterface;
import java.net.ServerSocket;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.concurrent.TimeUnit;

import megamek.common.net.upnp.UPnP;
import org.junit.jupiter.api.AfterAll;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;
import org.junit.jupiter.api.io.TempDir;

/**
 * Opens and closes ports with the real UPnP messages of MegaMek, in a {@link SimulatedRouter}. It never changes a real
 * router: it does nothing if MegaMek finds another one first, or if the computer has no network.
 */
@Timeout(120)
class RouterPortsNetworkTest {
    private static final String OTHER = "192.0.2.77";
    private static SimulatedRouter router;
    private static String here;

    @TempDir
    private Path folder;
    private Path record;
    private int port;

    @BeforeAll
    static void startRouter() throws IOException {
        router = new SimulatedRouter();
        String address = UPnP.getDefaultGatewayIP();
        boolean isSimulated = (address != null)
                                    && (NetworkInterface.getByInetAddress(InetAddress.getByName(address)) != null);
        if (System.getenv("CI") != null) {
            assertTrue(isSimulated, "GitHub must run this test, but MegaMek found: " + address);
        }
        assumeTrue(isSimulated, "MegaMek did not find the simulated router");
        here = UPnP.getLocalIP();
    }

    @AfterAll
    static void stopRouter() {
        router.close();
    }

    @BeforeEach
    void reset() throws IOException {
        router.rules.clear();
        router.isRefusing = false;
        router.openingMillis = 0;
        record = folder.resolve("ports.txt");
        try (ServerSocket socket = new ServerSocket(0)) {
            port = socket.getLocalPort();
        }
    }

    private SimulatedRouter.Rule ruleForHere() {
        return new SimulatedRouter.Rule(here, port, "MegaMek");
    }

    @Test
    void opensAndCloses() {
        RouterPorts ports = new RouterPorts(record);
        assertEquals(RouterPorts.Result.OPENED, ports.open(port));
        assertEquals(ruleForHere(), router.rules.get(port));
        assertTrue(Files.exists(record));
        ports.close(port);
        assertTrue(router.rules.isEmpty());
        assertFalse(Files.exists(record));
    }

    @Test
    void leavesTheRulesOfOthers() {
        SimulatedRouter.Rule ruleOfOther = new SimulatedRouter.Rule(OTHER, port, "Game");
        router.rules.put(port, ruleOfOther);
        RouterPorts ports = new RouterPorts(record);
        assertEquals(RouterPorts.Result.OCCUPIED, ports.open(port));
        ports.closeAll();
        assertEquals(ruleOfOther, router.rules.get(port));
    }

    @Test
    void leavesTheRuleOfTheUser() {
        SimulatedRouter.Rule ruleOfUser = new SimulatedRouter.Rule(here, port, "By hand");
        router.rules.put(port, ruleOfUser);
        RouterPorts ports = new RouterPorts(record);
        assertEquals(RouterPorts.Result.ALREADY_OPEN, ports.open(port));
        ports.closeAll();
        assertEquals(ruleOfUser, router.rules.get(port));
    }

    @Test
    void reportsARefusal() {
        router.isRefusing = true;
        assertEquals(RouterPorts.Result.REFUSED, new RouterPorts(record).open(port));
        assertFalse(Files.exists(record));
    }

    @Test
    void noticesThatASlowRouterOpenedThePort() {
        // MegaMek waits 3 seconds for an answer
        router.openingMillis = 4_000;
        RouterPorts ports = new RouterPorts(record);
        assertEquals(RouterPorts.Result.OPENED, ports.open(port));
        router.openingMillis = 0;
        ports.close(port);
        assertTrue(router.rules.isEmpty());
    }

    @Test
    void opensThePortAgainAfterARestartOfTheRouter() {
        RouterPorts ports = new RouterPorts(record);
        ports.open(port);
        router.rules.clear();
        ports.reopen();
        assertEquals(ruleForHere(), router.rules.get(port));
        ports.close(port);
    }

    @Test
    void readsTheAddressOfTheRouter() {
        RouterPorts ports = new RouterPorts(record);
        router.externalAddress = "100.64.3.4";
        assertEquals("100.64.3.4", ports.getExternalAddress());
        assertFalse(RouterPorts.isPublic(ports.getExternalAddress()));
        router.externalAddress = "203.0.113.5";
        assertTrue(RouterPorts.isPublic(ports.getExternalAddress()));
    }

    private Process startProgram() throws IOException {
        Process program = new ProcessBuilder(Path.of(System.getProperty("java.home"), "bin", "java").toString(),
              "-Djava.awt.headless=true", "-cp", System.getProperty("java.class.path"),
              RouterPortsProgram.class.getName(), record.toString(), String.valueOf(port))
                                .directory(folder.toFile())
                                .redirectError(ProcessBuilder.Redirect.DISCARD)
                                .start();
        BufferedReader output = program.inputReader();
        String line = output.readLine();
        while ((line != null) && !line.startsWith("RESULT")) {
            line = output.readLine();
        }
        assertNotNull(line, "The program ended too early");
        assertEquals("RESULT OPENED", line);
        assertEquals(ruleForHere(), router.rules.get(port));
        return program;
    }

    @Test
    void closesThePortWhenTheProgramEnds() throws Exception {
        Process program = startProgram();
        try {
            program.getOutputStream().close();
            assertTrue(program.waitFor(30, TimeUnit.SECONDS));
        } finally {
            program.destroyForcibly().waitFor();
        }
        assertTrue(router.rules.isEmpty());
        assertFalse(Files.exists(record));
    }

    @Test
    void closesThePortOfAKilledProgramAtTheNextStart() throws Exception {
        startProgram().destroyForcibly().waitFor();
        assertEquals(ruleForHere(), router.rules.get(port));
        new RouterPorts(record).closeLeftovers();
        assertTrue(router.rules.isEmpty());
        assertFalse(Files.exists(record));
    }
}
