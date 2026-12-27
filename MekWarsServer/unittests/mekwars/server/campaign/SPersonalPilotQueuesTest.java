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
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;

import mekwars.common.Unit;
import mekwars.common.campaign.pilot.Pilot;
import mekwars.server.campaign.pilot.SPilot;
import mekwars.server.campaign.pilot.SPilotSkills;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

/** Tests the pilots that a player keeps without a unit. */
class SPersonalPilotQueuesTest {
    private TestCampaign campaign;
    private final SPersonalPilotQueues queues = new SPersonalPilotQueues();

    @BeforeEach
    void setUp() {
        campaign = new TestCampaign();
        campaign.set("MaxAllowedPilotsInQueueToBuyFromHouse", 2);
        SPilotSkills.initializePilotSkills();
    }

    @AfterEach
    void tearDown() {
        campaign.close();
    }

    private static List<String> names(SPersonalPilotQueues queues, int type, int weight) {
        return queues.getPilotQueue(type, weight).stream().map(Pilot::getName).toList();
    }

    @ParameterizedTest
    @CsvSource({"" + Unit.MEK, "" + Unit.PROTOMEK, "" + Unit.AERO})
    void pilotsAreKeptByTypeAndWeightInOrderOfArrival(int type) {
        queues.addPilot(new SPilot("First", 4, 5), type, Unit.HEAVY);
        queues.addPilot(new SPilot("Second", 3, 4), type, Unit.HEAVY);

        assertEquals(List.of("First", "Second"), names(queues, type, Unit.HEAVY));
        assertTrue(queues.getPilotQueue(type, Unit.LIGHT).isEmpty());
        assertEquals("First", queues.getPilot(type, Unit.HEAVY, 0).getName());
        assertEquals(List.of("Second"), names(queues, type, Unit.HEAVY));
    }

    @Test
    void vacantSeatIsNoPilot() {
        queues.addPilot(new SPilot("Vacant", 99, 99), Unit.MEK, Unit.LIGHT);

        assertTrue(queues.getPilotQueue(Unit.MEK, Unit.LIGHT).isEmpty());
    }

    @ParameterizedTest
    @CsvSource({"-1", "1"})
    void takingAPilotWhoIsNotThereGivesNone(int position) {
        queues.addPilot(new SPilot("Only", 4, 5), Unit.MEK, Unit.LIGHT);

        assertNull(queues.getPilot(Unit.MEK, Unit.LIGHT, position));
        assertEquals(1, queues.getPilotQueue(Unit.MEK, Unit.LIGHT).size());
    }

    @Test
    void savedQueuesCanBeReadAgain() {
        queues.addPilot(new SPilot("Walker", 3, 4), Unit.MEK, Unit.ASSAULT);
        queues.addPilot(new SPilot("Proto", 2, 5), Unit.PROTOMEK, Unit.LIGHT);
        queues.addPilot(new SPilot("Flyer", 4, 6), Unit.AERO, Unit.MEDIUM);
        SPersonalPilotQueues loaded = new SPersonalPilotQueues();

        loaded.fromString(queues.toString(false), "$");

        assertEquals(List.of("Walker"), names(loaded, Unit.MEK, Unit.ASSAULT));
        assertEquals(List.of("Proto"), names(loaded, Unit.PROTOMEK, Unit.LIGHT));
        assertEquals(List.of("Flyer"), names(loaded, Unit.AERO, Unit.MEDIUM));
        assertEquals(3, loaded.getPilotQueue(Unit.MEK, Unit.ASSAULT).getFirst().getGunnery());
        assertEquals(6, loaded.getPilotQueue(Unit.AERO, Unit.MEDIUM).getFirst().getPiloting());
    }

    @ParameterizedTest
    @CsvSource({"" + Unit.MEK, "" + Unit.PROTOMEK, "" + Unit.AERO})
    void loadingRemovesPilotsAboveTheLimit(int type) {
        for (String name : new String[] {"A", "B", "C", "D"}) {
            queues.addPilot(new SPilot(name, 4, 5), type, Unit.LIGHT);
        }
        SPersonalPilotQueues loaded = new SPersonalPilotQueues();

        loaded.fromString(queues.toString(false), "$");

        // the random number is 0, so the oldest go first
        assertEquals(List.of("C", "D"), names(loaded, type, Unit.LIGHT));
    }

    @ParameterizedTest
    @CsvSource({"2, 0", "3, 1"})
    void playerIsWarnedAboveTheLimit(int pilots, int warnings) {
        for (int i = 0; i < pilots; i++) {
            queues.addPilot(new SPilot("Pilot " + i, 4, 5), Unit.MEK, Unit.LIGHT);
        }
        queues.checkQueueAndWarn("Kai", Unit.MEK, Unit.LIGHT);

        assertEquals(warnings, campaign.messages().size());
    }

    @Test
    void flushedQueuesAreEmptyAndCanBeUsedAgain() {
        queues.addPilot(new SPilot("Old", 4, 5), Unit.AERO, Unit.LIGHT);

        queues.flushQueue();
        assertTrue(queues.getPilotQueue(Unit.AERO, Unit.LIGHT).isEmpty());
        queues.addPilot(new SPilot("New", 4, 5), Unit.AERO, Unit.LIGHT);

        assertEquals(List.of("New"), names(queues, Unit.AERO, Unit.LIGHT));
    }
}
