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

package mekwars.server.campaign.commands;

import static org.junit.jupiter.api.Assertions.assertAll;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.CALLS_REAL_METHODS;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.mockStatic;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Hashtable;
import java.util.LinkedList;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

import megamek.common.equipment.AmmoMounted;
import megamek.common.equipment.EquipmentType;
import megamek.common.units.BipedMek;
import megamek.common.units.Mek;
import mekwars.common.Equipment;
import mekwars.common.Unit;
import mekwars.common.campaign.operations.Operation;
import mekwars.common.campaign.pilot.Pilot;
import mekwars.server.campaign.SPersonalPilotQueues;
import mekwars.server.campaign.SUnit;
import mekwars.server.campaign.commands.admin.AdminGetUnitComponentsCommand;
import mekwars.server.campaign.commands.admin.AdminResetPlayerCommand;
import mekwars.server.campaign.commands.admin.AutoFillBlackMarketSettingCommand;
import mekwars.server.campaign.commands.mod.FixAmmoCommand;
import mekwars.server.campaign.commands.mod.ViewPlayerPersonalPilotQueueCommand;
import mekwars.server.campaign.pilot.SPilot;
import org.junit.jupiter.api.Disabled;
import org.junit.jupiter.api.Test;
import org.mockito.MockedStatic;

/** Tests commands that ask for data of the server, and those of the staff for ammunition, parts and accounts. */
class RequestCommandsTest extends CommandTestBase {
    private static BipedMek mekWithAmmo(String ammo) throws Exception {
        EquipmentType.initializeTypes();
        BipedMek mek = new BipedMek();
        mek.setWeight(50);
        mek.addEquipment(EquipmentType.get(ammo), Mek.LOC_LEFT_TORSO);
        return mek;
    }

    /** Puts one Mek pilot into the barracks of Theodore. */
    private void fillBarracks() {
        SPersonalPilotQueues barracks = theodore.getPersonalPilotQueue();
        when(barracks.getPilotQueue(anyInt(), anyInt())).thenReturn(new LinkedList<>());
        LinkedList<Pilot> pilots = new LinkedList<>(List.of(new SPilot("Tomoe", 3, 4)));
        when(barracks.getPilotQueue(Unit.MEK, Unit.HEAVY)).thenReturn(pilots);
    }

    @Test
    void pilotsInTheBarracksAreListed() {
        fillBarracks();

        send(new DisplayPlayerPersonalPilotQueueCommand(), "", theodore);
        assertMessage("Theodore: SM|<u>Mek Pilots</u>:<br>Heavy:<UL><LI>#");
        assertMessage("Tomoe (3/4)");

        campaign.messages().clear();
        send(new ViewPlayerPersonalPilotQueueCommand(), "Theodore", hanse);
        assertMessage("Tomoe (3/4)");
        assertMessage("Hanse has viewed Theodore's pilot queue");
    }

    @Test
    void operationsAreSent() {
        TreeMap<String, Operation> operations = new TreeMap<>();
        for (String name : List.of("Raid", "Siege")) {
            Operation operation = mock(Operation.class);
            when(operation.getName()).thenReturn(name);
            when(operation.getXmlString()).thenReturn("<" + name + "/>");
            operations.put(name, operation);
            when(campaign.operations().getOperation(name)).thenReturn(operation);
        }
        doReturn(operations).when(campaign.operations()).getOperations();

        send(new GetOpsCommand(), "getsome#Siege", hanse);
        assertEquals(List.of("Hanse: OP|add|Siege|<Siege/>", "Hanse: OP|view"), campaign.messages());

        campaign.messages().clear();
        send(new GetOpsCommand(), "getall", hanse);
        assertEquals(List.of("Hanse: OP|add|Raid|<Raid/>", "Hanse: OP|add|Siege|<Siege/>", "Hanse: OP|view"),
              campaign.messages());
    }

    @Test
    void partsOfAUnitAreCounted() throws Exception {
        BipedMek mek = mekWithAmmo("IS Ammo AC/10");
        mek.initializeArmor(20, Mek.LOC_LEFT_TORSO);
        mek.initializeInternal(12, Mek.LOC_LEFT_TORSO);
        when(giveUnit(theodore).getEntity()).thenReturn(mek);

        Hashtable<String, Integer> parts = new AdminGetUnitComponentsCommand().getUnitComponents(mek);
        assertEquals(1, parts.get("IS Ammo AC/10"));
        assertEquals(12, parts.entrySet().stream().filter(part -> part.getKey().startsWith("IS:"))
              .mapToInt(Map.Entry::getValue).sum());

        send(new AdminGetUnitComponentsCommand(), "Theodore#BreakDownUnit#5", hanse);
        assertMessage("<td>IS Ammo AC/10</td><td>1</td>");
    }

    @Test
    void playerIsReset() {
        doReturn(null).when(campaign.main()).getHouseFromPartialString("Theodore", null);
        doNothing().when(campaign.main()).doLogoutPlayer(anyString());
        doNothing().when(campaign.main()).forceSavePlayers(anyString());

        send(new AdminResetPlayerCommand(), "Theodore#yes", hanse);
        verify(theodore, never()).reset(anyString());
        send(new AdminResetPlayerCommand(), "Theodore#CONFIRM", hanse);
        verify(theodore).reset("CONFIRM");
        verify(campaign.main()).doLogoutPlayer("Theodore");
        verify(melissa, never()).reset(anyString());
    }

    @Test
    void pricesOfPartsAreFilledIn() {
        EquipmentType.initializeTypes();
        Hashtable<String, Equipment> table = new Hashtable<>();
        doReturn(table).when(campaign.main()).getBlackMarketEquipmentTable();
        campaign.set("CampaignYear", 3025);

        send(new AutoFillBlackMarketSettingCommand(), "0.5#2#1#10", hanse);

        Equipment laser = table.get("Medium Laser");
        assertAll(() -> assertEquals(20_000, laser.getMinCost()), () -> assertEquals(80_000, laser.getMaxCost()),
              () -> assertEquals(1, laser.getMinProduction()), () -> assertEquals(10, laser.getMaxProduction()));
        assertTrue(table.containsKey("Armor (STD)") && table.containsKey("IS (STD)"));
    }

    // The next tests show errors in the program. They expect the right behavior and are to be enabled with the fixes.

    @Test
    void onlyBuildTablesAreSent() throws IOException {
        Path folder = Files.createDirectories(Path.of("campaign", "requesttest"));
        Path file = Files.writeString(folder.resolve("private.txt"), "private text");
        Files.createDirectories(Path.of("data", "buildtables"));
        try {
            send(new RequestBuildTableCommand(), "get#../../campaign/requesttest#private.txt", hanse);
        } finally {
            Files.delete(file);
            Files.delete(folder);
        }

        assertFalse(campaign.messages().stream().anyMatch(text -> text.contains("private text")),
              campaign.messages().toString());
    }

    @Test
    @Disabled("Bug: the right ammunition is only put into the list; the slot of the unit keeps the wrong one")
    void fixedAmmunitionIsInTheSlot() throws Exception {
        BipedMek mek = mekWithAmmo("IS Ammo SRM-6");
        AmmoMounted bin = mek.getAmmo().get(0);
        when(giveUnit(theodore).getEntity()).thenReturn(mek);
        BipedMek original = mekWithAmmo("IS Ammo AC/10");
        try (MockedStatic<SUnit> units = mockStatic(SUnit.class, CALLS_REAL_METHODS)) {
            units.when(() -> SUnit.loadMech("Orion.mtf")).thenReturn(original);
            send(new FixAmmoCommand(), "Theodore#5", hanse);
        }

        assertEquals("IS Ammo AC/10", mek.getAmmo().get(0).getType().getInternalName());
        assertSame(bin, mek.getAmmo().get(0), "the slot and the list must have the same ammunition");
        assertEquals("IS Ammo AC/10", bin.getType().getInternalName());
    }

    @Test
    void onlyFullNamesAreReset() {
        doReturn(davion).when(campaign.main()).getHouseFromPartialString("Dav", null);

        send(new AdminResetPlayerCommand(), "Dav#CONFIRM", hanse);

        assertMessage("There is no player or faction with the full name Dav.");
        verify(campaign.main(), never()).forceSavePlayers(anyString());
    }
}
