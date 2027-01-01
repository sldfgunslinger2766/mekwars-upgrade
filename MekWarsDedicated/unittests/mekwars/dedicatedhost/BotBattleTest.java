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

package mekwars.dedicatedhost;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.times;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

import megamek.common.Player;
import megamek.common.enums.GamePhase;
import megamek.common.enums.Gender;
import megamek.common.event.GameVictoryEvent;
import megamek.common.game.Game;
import megamek.common.loaders.MapSettings;
import megamek.common.loaders.MekSummary;
import megamek.common.loaders.MekSummaryCache;
import megamek.common.units.Crew;
import megamek.common.units.CrewType;
import megamek.common.units.Entity;
import megamek.common.units.EntityListFile;
import mekwars.common.campaign.Buildings;
import mekwars.common.campaign.bot.BotBattleSettings;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/** Tests how the host reads the units of a bot. */
class BotBattleTest {
    private static final int FIRST_ID = 100_000;

    @TempDir
    private Path folder;

    @Test
    void resultIsReportedEvenIfThePlayerDoesNotLeaveIt() {
        Game game = new Game();
        Runnable reportSender = mock(Runnable.class);
        BotBattle battle = new BotBattle(mock(BotBattleSettings.class), List.of(), game, reportSender);
        game.setPhase(GamePhase.MOVEMENT);
        battle.reportIfNecessary();
        verify(reportSender, never()).run();

        game.setPhase(GamePhase.VICTORY);
        battle.reportIfNecessary();
        battle.reportIfNecessary();
        verify(reportSender, times(1)).run();
    }

    @Test
    void resultIsNotReportedTwice() {
        Game game = new Game();
        Runnable reportSender = mock(Runnable.class);
        BotBattle battle = new BotBattle(mock(BotBattleSettings.class), List.of(), game, reportSender);
        game.setPhase(GamePhase.VICTORY);

        game.processGameEvent(new GameVictoryEvent(this, game));
        battle.reportIfNecessary();

        verify(reportSender, never()).run();
    }

    @Test
    void deepZoneOfTheBotFollowsTheSizeOfTheMap() {
        Game game = new Game();
        MapSettings map = MapSettings.getInstance();
        map.setBoardSize(30, 40);
        map.setMapSize(1, 1);
        game.setMapSettings(map);
        BotBattleSettings settings = mock(BotBattleSettings.class);
        BotBattle battle = new BotBattle(settings, List.of(), game, mock(Runnable.class));
        Player player = new Player(0, "Bot");

        when(settings.startingEdge()).thenReturn(Buildings.SOUTH);
        battle.moveAwayFromEdge(player);
        assertEquals(0, player.getStartOffset());

        when(settings.startingEdge()).thenReturn(Buildings.SOUTH_DEEP);
        battle.moveAwayFromEdge(player);
        assertEquals(8, player.getStartOffset());
    }

    @Test
    void unitsKeepTheirCampaignIds() throws Exception {
        ArrayList<Entity> garrison = new ArrayList<>();
        for (MekSummary summary : List.of(MekSummaryCache.getInstance().getAllMeks()).subList(0, 5)) {
            Entity unit = summary.loadEntity();
            assertNotNull(unit);
            unit.setExternalId(FIRST_ID + garrison.size());
            unit.setCrew(new Crew(CrewType.SINGLE, "Pilot " + garrison.size(), 1, 3, 6, Gender.MALE, false, null));
            garrison.add(unit);
        }
        Path file = folder.resolve("garrison.mul");
        EntityListFile.saveTo(file.toFile(), garrison);

        List<Entity> loaded = BotBattle.loadGarrison(file);

        assertEquals(garrison.size(), loaded.size());
        for (int index = 0; index < loaded.size(); index++) {
            assertEquals(FIRST_ID + index, loaded.get(index).getExternalId());
            assertEquals(garrison.get(index).getShortNameRaw(), loaded.get(index).getShortNameRaw());
            assertEquals("Pilot " + index, loaded.get(index).getCrew().getName());
            assertEquals(3, loaded.get(index).getCrew().getGunnery());
            assertEquals(6, loaded.get(index).getCrew().getPiloting());
        }
    }
}
