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

import java.util.List;
import java.util.Map;
import java.util.function.UnaryOperator;

import megamek.logging.MMLogger;
import mekwars.common.chaos.NamedPilotRules.Field;
import mekwars.common.chaos.NamedPilotRules.Level;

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

    /** @return the exchange of the currencies of the Chaos Campaign */
    public WarchestRules getWarchestRules() {
        return new WarchestRules(getNumber(ChaosSetting.CHAOS_START_WARCHEST_POINTS),
              getNumber(ChaosSetting.CHAOS_START_SUPPORT_POINTS), getNumber(ChaosSetting.CHAOS_WARCHEST_POINTS_PER_MONTH),
              getSwitch(ChaosSetting.CHAOS_ALLOW_SUPPORT_TO_WARCHEST), getNumbers(ChaosSetting.CHAOS_TECHNOLOGY_LIMITS),
              getNumbers(ChaosSetting.CHAOS_TECHNOLOGY_MODIFIERS));
    }

    /** @return the training of pilots in the Chaos Campaign */
    public PilotTrainingRules getWarchestTraining() {
        return new PilotTrainingRules(getNumbers(ChaosSetting.CHAOS_GUNNERY_PRICES),
              getNumbers(ChaosSetting.CHAOS_PILOTING_PRICES), getNumber(ChaosSetting.CHAOS_IDLE_TRAINING_FACTOR), false, 0,
              0);
    }

    /** @return limits, pay and prices of the mercenaries */
    public MercenaryRules getMercenaryRules() {
        return new MercenaryRules(getNumber(ChaosSetting.MERCENARY_BATTLE_VALUE_PER_SCALE),
              getNumber(ChaosSetting.MERCENARY_CONTRACT_PERCENT), getNumber(ChaosSetting.MERCENARY_UNITS_PER_SCALE),
              getNumber(ChaosSetting.MERCENARY_BATTLE_VALUE_PER_HANDICAP), getNumber(ChaosSetting.MERCENARY_COMBAT_PAY),
              getNumber(ChaosSetting.MERCENARY_UNSUCCESSFUL_PERCENT),
              getNumber(ChaosSetting.MERCENARY_ALL_OBJECTIVES_PERCENT), getNumber(ChaosSetting.MERCENARY_MAINTENANCE),
              getNumber(ChaosSetting.MERCENARY_BASE_PAY), getNumber(ChaosSetting.MERCENARY_TRAVEL_PRICE),
              getNumber(ChaosSetting.MERCENARY_SELLING_PERCENT),
              getNumber(ChaosSetting.MERCENARY_DAMAGED_SELLING_PERCENT));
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
              getNumbers(ChaosSetting.MERCENARY_PILOTING_PRICES), getNumber(ChaosSetting.MERCENARY_IDLE_TRAINING_FACTOR),
              getSwitch(ChaosSetting.MERCENARY_TRAINING_BETWEEN_CONTRACTS),
              getNumber(ChaosSetting.MERCENARY_FREE_ADVANCES), getNumber(ChaosSetting.MERCENARY_BATTLE_VALUE_PER_ADVANCE));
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
