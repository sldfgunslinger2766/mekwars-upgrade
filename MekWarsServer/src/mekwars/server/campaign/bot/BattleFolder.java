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

import java.io.File;
import java.io.IOException;
import java.nio.file.DirectoryStream;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.NoSuchFileException;
import java.nio.file.Path;
import java.nio.file.attribute.BasicFileAttributes;
import java.util.List;

/**
 * Makes and deletes the folders in which the hosts of the bots run. A host needs hundreds of MB of unit files and
 * boards, but only reads them, so its folder has links to those of the server.
 */
final class BattleFolder {
    /**
     * The parts of the data folder that a host needs. It must not see anything else of it, such as passwords and
     * settings of the server.
     */
    static final List<String> SHARED_DATA = List.of("boards", "forcegenerator", "mapgen", "mapsetup", "mekfiles",
          "names", "rat", "terrainconditionsodds", "universe");

    private static final String DATA = "data";
    private static final String SETTINGS = "mmconf";

    private BattleFolder() {}

    /**
     * Makes the folder of a battle, with its own copy of the settings of MegaMek. The host changes these.
     *
     * @param folder the new folder
     * @param server the folder of the campaign server
     *
     * @throws IOException if a file cannot be written
     */
    static void create(Path folder, Path server) throws IOException {
        Files.createDirectories(folder.resolve(DATA));
        Files.createDirectories(folder.resolve("logs"));
        Files.createDirectories(folder.resolve("savegames"));
        copy(server.resolve(SETTINGS), folder.resolve(SETTINGS));
    }

    /**
     * Links the shared data into the folder of a battle.
     *
     * @param folder the folder of the battle
     * @param server the folder of the campaign server
     *
     * @throws IOException if a link cannot be made
     */
    static void linkData(Path folder, Path server) throws IOException {
        for (String name : SHARED_DATA) {
            Path target = server.resolve(DATA).resolve(name).toAbsolutePath();
            if (Files.isDirectory(target)) {
                link(folder.resolve(DATA).resolve(name).toAbsolutePath(), target);
            }
        }
    }

    private static void link(Path link, Path target) throws IOException {
        if (File.separatorChar != '\\') {
            Files.createSymbolicLink(link, target);
            return;
        }
        // Windows allows symbolic links only to administrators, but junctions to everybody
        Path commandLine = Path.of(System.getenv("SystemRoot"), "System32", "cmd.exe");
        Process process = new ProcessBuilder(commandLine.toString(), "/c", "mklink", "/J", link.toString(),
              target.toString())
              .redirectErrorStream(true)
              .redirectOutput(ProcessBuilder.Redirect.DISCARD)
              .start();
        try {
            if (process.waitFor() != 0) {
                throw new IOException("Unable to link " + link + " to " + target);
            }
        } catch (InterruptedException exception) {
            Thread.currentThread().interrupt();
            throw new IOException("Interrupted while linking " + link, exception);
        }
    }

    private static void copy(Path source, Path target) throws IOException {
        if (!Files.isDirectory(source)) {
            Files.copy(source, target);
            return;
        }
        Files.createDirectories(target);
        try (DirectoryStream<Path> children = Files.newDirectoryStream(source)) {
            for (Path child : children) {
                copy(child, target.resolve(child.getFileName().toString()));
            }
        }
    }

    /**
     * Deletes a file or a folder with its contents. Links are removed, but what they lead to is not touched.
     *
     * @param path the file or folder; may be missing
     *
     * @throws IOException if something cannot be deleted
     */
    static void delete(Path path) throws IOException {
        BasicFileAttributes attributes;
        try {
            attributes = Files.readAttributes(path, BasicFileAttributes.class, LinkOption.NOFOLLOW_LINKS);
        } catch (NoSuchFileException exception) {
            return;
        }
        // Java reports a junction as a directory that is also something else
        boolean isLink = attributes.isSymbolicLink() || attributes.isOther();
        if (attributes.isDirectory() && !isLink) {
            try (DirectoryStream<Path> children = Files.newDirectoryStream(path)) {
                for (Path child : children) {
                    delete(child);
                }
            }
        }
        Files.delete(path);
    }
}
