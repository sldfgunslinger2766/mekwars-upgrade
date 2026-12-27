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

import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyBoolean;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.util.List;
import java.util.StringTokenizer;
import java.util.Vector;

import megamek.common.units.BipedMek;
import mekwars.common.Unit;
import mekwars.server.campaign.CampaignMain;
import mekwars.server.campaign.SHouse;
import mekwars.server.campaign.SPersonalPilotQueues;
import mekwars.server.campaign.SPlayer;
import mekwars.server.campaign.SUnit;
import mekwars.server.campaign.TestCampaign;
import mekwars.server.campaign.pilot.SPilot;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;

/**
 * Base of the tests of commands: a campaign with two players of the faction Davion, Hanse and Melissa, and one of
 * Kurita, Theodore. The factions use the settings of the campaign. Everybody may use every command.
 */
abstract class CommandTestBase {
    protected static final int UNIT = 5;

    protected final TestCampaign campaign = new TestCampaign();
    protected SHouse davion;
    protected SHouse kurita;
    protected SPlayer hanse;
    protected SPlayer melissa;
    protected SPlayer theodore;

    @BeforeEach
    void createPlayers() {
        when(campaign.server().getUserLevel(anyString())).thenReturn(200);
        CampaignMain main = campaign.main();
        doNothing().when(main).doSendHouseMail(any(), anyString(), anyString());
        doNothing().when(main).addMechStat(anyString(), anyInt(), anyInt(), anyInt(), anyInt());
        doAnswer(call -> main.getPlayer(call.<String>getArgument(0)).getMyHouse()).when(main)
              .getHouseForPlayer(anyString());
        campaign.set("UseAdvanceRepair", false).set("UseSimpleRepair", false);
        davion = house("Davion");
        kurita = house("Kurita");
        hanse = player("Hanse", davion);
        melissa = player("Melissa", davion);
        theodore = player("Theodore", kurita);
    }

    @AfterEach
    void restoreCampaign() {
        campaign.close();
    }

    protected SHouse house(String name) {
        SHouse house = mock(SHouse.class);
        CampaignMain main = campaign.main();
        when(house.getName()).thenReturn(name);
        when(house.getConfig(anyString())).thenAnswer(call -> main.getConfig(call.<String>getArgument(0)));
        when(house.getIntegerConfig(anyString()))
              .thenAnswer(call -> main.getIntegerConfig(call.<String>getArgument(0)));
        when(house.getBooleanConfig(anyString()))
              .thenAnswer(call -> main.getBooleanConfig(call.<String>getArgument(0)));
        when(house.getDoubleConfig(anyString()))
              .thenAnswer(call -> main.getDoubleConfig(call.<String>getArgument(0)));
        when(house.getFloatConfig(anyString()))
              .thenAnswer(call -> main.getFloatConfig(call.<String>getArgument(0)));
        when(house.getHouseFightingFor(any())).thenReturn(house);
        when(house.isLoggedIntoFaction(anyString())).thenReturn(true);
        return house;
    }

    /** Creates a player with 1000 money and influence, room in the hangar, and without units. */
    protected SPlayer player(String name, SHouse house) {
        SPlayer player = campaign.mockPlayer(name, house);
        when(player.getMoney()).thenReturn(1000);
        when(player.getInfluence()).thenReturn(1000);
        when(player.getReward()).thenReturn(1000);
        when(player.getDutyStatus()).thenReturn(SPlayer.STATUS_RESERVE);
        when(player.getFreeBays()).thenReturn(100);
        when(player.hasRoomForUnit(anyInt(), anyInt())).thenReturn(true);
        when(player.getArmies()).thenReturn(new Vector<>());
        when(player.getPlayerSellingto()).thenReturn("");
        when(player.getUnits()).thenReturn(new Vector<>());
        SPersonalPilotQueues barracks = mock(SPersonalPilotQueues.class);
        when(player.getPersonalPilotQueue()).thenReturn(barracks);
        doAnswer(call -> campaign.messages().add(name + ": " + call.getArgument(0))).when(player)
              .toSelf(anyString());
        return player;
    }

    /** Gives an undamaged heavy Mek with the ID {@link #UNIT} to a player. */
    protected SUnit giveUnit(SPlayer owner) {
        SUnit unit = mock(SUnit.class);
        when(unit.getId()).thenReturn(UNIT);
        when(unit.getType()).thenReturn(Unit.MEK);
        when(unit.getWeightClass()).thenReturn(Unit.HEAVY);
        when(unit.getModelName()).thenReturn("Orion");
        when(unit.getVerboseModelName()).thenReturn("Orion");
        when(unit.getUnitFilename()).thenReturn("Orion.mtf");
        when(unit.getStatus()).thenReturn(Unit.STATUS_OK);
        when(unit.getScrappableFor()).thenReturn(-1);
        when(unit.getMaintenanceLevel()).thenReturn(100);
        when(unit.getPilot()).thenReturn(new SPilot("Cara", 4, 5));
        when(unit.isSinglePilotUnit()).thenReturn(true);
        when(unit.getEntity()).thenReturn(new BipedMek());
        when(owner.getUnit(UNIT)).thenReturn(unit);
        when(owner.getUnits()).thenReturn(new Vector<>(List.of(unit)));
        return unit;
    }

    /** Lets a player send a command, for example with the arguments {@code Hanse#5}. */
    protected void send(Command command, String arguments, SPlayer sender) {
        command.process(new StringTokenizer(arguments, "#"), sender.getName());
    }

    protected void assertMessage(String text) {
        assertTrue(campaign.messages().stream().anyMatch(message -> message.contains(text)),
              text + " is not in " + campaign.messages());
    }

    protected <T> T replaceMarket(Class<T> type) {
        T market = mock(type);
        doReturn(market).when(campaign.main()).getMarket();
        return market;
    }
}
