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

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyBoolean;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyLong;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.inOrder;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.List;
import java.util.Vector;

import mekwars.common.Unit;
import mekwars.common.util.UnitComponents;
import mekwars.server.campaign.CampaignMain;
import mekwars.server.campaign.PilotQueues;
import mekwars.server.campaign.ReserveProposal;
import mekwars.server.campaign.SArmy;
import mekwars.server.campaign.SPlanet;
import mekwars.server.campaign.SPlayer;
import mekwars.server.campaign.SUnit;
import mekwars.server.campaign.commands.admin.AdminSetPlanetOriginalOwnerCommand;
import mekwars.server.campaign.commands.admin.ChangeNameCommand;
import mekwars.server.campaign.commands.admin.RemoveFactionPilotCommand;
import mekwars.server.campaign.commands.admin.StripUnitsCommand;
import mekwars.server.campaign.commands.mod.AddPartsCommand;
import mekwars.server.campaign.commands.mod.GrantEXPCommand;
import mekwars.server.campaign.commands.mod.GrantTechPointsCommand;
import mekwars.server.campaign.commands.mod.RemovePartsCommand;
import mekwars.server.campaign.commands.mod.SetEloCommand;
import mekwars.server.campaign.commands.mod.StripAllPartsCacheCommand;
import mekwars.server.campaign.commands.mod.ViewPlayerPartsCommand;
import mekwars.server.campaign.pilot.SPilot;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.mockito.InOrder;

/** Tests short commands that change players, factions, armies and units. Hanse is on the staff. */
class StaffChangeCommandsTest extends CommandTestBase {
    private static final long MINUTE = 60_000;

    private SArmy army;

    @BeforeEach
    void prepare() {
        campaign.set("UsePartsRepair", true).set("TechPointsNeedToLevel", 100).set("AllowLimiters", true)
              .set("UpperLimitBuffer", 2).set("AttackFromReserveResponseTime", 5);
        CampaignMain main = campaign.main();
        doReturn(davion).when(main).getHouseFromPartialString("Davion", "Hanse");
        doNothing().when(main).doLogoutPlayer(anyString());
        doNothing().when(main).forceSavePlayer(any());
        doReturn(new Vector<>()).when(main).getUnresolvedContracts();
        doReturn(new Vector<>()).when(main).getMercHouses();
        army = mock(SArmy.class);
        when(army.getID()).thenReturn(1);
        when(hanse.getArmy(1)).thenReturn(army);
    }

    @Test
    void partsAreAddedAndRemoved() {
        send(new AddPartsCommand(), "Theodore#Gyro#3", hanse);
        verify(theodore).updatePartsCache("Gyro", 3);
        UnitComponents parts = new UnitComponents();
        parts.add("Gyro", 3);
        when(theodore.getUnitParts()).thenReturn(parts);
        send(new RemovePartsCommand(), "Theodore#Gyro#2", hanse);
        verify(theodore).updatePartsCache("Gyro", -2);
        // the player has only 3 of them, and the parts of the faction stay
        send(new RemovePartsCommand(), "Theodore#Gyro#5", hanse);
        verify(theodore).updatePartsCache("Gyro", -3);
        assertMessage("Hanse has removed 3 Gyro from Theodore.");
        send(new RemovePartsCommand(), "Theodore#Cockpit#1", hanse);
        verify(theodore, never()).updatePartsCache(eq("Cockpit"), anyInt());
        assertMessage("Theodore has no Cockpit.");

        campaign.set("UsePartsRepair", false);
        send(new AddPartsCommand(), "Theodore#Gyro#7", hanse);
        verify(theodore, never()).updatePartsCache("Gyro", 7);
    }

    @Test
    void experienceAndRatingAreSet() {
        send(new GrantEXPCommand(), "Theodore#25", hanse);
        verify(theodore).addExperience(25, true);
        send(new SetEloCommand(), "Theodore#1650.5", hanse);
        verify(theodore).setRating(1650.5);
    }

    @Test
    void enoughTechPointsRaiseTheLevel() {
        when(davion.getTechResearchPoints()).thenReturn(99);
        send(new GrantTechPointsCommand(), "Davion#10", hanse);
        verify(davion).addTechResearchPoint(10);
        verify(davion, never()).updateHouseTechLevel();

        when(davion.getTechResearchPoints()).thenReturn(100);
        send(new GrantTechPointsCommand(), "Davion#1", hanse);
        verify(davion).updateHouseTechLevel();
    }

    @Test
    void unitsAreStripped() {
        send(new StripUnitsCommand(), "Theodore", hanse);

        verify(theodore).stripOfAllUnits(true);
        assertMessage("Theodore: Hanse removed all of your units.");
    }

    @Test
    void onlyPlayersInReserveAreRenamed() {
        when(theodore.getDutyStatus()).thenReturn(SPlayer.STATUS_ACTIVE);
        send(new ChangeNameCommand(), "Theodore#StaffChangeTest", hanse);
        verify(theodore, never()).setName(anyString());

        when(theodore.getDutyStatus()).thenReturn(SPlayer.STATUS_RESERVE);
        send(new ChangeNameCommand(), "Theodore#StaffChangeTest", hanse);
        InOrder order = inOrder(kurita, theodore, campaign.main());
        order.verify(kurita).removePlayer(theodore, false);
        order.verify(theodore).setName("StaffChangeTest");
        order.verify(campaign.main()).forceSavePlayer(theodore);
    }

    @Test
    void limitsOfAnArmyAreChecked() {
        send(new ArmyUpperLimiterCommand(), "1#1", hanse);
        send(new ArmyUpperLimiterCommand(), "1#-2", hanse);
        verify(army, never()).setUpperLimiter(anyInt());
        send(new ArmyUpperLimiterCommand(), "1#4", hanse);
        verify(army).setUpperLimiter(4);
        send(new ArmyUpperLimiterCommand(), "1#-1", hanse);
        verify(army).setUpperLimiter(-1);

        when(hanse.getDutyStatus()).thenReturn(SPlayer.STATUS_ACTIVE);
        send(new ArmyUpperLimiterCommand(), "1#5", hanse);
        verify(army, never()).setUpperLimiter(5);
    }

    @Test
    void armiesAreNamedLockedAndDisabled() {
        send(new NameArmyCommand(), "1#" + "x".repeat(60), hanse);
        verify(army).setName("x".repeat(50));
        send(new PlayerLockArmyCommand(), "1", hanse);
        verify(army).setPlayerLock(1, true);
        send(new PlayerUnlockArmyCommand(), "1", hanse);
        verify(army).setPlayerLock(1, false);
        send(new ToggleArmyDisabledCommand(), "1", hanse);
        verify(army).toggleArmyDisabled();

        when(hanse.getDutyStatus()).thenReturn(SPlayer.STATUS_ACTIVE);
        send(new ToggleArmyDisabledCommand(), "1", hanse);
        verify(army).toggleArmyDisabled();
    }

    @Test
    void pilotIsRenamedButNotAVacantOne() {
        SUnit unit = giveUnit(hanse);
        send(new NamePilotCommand(), UNIT + "#Morgan", hanse);
        assertEquals("Morgan", unit.getPilot().getName());

        when(unit.getPilot()).thenReturn(new SPilot("Vacant", 99, 99));
        send(new NamePilotCommand(), UNIT + "#Morgan", hanse);
        assertEquals("Vacant", unit.getPilot().getName());
    }

    @Test
    void unitsForSaleStayMaintained() {
        SUnit unit = giveUnit(hanse);
        when(unit.getStatus()).thenReturn(Unit.STATUS_FOR_SALE);
        send(new SetUnmaintainedCommand(), "5", hanse);
        verify(unit, never()).setUnmaintainedStatus();

        when(unit.getStatus()).thenReturn(Unit.STATUS_OK);
        send(new SetUnmaintainedCommand(), "5", hanse);
        verify(unit).setUnmaintainedStatus();
        verify(hanse).setSave();
    }

    @Test
    void declinedOfferHasExpired() {
        long now = System.currentTimeMillis();
        ReserveProposal proposal = new ReserveProposal("Hanse", 1, "Raid", "Galax");
        when(theodore.getReserveProposal()).thenReturn(proposal);
        when(theodore.takeReserveProposal(proposal)).thenReturn(true);
        when(melissa.getReserveProposal()).thenReturn(proposal);
        when(theodore.getLastAttackFromReserve()).thenReturn(now);
        send(new DeclineAttackFromReserveCommand(), "Theodore", hanse);
        verify(theodore).setLastAttackFromReserve(now - (5 * MINUTE));

        when(melissa.getLastAttackFromReserve()).thenReturn(now - (6 * MINUTE));
        send(new DeclineAttackFromReserveCommand(), "Melissa", hanse);
        verify(melissa, never()).setLastAttackFromReserve(anyLong());
        assertMessage("already expired");
    }

    // The next tests show errors in the program. They expect the right behavior and are to be enabled with the fixes.

    @Test
    void forbiddenNamesAreRefused() {
        for (String name : List.of("Draw", "Server", "[Dedicated] Host", "Nobody 1", "a|b", "../passwords")) {
            send(new ChangeNameCommand(), "Theodore#" + name, hanse);
        }

        verify(theodore, never()).setName(anyString());
        verify(kurita, never()).removePlayer(any(), anyBoolean());
    }

    @Test
    void lettersOfTheOwnNameCanChange() {
        send(new ChangeNameCommand(), "Theodore#THEODORE", hanse);

        verify(theodore).setName("THEODORE");
    }

    @Test
    void namesOfOthersCannotBeTaken() {
        send(new ChangeNameCommand(), "Theodore#Melissa", hanse);

        verify(theodore, never()).setName(anyString());
    }

    @Test
    void allPilotsOfAFactionAreRemoved() {
        PilotQueues queues = mock(PilotQueues.class);
        when(davion.getPilotQueues()).thenReturn(queues);

        send(new RemoveFactionPilotCommand(), "Davion#all#all", hanse);

        verify(queues).flushQueue();
    }

    @Test
    void playerSeesThatThePartsAreGone() {
        when(theodore.getUnitParts()).thenReturn(mock(UnitComponents.class));

        send(new StripAllPartsCacheCommand(), "Theodore#CONFIRM", hanse);

        assertMessage("Theodore: PL|CPPC");
    }

    @Test
    void partsOfUnknownPlayersAreNotChanged() {
        for (Command command : List.of(new AddPartsCommand(), new RemovePartsCommand())) {
            assertDoesNotThrow(() -> send(command, "Nobody#Gyro#3", hanse));
        }
        assertDoesNotThrow(() -> send(new StripAllPartsCacheCommand(), "Nobody#CONFIRM", hanse));
        assertDoesNotThrow(() -> send(new ViewPlayerPartsCommand(), "Nobody", hanse));

        assertEquals(4, campaign.messages().stream().filter(text -> text.contains("Could not find this player")).count());
    }

    @Test
    void changedPartsAreSaved() {
        UnitComponents parts = new UnitComponents();
        parts.add("Gyro", 3);
        when(theodore.getUnitParts()).thenReturn(parts);

        send(new AddPartsCommand(), "Theodore#Gyro#3", hanse);
        send(new RemovePartsCommand(), "Theodore#Gyro#1", hanse);
        send(new StripAllPartsCacheCommand(), "Theodore#CONFIRM", hanse);

        verify(theodore, times(3)).setSave();
    }

    @Test
    void originalOwnerIsAnExistingFaction() {
        SPlanet galax = mock(SPlanet.class);
        doReturn(galax).when(campaign.main()).getPlanetFromPartialString("Galax", "Hanse");
        doReturn(davion).when(campaign.main()).getHouseFromPartialString("Dav", "Hanse");
        doReturn(null).when(campaign.main()).getHouseFromPartialString("Rasalhague", "Hanse");

        send(new AdminSetPlanetOriginalOwnerCommand(), "Galax#Rasalhague", hanse);
        verify(galax, never()).setOriginalOwner(anyString());

        send(new AdminSetPlanetOriginalOwnerCommand(), "Galax#Dav", hanse);
        verify(galax).setOriginalOwner("Davion");
    }
}
