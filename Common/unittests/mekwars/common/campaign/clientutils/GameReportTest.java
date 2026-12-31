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

package mekwars.common.campaign.clientutils;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.Mockito.RETURNS_DEEP_STUBS;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.util.Collections;
import java.util.List;

import megamek.common.units.Entity;
import megamek.common.units.Tank;
import mekwars.common.GameInterface;
import mekwars.common.campaign.Buildings;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/** Tests the report of a finished battle that the host sends to the server. */
class GameReportTest {
    private final GameInterface game = mock(GameInterface.class);

    @BeforeEach
    void emptyGame() {
        when(game.getDevastatedEntities()).thenReturn(Collections.emptyEnumeration());
        when(game.getGraveyardEntities()).thenReturn(Collections.emptyEnumeration());
        when(game.getEntities()).thenReturn(Collections.emptyIterator());
        when(game.getRetreatedEntities()).thenReturn(Collections.emptyEnumeration());
    }

    @Test
    void aBattleWithoutWinnerIsADraw() {
        assertEquals("DRAW#", GameReport.prepareReport(game, false, null).toString());
    }

    @Test
    void winnersAreNamedWithoutTheirTeam() {
        when(game.hasWinner()).thenReturn(true);
        when(game.getWinners()).thenReturn(List.of("1~Ann", "Bob"));

        assertEquals("Ann*Bob#", GameReport.prepareReport(game, false, null).toString());
    }

    @Test
    void unitsOfBotsOfPlayersAreLeftOut() {
        Entity ofPlayer = vehicle("Ann", 7);
        Entity ofBot = vehicle("Princess 1", 8);
        when(ofBot.getOwner().isBot()).thenReturn(true);
        Entity ofGarrison = vehicle("[Bot] Davion", 9);
        when(ofGarrison.getOwner().isBot()).thenReturn(true);
        when(game.getEntities()).thenReturn(List.of(ofPlayer, ofBot, ofGarrison).iterator());

        String report = GameReport.prepareReport(game, false, null).toString();

        assertTrue(report.startsWith("DRAW#7*Ann*"), report);
        assertEquals(3, report.split("#").length, report);
        assertTrue(report.contains("#9*[Bot] Davion*"), report);
    }

    @Test
    void buildingsComeLast() {
        Buildings buildings = new Buildings();

        assertTrue(GameReport.prepareReport(game, false, buildings).toString().startsWith("DRAW#BL*0|"));
    }

    private Entity vehicle(String owner, int id) {
        Tank tank = mock(Tank.class, RETURNS_DEEP_STUBS);
        when(tank.getExternalId()).thenReturn(id);
        when(tank.getChassis()).thenReturn("Vedette");
        when(tank.getModel()).thenReturn("");
        when(tank.getOwner().getName()).thenReturn(owner);
        when(tank.getKills()).thenReturn(Collections.emptyEnumeration());
        return tank;
    }
}
