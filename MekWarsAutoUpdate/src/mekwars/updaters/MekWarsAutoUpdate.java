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

/*
 * MekWars - Copyright (C) 2006
 *
 * Original author - Torren (torren@users.sourceforge.net)
 *
 * This program is free software; you can redistribute it and/or modify it
 * under the terms of the GNU General Public License as published by the Free
 * Software Foundation; either version 2 of the License, or (at your option)
 * any later version.
 *
 * This program is distributed in the hope that it will be useful, but
 * WITHOUT ANY WARRANTY; without even the implied warranty of MERCHANTABILITY
 * or FITNESS FOR A PARTICULAR PURPOSE. See the GNU General Public License
 * for more details.
 */

/**
 *
 * @author Torren (Jason Tighe) 02.16.06
 *
 */

package mekwars.updaters;

import java.awt.GraphicsEnvironment;
import java.io.BufferedReader;
import java.io.File;
import java.io.FileOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.io.PrintStream;
import java.net.URISyntaxException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Objects;
import java.util.Properties;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.TimeoutException;
import javax.swing.JOptionPane;

import mekwars.connection.ConsoleDialog;
import mekwars.connection.KnownServers;
import mekwars.connection.SecureConnector;
import mekwars.connection.ServerQuestion;
import mekwars.connection.TrustedServer;
import mekwars.connection.UntrustedServerException;

/**
 * Compares the files of a client with those that its campaign server offers, and replaces the ones that differ if the
 * player agrees.
 * <p>
 * The start script of the client runs this every time with the argument {@code CHECK}, before the client starts. The
 * client runs it with {@code PLAYER} and its process ID if it has the wrong version; then the client is started again
 * afterwards. {@code DEDICATED} updates a dedicated host from the address in its setting {@code UPDATEURL} without
 * asking.
 * <p>
 * It has to run from a copy of its jar file, so that it can replace the original. It must not need any library, because
 * it replaces them too.
 */
public class MekWarsAutoUpdate {
    private static final System.Logger LOGGER = System.getLogger(MekWarsAutoUpdate.class.getName());
    private static final Path CONFIG_FILE = Path.of("data", "mwconfig.txt");
    private static final Path SERVER_DATA_FILE = Path.of("serverdata.dat");
    private static final Path LOG_FILE = Path.of("logs", "mekwarsautoupdate.log");
    private static final String DEFAULT_DATA_PORT = "4867";
    private static final int MINIMUM_URL_LENGTH = 8;
    private static final int CONNECT_TIMEOUT = 5_000;
    private static final long EXIT_TIMEOUT_SECONDS = 30;
    private static final double BYTES_PER_MEGABYTE = 1024.0 * 1024.0;

    private enum Mode { CHECK, PLAYER, DEDICATED }

    private final Properties config = new Properties();
    private final Mode mode;

    /**
     * Runs an update, and starts the program again if the mode asks for it.
     *
     * @param args the mode, and optionally the process ID of a program to wait for
     */
    public MekWarsAutoUpdate(String[] args) {
        mode = Mode.valueOf(args[0]);
        if (args.length > 1) {
            waitForExit(args[1]);
        }
        loadConfig(CONFIG_FILE);
        if (mode != Mode.DEDICATED) {
            DarkTheme.applyIfChosen(config);
        }
        // has the address of the server before the first start; the client moves it to its settings
        loadConfig(SERVER_DATA_FILE);

        boolean isWanted = runUpdate();
        if (isWanted && (mode != Mode.CHECK)) {
            restart();
        }
    }

    /**
     * @param args {@code CHECK}, {@code PLAYER} or {@code DEDICATED}; without arguments, a window asks what to do
     */
    public static void main(String[] args) {
        try {
            Files.createDirectories(LOG_FILE.getParent());
            PrintStream log = new PrintStream(new FileOutputStream(LOG_FILE.toFile()), true, StandardCharsets.UTF_8);
            System.setOut(log);
            System.setErr(log);
        } catch (IOException ex) {
            LOGGER.log(System.Logger.Level.WARNING, "Cannot write the log file " + LOG_FILE, ex);
        }

        try {
            if (args.length > 0) {
                new MekWarsAutoUpdate(args);
            } else {
                askForAction();
            }
        } catch (IOException | RuntimeException ex) {
            LOGGER.log(System.Logger.Level.ERROR, "The updater failed", ex);
        }
        // the threads of a window would keep this running
        System.exit(0);
    }

    private static void askForAction() throws IOException {
        Object[] options = { UpdateMessages.get("optionUpdate"), UpdateMessages.get("optionManifest") };
        Properties clientConfig = new Properties();
        if (Files.exists(CONFIG_FILE)) {
            try (InputStream in = Files.newInputStream(CONFIG_FILE)) {
                clientConfig.load(in);
            }
        }
        DarkTheme.applyIfChosen(clientConfig);
        JOptionPane pane = new JOptionPane(UpdateMessages.get("selectOption"), JOptionPane.QUESTION_MESSAGE,
              JOptionPane.DEFAULT_OPTION, null, options, options[0]);
        ConsoleDialog.show(pane, UpdateMessages.get("title"));
        if (options[0].equals(pane.getValue())) {
            new MekWarsAutoUpdate(new String[] { Mode.PLAYER.name() });
        } else if (options[1].equals(pane.getValue())) {
            VersionManifest.createListFile();
            ConsoleDialog.show(new JOptionPane(UpdateMessages.get("manifestCreated"), JOptionPane.INFORMATION_MESSAGE),
                  UpdateMessages.get("title"));
        }
    }

    /**
     * @return {@code false} if the player does not want the update
     */
    private boolean runUpdate() {
        String address = getRepositoryAddress();
        if (address.isEmpty()) {
            LOGGER.log(System.Logger.Level.INFO, "No server is set, so there is nothing to compare with");
            if (mode == Mode.PLAYER) {
                showMessage(UpdateMessages.get("noServer"), JOptionPane.WARNING_MESSAGE);
            }
            return true;
        }

        Repository repository;
        AutoUpdater updater = new AutoUpdater(".", null);
        Version version;
        VersionManifest manifest;
        List<FileInfo> changes;
        try {
            repository = new Repository(address, confirmServer());
            version = repository.getLatestVersion();
            manifest = version.getManifest();
            changes = manifest.getDiffInfos(updater);
        } catch (IOException | URISyntaxException | NumberFormatException ex) {
            // Servers of older versions do not offer updates. The client itself reports a server that is offline.
            LOGGER.log(System.Logger.Level.WARNING, "Cannot compare the files with " + address, ex);
            if (mode == Mode.PLAYER) {
                showMessage(UpdateMessages.get("noAnswer", address, ex.getMessage()), JOptionPane.WARNING_MESSAGE);
            }
            return true;
        }

        LOGGER.log(System.Logger.Level.INFO, "Version {0} of {1}: {2} files differ", version.getName(), address,
              changes.size());
        if (changes.isEmpty()) {
            if (mode == Mode.PLAYER) {
                showMessage(UpdateMessages.get("noChanges"), JOptionPane.INFORMATION_MESSAGE);
            }
        } else if (!isConfirmed(address, version, changes)) {
            LOGGER.log(System.Logger.Level.INFO, "The player does not want the update");
            return false;
        } else if (!installChanges(repository, version, manifest, changes)) {
            return true;
        }
        if (!manifest.isEmpty()) {
            storeUpdateKey(repository);
        }
        return true;
    }

    private boolean installChanges(Repository repository, Version version, VersionManifest manifest,
          List<FileInfo> changes) {
        SplashWindow splash = (mode == Mode.DEDICATED) ? null : new SplashWindow();
        try {
            AutoUpdater updater = new AutoUpdater(".", splash);
            updater.updateFiles(repository, version, changes);
            updater.cleanUpLocalFiles(manifest);
            return true;
        } catch (IOException ex) {
            LOGGER.log(System.Logger.Level.ERROR, "The update failed", ex);
            if (splash != null) {
                splash.dispose();
            }
            showMessage(UpdateMessages.get("failed", ex.toString()), JOptionPane.ERROR_MESSAGE);
            return false;
        } finally {
            if (splash != null) {
                splash.dispose();
            }
        }
    }

    private boolean isConfirmed(String address, Version version, List<FileInfo> changes) {
        if (mode == Mode.DEDICATED) {
            return true;
        }
        if (GraphicsEnvironment.isHeadless()) {
            return false;
        }
        double megabytes = changes.stream().mapToLong(FileInfo::getSize).sum() / BYTES_PER_MEGABYTE;
        String question = UpdateMessages.get("question", address, changes.size(), String.format("%.1f", megabytes),
              version.getName());
        JOptionPane pane = new JOptionPane(question, JOptionPane.QUESTION_MESSAGE, JOptionPane.YES_NO_OPTION);
        ConsoleDialog.show(pane, UpdateMessages.get("title"));
        return Objects.equals(pane.getValue(), JOptionPane.YES_OPTION);
    }

    private void showMessage(String message, int type) {
        if ((mode != Mode.DEDICATED) && !GraphicsEnvironment.isHeadless()) {
            ConsoleDialog.show(new JOptionPane(message, type), UpdateMessages.get("title"));
        }
    }

    /**
     * Makes sure that the campaign server is the one that the player trusts, before anything is loaded from it.
     *
     * @return the server, or {@code null} if updates come from a web server
     */
    private TrustedServer confirmServer() throws IOException {
        if (hasUpdateUrl()) {
            return null;
        }
        KnownServers knownServers = new KnownServers(KnownServers.DEFAULT_FILE);
        try {
            knownServers.importFrom(config);
        } catch (IllegalArgumentException ex) {
            LOGGER.log(System.Logger.Level.WARNING, "The setting SERVERCERTIFICATE or a port is not valid", ex);
        }
        return new SecureConnector(knownServers, MekWarsAutoUpdate::askAboutServer).confirm(
              config.getProperty("SERVERIP").trim(),
              Integer.parseInt(config.getProperty("DATAPORT", DEFAULT_DATA_PORT).trim()), CONNECT_TIMEOUT);
    }

    private static boolean askAboutServer(UntrustedServerException server) {
        return !GraphicsEnvironment.isHeadless() && ServerQuestion.ask(server);
    }

    private boolean hasUpdateUrl() {
        return config.getProperty("UPDATEURL", "").trim().length() >= MINIMUM_URL_LENGTH;
    }

    /**
     * @return the address in the setting {@code UPDATEURL}, or else that of the campaign server; empty if none is set
     */
    private String getRepositoryAddress() {
        if (hasUpdateUrl()) {
            return config.getProperty("UPDATEURL").trim();
        }
        String server = config.getProperty("SERVERIP", "").trim();
        // the campaign server only has files for clients
        if (server.isEmpty() || (mode == Mode.DEDICATED)) {
            return "";
        }
        boolean isIpv6 = server.contains(":") && !server.startsWith("[");
        return "https://" + (isIpv6 ? "[" + server + "]" : server) + ":"
                     + config.getProperty("DATAPORT", DEFAULT_DATA_PORT).trim();
    }

    /**
     * Stores the key that the operator has set with the command {@code forceupdate}. The server refuses clients without
     * it.
     */
    private void storeUpdateKey(Repository repository) {
        try (BufferedReader reader = repository.getCharFile("UpdateKey.txt")) {
            String key = reader.readLine();
            if ((key == null) || key.isBlank() || key.equals(config.getProperty("UPDATEKEY"))
                      || !Files.exists(CONFIG_FILE)) {
                return;
            }
            List<String> lines = new ArrayList<>(Files.readAllLines(CONFIG_FILE, StandardCharsets.ISO_8859_1));
            lines.removeIf(line -> normalizeKey(line).startsWith("UPDATEKEY="));
            lines.add("UPDATEKEY=" + key.replace("\\", "\\\\"));
            Files.write(CONFIG_FILE, lines, StandardCharsets.ISO_8859_1);
        } catch (IOException | URISyntaxException ex) {
            // web servers do not have it
            LOGGER.log(System.Logger.Level.INFO, "No update key: {0}", ex.toString());
        }
    }

    private void loadConfig(Path file) {
        if (!Files.exists(file)) {
            return;
        }
        Properties loaded = new Properties();
        try (InputStream in = Files.newInputStream(file)) {
            loaded.load(in);
        } catch (IOException | IllegalArgumentException ex) {
            LOGGER.log(System.Logger.Level.WARNING, "Cannot read the settings in " + file, ex);
        }
        loaded.forEach((key, value) -> config.setProperty(normalizeKey((String) key), (String) value));
    }

    /** The client writes its settings with underscores, but older versions did not. */
    private static String normalizeKey(String key) {
        return key.replace("_", "");
    }

    /** Waits for the program that started this one, because its files are in use until then. */
    private static void waitForExit(String processId) {
        try {
            ProcessHandle process = ProcessHandle.of(Long.parseLong(processId)).orElse(null);
            if (process != null) {
                process.onExit().get(EXIT_TIMEOUT_SECONDS, TimeUnit.SECONDS);
            }
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
        } catch (ExecutionException | TimeoutException | NumberFormatException ex) {
            LOGGER.log(System.Logger.Level.WARNING, "The program " + processId + " is still running", ex);
        }
    }

    private void restart() {
        boolean isWindows = File.separatorChar == '\\';
        String java = Path.of(System.getProperty("java.home"), "bin", "java").toString();
        List<String> command;
        if (mode == Mode.DEDICATED) {
            command = List.of(java, "-Xmx" + config.getProperty("DEDMEMORY", "1024") + "m",
                  "-Djava.awt.headless=true", "-jar", "MekWarsDed.jar");
        } else if (isWindows && Files.exists(Path.of("startClient.bat"))) {
            command = List.of("cmd", "/c", "start", "cmd", "/c", ".\\startClient.bat");
        } else if (!isWindows && Files.exists(Path.of("startClient.sh"))) {
            command = List.of("sh", "startClient.sh");
        } else {
            command = List.of(java, "-jar", "MekWarsClient.jar");
        }

        try {
            new ProcessBuilder(command)
                  .redirectOutput(ProcessBuilder.Redirect.DISCARD)
                  .redirectError(ProcessBuilder.Redirect.DISCARD)
                  .start();
        } catch (IOException ex) {
            LOGGER.log(System.Logger.Level.ERROR, "Cannot start the program again", ex);
        }
    }
}
