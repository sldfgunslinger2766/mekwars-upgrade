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
package mekwars.server.campaign.fronts;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.StringTokenizer;
import java.util.stream.Stream;

import mekwars.common.campaign.fronts.FrontBattle;
import mekwars.common.campaign.fronts.FrontBattle.Stage;
import mekwars.common.campaign.fronts.FrontParty;
import mekwars.common.campaign.fronts.FrontParty.Kind;
import mekwars.common.campaign.fronts.FrontSide;
import mekwars.common.campaign.fronts.FrontState.Outcome;
import mekwars.server.MWChatServer.auth.IAuthenticator;
import mekwars.server.campaign.SHouse;
import mekwars.server.campaign.SPlayer;
import mekwars.server.campaign.TestCampaign;
import mekwars.server.campaign.commands.Command;
import mekwars.server.campaign.commands.FrontStatusCommand;
import mekwars.server.campaign.commands.admin.AdminEndFrontCommand;
import mekwars.server.campaign.commands.admin.AdminStartFrontCommand;
import mekwars.server.campaign.commands.mod.ModFrontsCommand;
import mekwars.server.campaign.saves.SaveGroup;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/** Tests the campaigns on fronts: their files, and the commands for them. */
class FrontsTest {
    private static final Path SUPPLIED = Path.of(System.getProperty("mekwars.templates"), "server-dist", "data", "fronts");

    @TempDir
    private Path folder;

    private Path descriptions;
    private Path saves;
    private TestCampaign campaign;
    private Fronts fronts;

    @BeforeEach
    void createFronts() throws IOException {
        descriptions = Files.createDirectory(folder.resolve("data"));
        // a new server has no such folder
        saves = folder.resolve("saves");
        for (String name : List.of("tracks.xml", "ClanWolf.xml", "ClanSmokeJaguar.xml")) {
            Files.copy(SUPPLIED.resolve(name), descriptions.resolve(name));
        }
        campaign = new TestCampaign().set("UseFronts", true);
        SHouse wolf = new SHouse(11, "Clan Wolf", "#FFFF00", 4, 5, "CW");
        SHouse comStar = new SHouse(12, "ComStar", "#FFFFFF", 4, 5, "CS");
        campaign.main().getData().addHouse(wolf);
        campaign.main().getData().addHouse(comStar);
        doAnswer(call -> Stream.of(wolf, comStar).filter(faction -> faction.getName().equals(call.getArgument(0)))
                               .findFirst().orElse(null)).when(campaign.main()).getHouseFromPartialString(anyString(), any());
        SPlayer ulric = campaign.mockPlayer("Ulric", wolf);
        when(ulric.getPlayerId()).thenReturn(5);
        campaign.mockPlayer("Unsaved", wolf);
        when(campaign.server().getUserLevel(anyString())).thenReturn(IAuthenticator.ADMIN);
        restart();
    }

    @AfterEach
    void closeCampaign() throws IOException {
        campaign.close();
        // each action also saves the last numbers of units
        Files.deleteIfExists(Path.of("campaign", "topserverid.dat"));
        Files.deleteIfExists(Path.of("campaign", "topserverid.bak"));
    }

    private void restart() {
        fronts = Fronts.load(descriptions, saves);
        doReturn(fronts).when(campaign.main()).getFronts();
    }

    private String send(Command command, String arguments) {
        campaign.messages().clear();
        command.process(new StringTokenizer(arguments, "#"), "Focht");
        return String.join("\n", campaign.messages());
    }

    private SFront start(String arguments) {
        send(new AdminStartFrontCommand(), arguments);
        return fronts.getCampaign("ClanWolf");
    }

    private static void fight(SFront front, FrontSide winner) {
        front.finishBattle(front.startBattle(21, 22, () -> 3).number(), winner);
    }

    private void damage(String text) throws IOException {
        Files.writeString(saves.resolve("ClanWolf.xml"), text);
    }

    @Test
    void aCampaignGoesOnAfterARestart() {
        SFront front = start("clanwolf");
        fight(front, FrontSide.INVADER);
        front.choose("PozoristuMountains");

        restart();

        SFront loaded = fronts.getCampaign("ClanWolf");
        assertEquals(front.getSave(), loaded.getSave());
        assertEquals("PozoristuMountains", loaded.getSave().state().region());
        assertEquals(new FrontParty(Kind.FACTION, 11, "Clan Wolf"), loaded.getSave().invader());
        assertEquals(List.of(), fronts.getProblems());
    }

    @Test
    void aBattleGoesOnAfterARestartWithTheSameDice() {
        SFront front = start("ClanWolf");
        FrontBattle battle = front.startBattle(21, 22, () -> 5);
        front.setStage(battle.number(), Stage.RUNNING);

        restart();

        FrontBattle loaded = fronts.getCampaign("ClanWolf").getSave().findBattleOf(22).orElseThrow();
        assertEquals(battle.track(), loaded.track());
        assertEquals(FrontSide.DEFENDER, loaded.attacker());
        assertEquals(Stage.FORCES, loaded.stage(), "The server does not save battles that are fought");
    }

    @Test
    void theRulesAreThoseFromTheBeginning() {
        campaign.set("FrontWinsPerRegion", 2).set("ChaosForceSize", "Binary");
        start("ClanWolf");
        campaign.set("FrontWinsPerRegion", 1).set("ChaosForceSize", "Star");

        restart();

        SFront loaded = fronts.getCampaign("ClanWolf");
        assertEquals(2, loaded.getCampaign().rules().winsPerRegion());
        assertEquals("Binary", loaded.getSave().size());
        assertEquals(80_000, loaded.getSave().forces().budget());
    }

    @Test
    void aBattleIsOnlySavedAtTheEndOfTheAction() {
        SFront front = start("ClanWolf");
        try (SaveGroup result = SaveGroup.begin()) {
            fight(front, FrontSide.DEFENDER);
            assertTrue(Fronts.load(descriptions, saves).getCampaign("ClanWolf").isRunning(),
                  "A crash at this moment would undo the whole battle");
        }
        restart();
        assertEquals(Outcome.DEFENDER_WINS, fronts.getCampaign("ClanWolf").getSave().state().outcome());
    }

    @Test
    void aChangeWithoutAnActionIsRefused() {
        SFront front = start("ClanWolf");

        assertThrows(IllegalStateException.class, () -> SaveGroup.addFront(front));
    }

    @Test
    void aDamagedFileIsReplacedByItsBackup() throws IOException {
        SFront front = start("ClanWolf");
        fight(front, null);
        fight(front, null);
        damage("<frontCampaign version=\"1\" front=\"ClanWolf\"/>\n");

        restart();

        assertEquals(1, fronts.getCampaign("ClanWolf").getSave().state().battles());
        assertFalse(fronts.isLocked("ClanWolf"));
        try (Stream<Path> files = Files.list(saves)) {
            assertEquals(1, files.filter(file -> file.toString().endsWith(".damaged")).count());
        }
    }

    @Test
    void aFrontStandsStillIfTheBackupIsDamagedToo() throws IOException {
        start("ClanWolf");
        damage("<frontCampaign");

        restart();

        assertNull(fronts.getCampaign("ClanWolf"));
        assertTrue(fronts.isLocked("clanwolf"));
        assertTrue(send(new AdminStartFrontCommand(), "ClanWolf").contains("stands still"));
        assertNull(fronts.getCampaign("ClanWolf"), "It must never begin again by itself");
        assertEquals("<frontCampaign", Files.readString(saves.resolve("ClanWolf.xml")));
        assertTrue(send(new FrontStatusCommand(), "ClanWolf").contains("stands still"));
        assertTrue(send(new ModFrontsCommand(), "").contains("ClanWolf.xml"));
    }

    @Test
    void aFrontStandsStillIfOnlyTheBackupIsLeft() throws IOException {
        fight(start("ClanWolf"), null);
        Files.delete(saves.resolve("ClanWolf.xml"));

        restart();

        assertTrue(fronts.isLocked("ClanWolf"));
    }

    @Test
    void aFrontStandsStillIfItsDescriptionHasLostTheRegion() throws IOException {
        start("ClanWolf");
        Path file = descriptions.resolve("ClanWolf.xml");
        Files.writeString(file, Files.readString(file).replace("NewPannonianPlains", "OldPlains"));

        restart();

        assertTrue(fronts.isLocked("ClanWolf"));
        assertTrue(fronts.getProblems().getFirst().contains("NewPannonianPlains"), fronts.getProblems().getFirst());
    }

    @Test
    void anErrorInADescriptionLeavesTheOtherFronts() throws IOException {
        Files.writeString(descriptions.resolve("Broken.xml"), "<front/>");
        Files.copy(descriptions.resolve("ClanWolf.xml"), descriptions.resolve("Copy.xml"));

        restart();

        assertEquals(2, fronts.getDescriptions().size());
        assertEquals(2, fronts.getProblems().size());
    }

    @Test
    void theStaffHearsOfProblemsWhenTheyLogIn() throws IOException {
        Files.writeString(descriptions.resolve("Broken.xml"), "<front/>");
        restart();
        SPlayer player = mock(SPlayer.class);
        when(player.getName()).thenReturn("Focht");

        campaign.messages().clear();
        FrontOrders.onLogin(player);
        assertEquals(1, campaign.messages().size());

        campaign.messages().clear();
        when(campaign.server().getUserLevel(anyString())).thenReturn(IAuthenticator.NONE);
        FrontOrders.onLogin(player);
        assertEquals(List.of(), campaign.messages());
    }

    @Test
    void aPlayerCanFightAgainstAFaction() {
        SFront front = start("ClanWolf#player:Ulric#ComStar");

        assertEquals(new FrontParty(Kind.PLAYER, 5, "Ulric"), front.getSave().invader());
        fronts.rename(new FrontParty(Kind.PLAYER, 5, "Ulric Kerensky"));
        restart();
        assertEquals("Ulric Kerensky", fronts.getCampaign("ClanWolf").getSave().invader().name());
    }

    @Test
    void sidesThatCannotFightAreRefused() {
        assertNull(start("ClanWolf#player:Unsaved"));
        assertNull(start("ClanWolf#player:Nobody"));
        assertNull(start("ClanWolf#ComStar#ComStar"));
        assertNull(start("ClanWolf#NoSuchFaction"));
        assertTrue(send(new AdminStartFrontCommand(), "NoSuchFront").contains("NoSuchFront"));
        assertTrue(send(new AdminStartFrontCommand(), "").contains("adminstartfront#"));
    }

    @Test
    void theStaffEndsACampaignAndBeginsTheNext() {
        SFront first = start("ClanWolf");
        assertTrue(send(new AdminStartFrontCommand(), "ClanWolf").contains("has not ended"));
        assertTrue(send(new AdminEndFrontCommand(), "ClanWolf#NOBODY").contains("adminendfront#"));
        assertTrue(first.isRunning());

        String messages = send(new AdminEndFrontCommand(), "ClanWolf#defender");
        assertTrue(messages.contains("ComStar has won"), messages);
        assertTrue(messages.contains("*: "), "Everybody hears of it");
        restart();
        assertEquals(Outcome.DEFENDER_WINS, fronts.getCampaign("ClanWolf").getSave().state().outcome());
        assertTrue(send(new AdminEndFrontCommand(), "ClanWolf#DRAW").contains("already ended"));

        assertTrue(start("ClanWolf").isRunning());
        first.end(null);
        restart();
        assertTrue(fronts.getCampaign("ClanWolf").isRunning(), "The first campaign must not overwrite the second one");
    }

    @Test
    void everybodyCanAskHowTheFrontsStand() {
        assertTrue(send(new FrontStatusCommand(), "").contains("no campaign"));
        SFront front = start("ClanWolf");
        assertNotNull(front);
        assertTrue(send(new FrontStatusCommand(), "").contains("New Pannonian Plains"));
        String details = send(new FrontStatusCommand(), "ClanWolf");
        assertTrue(details.contains("Momentum: Clan Wolf"), details);
        assertTrue(details.contains("Objectives of the invader: 0 of 2"), details);

        fight(front, FrontSide.INVADER);
        assertTrue(send(new FrontStatusCommand(), "ClanWolf").contains("Golija Palisades, Pozoristu Mountains"));
        String all = send(new ModFrontsCommand(), "");
        assertTrue(all.contains("ClanSmokeJaguar") && all.contains("no campaign so far"), all);
    }

    @Test
    void withoutTheSettingNobodyCanUseFronts() {
        campaign.set("UseFronts", false);

        assertNull(start("ClanWolf"));
        assertTrue(send(new FrontStatusCommand(), "").contains("does not use fronts"));
    }

    @Test
    void playersCannotBeginACampaign() {
        when(campaign.server().getUserLevel(anyString())).thenReturn(IAuthenticator.NONE);

        assertNull(start("ClanWolf"));
    }
}
