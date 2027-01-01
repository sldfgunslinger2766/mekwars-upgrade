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

package mekwars.common.chaos;

import static org.junit.jupiter.api.Assertions.assertEquals;

import java.util.Map;
import java.util.Optional;

import mekwars.common.chaos.CampaignParts.PilotRules;
import mekwars.common.chaos.CampaignParts.PriceSource;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

/** Tests the names and the currencies of the three systems. */
class CampaignSystemTest {
    @ParameterizedTest
    @CsvSource({ "Classic, MekWars: Classic, false, false, false, false",
                 "ChaosCampaign, Chaos Campaign, true, true, false, false",
                 "ChaosCampaignMercenaries, Chaos Campaign: Mercenaries, false, true, true, true",
                 "Custom, Custom, false, true, true, true" })
    void eachSystemHasItsNameAndParts(String key, String name, boolean warchest, boolean support, boolean reputation,
          boolean contracts) {
        CampaignSystem system = CampaignSystem.find(key).orElseThrow();
        CampaignParts parts = ChaosRulesTest.rules(Map.of("CampaignSystem", key)).getParts();

        assertEquals(key, system.getKey());
        assertEquals(name, system.getDisplayName());
        assertEquals(warchest, parts.usesWarchestPoints());
        assertEquals(support, parts.usesSupportPoints());
        assertEquals(reputation, parts.hasReputation());
        assertEquals(contracts, parts.hasContracts());
    }

    @Test
    void customMixesTheRules() {
        ChaosRules rules = ChaosRulesTest.rules(Map.of("CampaignSystem", "Custom", "CustomCurrency", "ChaosCampaign",
              "CustomPilots", "AllPilots", "CustomPrices", "ChaosCampaign", "CustomRepairs", "Classic",
              "CustomContracts", "true", "CustomForceLimits", "false", "CustomReputation", "false"));

        assertEquals(new CampaignParts(true, true, PilotRules.ALL_PILOTS, PriceSource.CHAOS_CAMPAIGN,
              PriceSource.CLASSIC, true, false, false), rules.getParts());
        assertEquals(Optional.of(rules.getMercenaryTraining()), rules.getTraining());
        assertEquals(Optional.of(rules.getWarchestPrices()), rules.getPrices());
        assertEquals(Optional.empty(), rules.getRepairs());
        assertEquals(13, rules.getSupportPointsPerCBill());
        assertEquals(0, rules.getStartSupportPoints());
    }

    @Test
    void theChoicesOfCustomDoNotCountForOtherSystems() {
        ChaosRules rules = ChaosRulesTest.rules(Map.of("CampaignSystem", "ChaosCampaignMercenaries", "CustomPilots",
              "Classic", "CustomPrices", "Classic", "CustomContracts", "false"));

        assertEquals(PilotRules.NAMED_PILOTS, rules.getParts().pilots());
        assertEquals(Optional.of(rules.getMercenaryPrices()), rules.getPrices());
        assertEquals(3000, rules.getStartSupportPoints());
        assertEquals(0, ChaosRulesTest.rules(Map.of()).getSupportPointsPerCBill());
    }

    @Test
    void anUnknownNameIsNotGuessed() {
        assertEquals(Optional.empty(), CampaignSystem.find("classic"));
        assertEquals(Optional.empty(), CampaignSystem.find(null));
    }
}
