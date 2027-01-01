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
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.List;
import java.util.Vector;

import mekwars.common.SubFaction;
import mekwars.common.Unit;
import mekwars.server.campaign.SArmy;
import mekwars.server.campaign.SPlanet;
import mekwars.server.campaign.SPlayer;
import mekwars.server.campaign.SUnit;
import mekwars.server.campaign.SUnitFactory;
import mekwars.server.campaign.pilot.SPilot;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/** Tests buying new and used units, and the commands for armies. A heavy Mek costs 200 money and 20 influence. */
class PurchaseCommandsTest extends CommandTestBase {
    private static final String HEAVY_MEK = Unit.HEAVY + "#" + Unit.MEK;

    private final SUnitFactory factory = mock(SUnitFactory.class);
    private SUnit unit;

    @BeforeEach
    void createFactory() {
        unit = giveUnit(theodore);
        campaign.set("Enforce_Subfaction_Factory_Access", false).set("InfluenceCeiling", 100)
              .set("UseCalculatedCosts", false).set("AllowPersonalPilotQueues", false).set("HeavyRefresh", 30)
              .set("HeavyMek", 1).set("NonOriginalCBillMultiplier", 1.5).set("NonOriginalInfluenceMultiplier", 2)
              .set("NonOriginalComponentMultiplier", 3).set("UsedPurchaseCostMulti", 0.5).set("MaxLancesPerPlayer", 2)
              .set("UseTechnicians", false);
        SPlanet galax = mock(SPlanet.class);
        when(galax.getName()).thenReturn("Galax");
        when(factory.getName()).thenReturn("Galax Works");
        when(factory.getPlanet()).thenReturn(galax);
        when(factory.getFounder()).thenReturn("Davion");
        when(factory.getWeightclass()).thenReturn(Unit.HEAVY);
        when(factory.getRefreshSpeed()).thenReturn(100);
        when(factory.getPriceForUnit(Unit.HEAVY, Unit.MEK)).thenReturn(200);
        when(factory.getInfluenceForUnit(Unit.HEAVY, Unit.MEK)).thenReturn(20);
        when(factory.getPPCost(Unit.HEAVY, Unit.MEK)).thenReturn(50);
        when(factory.getMechProduced(anyInt(), any())).thenReturn(new Vector<>(List.of(unit)));
        when(davion.getNativeFactoryForProduction(Unit.MEK, Unit.HEAVY, true)).thenReturn(factory);
        when(davion.getPP(Unit.HEAVY, Unit.MEK)).thenReturn(150);
        SubFaction everybody = mock(SubFaction.class);
        when(everybody.getConfig(anyString())).thenReturn("true");
        when(hanse.getSubFaction()).thenReturn(everybody);
        when(hanse.mayUse(Unit.HEAVY)).thenReturn(true);
    }

    @Test
    void newUnitIsPaid() {
        send(new RequestCommand(), HEAVY_MEK, hanse);

        verify(hanse).addUnit(unit, true);
        verify(hanse).addMoney(-200);
        verify(hanse).addInfluence(-20);
        verify(davion).addPP(Unit.HEAVY, Unit.MEK, -50, false);
        verify(factory).addRefresh(30, false);
    }

    @Test
    void capturedFactoryIsMoreExpensive() {
        when(factory.getFounder()).thenReturn("Kurita");

        send(new RequestCommand(), HEAVY_MEK, hanse);

        verify(hanse).addMoney(-300);
        verify(hanse).addInfluence(-40);
        verify(davion).addPP(Unit.HEAVY, Unit.MEK, -150, false);
    }

    @Test
    void newUnitNeedsNoFactoryIfTheSettingsAllowIt() {
        when(davion.getNativeFactoryForProduction(Unit.MEK, Unit.HEAVY, true)).thenReturn(null);
        send(new RequestCommand(), HEAVY_MEK, hanse);
        verify(hanse, never()).addUnit(any(), anyBoolean());

        when(davion.canBuildWithoutFactory(Unit.MEK, Unit.HEAVY)).thenReturn(true);
        when(davion.createWithoutFactory(Unit.HEAVY)).thenReturn(factory);
        when(factory.isWithoutFactory()).thenReturn(true);
        when(factory.getPlanet()).thenReturn(null);
        send(new RequestCommand(), HEAVY_MEK, hanse);

        verify(hanse).addUnit(unit, true);
        verify(hanse).addMoney(-200);
        verify(davion).addPP(Unit.HEAVY, Unit.MEK, -50, false);
    }

    @Test
    void linkForMoreTechniciansNamesNoFactoryIfThereIsNone() {
        when(davion.getNativeFactoryForProduction(Unit.MEK, Unit.HEAVY, true)).thenReturn(null);
        when(davion.canBuildWithoutFactory(Unit.MEK, Unit.HEAVY)).thenReturn(true);
        when(davion.createWithoutFactory(Unit.HEAVY)).thenReturn(factory);
        when(factory.isWithoutFactory()).thenReturn(true);
        when(hanse.getFreeBays()).thenReturn(-1);

        send(new RequestCommand(), HEAVY_MEK, hanse);

        String message = campaign.messages().getLast();
        assertTrue(message.matches("(?s).*hireandrequestnew#\\d+#Heavy#0\">.*"), message);
    }

    @Test
    void newUnitIsRefused() {
        when(hanse.getMoney()).thenReturn(199);
        send(new RequestCommand(), HEAVY_MEK, hanse);
        when(hanse.getMoney()).thenReturn(200);
        when(hanse.getInfluence()).thenReturn(19);
        send(new RequestCommand(), HEAVY_MEK, hanse);
        when(hanse.getInfluence()).thenReturn(20);
        when(davion.getPP(Unit.HEAVY, Unit.MEK)).thenReturn(49);
        send(new RequestCommand(), HEAVY_MEK, hanse);
        when(davion.getPP(Unit.HEAVY, Unit.MEK)).thenReturn(50);
        when(hanse.hasRoomForUnit(anyInt(), anyInt())).thenReturn(false);
        send(new RequestCommand(), HEAVY_MEK, hanse);
        when(hanse.hasRoomForUnit(anyInt(), anyInt())).thenReturn(true);
        when(hanse.mayUse(Unit.HEAVY)).thenReturn(false);
        send(new RequestCommand(), HEAVY_MEK, hanse);
        when(hanse.mayUse(Unit.HEAVY)).thenReturn(true);
        when(hanse.hasUnmaintainedUnit()).thenReturn(true);
        send(new RequestCommand(), HEAVY_MEK, hanse);
        verify(hanse, never()).addUnit(any(), anyBoolean());
        verify(hanse, never()).addMoney(anyInt());

        when(hanse.hasUnmaintainedUnit()).thenReturn(false);
        send(new RequestCommand(), HEAVY_MEK, hanse);
        verify(hanse).addUnit(unit, true);
    }

    @Test
    void usedUnitCostsLess() {
        when(davion.getEntity(Unit.HEAVY, Unit.MEK)).thenReturn(unit);
        when(davion.getPriceForUnit(Unit.HEAVY, Unit.MEK)).thenReturn(200);
        when(davion.getInfluenceForUnit(Unit.HEAVY, Unit.MEK)).thenReturn(20);

        send(new RequestDonatedCommand(), HEAVY_MEK, hanse);

        verify(hanse).addUnit(unit, true);
        verify(hanse).addMoney(-100);
        verify(hanse).addInfluence(-10);
    }

    @Test
    void usedUnitGoesBackIfItIsTooExpensive() {
        when(davion.getEntity(Unit.HEAVY, Unit.MEK)).thenReturn(unit);
        when(davion.getPriceForUnit(Unit.HEAVY, Unit.MEK)).thenReturn(2002);

        send(new RequestDonatedCommand(), HEAVY_MEK, hanse);

        verify(davion).addUnit(unit, false);
        verify(hanse, never()).addUnit(any(), anyBoolean());
    }

    @Test
    void pilotRetiresForMoney() {
        SUnit own = giveUnit(hanse);
        campaign.set("PilotRetirementAllowed", true).set("TotalSkillForFreeRetirement", 7)
              .set("EarlyRetirementAllowed", true).set("CostPerLevelToRetireEarly", 40)
              .set("AllowPersonalPilotQueues", true);

        send(new RetirePilotCommand(), "5", hanse);
        verify(own, never()).setPilot(any());

        send(new RetirePilotCommand(), "5#CONFIRM", hanse);
        verify(hanse).addMoney(-80);
        verify(own).setPilot(argThat(pilot -> pilot.getName().equals("Vacant")));
    }

    @Test
    void veteranRetiresForFree() {
        SUnit own = giveUnit(hanse);
        SPilot successor = new SPilot("Dana", 4, 5);
        when(davion.getNewPilot(Unit.MEK)).thenReturn(successor);
        campaign.set("PilotRetirementAllowed", true).set("TotalSkillForFreeRetirement", 9)
              .set("RetiredPilotTakesMechChance", 0);

        send(new RetirePilotCommand(), "5#CONFIRM", hanse);

        verify(hanse, never()).addMoney(anyInt());
        verify(own).setPilot(successor);
    }

    @Test
    void newArmyGetsTheFirstFreeNumber() {
        Vector<SArmy> armies = new Vector<>(List.of(new SArmy(0, "Hanse"), new SArmy(2, "Hanse")));
        when(hanse.getArmies()).thenReturn(armies);
        when(hanse.getArmy(1)).thenAnswer(call -> armies.get(1));
        campaign.set("MaxLancesPerPlayer", 3);

        send(new CreateArmyCommand(), "Guards", hanse);
        assertEquals(List.of(0, 1, 2), armies.stream().map(SArmy::getID).toList());
        assertEquals("Guards", armies.get(1).getName());

        send(new CreateArmyCommand(), "Reserve", hanse);
        assertEquals(3, armies.size());
    }

    @Test
    void armiesAreNotRemovedInBattle() {
        SArmy army = mock(SArmy.class);
        when(army.getAmountOfUnits()).thenReturn(4);
        when(hanse.getArmy(1)).thenReturn(army);
        send(new RemoveArmyCommand(), "2", hanse);
        when(hanse.getDutyStatus()).thenReturn(SPlayer.STATUS_ACTIVE);
        send(new RemoveArmyCommand(), "1", hanse);
        verify(hanse, never()).removeArmy(anyInt());

        when(hanse.getDutyStatus()).thenReturn(SPlayer.STATUS_RESERVE);
        send(new RemoveArmyCommand(), "1", hanse);
        verify(hanse).removeArmy(1);
    }

    @Test
    void unitChangesItsPlaceInTheArmy() {
        SUnit own = giveUnit(hanse);
        SArmy army = mock(SArmy.class);
        when(army.getAmountOfUnits()).thenReturn(3);
        when(hanse.getArmy(1)).thenReturn(army);

        send(new UnitPositionCommand(), "1#5#4", hanse);
        send(new UnitPositionCommand(), "1#5#-1", hanse);
        verify(army, never()).removeUnit(anyInt());

        send(new UnitPositionCommand(), "1#5#0", hanse);
        verify(army).addUnit(eq(own), eq(0));
        assertTrue(campaign.messages().getLast().contains("order was changed"));
    }
}
