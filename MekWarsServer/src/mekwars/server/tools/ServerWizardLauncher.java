/*
 * Copyright (C) 2026-2027 The MegaMek Team. All Rights Reserved.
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
package mekwars.server.tools;

import java.awt.AWTError;
import java.awt.EventQueue;
import java.awt.GraphicsEnvironment;
import java.awt.HeadlessException;
import java.nio.file.Path;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.function.Consumer;

import megamek.logging.MMLogger;
import mekwars.common.gui.ClientTheme;
import mekwars.common.gui.WindowColor;
import mekwars.common.gui.WindowStyle;

/**
 * Opens the server creation wizard before a new server starts for the first time.
 */
public final class ServerWizardLauncher {
    private static final MMLogger LOGGER = MMLogger.create(ServerWizardLauncher.class);
    /** Starts the server without the wizard, with the files that are in its folder. */
    private static final String NO_WIZARD = "--no-wizard";

    /** Shows after the wizard that the server starts; {@code null} without the wizard. Only for the thread of the windows. */
    private static ServerProgressWindow startWindow;

    private ServerWizardLauncher() {}

    /**
     * Shows that the server starts, until {@link #finishStart} is called.
     *
     * @param window the window that showed how the wizard created the server
     * @param report what the wizard has done
     */
    static void showStart(ServerProgressWindow window, String report) {
        window.showStart(report);
        startWindow = window;
    }

    /**
     * Tells the operator what the server does while it starts, if the wizard was open before.
     *
     * @param key the key of the text in the messages of this package
     */
    public static void showStartStep(String key) {
        updateStartWindow(window -> window.showStep(FactionGeneratorMessages.get(key)));
    }

    /**
     * Tells the operator how the start of the server ended, if the wizard was open before.
     *
     * @param isRunning  {@code true} if players can connect now
     * @param serverPort the port for the players
     * @param dataPort   the port for the data
     */
    public static void finishStart(boolean isRunning, String serverPort, String dataPort) {
        updateStartWindow(window -> window.showResult(isRunning
              ? FactionGeneratorMessages.get("wizard.running", serverPort, dataPort)
              : FactionGeneratorMessages.get("wizard.notRunning"), isRunning));
    }

    private static void updateStartWindow(Consumer<ServerProgressWindow> change) {
        if (GraphicsEnvironment.isHeadless()) {
            return;
        }
        EventQueue.invokeLater(() -> {
            if (startWindow != null) {
                change.accept(startWindow);
            }
        });
    }

    /**
     * Opens the wizard if the server in the current folder has not been set up yet, and waits until it is closed. Call
     * this before the server reads any file. Without a screen there is no wizard, and the server starts with the files
     * that it has.
     *
     * @param arguments the command line of the server; {@code --no-wizard} skips the wizard
     *
     * @return {@code true} to start the server, {@code false} if the operator cancelled the wizard
     */
    public static boolean prepare(String... arguments) {
        Path server = Path.of("");
        if (!ServerWizard.isFreshStart(server)) {
            // a server needs no window; this must be set before anything asks for the screen
            System.setProperty("java.awt.headless", "true");
            return true;
        }
        if (List.of(arguments).contains(NO_WIZARD)) {
            System.setProperty("java.awt.headless", "true");
            LOGGER.info("New server: starting without the server creation wizard.");
            return true;
        }
        try {
            if (GraphicsEnvironment.isHeadless()) {
                LOGGER.info("New server: there is no screen for the server creation wizard. Starting with the files in the "
                      + "data folder.");
                return true;
            }
            LOGGER.info("New server: opening the server creation wizard. The option {} skips it.", NO_WIZARD);
            CompletableFuture<Boolean> isServerWanted = new CompletableFuture<>();
            ClientTheme.apply(ClientTheme.getTheme(WindowStyle.CONSOLE, WindowColor.STEEL, ClientTheme.DEFAULT_THEME));
            EventQueue.invokeLater(() -> {
                try {
                    new ServerWizardFrame(new ServerWizard(server), isServerWanted::complete).setVisible(true);
                } catch (Exception | AWTError exception) {
                    isServerWanted.completeExceptionally(exception);
                }
            });
            return isServerWanted.join();
        } catch (HeadlessException | AWTError | LinkageError exception) {
            // for example a Java without the libraries for windows
            LOGGER.warn(exception, "The server creation wizard cannot open a window. Starting with the files in the data "
                  + "folder. Use {} to skip the wizard.", NO_WIZARD);
            return true;
        }
    }
}
