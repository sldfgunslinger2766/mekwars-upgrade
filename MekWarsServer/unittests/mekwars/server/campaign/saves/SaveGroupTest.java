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
package mekwars.server.campaign.saves;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.spy;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Comparator;
import java.util.List;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.stream.Stream;

import mekwars.common.flags.PlayerFlags;
import mekwars.server.campaign.SHouse;
import mekwars.server.campaign.SPlayer;
import mekwars.server.campaign.TestCampaign;
import mekwars.server.util.MWPasswdRecord;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/** Tests that everything that one action changes is saved together. */
class SaveGroupTest {
    private static final Path PLAYERS = Path.of("campaign", "players");
    private static final Path FACTIONS = Path.of("campaign", "factions");
    private static final Path TOP_IDS = Path.of("campaign", "topserverid.dat");

    private TestCampaign campaign;
    private SHouse davion;
    private SPlayer hanse;
    private SPlayer ardan;

    @BeforeEach
    void createPlayers() throws IOException {
        SavedFile.forgetState();
        Files.createDirectories(PLAYERS);
        Files.createDirectories(FACTIONS);
        campaign = new TestCampaign();
        davion = new SHouse(1, "GroupTestDavion", "#FFFF00", 4, 5, "FS");
        campaign.main().getData().addHouse(davion);
        doReturn(davion).when(campaign.main()).getHouseFromPartialString(anyString());
        doReturn(davion).when(campaign.main()).getHouseFromPartialString(anyString(), any());
        doReturn(new PlayerFlags()).when(campaign.main()).getDefaultPlayerFlags();
        hanse = createPlayer("GroupTestHanse");
        ardan = createPlayer("GroupTestArdan");
    }

    @AfterEach
    void deleteFiles() throws IOException {
        for (Path folder : List.of(PLAYERS, FACTIONS)) {
            try (Stream<Path> files = Files.list(folder)) {
                for (Path file : files.filter(path -> path.getFileName().toString().startsWith("grouptest"))
                                       .sorted(Comparator.reverseOrder()).toList()) {
                    Files.delete(file);
                }
            }
        }
        Files.deleteIfExists(TOP_IDS);
        Files.deleteIfExists(Path.of("campaign", "topserverid.bak"));
        campaign.close();
        SavedFile.forgetState();
    }

    @Test
    void nothingOfATradeIsSavedBeforeItsEnd() throws IOException {
        String hanseBefore = read(hanse);
        String ardanBefore = read(ardan);

        try (SaveGroup trade = SaveGroup.begin()) {
            hanse.addMoney(-40);
            assertEquals(hanseBefore, read(hanse), "A crash at this moment would lose the money");
            ardan.addMoney(40);
            assertEquals(hanseBefore, read(hanse));
            assertEquals(ardanBefore, read(ardan));
        }

        assertEquals(60, load(hanse).getMoney());
        assertEquals(140, load(ardan).getMoney());
        assertFalse(Files.exists(SavedFile.PENDING));
    }

    @Test
    void groupWithinAGroupIsPartOfIt() throws IOException {
        String before = read(hanse);
        try (SaveGroup command = SaveGroup.begin()) {
            try (SaveGroup battle = SaveGroup.begin()) {
                hanse.addMoney(1);
            }
            assertEquals(before, read(hanse));
        }
        assertEquals(101, load(hanse).getMoney());
    }

    @Test
    void withoutAGroupPlayersAreSavedAtOnce() {
        hanse.addMoney(5);

        assertEquals(105, load(hanse).getMoney());
    }

    @Test
    void failedActionIsSavedAsFarAsItWent() {
        assertThrows(IllegalStateException.class, () -> {
            try (SaveGroup command = SaveGroup.begin()) {
                hanse.addMoney(7);
                throw new IllegalStateException("test");
            }
        });

        assertEquals(107, load(hanse).getMoney());
    }

    @Test
    void factionsAndNumbersAreSavedWithThePlayer() throws IOException {
        Path faction = FACTIONS.resolve("grouptestdavion.dat");
        davion.addMoney(3);
        assertFalse(Files.exists(faction), "Factions are saved regularly");
        campaign.main().setCurrentUnitID(4711);

        try (SaveGroup purchase = SaveGroup.begin()) {
            hanse.addMoney(-10);
            davion.addMoney(10);
        }

        assertTrue(Files.readString(faction).startsWith("GroupTestDavion|" + davion.getMoney() + "|"),
              Files.readString(faction));
        assertEquals("4711", Files.readString(TOP_IDS).lines().findFirst().orElseThrow());
    }

    @Test
    void removedFactionDoesNotComeBack() {
        try (SaveGroup command = SaveGroup.begin()) {
            davion.addMoney(10);
            campaign.main().getData().removeHouse(davion.getId());
        }

        assertFalse(Files.exists(FACTIONS.resolve("grouptestdavion.dat")));
    }

    @Test
    void changedPlayerIsFoundBeforeTheFileIsWritten() {
        try (SaveGroup command = SaveGroup.begin()) {
            hanse.addMoney(9);
            assertSame(hanse, PlayerFiles.load("grouptesthanse"));

            PlayerFiles.delete(hanse.getName());
            assertNull(PlayerFiles.load(hanse.getName()));
            assertFalse(PlayerFiles.exists(hanse.getName()));
            assertTrue(Files.exists(getFile(hanse)), "Deleted with the rest of the action");
        }

        assertFalse(Files.exists(getFile(hanse)));
        assertFalse(PlayerFiles.exists("GroupTestHanse"));
    }

    @Test
    void renamedPlayerHasOneFile() {
        Path oldFile = getFile(hanse);
        try (SaveGroup command = SaveGroup.begin()) {
            hanse.addMoney(1);
            hanse.setName("GroupTestRenamed");
            PlayerFiles.save(hanse);
            assertTrue(PlayerFiles.exists("GroupTestRenamed"));
            PlayerFiles.delete("GroupTestHanse");
        }

        assertFalse(Files.exists(oldFile));
        assertEquals(101, load(hanse).getMoney());
    }

    @Test
    void playerWhoCannotBeSavedIsNotDeleted() {
        SPlayer broken = spy(hanse);
        doThrow(new IllegalStateException("test")).when(broken).toSaveText();
        broken.setName("GroupTestRenamed");

        try (SaveGroup command = SaveGroup.begin()) {
            PlayerFiles.save(broken);
            PlayerFiles.delete("GroupTestHanse");
        }

        assertEquals(100, PlayerFiles.load("GroupTestHanse").getMoney());
    }

    /** One player trades, and another command changes the same player at the same time. */
    @Test
    void anotherThreadLeavesASharedPlayerToTheTrade() throws Exception {
        String before = read(hanse);
        SPlayer other = createPlayer("GroupTestOther");
        String otherBefore = read(other);
        try (ExecutorService executor = Executors.newSingleThreadExecutor()) {
            try (SaveGroup trade = SaveGroup.begin()) {
                hanse.addMoney(-40);
                executor.submit(() -> {
                    try (SaveGroup command = SaveGroup.begin()) {
                        hanse.addMoney(-1);
                        other.addMoney(1);
                    }
                }).get();
                assertEquals(before, read(hanse), "Half of the trade must not be saved");
                assertEquals(otherBefore, read(other), "It belongs to a change of the shared player");
                ardan.addMoney(40);
            }
        }

        assertEquals(59, load(hanse).getMoney());
        assertEquals(101, load(other).getMoney());
        assertEquals(140, load(ardan).getMoney());
    }

    @Test
    void manyTradesAtTheSameTimeLoseNothing() throws Exception {
        List<SPlayer> players = List.of(hanse, ardan, createPlayer("GroupTestThree"), createPlayer("GroupTestFour"));
        int threads = 4;
        try (ExecutorService executor = Executors.newFixedThreadPool(threads)) {
            for (int i = 0; i < 200; i++) {
                SPlayer from = players.get(i % 4);
                SPlayer to = players.get((i * 7 + 1 + i / 4) % 4);
                executor.submit(() -> {
                    try (SaveGroup trade = SaveGroup.begin()) {
                        synchronized (players) {
                            from.addMoney(-1);
                            to.addMoney(1);
                        }
                    }
                });
            }
        }

        int total = 0;
        for (SPlayer player : players) {
            assertEquals(player.getMoney(), load(player).getMoney(), "The newest state is in the file");
            total += player.getMoney();
        }
        assertEquals(400, total);
        assertFalse(Files.exists(SavedFile.PENDING));
    }

    private SPlayer createPlayer(String name) {
        SPlayer player = new SPlayer();
        player.setName(name);
        player.setPassword(new MWPasswdRecord(name, 5, "abcdef", 4000, ""));
        player.setMyHouse(davion);
        player.addMoney(100);
        PlayerFiles.save(player);
        return player;
    }

    private static SPlayer load(SPlayer player) {
        return PlayerFiles.load(player.getName());
    }

    private static String read(SPlayer player) throws IOException {
        return Files.readString(getFile(player));
    }

    private static Path getFile(SPlayer player) {
        return PlayerFiles.getFile(player.getName());
    }
}
