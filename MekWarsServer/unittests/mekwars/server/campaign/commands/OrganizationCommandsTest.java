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

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.List;
import java.util.Vector;
import java.util.concurrent.ConcurrentHashMap;

import megamek.common.equipment.EquipmentType;
import megamek.common.equipment.WeaponMounted;
import megamek.common.units.BipedMek;
import megamek.common.units.Mek;
import mekwars.common.CampaignData;
import mekwars.common.Influences;
import mekwars.common.Planet;
import mekwars.common.SubFaction;
import mekwars.common.Unit;
import mekwars.server.campaign.PilotQueues;
import mekwars.server.campaign.SArmy;
import mekwars.server.campaign.SPlanet;
import mekwars.server.campaign.SPlayer;
import mekwars.server.campaign.SUnit;
import mekwars.server.campaign.SUnitFactory;
import mekwars.server.campaign.pilot.SPilot;
import mekwars.server.campaign.votes.Vote;
import mekwars.server.campaign.votes.VoteManager;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/** Tests commands for votes, subfactions, pilots, commanders, technicians, factories and searching planets. */
class OrganizationCommandsTest extends CommandTestBase {
    private final CampaignData data = mock(CampaignData.class);

    @BeforeEach
    void createData() {
        doReturn(data).when(campaign.main()).getData();
    }

    @Test
    void votesAreListedAndRemoved() {
        campaign.set("VotingEnabled", true);
        VoteManager votes = mock(VoteManager.class);
        Vote vote = new Vote(Vote.POSITIVE_VOTE, "Hanse", "Melissa");
        doReturn(votes).when(campaign.main()).getVoteManager();
        when(votes.getAllVotesBy(any(SPlayer.class))).thenReturn(new Vector<>(List.of(vote)));
        when(votes.getAllVotesBy(any(SPlayer.class), anyInt())).thenReturn(new Vector<>());
        when(votes.getAllVotesBy(hanse, Vote.POSITIVE_VOTE)).thenReturn(new Vector<>(List.of(vote)));
        when(votes.removeVote(vote)).thenReturn(true);
        when(hanse.getNumberOfVotesAllowed()).thenReturn(1);

        send(new MyVotesCommand(), "", hanse);
        assertMessage("Melissa<br>");
        assertMessage("You have cast all of your votes (1/1)");

        send(new RemoveVoteCommand(), "Theodore", hanse);
        assertMessage("You have not voted for this player");
        verify(votes, never()).removeVote(any());

        send(new RemoveVoteCommand(), "Melissa", hanse);
        verify(votes).removeVote(vote);
        assertMessage("Your vote for Melissa has been removed");
    }

    @Test
    void skilledPlayersJoinASubfaction() {
        campaign.set("autoPromoteSubFaction", true);
        SubFaction guards = mock(SubFaction.class);
        when(guards.getConfig(anyString())).thenReturn("0");
        when(guards.getConfig("MinExp")).thenReturn("500");
        ConcurrentHashMap<String, SubFaction> subFactions = new ConcurrentHashMap<>();
        subFactions.put("Guards", guards);
        when(davion.getSubFactionList()).thenReturn(subFactions);
        when(davion.getCompleteStatus()).thenReturn("");
        when(hanse.canBePromoted()).thenReturn(true);
        when(hanse.getExperience()).thenReturn(499);

        send(new RequestSubFactionPromotionCommand(), "Guards", hanse);
        assertMessage("not skilled enough");
        verify(hanse, never()).setSubFaction("Guards");

        when(hanse.getExperience()).thenReturn(500);
        send(new RequestSubFactionPromotionCommand(), "Guards", hanse);
        verify(hanse).setSubFaction("Guards");

        campaign.set("autoPromoteSubFaction", false);
        send(new RequestSubFactionPromotionCommand(), "Guards", melissa);
        verify(melissa, never()).setSubFaction("Guards");
    }

    @Test
    void pilotIsGivenToTheFaction() {
        campaign.set("DonationsAllowed", 1).set("DonatingCostsBills", true).set("CostToBuyNewPilot", 40);
        SPilot pilot = new SPilot("Cara", 4, 5);
        PilotQueues pool = mock(PilotQueues.class);
        when(davion.getPilotQueues()).thenReturn(pool);
        when(hanse.getPersonalPilotQueue().getPilot(Unit.MEK, Unit.HEAVY, 0)).thenReturn(pilot);

        send(new DonatePilotCommand(), "0#2#1", hanse);
        assertMessage("Unable to find pilot");
        send(new DonatePilotCommand(), "0#2#0", hanse);

        verify(pool, times(1)).addPilot(Unit.MEK, pilot);
        verify(hanse).addMoney(-20);
        verify(hanse).addInfluence(-4);
    }

    @Test
    void armyGetsACommander() {
        campaign.set("allowUnitCommanderMek", true);
        giveUnit(hanse);
        SArmy army = mock(SArmy.class);
        when(hanse.getArmy(1)).thenReturn(army);
        send(new SetUnitCommanderCommand(), "5#1#true", hanse);
        assertMessage("is not in any armies");

        when(hanse.getAmountOfTimesUnitExistsInArmies(UNIT)).thenReturn(1);
        send(new SetUnitCommanderCommand(), "5#1#true", hanse);
        verify(army).addCommander(UNIT);
        send(new SetUnitCommanderCommand(), "5#1#false", hanse);
        verify(army).removeCommander(UNIT);

        campaign.set("allowUnitCommanderMek", false);
        send(new SetUnitCommanderCommand(), "5#1#true", hanse);
        assertMessage("not allowed to be set as unit commanders");
        verify(army, times(1)).addCommander(UNIT);
    }

    @Test
    void techniciansTakeCareOfAUnit() {
        SUnit unit = giveUnit(hanse);
        when(unit.getStatus()).thenReturn(Unit.STATUS_UNMAINTAINED);
        when(hanse.getFreeBays()).thenReturn(-1);
        when(hanse.getTechHiringFee()).thenReturn(10);
        send(new SetMaintainedCommand(), "5", hanse);
        assertMessage("MEKWARS/c hireandmaintain#");
        verify(unit, never()).setStatus(anyInt());

        when(hanse.getFreeBays()).thenReturn(100);
        send(new SetMaintainedCommand(), "5", hanse);
        verify(unit).setStatus(Unit.STATUS_OK);
    }

    @Test
    void factoryIsRefreshed() {
        campaign.set("AllowFactoryRefreshForRewards", true).set("RewardPointToRefreshFactory", 7)
              .set("FluToRefreshFactory", 0);
        SPlanet galax = mock(SPlanet.class);
        SUnitFactory factory = mock(SUnitFactory.class);
        when(data.getPlanetByName("Galax")).thenReturn(galax);
        when(data.getFactoryByName(galax, "Achernar")).thenReturn(factory);
        when(galax.getOwner()).thenReturn(davion);
        when(factory.getName()).thenReturn("Achernar");
        when(factory.getTicksUntilRefresh()).thenReturn(12);

        send(new RefreshFactoryCommand(), "Galax#Achernar#true", hanse);
        send(new RefreshFactoryCommand(), "Galax#Unknown", hanse);
        assertMessage("Could not find factory: Unknown");
        when(factory.isLocked()).thenReturn(true);
        send(new RefreshFactoryCommand(), "Galax#Achernar", hanse);
        assertMessage("Achernar is locked");
        verify(hanse, never()).addReward(anyInt());

        when(factory.isLocked()).thenReturn(false);
        send(new RefreshFactoryCommand(), "Galax#Achernar", hanse);
        verify(hanse).addReward(-7);
        verify(factory).addRefresh(-12, true);
    }

    @Test
    void machineGunsAreSetToRapidFire() throws Exception {
        EquipmentType.initializeTypes();
        BipedMek mek = new BipedMek();
        mek.setWeight(50);
        WeaponMounted gun = (WeaponMounted) mek.addEquipment(EquipmentType.get("Machine Gun"), Mek.LOC_LEFT_TORSO);
        WeaponMounted laser = (WeaponMounted) mek.addEquipment(EquipmentType.get("Medium Laser"),
              Mek.LOC_LEFT_TORSO);
        SUnit unit = giveUnit(hanse);
        when(unit.getEntity()).thenReturn(mek);

        send(new SetUnitBurstCommand(), "5#" + Mek.LOC_LEFT_TORSO + "#0#true", hanse);
        send(new SetUnitBurstCommand(), "5#" + Mek.LOC_LEFT_TORSO + "#1#true", hanse);

        assertTrue(gun.isRapidFire());
        assertFalse(laser.isRapidFire());
        assertMessage("cannot be set to rapid fire");
    }

    /** Makes a planet of Kurita, whose distance is the length of its name. */
    private SPlanet planet(String name, int factories) {
        SPlanet planet = mock(SPlanet.class);
        Influences influences = mock(Influences.class);
        when(influences.getInfluence(anyInt())).thenReturn(60);
        when(planet.getInfluence()).thenReturn(influences);
        when(planet.getConquestPoints()).thenReturn(100);
        when(planet.getOwner()).thenReturn(kurita);
        when(planet.getFactoryCount()).thenReturn(factories);
        when(planet.getName()).thenReturn(name);
        when(planet.getShortDescription(true)).thenReturn(name);
        when(planet.getNameAsColoredLink()).thenReturn(name);
        doReturn(name.length()).when(davion).getDistanceTo(planet, hanse);
        return planet;
    }

    private void planets(Planet... planets) {
        when(data.getAllPlanets()).thenReturn(List.of(planets));
    }

    private boolean isListed(String name) {
        return campaign.messages().stream().anyMatch(text -> text.contains(name));
    }

    @Test
    void planetsInRangeAreListed() {
        SPlanet hidden = planet("Way", 0);
        when(hidden.isConnector()).thenReturn(true);
        planets(planet("Luthien", 1), planet("Pesht", 0), hidden);

        send(new RangeCommand(), "6", hanse);

        assertTrue(isListed("Pesht"));
        assertFalse(isListed("Luthien"));
        assertFalse(isListed("Way"));
    }

    @Test
    void contestedPlanetsAreListed() {
        when(data.getHouseByName("Davion")).thenReturn(davion);
        when(data.getHouseByName("Kurita")).thenReturn(kurita);
        planets(planet("Luthien", 1));

        send(new FindContestedPlanetsCommand(), "Davion#Kurita#61", hanse);
        assertFalse(isListed("Luthien"));
        send(new FindContestedPlanetsCommand(), "Davion#Kurita#60", hanse);
        assertTrue(isListed("Luthien"));
    }

    // The next tests show errors in the program. They expect the right behavior and are to be enabled with the fixes.

    @Test
    void onlyProductionWorldsAreListed() {
        doReturn(kurita).when(campaign.main()).getHouseFromPartialString("Kurita", "Hanse");
        planets(planet("Luthien", 1), planet("Pesht", 0));

        send(new RangeCommand(), "10#Kurita#true", hanse);

        assertTrue(isListed("Luthien"));
        assertFalse(isListed("Pesht"));
    }

    @Test
    void onlyBusyFactoriesOfTheFactionAreRefreshed() {
        campaign.set("AllowFactoryRefreshForRewards", true).set("RewardPointToRefreshFactory", 7);
        SPlanet luthien = planet("Luthien", 1);
        SUnitFactory factory = mock(SUnitFactory.class);
        when(data.getPlanetByName("Luthien")).thenReturn(luthien);
        when(data.getFactoryByName(luthien, "Works")).thenReturn(factory);

        send(new RefreshFactoryCommand(), "Luthien#Works", hanse);

        verify(hanse, never()).addReward(anyInt());
    }

    @Test
    void readyFactoryIsNotRefreshed() {
        campaign.set("AllowFactoryRefreshForRewards", true).set("RewardPointToRefreshFactory", 7);
        SPlanet galax = planet("Galax", 1);
        SUnitFactory factory = mock(SUnitFactory.class);
        when(galax.getOwner()).thenReturn(davion);
        when(data.getPlanetByName("Galax")).thenReturn(galax);
        when(data.getFactoryByName(galax, "Achernar")).thenReturn(factory);
        when(factory.getName()).thenReturn("Achernar");

        send(new RefreshFactoryCommand(), "Galax#Achernar", hanse);

        assertMessage("Achernar is ready already");
        verify(hanse, never()).addReward(anyInt());
    }

    @Test
    void factoriesOfTheOwnerAreNotThoseOfOthersWithInfluence() {
        doReturn(davion).when(campaign.main()).getHouseFromPartialString("Davion", "Hanse");
        planets(planet("Luthien", 1));

        send(new RangeCommand(), "10#Davion#true", hanse);
        assertFalse(isListed("Luthien"));
        send(new RangeCommand(), "10#Davion", hanse);
        assertTrue(isListed("Luthien"));
        assertTrue(campaign.messages().getLast().endsWith("</font>"));
    }
}
