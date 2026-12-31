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
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyBoolean;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.spy;
import static org.mockito.Mockito.when;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.StringTokenizer;
import java.util.stream.Stream;

import mekwars.common.flags.PlayerFlags;
import mekwars.server.MWChatServer.MWChatClient;
import mekwars.server.MWChatServer.MWChatServer;
import mekwars.server.MWChatServer.auth.LockedAccountException;
import mekwars.server.MWChatServer.auth.PasswdAuthenticator;
import mekwars.server.MWChatServer.auth.SignOnThrottle;
import mekwars.server.campaign.SHouse;
import mekwars.server.campaign.SPlayer;
import mekwars.server.campaign.TestCampaign;
import mekwars.server.campaign.commands.EnrollCommand;
import mekwars.server.util.ConnectionLimits;
import mekwars.server.util.MWPasswdRecord;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

/** Tests that no player loses the saved data, whatever happens to the file. */
class PlayerFilesTest {
    private static final Path FOLDER = Path.of("campaign", "players");
    private static final Path FILE = FOLDER.resolve("savetest.dat");
    private static final Path TOP_IDS = Path.of("campaign", "topserverid.dat");
    private static final String NAME = "SaveTest";

    private TestCampaign campaign;
    private SHouse davion;

    @BeforeEach
    void createCampaign() throws IOException {
        Files.createDirectories(FOLDER);
        campaign = new TestCampaign();
        davion = new SHouse(1, "Davion", "#FFFF00", 4, 5, "FS");
        doReturn(davion).when(campaign.main()).getHouseFromPartialString(anyString());
        doReturn(davion).when(campaign.main()).getHouseFromPartialString(anyString(), any());
        doReturn(new PlayerFlags()).when(campaign.main()).getDefaultPlayerFlags();
        doAnswer(call -> PlayerFiles.load(call.getArgument(0))).when(campaign.main())
              .getPlayer(anyString(), anyBoolean(), anyBoolean());
    }

    @AfterEach
    void deleteFiles() throws IOException {
        try (Stream<Path> files = Files.list(FOLDER)) {
            for (Path file : files.filter(path -> path.getFileName().toString().startsWith("savetest")).toList()) {
                Files.delete(file);
            }
        }
        Files.deleteIfExists(TOP_IDS);
        Files.deleteIfExists(Path.of("campaign", "topserverid.bak"));
        // without a file nobody is locked
        PlayerFiles.load(NAME);
        campaign.close();
    }

    @Test
    void playerIsSavedAndLoaded() {
        save(100);

        SPlayer loaded = PlayerFiles.load("SAVETEST");

        assertEquals(NAME, loaded.getName());
        assertEquals(100, loaded.getMoney());
        assertEquals("abcdef", loaded.getPassword().getPasswd());
        assertNull(PlayerFiles.load("SaveTestOther"));
    }

    @ParameterizedTest
    @ValueSource(strings = { "a/b:c", "a*b", "a?b", "\0" })
    void nameThatNoFileCanHaveIsNoPlayer(String name) {
        assertNull(PlayerFiles.load(name));
        assertFalse(PlayerFiles.isLocked(name));
    }

    @Test
    void errorWhileSavingKeepsTheFile() {
        save(100);
        SPlayer broken = mock(SPlayer.class);
        when(broken.getName()).thenReturn(NAME);
        doThrow(new IllegalStateException("test")).when(broken).toString(anyBoolean());

        PlayerFiles.save(broken);

        assertEquals(100, PlayerFiles.load(NAME).getMoney());
    }

    @Test
    void backupReplacesEveryKindOfDamagedFile() throws IOException {
        save(100);
        save(200);
        String text = Files.readString(FILE);
        List<String> damagedTexts = List.of("", text.substring(0, text.length() / 2), "CP~SaveTest~1~2\n",
              "CP~SaveTest~1~2~no number~0\n", "x\n");

        for (String damaged : damagedTexts) {
            campaign.messages().clear();
            Files.writeString(FILE, damaged);

            assertEquals(100, PlayerFiles.load(NAME).getMoney(), damaged);

            assertFalse(PlayerFiles.isLocked(NAME));
            assertEquals(1, countStaffMessages());
            assertEquals(100, PlayerFiles.load(NAME).getMoney(), "The backup is now the file");
        }
        assertTrue(files().stream().anyMatch(name -> name.endsWith(".damaged")));
    }

    @Test
    void playerWithoutUsableFileIsLockedUntilItIsRepaired() throws IOException {
        save(100);
        String good = Files.readString(FILE);
        SPlayer player = PlayerFiles.load(NAME);
        String damaged = good.substring(0, good.length() - 10);
        Files.writeString(FILE, damaged);

        assertNull(PlayerFiles.load(NAME));
        assertNull(PlayerFiles.load(NAME));

        assertTrue(PlayerFiles.isLocked(NAME));
        assertEquals(List.of("savetest"), PlayerFiles.getLocked());
        assertEquals(1, countStaffMessages(), "The staff is told once");
        PlayerFiles.save(player);
        assertEquals(damaged, Files.readString(FILE));

        Files.writeString(FILE, good);
        assertEquals(100, PlayerFiles.load(NAME).getMoney());
        assertFalse(PlayerFiles.isLocked(NAME));
    }

    @Test
    void nobodyGetsTheNameOfALockedPlayer() throws IOException {
        Files.writeString(FILE, "half");
        PasswdAuthenticator open = new PasswdAuthenticator(mock(MWChatServer.class), true, false,
              new SignOnThrottle(new ConnectionLimits(1, 1, 1, 1, 100, 60)));
        MWChatClient client = mock(MWChatClient.class);
        when(client.getUserId()).thenReturn(NAME);
        when(client.getHost()).thenReturn("192.0.2.1");

        assertThrows(LockedAccountException.class, () -> open.authenticate(client, ""));
        assertThrows(LockedAccountException.class, () -> open.authenticate(client, "guess"));
        doReturn(null).when(campaign.main()).getHouseForPlayer(NAME);
        new EnrollCommand().process(new StringTokenizer(""), NAME);

        assertEquals("half", Files.readString(FILE));
        assertTrue(campaign.messages().contains(NAME + ": " + PlayerFiles.getText("locked")));
    }

    @Test
    void playerKeepsAFactionThatCouldNotBeLoaded() throws IOException {
        save(100);
        save(200);
        doReturn(null).when(campaign.main()).getHouseFromPartialString("Davion", null);
        assertNotNull(PlayerFiles.load(NAME), "The operator has removed the faction");

        davion.setName("SaveTestFaction");
        save(300);
        String text = Files.readString(FILE);
        doReturn(null).when(campaign.main()).getHouseFromPartialString("SaveTestFaction", null);
        PlayerFiles.addMissingFaction("savetestfaction.dat");

        assertNull(PlayerFiles.load(NAME));
        assertTrue(PlayerFiles.isLocked(NAME));
        assertEquals(text, Files.readString(FILE));
    }

    @Test
    void deletedPlayerDoesNotComeBack() throws IOException {
        save(100);
        save(200);

        PlayerFiles.delete(NAME);

        assertEquals(List.of(), files());
        assertFalse(PlayerFiles.exists(NAME));
        assertNull(PlayerFiles.load(NAME));
    }

    @Test
    void playersKeepTheirNumberWithEveryName() {
        save(100);
        SPlayer player = PlayerFiles.load(NAME);
        assertNotNull(player);
        int number = player.getPlayerId();
        assertTrue(number > 0);

        player.setName("SaveTestRenamed");
        PlayerFiles.save(player);

        assertEquals(number, PlayerFiles.load("SaveTestRenamed").getPlayerId());
        assertEquals(number, PlayerFiles.findHighestPlayerId());
        // a new player with the old name is somebody else
        PlayerFiles.delete(NAME);
        save(100);
        assertEquals(number + 1, PlayerFiles.load(NAME).getPlayerId());
    }

    @Test
    void playerOfAnOlderVersionGetsANumberOnce() throws IOException {
        save(100);
        String text = Files.readString(FILE);
        Files.writeString(FILE, text.replaceFirst("ID\\d+~", ""));
        assertFalse(Files.readString(FILE).contains("~ID"));

        SPlayer player = PlayerFiles.load(NAME);

        assertNotNull(player);
        assertEquals(100, player.getMoney());
        assertTrue(player.getPlayerId() > 0);
        assertTrue(Files.readString(FILE).contains("~ID" + player.getPlayerId() + "~"));
        assertEquals(player.getPlayerId(), PlayerFiles.load(NAME).getPlayerId());
    }

    @Test
    void numbersSurviveARestartEvenWithoutTheirFile() throws IOException {
        save(100);
        int number = PlayerFiles.load(NAME).getPlayerId();

        for (boolean isFileLost : new boolean[] { false, true }) {
            if (isFileLost) {
                // as in the backup of a server
                Files.delete(TOP_IDS);
            }
            SPlayer other = new SPlayer();
            try (TestCampaign restarted = new TestCampaign()) {
                restarted.main().loadTopUnitID();
                restarted.main().assignPlayerID(other);
                assertEquals(number + 1, other.getPlayerId());
                Files.writeString(TOP_IDS, "1%n1%n%d%n4%n".formatted(number));
            }
        }
    }

    private void save(int money) {
        SPlayer player = spy(new SPlayer());
        // saving is the task of the test
        doNothing().when(player).setSave();
        player.setName(NAME);
        player.setMyHouse(davion);
        player.addMoney(money);
        player.setPassword(new MWPasswdRecord(NAME, 5, "abcdef", 4000, ""));
        PlayerFiles.save(player);
    }

    private long countStaffMessages() {
        return campaign.messages().stream().filter(line -> line.startsWith("moderators: ")).count();
    }

    private static List<String> files() throws IOException {
        try (Stream<Path> files = Files.list(FOLDER)) {
            return files.map(path -> path.getFileName().toString()).filter(name -> name.startsWith("savetest"))
                         .sorted().toList();
        }
    }
}
