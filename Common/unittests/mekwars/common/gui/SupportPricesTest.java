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
package mekwars.common.gui;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mock;
import static org.mockito.Mockito.when;

import java.util.HashMap;
import java.util.Map;
import java.util.Set;

import megamek.common.units.BipedMek;
import megamek.common.units.Mek;
import mekwars.common.campaign.PlayerContractInfo;
import mekwars.common.campaign.clientutils.protocol.IClient;
import mekwars.common.chaos.ChaosSetting;
import mekwars.common.chaos.PriceRules.Crew;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.ValueSource;

/** Tests what the client shows if players pay with support points. */
class SupportPricesTest {
    private final Map<String, String> settings = new HashMap<>();
    private final IClient client = mock(IClient.class);

    @BeforeEach
    void setUp() {
        for (ChaosSetting setting : ChaosSetting.values()) {
            settings.put(setting.getKey(), setting.getDefaultValue());
        }
        settings.put("CampaignSystem", "ChaosCampaign");
        when(client.getServerConfigs(anyString())).thenAnswer(call -> settings.get(call.<String>getArgument(0)));
    }

    @ParameterizedTest
    @ValueSource(strings = { "HIRETECHS", "bid", "TRANSFERMONEY", "USEREWARDPOINTS", "PURCHASEFACTORY" })
    void closedCommandsAreOnlyHiddenIfPlayersPayWithSupportPoints(String command) {
        assertFalse(SupportPrices.isOffered(client, command));

        settings.put("CampaignSystem", "Classic");
        assertTrue(SupportPrices.isOffered(client, command));
    }

    @Test
    void otherCommandsAreShown() {
        assertTrue(SupportPrices.isOffered(client, "SCRAP"));
        assertTrue(SupportPrices.isOffered(client, "HEALPILOT"));
    }

    @Test
    void classicCampaignsHaveNoPrices() {
        settings.put("CampaignSystem", "Classic");
        SupportPrices prices = new SupportPrices(settings::get, false);

        assertFalse(prices.hasPrices());
        assertEquals("", prices.getPriceList());
    }

    @Test
    void healingCostsWhatTheOperatorHasSet() {
        settings.put("ChaosHealPilot", "40");
        settings.put("ChaosPersonnelClanPercent", "200");

        SupportPrices prices = new SupportPrices(settings::get, false);
        assertEquals("Heal a wound for 40 SP (has 3)", prices.getHealingText(Crew.MEK_PILOT, 3));
        assertEquals(80, new SupportPrices(settings::get, true).getHealingPrice(Crew.MEK_PILOT));
    }

    @Test
    void aContractCanPayForHealing() {
        settings.put("ChaosHealPilot", "40");
        PlayerContractInfo contract = new PlayerContractInfo(PlayerContractInfo.State.RUNNING, 1, 3, 1, 0, 50, Set.of(7));

        SupportPrices prices = new SupportPrices(settings::get, false, contract);
        assertEquals("Heal a wound for 20 SP (has 3)", prices.getHealingText(Crew.MEK_PILOT, 3, 5));
        assertEquals(40, prices.getHealingPrice(Crew.MEK_PILOT, 7));
        assertEquals(20, prices.getHealingPrice(Crew.MEK_PILOT, PlayerContractInfo.NO_UNIT));

        settings.put("ContractCoversHealing", "false");
        assertEquals(40, new SupportPrices(settings::get, false, contract).getHealingPrice(Crew.MEK_PILOT, 5));
    }

    @Test
    void aDamagedUnitHasNoPriceInTheMenu() {
        Mek mek = new BipedMek();
        mek.setWeight(50);
        for (int location = 0; location < mek.locations(); location++) {
            mek.initializeArmor(10, location);
            mek.initializeInternal(5, location);
        }
        SupportPrices prices = new SupportPrices(settings::get, false);
        assertTrue(prices.getSellingText(mek).matches("Sell for [\\d,.]+ SP"), prices.getSellingText(mek));

        mek.setArmor(1, Mek.LOC_CENTER_TORSO);
        assertEquals("Sell (damaged, ask for the price)", prices.getSellingText(mek));
    }

    @Test
    void theHelpListsAllPersonnel() {
        settings.put("ChaosHireMekPilot", "77");
        settings.put("ChaosHireRegularPercent", "100");
        String list = new SupportPrices(settings::get, false).getPriceList();

        assertEquals(Crew.values().length + 1, list.split("<tr>", -1).length - 1);
        assertTrue(list.contains("<td>77</td>"), list);
        assertTrue(list.contains("Battle armor (4 troopers)"), list);
    }
}
