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

package mekwars.server.campaign.util;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

import mekwars.server.campaign.TestCampaign;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Disabled;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

/** Tests the list of players that somebody does not want to play against. */
class ExclusionListTest {
    // the list looks for the saved players in the working folder, so these names are used by no other test
    private static final Path PLAYERS = Path.of("campaign", "players");
    private static final List<String> SAVED = List.of("exclusionann", "exclusionbob", "exclusioncid");

    private final List<Path> created = new ArrayList<>();
    private TestCampaign campaign;

    @BeforeEach
    void setUp() throws IOException {
        campaign = new TestCampaign();
        campaign.set("NoPlayListSize", 2);
        Files.createDirectories(PLAYERS);
        for (String name : SAVED) {
            created.add(Files.writeString(PLAYERS.resolve(name + ".dat"), ""));
        }
    }

    @AfterEach
    void tearDown() throws IOException {
        campaign.close();
        for (Path file : created) {
            Files.deleteIfExists(file);
        }
    }

    @Test
    void excludedPlayersAreFoundWithoutRegardToCase() {
        ExclusionList list = new ExclusionList();
        list.addExclude(false, "Ann");
        list.addExclude(true, "Bob");

        assertEquals(ExclusionList.PLAYER_EXCLUDED, list.checkExclude("ANN"));
        assertEquals(ExclusionList.ADMIN_EXCLUDED, list.checkExclude("bob"));
        assertEquals(ExclusionList.NO_EXCLUSION, list.checkExclude("Cid"));
    }

    @ParameterizedTest
    @CsvSource({"false, 2", "true, 0"})
    void onlyAnAdminRemovesAnExclusionOfAnAdmin(boolean fromAdmin, int expected) {
        ExclusionList list = new ExclusionList();
        list.addExclude(true, "Ann");

        list.removeExclude(fromAdmin, "ANN");

        assertEquals(expected, list.checkExclude("Ann"));
    }

    @Test
    void savedListsCanBeReadAgain() {
        ExclusionList list = new ExclusionList();
        list.addExclude(false, "ExclusionAnn");
        list.addExclude(true, "ExclusionBob");
        ExclusionList loaded = new ExclusionList();

        loaded.adminExcludeFromString(list.adminExcludeToString("$"), "$");
        loaded.playerExcludeFromString(list.playerExcludeToString("$"), "$");

        assertEquals(List.of("exclusionann"), loaded.getPlayerExcludes());
        assertEquals(List.of("exclusionbob"), loaded.getAdminExcludes());
    }

    @Test
    void emptyListsAreSavedAsZero() {
        ExclusionList list = new ExclusionList();
        assertEquals("0$", list.playerExcludeToString("$"));
        ExclusionList loaded = new ExclusionList();

        loaded.adminExcludeFromString(list.adminExcludeToString("$"), "$");
        loaded.playerExcludeFromString("0$", "$");

        assertTrue(loaded.getAdminExcludes().isEmpty());
        assertTrue(loaded.getPlayerExcludes().isEmpty());
    }

    @Test
    void playersWhoLeftAreRemovedOnLoading() {
        ExclusionList list = new ExclusionList();
        list.setOwnerName("Owner");

        list.playerExcludeFromString("exclusionann$exclusiongone$", "$");

        assertEquals(List.of("exclusionann"), list.getPlayerExcludes());
        assertEquals(List.of("Owner: exclusiongone has left the campaign. No-Play list updated."),
              campaign.messages());
    }

    @Test
    void listThatIsTooLongLosesItsLastEntries() {
        ExclusionList list = new ExclusionList();

        list.playerExcludeFromString("exclusionann$exclusionbob$exclusioncid$", "$");

        assertEquals(List.of("exclusionann", "exclusionbob"), list.getPlayerExcludes());
    }

    @Test
    @Disabled("Bug: with NoPlaysFromAdminsCountForMax the list is only cut if the player's own part is too long")
    void entriesOfAdminsCountForTheMaximum() {
        campaign.set("NoPlaysFromAdminsCountForMax", true);
        ExclusionList list = new ExclusionList();
        list.addExclude(true, "exclusioncid");

        list.playerExcludeFromString("exclusionann$exclusionbob$", "$");

        assertEquals(List.of("exclusionann"), list.getPlayerExcludes());
    }
}
