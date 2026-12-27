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

package mekwars.common.campaign;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.StringTokenizer;

import mekwars.common.Unit;
import mekwars.common.campaign.pilot.Pilot;
import org.junit.jupiter.api.Test;

/** Tests the pilots that wait in the barracks, as the client reads them from the server. */
class CPersonalPilotQueuesTest {
    private final CPersonalPilotQueues queues = new CPersonalPilotQueues();

    @Test
    void theListOfTheServerReplacesAllQueues() {
        queues.addPilot(tokens(Unit.MEK + "|" + Unit.HEAVY + "|Old#0#4#5#0#0"));

        queues.fromString("1$Ann#10#3#4#0#2$0$0$0$" + "0$0$0$1$Bob#0#4#5#0#0$" + "0$1$Cid#0#4#5#0#0$0$0$");

        assertTrue(queues.getPilotQueue(Unit.MEK, Unit.HEAVY).isEmpty());
        Pilot ann = queues.getPilotQueue(Unit.MEK, Unit.LIGHT).getFirst();
        assertEquals("Ann", ann.getName());
        assertEquals(10, ann.getExperience());
        assertEquals(3, ann.getGunnery());
        assertEquals(4, ann.getPiloting());
        assertEquals(2, ann.getKills());
        assertEquals("Bob", queues.getPilotQueue(Unit.PROTOMEK, Unit.ASSAULT).getFirst().getName());
        assertEquals("Cid", queues.getPilotQueue(Unit.AERO, Unit.MEDIUM).getFirst().getName());
        assertEquals(3, queues.getAllPilots().size());
    }

    @Test
    void skillsAreReadWithTheirExtras() {
        queues.addPilot(tokens(Unit.MEK + "|0|Ann#0#4#5#2#1#Weapon Specialist#-1#WS#PPC#2#Dodge#1#DM#7"));

        Pilot pilot = queues.getPilotQueue(Unit.MEK, Unit.LIGHT).getFirst();

        assertEquals(2, pilot.getSkills().size());
        assertEquals("Weapon Specialist PPC, Dodge 1", pilot.getSkillString(false));
        assertEquals("WS,DM1", pilot.getSkillString(true));
        assertEquals("DM1", pilot.getSkillString(true, "Weapon Specialist"));
        assertEquals(7, pilot.getKills());
    }

    @Test
    void wrongRequestsDoNotChangeTheQueues() {
        queues.addPilot(tokens(Unit.AERO + "|" + Unit.LIGHT + "|Ann#0#4#5#0#0"));

        queues.addPilot(tokens(Unit.AERO + "|9|Bob#0#4#5#0#0"));
        queues.removePilot(tokens(Unit.AERO + "|0|5"));
        assertEquals(1, queues.getAllPilots().size());

        queues.removePilot(tokens(Unit.AERO + "|0|0"));
        assertFalse(queues.getAllPilots().stream().findAny().isPresent());
    }

    private StringTokenizer tokens(String text) {
        return new StringTokenizer(text, "|");
    }
}
