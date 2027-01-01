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

package mekwars.common.campaign.clientutils;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotSame;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.CALLS_REAL_METHODS;
import static org.mockito.Mockito.mock;

import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;
import java.util.concurrent.atomic.AtomicReference;

import org.junit.jupiter.api.Test;

/** Tests the restart of a host after a pause. */
class PlannedRestartTest {
    private final GameHost host = mock(GameHost.class, CALLS_REAL_METHODS);

    @Test
    void restartHappensInAnotherThreadWithoutTheLockOfTheCaller() throws InterruptedException {
        CountDownLatch restarted = new CountDownLatch(1);
        AtomicReference<Thread> thread = new AtomicReference<>();
        AtomicBoolean hasLock = new AtomicBoolean(true);
        synchronized (host) {
            host.planRestart(() -> {
                thread.set(Thread.currentThread());
                hasLock.set(Thread.holdsLock(host));
                restarted.countDown();
            }, 1);
            assertTrue(restarted.await(10, TimeUnit.SECONDS));
        }
        assertNotSame(Thread.currentThread(), thread.get());
        assertFalse(hasLock.get());
    }

    @Test
    void hostTakesCommandsAgainIfTheRestartFails() throws InterruptedException {
        CountDownLatch failure = new CountDownLatch(1);
        assertFalse(host.isRestartPlanned());
        host.planRestart(() -> {
            try {
                failure.await();
            } catch (InterruptedException ex) {
                Thread.currentThread().interrupt();
            }
        }, 1);
        assertTrue(host.isRestartPlanned());
        AtomicBoolean isSecondStarted = new AtomicBoolean();
        host.planRestart(() -> isSecondStarted.set(true), 1);
        Thread.sleep(100);
        assertFalse(isSecondStarted.get(), "only one restart at a time");

        failure.countDown();
        long end = System.nanoTime() + TimeUnit.SECONDS.toNanos(10);
        while (host.isRestartPlanned() && (System.nanoTime() < end)) {
            Thread.sleep(5);
        }
        assertFalse(host.isRestartPlanned());
    }
}
