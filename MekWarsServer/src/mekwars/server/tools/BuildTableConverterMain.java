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
package mekwars.server.tools;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.InvalidPathException;
import java.nio.file.Path;
import java.util.List;

import megamek.common.Configuration;

/**
 * Converts the build tables of a server to the syntax of MegaMek's random assignment tables. Runs in the folder of the
 * server, because it looks up the names of the units there.
 */
public final class BuildTableConverterMain {
    private static final Path DEFAULT_TABLES = Path.of("data", "buildtables");
    private static final Path DEFAULT_BACKUP = Path.of("data", "buildtables-old");

    private BuildTableConverterMain() {}

    /**
     * Starts the program.
     *
     * @param arguments the command line; {@code --help} lists what is possible
     */
    public static void main(String[] arguments) {
        // MegaMek's unit cache leaves threads behind that keep the program running
        System.exit(run(arguments));
    }

    /**
     * Runs the converter.
     *
     * @param arguments the command line
     *
     * @return the exit code: 0 if all went well, otherwise 1
     */
    static int run(String... arguments) {
        Path tables = DEFAULT_TABLES;
        Path backup = DEFAULT_BACKUP;
        boolean isDryRun = false;
        try {
            for (int index = 0; index < arguments.length; index++) {
                switch (arguments[index]) {
                    case "--help" -> {
                        System.out.println(FactionGeneratorMessages.get("buildTables.usage"));
                        return 0;
                    }
                    case "--check" -> isDryRun = true;
                    case "--tables" -> tables = getPath(arguments, ++index);
                    case "--backup" -> backup = getPath(arguments, ++index);
                    default -> throw new IllegalArgumentException(
                          FactionGeneratorMessages.get("error.argument", arguments[index]));
                }
            }
        } catch (IllegalArgumentException exception) {
            System.err.println(exception.getMessage());
            System.err.println(FactionGeneratorMessages.get("buildTables.usage"));
            return 1;
        }
        return convert(tables, backup, isDryRun);
    }

    private static int convert(Path tables, Path backup, boolean isDryRun) {
        List<Path> neededFolders = List.of(tables, Configuration.unitsDir().toPath());
        for (Path folder : neededFolders) {
            if (!Files.isDirectory(folder)) {
                System.err.println(FactionGeneratorMessages.get("buildTables.noFolder", folder.toAbsolutePath()));
                return 1;
            }
        }
        if (Files.exists(backup) && !isDryRun) {
            System.err.println(FactionGeneratorMessages.get("buildTables.backupExists", backup.toAbsolutePath()));
            return 1;
        }
        try {
            BuildTableConverter.Result result = new BuildTableConverter(tables, backup).convert(isDryRun);
            result.messages().forEach(System.out::println);
            System.out.println(FactionGeneratorMessages.get("buildTables.done",
                  result.converted(), result.alreadyConverted(), result.unchanged()));
            if (isDryRun) {
                System.out.println(FactionGeneratorMessages.get("buildTables.dryRun"));
            } else if (result.converted() > 0) {
                System.out.println(FactionGeneratorMessages.get("buildTables.backup", backup.toAbsolutePath()));
            }
            return (result.unchanged() == 0) ? 0 : 1;
        } catch (IOException exception) {
            System.err.println(FactionGeneratorMessages.get("error.failed", exception.toString()));
            return 1;
        }
    }

    private static Path getPath(String[] arguments, int index) {
        if (index >= arguments.length) {
            throw new IllegalArgumentException(
                  FactionGeneratorMessages.get("error.noValue", arguments[arguments.length - 1]));
        }
        try {
            return Path.of(arguments[index]);
        } catch (InvalidPathException exception) {
            throw new IllegalArgumentException(exception.getMessage(), exception);
        }
    }
}
