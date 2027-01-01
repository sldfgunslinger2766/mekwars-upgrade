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
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Vector;

import mekwars.common.CampaignData;
import mekwars.common.Unit;
import mekwars.common.UnitFactory;
import mekwars.server.campaign.BuildTable;
import mekwars.server.campaign.SPlanet;
import mekwars.server.campaign.SUnit;
import mekwars.server.campaign.commands.leader.PurchaseFactoryCommand;
import mekwars.server.campaign.commands.leader.ResearchTechLevelCommand;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

/** Tests what players buy with influence and reward points, and what leaders buy for their faction. */
class InfluenceAndFactoryCommandsTest extends CommandTestBase {
    private final Vector<UnitFactory> factories = new Vector<>();

    @Test
    void rewardPointsBuyTechniciansAndInfluence() {
        campaign.set("AllowTechsForRewards", true).set("TechsForARewardPoint", 3)
              .set("AllowInfluenceForRewards", true).set("InfluenceForARewardPoint", 5);

        send(new UseInfluenceCommand(), "0#2", hanse);
        verify(hanse).addTechnicians(6);
        send(new UseInfluenceCommand(), "1#4", hanse);
        verify(hanse).addInfluence(20);
        verify(hanse).addReward(-2);
        verify(hanse).addReward(-4);
    }

    @Test
    void nobodySpendsMoreThanTheyHave() {
        campaign.set("AllowTechsForRewards", true).set("AllowInfluenceForRewards", true);
        when(hanse.getReward()).thenReturn(1);

        send(new UseInfluenceCommand(), "0#2", hanse);
        send(new UseInfluenceCommand(), "1#2", hanse);
        send(new UseInfluenceCommand(), "0#-2", hanse);
        send(new UseInfluenceCommand(), "1#-2", hanse);
        send(new UseInfluenceCommand(), "9#1", hanse);

        assertMessage("Invalid reward selection");
        verify(hanse, never()).addReward(anyInt());
        verify(hanse, never()).addTechnicians(anyInt());
        verify(hanse, never()).addInfluence(anyInt());
    }

    @Test
    void leaderBuysAFactory() throws IOException {
        buyFactory(Unit.VEHICLE);

        assertEquals(1, factories.size());
        assertEquals(UnitFactory.BUILD_VEHICLES, factories.get(0).getType());
        verify(hanse).addMoney(-200);
        verify(hanse).addInfluence(-30);
    }

    @Test
    void factoryNeedsAnOwnPlanet() throws IOException {
        when(davion.getId()).thenReturn(1);
        SPlanet planet = planet();
        when(planet.isOwner(1)).thenReturn(false);

        send(new PurchaseFactoryCommand(), "Achernar#0#0#Galax", hanse);

        assertMessage("You do not own Galax");
        verify(hanse, never()).addMoney(anyInt());
    }

    @ParameterizedTest
    @ValueSource(strings = { "Achernar*Heavy*Kurita", "Achernar|1", "Achernar~", "Achernar$", "<b>Achernar", "A>B" })
    void nameOfAFactoryCannotDamageThePlanet(String name) throws IOException {
        buyFactory(name, Unit.VEHICLE);

        assertTrue(factories.isEmpty());
        assertMessage("name");
        verify(hanse, never()).addMoney(anyInt());
        verify(hanse, never()).addInfluence(anyInt());
    }

    @Test
    void nameOfAFactoryMayHaveParentheses() throws IOException {
        buyFactory("Defiance Industries (Heavy Vehicle)", Unit.VEHICLE);

        assertEquals("Defiance Industries (Heavy Vehicle)", factories.getFirst().getName());
    }

    private void buyFactory(int type) throws IOException {
        buyFactory("Achernar", type);
    }

    /** Buys a heavy factory. Its build table only has to exist, so the test makes an empty one if there is none. */
    private void buyFactory(String name, int type) throws IOException {
        SPlanet planet = planet();
        when(planet.isOwner(anyInt())).thenReturn(true);
        campaign.set("NewFactoryBaseCost", 100).set("NewFactoryCostModifierHeavy", 2)
              .set("NewFactoryCostModifier" + Unit.getTypeClassDesc(type), 1).set("NewFactoryBaseFlu", 10)
              .set("NewFactoryFluModifierHeavy", 3).set("NewFactoryFluModifier" + Unit.getTypeClassDesc(type), 1);
        Path table = Path.of(BuildTable.getFileName("Common", "Heavy", BuildTable.STANDARD, type));
        boolean created = Files.notExists(table);
        if (created) {
            Files.createDirectories(table.getParent());
            Files.createFile(table);
        }
        try {
            send(new PurchaseFactoryCommand(), name + "#" + type + "#" + Unit.HEAVY + "#Galax", hanse);
        } finally {
            if (created) {
                Files.delete(table);
            }
        }
    }

    private SPlanet planet() {
        SPlanet planet = mock(SPlanet.class);
        when(planet.getName()).thenReturn("Galax");
        when(planet.getUnitFactories()).thenReturn(factories);
        doReturn(planet).when(campaign.main()).getPlanetFromPartialString("Galax", null);
        return planet;
    }

    @Test
    void factionReachesTheNextTechLevel() {
        campaign.set("TechPointCost", 100).set("TechPointFlu", 10).set("TechLevelTechPointCostModifier", 2)
              .set("TechLevelTechPointFluModifier", 3).set("TechPointsNeedToLevel", 5);
        when(davion.getTechResearchLevel()).thenReturn(3);
        when(davion.getTechResearchPoints()).thenReturn(4);

        send(new ResearchTechLevelCommand(), "", hanse);
        verify(hanse).addMoney(-400);
        verify(hanse).addInfluence(-60);
        verify(davion).addTechResearchPoint(1);
        verify(davion, never()).updateHouseTechLevel();

        when(davion.getTechResearchPoints()).thenReturn(5);
        send(new ResearchTechLevelCommand(), "", hanse);
        verify(davion).updateHouseTechLevel();
    }

    // The next tests show errors in the program. They expect the right behavior and are to be enabled with the fixes.

    @Test
    void influenceBuysMoney() {
        campaign.set("Cbills_Per_Flu", 50);

        send(new UseInfluenceCommand(), "4#3", hanse);

        verify(hanse).addInfluence(-3);
        verify(hanse).addMoney(150);
    }

    @Test
    void aeroFactoryBuildsAero() throws IOException {
        buyFactory(Unit.AERO);

        assertEquals(UnitFactory.BUILD_AERO, factories.get(0).getType());
    }

    @Test
    void globalRepodCanBeForbidden() {
        campaign.set("GlobalRepodAllowed", false);
        SUnit unit = giveUnit(hanse);
        when(unit.isOmni()).thenReturn(true);
        doReturn(mock(CampaignData.class)).when(campaign.main()).getData();

        send(new RepodCommand(), UNIT + "#GLOBAL", hanse);

        assertEquals(0, campaign.messages().stream().filter(text -> text.contains("RUD|5|")).count());
        verify(hanse, never()).addUnit(any(), anyBoolean());
    }
}
