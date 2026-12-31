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
package mekwars.common.gui;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.awt.EventQueue;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.Timeout;

@Timeout(30)
class WindowThreadTest {
    @Test
    void otherThreadsDoNotWaitForTheWindow() throws Exception {
        CountDownLatch windowIsFree = new CountDownLatch(1);
        EventQueue.invokeLater(() -> await(windowIsFree));
        List<String> done = new ArrayList<>();

        // returns although the thread of the windows is busy
        WindowThread.run(() -> done.add("first " + EventQueue.isDispatchThread()));
        WindowThread.run(() -> done.add("second " + EventQueue.isDispatchThread()));
        assertTrue(done.isEmpty());

        windowIsFree.countDown();
        EventQueue.invokeAndWait(() -> {});
        assertEquals(List.of("first true", "second true"), done);
    }

    @Test
    void theThreadOfTheWindowsRunsTheWorkAtOnce() throws Exception {
        List<String> done = new ArrayList<>();
        EventQueue.invokeAndWait(() -> {
            WindowThread.run(() -> done.add("work"));
            done.add("after");
        });
        assertEquals(List.of("work", "after"), done);
    }

    private static void await(CountDownLatch latch) {
        try {
            assertTrue(latch.await(20, TimeUnit.SECONDS));
        } catch (InterruptedException ex) {
            Thread.currentThread().interrupt();
        }
    }
}
