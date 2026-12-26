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

package mekwars.server.campaign.bot;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.DirectoryStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.TimeUnit;

import megamek.logging.MMLogger;
import mekwars.common.campaign.bot.BotBattleSettings;

/**
 * Starts the hosts in containers, with Docker or Podman. A container has only the plain Java image; the program and the
 * data are those of the server, which it can read but not change.
 */
class ContainerBotHostLauncher implements BotHostLauncher {
    private static final MMLogger LOGGER = MMLogger.create(ContainerBotHostLauncher.class);

    /** The image with the Java that the programs also have in their runtime folder; see java-runtimes.gradle */
    static final String IMAGE = "docker.io/library/eclipse-temurin:21.0.13.1_2-jre";
    /** The name under which a container finds the computer that it runs on */
    private static final String SERVER_COMPUTER = "host.docker.internal";
    private static final String PROGRAM_FOLDER = "/mekwars";
    private static final String BATTLE_FOLDER = "/battle";
    /** What Java needs in addition to the memory for its objects, in MB */
    private static final int ADDITIONAL_MEMORY = 768;
    private static final int UNPRIVILEGED_USER = 1000;
    private static final int COMMAND_SECONDS = 20;

    private final Path serverFolder;
    private final String command;

    /**
     * @param serverFolder the folder of the campaign server
     * @param command      {@code docker} or {@code podman}
     */
    ContainerBotHostLauncher(Path serverFolder, String command) {
        this.serverFolder = serverFolder.toAbsolutePath().normalize();
        this.command = command;
    }

    /**
     * @return {@code true} if Linux containers can be started
     */
    boolean isAvailable() {
        try {
            Process process = new ProcessBuilder(command, "info", "--format", "{{json .}}")
                                    .redirectError(ProcessBuilder.Redirect.DISCARD)
                                    .start();
            process.getOutputStream().close();
            // waits for the end of the output, so a program that hangs has to be stopped from outside
            process.onExit().orTimeout(COMMAND_SECONDS, TimeUnit.SECONDS).whenComplete((ended, problem) -> {
                if (problem != null) {
                    process.destroyForcibly();
                }
            });
            String output = new String(process.getInputStream().readAllBytes(), StandardCharsets.UTF_8);
            boolean isLinux = output.replace(" ", "").toLowerCase().contains("\"ostype\":\"linux\"")
                                    || output.replace(" ", "").toLowerCase().contains("\"os\":\"linux\"");
            return (process.waitFor() == 0) && isLinux;
        } catch (IOException exception) {
            // the program is not installed
            return false;
        } catch (InterruptedException exception) {
            Thread.currentThread().interrupt();
            return false;
        }
    }

    /** Starts to load the image and does not wait for it. */
    void loadImage() {
        try {
            new ProcessBuilder(command, "pull", "--quiet", IMAGE)
                  .redirectOutput(ProcessBuilder.Redirect.DISCARD)
                  .redirectError(ProcessBuilder.Redirect.DISCARD)
                  .start();
        } catch (IOException exception) {
            LOGGER.error(exception, "Unable to load the image {}", IMAGE);
        }
    }

    @Override
    public String getServerAddress(String listeningAddress) {
        return listeningAddress.isEmpty() ? SERVER_COMPUTER : listeningAddress;
    }

    @Override
    public Process start(BotBattleSettings battle, Path folder, int memory) throws IOException {
        // on Windows the containers have a user of their own, who can write everywhere
        String user = UNPRIVILEGED_USER + ":" + UNPRIVILEGED_USER;
        if (folder.getFileSystem().supportedFileAttributeViews().contains("unix")) {
            int owner = (Integer) Files.getAttribute(folder, "unix:uid");
            if (owner == 0) {
                changeOwner(folder);
            } else {
                user = owner + ":" + Files.getAttribute(folder, "unix:gid");
            }
        }
        return new ProcessBuilder(getCommand(battle, folder, memory, user))
                     .redirectErrorStream(true)
                     .redirectOutput(folder.resolve("logs").resolve("start.log").toFile())
                     .start();
    }

    /** Gives the folder to the user of the container, if the server runs as root. */
    private static void changeOwner(Path path) throws IOException {
        Files.setAttribute(path, "unix:uid", UNPRIVILEGED_USER);
        Files.setAttribute(path, "unix:gid", UNPRIVILEGED_USER);
        if (Files.isDirectory(path)) {
            try (DirectoryStream<Path> children = Files.newDirectoryStream(path)) {
                for (Path child : children) {
                    changeOwner(child);
                }
            }
        }
    }

    /**
     * @param battle the battle
     * @param folder its folder
     * @param memory the memory for the objects of Java, in MB
     * @param user   the user and group in the container
     *
     * @return the command that runs a host in a container until the battle ends
     */
    List<String> getCommand(BotBattleSettings battle, Path folder, int memory, String user) {
        String port = Integer.toString(battle.gamePort());
        List<String> arguments = new ArrayList<>(List.of(command, "run", "--rm",
              "--name", getContainerName(battle),
              "--user", user,
              "--cap-drop", "ALL",
              "--security-opt", "no-new-privileges",
              "--read-only",
              "--tmpfs", "/tmp",
              "--pids-limit", "512",
              "--memory", (memory + ADDITIONAL_MEMORY) + "m",
              "--add-host", SERVER_COMPUTER + ":host-gateway",
              "--publish", port + ":" + port,
              "--workdir", BATTLE_FOLDER));
        addMount(arguments, folder, BATTLE_FOLDER, false);
        addMount(arguments, serverFolder.resolve(HOST_JAR), PROGRAM_FOLDER + "/" + HOST_JAR, true);
        addMount(arguments, serverFolder.resolve("MegaMek.jar"), PROGRAM_FOLDER + "/MegaMek.jar", true);
        addMount(arguments, serverFolder.resolve("lib"), PROGRAM_FOLDER + "/lib", true);
        for (String name : BattleFolder.SHARED_DATA) {
            Path data = serverFolder.resolve("data").resolve(name);
            if (Files.isDirectory(data)) {
                addMount(arguments, data, BATTLE_FOLDER + "/data/" + name, true);
            }
        }
        arguments.addAll(List.of(IMAGE,
              "java",
              "-Xmx" + memory + "m",
              "-XX:-UseBASE64Intrinsics",
              "-Djava.awt.headless=true",
              // the user has no home folder in the container
              "-Duser.home=" + BATTLE_FOLDER,
              "-jar",
              PROGRAM_FOLDER + "/" + HOST_JAR,
              BotBattleSettings.OPTION,
              BotBattleSettings.FILE_NAME));
        return arguments;
    }

    private static void addMount(List<String> arguments, Path source, String target, boolean isReadOnly) {
        arguments.add("--mount");
        arguments.add("type=bind,source=" + source.toAbsolutePath().normalize() + ",target=" + target
                            + (isReadOnly ? ",readonly" : ""));
    }

    /** The server can run twice on a computer, but not with the same ports. */
    private static String getContainerName(BotBattleSettings battle) {
        return "mekwars-bot-" + battle.serverPort() + "-" + battle.gamePort();
    }

    @Override
    public void stop(BotBattleSettings battle, Process process) {
        // the end of the program that started a container does not end the container
        try {
            Process kill = new ProcessBuilder(command, "kill", getContainerName(battle))
                                 .redirectOutput(ProcessBuilder.Redirect.DISCARD)
                                 .redirectError(ProcessBuilder.Redirect.DISCARD)
                                 .start();
            if (!kill.waitFor(COMMAND_SECONDS, TimeUnit.SECONDS)) {
                kill.destroyForcibly();
            }
        } catch (IOException exception) {
            LOGGER.error(exception, "Unable to stop the container {}", getContainerName(battle));
        } catch (InterruptedException exception) {
            Thread.currentThread().interrupt();
        }
        process.destroyForcibly();
    }
}
