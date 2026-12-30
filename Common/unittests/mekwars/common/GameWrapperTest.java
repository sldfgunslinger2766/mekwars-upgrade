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

package mekwars.common;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.List;

import megamek.common.Player;
import megamek.common.game.Game;
import megamek.common.units.BipedMek;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/** Tests who has won a battle. */
class GameWrapperTest {
    private static final int WINNING_TEAM = 2;

    private final Game game = new Game();

    @BeforeEach
    void playBattle() {
        addPlayer(0, "Hanse", WINNING_TEAM);
        addPlayer(1, "Theodore", WINNING_TEAM + 1);
        addPlayer(2, "Princess 1", WINNING_TEAM);
        game.getPlayer(2).setBot(true);
        game.setVictoryTeam(WINNING_TEAM);
    }

    private void addPlayer(int id, String name, int team) {
        Player player = new Player(id, name);
        player.setTeam(team);
        game.addPlayer(id, player);
        BipedMek unit = new BipedMek();
        unit.setOwner(player);
        unit.setId(id);
        game.addEntity(unit);
    }

    @Test
    void playersOfTheTeamHaveWon() {
        assertEquals(List.of("Hanse", "Princess 1"), new GameWrapper(game).getWinners());
    }

    /** MegaMek removes players who close it while it shows the result. */
    @Test
    void winnerWhoHasLeftStillWins() {
        game.removePlayer(0);
        game.removePlayer(2);

        assertEquals(List.of("Hanse"), new GameWrapper(game).getWinners());
    }

    /** The bot players of the campaign have units that the campaign knows. */
    @Test
    void botPlayerOfTheCampaignWhoHasLeftStillWins() {
        addPlayer(3, "[Bot] Davion", WINNING_TEAM);
        game.getPlayer(3).setBot(true);
        game.removePlayer(3);

        assertEquals(List.of("Hanse", "Princess 1", "[Bot] Davion"), new GameWrapper(game).getWinners());
    }
}
