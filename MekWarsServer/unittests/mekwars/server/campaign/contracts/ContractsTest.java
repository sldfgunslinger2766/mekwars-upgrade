/*
 * Copyright (C) 2027 The MegaMek Team. All Rights Reserved.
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

package mekwars.server.campaign.contracts;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.StringTokenizer;
import java.util.Vector;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.UnaryOperator;

import mekwars.common.chaos.ChaosRules;
import mekwars.common.chaos.StartForceState;
import mekwars.server.MWChatServer.auth.IAuthenticator;
import mekwars.server.campaign.CampaignMain;
import mekwars.server.campaign.SHouse;
import mekwars.server.campaign.SPlayer;
import mekwars.server.campaign.TestCampaign;
import mekwars.server.campaign.commands.Command;
import mekwars.server.campaign.commands.ContractCommand;
import mekwars.server.campaign.commands.mod.ModContractCommand;
import mekwars.server.campaign.months.CampaignMonths;
import mekwars.server.campaign.months.MonthOrders;
import mekwars.server.campaign.months.PlayerMonth;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

/** Tests signing contracts, and how they go on with the months of a player. */
class ContractsTest {
    private final TestCampaign campaign = new TestCampaign().set("UseCampaignMonths", true).set("UseContracts", true)
                                                .set("CampaignSystem", "ChaosCampaignMercenaries");
    private final PlayerMonth month = new PlayerMonth();
    private final AtomicReference<PlayerContract> contract = new AtomicReference<>();
    private final SHouse davion = mock(SHouse.class);
    private SPlayer hanse;

    @BeforeEach
    void createPlayer() {
        when(davion.getName()).thenReturn("Davion");
        when(davion.getId()).thenReturn(3);
        hanse = campaign.mockPlayer("Hanse", davion);
        when(hanse.getPlayerMonth()).thenReturn(month);
        when(hanse.getDutyStatus()).thenReturn(SPlayer.STATUS_RESERVE);
        when(hanse.getUnits()).thenReturn(new Vector<>());
        when(hanse.getStartForce()).thenReturn(StartForceState.CLOSED);
        when(campaign.server().getUserLevel("Carol")).thenReturn(IAuthenticator.ADMIN);
        when(hanse.getContract()).thenAnswer(call -> Optional.ofNullable(contract.get()));
        doAnswer(call -> {
            contract.set(call.getArgument(0));
            return null;
        }).when(hanse).setContract(any());
        doAnswer(call -> {
            UnaryOperator<PlayerContract> change = call.getArgument(0);
            contract.updateAndGet(signed -> (signed == null) ? null : change.apply(signed));
            return null;
        }).when(hanse).changeContract(any());
    }

    @AfterEach
    void restoreCampaign() {
        campaign.close();
    }

    private void sign(Integer... battles) {
        ChaosRules rules = new ChaosRules(CampaignMain.campaignMain::getConfig);
        contract.set(PlayerContract.sign(3, rules.getSimpleContract(), List.of(battles), Set.of()));
    }

    private void send(String arguments) {
        send(new ContractCommand(), arguments, "Hanse");
    }

    private static void send(Command command, String arguments, String userName) {
        command.process(new StringTokenizer(arguments, "#"), userName);
    }

    private void fight() {
        assertTrue(CampaignMonths.endBattle(hanse, false, CampaignMonths.rollRepairTime()));
    }

    private void assertMessage(String text) {
        assertTrue(campaign.messages().stream().anyMatch(message -> message.contains(text)),
              text + " is not in " + campaign.messages());
    }

    @Test
    void playersSignInTheDowntimeAndBeginWithTheNextMonth() {
        send("offer");
        assertMessage("Davion offers a raid for 3 months");
        assertTrue(contract.get() == null);

        send("sign");

        assertEquals(3, contract.get().length());
        assertEquals(0, contract.get().month());
        assertEquals(3, contract.get().employerId());
        assertTrue(month.isDowntime());
        CampaignMonths.advance(hanse);
        assertEquals(1, contract.get().month());
        assertEquals(contract.get().battlesLeft(), month.getBattlesLeft());

        PlayerContract signed = contract.get();
        send("sign");
        assertMessage("already have a contract");
        assertEquals(signed, contract.get());
    }

    @Test
    void theContractDecidesHowManyBattlesAMonthHas() {
        sign(0, 2, 1);

        CampaignMonths.advance(hanse);
        assertTrue(month.isDowntime());
        CampaignMonths.advance(hanse);
        assertEquals(2, month.getBattlesLeft());
        fight();
        assertTrue(month.isPause());
        assertEquals(1, contract.get().battlesLeft());
        fight();
        assertTrue(month.isDowntime());
        assertFalse(contract.get().isFulfilled());
        CampaignMonths.advance(hanse);
        fight();

        assertTrue(contract.get().isFulfilled());
        assertMessage("You have fulfilled your contract");
        CampaignMonths.advance(hanse);
        assertTrue(contract.get() == null);
        assertEquals(5, month.getNumber());
        assertTrue(month.isDowntime());
        assertMessage("Without a contract a month has no battles");
    }

    @Test
    void aQuietLastMonthEndsTheContract() {
        sign(0);

        CampaignMonths.advance(hanse);

        assertMessage("You have fulfilled your contract");
        send("sign");
        assertEquals(0, contract.get().month());
    }

    @Test
    void nobodyLearnsTheBattlesOfLaterMonths() {
        sign(1, 7, 8);
        CampaignMonths.advance(hanse);
        send("status");
        send(new ModContractCommand(), "Hanse", "Carol");

        assertMessage("Hanse: AM:Contract with ?: month 1 of 3, battles left in this month: 1");
        assertMessage("Carol: AM:Hanse: Contract with ?: month 1 of 3");
        assertFalse(campaign.messages().stream().anyMatch(text -> text.contains("7") || text.contains("8")),
              campaign.messages().toString());
    }

    @ParameterizedTest
    @ValueSource(booleans = { true, false })
    void battlesCanBeGivenUpBeforeTheFirst(boolean isSittingOut) {
        sign(2, 1);
        CampaignMonths.advance(hanse);

        if (isSittingOut) {
            CampaignMonths.sitOut(hanse);
        } else {
            send("endmonth");
        }

        assertTrue(month.isDowntime());
        assertEquals(0, contract.get().battlesLeft());
        CampaignMonths.advance(hanse);
        assertEquals(1, month.getBattlesLeft());
        assertEquals(2, contract.get().month());
    }

    @Test
    void nobodyGivesUpBattlesWhileActive() {
        sign(2);
        CampaignMonths.advance(hanse);
        when(hanse.getDutyStatus()).thenReturn(SPlayer.STATUS_ACTIVE);

        send("endmonth");
        send("break#CONFIRM");

        assertEquals(2, month.getBattlesLeft());
        assertEquals(2, contract.get().battlesLeft());
    }

    @Test
    void monthsOfTheStaffGiveNoNewBattles() {
        sign(2, 0);
        CampaignMonths.advance(hanse);
        fight();

        MonthOrders.advancePlayer("Carol", "Hanse", 2, true);

        assertEquals(4, month.getNumber());
        assertEquals(1, month.getBattlesLeft());
        assertEquals(1, contract.get().month());
        fight();
        assertTrue(month.isDowntime());
        assertEquals(0, contract.get().battlesLeft());
    }

    @Test
    void aDowntimeOfTheStaffTakesTheBattles() {
        sign(2);
        CampaignMonths.advance(hanse);

        MonthOrders.openDowntime("Carol", "Hanse");

        assertTrue(contract.get().isFulfilled());
        assertTrue(month.isDowntime());
    }

    @Test
    void withoutAContractMonthsHaveNoBattles() {
        campaign.set("BattlesPerMonth", 3);

        CampaignMonths.advance(hanse);
        CampaignMonths.advance(hanse);

        assertEquals(3, month.getNumber());
        assertTrue(month.isDowntime());
        String refusal = CampaignMonths.getRefusal("ACTIVATE", List.of(), "Hanse").orElseThrow();
        assertTrue(refusal.contains("without a contract"), refusal);
        send("sign");
        assertTrue(contract.get() != null);
    }

    @Test
    void missionsAreOptional() {
        campaign.set("MissionsBetweenContracts", true).set("BattlesWithoutContract", 2);

        CampaignMonths.advance(hanse);
        assertEquals(2, month.getBattlesLeft());
        CampaignMonths.advance(hanse);
        assertEquals(3, month.getNumber());
        fight();
        assertTrue(month.isPause());
        fight();
        assertTrue(month.isDowntime());

        CampaignMonths.advance(hanse);
        send("sign");
        assertTrue(month.isDowntime());
        assertEquals(0, contract.get().month());
    }

    @Test
    void nobodySkipsAMissionWhileFighting() {
        campaign.set("MissionsBetweenContracts", true);
        CampaignMonths.advance(hanse);
        when(hanse.getDutyStatus()).thenReturn(SPlayer.STATUS_FIGHTING);

        CampaignMonths.advance(hanse);
        send("sign");

        assertEquals(2, month.getNumber());
        assertFalse(month.isDowntime());
        assertTrue(contract.get() == null);
    }

    @Test
    void theTrainingFactionFightsWithoutContracts() {
        when(davion.isNewbieHouse()).thenReturn(true);

        send("sign");
        CampaignMonths.advance(hanse);

        assertTrue(contract.get() == null);
        assertMessage("no contracts in the training faction");
        assertEquals(1, month.getBattlesLeft());
    }

    @Test
    void breakingNeedsAConfirmationAndEndsTheMonth() {
        sign(2);
        CampaignMonths.advance(hanse);

        send("break");
        assertEquals(2, contract.get().battlesLeft());
        send("break#CONFIRM");

        assertTrue(contract.get() == null);
        assertTrue(month.isDowntime());
    }

    @Test
    void theStaffEndsContractsOfPlayersWhoAreOffline() {
        sign(2);
        CampaignMonths.advance(hanse);
        when(hanse.getDutyStatus()).thenReturn(SPlayer.STATUS_LOGGED_OUT);

        send(new ModContractCommand(), "Hanse#end", "Carol");

        assertTrue(contract.get() == null);
        assertMessage("Hanse: AM:Carol has ended your contract");
        assertMessage("moderators: Carol has ended the contract of Hanse");
    }

    @Test
    void oldContractsAndDefectionAreRefused() {
        assertTrue(Contracts.getRefusal("offercontract", "Hanse").isPresent());
        assertTrue(Contracts.getRefusal("DEFECT", "Hanse").isEmpty());
        sign(1);
        assertTrue(Contracts.getRefusal("DEFECT", "Hanse").isPresent());

        campaign.set("UseContracts", false);
        assertTrue(Contracts.getRefusal("OFFERCONTRACT", "Hanse").isEmpty());
        assertTrue(Contracts.getRefusal("DEFECT", "Hanse").isEmpty());
    }

    @Test
    void contractsRestWhileTheyAreTurnedOff() {
        sign(2, 1);
        CampaignMonths.advance(hanse);
        PlayerContract running = contract.get();
        campaign.set("UseContracts", false);

        fight();
        send("sign");

        assertEquals(running, contract.get());
        assertMessage("does not use contracts");
    }

    @Test
    void contractsNeedMonths() {
        campaign.set("UseCampaignMonths", false);

        send("sign");

        assertTrue(contract.get() == null);
        assertMessage("campaign months are turned off");
    }
}
