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

/**
 * All settings of the operator for the Chaos Campaign and Chaos Campaign: Mercenaries.
 *
 * <p>This list is the only place where a setting is declared. The server takes the default from here, the server
 * configuration makes its pages from it, and the rule presets save and load what is in it. A new setting only needs an
 * entry here, its texts in {@code ChaosCampaignPanel.properties}, and a place in {@link ChaosRules} that uses it.</p>
 */
public enum ChaosSetting {
    CAMPAIGN_SYSTEM("CampaignSystem", Section.GENERAL, ChaosValue.choice("Classic", "ChaosCampaign", "ChaosCampaignMercenaries"), "Classic"),
    ALLOW_SUPPORT_POINT_TRANSFER("AllowSupportPointTransfer", Section.GENERAL, ChaosValue.SWITCH, "false"),
    CHAOS_START_WARCHEST_POINTS("ChaosStartWarchestPoints", Section.WARCHEST, ChaosValue.number(0, 1_000_000), "1000"),
    CHAOS_START_SUPPORT_POINTS("ChaosStartSupportPoints", Section.WARCHEST, ChaosValue.number(0, 1_000_000), "0"),
    CHAOS_WARCHEST_POINTS_PER_MONTH("ChaosWarchestPointsPerMonth", Section.WARCHEST, ChaosValue.number(0, 1_000_000), "100"),
    CHAOS_ALLOW_SUPPORT_TO_WARCHEST("ChaosAllowSupportToWarchest", Section.WARCHEST, ChaosValue.SWITCH, "true"),
    CHAOS_TECHNOLOGY_LIMITS("ChaosTechnologyLimits", Section.WARCHEST, ChaosValue.numbers(4, 4, 0, 100), "15, 45, 65, 85"),
    CHAOS_TECHNOLOGY_MODIFIERS("ChaosTechnologyModifiers", Section.WARCHEST, ChaosValue.numbers(5, 5, 1, 10_000), "50, 100, 125, 150, 200"),
    CHAOS_SUPPORT_POINTS_PER_CBILL("ChaosSupportPointsPerCBill", Section.WARCHEST, ChaosValue.number(0, 1_000_000), "13"),
    CHAOS_GUNNERY_PRICES("ChaosGunneryPrices", Section.WARCHEST_TRAINING, ChaosValue.numbers(1, 8, 0, 1_000_000), "200"),
    CHAOS_PILOTING_PRICES("ChaosPilotingPrices", Section.WARCHEST_TRAINING, ChaosValue.numbers(1, 8, 0, 1_000_000), "150"),
    CHAOS_IDLE_TRAINING_FACTOR("ChaosIdleTrainingFactor", Section.WARCHEST_TRAINING, ChaosValue.number(1, 100), "3"),
    MERCENARY_START_SUPPORT_POINTS("MercenaryStartSupportPoints", Section.MERCENARIES, ChaosValue.number(0, 1_000_000), "3000"),
    MERCENARY_BATTLE_VALUE_PER_SCALE("MercenaryBattleValuePerScale", Section.MERCENARIES, ChaosValue.number(1, 1_000_000), "3500"),
    MERCENARY_CONTRACT_PERCENT("MercenaryContractPercent", Section.MERCENARIES, ChaosValue.number(100, 10_000), "150"),
    MERCENARY_UNITS_PER_SCALE("MercenaryUnitsPerScale", Section.MERCENARIES, ChaosValue.number(0, 1000), "3"),
    MERCENARY_BATTLE_VALUE_PER_HANDICAP("MercenaryBattleValuePerHandicap", Section.MERCENARIES, ChaosValue.number(0, 100_000), "20"),
    MERCENARY_COMBAT_PAY("MercenaryCombatPay", Section.MERCENARIES, ChaosValue.number(0, 1_000_000), "500"),
    MERCENARY_UNSUCCESSFUL_PERCENT("MercenaryUnsuccessfulPercent", Section.MERCENARIES, ChaosValue.number(0, 10_000), "50"),
    MERCENARY_ALL_OBJECTIVES_PERCENT("MercenaryAllObjectivesPercent", Section.MERCENARIES, ChaosValue.number(0, 10_000), "150"),
    MERCENARY_MAINTENANCE("MercenaryMaintenance", Section.MERCENARIES, ChaosValue.number(0, 1_000_000), "500"),
    MERCENARY_BASE_PAY("MercenaryBasePay", Section.MERCENARIES, ChaosValue.number(0, 1_000_000), "500"),
    MERCENARY_TRAVEL_PRICE("MercenaryTravelPrice", Section.MERCENARIES, ChaosValue.number(0, 1_000_000), "300"),
    MERCENARY_SELLING_PERCENT("MercenarySellingPercent", Section.MERCENARIES, ChaosValue.number(0, 100), "50"),
    MERCENARY_DAMAGED_SELLING_PERCENT("MercenaryDamagedSellingPercent", Section.MERCENARIES, ChaosValue.number(0, 100), "25"),
    MERCENARY_SUPPORT_POINTS_PER_CBILL("MercenarySupportPointsPerCBill", Section.MERCENARIES, ChaosValue.number(0, 1_000_000), "31"),
    MERCENARY_PILOTS("MercenaryPilots", Section.MERCENARIES, ChaosValue.choice("NamedPilots", "AllPilots"), "NamedPilots"),
    NAMED_PILOT_LIMIT("NamedPilotLimit", Section.NAMED_PILOTS, ChaosValue.number(0, 1000), "4"),
    NAMED_PILOT_HIRE_PRICE("NamedPilotHirePrice", Section.NAMED_PILOTS, ChaosValue.number(0, 1_000_000), "150"),
    NAMED_PILOT_PAY_PER_SCALE("NamedPilotPayPerScale", Section.NAMED_PILOTS, ChaosValue.number(0, 1_000_000), "200"),
    NAMED_PILOT_PAY_LIMIT("NamedPilotPayLimit", Section.NAMED_PILOTS, ChaosValue.number(0, 1_000_000), "100"),
    NAMED_PILOT_BEST_BONUS("NamedPilotBestBonus", Section.NAMED_PILOTS, ChaosValue.number(0, 1_000_000), "20"),
    NAMED_PILOT_GUNNERY_LEVELS("NamedPilotGunneryLevels", Section.NAMED_PILOTS, ChaosValue.LEVELS, "300:12, 700:28, 1200:48, 2200:88"),
    NAMED_PILOT_PILOTING_LEVELS("NamedPilotPilotingLevels", Section.NAMED_PILOTS, ChaosValue.LEVELS, "100:4, 200:8, 700:28, 1200:48"),
    NAMED_PILOT_EDGE_LEVELS("NamedPilotEdgeLevels", Section.NAMED_PILOTS, ChaosValue.LEVELS, "60:2, 120:5, 200:8, 300:12, 420:17, 560:22, 720:29, 900:36, 1100:44"),
    MERCENARY_GUNNERY_PRICES("MercenaryGunneryPrices", Section.MERCENARY_TRAINING, ChaosValue.numbers(1, 8, 0, 1_000_000), "1000, 800, 400, 200, 100, 50"),
    MERCENARY_PILOTING_PRICES("MercenaryPilotingPrices", Section.MERCENARY_TRAINING, ChaosValue.numbers(1, 8, 0, 1_000_000), "750, 500, 200, 100, 50, 25"),
    MERCENARY_IDLE_TRAINING_FACTOR("MercenaryIdleTrainingFactor", Section.MERCENARY_TRAINING, ChaosValue.number(1, 100), "2"),
    MERCENARY_TRAINING_BETWEEN_CONTRACTS("MercenaryTrainingBetweenContracts", Section.MERCENARY_TRAINING, ChaosValue.SWITCH, "true"),
    MERCENARY_FREE_ADVANCES("MercenaryFreeAdvances", Section.MERCENARY_TRAINING, ChaosValue.number(0, 1000), "2"),
    MERCENARY_BATTLE_VALUE_PER_ADVANCE("MercenaryBattleValuePerAdvance", Section.MERCENARY_TRAINING, ChaosValue.number(0, 100_000), "60"),
    REPUTATION_START("ReputationStart", Section.REPUTATION, ChaosValue.number(-1000, 1000), "1"),
    REPUTATION_CONTRACT_WON("ReputationContractWon", Section.REPUTATION, ChaosValue.number(0, 1000), "1"),
    REPUTATION_BATTLE_WON("ReputationBattleWon", Section.REPUTATION, ChaosValue.number(0, 1000), "0"),
    REPUTATION_BATTLE_LOST("ReputationBattleLost", Section.REPUTATION, ChaosValue.number(0, 1000), "0"),
    REPUTATION_BROKEN_SHARE("ReputationBrokenShare", Section.REPUTATION, ChaosValue.decimal(0, 1), "0.5"),
    REPUTATION_BROKEN_LEAST_LOSS("ReputationBrokenLeastLoss", Section.REPUTATION, ChaosValue.number(0, 1000), "3"),
    REPUTATION_ESCAPE_LOSS("ReputationEscapeLoss", Section.REPUTATION, ChaosValue.number(0, 1000), "1"),
    REPUTATION_ESCAPE_SHARE("ReputationEscapeShare", Section.REPUTATION, ChaosValue.decimal(0, 1), "0.666666"),
    REPUTATION_DEBT_MONTHS("ReputationDebtMonths", Section.REPUTATION, ChaosValue.number(0, 1000), "6"),
    REPUTATION_PIRACY_INCOME("ReputationPiracyIncome", Section.REPUTATION, ChaosValue.number(1, 1_000_000), "500"),
    REPUTATION_BUILDINGS_PER_BATTLE("ReputationBuildingsPerBattle", Section.REPUTATION, ChaosValue.number(0, 1000), "2"),
    REPUTATION_BUILDINGS_LOSS("ReputationBuildingsLoss", Section.REPUTATION, ChaosValue.number(0, 1000), "1"),
    REPUTATION_SECOND_RANK("ReputationSecondRank", Section.REPUTATION, ChaosValue.number(-1000, 1000), "3"),
    REPUTATION_THIRD_RANK("ReputationThirdRank", Section.REPUTATION, ChaosValue.number(-1000, 1000), "5");

    /** The groups in which the settings are shown. */
    public enum Section {
        /** What counts for all systems. */
        GENERAL,
        /** Currencies of the Chaos Campaign. */
        WARCHEST,
        /** Training of pilots in the Chaos Campaign. */
        WARCHEST_TRAINING,
        /** Limits, pay and prices of Chaos Campaign: Mercenaries. */
        MERCENARIES,
        /** The pilots with {@link MercenaryPilots#NAMED_PILOTS}. */
        NAMED_PILOTS,
        /** The pilots with {@link MercenaryPilots#ALL_PILOTS}. */
        MERCENARY_TRAINING,
        /** Reputation in Chaos Campaign: Mercenaries. */
        REPUTATION
    }

    private final String key;
    private final Section section;
    private final ChaosValue value;
    private final String defaultValue;

    ChaosSetting(String key, Section section, ChaosValue value, String defaultValue) {
        this.key = key;
        this.section = section;
        this.value = value;
        this.defaultValue = defaultValue;
    }

    /** @return the name of the server setting */
    public String getKey() {
        return key;
    }

    /** @return the group in which it is shown */
    public Section getSection() {
        return section;
    }

    /** @return which values are possible */
    public ChaosValue getValue() {
        return value;
    }

    /** @return the value of a new server */
    public String getDefaultValue() {
        return defaultValue;
    }
}
