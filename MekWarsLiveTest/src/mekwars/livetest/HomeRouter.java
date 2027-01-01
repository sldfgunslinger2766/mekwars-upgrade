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
package mekwars.livetest;

import java.io.IOException;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;
import java.util.concurrent.TimeUnit;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/**
 * The network in which the test plays. The system property {@code mekwars.livetest.router} chooses it:
 * <ul>
 * <li>not set: all programs are on this computer and leave the router alone</li>
 * <li>{@code none}: all programs try to open their ports in a router with UPnP, but there is none</li>
 * <li>the path of {@code home-router.sh}: the test runs in the home network that this script has made, and one player
 * comes from the internet, through its router</li>
 * </ul>
 */
final class HomeRouter {
    private static final String NONE = "none";
    private static final String SHELL = "/bin/bash";
    private static final int SECONDS_TO_CHANGE = 60;
    private static final int SECONDS_TO_LIST = 30;
    private static final Pattern PORT = Pattern.compile("(?m)^PORT (\\d+)$");

    private final String setting = System.getProperty("mekwars.livetest.router", "");

    /** @return {@code true} if the programs try to open their ports */
    boolean isWanted() {
        return !setting.isEmpty();
    }

    /** @return {@code true} if there is a router that opens ports */
    boolean isPresent() {
        return isWanted() && !NONE.equals(setting);
    }

    /** @return the start of a command that runs a program in the internet; empty if there is no router */
    List<String> outside() {
        return isPresent() ? List.of(SHELL, setting, "outside") : List.of();
    }

    /** @return the address of the server for the player who may be in the internet */
    String getServerAddress() throws IOException, InterruptedException {
        return isPresent() ? run("address").trim() : "127.0.0.1";
    }

    /** @return the ports that are open in the router */
    Set<Integer> getOpenPorts() throws IOException, InterruptedException {
        Set<Integer> ports = new TreeSet<>();
        Matcher matcher = PORT.matcher(run("rules"));
        while (matcher.find()) {
            ports.add(Integer.valueOf(matcher.group(1)));
        }
        return ports;
    }

    /**
     * Waits until only these ports are open. Without a router, this does nothing.
     *
     * @param ports the ports
     *
     * @throws IOException if others are open, or some of them are not
     */
    void waitForPorts(Set<Integer> ports) throws IOException, InterruptedException {
        if (!isPresent()) {
            return;
        }
        long end = System.nanoTime() + TimeUnit.SECONDS.toNanos(SECONDS_TO_CHANGE);
        Set<Integer> openPorts = getOpenPorts();
        while (!openPorts.equals(ports)) {
            if (System.nanoTime() > end) {
                throw new IOException("The router should have open ports " + ports + ", but has " + openPorts);
            }
            Thread.sleep(1_000);
            openPorts = getOpenPorts();
        }
    }

    private String run(String command) throws IOException, InterruptedException {
        Process process = new ProcessBuilder(SHELL, setting, command)
                                .redirectError(ProcessBuilder.Redirect.INHERIT)
                                .start();
        process.getOutputStream().close();
        String output = new String(process.getInputStream().readAllBytes());
        if (!process.waitFor(SECONDS_TO_LIST, TimeUnit.SECONDS) || (process.exitValue() != 0)) {
            process.destroy();
            throw new IOException("The router did not answer: " + command);
        }
        return output;
    }
}
