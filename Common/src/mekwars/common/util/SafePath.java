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

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.InvalidPathException;
import java.nio.file.Path;

/** Confines a caller- or server-supplied file name to one directory. */
public final class SafePath {
    private SafePath() {}

    /**
     * Resolves a relative name below a directory and rejects traversal and absolute paths.
     *
     * @param baseDirectory directory that must contain the result
     * @param relativeName caller-supplied relative name
     * @return the normalized path within {@code baseDirectory}
     * @throws IOException if the name is unsafe or the path cannot be resolved
     */
    public static Path resolveChild(Path baseDirectory, String relativeName) throws IOException {
        if ((relativeName == null) || relativeName.isBlank()) {
            throw new IOException("A file name is required");
        }

        Path name;
        try {
            name = Path.of(relativeName);
        } catch (InvalidPathException ex) {
            throw new IOException("The file name has characters that are not allowed", ex);
        }
        // On Windows, "C:file" and "\\file" are not absolute, but do not stay in the directory either.
        if (name.isAbsolute() || (name.getRoot() != null)) {
            throw new IOException("Absolute file names are not allowed");
        }

        Files.createDirectories(baseDirectory);
        Path base = baseDirectory.toAbsolutePath().normalize();
        Path resolved = base.resolve(name).normalize();
        if (!resolved.startsWith(base)) {
            throw new IOException("File name escapes the allowed directory");
        }
        return resolved;
    }
}
