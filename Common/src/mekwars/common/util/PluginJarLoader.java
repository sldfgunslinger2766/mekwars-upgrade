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

import java.io.File;
import java.net.MalformedURLException;
import java.net.URL;
import java.net.URLClassLoader;
import java.util.HashMap;
import java.util.Map;

/**
 * Provides class loaders for the optional plugin jars, such as {@code MekWarsAdmin.jar} and {@code MekWarsOpEditor.jar},
 * that are shipped separately from the client.
 * <p>
 * Each jar gets one loader, which is shared by all callers and stays open until the application exits. Do not close it:
 * plugin menus load their dialogs from the jar only when the user clicks an item, which fails once the loader is
 * closed.
 */
public final class PluginJarLoader {
    private static final Map<File, URLClassLoader> LOADERS = new HashMap<>();

    private PluginJarLoader() {}

    /**
     * Returns the shared class loader for a plugin jar, creating it on first use.
     *
     * @param jarFile the plugin jar, which callers should already have checked exists
     *
     * @return the class loader for that jar, which must not be closed
     *
     * @throws MalformedURLException if the jar's path cannot be converted to a URL
     */
    public static synchronized ClassLoader getLoader(File jarFile) throws MalformedURLException {
        File absoluteJarFile = jarFile.getAbsoluteFile();
        URLClassLoader loader = LOADERS.get(absoluteJarFile);
        if (loader == null) {
            loader = new URLClassLoader(new URL[] { absoluteJarFile.toURI().toURL() });
            LOADERS.put(absoluteJarFile, loader);
        }
        return loader;
    }
}
