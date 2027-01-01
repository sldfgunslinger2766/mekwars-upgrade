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
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyBoolean;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.ArgumentMatchers.same;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.doThrow;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.Vector;

import mekwars.common.campaign.fronts.FrontBattle;
import mekwars.common.campaign.fronts.FrontBattle.Stage;
import mekwars.common.campaign.fronts.FrontParty;
import mekwars.common.campaign.fronts.FrontParty.Kind;
import mekwars.common.campaign.fronts.FrontSave;
import mekwars.common.campaign.fronts.FrontSide;
import mekwars.common.chaos.ChaosRules;
import mekwars.server.campaign.SArmy;
import mekwars.server.campaign.SHouse;
import mekwars.server.campaign.SPlayer;
import mekwars.server.campaign.TestCampaign;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/** Tests the way of two players from "ready" to the result of their battle. */
class FrontBattlesTest {
    private static final Path SUPPLIED = Path.of(System.getProperty("mekwars.templates"), "server-dist", "data", "fronts");

    @TempDir
    private Path saves;

    private TestCampaign campaign;
    private SHouse wolf;
    private SHouse comStar;
    private SFront front;
    private FrontLauncher launcher;
    private FrontBattles battles;
    private SPlayer ulric;
    private SPlayer focht;

    @BeforeEach
    void startCampaign() {
        campaign = new TestCampaign().set("UseFronts", true);
        wolf = new SHouse(11, "Clan Wolf", "#FFFF00", 4, 5, "CW");
        comStar = new SHouse(12, "ComStar", "#FFFFFF", 4, 5, "CS");
        campaign.main().getData().addHouse(wolf);
        campaign.main().getData().addHouse(comStar);
        Fronts fronts = Fronts.load(SUPPLIED, saves);
        doReturn(fronts).when(campaign.main()).getFronts();
        front = fronts.start(fronts.getDescription("ClanWolf"), new FrontParty(Kind.FACTION, 11, "Clan Wolf"),
              new FrontParty(Kind.FACTION, 12, "ComStar"), new ChaosRules(campaign.main()::getConfig)).orElseThrow();
        launcher = mock(FrontLauncher.class);
        when(launcher.findProblem(any(), any())).thenReturn(Optional.empty());
        when(launcher.findProblem(any(), anyString(), anyBoolean())).thenReturn(Optional.empty());
        battles = new FrontBattles(fronts, launcher);
        ulric = login("Ulric", 21, wolf);
        focht = login("Focht", 31, comStar);
    }

    @AfterEach
    void closeCampaign() throws IOException {
        campaign.close();
        Files.deleteIfExists(Path.of("campaign", "topserverid.dat"));
        Files.deleteIfExists(Path.of("campaign", "topserverid.bak"));
    }

    private SPlayer login(String name, int number, SHouse house) {
        SPlayer player = campaign.mockPlayer(name, house);
        when(player.getPlayerId()).thenReturn(number);
        when(player.getDutyStatus()).thenReturn(SPlayer.STATUS_RESERVE);
        house.getReservePlayers().put(name.toLowerCase(Locale.ROOT), player);
        // the track allows 33% of 40,000 BV, and the other side the same again
        SArmy small = mockArmy(1, 13_000);
        SArmy large = mockArmy(2, 20_000);
        when(player.getArmies()).thenReturn(new Vector<>(List.of(small, large)));
        when(player.getArmy(1)).thenReturn(small);
        when(player.getArmy(2)).thenReturn(large);
        return player;
    }

    private static SArmy mockArmy(int id, int battleValue) {
        SArmy army = mock(SArmy.class);
        when(army.getID()).thenReturn(id);
        when(army.getName()).thenReturn("Star");
        when(army.getBV()).thenReturn(battleValue);
        when(army.getUnits()).thenReturn(new Vector<>());
        return army;
    }

    private void makeBothReady() {
        battles.setReady(focht, "ClanWolf");
        battles.setReady(ulric, "ClanWolf");
    }

    private FrontBattle getBattle() {
        return front.getSave().battles().getFirst();
    }

    private String getMessages() {
        return String.join("\n", campaign.messages());
    }

    private static FrontReference reference(FrontBattle battle) {
        return new FrontReference("ClanWolf", battle.number());
    }

    @Test
    void twoPlayersFightAndTheFrontMoves() {
        makeBothReady();
        // the dice show 1: the invader, who has the momentum, attacks and chooses first
        FrontBattle battle = getBattle();
        assertEquals(FrontSide.INVADER, battle.attacker());
        assertEquals(21, battle.invader());

        battles.chooseArmy(ulric, 1);
        verify(ulric).lockArmy(1);
        battles.chooseArmy(focht, 1);

        SArmy attackingArmy = ulric.getArmy(1);
        SArmy defendingArmy = focht.getArmy(1);
        verify(launcher).launch(any(), any(), any(), same(ulric), same(attackingArmy), same(focht), same(defendingArmy));
        assertEquals(Stage.RUNNING, getBattle().stage());

        battles.onResult(reference(battle), true);

        FrontSave save = front.getSave();
        assertEquals(List.of(), save.battles());
        assertEquals(1, save.state().regionsDone());
        assertTrue(getMessages().contains("Clan Wolf has won a battle"), getMessages());
    }

    @Test
    void theWinnerIsFoundByTheRoleAndNotByTheSide() {
        // the dice show 6: the defender of the front attacks
        doReturn(5).when(campaign.main()).getRandomNumber(anyInt());
        makeBothReady();
        assertEquals(FrontSide.DEFENDER, getBattle().attacker());

        battles.onResult(reference(getBattle()), false);

        assertTrue(getMessages().contains("Clan Wolf has won a battle"), getMessages());
    }

    @Test
    void aDrawDecidesNothing() {
        makeBothReady();

        battles.onResult(reference(getBattle()), null);

        assertEquals(0, front.getSave().state().regionsDone());
        assertEquals(1, front.getSave().state().battles());
    }

    @Test
    void theSecondPlayerWaitsForTheFirst() {
        makeBothReady();

        battles.chooseArmy(focht, 1);
        assertTrue(getMessages().contains("Focht: AM:Your opponent chooses an army first."), getMessages());
        verify(focht, never()).lockArmy(anyInt());
    }

    @Test
    void anArmyThatIsTooLargeIsRefused() {
        makeBothReady();

        battles.chooseArmy(ulric, 2);
        assertTrue(getMessages().contains("too large"), getMessages());
        battles.chooseArmy(ulric, 3);
        battles.chooseArmy(focht, 1);

        verify(launcher, never()).launch(any(), any(), any(), any(), any(), any(), any());
    }

    @Test
    void whoHasNoSuitableArmyCanMakeOne() {
        makeBothReady();
        assertFalse(getMessages().contains("None of your armies"), getMessages());
        Vector<SArmy> armies = focht.getArmies();
        SArmy small = armies.removeFirst();

        battles.chooseArmy(ulric, 1);
        assertTrue(getMessages().contains("None of your armies is possible"), getMessages());

        armies.add(small);
        campaign.messages().clear();
        battles.showArmies(focht);
        assertTrue(getMessages().contains("frontarmy#1"), getMessages());
        assertFalse(getMessages().contains("None of your armies"), getMessages());
    }

    @Test
    void anArmyThatTheOperationDoesNotAllowIsRefused() {
        makeBothReady();
        when(launcher.findProblem(any(), eq("Front"), eq(true))).thenReturn(Optional.of("AM:Damaged"));

        battles.chooseArmy(ulric, 1);

        verify(ulric, never()).lockArmy(1);
        assertTrue(getMessages().contains("Ulric: AM:Damaged"));
    }

    @Test
    void whoCannotPayTheTrackCannotFight() {
        makeBothReady();
        when(launcher.findMissingPoints(any(), any(), any(), same(ulric))).thenReturn(Optional.of("AM:Too few WP"));

        battles.chooseArmy(ulric, 1);

        verify(ulric, never()).lockArmy(1);
        assertTrue(getMessages().contains("Ulric: AM:Too few WP"), getMessages());
    }

    @Test
    void whoCannotPayAnyTrackIsNotReady() {
        when(launcher.findMissingPoints(any(), any(), any(), same(ulric))).thenReturn(Optional.of("AM:Too few WP"));

        makeBothReady();

        assertEquals(List.of(), front.getSave().battles());
        assertTrue(getMessages().contains("Ulric: AM:Too few WP"), getMessages());
    }

    @Test
    void playersOfTheSameSideDoNotFightEachOther() {
        SPlayer natasha = login("Natasha", 22, wolf);

        battles.setReady(ulric, "ClanWolf");
        battles.setReady(natasha, "ClanWolf");
        assertEquals(List.of(), front.getSave().battles());

        battles.setReady(focht, "ClanWolf");
        assertEquals(21, getBattle().invader(), "Who has waited longer fights first");
    }

    @Test
    void whoHasLeftIsNoLongerReady() {
        battles.setReady(focht, "ClanWolf");
        comStar.getReservePlayers().remove("focht");

        battles.setReady(ulric, "ClanWolf");

        assertEquals(List.of(), front.getSave().battles());
    }

    @Test
    void playersCanChooseTheirOpponents() {
        campaign.set("FrontPairing", "Challenge");
        SPlayer victor = login("Victor", 32, comStar);
        makeBothReady();
        battles.setReady(victor, "ClanWolf");
        assertEquals(List.of(), front.getSave().battles());

        battles.challenge(ulric, "victor");

        assertEquals(32, getBattle().defender());
        battles.challenge(ulric, "Focht");
        assertEquals(1, front.getSave().battles().size());
    }

    @Test
    void whoIsReadyCannotSpendAnythingOrFightSomewhereElse() {
        assertTrue(battles.getRefusal("REPAIRSHOP", "Focht").isEmpty());
        battles.setReady(focht, "ClanWolf");
        assertTrue(battles.getRefusal("REPAIRSHOP", "Focht").isPresent());
        assertTrue(battles.getRefusal("attack", "Focht").isPresent());
        assertTrue(battles.getRefusal("MAIL", "Focht").isEmpty());

        battles.cancelReady(focht);
        assertTrue(battles.getRefusal("REPAIRSHOP", "Focht").isEmpty());

        makeBothReady();
        assertTrue(battles.getRefusal("EXCHANGEPOINTS", "Ulric").isPresent());
    }

    @Test
    void strangersCannotFight() {
        SHouse davion = new SHouse(13, "Davion", "#FFFFFF", 4, 5, "FS");
        campaign.main().getData().addHouse(davion);

        battles.setReady(login("Hanse", 41, davion), "ClanWolf");

        assertTrue(getMessages().contains("You do not fight on the front"), getMessages());
    }

    @Test
    void withoutThePlanetNobodyIsReady() {
        when(launcher.findProblem(any(), any())).thenReturn(Optional.of("AM:No planet"));

        makeBothReady();

        assertEquals(List.of(), front.getSave().battles());
    }

    @Test
    void afterACancelledOperationTheDiceStay() {
        makeBothReady();
        FrontBattle battle = getBattle();
        battles.chooseArmy(ulric, 1);
        battles.chooseArmy(focht, 1);

        battles.onCancelled(reference(battle));

        assertEquals(battle.track(), getBattle().track());
        assertEquals(Stage.FORCES, getBattle().stage());
        verify(ulric).lockArmy(-1);
        battles.chooseArmy(focht, 1);
        assertTrue(getMessages().contains("Focht: AM:Your opponent chooses an army first."));
    }

    @Test
    void aBattleThatCannotBeginGivesTheArmiesBack() {
        doThrow(new IllegalStateException("test")).when(launcher).launch(any(), any(), any(), any(), any(), any(), any());
        makeBothReady();
        battles.chooseArmy(ulric, 1);

        battles.chooseArmy(focht, 1);

        assertEquals(Stage.FORCES, getBattle().stage());
        verify(ulric).lockArmy(-1);
    }

    private void letTimePass() {
        // the battle began in 1970
        front.setStageAt(getBattle().number(), Stage.FORCES, 0);
    }

    @Test
    void whoChoosesTooLateLoses() {
        makeBothReady();
        battles.checkTime();
        assertEquals(1, front.getSave().battles().size());
        battles.chooseArmy(ulric, 1);
        letTimePass();

        battles.checkTime();

        assertEquals(List.of(), front.getSave().battles());
        assertTrue(getMessages().contains("ComStar did not choose"), getMessages());
        assertTrue(getMessages().contains("Clan Wolf has won a battle"), getMessages());
    }

    @Test
    void lateBattlesCanBeCancelledInstead() {
        campaign.set("FrontLateLoses", false);
        makeBothReady();
        letTimePass();

        battles.checkTime();

        assertEquals(List.of(), front.getSave().battles());
        assertEquals(0, front.getSave().state().battles());
    }

    @Test
    void withoutALimitThereIsNoHurry() {
        campaign.set("FrontArmyMinutes", 0);
        makeBothReady();
        letTimePass();

        battles.checkTime();

        assertEquals(1, front.getSave().battles().size());
    }

    @Test
    void aBattleThatIsFoughtHasNoTimeLimit() {
        makeBothReady();
        front.setStageAt(getBattle().number(), Stage.RUNNING, 0);

        battles.checkTime();

        assertEquals(1, front.getSave().battles().size());
    }

    @Test
    void aDecidedRegionEndsOtherBattlesAndUnlocksTheirArmies() {
        makeBothReady();
        FrontBattle first = getBattle();
        SPlayer natasha = login("Natasha", 22, wolf);
        SPlayer victor = login("Victor", 32, comStar);
        battles.setReady(natasha, "ClanWolf");
        battles.setReady(victor, "ClanWolf");
        assertEquals(2, front.getSave().battles().size());

        battles.onResult(reference(first), true);

        assertEquals(List.of(), front.getSave().battles());
        verify(natasha).lockArmy(-1);
        assertTrue(getMessages().contains("Victor: AM:Your battle does not take place"), getMessages());
    }

    @Test
    void whoLogsInSeesTheArmiesAgain() {
        makeBothReady();
        campaign.messages().clear();

        battles.onLogin(ulric);

        assertTrue(getMessages().contains("frontarmy#1"), getMessages());
        assertFalse(getMessages().contains("frontarmy#2"), getMessages());
    }
}
