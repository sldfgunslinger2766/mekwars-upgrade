/*
 * Copyright (C) 2027 The MegaMek Team. All Rights Reserved.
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
package mekwars.server.campaign.commands;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyBoolean;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.nullable;
import static org.mockito.Mockito.CALLS_REAL_METHODS;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Vector;

import megamek.common.units.BipedMek;
import megamek.common.units.Entity;
import mekwars.common.CampaignData;
import mekwars.common.Unit;
import mekwars.common.chaos.StartForceState;
import mekwars.common.util.UnitFileNames;
import mekwars.server.campaign.PilotQueues;
import mekwars.server.campaign.SUnit;
import mekwars.server.campaign.chaos.PlayerPoints;
import mekwars.server.campaign.chaos.StartForce;
import mekwars.server.campaign.commands.admin.AdminResetStartForceCommand;
import mekwars.server.campaign.pilot.SPilot;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.MockedStatic;

/** Tests how a player chooses the force for the start of the Chaos Campaign. */
class StartForceCommandsTest extends CommandTestBase {
    /** The build tables of two factions that only this test uses. */
    private static final Path OWN_TABLE = Path.of("data", "buildtables", "standard", "StartForceTest_Heavy.txt");
    private static final Path OTHER_TABLE = Path.of("data", "buildtables", "standard", "StartForceOther_Heavy.txt");

    private final PlayerPoints points = new PlayerPoints();
    private final Vector<SUnit> hangar = new Vector<>();
    private StartForceState state = StartForceState.open();
    private int lastId = 0;

    @BeforeEach
    void openTheChoice() throws IOException {
        campaign.set("CampaignSystem", "ChaosCampaign").set("AllowPersonalPilotQueues", true).set("NewbieHouseName", "Training");
        when(davion.getName()).thenReturn("StartForceTest");
        when(kurita.getName()).thenReturn("StartForceOther");
        PilotQueues queues = mock(PilotQueues.class);
        when(davion.getPilotQueues()).thenReturn(queues);
        when(queues.createPilot(anyInt(), anyInt()))
              .thenAnswer(call -> new SPilot("Ann", call.getArgument(0), call.getArgument(1)));
        CampaignData data = mock(CampaignData.class);
        when(data.getAllHouses()).thenReturn(List.of(davion, kurita));
        doReturn(data).when(campaign.main()).getData();
        when(hanse.getPoints()).thenReturn(points);
        when(hanse.getUnits()).thenReturn(hangar);
        when(hanse.getStartForce()).thenAnswer(call -> state);
        doAnswer(call -> state = call.getArgument(0)).when(hanse).setStartForce(any());
        doAnswer(call -> hangar.add(call.getArgument(0))).when(hanse).addUnit(any(), anyBoolean());
        doAnswer(call -> hangar.removeIf(unit -> unit.getId() == call.<Integer>getArgument(0))).when(hanse)
              .removeUnit(anyInt(), anyBoolean());
        when(hanse.getUnit(anyInt())).thenAnswer(call -> hangar.stream()
                                                               .filter(unit -> unit.getId() == call.<Integer>getArgument(0))
                                                               .findFirst().orElse(null));
        Files.createDirectories(OWN_TABLE.getParent());
        Files.writeString(OWN_TABLE, "1 Orion.mtf\n1 StartForceTest\n");
        Files.writeString(OTHER_TABLE, "1 Dragon.mtf\n");
    }

    @AfterEach
    void deleteTables() throws IOException {
        Files.deleteIfExists(OWN_TABLE);
        Files.deleteIfExists(OTHER_TABLE);
    }

    private SUnit createUnit(String fileName) {
        lastId++;
        Entity entity = new BipedMek();
        entity.setChassis(fileName);
        entity.setModel("");
        entity.setWeight(65);
        SUnit unit = mock(SUnit.class);
        when(unit.getId()).thenReturn(lastId);
        when(unit.getUnitFilename()).thenReturn(fileName);
        when(unit.getModelName()).thenReturn(fileName);
        when(unit.getWeightClass()).thenReturn(Unit.HEAVY);
        when(unit.getEntity()).thenReturn(entity);
        return unit;
    }

    private void take(String arguments) {
        try (MockedStatic<SUnit> units = mockStatic(SUnit.class, CALLS_REAL_METHODS);
              MockedStatic<UnitFileNames> names = mockStatic(UnitFileNames.class)) {
            units.when(() -> SUnit.create(anyString(), anyString(), anyInt(), anyInt(), any(), nullable(String.class)))
                  .thenAnswer(call -> createUnit(call.getArgument(0)));
            names.when(() -> UnitFileNames.toFileName(anyString())).thenAnswer(call -> call.getArgument(0));
            send(new FreeBuildCreateUnitCommand(), arguments, hanse);
        }
    }

    @Test
    void aUnitComesWithItsCrew() {
        take("Orion.mtf#2#StartForceTest");

        assertEquals(1, hangar.size());
        verify(hangar.getFirst()).setPilot(org.mockito.ArgumentMatchers.argThat(
              pilot -> (pilot.getGunnery() == 3) && (pilot.getPiloting() == 4)));
        verify(hanse, never()).addMekToken(anyInt());
        assertMessage("PL|SSF|open:");
    }

    @Test
    void limitsAreKept() {
        campaign.set("StartForceUnits", "2, 2").set("StartForceSameVariant", "1, 1");
        take("Orion.mtf#2");
        take("Orion.mtf#2");
        assertMessage("Units of the same variant: 2 of at most 1");

        campaign.set("StartForceSameVariant", "-1, -1");
        take("Orion.mtf#2");
        take("Orion.mtf#2");
        assertMessage("Units: 3 of at most 2");
        assertEquals(2, hangar.size());
    }

    @Test
    void unitsOfOtherFactionsNeedTheSetting() {
        take("Dragon.mtf#2#StartForceOther");
        assertMessage("Units of other factions: 1 of at most 0");
        take("Dragon.mtf#2");
        take("Dragon.mtf#2#../StartForceOther");
        assertTrue(hangar.isEmpty());

        campaign.set("StartForceOtherTables", "1, 0");
        take("Dragon.mtf#2#StartForceOther");
        int dragon = hangar.getFirst().getId();
        assertEquals("open:" + dragon, state.toText());

        send(new SolDeleteUnitCommand(), String.valueOf(dragon), hanse);
        assertTrue(hangar.isEmpty());
        assertEquals("open:", state.toText());
    }

    @Test
    void theChoiceEndsWithACompleteForce() {
        campaign.set("StartForceLeastInnerSphere", "0, 0, 2, 0");
        send(new StartForceCommand(), "ready", hanse);
        assertMessage("has no units");
        // BipedMek counts its weight class from the tons of the entity
        take("Orion.mtf#2");
        send(new StartForceCommand(), "ready", hanse);
        assertMessage("Heavy units needed: 1 of at least 2");
        assertTrue(state.isOpen());

        take("Orion.mtf#2");
        send(new StartForceCommand(), "ready", hanse);

        assertFalse(state.isOpen());
        assertMessage("PL|SSF|closed:");
        take("Orion.mtf#2");
        assertEquals(2, hangar.size());
    }

    /** Free units and pilots must not become points or units of others. */
    @Test
    void nobodyFightsOrTradesBeforeThat() {
        for (String command : List.of("activate", "attack", "scrap", "transferunit", "donate", "exchangepilotinunit", "defect",
              "promotepilot", "exchangepoints")) {
            assertTrue(StartForce.getRefusal(command, "Hanse").isPresent(), command);
        }
        for (String command : List.of("solcreateunit", "soldeleteunit", "startforce", "createarmy", "mail")) {
            assertTrue(StartForce.getRefusal(command, "Hanse").isEmpty(), command);
        }

        state = StartForceState.CLOSED;
        assertTrue(StartForce.getRefusal("scrap", "Hanse").isEmpty());
        state = StartForceState.open();
        campaign.set("CampaignSystem", "Classic");
        assertTrue(StartForce.getRefusal("scrap", "Hanse").isEmpty());
    }

    @Test
    void theStaffOpensTheChoiceAgain() {
        state = StartForceState.CLOSED;
        points.getWarchestPoints(1000);
        points.addWarchestPoints(-700, 1000);
        points.getSupportPoints(0);
        when(hanse.toClientText()).thenReturn("player");

        send(new AdminResetStartForceCommand(), "Hanse", melissa);

        verify(hanse).stripOfAllUnits(false);
        verify(hanse.getPersonalPilotQueue()).flushQueue();
        assertTrue(state.isOpen());
        assertEquals(1000, points.getWarchestPoints(1000));
        assertMessage("Hanse: PS|player");
    }
}
