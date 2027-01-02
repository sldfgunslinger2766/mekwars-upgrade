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
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;
import org.junit.jupiter.params.provider.EnumSource;

/** Tests the list of settings and how the rules are made from it. */
class ChaosRulesTest {
    /** @return the rules of a new server, except for some settings */
    static ChaosRules rules(Map<String, String> changes) {
        return new ChaosRules(key -> {
            for (ChaosSetting setting : ChaosSetting.values()) {
                if (setting.getKey().equals(key)) {
                    return changes.getOrDefault(key, setting.getDefaultValue());
                }
            }
            return null;
        });
    }

    @ParameterizedTest
    @EnumSource(ChaosSetting.class)
    void theDefaultIsPossible(ChaosSetting setting) {
        assertTrue(setting.getValue().isValid(setting.getDefaultValue()));
    }

    /** Hot Spots: Draconis Reach, p. 25: the employer pays everything, and half of the salvage. */
    @Test
    void theSimpleContractHasTheTermsOfTheBook() {
        ContractTerms terms = rules(Map.of()).getSimpleContract();

        assertEquals(new ContractTerms(ContractType.RAID, 1, 500, 500, 0, 500, 250, 750, 100, 50), terms);
        assertEquals(0, terms.getCombatPay(TrackResult.NOTHING_DONE));
        assertEquals(250, terms.getCombatPay(TrackResult.UNSUCCESSFUL));
        assertEquals(500, terms.getCombatPay(TrackResult.SUCCESSFUL));
        assertEquals(750, terms.getCombatPay(TrackResult.ALL_OBJECTIVES));
        assertEquals(0, terms.getOwnShare(301));
    }

    @Test
    void theOperatorChangesTheTerms() {
        ContractTerms terms = rules(Map.of("SimpleContractBasePay", "80", "SimpleContractTransport", "25",
              "SimpleContractSupport", "50", "MercenaryTravelPrice", "301")).getSimpleContract();

        assertEquals(400, terms.basePay());
        assertEquals(226, terms.travelPrice());
        assertEquals(151, terms.getOwnShare(301));
    }

    @Test
    void contractsNeedTheSwitchAndASystemThatHasThem() {
        assertFalse(rules(Map.of("CampaignSystem", "ChaosCampaignMercenaries")).usesContracts());
        assertFalse(rules(Map.of("CampaignSystem", "ChaosCampaign", "UseContracts", "true")).usesContracts());
        assertTrue(rules(Map.of("CampaignSystem", "ChaosCampaignMercenaries", "UseContracts", "true")).usesContracts());
    }

    @Test
    void missionsAreOnlyAnOption() {
        assertTrue(rules(Map.of()).getMissions().isEmpty());
        assertEquals(new MissionRules(1, 50, false),
              rules(Map.of("MissionsBetweenContracts", "true")).getMissions().orElseThrow());
    }

    @Test
    void noNameIsUsedTwice() {
        Set<String> names = new HashSet<>();
        for (ChaosSetting setting : ChaosSetting.values()) {
            assertTrue(names.add(setting.getKey()), setting.getKey());
        }
    }

    @Test
    void theChoicesAreThoseOfTheCode() {
        assertEquals(List.of(CampaignSystem.values()).stream().map(CampaignSystem::getKey).toList(),
              ChaosSetting.CAMPAIGN_SYSTEM.getValue().choices());
        assertEquals(List.of(MercenaryPilots.values()).stream().map(MercenaryPilots::getKey).toList(),
              ChaosSetting.MERCENARY_PILOTS.getValue().choices());
        assertEquals(List.of(TrainingLimit.values()).stream().map(TrainingLimit::getKey).toList(),
              ChaosSetting.CHAOS_TRAINING_LIMIT.getValue().choices());
    }

    @Test
    void settingsChangeTheRules() {
        ChaosRules rules = rules(Map.of("CampaignSystem", "ChaosCampaignMercenaries", "MercenaryPilots", "AllPilots",
              "MercenaryBattleValuePerScale", "3000", "MercenaryGunneryPrices", "10,20", "ReputationBattleWon", "2"));

        assertEquals(CampaignSystem.MERCENARIES, rules.getSystem());
        assertEquals(MercenaryPilots.ALL_PILOTS, rules.getMercenaryPilots());
        assertEquals(6000, rules.getMercenaryRules().getBattleLimit(2));
        assertEquals(20, rules.getMercenaryTraining().getGunneryPrice(5, true));
        assertEquals(3, rules.getReputationRules().afterBattle(1, TrackResult.SUCCESSFUL, TrackResult.UNSUCCESSFUL));
    }

    @Test
    void theFixedRateDependsOnTheSizeOfTheForce() {
        WarchestRules formula = rules(Map.of("ChaosForceSize", "Binary")).getWarchestRules();
        WarchestRules fixed = rules(Map.of("ChaosFixedExchangeRate", "true", "ChaosForceSize", "Binary"))
                                    .getWarchestRules();

        assertEquals(0, formula.getFixedRate(true));
        assertEquals(0, formula.getFixedRate(false));
        assertEquals(10, fixed.getFixedRate(true));
        assertEquals(20, fixed.getFixedRate(false));
    }

    @Test
    void impossibleAndMissingValuesAreReplacedByTheDefault() {
        ChaosRules broken = rules(Map.of("MercenaryBattleValuePerScale", "-5", "ChaosTechnologyLimits", "1, 2",
              "ReputationSecondRank", "9", "CampaignSystem", "Other"));

        assertEquals(3500, broken.getMercenaryRules().getBattleLimit(1));
        assertEquals(150, broken.getWarchestRules().getTechnologyModifier(83));
        assertEquals(3, broken.getReputationRules().getRank(9, 1));
        assertEquals(CampaignSystem.CLASSIC, broken.getSystem());
        assertEquals(rules(Map.of()).getNamedPilotRules(), new ChaosRules(key -> null).getNamedPilotRules());
    }

    @ParameterizedTest
    @CsvSource(delimiter = '|', value = {
          "NAMED_PILOT_LIMIT | 4 | true", "NAMED_PILOT_LIMIT | 4.5 | false", "NAMED_PILOT_LIMIT | 99999999999 | false",
          "NAMED_PILOT_LIMIT | -1 | false", "REPUTATION_START | -3 | true", "REPUTATION_ESCAPE_SHARE | 0.25 | true",
          "REPUTATION_ESCAPE_SHARE | 1.1 | false", "REPUTATION_ESCAPE_SHARE | NaN | false",
          "CHAOS_TECHNOLOGY_LIMITS | 1,2,3,4 | true", "CHAOS_TECHNOLOGY_LIMITS | 1,2,3 | false",
          "CHAOS_GUNNERY_PRICES | 1,,3 | false", "CHAOS_ALLOW_SUPPORT_TO_WARCHEST | yes | false",
          "CONTRACT_SALVAGE_STEPS | 10, -, Exchange | true", "CONTRACT_SALVAGE_STEPS | -, - | false",
          "CONTRACT_SALVAGE_STEPS | Exchange:5 | false", "CONTRACT_BASE_PAY_STEPS | Exchange | false",
          "CONTRACT_SUPPORT_STEPS | Straight:5, Battle:10 | true", "CONTRACT_SUPPORT_STEPS | 5 | false",
          "CONTRACT_SUPPORT_STEPS | Battle: | false", "CONTRACT_COMMAND_STEPS | House,, House | false",
          "CONTRACT_MONTHS_SHORT_2 | 0-1-1, 1-0-1, 2-0-0, 0-2-0, 0-0-2, 1-1-0 | true",
          "CONTRACT_MONTHS_SHORT_2 | 0-1-1, 1-0-1, 2-0-0, 0-2-0, 0-0-2 | false",
          "CONTRACT_MONTHS_SHORT_2 | 0-1-1, 1-0-1, 2-0-0, 0-2-0, 0-0-2, 1-1-1 | false",
          "CONTRACT_MONTHS_SHORT_2 | 0-1-1, 1-0-1, 2-0-0, 0-2-0, 0-0-2, 1-1 | false",
          "CONTRACT_MONTHS_SHORT_2 | 0-1-1, 1-0-1, 2-0-0, 0-2-0, 0-0-2, 1--1 | false",
          "CONTRACT_TRACKS_RAID | 1, 1, 1 | false",
          "NAMED_PILOT_EDGE_LEVELS | 10:1, 20:2 | true", "NAMED_PILOT_EDGE_LEVELS | 20:1, 10:2 | false",
          "NAMED_PILOT_EDGE_LEVELS | 10 | false", "NAMED_PILOT_EDGE_LEVELS | 10:-1 | false" })
    void valuesAreChecked(ChaosSetting setting, String value, boolean isValid) {
        assertEquals(isValid, setting.getValue().isValid(value));
        assertFalse(setting.getValue().isValid(null));
    }
}
