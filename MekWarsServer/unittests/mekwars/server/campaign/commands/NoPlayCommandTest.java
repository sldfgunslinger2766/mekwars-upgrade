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
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import mekwars.server.campaign.SPlayer;
import mekwars.server.campaign.commands.mod.ModNoPlayCommand;
import mekwars.server.campaign.util.ExclusionList;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Disabled;
import org.junit.jupiter.api.Test;

/** Tests the lists of players with whom somebody does not want to play. A player on it needs a saved file. */
class NoPlayCommandTest extends CommandTestBase {
    private static final Path PLAYERS = Path.of("campaign", "players");

    private final Path rival = PLAYERS.resolve("noplaytestrival.dat");
    private final Path hanseFile = PLAYERS.resolve("noplaytesthanse.dat");
    private final ExclusionList excluded = new ExclusionList();
    private SPlayer lister;

    @BeforeEach
    void createFiles() throws IOException {
        campaign.set("NoPlayListSize", 1).set("NoPlayRPCost", 5).set("NoPlayInfluenceCost", 0)
              .set("NoPlayMUCost", 20).set("NoPlaysFromAdminsCountForMax", false);
        Files.createDirectories(PLAYERS);
        Files.writeString(rival, "");
        Files.writeString(hanseFile, "");
        lister = player("NoPlayTestHanse", davion);
        when(lister.getExclusionList()).thenReturn(excluded);
    }

    @AfterEach
    void deleteFiles() throws IOException {
        Files.deleteIfExists(rival);
        Files.deleteIfExists(hanseFile);
    }

    private void noPlay(String arguments) {
        send(new NoPlayCommand(), arguments, lister);
    }

    @Test
    void playerIsAddedAfterAConfirmation() {
        noPlay("add#noplaytestrival");
        assertMessage("Are you sure you want to add");
        assertEquals(ExclusionList.NO_EXCLUSION, excluded.checkExclude("noplaytestrival"));

        noPlay("add#noplaytestrival#CONFIRM");
        assertEquals(ExclusionList.PLAYER_EXCLUDED, excluded.checkExclude("noplaytestrival"));
        verify(lister, never()).addMoney(anyInt());

        noPlay("add#noplaytesthanse#CONFIRM");
        assertMessage("You can't put your own name on your no-play list");
        noPlay("add#Unknown#CONFIRM");
        assertMessage("does not have a player file");
        assertEquals(List.of("noplaytestrival"), List.copyOf(excluded.getPlayerExcludes()));
    }

    @Test
    void removingAPlayerCostsSomething() {
        excluded.addExclude(false, "noplaytestrival");
        when(lister.getReward()).thenReturn(4);
        noPlay("remove#noplaytestrival#CONFIRM");
        assertMessage("You cannot afford to remove");

        when(lister.getReward()).thenReturn(5);
        noPlay("remove#noplaytestrival#CONFIRM");
        verify(lister).addMoney(-20);
        verify(lister).addReward(-5);
        assertEquals(0, excluded.getPlayerExcludes().size());
    }

    @Test
    void entriesOfModeratorsStay() {
        send(new ModNoPlayCommand(), "add#NoPlayTestHanse#noplaytestrival", theodore);
        assertEquals(ExclusionList.ADMIN_EXCLUDED, excluded.checkExclude("noplaytestrival"));

        noPlay("remove#noplaytestrival#CONFIRM");
        assertMessage("was added to the list by a Mod or Admin");

        send(new ModNoPlayCommand(), "remove#NoPlayTestHanse#noplaytestrival", theodore);
        assertEquals(ExclusionList.NO_EXCLUSION, excluded.checkExclude("noplaytestrival"));
    }

    // The next test shows an error in the program. It expects the right behavior and is to be enabled with the fix.

    @Test
    @Disabled("Bug: players can add themselves if they write their name with capital letters")
    void nobodyExcludesThemselves() {
        noPlay("add#NoPlayTestHanse#CONFIRM");

        assertEquals(ExclusionList.NO_EXCLUSION, excluded.checkExclude("NoPlayTestHanse"));
    }
}
