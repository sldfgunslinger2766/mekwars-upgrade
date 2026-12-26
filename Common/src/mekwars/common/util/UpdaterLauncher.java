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

import java.awt.GraphicsEnvironment;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.StandardCopyOption;
import java.util.ResourceBundle;
import javax.swing.JOptionPane;

import megamek.logging.MMLogger;

/**
 * Starts the updater, the separate program {@code MekWarsAutoUpdate.jar}.
 */
public final class UpdaterLauncher {
    private static final MMLogger LOGGER = MMLogger.create(UpdaterLauncher.class);
    private static final Path UPDATER = Path.of("MekWarsAutoUpdate.jar");
    // the start scripts of the client use the same copy
    private static final Path RUNNING_COPY = Path.of("update-tmp", "updater.jar");

    private UpdaterLauncher() {
    }

    /**
     * Starts the updater with the Java of this program. It waits until this program has ended, so exit soon afterwards.
     *
     * @param mode {@code PLAYER} for a client, {@code DEDICATED} for a dedicated host
     *
     * @return {@code false} if the updater is missing or cannot be started
     */
    public static boolean start(String mode) {
        if (!Files.exists(UPDATER)) {
            LOGGER.error("Unable to update because {} is missing.", UPDATER);
            if (mode.equals("PLAYER") && !GraphicsEnvironment.isHeadless()) {
                String message = ResourceBundle.getBundle("mekwars.common.util.UpdaterLauncher").getString("missing");
                JOptionPane.showMessageDialog(null, message);
            }
            return false;
        }
        String java = Path.of(System.getProperty("java.home"), "bin", "java").toString();
        String processId = String.valueOf(ProcessHandle.current().pid());
        try {
            // it runs from a copy, so that it can replace itself
            Files.createDirectories(RUNNING_COPY.getParent());
            Files.copy(UPDATER, RUNNING_COPY, StandardCopyOption.REPLACE_EXISTING);
            new ProcessBuilder(java, "-jar", RUNNING_COPY.toString(), mode, processId)
                  .redirectOutput(ProcessBuilder.Redirect.DISCARD)
                  .redirectError(ProcessBuilder.Redirect.DISCARD)
                  .start();
            return true;
        } catch (IOException ex) {
            LOGGER.error(ex, "Unable to start the updater.");
            return false;
        }
    }
}
