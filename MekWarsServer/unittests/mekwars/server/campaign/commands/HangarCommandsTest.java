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
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.atLeastOnce;
import static org.mockito.Mockito.clearInvocations;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.HashMap;
import java.util.Hashtable;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

import megamek.common.equipment.AmmoMounted;
import megamek.common.equipment.EquipmentType;
import megamek.common.units.BipedMek;
import megamek.common.units.Mek;
import mekwars.common.BMEquipment;
import mekwars.common.Unit;
import mekwars.server.campaign.SArmy;
import mekwars.server.campaign.SHouse;
import mekwars.server.campaign.SPlayer;
import mekwars.server.campaign.SUnit;
import mekwars.server.campaign.commands.admin.ForcedDefectCommand;
import mekwars.server.campaign.market.PartsMarket;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/** Tests changing armies, buying parts and ammunition, and moving a player to another faction. */
class HangarCommandsTest extends CommandTestBase {
    private static final int OTHER = 6;

    private SArmy army;
    private SUnit unit;

    @BeforeEach
    void createArmy() {
        campaign.set("UnitsInMultipleArmiesAmount", 1).set("UsePartsRepair", false);
        unit = giveUnit(hanse);
        army = mock(SArmy.class);
        when(army.getID()).thenReturn(1);
        when(army.getC3Network()).thenReturn(new Hashtable<>());
        when(hanse.getArmy(1)).thenReturn(army);
    }

    @Test
    void unitsAreExchangedAtTheSamePlace() {
        SUnit old = mock(SUnit.class);
        when(old.getId()).thenReturn(OTHER);
        when(army.getUnit(OTHER)).thenReturn(old);
        when(army.getUnitPosition(OTHER)).thenReturn(2);

        send(new ExchangeUnitCommand(), "1," + OTHER + "#" + UNIT, hanse);

        verify(army).removeUnit(OTHER);
        verify(army).addUnit(unit, 2);
        verify(hanse).resetWeightedArmyNumber();
        assertMessage("Army #1 was changed");
    }

    /** Without this, a crash of the server would lose the change. */
    @Test
    void changesOfArmiesAreSaved() {
        campaign.set("AllowLimiters", true).set("UseOperationsRule", true).set("MaxLancesPerPlayer", 5);
        Map<Command, String> commands = new LinkedHashMap<>();
        commands.put(new NameArmyCommand(), "1#Guards");
        commands.put(new ArmyLowerLimiterCommand(), "1#5000");
        commands.put(new ArmyUpperLimiterCommand(), "1#5000");
        commands.put(new ArmyOpForceSizeCommand(), "1#4");
        commands.put(new PlayerLockArmyCommand(), "1");
        commands.put(new PlayerUnlockArmyCommand(), "1");
        commands.put(new ToggleArmyDisabledCommand(), "1");
        commands.put(new ExchangeUnitCommand(), "1,-1#" + UNIT);
        commands.put(new RemoveArmyCommand(), "1");
        commands.put(new CreateArmyCommand(), "Lancers");
        SArmy created = mock(SArmy.class);
        when(hanse.getArmy(0)).thenReturn(created);

        commands.forEach((command, arguments) -> {
            clearInvocations(hanse);
            send(command, arguments, hanse);
            String name = command.getClass().getSimpleName();
            verify(hanse, atLeastOnce().description(name + ": " + campaign.messages())).setSave();
        });
    }

    @Test
    void unitsAreNotAddedToArmies() {
        String order = "1,-1#" + UNIT;
        when(hanse.getAmountOfTimesUnitExistsInArmies(UNIT)).thenReturn(1);
        send(new ExchangeUnitCommand(), order, hanse);
        assertMessage("only be in one army");

        when(hanse.getAmountOfTimesUnitExistsInArmies(UNIT)).thenReturn(0);
        when(unit.getStatus()).thenReturn(Unit.STATUS_FOR_SALE);
        send(new ExchangeUnitCommand(), order, hanse);
        assertMessage("being sold on the Market");

        when(unit.getStatus()).thenReturn(Unit.STATUS_UNMAINTAINED);
        send(new ExchangeUnitCommand(), order, hanse);
        assertMessage("may not assign unmaintained units");

        when(hanse.getDutyStatus()).thenReturn(SPlayer.STATUS_ACTIVE);
        send(new ExchangeUnitCommand(), order, hanse);
        assertMessage("while on active duty");

        when(army.isLocked()).thenReturn(true);
        send(new ExchangeUnitCommand(), order, hanse);
        assertMessage("currently in a game");

        verify(army, never()).addUnit(any());
        verify(army, never()).addUnit(any(), anyInt());
    }

    @Test
    void unitsJoinAndLeaveANetwork() {
        Unit master = mock(Unit.class);
        when(master.getId()).thenReturn(OTHER);
        when(army.getUnit(UNIT)).thenReturn(unit);
        when(army.getUnit(OTHER)).thenReturn(master);
        when(unit.linkToC3Network(army, master)).thenReturn(OTHER);

        send(new LinkUnitCommand(), "1#" + UNIT + "#" + OTHER, hanse);
        assertMessage("Unit #5 is now linked to Unit #6");

        army.getC3Network().put(UNIT, OTHER);
        send(new LinkUnitCommand(), "1#" + UNIT, hanse);
        assertMessage("was removed from its C3 network");
        assertEquals(0, army.getC3Network().size());
    }

    @Test
    void partsAreBought() {
        campaign.set("UseAdvanceRepair", true).set("AllowCrossOverTech", true);
        BMEquipment actuator = new BMEquipment();
        actuator.setEquipmentInternalName("Actuator");
        actuator.setAmount(10);
        actuator.setCost(2.5);
        PartsMarket market = mock(PartsMarket.class);
        HashMap<String, BMEquipment> parts = new HashMap<>();
        parts.put("Actuator", actuator);
        when(market.getEquipmentList()).thenReturn(parts);
        doReturn(market).when(campaign.main()).getPartsMarket();

        for (String order : List.of("Actuator", "Gyro#1", "Actuator#-3", "Actuator#0", "Actuator#11")) {
            send(new BuyPartsCommand(), order, hanse);
        }
        verify(hanse, never()).addMoney(anyInt());

        send(new BuyPartsCommand(), "Actuator#3", hanse);
        verify(hanse).addMoney(-8);
        verify(hanse).updatePartsCache("Actuator", 3);
        assertEquals(7, actuator.getAmount());
    }

    @Test
    void allAmmunitionIsRefilled() throws Exception {
        EquipmentType.initializeTypes();
        BipedMek mek = new BipedMek();
        mek.setWeight(50);
        AmmoMounted left = (AmmoMounted) mek.addEquipment(EquipmentType.get("IS Ammo AC/10"), Mek.LOC_LEFT_TORSO);
        AmmoMounted right = (AmmoMounted) mek.addEquipment(EquipmentType.get("IS Ammo AC/10"), Mek.LOC_RIGHT_TORSO);
        left.setShotsLeft(4);
        when(unit.getEntity()).thenReturn(mek);
        doReturn(3.0).when(campaign.main()).getAmmoCost(anyString());

        when(hanse.getMoney()).thenReturn(17);
        send(new ReloadAllAmmoCommand(), "" + UNIT, hanse);
        assertMessage("You do not have enough to fully reload");
        assertEquals(4, left.getUsableShotsLeft());

        when(hanse.getMoney()).thenReturn(18);
        send(new ReloadAllAmmoCommand(), "" + UNIT, hanse);
        verify(hanse).addMoney(-18);
        assertEquals(10, left.getUsableShotsLeft());
        assertEquals(10, right.getUsableShotsLeft());
    }

    @Test
    void staffMovesAPlayerToAnotherFaction() {
        doNothing().when(campaign.main()).doLoginPlayer(anyString());
        doNothing().when(campaign.main()).forceSavePlayer(any());
        doReturn(false).when(campaign.main()).isLoggedIn(anyString());
        doReturn(kurita).when(campaign.main()).getHouseFromPartialString("Kurita", null);

        send(new ForcedDefectCommand(), "Melissa#Kurita", hanse);

        verify(davion).removePlayer(melissa, false);
        verify(davion).removeLeader("Melissa");
        verify(melissa).setMyHouse(kurita);
        assertMessage("Melissa: AM:Hanse forced you to defect to Kurita");
    }

    @Test
    void staffMovesPlayersInAndOutOfSinglePlayerFactions() {
        doNothing().when(campaign.main()).doLoginPlayer(anyString());
        doNothing().when(campaign.main()).forceSavePlayer(any());
        doReturn(false).when(campaign.main()).isLoggedIn(anyString());
        doReturn(kurita).when(campaign.main()).getHouseFromPartialString("Kurita", null);
        for (SHouse faction : List.of(davion, kurita)) {
            when(faction.isSinglePlayerFaction()).thenReturn(true);
            when(faction.getAllOnlinePlayers()).thenReturn(new Hashtable<>());
        }
        when(kurita.hasLeaders()).thenReturn(true);

        send(new ForcedDefectCommand(), "Melissa#Kurita", hanse);

        verify(melissa).setMyHouse(kurita);
        verify(kurita, never()).addLeader(anyString());
        assertMessage("Hanse: AM:Davion has no players now");

        // without an owner, the faction gets a new one
        when(kurita.hasLeaders()).thenReturn(false);
        send(new ForcedDefectCommand(), "Melissa#Kurita", hanse);
        verify(kurita).addLeader("Melissa");
    }
}
