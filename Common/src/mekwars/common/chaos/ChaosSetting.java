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

import java.util.Optional;

/**
 * All settings of the operator for the Chaos Campaign and Chaos Campaign: Mercenaries.
 *
 * <p>This list is the only place where a setting is declared. The server takes the default from here, the server
 * configuration makes its pages from it, and the rule presets save and load what is in it. A new setting only needs an
 * entry here, its texts in {@code ChaosCampaignPanel.properties}, and a place in {@link ChaosRules} that uses it.</p>
 */
public enum ChaosSetting {
    CAMPAIGN_SYSTEM("CampaignSystem", Section.GENERAL, ChaosValue.choice("Classic", "ChaosCampaign", "ChaosCampaignMercenaries", "Custom"), "Classic"),
    ALLOW_SUPPORT_POINT_TRANSFER("AllowSupportPointTransfer", Section.GENERAL, ChaosValue.SWITCH, "false"),
    START_FORCE("StartForce", Section.START_FORCE, ChaosValue.SWITCH, "true"),
    START_FORCE_SKILL_COUNTED("StartForceSkillCounted", Section.START_FORCE, ChaosValue.SWITCH, "false"),
    START_FORCE_UNITS("StartForceUnits", Section.START_FORCE, ChaosValue.numbers(2, 2, -1, 1000), "12, 15"),
    START_FORCE_BATTLE_VALUE("StartForceBattleValue", Section.START_FORCE, ChaosValue.numbers(2, 2, -1, 10_000_000), "-1, -1"),
    START_FORCE_TONNAGE("StartForceTonnage", Section.START_FORCE, ChaosValue.numbers(2, 2, -1, 1_000_000), "-1, -1"),
    START_FORCE_SAME_VARIANT("StartForceSameVariant", Section.START_FORCE, ChaosValue.numbers(2, 2, -1, 1000), "-1, -1"),
    START_FORCE_SAME_CHASSIS("StartForceSameChassis", Section.START_FORCE, ChaosValue.numbers(2, 2, -1, 1000), "-1, -1"),
    START_FORCE_OTHER_TABLES("StartForceOtherTables", Section.START_FORCE, ChaosValue.numbers(2, 2, -1, 1000), "0, 0"),
    START_FORCE_GUNNERY("StartForceGunnery", Section.START_FORCE_UNIT, ChaosValue.numbers(2, 2, 0, 8), "3, 3"),
    START_FORCE_PILOTING("StartForcePiloting", Section.START_FORCE_UNIT, ChaosValue.numbers(2, 2, 0, 8), "4, 4"),
    START_FORCE_UNIT_BATTLE_VALUE("StartForceUnitBattleValue", Section.START_FORCE_UNIT, ChaosValue.numbers(2, 2, -1, 1_000_000), "-1, -1"),
    START_FORCE_UNIT_TONNAGE("StartForceUnitTonnage", Section.START_FORCE_UNIT, ChaosValue.numbers(2, 2, -1, 1_000_000), "-1, -1"),
    START_FORCE_MOST_OTHERS("StartForceMostInnerSphere", Section.START_FORCE_WEIGHT, ChaosValue.numbers(4, 4, -1, 1000), "-1, -1, -1, -1"),
    START_FORCE_MOST_CLAN("StartForceMostClan", Section.START_FORCE_WEIGHT, ChaosValue.numbers(4, 4, -1, 1000), "-1, -1, -1, -1"),
    START_FORCE_LEAST_OTHERS("StartForceLeastInnerSphere", Section.START_FORCE_WEIGHT, ChaosValue.numbers(4, 4, 0, 1000), "0, 0, 0, 0"),
    START_FORCE_LEAST_CLAN("StartForceLeastClan", Section.START_FORCE_WEIGHT, ChaosValue.numbers(4, 4, 0, 1000), "0, 0, 0, 0"),
    START_FORCE_TYPES_OTHERS("StartForceTypesInnerSphere", Section.START_FORCE_TYPE, ChaosValue.numbers(6, 6, -1, 1000), "-1, -1, -1, -1, -1, -1"),
    START_FORCE_TYPES_CLAN("StartForceTypesClan", Section.START_FORCE_TYPE, ChaosValue.numbers(6, 6, -1, 1000), "-1, -1, -1, -1, -1, -1"),
    CHAOS_START_WARCHEST_POINTS("ChaosStartWarchestPoints", Section.WARCHEST, ChaosValue.number(0, 1_000_000), "1000"),
    CHAOS_START_SUPPORT_POINTS("ChaosStartSupportPoints", Section.WARCHEST, ChaosValue.number(0, 1_000_000), "0"),
    CHAOS_WARCHEST_POINTS_PER_MONTH("ChaosWarchestPointsPerMonth", Section.WARCHEST, ChaosValue.number(0, 1_000_000), "100"),
    CHAOS_UNITS_PER_FORMATION("ChaosUnitsPerFormation", Section.WARCHEST, ChaosValue.number(1, 12), "4"),
    CHAOS_ALLOW_SUPPORT_TO_WARCHEST("ChaosAllowSupportToWarchest", Section.WARCHEST, ChaosValue.SWITCH, "true"),
    CHAOS_SUPPORT_POINTS_EXPIRE("ChaosSupportPointsExpire", Section.WARCHEST, ChaosValue.SWITCH, "false"),
    CHAOS_TECHNOLOGY_LIMITS("ChaosTechnologyLimits", Section.WARCHEST, ChaosValue.numbers(4, 4, 0, 100), "15, 45, 65, 85"),
    CHAOS_TECHNOLOGY_MODIFIERS("ChaosTechnologyModifiers", Section.WARCHEST, ChaosValue.numbers(5, 5, 1, 10_000), "50, 100, 125, 150, 200"),
    CHAOS_SUPPORT_POINTS_PER_CBILL("ChaosSupportPointsPerCBill", Section.WARCHEST, ChaosValue.number(0, 1_000_000), "13"),
    CHAOS_FIXED_EXCHANGE_RATE("ChaosFixedExchangeRate", Section.WARCHEST_RATES, ChaosValue.SWITCH, "false"),
    CHAOS_FORCE_SIZE("ChaosForceSize", Section.WARCHEST_RATES, ChaosValue.choice("Star", "Binary", "Trinary"), "Star"),
    CHAOS_CLAN_EXCHANGE_RATES("ChaosClanExchangeRates", Section.WARCHEST_RATES, ChaosValue.numbers(3, 3, 1, 10_000), "5, 10, 15"),
    CHAOS_OTHER_EXCHANGE_RATES("ChaosOtherExchangeRates", Section.WARCHEST_RATES, ChaosValue.numbers(3, 3, 1, 10_000), "10, 20, 30"),
    CHAOS_BATTLE_COST("ChaosBattleCost", Section.WARCHEST_BATTLES, ChaosValue.number(0, 1_000_000), "200"),
    CHAOS_BOTH_SIDES_PAY("ChaosBothSidesPay", Section.WARCHEST_BATTLES, ChaosValue.SWITCH, "true"),
    CHAOS_WIN_REWARD("ChaosWinReward", Section.WARCHEST_BATTLES, ChaosValue.number(0, 1_000_000), "100"),
    CHAOS_LOSS_REWARD("ChaosLossReward", Section.WARCHEST_BATTLES, ChaosValue.number(0, 1_000_000), "0"),
    CHAOS_DESTROY_REWARD("ChaosDestroyReward", Section.WARCHEST_BATTLES, ChaosValue.number(0, 1_000_000), "100"),
    CHAOS_DESTROY_PERCENT("ChaosDestroyPercent", Section.WARCHEST_BATTLES, ChaosValue.number(1, 100), "50"),
    CHAOS_KEEP_REWARD("ChaosKeepReward", Section.WARCHEST_BATTLES, ChaosValue.number(0, 1_000_000), "100"),
    CHAOS_KEEP_PERCENT("ChaosKeepPercent", Section.WARCHEST_BATTLES, ChaosValue.number(1, 100), "50"),
    CHAOS_BUILDINGS_REWARD("ChaosBuildingsReward", Section.WARCHEST_BATTLES, ChaosValue.number(0, 1_000_000), "100"),
    CHAOS_BOT_REWARD_PERCENT("ChaosBotRewardPercent", Section.WARCHEST_BATTLES, ChaosValue.number(0, 1000), "100"),
    CHAOS_ALLOW_DEBT("ChaosAllowDebt", Section.WARCHEST_DEBT, ChaosValue.SWITCH, "true"),
    CHAOS_DEBT_BATTLES("ChaosDebtBattles", Section.WARCHEST_DEBT, ChaosValue.number(1, 100), "1"),
    CHAOS_DEBT_SELL_DAMAGED("ChaosDebtSellDamaged", Section.WARCHEST_DEBT, ChaosValue.SWITCH, "true"),
    CHAOS_DEBT_REPAIRS("ChaosDebtRepairs", Section.WARCHEST_DEBT, ChaosValue.SWITCH, "true"),
    CHAOS_DEBT_SKIP_PERCENT("ChaosDebtSkipPercent", Section.WARCHEST_DEBT, ChaosValue.number(0, 100), "50"),
    CHAOS_DEBT_SKIP_ONLY("ChaosDebtSkipOnly", Section.WARCHEST_DEBT, ChaosValue.SWITCH, "false"),
    CHAOS_DEBT_SKIP_ONCE("ChaosDebtSkipOnce", Section.WARCHEST_DEBT, ChaosValue.SWITCH, "false"),
    CHAOS_FORCE_BUDGETS("ChaosForceBudgets", Section.WARCHEST_FORCE, ChaosValue.numbers(3, 3, 1, 10_000_000), "40000, 80000, 120000"),
    CHAOS_FREE_SUPPORT("ChaosFreeSupport", Section.WARCHEST_FORCE, ChaosValue.numbers(3, 3, 0, 1000), "12, 24, 36"),
    CHAOS_PILOT_DISCOUNT_STEPS("ChaosPilotDiscountSteps", Section.WARCHEST_FORCE, ChaosValue.number(0, 8), "1"),
    CHAOS_SUPPORT_BUDGET_VALUE("ChaosSupportBudgetValue", Section.WARCHEST_FORCE, ChaosValue.number(0, 100_000), "500"),
    CHAOS_SUPPORT_BATTLE_VALUE("ChaosSupportBattleValue", Section.WARCHEST_FORCE, ChaosValue.number(0, 100_000), "165"),
    CHAOS_SUPPORT_UNITS_ONLY("ChaosSupportUnitsOnly", Section.WARCHEST_FORCE, ChaosValue.SWITCH, "true"),
    CHAOS_GUNNERY_PRICES("ChaosGunneryPrices", Section.WARCHEST_TRAINING, ChaosValue.numbers(1, 8, 0, 1_000_000), "200"),
    CHAOS_PILOTING_PRICES("ChaosPilotingPrices", Section.WARCHEST_TRAINING, ChaosValue.numbers(1, 8, 0, 1_000_000), "150"),
    CHAOS_IDLE_TRAINING_FACTOR("ChaosIdleTrainingFactor", Section.WARCHEST_TRAINING, ChaosValue.number(1, 100), "3"),
    CHAOS_TRAINING_LIMIT("ChaosTrainingLimit", Section.WARCHEST_TRAINING, ChaosValue.choice("None", "OneStep", "SkillsOrAbility"), "None"),
    CHAOS_ABILITY_PRICE("ChaosAbilityPrice", Section.WARCHEST_TRAINING, ChaosValue.number(0, 1_000_000), "100"),
    MERCENARY_START_SUPPORT_POINTS("MercenaryStartSupportPoints", Section.MERCENARY_CURRENCY, ChaosValue.number(0, 1_000_000), "3000"),
    MERCENARY_BATTLE_VALUE_PER_SCALE("MercenaryBattleValuePerScale", Section.FORCE_LIMITS, ChaosValue.number(1, 1_000_000), "3500"),
    MERCENARY_HIGHEST_SCALE("MercenaryHighestScale", Section.FORCE_LIMITS, ChaosValue.number(1, 100), "3"),
    MERCENARY_CONTRACT_PERCENT("MercenaryContractPercent", Section.FORCE_LIMITS, ChaosValue.number(0, 10_000), "150"),
    MERCENARY_UNITS_PER_SCALE("MercenaryUnitsPerScale", Section.FORCE_LIMITS, ChaosValue.number(0, 1000), "3"),
    MERCENARY_BATTLE_VALUE_PER_HANDICAP("MercenaryBattleValuePerHandicap", Section.FORCE_LIMITS, ChaosValue.number(0, 100_000), "20"),
    MERCENARY_COMBAT_PAY("MercenaryCombatPay", Section.CONTRACT_PAY, ChaosValue.number(0, 1_000_000), "500"),
    MERCENARY_UNSUCCESSFUL_PERCENT("MercenaryUnsuccessfulPercent", Section.CONTRACT_PAY, ChaosValue.number(0, 10_000), "50"),
    MERCENARY_ALL_OBJECTIVES_PERCENT("MercenaryAllObjectivesPercent", Section.CONTRACT_PAY, ChaosValue.number(0, 10_000), "150"),
    MERCENARY_MAINTENANCE("MercenaryMaintenance", Section.CONTRACT_PAY, ChaosValue.number(0, 1_000_000), "500"),
    MERCENARY_BASE_PAY("MercenaryBasePay", Section.CONTRACT_PAY, ChaosValue.number(0, 1_000_000), "500"),
    MERCENARY_TRAVEL_PRICE("MercenaryTravelPrice", Section.CONTRACT_PAY, ChaosValue.number(0, 1_000_000), "300"),
    MERCENARY_SELLING_PERCENT("MercenarySellingPercent", Section.MERCENARY_PRICES, ChaosValue.number(0, 100), "50"),
    MERCENARY_DAMAGED_SELLING_PERCENT("MercenaryDamagedSellingPercent", Section.MERCENARY_PRICES, ChaosValue.number(0, 100), "25"),
    MERCENARY_SUPPORT_POINTS_PER_CBILL("MercenarySupportPointsPerCBill", Section.MERCENARY_CURRENCY, ChaosValue.number(0, 1_000_000), "31"),
    MERCENARY_PILOTS("MercenaryPilots", Section.NAMED_PILOTS, ChaosValue.choice("NamedPilots", "AllPilots"), "NamedPilots"),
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
    MERCENARY_ABILITY_PRICE("MercenaryAbilityPrice", Section.MERCENARY_TRAINING, ChaosValue.number(0, 1_000_000), "200"),
    MERCENARY_TRAINING_BETWEEN_CONTRACTS("MercenaryTrainingBetweenContracts", Section.MERCENARY_TRAINING, ChaosValue.SWITCH, "true"),
    MERCENARY_FREE_ADVANCES("MercenaryFreeAdvances", Section.MERCENARY_TRAINING, ChaosValue.number(0, 1000), "2"),
    MERCENARY_BATTLE_VALUE_PER_ADVANCE("MercenaryBattleValuePerAdvance", Section.MERCENARY_TRAINING, ChaosValue.number(0, 100_000), "60"),
    CHAOS_REPAIR_ARMOR_PERCENT("ChaosRepairArmorPercent", Section.WARCHEST_REPAIR, ChaosValue.number(0, 10_000),
          "100"),
    CHAOS_REPAIR_STRUCTURE_PERCENT("ChaosRepairStructurePercent", Section.WARCHEST_REPAIR, ChaosValue.number(0, 10_000),
          "200"),
    CHAOS_REPAIR_CRIPPLED_PERCENT("ChaosRepairCrippledPercent", Section.WARCHEST_REPAIR, ChaosValue.number(0, 10_000),
          "200"),
    CHAOS_REPAIR_DESTROYED_PERCENT("ChaosRepairDestroyedPercent", Section.WARCHEST_REPAIR, ChaosValue.number(0, 10_000),
          "200"),
    CHAOS_REPAIR_ARMOR_ADDED("ChaosRepairArmorAdded", Section.WARCHEST_REPAIR, ChaosValue.SWITCH,
          "true"),
    CHAOS_REPAIR_ARMOR_FIRST("ChaosRepairArmorFirst", Section.WARCHEST_REPAIR, ChaosValue.SWITCH,
          "true"),
    CHAOS_REPAIR_CLAN_PERCENT("ChaosRepairClanPercent", Section.WARCHEST_REPAIR, ChaosValue.number(0, 10_000),
          "200"),
    CHAOS_REPAIR_VEHICLE_PERCENT("ChaosRepairVehiclePercent", Section.WARCHEST_REPAIR, ChaosValue.number(0, 10_000),
          "50"),
    CHAOS_REPAIR_BATTLE_ARMOR_PERCENT("ChaosRepairBattleArmorPercent", Section.WARCHEST_REPAIR, ChaosValue.number(0, 10_000),
          "100"),
    CHAOS_REPAIR_SUIT_PRICE("ChaosRepairSuitPrice", Section.WARCHEST_REPAIR, ChaosValue.decimal(0, 10_000),
          "2.5"),
    CHAOS_REPAIR_PROTO_MEK_PERCENT("ChaosRepairProtoMekPercent", Section.WARCHEST_REPAIR, ChaosValue.number(0, 10_000),
          "500"),
    CHAOS_REPAIR_LARGE_CRAFT_PERCENT("ChaosRepairLargeCraftPercent", Section.WARCHEST_REPAIR, ChaosValue.number(0, 10_000),
          "10"),
    CHAOS_REPAIR_LARGE_CRAFT_MAXIMUM("ChaosRepairLargeCraftMaximum", Section.WARCHEST_REPAIR, ChaosValue.number(0, 1_000_000),
          "3000"),
    CHAOS_REPAIR_WAIT("ChaosRepairWait", Section.WARCHEST_REPAIR, ChaosValue.choice("None", "Armor", "Damaged", "Crippled", "Destroyed"),
          "None"),
    CHAOS_REPAIR_WAIT_HOURS("ChaosRepairWaitHours", Section.WARCHEST_REPAIR, ChaosValue.number(0, 10_000),
          "24"),
    CHAOS_NEW_UNITS_WAIT("ChaosNewUnitsWait", Section.WARCHEST_REPAIR, ChaosValue.SWITCH,
          "false"),
    CHAOS_REARM_PER_TON("ChaosRearmPerTon", Section.WARCHEST_REPAIR, ChaosValue.SWITCH,
          "false"),
    CHAOS_REARM_INTRODUCTORY("ChaosRearmIntroductory", Section.WARCHEST_REPAIR, ChaosValue.number(0, 1_000_000),
          "5"),
    CHAOS_REARM_STANDARD("ChaosRearmStandard", Section.WARCHEST_REPAIR, ChaosValue.number(0, 1_000_000),
          "10"),
    CHAOS_REARM_ADVANCED("ChaosRearmAdvanced", Section.WARCHEST_REPAIR, ChaosValue.number(0, 1_000_000),
          "50"),
    MERCENARY_REPAIR_ARMOR_PERCENT("MercenaryRepairArmorPercent", Section.MERCENARY_REPAIR, ChaosValue.number(0, 10_000),
          "50"),
    MERCENARY_REPAIR_STRUCTURE_PERCENT("MercenaryRepairStructurePercent", Section.MERCENARY_REPAIR, ChaosValue.number(0, 10_000),
          "200"),
    MERCENARY_REPAIR_CRIPPLED_PERCENT("MercenaryRepairCrippledPercent", Section.MERCENARY_REPAIR, ChaosValue.number(0, 10_000),
          "300"),
    MERCENARY_REPAIR_DESTROYED_PERCENT("MercenaryRepairDestroyedPercent", Section.MERCENARY_REPAIR, ChaosValue.number(0, 10_000),
          "500"),
    MERCENARY_REPAIR_ARMOR_ADDED("MercenaryRepairArmorAdded", Section.MERCENARY_REPAIR, ChaosValue.SWITCH,
          "false"),
    MERCENARY_REPAIR_ARMOR_FIRST("MercenaryRepairArmorFirst", Section.MERCENARY_REPAIR, ChaosValue.SWITCH,
          "true"),
    MERCENARY_REPAIR_CLAN_PERCENT("MercenaryRepairClanPercent", Section.MERCENARY_REPAIR, ChaosValue.number(0, 10_000),
          "150"),
    MERCENARY_REPAIR_VEHICLE_PERCENT("MercenaryRepairVehiclePercent", Section.MERCENARY_REPAIR, ChaosValue.number(0, 10_000),
          "50"),
    MERCENARY_REPAIR_BATTLE_ARMOR_PERCENT("MercenaryRepairBattleArmorPercent", Section.MERCENARY_REPAIR, ChaosValue.number(0, 10_000),
          "50"),
    MERCENARY_REPAIR_SUIT_PRICE("MercenaryRepairSuitPrice", Section.MERCENARY_REPAIR, ChaosValue.decimal(0, 10_000),
          "0"),
    MERCENARY_REPAIR_PROTO_MEK_PERCENT("MercenaryRepairProtoMekPercent", Section.MERCENARY_REPAIR, ChaosValue.number(0, 10_000),
          "0"),
    MERCENARY_REPAIR_LARGE_CRAFT_PERCENT("MercenaryRepairLargeCraftPercent", Section.MERCENARY_REPAIR, ChaosValue.number(0, 10_000),
          "10"),
    MERCENARY_REPAIR_LARGE_CRAFT_MAXIMUM("MercenaryRepairLargeCraftMaximum", Section.MERCENARY_REPAIR, ChaosValue.number(0, 1_000_000),
          "3000"),
    MERCENARY_REPAIR_WAIT("MercenaryRepairWait", Section.MERCENARY_REPAIR, ChaosValue.choice("None", "Armor", "Damaged", "Crippled", "Destroyed"),
          "None"),
    MERCENARY_REPAIR_WAIT_HOURS("MercenaryRepairWaitHours", Section.MERCENARY_REPAIR, ChaosValue.number(0, 10_000),
          "24"),
    MERCENARY_NEW_UNITS_WAIT("MercenaryNewUnitsWait", Section.MERCENARY_REPAIR, ChaosValue.SWITCH,
          "false"),
    MERCENARY_REARM_PER_TON("MercenaryRearmPerTon", Section.MERCENARY_REPAIR, ChaosValue.SWITCH,
          "true"),
    MERCENARY_REARM_INTRODUCTORY("MercenaryRearmIntroductory", Section.MERCENARY_REPAIR, ChaosValue.number(0, 1_000_000),
          "10"),
    MERCENARY_REARM_STANDARD("MercenaryRearmStandard", Section.MERCENARY_REPAIR, ChaosValue.number(0, 1_000_000),
          "10"),
    MERCENARY_REARM_ADVANCED("MercenaryRearmAdvanced", Section.MERCENARY_REPAIR, ChaosValue.number(0, 1_000_000),
          "100"),
    NEGOTIATION_REPUTATION_PER_SCALE("NegotiationReputationPerScale", Section.CONTRACTS, ChaosValue.number(0, 1000),
          "2"),
    NEGOTIATION_STEPS_PER_SCALE("NegotiationStepsPerScale", Section.CONTRACTS, ChaosValue.number(0, 1000),
          "1"),
    NEGOTIATION_SACRIFICED_STEPS("NegotiationSacrificedSteps", Section.CONTRACTS, ChaosValue.number(1, 1000),
          "2"),
    NEGOTIATION_SACRIFICES("NegotiationSacrifices", Section.CONTRACTS, ChaosValue.number(0, 1000),
          "2"),
    CONTRACT_BASE_PAY_STEPS("ContractBasePaySteps", Section.CONTRACTS, ChaosValue.terms(""),
          "50, 55, 60, 70, 80, 90, 100, 110, 120, 130, 140, 150, 160, 170, 180, 190, 200"),
    CONTRACT_COMMAND_STEPS("ContractCommandSteps", Section.CONTRACTS, ChaosValue.terms("Integrated", "House", "Liaison", "Independent"),
          "-, -, Integrated, -, -, -, House, Liaison, -, -, Independent"),
    CONTRACT_SALVAGE_STEPS("ContractSalvageSteps", Section.CONTRACTS, ChaosValue.terms("", "Exchange"),
          "0, -, Exchange, 10, 20, 30, 40, 50, 60, 70, 80, 90, 100"),
    CONTRACT_SUPPORT_STEPS("ContractSupportSteps", Section.CONTRACTS, ChaosValue.terms("Straight:", "Battle:"),
          "Straight:0, Straight:20, Straight:40, Straight:60, Straight:70, Straight:80, Straight:90, Straight:100, Battle:10, Battle:20, Battle:30, Battle:40, Battle:50, Battle:75, Battle:100"),
    CONTRACT_TRANSPORT_STEPS("ContractTransportSteps", Section.CONTRACTS, ChaosValue.terms(""),
          "-, -, -, -, 0, 25, 50, 75, 100"),
    CONTRACT_EXCHANGE_PERCENT("ContractExchangePercent", Section.CONTRACTS, ChaosValue.number(0, 100),
          "25"),
    USE_CONTRACTS("UseContracts", Section.SIMPLE_CONTRACT, ChaosValue.SWITCH, "false"),
    SIMPLE_CONTRACT_BASE_PAY("SimpleContractBasePay", Section.SIMPLE_CONTRACT, ChaosValue.number(0, 1000), "100"),
    SIMPLE_CONTRACT_TRANSPORT("SimpleContractTransport", Section.SIMPLE_CONTRACT, ChaosValue.number(0, 100), "100"),
    SIMPLE_CONTRACT_SUPPORT("SimpleContractSupport", Section.SIMPLE_CONTRACT, ChaosValue.number(0, 100), "100"),
    SIMPLE_CONTRACT_SALVAGE("SimpleContractSalvage", Section.SIMPLE_CONTRACT, ChaosValue.number(0, 100), "50"),
    CONTRACT_BOT_PAY_PERCENT("ContractBotPayPercent", Section.SIMPLE_CONTRACT, ChaosValue.number(0, 1000), "100"),
    CONTRACT_COVERS_HEALING("ContractCoversHealing", Section.SIMPLE_CONTRACT, ChaosValue.SWITCH, "true"),
    MISSIONS_BETWEEN_CONTRACTS("MissionsBetweenContracts", Section.MISSIONS, ChaosValue.SWITCH, "false"),
    BATTLES_WITHOUT_CONTRACT("BattlesWithoutContract", Section.MISSIONS, ChaosValue.number(1, 10), "1"),
    MISSION_PAY_PERCENT("MissionPayPercent", Section.MISSIONS, ChaosValue.number(0, 1000), "50"),
    MISSION_SALVAGE("MissionSalvage", Section.MISSIONS, ChaosValue.SWITCH, "false"),
    CONTRACT_TRACKS_RAID("ContractTracksRaid", Section.TRACK_COUNTS, ChaosValue.numbers(11, 11, 0, 10),
          "1, 1, 1, 1, 1, 1, 1, 2, 2, 2, 3"),
    CONTRACT_TRACKS_GARRISON("ContractTracksGarrison", Section.TRACK_COUNTS, ChaosValue.numbers(11, 11, 0, 10),
          "0, 0, 0, 1, 1, 2, 2, 3, 4, 4, 5"),
    CONTRACT_TRACKS_INVASION("ContractTracksInvasion", Section.TRACK_COUNTS, ChaosValue.numbers(11, 11, 0, 10),
          "2, 2, 2, 2, 3, 3, 4, 4, 5, 5, 6"),
    CONTRACT_LENGTH_RAID("ContractLengthRaid", Section.TRACK_COUNTS, ChaosValue.number(1, 60),
          "3"),
    CONTRACT_LENGTH_EXPEDITION("ContractLengthExpedition", Section.TRACK_COUNTS, ChaosValue.number(1, 60),
          "3"),
    CONTRACT_LENGTH_GARRISON("ContractLengthGarrison", Section.TRACK_COUNTS, ChaosValue.number(1, 60),
          "6"),
    CONTRACT_LENGTH_RETAINER("ContractLengthRetainer", Section.TRACK_COUNTS, ChaosValue.number(1, 60),
          "6"),
    CONTRACT_LENGTH_INVASION("ContractLengthInvasion", Section.TRACK_COUNTS, ChaosValue.number(1, 60),
          "6"),
    MIN_BATTLES_PER_CONTRACT("MinBattlesPerContract", Section.TRACK_COUNTS, ChaosValue.number(0, 10),
          "0"),
    CONTRACT_SHORT_MONTHS("ContractShortMonths", Section.TRACK_COUNTS, ChaosValue.number(0, 100),
          "4"),
    CONTRACT_MONTHS_SHORT_1("ContractMonthsShort1", Section.TRACK_MONTHS, ChaosValue.months(3, 1),
          "0-1-0, 0-1-0, 0-1-0, 0-0-1, 0-0-1, 1-0-0"),
    CONTRACT_MONTHS_SHORT_2("ContractMonthsShort2", Section.TRACK_MONTHS, ChaosValue.months(3, 2),
          "0-1-1, 0-1-1, 0-1-1, 1-0-1, 0-0-2, 0-2-0"),
    CONTRACT_MONTHS_SHORT_3("ContractMonthsShort3", Section.TRACK_MONTHS, ChaosValue.months(3, 3),
          "0-1-2, 1-1-1, 1-1-1, 0-2-1, 2-0-1, 2-1-0"),
    CONTRACT_MONTHS_LONG_1("ContractMonthsLong1", Section.TRACK_MONTHS, ChaosValue.months(6, 1),
          "0-0-1-0-0-0, 0-0-0-0-1-0, 0-1-0-0-0-0, 1-0-0-0-0-0, 0-0-0-0-0-1, 0-0-0-1-0-0"),
    CONTRACT_MONTHS_LONG_2("ContractMonthsLong2", Section.TRACK_MONTHS, ChaosValue.months(6, 2),
          "0-1-0-1-0-0, 0-0-1-0-1-0, 0-0-1-0-0-1, 0-1-1-0-0-0, 0-0-0-1-1-0, 0-0-2-0-0-0"),
    CONTRACT_MONTHS_LONG_3("ContractMonthsLong3", Section.TRACK_MONTHS, ChaosValue.months(6, 3),
          "0-1-0-1-0-1, 0-1-0-1-1-0, 0-1-1-1-0-0, 0-0-0-1-1-1, 0-2-0-1-0-0, 0-0-0-2-1-0"),
    CONTRACT_MONTHS_LONG_4("ContractMonthsLong4", Section.TRACK_MONTHS, ChaosValue.months(6, 4),
          "0-1-0-1-1-1, 0-1-1-1-1-0, 0-0-1-1-1-1, 0-2-0-1-0-1, 0-0-2-0-1-1, 0-2-1-0-1-0"),
    CONTRACT_MONTHS_LONG_5("ContractMonthsLong5", Section.TRACK_MONTHS, ChaosValue.months(6, 5),
          "0-1-1-1-1-1, 0-1-1-1-0-2, 0-2-0-2-0-1, 0-2-1-0-1-1, 0-2-2-1-0-0, 0-0-0-2-2-1"),
    CONTRACT_MONTHS_LONG_6("ContractMonthsLong6", Section.TRACK_MONTHS, ChaosValue.months(6, 6),
          "1-1-1-1-1-1, 0-2-1-1-1-1, 0-0-2-1-1-2, 0-1-1-2-1-1, 0-1-1-2-0-2, 0-1-2-2-1-0"),
    CUSTOM_CURRENCY("CustomCurrency", Section.CUSTOM, ChaosValue.choice("ChaosCampaign", "Mercenaries"),
          "Mercenaries"),
    CUSTOM_PILOTS("CustomPilots", Section.CUSTOM, ChaosValue.choice("Classic", "ChaosCampaign", "NamedPilots", "AllPilots"),
          "NamedPilots"),
    CUSTOM_PRICES("CustomPrices", Section.CUSTOM, ChaosValue.choice("Classic", "ChaosCampaign", "Mercenaries"),
          "Mercenaries"),
    CUSTOM_REPAIRS("CustomRepairs", Section.CUSTOM, ChaosValue.choice("Classic", "ChaosCampaign", "Mercenaries"),
          "Mercenaries"),
    CUSTOM_CONTRACTS("CustomContracts", Section.CUSTOM, ChaosValue.SWITCH,
          "true"),
    CUSTOM_FORCE_LIMITS("CustomForceLimits", Section.CUSTOM, ChaosValue.SWITCH,
          "true"),
    CUSTOM_REPUTATION("CustomReputation", Section.CUSTOM, ChaosValue.SWITCH,
          "true"),
    CHAOS_BUY_INTRODUCTORY_PERCENT("ChaosBuyIntroductoryPercent", Section.WARCHEST_PRICES, ChaosValue.number(0, 10_000),
          "1000"),
    CHAOS_BUY_STANDARD_PERCENT("ChaosBuyStandardPercent", Section.WARCHEST_PRICES, ChaosValue.number(0, 10_000),
          "2000"),
    CHAOS_BUY_VEHICLE_PERCENT("ChaosBuyVehiclePercent", Section.WARCHEST_PRICES, ChaosValue.number(0, 10_000),
          "50"),
    CHAOS_BUY_SUIT_PRICE("ChaosBuySuitPrice", Section.WARCHEST_PRICES, ChaosValue.decimal(0, 1_000_000),
          "50"),
    CHAOS_BUY_PROTO_MEK_PERCENT("ChaosBuyProtoMekPercent", Section.WARCHEST_PRICES, ChaosValue.number(0, 10_000),
          "500"),
    CHAOS_BUY_CLAN_PERCENT("ChaosBuyClanPercent", Section.WARCHEST_PRICES, ChaosValue.number(0, 10_000),
          "200"),
    CHAOS_SELLING_PERCENT("ChaosSellingPercent", Section.WARCHEST_PRICES, ChaosValue.number(0, 100),
          "50"),
    CHAOS_DAMAGED_SELLING_PERCENT("ChaosDamagedSellingPercent", Section.WARCHEST_PRICES, ChaosValue.number(0, 100),
          "25"),
    MERCENARY_BUY_PERCENT("MercenaryBuyPercent", Section.MERCENARY_PRICES, ChaosValue.number(1, 10_000),
          "100"),
    CHAOS_RECONFIGURE_PERCENT("ChaosReconfigurePercent", Section.WARCHEST_PRICES, ChaosValue.number(0, 10_000),
          "25"),
    CHAOS_HIRE_MEK_PILOT("ChaosHireMekPilot", Section.WARCHEST_PRICES, ChaosValue.number(0, 1_000_000),
          "100"),
    CHAOS_HIRE_FIGHTER_PILOT("ChaosHireFighterPilot", Section.WARCHEST_PRICES, ChaosValue.number(0, 1_000_000),
          "50"),
    CHAOS_HIRE_VEHICLE_CREW("ChaosHireVehicleCrew", Section.WARCHEST_PRICES, ChaosValue.number(0, 1_000_000),
          "200"),
    CHAOS_HIRE_PROTO_MEK_PILOT("ChaosHireProtoMekPilot", Section.WARCHEST_PRICES, ChaosValue.number(0, 1_000_000),
          "500"),
    CHAOS_HIRE_BATTLE_ARMOR_SQUAD("ChaosHireBattleArmorSquad", Section.WARCHEST_PRICES, ChaosValue.number(0, 1_000_000),
          "25"),
    CHAOS_HIRE_BATTLE_ARMOR_TROOPER("ChaosHireBattleArmorTrooper", Section.WARCHEST_PRICES, ChaosValue.number(0, 1_000_000),
          "0"),
    CHAOS_HIRE_FOOT_INFANTRY("ChaosHireFootInfantry", Section.WARCHEST_PRICES, ChaosValue.number(0, 1_000_000),
          "100"),
    CHAOS_HIRE_MOTORIZED_INFANTRY("ChaosHireMotorizedInfantry", Section.WARCHEST_PRICES, ChaosValue.number(0, 1_000_000),
          "200"),
    CHAOS_HIRE_JUMP_INFANTRY("ChaosHireJumpInfantry", Section.WARCHEST_PRICES, ChaosValue.number(0, 1_000_000),
          "300"),
    CHAOS_HIRE_GREEN_PERCENT("ChaosHireGreenPercent", Section.WARCHEST_PRICES, ChaosValue.number(-1, 10_000),
          "100"),
    CHAOS_HIRE_REGULAR_PERCENT("ChaosHireRegularPercent", Section.WARCHEST_PRICES, ChaosValue.number(-1, 10_000),
          "200"),
    CHAOS_HIRE_VETERAN_PERCENT("ChaosHireVeteranPercent", Section.WARCHEST_PRICES, ChaosValue.number(-1, 10_000),
          "300"),
    CHAOS_CREW_CHOICE("ChaosCrewChoice", Section.WARCHEST_PRICES, ChaosValue.choice("Player", "Random"), "Player"),
    CHAOS_GREEN_SKILLS("ChaosGreenSkills", Section.WARCHEST_PRICES, ChaosValue.numbers(2, 2, 0, 8), "5, 6"),
    CHAOS_REGULAR_SKILLS("ChaosRegularSkills", Section.WARCHEST_PRICES, ChaosValue.numbers(2, 2, 0, 8), "4, 5"),
    CHAOS_VETERAN_SKILLS("ChaosVeteranSkills", Section.WARCHEST_PRICES, ChaosValue.numbers(2, 2, 0, 8), "3, 4"),
    CHAOS_EXPERIENCED_TROOPS("ChaosExperiencedTroops", Section.WARCHEST_PRICES, ChaosValue.SWITCH, "false"),
    CHAOS_HIRED_CREWS("ChaosHiredCrews", Section.WARCHEST_PRICES, ChaosValue.SWITCH, "true"),
    CHAOS_PAID_REPLACEMENT("ChaosPaidReplacement", Section.WARCHEST_PRICES, ChaosValue.SWITCH, "true"),
    CHAOS_PERSONNEL_CLAN_PERCENT("ChaosPersonnelClanPercent", Section.WARCHEST_PRICES, ChaosValue.number(0, 10_000),
          "200"),
    CHAOS_HEAL_PILOT("ChaosHealPilot", Section.WARCHEST_PRICES, ChaosValue.number(0, 1_000_000),
          "30"),
    CHAOS_HEAL_VEHICLE_CREW("ChaosHealVehicleCrew", Section.WARCHEST_PRICES, ChaosValue.number(0, 1_000_000),
          "60"),
    CHAOS_HEAL_TROOPER("ChaosHealTrooper", Section.WARCHEST_PRICES, ChaosValue.number(0, 1_000_000),
          "20"),
    CHAOS_HEAL_WOUNDS_PER_MONTH("ChaosHealWoundsPerMonth", Section.WARCHEST_PRICES, ChaosValue.number(0, 1000),
          "1"),
    MERCENARY_RECONFIGURE_PERCENT("MercenaryReconfigurePercent", Section.MERCENARY_PRICES, ChaosValue.number(0, 10_000),
          "50"),
    MERCENARY_HIRE_MEK_PILOT("MercenaryHireMekPilot", Section.MERCENARY_PRICES, ChaosValue.number(0, 1_000_000),
          "100"),
    MERCENARY_HIRE_FIGHTER_PILOT("MercenaryHireFighterPilot", Section.MERCENARY_PRICES, ChaosValue.number(0, 1_000_000),
          "100"),
    MERCENARY_HIRE_VEHICLE_CREW("MercenaryHireVehicleCrew", Section.MERCENARY_PRICES, ChaosValue.number(0, 1_000_000),
          "100"),
    MERCENARY_HIRE_PROTO_MEK_PILOT("MercenaryHireProtoMekPilot", Section.MERCENARY_PRICES, ChaosValue.number(0, 1_000_000),
          "100"),
    MERCENARY_HIRE_BATTLE_ARMOR_SQUAD("MercenaryHireBattleArmorSquad", Section.MERCENARY_PRICES, ChaosValue.number(0, 1_000_000),
          "0"),
    MERCENARY_HIRE_BATTLE_ARMOR_TROOPER("MercenaryHireBattleArmorTrooper", Section.MERCENARY_PRICES, ChaosValue.number(0, 1_000_000),
          "20"),
    MERCENARY_HIRE_FOOT_INFANTRY("MercenaryHireFootInfantry", Section.MERCENARY_PRICES, ChaosValue.number(0, 1_000_000),
          "100"),
    MERCENARY_HIRE_MOTORIZED_INFANTRY("MercenaryHireMotorizedInfantry", Section.MERCENARY_PRICES, ChaosValue.number(0, 1_000_000),
          "100"),
    MERCENARY_HIRE_JUMP_INFANTRY("MercenaryHireJumpInfantry", Section.MERCENARY_PRICES, ChaosValue.number(0, 1_000_000),
          "100"),
    MERCENARY_HIRE_GREEN_PERCENT("MercenaryHireGreenPercent", Section.MERCENARY_PRICES, ChaosValue.number(-1, 10_000),
          "100"),
    MERCENARY_HIRE_REGULAR_PERCENT("MercenaryHireRegularPercent", Section.MERCENARY_PRICES, ChaosValue.number(-1, 10_000),
          "100"),
    MERCENARY_HIRE_VETERAN_PERCENT("MercenaryHireVeteranPercent", Section.MERCENARY_PRICES, ChaosValue.number(-1, 10_000),
          "-1"),
    MERCENARY_CREW_CHOICE("MercenaryCrewChoice", Section.MERCENARY_PRICES, ChaosValue.choice("Player", "Random"), "Player"),
    MERCENARY_GREEN_SKILLS("MercenaryGreenSkills", Section.MERCENARY_PRICES, ChaosValue.numbers(2, 2, 0, 8), "5, 6"),
    MERCENARY_REGULAR_SKILLS("MercenaryRegularSkills", Section.MERCENARY_PRICES, ChaosValue.numbers(2, 2, 0, 8), "4, 5"),
    MERCENARY_VETERAN_SKILLS("MercenaryVeteranSkills", Section.MERCENARY_PRICES, ChaosValue.numbers(2, 2, 0, 8), "3, 4"),
    MERCENARY_EXPERIENCED_TROOPS("MercenaryExperiencedTroops", Section.MERCENARY_PRICES, ChaosValue.SWITCH, "true"),
    MERCENARY_HIRED_CREWS("MercenaryHiredCrews", Section.MERCENARY_PRICES, ChaosValue.SWITCH, "true"),
    MERCENARY_PAID_REPLACEMENT("MercenaryPaidReplacement", Section.MERCENARY_PRICES, ChaosValue.SWITCH, "true"),
    MERCENARY_PERSONNEL_CLAN_PERCENT("MercenaryPersonnelClanPercent", Section.MERCENARY_PRICES, ChaosValue.number(0, 10_000),
          "100"),
    MERCENARY_HEAL_PILOT("MercenaryHealPilot", Section.MERCENARY_PRICES, ChaosValue.number(0, 1_000_000),
          "30"),
    MERCENARY_HEAL_VEHICLE_CREW("MercenaryHealVehicleCrew", Section.MERCENARY_PRICES, ChaosValue.number(0, 1_000_000),
          "30"),
    MERCENARY_HEAL_TROOPER("MercenaryHealTrooper", Section.MERCENARY_PRICES, ChaosValue.number(0, 1_000_000),
          "10"),
    MERCENARY_HEAL_WOUNDS_PER_MONTH("MercenaryHealWoundsPerMonth", Section.MERCENARY_PRICES, ChaosValue.number(0, 1000),
          "2"),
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

    /** The parts of the rules that can be mixed, see {@link CampaignSystem#CUSTOM}. */
    public enum Part {
        /** Warchest points and support points. */
        CURRENCY,
        /** How pilots improve. */
        PILOTS,
        /** Buying, selling, hiring and healing. */
        PRICES,
        /** Repairs and ammunition. */
        REPAIRS,
        /** Terms and pay of contracts. */
        CONTRACTS,
        /** Limits of BV and units. */
        FORCE_LIMITS,
        /** Reputation. */
        REPUTATION
    }

    /** The groups in which the settings are shown. */
    public enum Section {
        /** What counts for all systems. */
        GENERAL(null),
        /** Which rules {@link CampaignSystem#CUSTOM} uses. */
        CUSTOM(null),
        /** The size of the force with which a player begins, for all systems. */
        START_FORCE(null),
        /** The units and pilots of this force. */
        START_FORCE_UNIT(null),
        /** How many units of each weight class it can and must have. */
        START_FORCE_WEIGHT(null),
        /** How many units of each type it can have. */
        START_FORCE_TYPE(null),
        /** Currencies of the Chaos Campaign. */
        WARCHEST(Part.CURRENCY),
        /** A rate for exchanging WP and SP that does not depend on the units of the player. */
        WARCHEST_RATES(Part.CURRENCY),
        /** What battles cost and pay in WP. */
        WARCHEST_BATTLES(Part.CURRENCY),
        /** What players without enough WP for a battle can do. */
        WARCHEST_DEBT(Part.CURRENCY),
        /** The size of forces that are bought by BV, and the advantages of the sides. */
        WARCHEST_FORCE(Part.FORCE_LIMITS),
        /** Training of pilots in the Chaos Campaign. */
        WARCHEST_TRAINING(Part.PILOTS),
        /** Buying, selling, hiring and healing in the Chaos Campaign. */
        WARCHEST_PRICES(Part.PRICES),
        /** Repairs and ammunition in the Chaos Campaign. */
        WARCHEST_REPAIR(Part.REPAIRS),
        /** Currencies of Chaos Campaign: Mercenaries. */
        MERCENARY_CURRENCY(Part.CURRENCY),
        /** Limits of forces by their Scale. */
        FORCE_LIMITS(Part.FORCE_LIMITS),
        /** Pay and costs of contracts. */
        CONTRACT_PAY(Part.CONTRACTS),
        /** The pilots with {@link MercenaryPilots#NAMED_PILOTS}. */
        NAMED_PILOTS(Part.PILOTS),
        /** The pilots with {@link MercenaryPilots#ALL_PILOTS}. */
        MERCENARY_TRAINING(Part.PILOTS),
        /** Buying, selling, hiring and healing in Chaos Campaign: Mercenaries. */
        MERCENARY_PRICES(Part.PRICES),
        /** Repairs and ammunition in Chaos Campaign: Mercenaries. */
        MERCENARY_REPAIR(Part.REPAIRS),
        /** The terms of contracts and their negotiation. */
        CONTRACTS(Part.CONTRACTS),
        /** Whether there are contracts, and the fixed terms of the simple one. */
        SIMPLE_CONTRACT(Part.CONTRACTS),
        /** Battles of players who have no contract. */
        MISSIONS(Part.CONTRACTS),
        /** How long a contract is, and how many tracks it has. */
        TRACK_COUNTS(Part.CONTRACTS),
        /** The months of a contract in which its tracks are. */
        TRACK_MONTHS(Part.CONTRACTS),
        /** Reputation in Chaos Campaign: Mercenaries. */
        REPUTATION(Part.REPUTATION);

        private final Part part;

        Section(Part part) {
            this.part = part;
        }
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

    /** @return the part of the rules to which it belongs, or empty for what concerns all of them */
    public Optional<Part> getPart() {
        Part part = switch (this) {
            case CUSTOM_CURRENCY -> Part.CURRENCY;
            case CUSTOM_PILOTS -> Part.PILOTS;
            case CUSTOM_PRICES -> Part.PRICES;
            case CUSTOM_REPAIRS -> Part.REPAIRS;
            case CUSTOM_CONTRACTS -> Part.CONTRACTS;
            case CUSTOM_FORCE_LIMITS -> Part.FORCE_LIMITS;
            case CUSTOM_REPUTATION -> Part.REPUTATION;
            default -> section.part;
        };
        return Optional.ofNullable(part);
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
