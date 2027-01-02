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

import java.util.Arrays;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.ToIntFunction;
import java.util.function.UnaryOperator;

import jakarta.annotation.Nullable;
import megamek.logging.MMLogger;
import mekwars.common.chaos.CampaignParts.PilotRules;
import mekwars.common.chaos.CampaignParts.PriceSource;
import mekwars.common.chaos.ContractRules.Term;
import mekwars.common.chaos.NamedPilotRules.Field;
import mekwars.common.chaos.NamedPilotRules.Level;
import mekwars.common.chaos.PriceRules.Buying;
import mekwars.common.chaos.PriceRules.Crew;
import mekwars.common.chaos.PriceRules.Experience;
import mekwars.common.chaos.PriceRules.Healing;
import mekwars.common.chaos.PriceRules.Hiring;
import mekwars.common.chaos.RepairRules.DamagedUnit;

/**
 * Makes the rules of the Chaos Campaign from the settings of the operator. A value that is impossible or missing is
 * replaced by the default, and the log names it.
 */
public final class ChaosRules {
    private static final MMLogger LOGGER = MMLogger.create(ChaosRules.class);

    private final UnaryOperator<String> settings;

    /** @param settings gives the value of a server setting by its name */
    public ChaosRules(UnaryOperator<String> settings) {
        this.settings = settings;
    }

    /** @return the system of the campaign */
    public CampaignSystem getSystem() {
        return CampaignSystem.find(getText(ChaosSetting.CAMPAIGN_SYSTEM)).orElseThrow();
    }

    /** @return which rules each part of the campaign uses */
    public CampaignParts getParts() {
        return switch (getSystem()) {
            case CLASSIC -> new CampaignParts(false, false, PilotRules.CLASSIC, PriceSource.CLASSIC, PriceSource.CLASSIC,
                  false, false, false);
            case CHAOS_CAMPAIGN -> new CampaignParts(true, true, PilotRules.CHAOS_CAMPAIGN, PriceSource.CHAOS_CAMPAIGN,
                  PriceSource.CHAOS_CAMPAIGN, false, false, false);
            case MERCENARIES -> new CampaignParts(false, true,
                  (getMercenaryPilots() == MercenaryPilots.NAMED_PILOTS) ? PilotRules.NAMED_PILOTS : PilotRules.ALL_PILOTS,
                  PriceSource.MERCENARIES, PriceSource.MERCENARIES, true, true, true);
            case CUSTOM -> new CampaignParts(
                  getText(ChaosSetting.CUSTOM_CURRENCY).equals(CampaignSystem.CHAOS_CAMPAIGN.getKey()), true,
                  PilotRules.find(getText(ChaosSetting.CUSTOM_PILOTS)).orElseThrow(),
                  PriceSource.find(getText(ChaosSetting.CUSTOM_PRICES)).orElseThrow(),
                  PriceSource.find(getText(ChaosSetting.CUSTOM_REPAIRS)).orElseThrow(),
                  getSwitch(ChaosSetting.CUSTOM_CONTRACTS), getSwitch(ChaosSetting.CUSTOM_FORCE_LIMITS),
                  getSwitch(ChaosSetting.CUSTOM_REPUTATION));
        };
    }

    /** @return the prices for buying, selling, hiring and healing, or empty if those of MekWars count */
    public Optional<PriceRules> getPrices() {
        return switch (getParts().prices()) {
            case CLASSIC -> Optional.empty();
            case CHAOS_CAMPAIGN -> Optional.of(getWarchestPrices());
            case MERCENARIES -> Optional.of(getMercenaryPrices());
        };
    }

    /** @return which personnel players can hire, or empty if the rules of MekWars count */
    public Optional<CrewRules> getCrewRules() {
        return switch (getParts().prices()) {
            case CLASSIC -> Optional.empty();
            case CHAOS_CAMPAIGN -> Optional.of(createCrewRules(ChaosSetting.CHAOS_CREW_CHOICE, ChaosSetting.CHAOS_GREEN_SKILLS,
                  ChaosSetting.CHAOS_REGULAR_SKILLS, ChaosSetting.CHAOS_VETERAN_SKILLS,
                  ChaosSetting.CHAOS_EXPERIENCED_TROOPS, ChaosSetting.CHAOS_PAID_REPLACEMENT,
                  ChaosSetting.CHAOS_HIRED_CREWS));
            case MERCENARIES -> Optional.of(createCrewRules(ChaosSetting.MERCENARY_CREW_CHOICE,
                  ChaosSetting.MERCENARY_GREEN_SKILLS, ChaosSetting.MERCENARY_REGULAR_SKILLS,
                  ChaosSetting.MERCENARY_VETERAN_SKILLS, ChaosSetting.MERCENARY_EXPERIENCED_TROOPS,
                  ChaosSetting.MERCENARY_PAID_REPLACEMENT, ChaosSetting.MERCENARY_HIRED_CREWS));
        };
    }

    /** @return {@code true} if players choose their force when they join a faction; never in a Classic campaign */
    public boolean hasStartForce() {
        return getParts().usesSupportPoints() && getSwitch(ChaosSetting.START_FORCE);
    }

    /**
     * @param isClan {@code true} for the players of a Clan
     *
     * @return the limits for the force with which a player begins the campaign
     */
    public StartForceRules getStartForceRules(boolean isClan) {
        // the lists for both sides begin with the value of the Inner Sphere
        ToIntFunction<ChaosSetting> side = setting -> getNumbers(setting).get(isClan ? 1 : 0);
        StartForceRules.Size size = new StartForceRules.Size(side.applyAsInt(ChaosSetting.START_FORCE_UNITS),
              side.applyAsInt(ChaosSetting.START_FORCE_BATTLE_VALUE), side.applyAsInt(ChaosSetting.START_FORCE_TONNAGE),
              side.applyAsInt(ChaosSetting.START_FORCE_UNIT_BATTLE_VALUE),
              side.applyAsInt(ChaosSetting.START_FORCE_UNIT_TONNAGE));
        StartForceRules.Choice choice = new StartForceRules.Choice(side.applyAsInt(ChaosSetting.START_FORCE_SAME_VARIANT),
              side.applyAsInt(ChaosSetting.START_FORCE_SAME_CHASSIS),
              side.applyAsInt(ChaosSetting.START_FORCE_OTHER_TABLES));
        CrewRules.Skills skills = new CrewRules.Skills(side.applyAsInt(ChaosSetting.START_FORCE_GUNNERY),
              side.applyAsInt(ChaosSetting.START_FORCE_PILOTING));
        return new StartForceRules(size, choice,
              getNumbers(isClan ? ChaosSetting.START_FORCE_MOST_CLAN : ChaosSetting.START_FORCE_MOST_OTHERS),
              getNumbers(isClan ? ChaosSetting.START_FORCE_LEAST_CLAN : ChaosSetting.START_FORCE_LEAST_OTHERS),
              getNumbers(isClan ? ChaosSetting.START_FORCE_TYPES_CLAN : ChaosSetting.START_FORCE_TYPES_OTHERS),
              skills, getSwitch(ChaosSetting.START_FORCE_SKILL_COUNTED));
    }

    private CrewRules createCrewRules(ChaosSetting choice, ChaosSetting green, ChaosSetting regular, ChaosSetting veteran,
          ChaosSetting experiencedTroops, ChaosSetting paidReplacement, ChaosSetting hiredCrews) {
        boolean isChosenByPlayer = getText(choice).equals(choice.getValue().choices().getFirst());
        return new CrewRules(isChosenByPlayer, Map.of(Experience.GREEN, getSkills(green), Experience.REGULAR,
              getSkills(regular), Experience.VETERAN, getSkills(veteran)), getSwitch(experiencedTroops),
              getSwitch(paidReplacement), getSwitch(hiredCrews));
    }

    private CrewRules.Skills getSkills(ChaosSetting setting) {
        return new CrewRules.Skills(getNumbers(setting).getFirst(), getNumbers(setting).getLast());
    }

    /** @return the prices for repairs and ammunition, or empty if those of MekWars count */
    public Optional<RepairRules> getRepairs() {
        return switch (getParts().repairs()) {
            case CLASSIC -> Optional.empty();
            case CHAOS_CAMPAIGN -> Optional.of(getWarchestRepairs());
            case MERCENARIES -> Optional.of(getMercenaryRepairs());
        };
    }

    /** @return {@code true} if the Repair Shop repairs units for support points, {@code false} if the repairs of MekWars count */
    public boolean hasRepairShop() {
        return getParts().repairs() != PriceSource.CLASSIC;
    }

    /**
     * @return after how many hours a unit can fight again even if its player had no battle; 0 if only a battle counts
     */
    public int getRepairWaitHours() {
        return getNumber((getParts().repairs() == PriceSource.MERCENARIES) ? ChaosSetting.MERCENARY_REPAIR_WAIT_HOURS
                               : ChaosSetting.CHAOS_REPAIR_WAIT_HOURS);
    }

    /**
     * @param unit   a unit before its repair
     * @param isOmni {@code true} for an Omni unit
     * @param time   the time for repairs between two battles of the same month, or {@code null} at any other time
     *
     * @return {@code true} if the unit misses the next battle after the repair; never without a Repair Shop
     */
    public boolean isWaitNeededFor(DamagedUnit unit, boolean isOmni, @Nullable RepairTime time) {
        if (time != null) {
            return hasRepairShop() && time.isWaitNeededFor(unit, isOmni, settings);
        }
        return getRepairs().filter(repairs -> repairs.repairWait().isNeededFor(unit)).isPresent();
    }

    /** @return {@code true} if units that players buy miss the next battle */
    public boolean isNewUnitWaiting() {
        return switch (getParts().repairs()) {
            case CLASSIC -> false;
            case CHAOS_CAMPAIGN -> getSwitch(ChaosSetting.CHAOS_NEW_UNITS_WAIT);
            case MERCENARIES -> getSwitch(ChaosSetting.MERCENARY_NEW_UNITS_WAIT);
        };
    }

    /**
     * @return the prices for the troopers of infantry that the Repair Shop replaces, from the same book as those for repairs;
     *       empty if there is no Repair Shop
     */
    public Optional<PriceRules> getTrooperPrices() {
        return switch (getParts().repairs()) {
            case CLASSIC -> Optional.empty();
            case CHAOS_CAMPAIGN -> Optional.of(getWarchestPrices());
            case MERCENARIES -> Optional.of(getMercenaryPrices());
        };
    }

    /** @return the rules for training pilots, or empty if they do not improve by training for support points */
    public Optional<PilotTrainingRules> getTraining() {
        return switch (getParts().pilots()) {
            case CLASSIC, NAMED_PILOTS -> Optional.empty();
            case CHAOS_CAMPAIGN -> Optional.of(getWarchestTraining());
            case ALL_PILOTS -> Optional.of(getMercenaryTraining());
        };
    }

    /** @return the SP for a CBill, for costs that only MekWars has; 0 if the campaign uses CBills */
    public int getSupportPointsPerCBill() {
        CampaignParts parts = getParts();
        if (!parts.usesSupportPoints()) {
            return 0;
        }
        return getNumber(parts.usesWarchestPoints() ? ChaosSetting.CHAOS_SUPPORT_POINTS_PER_CBILL
                               : ChaosSetting.MERCENARY_SUPPORT_POINTS_PER_CBILL);
    }

    /** @return the SP of a new player; 0 if the campaign has none */
    public int getStartSupportPoints() {
        CampaignParts parts = getParts();
        if (!parts.usesSupportPoints()) {
            return 0;
        }
        return getNumber(parts.usesWarchestPoints() ? ChaosSetting.CHAOS_START_SUPPORT_POINTS
                               : ChaosSetting.MERCENARY_START_SUPPORT_POINTS);
    }

    /** @return the SP of a new player of the mercenaries, whatever the system of the campaign is */
    public int getMercenaryStartSupportPoints() {
        return getNumber(ChaosSetting.MERCENARY_START_SUPPORT_POINTS);
    }

    /** @return the prices for units and personnel in the Chaos Campaign */
    public PriceRules getWarchestPrices() {
        Buying buying = new Buying(0, getNumber(ChaosSetting.CHAOS_BUY_INTRODUCTORY_PERCENT), getNumber(ChaosSetting.CHAOS_BUY_STANDARD_PERCENT), getNumber(ChaosSetting.CHAOS_BUY_VEHICLE_PERCENT), getDecimal(ChaosSetting.CHAOS_BUY_SUIT_PRICE), getNumber(ChaosSetting.CHAOS_BUY_PROTO_MEK_PERCENT), getNumber(ChaosSetting.CHAOS_BUY_CLAN_PERCENT));
        Map<Crew, Integer> crews = Map.of(Crew.MEK_PILOT, getNumber(ChaosSetting.CHAOS_HIRE_MEK_PILOT), Crew.FIGHTER_PILOT, getNumber(ChaosSetting.CHAOS_HIRE_FIGHTER_PILOT), Crew.VEHICLE_CREW, getNumber(ChaosSetting.CHAOS_HIRE_VEHICLE_CREW), Crew.PROTOMEK_PILOT, getNumber(ChaosSetting.CHAOS_HIRE_PROTO_MEK_PILOT), Crew.BATTLE_ARMOR, getNumber(ChaosSetting.CHAOS_HIRE_BATTLE_ARMOR_SQUAD), Crew.FOOT_INFANTRY, getNumber(ChaosSetting.CHAOS_HIRE_FOOT_INFANTRY), Crew.MOTORIZED_INFANTRY, getNumber(ChaosSetting.CHAOS_HIRE_MOTORIZED_INFANTRY), Crew.JUMP_INFANTRY, getNumber(ChaosSetting.CHAOS_HIRE_JUMP_INFANTRY));
        Map<Experience, Integer> experience = Map.of(Experience.GREEN, getNumber(ChaosSetting.CHAOS_HIRE_GREEN_PERCENT), Experience.REGULAR, getNumber(ChaosSetting.CHAOS_HIRE_REGULAR_PERCENT), Experience.VETERAN, getNumber(ChaosSetting.CHAOS_HIRE_VETERAN_PERCENT));
        Hiring hiring = new Hiring(crews, getNumber(ChaosSetting.CHAOS_HIRE_BATTLE_ARMOR_TROOPER), experience, getNumber(ChaosSetting.CHAOS_PERSONNEL_CLAN_PERCENT));
        Healing healing = new Healing(getNumber(ChaosSetting.CHAOS_HEAL_PILOT), getNumber(ChaosSetting.CHAOS_HEAL_VEHICLE_CREW), getNumber(ChaosSetting.CHAOS_HEAL_TROOPER), getNumber(ChaosSetting.CHAOS_HEAL_WOUNDS_PER_MONTH));
        return new PriceRules(buying, hiring, healing, getNumber(ChaosSetting.CHAOS_SELLING_PERCENT), getNumber(ChaosSetting.CHAOS_DAMAGED_SELLING_PERCENT), getNumber(ChaosSetting.CHAOS_RECONFIGURE_PERCENT));
    }

    /** @return the prices for units and personnel for mercenaries */
    public PriceRules getMercenaryPrices() {
        Buying buying = new Buying(getNumber(ChaosSetting.MERCENARY_BUY_PERCENT), 0, 0, 0, 0, 0, 100);
        Map<Crew, Integer> crews = Map.of(Crew.MEK_PILOT, getNumber(ChaosSetting.MERCENARY_HIRE_MEK_PILOT), Crew.FIGHTER_PILOT, getNumber(ChaosSetting.MERCENARY_HIRE_FIGHTER_PILOT), Crew.VEHICLE_CREW, getNumber(ChaosSetting.MERCENARY_HIRE_VEHICLE_CREW), Crew.PROTOMEK_PILOT, getNumber(ChaosSetting.MERCENARY_HIRE_PROTO_MEK_PILOT), Crew.BATTLE_ARMOR, getNumber(ChaosSetting.MERCENARY_HIRE_BATTLE_ARMOR_SQUAD), Crew.FOOT_INFANTRY, getNumber(ChaosSetting.MERCENARY_HIRE_FOOT_INFANTRY), Crew.MOTORIZED_INFANTRY, getNumber(ChaosSetting.MERCENARY_HIRE_MOTORIZED_INFANTRY), Crew.JUMP_INFANTRY, getNumber(ChaosSetting.MERCENARY_HIRE_JUMP_INFANTRY));
        Map<Experience, Integer> experience = Map.of(Experience.GREEN, getNumber(ChaosSetting.MERCENARY_HIRE_GREEN_PERCENT), Experience.REGULAR, getNumber(ChaosSetting.MERCENARY_HIRE_REGULAR_PERCENT), Experience.VETERAN, getNumber(ChaosSetting.MERCENARY_HIRE_VETERAN_PERCENT));
        Hiring hiring = new Hiring(crews, getNumber(ChaosSetting.MERCENARY_HIRE_BATTLE_ARMOR_TROOPER), experience, getNumber(ChaosSetting.MERCENARY_PERSONNEL_CLAN_PERCENT));
        Healing healing = new Healing(getNumber(ChaosSetting.MERCENARY_HEAL_PILOT), getNumber(ChaosSetting.MERCENARY_HEAL_VEHICLE_CREW), getNumber(ChaosSetting.MERCENARY_HEAL_TROOPER), getNumber(ChaosSetting.MERCENARY_HEAL_WOUNDS_PER_MONTH));
        return new PriceRules(buying, hiring, healing, getNumber(ChaosSetting.MERCENARY_SELLING_PERCENT), getNumber(ChaosSetting.MERCENARY_DAMAGED_SELLING_PERCENT), getNumber(ChaosSetting.MERCENARY_RECONFIGURE_PERCENT));
    }

    /** @return the exchange of the currencies of the Chaos Campaign */
    public WarchestRules getWarchestRules() {
        boolean hasFixedRate = getSwitch(ChaosSetting.CHAOS_FIXED_EXCHANGE_RATE);
        int size = getForceSize();
        return new WarchestRules(getNumber(ChaosSetting.CHAOS_START_WARCHEST_POINTS),
              getNumber(ChaosSetting.CHAOS_START_SUPPORT_POINTS), getNumber(ChaosSetting.CHAOS_WARCHEST_POINTS_PER_MONTH),
              getNumber(ChaosSetting.CHAOS_UNITS_PER_FORMATION),
              getSwitch(ChaosSetting.CHAOS_ALLOW_SUPPORT_TO_WARCHEST), getNumbers(ChaosSetting.CHAOS_TECHNOLOGY_LIMITS),
              getNumbers(ChaosSetting.CHAOS_TECHNOLOGY_MODIFIERS),
              hasFixedRate ? getNumbers(ChaosSetting.CHAOS_CLAN_EXCHANGE_RATES).get(size) : 0,
              hasFixedRate ? getNumbers(ChaosSetting.CHAOS_OTHER_EXCHANGE_RATES).get(size) : 0,
              getSwitch(ChaosSetting.CHAOS_SUPPORT_POINTS_EXPIRE));
    }

    /** @return what players without enough WP for a battle can do */
    public DebtRules getDebtRules() {
        return new DebtRules(getSwitch(ChaosSetting.CHAOS_ALLOW_DEBT), getNumber(ChaosSetting.CHAOS_DEBT_BATTLES),
              getSwitch(ChaosSetting.CHAOS_DEBT_SELL_DAMAGED), getSwitch(ChaosSetting.CHAOS_DEBT_REPAIRS),
              getNumber(ChaosSetting.CHAOS_DEBT_SKIP_PERCENT), getSwitch(ChaosSetting.CHAOS_DEBT_SKIP_ONLY),
              getSwitch(ChaosSetting.CHAOS_DEBT_SKIP_ONCE));
    }

    /**
     * @param operation gives the value of an operation for a name; a negative one means that of the server
     *
     * @return what a battle of this operation costs and pays in WP
     */
    public BattleRules getBattleRules(ToIntFunction<String> operation) {
        int attackerCost = choose(operation, "AttackerCostWarchest", ChaosSetting.CHAOS_BATTLE_COST);
        int ownDefenderCost = operation.applyAsInt("DefenderCostWarchest");
        int serverDefenderCost = getSwitch(ChaosSetting.CHAOS_BOTH_SIDES_PAY) ? attackerCost : 0;
        return new BattleRules(attackerCost, (ownDefenderCost >= 0) ? ownDefenderCost : serverDefenderCost,
              choose(operation, "WarchestWinReward", ChaosSetting.CHAOS_WIN_REWARD),
              choose(operation, "WarchestLossReward", ChaosSetting.CHAOS_LOSS_REWARD),
              new BattleRules.Share(choose(operation, "WarchestDestroyReward", ChaosSetting.CHAOS_DESTROY_REWARD),
                    choose(operation, "WarchestDestroyPercent", ChaosSetting.CHAOS_DESTROY_PERCENT)),
              new BattleRules.Share(choose(operation, "WarchestKeepReward", ChaosSetting.CHAOS_KEEP_REWARD),
                    choose(operation, "WarchestKeepPercent", ChaosSetting.CHAOS_KEEP_PERCENT)),
              choose(operation, "WarchestBuildingsReward", ChaosSetting.CHAOS_BUILDINGS_REWARD),
              getNumber(ChaosSetting.CHAOS_BOT_REWARD_PERCENT));
    }

    private int choose(ToIntFunction<String> operation, String name, ChaosSetting setting) {
        int value = operation.applyAsInt(name);
        return (value >= 0) ? value : getNumber(setting);
    }

    /** @return the row of the size that the operator has chosen, in all lists with a value for each size */
    private int getForceSize() {
        return ChaosSetting.CHAOS_FORCE_SIZE.getValue().choices().indexOf(getText(ChaosSetting.CHAOS_FORCE_SIZE));
    }

    /** @return how large forces are that are bought by BV in the Chaos Campaign */
    public ForceRules getForceRules() {
        int size = getForceSize();
        return new ForceRules(getNumbers(ChaosSetting.CHAOS_FORCE_BUDGETS).get(size),
              getNumber(ChaosSetting.CHAOS_PILOT_DISCOUNT_STEPS), getNumbers(ChaosSetting.CHAOS_FREE_SUPPORT).get(size),
              getNumber(ChaosSetting.CHAOS_SUPPORT_BUDGET_VALUE), getNumber(ChaosSetting.CHAOS_SUPPORT_BATTLE_VALUE),
              getSwitch(ChaosSetting.CHAOS_SUPPORT_UNITS_ONLY));
    }

    /** @return the training of pilots in the Chaos Campaign */
    public PilotTrainingRules getWarchestTraining() {
        return new PilotTrainingRules(getNumbers(ChaosSetting.CHAOS_GUNNERY_PRICES),
              getNumbers(ChaosSetting.CHAOS_PILOTING_PRICES), getNumber(ChaosSetting.CHAOS_ABILITY_PRICE),
              getNumber(ChaosSetting.CHAOS_IDLE_TRAINING_FACTOR), false, 0, 0,
              TrainingLimit.find(getText(ChaosSetting.CHAOS_TRAINING_LIMIT)).orElseThrow());
    }

    /** @return limits, pay and prices of the mercenaries */
    public MercenaryRules getMercenaryRules() {
        return new MercenaryRules(getNumber(ChaosSetting.MERCENARY_BATTLE_VALUE_PER_SCALE), getNumber(ChaosSetting.MERCENARY_HIGHEST_SCALE),
              getNumber(ChaosSetting.MERCENARY_CONTRACT_PERCENT), getNumber(ChaosSetting.MERCENARY_UNITS_PER_SCALE),
              getNumber(ChaosSetting.MERCENARY_BATTLE_VALUE_PER_HANDICAP), getNumber(ChaosSetting.MERCENARY_COMBAT_PAY),
              getNumber(ChaosSetting.MERCENARY_UNSUCCESSFUL_PERCENT),
              getNumber(ChaosSetting.MERCENARY_ALL_OBJECTIVES_PERCENT), getNumber(ChaosSetting.MERCENARY_MAINTENANCE),
              getNumber(ChaosSetting.MERCENARY_BASE_PAY), getNumber(ChaosSetting.MERCENARY_TRAVEL_PRICE));
    }

    /** @return {@code true} if players sign contracts, and battles pay by their terms */
    public boolean usesContracts() {
        return getParts().hasContracts() && getSwitch(ChaosSetting.USE_CONTRACTS);
    }

    /** @return the terms of the simple contract (Hot Spots: Draconis Reach, p. 25), which nobody negotiates */
    public ContractTerms getSimpleContract() {
        int scale = 1;
        MercenaryRules rules = getMercenaryRules();
        int ownShare = 100 - getNumber(ChaosSetting.SIMPLE_CONTRACT_TRANSPORT);
        int travel = Math.toIntExact(Math.ceilDiv((long) rules.getTravelPrice(scale) * ownShare, 100L));
        return new ContractTerms(ContractType.RAID, scale,
              rules.getBasePay(scale, getNumber(ChaosSetting.SIMPLE_CONTRACT_BASE_PAY)), rules.getMaintenance(scale), travel,
              rules.getCombatPay(TrackResult.SUCCESSFUL, scale), rules.getCombatPay(TrackResult.UNSUCCESSFUL, scale),
              rules.getCombatPay(TrackResult.ALL_OBJECTIVES, scale), getNumber(ChaosSetting.SIMPLE_CONTRACT_SUPPORT),
              getNumber(ChaosSetting.SIMPLE_CONTRACT_SALVAGE));
    }

    /** @return {@code true} if the support of a contract also pays for the healing of pilots */
    public boolean isHealingCovered() {
        return getSwitch(ChaosSetting.CONTRACT_COVERS_HEALING);
    }

    /** @return how much of the combat pay of a contract a battle against a bot pays, in percent */
    public int getContractBotPercent() {
        return getNumber(ChaosSetting.CONTRACT_BOT_PAY_PERCENT);
    }

    /** @return the battles of players without a contract, or empty if only contracts have battles, as in the books */
    public Optional<MissionRules> getMissions() {
        return getSwitch(ChaosSetting.MISSIONS_BETWEEN_CONTRACTS) ? Optional.of(new MissionRules(
              getNumber(ChaosSetting.BATTLES_WITHOUT_CONTRACT), getNumber(ChaosSetting.MISSION_PAY_PERCENT),
              getSwitch(ChaosSetting.MISSION_SALVAGE))) : Optional.empty();
    }

    /** @return which pilots of the mercenaries improve */
    public MercenaryPilots getMercenaryPilots() {
        return MercenaryPilots.find(getText(ChaosSetting.MERCENARY_PILOTS)).orElseThrow();
    }

    /** @return the rules for {@link MercenaryPilots#NAMED_PILOTS} */
    public NamedPilotRules getNamedPilotRules() {
        return new NamedPilotRules(getNumber(ChaosSetting.NAMED_PILOT_LIMIT),
              getNumber(ChaosSetting.NAMED_PILOT_HIRE_PRICE), getNumber(ChaosSetting.NAMED_PILOT_PAY_PER_SCALE),
              getNumber(ChaosSetting.NAMED_PILOT_PAY_LIMIT), getNumber(ChaosSetting.NAMED_PILOT_BEST_BONUS),
              Map.of(Field.GUNNERY, getLevels(ChaosSetting.NAMED_PILOT_GUNNERY_LEVELS),
                    Field.PILOTING, getLevels(ChaosSetting.NAMED_PILOT_PILOTING_LEVELS),
                    Field.EDGE, getLevels(ChaosSetting.NAMED_PILOT_EDGE_LEVELS)));
    }

    /** @return the rules for {@link MercenaryPilots#ALL_PILOTS} */
    public PilotTrainingRules getMercenaryTraining() {
        return new PilotTrainingRules(getNumbers(ChaosSetting.MERCENARY_GUNNERY_PRICES),
              getNumbers(ChaosSetting.MERCENARY_PILOTING_PRICES), getNumber(ChaosSetting.MERCENARY_ABILITY_PRICE),
              getNumber(ChaosSetting.MERCENARY_IDLE_TRAINING_FACTOR),
              getSwitch(ChaosSetting.MERCENARY_TRAINING_BETWEEN_CONTRACTS),
              getNumber(ChaosSetting.MERCENARY_FREE_ADVANCES), getNumber(ChaosSetting.MERCENARY_BATTLE_VALUE_PER_ADVANCE),
              TrainingLimit.NONE);
    }

    /** @return the rules for Reputation */
    public ReputationRules getReputationRules() {
        // ranks in the wrong order would make no sense, so the third one is then as easy as the second
        int secondRank = getNumber(ChaosSetting.REPUTATION_SECOND_RANK);
        int thirdRank = Math.max(secondRank, getNumber(ChaosSetting.REPUTATION_THIRD_RANK));
        return new ReputationRules(getNumber(ChaosSetting.REPUTATION_START),
              getNumber(ChaosSetting.REPUTATION_CONTRACT_WON), getNumber(ChaosSetting.REPUTATION_BATTLE_WON),
              getNumber(ChaosSetting.REPUTATION_BATTLE_LOST), getDecimal(ChaosSetting.REPUTATION_BROKEN_SHARE),
              getNumber(ChaosSetting.REPUTATION_BROKEN_LEAST_LOSS), getNumber(ChaosSetting.REPUTATION_ESCAPE_LOSS),
              getDecimal(ChaosSetting.REPUTATION_ESCAPE_SHARE), getNumber(ChaosSetting.REPUTATION_DEBT_MONTHS),
              getNumber(ChaosSetting.REPUTATION_PIRACY_INCOME), getNumber(ChaosSetting.REPUTATION_BUILDINGS_PER_BATTLE),
              getNumber(ChaosSetting.REPUTATION_BUILDINGS_LOSS), secondRank, thirdRank);
    }

    /** @return the prices of repairs and ammunition in the Chaos Campaign */
    public RepairRules getWarchestRepairs() {
        return new RepairRules(getNumber(ChaosSetting.CHAOS_REPAIR_ARMOR_PERCENT), getNumber(ChaosSetting.CHAOS_REPAIR_STRUCTURE_PERCENT), getNumber(ChaosSetting.CHAOS_REPAIR_CRIPPLED_PERCENT), getNumber(ChaosSetting.CHAOS_REPAIR_DESTROYED_PERCENT), getSwitch(ChaosSetting.CHAOS_REPAIR_ARMOR_ADDED), getNumber(ChaosSetting.CHAOS_REPAIR_CLAN_PERCENT), getNumber(ChaosSetting.CHAOS_REPAIR_VEHICLE_PERCENT), getNumber(ChaosSetting.CHAOS_REPAIR_BATTLE_ARMOR_PERCENT), getDecimal(ChaosSetting.CHAOS_REPAIR_SUIT_PRICE), getNumber(ChaosSetting.CHAOS_REPAIR_PROTO_MEK_PERCENT), getNumber(ChaosSetting.CHAOS_REPAIR_LARGE_CRAFT_PERCENT), getNumber(ChaosSetting.CHAOS_REPAIR_LARGE_CRAFT_MAXIMUM), RepairWait.find(getText(ChaosSetting.CHAOS_REPAIR_WAIT)).orElseThrow(), getSwitch(ChaosSetting.CHAOS_REARM_PER_TON), getSwitch(ChaosSetting.CHAOS_REPAIR_ARMOR_FIRST), getNumber(ChaosSetting.CHAOS_REARM_INTRODUCTORY), getNumber(ChaosSetting.CHAOS_REARM_STANDARD), getNumber(ChaosSetting.CHAOS_REARM_ADVANCED));
    }

    /** @return the prices of repairs and ammunition for mercenaries */
    public RepairRules getMercenaryRepairs() {
        return new RepairRules(getNumber(ChaosSetting.MERCENARY_REPAIR_ARMOR_PERCENT), getNumber(ChaosSetting.MERCENARY_REPAIR_STRUCTURE_PERCENT), getNumber(ChaosSetting.MERCENARY_REPAIR_CRIPPLED_PERCENT), getNumber(ChaosSetting.MERCENARY_REPAIR_DESTROYED_PERCENT), getSwitch(ChaosSetting.MERCENARY_REPAIR_ARMOR_ADDED), getNumber(ChaosSetting.MERCENARY_REPAIR_CLAN_PERCENT), getNumber(ChaosSetting.MERCENARY_REPAIR_VEHICLE_PERCENT), getNumber(ChaosSetting.MERCENARY_REPAIR_BATTLE_ARMOR_PERCENT), getDecimal(ChaosSetting.MERCENARY_REPAIR_SUIT_PRICE), getNumber(ChaosSetting.MERCENARY_REPAIR_PROTO_MEK_PERCENT), getNumber(ChaosSetting.MERCENARY_REPAIR_LARGE_CRAFT_PERCENT), getNumber(ChaosSetting.MERCENARY_REPAIR_LARGE_CRAFT_MAXIMUM), RepairWait.find(getText(ChaosSetting.MERCENARY_REPAIR_WAIT)).orElseThrow(), getSwitch(ChaosSetting.MERCENARY_REARM_PER_TON), getSwitch(ChaosSetting.MERCENARY_REPAIR_ARMOR_FIRST), getNumber(ChaosSetting.MERCENARY_REARM_INTRODUCTORY), getNumber(ChaosSetting.MERCENARY_REARM_STANDARD), getNumber(ChaosSetting.MERCENARY_REARM_ADVANCED));
    }

    /** @return the terms of contracts and how they are negotiated */
    public ContractRules getContractRules() {
        return new ContractRules(getNumber(ChaosSetting.NEGOTIATION_REPUTATION_PER_SCALE),
              getNumber(ChaosSetting.NEGOTIATION_STEPS_PER_SCALE), getNumber(ChaosSetting.NEGOTIATION_SACRIFICED_STEPS),
              getNumber(ChaosSetting.NEGOTIATION_SACRIFICES), getNumber(ChaosSetting.CONTRACT_EXCHANGE_PERCENT),
              Map.of(Term.BASE_PAY, getList(ChaosSetting.CONTRACT_BASE_PAY_STEPS),
                    Term.COMMAND, getList(ChaosSetting.CONTRACT_COMMAND_STEPS),
                    Term.SALVAGE, getList(ChaosSetting.CONTRACT_SALVAGE_STEPS),
                    Term.SUPPORT, getList(ChaosSetting.CONTRACT_SUPPORT_STEPS),
                    Term.TRANSPORT, getList(ChaosSetting.CONTRACT_TRANSPORT_STEPS)));
    }

    /** @return how long a contract is, how many tracks it has, and in which months */
    public TrackRules getTrackRules() {
        List<Integer> raid = getNumbers(ChaosSetting.CONTRACT_TRACKS_RAID);
        List<Integer> garrison = getNumbers(ChaosSetting.CONTRACT_TRACKS_GARRISON);
        Map<ContractType, Integer> lengths = Map.of(
              ContractType.RAID, getNumber(ChaosSetting.CONTRACT_LENGTH_RAID),
              ContractType.EXPEDITION, getNumber(ChaosSetting.CONTRACT_LENGTH_EXPEDITION),
              ContractType.GARRISON, getNumber(ChaosSetting.CONTRACT_LENGTH_GARRISON),
              ContractType.RETAINER, getNumber(ChaosSetting.CONTRACT_LENGTH_RETAINER),
              ContractType.INVASION, getNumber(ChaosSetting.CONTRACT_LENGTH_INVASION));
        return new TrackRules(lengths, Map.of(ContractType.RAID, raid, ContractType.EXPEDITION, raid,
              ContractType.GARRISON, garrison, ContractType.RETAINER, garrison,
              ContractType.INVASION, getNumbers(ChaosSetting.CONTRACT_TRACKS_INVASION)),
              getNumber(ChaosSetting.MIN_BATTLES_PER_CONTRACT), getNumber(ChaosSetting.CONTRACT_SHORT_MONTHS),
              getMonths(ChaosSetting.CONTRACT_MONTHS_SHORT_1, ChaosSetting.CONTRACT_MONTHS_SHORT_2,
                    ChaosSetting.CONTRACT_MONTHS_SHORT_3),
              getMonths(ChaosSetting.CONTRACT_MONTHS_LONG_1, ChaosSetting.CONTRACT_MONTHS_LONG_2,
                    ChaosSetting.CONTRACT_MONTHS_LONG_3, ChaosSetting.CONTRACT_MONTHS_LONG_4,
                    ChaosSetting.CONTRACT_MONTHS_LONG_5, ChaosSetting.CONTRACT_MONTHS_LONG_6));
    }

    private List<List<List<Integer>>> getMonths(ChaosSetting... columns) {
        return Arrays.stream(columns).map(column -> getList(column).stream().map(ChaosValue::splitMonths).toList())
                     .toList();
    }

    private List<String> getList(ChaosSetting setting) {
        return ChaosValue.split(getText(setting));
    }

    private String getText(ChaosSetting setting) {
        String text = settings.apply(setting.getKey());
        String value = (text == null) ? null : text.strip();
        if (setting.getValue().isValid(value)) {
            return value;
        }
        LOGGER.warn("The setting {} cannot be \"{}\". The default {} is used. Correct it in the server configuration.",
              setting.getKey(), text, setting.getDefaultValue());
        return setting.getDefaultValue();
    }

    private boolean getSwitch(ChaosSetting setting) {
        return Boolean.parseBoolean(getText(setting));
    }

    private int getNumber(ChaosSetting setting) {
        return Integer.parseInt(getText(setting));
    }

    private double getDecimal(ChaosSetting setting) {
        return Double.parseDouble(getText(setting));
    }

    private List<Integer> getNumbers(ChaosSetting setting) {
        return ChaosValue.split(getText(setting)).stream().map(Integer::valueOf).toList();
    }

    private List<Level> getLevels(ChaosSetting setting) {
        return ChaosValue.split(getText(setting)).stream().map(level -> level.split(":"))
                     .map(parts -> new Level(Integer.parseInt(parts[0]), Integer.parseInt(parts[1]))).toList();
    }
}
