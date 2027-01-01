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
import static org.mockito.ArgumentMatchers.anyBoolean;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.net.InetAddress;
import java.util.HashMap;
import java.util.Hashtable;
import java.util.LinkedList;
import java.util.List;
import java.util.Map;
import java.util.StringTokenizer;
import java.util.TreeMap;
import java.util.Vector;

import mekwars.common.CampaignData;
import mekwars.common.Influences;
import mekwars.common.Unit;
import mekwars.common.UnitFactory;
import mekwars.common.campaign.pilot.Pilot;
import mekwars.server.campaign.SPlanet;
import mekwars.server.campaign.SPlayer;
import mekwars.server.campaign.SUnit;
import mekwars.server.campaign.SUnitFactory;
import mekwars.server.campaign.commands.admin.AdminChangePlanetOwnerCommand;
import mekwars.server.campaign.commands.admin.AdminDestroyFactoryCommand;
import mekwars.server.campaign.commands.admin.AdminDonateCommand;
import mekwars.server.campaign.commands.admin.AdminExchangePlanetOwnershipCommand;
import mekwars.server.campaign.commands.admin.AdminResetFactionComponentsCommand;
import mekwars.server.campaign.commands.admin.AdminScrapCommand;
import mekwars.server.campaign.commands.admin.AdminSetCommandLevelCommand;
import mekwars.server.campaign.commands.admin.AdminSpoofCommand;
import mekwars.server.campaign.commands.admin.AdminTerminateAllCommand;
import mekwars.server.campaign.commands.admin.AdminTransferCommand;
import mekwars.server.campaign.commands.admin.CreatePilotCommand;
import mekwars.server.campaign.commands.admin.RemovePilotCommand;
import mekwars.server.campaign.commands.mod.BanCommand;
import mekwars.server.campaign.commands.mod.BanIPCommand;
import mekwars.server.campaign.commands.mod.GrantInfluenceCommand;
import mekwars.server.campaign.commands.mod.GrantMoneyCommand;
import mekwars.server.campaign.commands.mod.GrantRewardCommand;
import mekwars.server.campaign.commands.mod.GrantSupportPointsCommand;
import mekwars.server.campaign.commands.mod.GrantTechsCommand;
import mekwars.server.campaign.commands.mod.GrantWarchestPointsCommand;
import mekwars.server.campaign.commands.mod.KickCommand;
import mekwars.server.campaign.commands.mod.ModDeactivateCommand;
import mekwars.server.campaign.commands.mod.UnBanCommand;
import mekwars.server.campaign.operations.OperationManager;
import mekwars.server.campaign.operations.ShortOperation;
import mekwars.server.campaign.pilot.SPilot;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

/** Tests commands of moderators and administrators. Hanse is the administrator. */
class StaffCommandsTest extends CommandTestBase {
    private static final long HOUR = 3_600_000;

    private final Hashtable<InetAddress, Long> bannedAddresses = new Hashtable<>();
    private final Hashtable<String, String> bannedAccounts = new Hashtable<>();
    private final SPlanet galax = mock(SPlanet.class);

    @BeforeEach
    void prepareServer() throws Exception {
        when(campaign.server().getBanIps()).thenReturn(bannedAddresses);
        when(campaign.server().getBanAccounts()).thenReturn(bannedAccounts);
        when(campaign.server().getIP(anyString())).thenReturn(InetAddress.getByName("10.1.2.3"));
        when(campaign.server().getCampaign()).thenReturn(campaign.main());
        doNothing().when(campaign.main()).doLogoutPlayer(anyString());
        doNothing().when(campaign.main()).sendPlayerStatusUpdate(any(), anyBoolean());
        doReturn(null).when(campaign.main()).getHouseFromPartialString(anyString(), any());
        doReturn(davion).when(campaign.main()).getHouseFromPartialString(eq("Davion"), any());
        doReturn(kurita).when(campaign.main()).getHouseFromPartialString(eq("Kurita"), any());
        doReturn(null).when(campaign.main()).getPlanetFromPartialString(anyString(), any());
        doReturn(galax).when(campaign.main()).getPlanetFromPartialString(eq("Galax"), any());
        when(galax.getName()).thenReturn("Galax");
        when(galax.getOwner()).thenReturn(davion);
        when(kurita.getId()).thenReturn(2);
    }

    @Test
    void unitsAreMovedByForce() {
        SUnit unit = giveUnit(theodore);
        send(new AdminTransferCommand(), "Theodore#Melissa#6", hanse);
        verify(theodore, never()).removeUnit(anyInt(), anyBoolean());

        send(new AdminTransferCommand(), "Theodore#Melissa#5", hanse);
        verify(theodore).removeUnit(UNIT, true);
        verify(melissa).addUnit(unit, true);

        send(new AdminDonateCommand(), "Theodore#5", hanse);
        verify(kurita).addUnit(unit, true);

        when(kurita.getPilotQueues()).thenReturn(mock());
        send(new AdminScrapCommand(), "Theodore#5", hanse);
        verify(theodore, times(3)).removeUnit(UNIT, true);
    }

    @Test
    void rewardsAreGranted() {
        send(new GrantMoneyCommand(), "Theodore#50", hanse);
        send(new GrantInfluenceCommand(), "Theodore#-5", hanse);
        send(new GrantRewardCommand(), "Theodore#7", hanse);

        verify(theodore).addMoney(50);
        verify(theodore).addInfluence(-5);
        verify(theodore).setReward(1007);
    }

    @Test
    void supportPointsAreOnlyGrantedInACampaignThatUsesThem() {
        send(new GrantSupportPointsCommand(), "Theodore#50", hanse);
        verify(theodore, never()).addSupportPoints(50);

        campaign.set("CampaignSystem", "ChaosCampaign");
        send(new GrantSupportPointsCommand(), "Theodore#x", hanse);
        send(new GrantSupportPointsCommand(), "Theodore#50", hanse);
        verify(theodore).addSupportPoints(50);

        send(new GrantWarchestPointsCommand(), "Theodore#-5", hanse);
        verify(theodore).addWarchestPoints(-5);
        campaign.set("CampaignSystem", "ChaosCampaignMercenaries");
        send(new GrantWarchestPointsCommand(), "Theodore#7", hanse);
        verify(theodore, never()).addWarchestPoints(7);
    }

    @Test
    void noMoreTechniciansAreTakenThanThereAre() {
        when(theodore.getTotalTechs()).thenReturn(new Vector<>(List.of(3, 0, 0, 0)));

        send(new GrantTechsCommand(), "Theodore#0#-10", hanse);

        verify(theodore).addTotalTechs(0, -3);
        verify(theodore).addAvailableTechs(0, -3);
    }

    @Test
    void planetGetsANewOwner() {
        Influences influences = new Influences(new HashMap<>(Map.of(1, 100)));
        when(galax.getInfluence()).thenReturn(influences);
        when(galax.getConquestPoints()).thenReturn(100);
        send(new AdminChangePlanetOwnerCommand(), "Unknown#Kurita", hanse);
        send(new AdminChangePlanetOwnerCommand(), "Galax#Unknown", hanse);
        verify(galax, never()).setOwner(any(), any(), anyBoolean());

        send(new AdminChangePlanetOwnerCommand(), "Galax#Kurita", hanse);
        verify(galax).setOwner(davion, kurita, true);
        assertEquals(100, influences.getInfluence(2));
        assertEquals(0, influences.getInfluence(1));
    }

    @Test
    void influenceOnAPlanetIsMoved() {
        send(new AdminExchangePlanetOwnershipCommand(), "Galax#Kurita#Davion#0", hanse);
        send(new AdminExchangePlanetOwnershipCommand(), "Galax#Kurita#Davion#x", hanse);
        verify(galax, never()).doGainInfluence(any(), any(), anyInt(), anyBoolean());

        send(new AdminExchangePlanetOwnershipCommand(), "Galax#Kurita#Davion#30", hanse);
        verify(galax).doGainInfluence(kurita, davion, 30, true);
    }

    @Test
    void factoryIsRemovedByName() {
        SUnitFactory first = mock(SUnitFactory.class);
        SUnitFactory second = mock(SUnitFactory.class);
        when(first.getName()).thenReturn("First");
        when(second.getName()).thenReturn("Second");
        Vector<UnitFactory> factories = new Vector<>(List.of(first, second));
        when(galax.getUnitFactories()).thenReturn(factories);

        send(new AdminDestroyFactoryCommand(), "Galax#Third", hanse);
        send(new AdminDestroyFactoryCommand(), "Galax#second", hanse);

        assertEquals(List.of(first), factories);
    }

    @Test
    void componentsAreSetToAnAmount() {
        doReturn(mock(CampaignData.class)).when(campaign.main()).getData();
        when(campaign.main().getData().getHouseByName("Davion")).thenReturn(davion);
        when(davion.getPP(anyInt(), anyInt())).thenReturn(30);

        send(new AdminResetFactionComponentsCommand(), "Davion#100", hanse);

        verify(davion).addPP(Unit.HEAVY, Unit.MEK, 70, true);
        verify(davion, times((Unit.ASSAULT + 1) * Unit.MAX_BUILD)).addPP(anyInt(), anyInt(), eq(70), eq(true));
    }

    @Test
    void levelOfACommandIsChanged() {
        Command command = new GrantMoneyCommand();
        doReturn(new Hashtable<>(Map.of("GRANTMONEY", command))).when(campaign.main()).getServerCommands();

        send(new AdminSetCommandLevelCommand(), "Unknown#77", hanse);
        send(new AdminSetCommandLevelCommand(), "grantmoney#77", hanse);

        assertEquals(77, command.getExecutionLevel());
    }

    @Test
    void commandsForOthersNeedTheirLevel() {
        Command command = mock(Command.class);
        when(command.getExecutionLevel()).thenReturn(100);
        doReturn(new Hashtable<>(Map.of("SCRAP", command))).when(campaign.main()).getServerCommands();
        when(campaign.server().getUserLevel("Theodore")).thenReturn(2);
        send(new AdminSpoofCommand(), "Theodore#scrap#5", hanse);
        verify(command, never()).process(any(), anyString());

        when(command.getExecutionLevel()).thenReturn(2);
        send(new AdminSpoofCommand(), "Theodore#scrap#5", hanse);
        verify(command).process(any(StringTokenizer.class), eq("Theodore"));
    }

    @Test
    void onlyUnfinishedBattlesAreTerminated() {
        TreeMap<Integer, ShortOperation> running = new TreeMap<>();
        for (int status : new int[] { ShortOperation.STATUS_WAITING, ShortOperation.STATUS_REPORTING,
                                      ShortOperation.STATUS_FINISHED }) {
            ShortOperation battle = mock(ShortOperation.class);
            when(battle.getStatus()).thenReturn(status);
            running.put(running.size(), battle);
        }
        when(campaign.operations().getRunningOps()).thenReturn(running);

        send(new AdminTerminateAllCommand(), "", hanse);

        verify(campaign.operations()).terminateOperation(running.get(0), OperationManager.TERM_TERM_COMMAND, hanse);
        verify(campaign.operations(), times(1)).terminateOperation(any(), anyInt(), any());
    }

    @Test
    void pilotsAreRemovedFromTheBarracks() {
        LinkedList<Pilot> heavy = new LinkedList<>(List.of(new SPilot("Cara", 4, 5)));
        when(theodore.getPersonalPilotQueue().getPilotQueue(Unit.MEK, Unit.HEAVY)).thenReturn(heavy);

        send(new RemovePilotCommand(), "Theodore#Mek#HEAVY#all", hanse);
        assertTrue(heavy.isEmpty());
        send(new RemovePilotCommand(), "Theodore#all#all#0", hanse);
        verify(theodore.getPersonalPilotQueue()).flushQueue();
    }

    @ParameterizedTest
    @CsvSource({ "30, 0.5", "2h, 2", "3d, 72", "1w, 168", "1m, 720", "1y, 8760" })
    void banHasADuration(String text, double hours) {
        long expected = System.currentTimeMillis() + (long) (hours * HOUR);

        send(new BanCommand(), "Theodore#" + text, hanse);

        assertEquals(expected, Long.parseLong(bannedAccounts.get("theodore")), 60_000);
        assertEquals(1, bannedAddresses.size());
        verify(campaign.main()).doLogoutPlayer("Theodore");
    }

    @Test
    void addressIsBannedForAYearWithoutATime() throws Exception {
        send(new BanIPCommand(), "10.1.2.3", hanse);

        long expected = System.currentTimeMillis() + 365 * 24 * HOUR;
        assertEquals(expected, bannedAddresses.get(InetAddress.getByName("10.1.2.3")), 60_000);
        assertTrue(campaign.messages().isEmpty(), campaign.messages().toString());
    }

    @Test
    void administratorsAreNotBannedOrKicked() {
        when(campaign.server().isAdmin("Theodore")).thenReturn(true);

        send(new BanCommand(), "Theodore#1h", hanse);
        send(new KickCommand(), "Theodore", hanse);

        assertTrue(bannedAccounts.isEmpty());
        verify(campaign.main(), never()).doLogoutPlayer(anyString());
    }

    @Test
    void banIsLifted() {
        bannedAccounts.put("theodore", "1");
        send(new UnBanCommand(), "Theodore", hanse);
        assertTrue(bannedAccounts.isEmpty());
        verify(campaign.server()).bansUpdate();
    }

    @Test
    void onlyActivePlayersAreDeactivated() {
        send(new ModDeactivateCommand(), "Theodore", hanse);
        when(theodore.getDutyStatus()).thenReturn(SPlayer.STATUS_FIGHTING);
        send(new ModDeactivateCommand(), "Theodore", hanse);
        verify(theodore, never()).setActive(anyBoolean());

        when(theodore.getDutyStatus()).thenReturn(SPlayer.STATUS_ACTIVE);
        send(new ModDeactivateCommand(), "Theodore", hanse);
        verify(theodore).setActive(false);
    }

    // The next test shows an error in the program. It expects the right behavior and is to be enabled with the fix.

    @Test
    void newPilotNeedsRoomWithTheReceiver() {
        campaign.set("AllowPersonalPilotQueues", true).set("AllowPlayerToBuyPilotsFromHouseWhenPoolIsFull", false);
        when(hanse.getPersonalPilotQueue().getPilotQueue(anyInt(), anyInt())).thenReturn(new LinkedList<>());
        when(theodore.getPersonalPilotQueue().getPilotQueue(anyInt(), anyInt()))
              .thenReturn(new LinkedList<>(List.of(new SPilot("Cara", 4, 5))));

        send(new CreatePilotCommand(), "Theodore#4#5#Mek#HEAVY", hanse);

        assertMessage("does not have enough room");
    }

    @Test
    void addressIsNotBannedWithAWrongTime() {
        send(new BanIPCommand(), "10.1.2.3#soon", hanse);

        assertTrue(bannedAddresses.isEmpty());
        assertMessage("Incorrect Syntax");
    }
}
