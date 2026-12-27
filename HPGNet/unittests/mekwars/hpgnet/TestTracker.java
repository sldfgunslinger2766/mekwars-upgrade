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

package mekwars.hpgnet;

import static org.mockito.Mockito.CALLS_REAL_METHODS;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.mock;

import java.io.File;
import java.lang.reflect.Field;
import java.nio.file.Path;
import java.util.Properties;
import java.util.TreeSet;
import java.util.Vector;

import org.mockito.ArgumentMatchers;

/** A tracker without its listener and purge threads, which saves into a folder of the test and writes no log. */
final class TestTracker {
    private TestTracker() {}

    static HPGNet in(Path folder) {
        HPGNet tracker = mock(HPGNet.class, CALLS_REAL_METHODS);
        Properties config = new Properties();
        config.setProperty("firstwarndays", "16");
        config.setProperty("lastwarndays", "23");
        config.setProperty("purgedays", "30");
        set(tracker, "config", config);
        set(tracker, "filepath", folder.toString() + File.separator);
        set(tracker, "subscribers", new TreeSet<HPGSubscriber>());
        set(tracker, "processingThreads", new Vector<HPGProcessingThread>());
        set(tracker, "purgingThreads", new Vector<HPGPurgeThread>());
        doNothing().when(tracker).addToLog(ArgumentMatchers.<String>any());
        return tracker;
    }

    private static void set(HPGNet tracker, String name, Object value) {
        try {
            Field field = HPGNet.class.getDeclaredField(name);
            field.setAccessible(true);
            field.set(tracker, value);
        } catch (ReflectiveOperationException ex) {
            throw new AssertionError(ex);
        }
    }

    static HPGSubscriber subscriber(HPGNet tracker, String name) {
        HPGSubscriber subscriber = new HPGSubscriber();
        subscriber.setTracker(tracker);
        subscriber.setName(name);
        subscriber.setLegacy(true);
        subscriber.update(0, 0, 0);
        return subscriber;
    }
}
