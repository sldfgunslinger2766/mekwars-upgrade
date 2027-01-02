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

package mekwars.server.campaign;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.doNothing;
import static org.mockito.Mockito.doReturn;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.never;
import static org.mockito.Mockito.spy;
import static org.mockito.Mockito.verify;
import static org.mockito.Mockito.when;

import java.util.List;

import mekwars.common.SubFaction;
import mekwars.common.Unit;
import mekwars.common.chaos.ContractTerms;
import mekwars.common.chaos.ContractType;
import mekwars.common.flags.PlayerFlags;
import mekwars.server.campaign.contracts.ContractSupport;
import mekwars.server.campaign.contracts.PlayerContract;
import mekwars.server.campaign.pilot.SPilot;
import mekwars.server.util.MWPasswdRecord;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

/** Tests the account of a player: money and other points, limits, technicians, rank, and saving. */
class SPlayerTest {
    private static final long LONG_AGO = 0;

    private TestCampaign campaign;
    private SHouse davion;
    private SPlayer player;

    @BeforeEach
    void createPlayer() {
        campaign = new TestCampaign();
        davion = spy(new SHouse(1, "Davion", "#FFFF00", 4, 5, "FS"));
        doReturn(davion).when(campaign.main()).getHouseFromPartialString(anyString());
        doReturn(davion).when(campaign.main()).getHouseFromPartialString(anyString(), any());
        doNothing().when(campaign.main()).forceSavePlayer(any());
        doReturn(new PlayerFlags()).when(campaign.main()).getDefaultPlayerFlags();
        // no unit has a limit
        doReturn(-1).when(davion).getUnitLimit(anyInt(), anyInt());

        player = new SPlayer();
        player.setName("Hanse");
        davion.getSmallPlayers().put("hanse", new SmallPlayer(0, 0, 1600, "Hanse", "", davion));
        campaign.addPlayer("Hanse", player);
        campaign.messages().clear();
    }

    @AfterEach
    void restoreCampaign() {
        campaign.close();
    }

    @Test
    void moneyIsNeverNegative() {
        player.addMoney(100);
        player.addMoney(-30);
        assertEquals(70, player.getMoney());

        player.addMoney(-71);
        assertEquals(0, player.getMoney());
        assertEquals("Hanse: PL|SM|0", campaign.messages().getLast());
    }

    @Test
    void newPlayersCannotSaveMuch() {
        campaign.set("MaxSOLCBills", 300).set("MaxSOLExp", 150);
        player.addMoney(400);
        player.addExperience(200, true);
        assertEquals(400, player.getMoney());
        assertEquals(200, player.getExperience());

        doReturn(true).when(davion).isNewbieHouse();
        player.addMoney(1);
        player.addExperience(1, true);
        assertEquals(300, player.getMoney());
        assertEquals(150, player.getExperience());
    }

    @Test
    void influenceAndRewardStayWithinTheirLimits() {
        campaign.set("InfluenceCeiling", 50).set("XPRewardCap", 20);

        player.addInfluence(40);
        player.addReward(15);
        assertEquals(40, player.getInfluence());
        assertEquals(15, player.getReward());

        player.addInfluence(40);
        player.addReward(15);
        assertEquals(50, player.getInfluence());
        assertEquals(20, player.getReward());

        player.addInfluence(-60);
        player.addReward(-30);
        assertEquals(0, player.getInfluence());
        assertEquals(0, player.getReward());
    }

    @Test
    void experienceEarnsRewardAndInfluence() {
        campaign.set("XPRollOverCap", 100).set("FluXPRollOverCap", 50);

        player.addExperience(90, false);
        assertEquals(0, player.getReward());
        assertEquals(1, player.getInfluence());

        player.addExperience(120, false);
        assertEquals(210, player.getExperience());
        assertEquals(2, player.getReward());
        assertEquals(10, player.getXpTillReward());
        assertEquals(4, player.getInfluence());
        assertEquals(10, player.getXpTillFlu());
    }

    @Test
    void experienceFromModeratorsEarnsNothing() {
        campaign.set("XPRollOverCap", 100).set("FluXPRollOverCap", 50);

        player.addExperience(500, true);
        player.addExperience(-600, false);

        assertEquals(0, player.getExperience());
        assertEquals(0, player.getReward());
        assertEquals(0, player.getInfluence());
        assertEquals(0, player.getXpTillReward());
    }

    @Test
    void othersSeeExperienceAndRating() {
        campaign.set("HideELO", false);

        player.addExperience(10, true);
        player.setRating(1612.345);

        assertTrue(campaign.messages().contains("*: PI|EX|Hanse|10"));
        assertTrue(campaign.messages().contains("*: PI|RA|Hanse|1612.35"), campaign.messages().toString());
        SmallPlayer entry = davion.getSmallPlayers().get("hanse");
        assertEquals(10, entry.getExperience());
        assertEquals(1612.345, entry.getRating());
    }

    @Test
    void ratingCanBeHidden() {
        campaign.set("HideELO", true);

        player.setRating(1700);

        assertEquals(1700, player.getRating());
        assertEquals(List.of(), campaign.messages());
    }

    @ParameterizedTest(name = "{0} experience: {1} votes, technicians cost {2}")
    @CsvSource({ "0, 2, 10", "499, 2, 10", "500, 3, 9", "2500, 7, 5", "9000, 7, 5" })
    void experienceGivesVotesAndCheaperTechnicians(int experience, int votes, int fee) {
        player.addExperience(experience, true);

        assertEquals(votes, player.getNumberOfVotesAllowed());
        assertEquals(fee, player.getTechHiringFee());
    }

    @ParameterizedTest(name = "{0} experience: weight class up to {1}")
    @CsvSource({ "0, 0", "10, 1", "25, 2", "50, 3" })
    void experienceAllowsHeavierUnits(int experience, int heaviest) {
        campaign.set("MinEXPForLight", 0).set("MinEXPForMedium", 10).set("MinEXPForHeavy", 20)
              .set("MinEXPForAssault", 50);
        player.addExperience(experience, true);

        for (int weightClass = Unit.LIGHT; weightClass <= Unit.ASSAULT; weightClass++) {
            assertEquals(weightClass <= heaviest, player.mayUse(weightClass), "weight class " + weightClass);
        }
    }

    @Test
    void techniciansCostMoreTheMoreThereAre() {
        campaign.set("AdditivePerTech", 1).set("AdditiveCostCeiling", 3);
        player.setTechnicians(5);

        // 1 + 2 + 3, and every other one costs as much as the ceiling
        assertEquals(1 + 2 + 3 + 3 + 3, player.getCurrentTechPayment());

        player.setTechnicians(0);
        player.setCurrentTechPayment(-1);
        assertEquals(0, player.getCurrentTechPayment());
    }

    @ParameterizedTest(name = "{0} C-Bills short: {1} quit")
    @CsvSource({ "1, 1", "3, 1", "4, 2", "7, 3", "100, 5" })
    void expensiveTechniciansQuitFirst(int shortfall, int fired) {
        campaign.set("AdditivePerTech", 1).set("AdditiveCostCeiling", 3);
        player.setTechnicians(5);

        assertEquals(fired, player.doFireUnpaidTechnicians(shortfall));
        assertEquals(5 - fired, player.getTechnicians());
    }

    @Test
    void hangarHasRoomUpToTheLimit() {
        doReturn(2).when(davion).getUnitLimit(Unit.MEK, Unit.HEAVY);
        addUnits(1, Unit.MEK, Unit.HEAVY);
        addUnits(5, Unit.VEHICLE, Unit.HEAVY);
        assertTrue(player.hasRoomForUnit(Unit.MEK, Unit.HEAVY));

        addUnits(1, Unit.MEK, Unit.HEAVY);
        assertFalse(player.hasRoomForUnit(Unit.MEK, Unit.HEAVY));
        assertTrue(player.hasRoomForUnit(Unit.VEHICLE, Unit.HEAVY), "there is no limit for vehicles");
        assertFalse(player.isOverAnyUnitLimits());
        assertTrue(player.isAtUnitLimits());

        addUnits(1, Unit.MEK, Unit.HEAVY);
        assertTrue(player.isOverAnyUnitLimits());
        assertTrue(player.isAtOrOverUnitLimits());
        assertFalse(player.isAtUnitLimits());
    }

    @Test
    void giftsDoNotCountForTheLimit() {
        SUnit gift = addUnits(1, Unit.MEK, Unit.LIGHT);
        when(gift.isChristmasUnit()).thenReturn(true);
        addUnits(2, Unit.MEK, Unit.LIGHT);

        assertEquals(2, player.countUnits(Unit.MEK, Unit.LIGHT));
        assertEquals(0, player.countUnits(-1, Unit.LIGHT));
        assertEquals(0, player.countUnits(Unit.MEK, 17));
    }

    @Test
    void tooManyUnitsCostAPenalty() {
        campaign.set("UseSlidingHangarLimits", true).set("SlidingHangarLimitModifier", 2);
        doReturn(1).when(davion).getUnitLimit(Unit.MEK, Unit.HEAVY);

        addUnits(1, Unit.MEK, Unit.HEAVY);
        assertEquals(0, player.calculateTotalHangarPenalty());
        assertTrue(player.willHaveHangarPenalty(Unit.MEK, Unit.HEAVY));
        assertEquals(1, player.calculateHangarPenaltyForNextPurchase(Unit.MEK, Unit.HEAVY));
        assertTrue(player.hasRoomForUnit(Unit.MEK, Unit.HEAVY), "the player can pay for more");

        addUnits(3, Unit.MEK, Unit.HEAVY);
        assertEquals(9, player.calculateTotalHangarPenalty());
        assertEquals(16, player.calculateHangarPenaltyForNextPurchase(Unit.MEK, Unit.HEAVY));

        campaign.set("UseSlidingHangarLimits", false);
        assertEquals(0, player.calculateTotalHangarPenalty());
    }

    @Test
    void statusDependsOnTheListsOfTheFaction() {
        assertEquals(SPlayer.STATUS_LOGGED_OUT, player.getDutyStatus());
        davion.getReservePlayers().put("hanse", player);
        assertEquals(SPlayer.STATUS_RESERVE, player.getDutyStatus());
        davion.getActivePlayers().put("hanse", player);
        assertEquals(SPlayer.STATUS_ACTIVE, player.getDutyStatus());
        davion.getFightingPlayers().put("hanse", player);
        assertEquals(SPlayer.STATUS_FIGHTING, player.getDutyStatus());
    }

    @Test
    void playerIsTheSameAfterSavingAndLoading() {
        davion.getSubFactionList().put("Guards", new SubFaction("Guards", "2"));
        player.addMoney(1234);
        player.addExperience(321, true);
        player.addInfluence(45);
        player.addReward(6);
        player.setXpTillReward(77);
        player.setXpTillFlu(88);
        player.setTechnicians(9);
        player.setFluffText("First Prince");
        player.setMyLogo("http://www.example.com/logo.jpg");
        player.setGroupAllowance(3);
        player.setLastISP("example.com");
        player.setLastOnline(1000);
        player.setLastAttackFromReserve(2000);
        player.setSubFaction("Guards");
        player.setLastPromoted(3000);
        player.setRating(1587.123);
        player.setPassword(new MWPasswdRecord("Hanse", 5, "abcdef", 4000, ""));

        SPlayer loaded = load(load(player));

        assertEquals("Hanse", loaded.getName());
        assertEquals(1234, loaded.getMoney());
        assertEquals(321, loaded.getExperience());
        assertEquals(45, loaded.getInfluence());
        assertEquals(6, loaded.getReward());
        assertEquals(77, loaded.getXpTillReward());
        assertEquals(88, loaded.getXpTillFlu());
        assertEquals(9, loaded.getTechnicians());
        assertEquals("First Prince", loaded.getFluffText());
        assertEquals("http://www.example.com/logo.jpg", loaded.getMyLogo().trim());
        assertEquals(3, loaded.getGroupAllowance());
        assertEquals("example.com", loaded.getLastISP());
        assertEquals(1000, loaded.getLastOnline());
        assertEquals(2000, loaded.getLastAttackFromReserve());
        assertEquals("Guards", loaded.getSubFactionName());
        assertEquals(3000, loaded.getLastPromoted());
        assertEquals(1587.123, loaded.getRating());
        assertEquals(5, loaded.getPassword().getAccess());
        assertEquals("abcdef", loaded.getPassword().getPasswd());
        assertEquals(4000, loaded.getPassword().getTime());
        assertEquals(player.toSaveText(), loaded.toSaveText());
    }

    @Test
    void supportPointsAreSavedAndMissingInOlderFiles() {
        String classic = player.toSaveText();
        assertEquals(0, player.addSupportPoints(50));
        assertEquals(classic, player.toSaveText());

        campaign.set("CampaignSystem", "ChaosCampaignMercenaries").set("MercenaryStartSupportPoints", 3000);
        SPlayer older = new SPlayer();
        older.fromString(classic);
        assertEquals(3000, older.getSupportPoints());

        assertEquals(-3000, older.addSupportPoints(-5000));
        assertEquals(40, older.addSupportPoints(40));
        SPlayer loaded = new SPlayer();
        loaded.fromString(older.toSaveText());
        assertEquals(40, loaded.getSupportPoints());
        assertEquals(older.toSaveText(), loaded.toSaveText());
        assertEquals(0, loaded.getWarchestPoints());
    }

    @Test
    void newPlayerStartsWithTheWarchestPointsOfTheOperator() {
        campaign.set("CampaignSystem", "ChaosCampaign").set("ChaosStartWarchestPoints", 700)
              .set("ChaosStartSupportPoints", 30);
        assertEquals(700, player.getWarchestPoints());
        assertEquals(30, player.getSupportPoints());
        assertEquals(-50, player.addWarchestPoints(-50));

        SPlayer loaded = new SPlayer();
        loaded.fromString(player.toSaveText());
        // another start value does not change players who have points
        campaign.set("ChaosStartWarchestPoints", 1);
        assertEquals(650, loaded.getWarchestPoints());
        assertEquals(30, loaded.getSupportPoints());
    }

    @Test
    void theClientLearnsOnlyThePresentMonth() {
        campaign.set("UseCampaignMonths", true).set("UseContracts", true).set("CampaignSystem", "ChaosCampaignMercenaries");
        ContractTerms terms = new ContractTerms(ContractType.RAID, 1, 500, 500, 0, 500, 250, 750, 100, 50);
        player.setContract(PlayerContract.sign(3, terms, List.of(1, 7), List.of(9)));
        player.changeContract(PlayerContract::withNextMonth);
        int messages = campaign.messages().size();
        player.changeContract(contract -> contract);
        assertEquals(messages, campaign.messages().size());
        player.setContract(null);

        List<String> sent = campaign.messages().stream().filter(text -> text.contains("PL|SCT|"))
                                  .map(text -> text.substring(text.indexOf("PL|"))).toList();
        assertEquals(List.of("PL|SCT|SIGNED#0#2#0#0#100#9", "PL|SCT|RUNNING#1#2#1#0#100#9",
              "PL|SCT|NONE#0#0#0#0#0#"), sent);
    }

    @Test
    void onlyUnitsThatArriveDamagedAreNotCovered() {
        ContractTerms terms = new ContractTerms(ContractType.RAID, 1, 500, 500, 0, 500, 250, 750, 100, 50);
        player.setContract(PlayerContract.sign(3, terms, List.of(1), List.of()));
        SUnit sound = mock(SUnit.class);
        when(sound.getId()).thenReturn(41);
        SUnit damaged = mock(SUnit.class);
        when(damaged.getId()).thenReturn(42);
        SPilot wounded = mock(SPilot.class);
        when(wounded.getHits()).thenReturn(1);
        when(damaged.getPilot()).thenReturn(wounded);

        ContractSupport.noteArrival(player, sound);
        ContractSupport.noteArrival(player, damaged);

        assertTrue(player.getContract().orElseThrow().isCovered(41));
        assertFalse(player.getContract().orElseThrow().isCovered(42));
    }

    @Test
    void contractIsOnlyInTheFileOfTheServer() {
        String withoutContract = player.toSaveText();
        String client = player.toClientText();
        ContractTerms terms = new ContractTerms(ContractType.RAID, 1, 500, 500, 0, 500, 250, 750, 100, 50);
        player.setContract(PlayerContract.sign(3, terms, List.of(0, 1, 2), List.of(7)));
        player.changeContract(PlayerContract::withNextMonth);

        SPlayer loaded = new SPlayer();
        loaded.fromString(player.toSaveText());
        assertEquals(player.getContract(), loaded.getContract());
        assertEquals(1, loaded.getContract().orElseThrow().month());
        assertEquals(client, player.toClientText());

        SPlayer older = new SPlayer();
        older.fromString(withoutContract);
        assertTrue(older.getContract().isEmpty());
        older.changeContract(PlayerContract::withNextMonth);
        assertTrue(older.getContract().isEmpty());

        SPlayer damaged = new SPlayer();
        damaged.fromString(player.toSaveText().replace("ct:1:RAID", "ct:9:RAID"));
        assertTrue(damaged.getContract().isEmpty());
        assertEquals("Hanse", damaged.getName());

        player.setContract(null);
        assertEquals(withoutContract, player.toSaveText());
    }

    @Test
    void campaignMonthIsSavedAndMissingInOlderFiles() {
        player.getPlayerMonth().load("cm:14:false:true");
        String saved = player.toSaveText();
        SPlayer loaded = new SPlayer();
        loaded.fromString(saved);
        assertEquals(14, loaded.getPlayerMonth().getNumber());
        assertEquals(false, loaded.getPlayerMonth().isDowntime());
        assertEquals(true, loaded.getPlayerMonth().hasSatOut());

        player.getPlayerMonth().load("cm:14:false:false:0:1:0:2:1");
        loaded.fromString(player.toSaveText());
        assertEquals(true, loaded.getPlayerMonth().isPause());
        assertEquals(2, loaded.getPlayerMonth().getBattlesLeft());

        SPlayer old = new SPlayer();
        old.fromString(saved.replaceFirst("&cm:14:false:true[-:0-9]*", ""));
        assertEquals(1, old.getPlayerMonth().getNumber());
        assertEquals(true, old.getPlayerMonth().isDowntime());
        assertEquals("Hanse", old.getName());
    }

    @Test
    void playerWithoutAnythingCanBeLoaded() {
        SPlayer loaded = load(player);

        assertEquals("Hanse", loaded.getName());
        assertEquals(1600, loaded.getRating());
        assertEquals("", loaded.getFluffText());
        assertNull(loaded.getPassword());
        assertFalse(loaded.playerIsLoading());
    }

    @Test
    void loadingAPlayerSendsNothing() {
        player.addMoney(100);
        campaign.messages().clear();

        load(player);

        assertEquals(List.of(), campaign.messages(), "the client gets the whole player when they log in");
    }

    @Test
    void clientDoesNotLearnSecrets() {
        player.setPassword(new MWPasswdRecord("Hanse", 5, "abcdef", 4000, ""));
        player.setLastISP("example.com");

        String toClient = player.toClientText();

        assertFalse(toClient.contains("abcdef"), toClient);
        assertFalse(toClient.contains("example.com"), toClient);
    }

    @Test
    void playerLearnsWhichRanksAreOpen() {
        rank("Guards", 2, 1500, 100);
        rank("Staff", 3, 1700, 100);
        player.setLastPromoted(LONG_AGO);
        player.addExperience(100, true);
        campaign.messages().clear();

        player.checkForPromotion();

        assertEquals(1, campaign.messages().size());
        assertTrue(campaign.messages().getFirst().contains("promotion to subFaction Guards"));

        campaign.messages().clear();
        player.setLastPromoted(System.currentTimeMillis());
        player.checkForPromotion();
        assertEquals(List.of(), campaign.messages(), "the last promotion was today");
    }

    @Test
    void playerWhoIsNotGoodEnoughLosesTheRank() {
        rank("Militia", 1, 0, 0);
        rank("Guards", 2, 1500, 100);
        campaign.set("autoPromoteSubFaction", true);
        doReturn("").when(davion).getCompleteStatus();
        doNothing().when(campaign.main()).doSendHouseMail(any(), anyString(), anyString());
        player.setSubFaction("Guards");

        player.checkForDemotion();

        assertEquals("Militia", player.getSubFactionName());
    }

    @Test
    void playerWhoIsGoodEnoughKeepsTheRank() {
        rank("Militia", 1, 0, 0);
        rank("Guards", 2, 1500, 100);
        campaign.set("autoPromoteSubFaction", true);
        doReturn("").when(davion).getCompleteStatus();
        doNothing().when(campaign.main()).doSendHouseMail(any(), anyString(), anyString());
        player.setSubFaction("Guards");
        player.addExperience(100, true);

        player.checkForDemotion();

        assertEquals("Guards", player.getSubFactionName());
    }

    @Test
    void playerWhoLostTheRatingIsDemotedOnce() {
        rank("Recruits", 1, 0, 0);
        rank("Militia", 2, 0, 0);
        rank("Guards", 3, 5000, 0);
        campaign.set("autoPromoteSubFaction", true);
        doReturn("").when(davion).getCompleteStatus();
        doNothing().when(campaign.main()).doSendHouseMail(any(), anyString(), anyString());
        player.setSubFaction("Guards");

        player.checkForDemotion();
        player.checkForDemotion();

        assertEquals("Militia", player.getSubFactionName());
    }

    private void rank(String name, int access, int rating, int experience) {
        SubFaction rank = new SubFaction(name, String.valueOf(access));
        rank.setConfig("MinELO", String.valueOf(rating));
        rank.setConfig("MinExp", String.valueOf(experience));
        davion.getSubFactionList().put(name, rank);
    }

    @ParameterizedTest
    @CsvSource({ "0, 0, 0", "4, 0, 0", "4, 1, 25", "3, 1, 33", "3, 2, 66", "4, 4, 100" })
    void percentageOfLockedUnitsIsThatOfAllUnits(int all, int locked, int percentage) {
        addUnits(all, Unit.MEK, Unit.HEAVY);
        player.getUnits().stream().limit(locked).forEach(unit -> when(unit.isLocked()).thenReturn(true));

        assertEquals(percentage, player.percentLockedUnitsMC());
    }

    @Test
    void unitsAreUnlockedWhenTooManyAreLocked() {
        campaign.set("Enable_MiniCampaign", false).set("LockUnits", true).set("UnlockUnits_Percentage", 50);
        player = spy(player);
        doNothing().when(player).unlockAllUnitsMC();
        addUnits(4, Unit.MEK, Unit.HEAVY);

        player.checkHangarRestockMC();
        when(player.getUnits().get(0).isLocked()).thenReturn(true);
        player.checkHangarRestockMC();
        verify(player, never()).unlockAllUnitsMC();

        when(player.getUnits().get(1).isLocked()).thenReturn(true);
        player.checkHangarRestockMC();
        verify(player).unlockAllUnitsMC();
    }

    /** Adds units without files to the hangar, and returns the last one. */
    private SUnit addUnits(int count, int type, int weightClass) {
        SUnit unit = null;
        for (int i = 0; i < count; i++) {
            unit = mock(SUnit.class);
            when(unit.getType()).thenReturn(type);
            when(unit.getWeightClass()).thenReturn(weightClass);
            player.getUnits().add(unit);
        }
        return unit;
    }

    private static SPlayer load(SPlayer saved) {
        SPlayer loaded = new SPlayer();
        loaded.fromString(saved.toSaveText());
        return loaded;
    }

    @Test
    void emptyUnitsStayEmptyIfCrewsAreHired() {
        SUnit vehicle = mock(SUnit.class);
        when(vehicle.hasVacantPilot()).thenReturn(true);
        campaign.set("CampaignSystem", "ChaosCampaign");
        player.fixPilot(vehicle);
        verify(vehicle, never()).setPilot(any());

        campaign.set("ChaosHiredCrews", false);
        player.fixPilot(vehicle);
        verify(vehicle).setPilot(any());
    }
}
