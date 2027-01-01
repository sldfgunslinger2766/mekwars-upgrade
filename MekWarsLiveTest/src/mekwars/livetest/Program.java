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
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.concurrent.TimeUnit;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** An installed program that was started with its start script, and a log of what it does. */
final class Program {
    private static final boolean IS_WINDOWS = System.getProperty("os.name").startsWith("Windows");
    private static final int SECONDS_TO_END = 20;
    private static final int PAUSE = 250;

    private final String name;
    private final Process process;
    private final Path log;
    private final Path commands;
    private int position = 0;

    /**
     * Starts a program.
     *
     * @param name        its name in messages
     * @param folder      the installed folder
     * @param script      the start script, without its ending
     * @param arguments   the arguments of the script
     * @param environment additional environment variables
     * @param output      the file for the output of the program
     * @param log         the file to wait for messages in; can be the same as {@code output}
     * @param commands    the file for commands, or {@code null}
     *
     * @throws IOException if the script does not start
     */
    Program(String name, Path folder, String script, List<String> arguments, Map<String, String> environment,
          Path output, Path log, Path commands) throws IOException {
        this(name, List.of(), folder, script, arguments, environment, output, log, commands);
    }

    /**
     * The same, with a command that runs the script.
     *
     * @param runner the command, or an empty list
     */
    Program(String name, List<String> runner, Path folder, String script, List<String> arguments,
          Map<String, String> environment, Path output, Path log, Path commands) throws IOException {
        this.name = name;
        this.log = log;
        this.commands = commands;
        List<String> command = new ArrayList<>(runner);
        command.addAll(IS_WINDOWS
                             ? List.of("cmd", "/c", folder.resolve(script + ".bat").toString())
                             : List.of("sh", folder.resolve(script + ".sh").toString()));
        command.addAll(arguments);
        ProcessBuilder builder = new ProcessBuilder(command)
                                       .redirectErrorStream(true)
                                       .redirectOutput(output.toFile())
                                       // "pause" at the end of a script for Windows would wait forever
                                       .redirectInput(ProcessBuilder.Redirect.from(emptyFile(output).toFile()));
        builder.environment().putAll(environment);
        process = builder.start();
    }

    private static Path emptyFile(Path output) throws IOException {
        return Files.write(output.resolveSibling("empty.txt"), new byte[0]);
    }

    /** Gives a command to the player in this client. */
    void send(String command) throws IOException {
        Files.writeString(commands, command + '\n', StandardCharsets.UTF_8, java.nio.file.StandardOpenOption.CREATE,
              java.nio.file.StandardOpenOption.APPEND);
    }

    /** Ignores everything that is in the log so far. */
    void skipLog() throws IOException {
        position = readLog().length();
    }

    /**
     * Waits for a message that comes after the last one that was waited for.
     *
     * @param pattern a regular expression
     * @param seconds how long to wait
     *
     * @return the first match
     *
     * @throws IOException if the message does not come, or the program ends
     */
    Matcher waitFor(String pattern, int seconds) throws IOException, InterruptedException {
        long end = System.nanoTime() + TimeUnit.SECONDS.toNanos(seconds);
        Pattern compiled = Pattern.compile(pattern);
        while (true) {
            boolean isRunning = process.isAlive();
            String text = readLog();
            Matcher matcher = compiled.matcher(text);
            if (matcher.find(Math.min(position, text.length()))) {
                position = matcher.end();
                return matcher;
            }
            if (!isRunning) {
                throw new IOException(name + " has ended, while waiting for: " + pattern);
            }
            if (System.nanoTime() > end) {
                throw new IOException(name + " did not report within " + seconds + " seconds: " + pattern);
            }
            Thread.sleep(PAUSE);
        }
    }

    /**
     * Waits for a message anywhere in the log. This does not change what {@link #waitFor} finds next.
     *
     * @param text    the message, or a part of it
     * @param seconds how long to wait
     *
     * @throws IOException if the message does not come
     */
    void waitForText(String text, int seconds) throws IOException, InterruptedException {
        long end = System.nanoTime() + TimeUnit.SECONDS.toNanos(seconds);
        while (!readLog().contains(text)) {
            if (System.nanoTime() > end) {
                throw new IOException(name + " did not report within " + seconds + " seconds: " + text);
            }
            Thread.sleep(PAUSE);
        }
    }

    String readLog() throws IOException {
        return Files.exists(log) ? new String(Files.readAllBytes(log), StandardCharsets.UTF_8) : "";
    }

    boolean isRunning() {
        return process.isAlive();
    }

    /** Waits until the program has ended by itself. */
    boolean waitForEnd(int seconds) throws InterruptedException {
        return process.waitFor(seconds, TimeUnit.SECONDS);
    }

    /** Ends the program and everything that it has started. */
    void stop() throws InterruptedException {
        List<ProcessHandle> processes = new ArrayList<>(process.descendants().toList());
        processes.add(process.toHandle());
        processes.forEach(ProcessHandle::destroy);
        if (!process.waitFor(SECONDS_TO_END, TimeUnit.SECONDS)) {
            processes.forEach(ProcessHandle::destroyForcibly);
        }
    }
}
