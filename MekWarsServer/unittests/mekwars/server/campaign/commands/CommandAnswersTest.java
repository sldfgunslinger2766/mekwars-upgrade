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

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.List;
import java.util.Vector;

import megamek.common.units.Tank;
import mekwars.common.UnitFactory;
import mekwars.server.MWClientInfo;
import mekwars.server.campaign.SArmy;
import mekwars.server.campaign.SPlanet;
import mekwars.server.campaign.commands.admin.AdminCreateFactoryCommand;
import mekwars.server.campaign.commands.admin.AdminSetPlanetGravityCommand;
import mekwars.server.campaign.commands.admin.AdminSetPlanetTemperatureCommand;
import mekwars.server.campaign.commands.admin.AdminSetPlanetVacuumCommand;
import mekwars.server.campaign.commands.admin.RestartRepairThreadCommand;
import mekwars.server.campaign.commands.mod.GrantTechsCommand;
import mekwars.server.campaign.commands.mod.TouchCommand;
import mekwars.server.campaign.commands.mod.UnlockLancesCommand;
import mekwars.server.util.RepairTrackingThread;
import org.junit.jupiter.api.Test;

/** Tests that commands tell the user what they did, or what was wrong. */
class CommandAnswersTest extends CommandTestBase {

    @Test
    void renamedArmyIsReportedUnlessItIsSilent() {
        when(hanse.getArmy(1)).thenReturn(new SArmy(1, "Hanse"));

        send(new NameArmyCommand(), "1#Guards#SILENT", hanse);
        // only the client gets the name, without a line in the chat
        assertEquals(List.of("Hanse: PL|RNA|1#Guards"), campaign.messages());

        send(new NameArmyCommand(), "1#Guards", hanse);
        assertMessage("AM:Army 1 renamed.");
    }

    @Test
    void inCharacterChatKeepsNumberSigns() {
        MWClientInfo client = mock(MWClientInfo.class);
        when(client.getName()).thenReturn("Hanse");
        when(campaign.server().getUser("Hanse")).thenReturn(client);
        when(campaign.server().getIgnoreList()).thenReturn(new Vector<>());
        when(campaign.server().getFactionLeaderIgnoreList()).thenReturn(new Vector<>());

        send(new InCharacterCommand(), "Take hill #4#now", hanse);

        assertMessage("(In Character)Hanse:Take hill #4#now");
    }

    @Test
    void discordNameKeepsItsZerosAndNeedsNoNumber() {
        campaign.set("Enable_BotPlayerInfo", true);

        send(new UpdateDiscordInfoCommand(), "myname#0023", hanse);
        verify(hanse).setDiscordID("myname#0023");
        send(new UpdateDiscordInfoCommand(), "myname#0000", hanse);
        verify(hanse).setDiscordID("myname#0000");
        send(new UpdateDiscordInfoCommand(), "my.new_name", hanse);
        verify(hanse).setDiscordID("my.new_name");
    }

    @Test
    void wrongDiscordNamesAreRefused() {
        campaign.set("Enable_BotPlayerInfo", true);

        for (String name : List.of("", "a&b", "a~b", "<b>", "myname#23", "myname#abcd")) {
            campaign.messages().clear();
            send(new UpdateDiscordInfoCommand(), name, hanse);
            assertMessage("Enter your Discord name");
        }

        verify(hanse, never()).setDiscordID(anyString());
    }

    @Test
    void obsoleteCommandsNameTheRightOne() {
        for (Command command : List.of(new AdminSetPlanetGravityCommand(), new AdminSetPlanetTemperatureCommand(),
              new AdminSetPlanetVacuumCommand())) {
            campaign.messages().clear();
            send(command, "Galax#1", hanse);
            assertMessage("SetAdvancedPlanetTerrain");
        }
    }

    @Test
    void unknownUnitsAreNamed() {
        for (Command command : List.of(new SetAutoEjectCommand(), new SetEdgeSkillsCommand(),
              new SetUnitBurstCommand(), new ReloadAllAmmoCommand())) {
            campaign.messages().clear();
            send(command, "77#1#1#1#1", hanse);
            assertEquals(List.of("Hanse: AM:There is no unit #77 in the hangar."), campaign.messages());
        }
    }

    @Test
    void unknownPlayersAreNamed() {
        for (Command command : List.of(new TouchCommand(), new UnlockLancesCommand(), new GrantTechsCommand())) {
            campaign.messages().clear();
            send(command, "Romano#0#1", hanse);
            assertEquals(List.of("Hanse: AM:There is no player named Romano."), campaign.messages());
        }
    }

    @Test
    void onlyMeksEject() {
        when(giveUnit(hanse).getEntity()).thenReturn(new Tank());

        send(new SetAutoEjectCommand(), UNIT + "#true", hanse);

        assertMessage("Only Meks have it.");
    }

    @Test
    void emptySlotIsNoWeapon() {
        giveUnit(hanse);

        for (String slot : List.of("1#3", "99#0", "1#99", "-1#0")) {
            campaign.messages().clear();
            send(new SetUnitBurstCommand(), UNIT + "#" + slot + "#true", hanse);
            assertMessage("There is no weapon at " + slot.replace("#", ", "));
        }
    }

    @Test
    void createdFactoryNeedsAPlanetAndAnAllowedName() {
        SPlanet galax = mock(SPlanet.class);
        Vector<UnitFactory> factories = new Vector<>();
        when(galax.getUnitFactories()).thenReturn(factories);
        doReturn(null).when(campaign.main()).getPlanetFromPartialString(anyString(), any());
        send(new AdminCreateFactoryCommand(), "Nowhere#Works#Light#Davion#1", hanse);

        doReturn(galax).when(campaign.main()).getPlanetFromPartialString(anyString(), any());
        for (String name : List.of("Wo*rks", "Wo$rks", "<b>Works")) {
            send(new AdminCreateFactoryCommand(), "Galax#" + name + "#Light#Davion#1", hanse);
        }
        assertTrue(factories.isEmpty());
        assertMessage("The name of a factory can only have");

        send(new AdminCreateFactoryCommand(), "Galax#Galax Works#Light#Davion#1", hanse);
        assertEquals("Galax Works", factories.getFirst().getName());
    }

    @Test
    void repairThreadIsRestartedOnlyWhenItHasEnded() throws InterruptedException {
        send(new RestartRepairThreadCommand(), "", hanse);
        assertMessage("does not use repairs");

        RepairTrackingThread thread = new RepairTrackingThread(60_000);
        doReturn(true).when(campaign.main()).isUsingAdvanceRepair();
        doReturn(thread).when(campaign.main()).getRTT();
        doNothing().when(campaign.main()).restartRTT();
        thread.start();
        send(new RestartRepairThreadCommand(), "", hanse);
        assertMessage("need not be restarted");
        verify(campaign.main(), never()).restartRTT();

        thread.interrupt();
        thread.join(10_000);
        send(new RestartRepairThreadCommand(), "", hanse);
        verify(campaign.main(), times(1)).restartRTT();
        verify(hanse, never()).getUnit(anyInt());
    }
}
