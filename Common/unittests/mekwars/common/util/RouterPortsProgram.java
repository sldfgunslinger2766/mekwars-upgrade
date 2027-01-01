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

import java.nio.file.Path;
import java.util.concurrent.TimeUnit;

/**
 * Opens a port in the router, as a program that {@link RouterPortsNetworkTest} starts. It ends by itself when its input
 * ends.
 */
final class RouterPortsProgram {
    private RouterPortsProgram() {}

    /**
     * @param arguments the file for the opened ports, and the port
     */
    public static void main(String[] arguments) throws Exception {
        RouterPorts ports = new RouterPorts(Path.of(arguments[0]));
        ports.prepareLater(true);
        RouterPorts.Result result = ports.openLater(Integer.parseInt(arguments[1])).get(30, TimeUnit.SECONDS);
        System.out.println("RESULT " + result);
        while (System.in.read() >= 0) {
            // only the end counts
            continue;
        }
        System.exit(0);
    }
}
