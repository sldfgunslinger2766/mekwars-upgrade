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
package mekwars.server.campaign;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.ArrayList;
import java.util.List;
import java.util.Vector;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.Future;

import mekwars.common.Unit;
import mekwars.server.campaign.pilot.SPilot;
import org.junit.jupiter.api.Test;

/**
 * Tests that commands of several players can use the pilot queues of a faction at the same time.
 */
class PilotQueuesTest {
    private static final int THREAD_COUNT = 8;
    private static final int ROUNDS = 5_000;

    private final PilotQueues pilotQueues = new PilotQueues(new Vector<>(), new Vector<>(), new Vector<>());

    @Test
    void keepsAllPilotsWhenUsedByManyThreads() throws Exception {
        pilotQueues.loadPilot(Unit.MEK, new SPilot("First", 4, 5));

        List<Callable<Void>> tasks = new ArrayList<>();
        for (int i = 0; i < THREAD_COUNT; i++) {
            tasks.add(this::addReadAndRemovePilots);
        }

        try (ExecutorService executor = Executors.newFixedThreadPool(THREAD_COUNT)) {
            for (Future<Void> result : executor.invokeAll(tasks)) {
                // throws if the task failed
                result.get();
            }
        }

        assertEquals(1, pilotQueues.getQueueSize(Unit.MEK));
        assertEquals(1, pilotQueues.getPilotQueue(Unit.MEK).size());
    }

    @Test
    void changesToTheCopyDoNotChangeTheQueue() {
        pilotQueues.loadPilot(Unit.VEHICLE, new SPilot("First", 4, 5));

        pilotQueues.getPilotQueue(Unit.VEHICLE).clear();
        assertEquals(1, pilotQueues.getQueueSize(Unit.VEHICLE));

        pilotQueues.clearPilotQueue(Unit.VEHICLE);
        assertEquals(0, pilotQueues.getQueueSize(Unit.VEHICLE));
    }

    private Void addReadAndRemovePilots() {
        for (int round = 0; round < ROUNDS; round++) {
            pilotQueues.loadPilot(Unit.MEK, new SPilot("Pilot", 4, 5));
            for (SPilot pilot : pilotQueues.getPilotQueue(Unit.MEK)) {
                assertEquals(4, pilot.getGunnery());
            }
            pilotQueues.removePilot(Unit.MEK, 0);
        }
        return null;
    }
}
