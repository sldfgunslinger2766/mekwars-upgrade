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
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.anyInt;
import static org.mockito.Mockito.doAnswer;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.util.List;
import java.util.Optional;
import java.util.Set;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.UnaryOperator;

import megamek.common.SimpleTechLevel;
import megamek.common.units.Mek;
import mekwars.common.chaos.BattleRules.Outcome;
import mekwars.common.chaos.ChaosRules;
import mekwars.server.campaign.CampaignMain;
import mekwars.server.campaign.SHouse;
import mekwars.server.campaign.SPlayer;
import mekwars.server.campaign.SUnit;
import mekwars.server.campaign.TestCampaign;
import mekwars.server.campaign.chaos.PlayerPoints;
import mekwars.server.campaign.contracts.ContractSalvage.Claim;
import mekwars.server.campaign.operations.ShortOperation;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

/** Tests what contracts pay. */
class ContractPayTest {
    private static final int START = 1000;
    private static final Outcome VICTORY = new Outcome(true, 1000, 0, 1000, 500, false);

    private final TestCampaign campaign = new TestCampaign().set("UseCampaignMonths", true).set("UseContracts", true)
                                                .set("CampaignSystem", "ChaosCampaignMercenaries");
    private final AtomicReference<PlayerContract> contract = new AtomicReference<>();
    private final PlayerPoints points = new PlayerPoints();
    private final ShortOperation battle = mock(ShortOperation.class);
    private SPlayer hanse;

    @BeforeEach
    void createPlayer() {
        hanse = campaign.mockPlayer("Hanse", mock(SHouse.class));
        when(hanse.getSupportPoints()).thenAnswer(call -> points.getSupportPoints(START));
        when(hanse.addSupportPoints(anyInt())).thenAnswer(call -> points.addSupportPoints(call.getArgument(0), START));
        when(hanse.getContract()).thenAnswer(call -> Optional.ofNullable(contract.get()));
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

    private int getGain() {
        return points.getSupportPoints(START) - START;
    }

    @ParameterizedTest
    @CsvSource({ "true, 0, 500, 1", "true, 300, 500, 1", "false, 300, 250, 0", "false, 0, 0, 0" })
    void theResultDecidesThePay(boolean isWinner, int losses, int pay, int victories) {
        sign(1);
        contract.set(contract.get().withNextMonth());

        String text = ContractPay.reward(hanse, battle, new Outcome(isWinner, 1000, losses, 1000, 0, false), 100)
                            .orElseThrow();

        assertEquals(pay, getGain());
        assertEquals(pay, contract.get().earned());
        assertEquals(victories, contract.get().victories());
        assertTrue(text.contains("pays " + pay + " SP"), text);
    }

    @Test
    void disconnectionsAndBotsChangeThePay() {
        campaign.set("ContractBotPayPercent", 50);
        sign(1);
        contract.set(contract.get().withNextMonth());

        ContractPay.reward(hanse, battle, VICTORY, 40);
        assertEquals(200, getGain());
        when(battle.isBotBattle()).thenReturn(true);
        ContractPay.reward(hanse, battle, VICTORY, 40);
        assertEquals(300, getGain());
    }

    @Test
    void theTermsOfTheSigningCount() {
        sign(1);
        contract.set(contract.get().withNextMonth());
        campaign.set("MercenaryCombatPay", 9000);

        ContractPay.reward(hanse, battle, VICTORY, 100);

        assertEquals(500, getGain());
    }

    @Test
    void aBattleBeyondTheContractPaysNothing() {
        campaign.set("MissionsBetweenContracts", true);
        sign(0, 1);
        contract.set(contract.get().withNextMonth());

        String text = ContractPay.reward(hanse, battle, VICTORY, 100).orElseThrow();

        assertEquals(0, getGain());
        assertEquals(0, contract.get().victories());
        assertTrue(text.contains("no pay"), text);
    }

    @Test
    void missionsPayHalf() {
        ContractPay.reward(hanse, battle, VICTORY, 100);
        assertEquals(0, getGain());

        campaign.set("MissionsBetweenContracts", true);
        ContractPay.reward(hanse, battle, VICTORY, 100);
        assertEquals(250, getGain());
    }

    @Test
    void withoutContractsNothingIsPaidOrSaid() {
        campaign.set("UseContracts", false);

        assertTrue(ContractPay.reward(hanse, battle, VICTORY, 100).isEmpty());
        assertEquals(0, getGain());
    }

    @Test
    void theMonthIsBookedAndTravelOnlyOnce() {
        campaign.set("SimpleContractBasePay", 80).set("SimpleContractTransport", 50);
        sign(0, 0);

        Contracts.beginMonth(hanse);
        assertEquals(400 - 500 - 150, getGain());
        Contracts.beginMonth(hanse);
        assertEquals((2 * (400 - 500)) - 150, getGain());
        assertEquals(800, contract.get().earned());
        assertTrue(campaign.messages().getLast().contains("You have 650 SP"), campaign.messages().toString());
    }

    @Test
    void theEmployerTakesTheSalvageOnlyInBattlesOfTheContract() {
        assertEquals(Claim.NONE, ContractSalvage.getClaim(hanse));
        campaign.set("MissionsBetweenContracts", true);
        assertEquals(Claim.NONE, ContractSalvage.getClaim(hanse));
        campaign.set("MissionSalvage", true);
        assertEquals(Claim.OPERATION, ContractSalvage.getClaim(hanse));

        sign(0, 1);
        contract.updateAndGet(PlayerContract::withNextMonth);
        assertEquals(Claim.NONE, ContractSalvage.getClaim(hanse));
        contract.updateAndGet(PlayerContract::withNextMonth);
        assertEquals(Claim.EMPLOYER, ContractSalvage.getClaim(hanse));

        campaign.set("UseContracts", false);
        assertEquals(Claim.OPERATION, ContractSalvage.getClaim(hanse));
        assertEquals(Claim.OPERATION, ContractSalvage.getClaim(campaign.mockPlayer("[Bot] Liao", mock(SHouse.class))));
    }

    /** The example of the book: 3,000 BV sell for 1,500 SP, and with 50 percent the player gets 750 SP. */
    @Test
    void theShareIsAPartOfTheSellingPrice() {
        sign(1);
        contract.updateAndGet(PlayerContract::withNextMonth);
        Mek mek = mock(Mek.class);
        when(mek.calculateBattleValue(true, true)).thenReturn(3000);
        when(mek.getWeight()).thenReturn(100.0);
        when(mek.getStaticTechLevel()).thenReturn(SimpleTechLevel.STANDARD);
        SUnit unit = mock(SUnit.class);
        when(unit.getEntity()).thenReturn(mek);

        assertEquals(750, ContractSalvage.pay(hanse, unit));

        assertEquals(750, getGain());
        assertEquals(750, contract.get().earned());
    }

    @Test
    void nobodyPaysMoreThanTheyHave() {
        campaign.set("SimpleContractBasePay", 0);
        points.addSupportPoints(-900, START);
        sign(0);

        Contracts.beginMonth(hanse);

        assertEquals(0, points.getSupportPoints(START));
    }
}
