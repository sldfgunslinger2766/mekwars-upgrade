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
package mekwars.common.campaign.pilot;

import java.util.Locale;
import java.util.Optional;
import java.util.function.UnaryOperator;

import megamek.codeUtilities.MathUtility;
import megamek.common.units.Entity;
import mekhq.campaign.personnel.skills.SkillType;
import mekwars.common.campaign.pilot.skills.PilotSkill;
import mekwars.common.chaos.ChaosRules;
import mekwars.common.chaos.PilotTrainingRules;
import mekwars.common.chaos.TrainingLimit;

/**
 * Prices of the training that players buy for their pilots: with experience in a Classic campaign, and with support points
 * if {@link PilotTrainingRules} count. The server charges and the client shows them, so both use this class. Every method gets the settings of the server as a function from the name of a setting to its value.
 */
public final class PilotUpgradeCost {
    /** Setting: gunnery and piloting cost what MekHQ asks for them, not what BaseRollToLevel gives. */
    public static final String USE_MEKHQ_COSTS = "UseMekHQSkillCosts";

    private PilotUpgradeCost() {
    }

    /**
     * Tells how players pay for the training of their pilots.
     *
     * @param settings the settings of the server
     *
     * @return {@code true} if training costs the player support points, {@code false} if it costs experience of the pilot
     */
    public static boolean isPaidWithSupportPoints(UnaryOperator<String> settings) {
        return getTrainingRules(settings).isPresent();
    }

    private static Optional<PilotTrainingRules> getTrainingRules(UnaryOperator<String> settings) {
        return new ChaosRules(settings).getTraining();
    }

    /**
     * Calculates the price of a special ability, before the discount for gifted pilots.
     *
     * @param experience the price in experience from the settings; 0 or less if the ability is not for sale
     * @param level      1 for a new ability, more for the next level of one that the pilot already has
     * @param settings   the settings of the server
     *
     * @return the price in support points or experience, see {@link #isPaidWithSupportPoints}; 0 or less if the ability
     *       cannot be bought
     */
    public static int forAbility(int experience, int level, UnaryOperator<String> settings) {
        if (experience <= 0) {
            return 0;
        }
        return getTrainingRules(settings).map(PilotTrainingRules::abilityPrice).orElse(experience) * level;
    }

    /**
     * Calculates the price of the next better gunnery or piloting, before the discount for gifted pilots. It is in support
     * points or experience, see {@link #isPaidWithSupportPoints}.
     *
     * @param pilot     the pilot, whose natural aptitudes count
     * @param gunnery   the present gunnery; not taken from the pilot, so that several steps can be added up
     * @param piloting  the present piloting
     * @param isGunnery {@code true} to improve gunnery, {@code false} for piloting
     * @param entity    the unit of the pilot, which decides the kind of skill in MekHQ
     * @param settings  the settings of the server
     *
     * @return the price, 0 or less if the skill cannot be bought
     */
    public static int forSkill(Pilot pilot, int gunnery, int piloting, boolean isGunnery, Entity entity,
          UnaryOperator<String> settings) {
        Optional<PilotTrainingRules> training = getTrainingRules(settings);
        if (training.isPresent()) {
            if ((isGunnery ? gunnery : piloting) < 1) {
                return 0;
            }
            boolean hasFought = pilot.getTrainingState().hasFought();
            return isGunnery ? training.get().getGunneryPrice(gunnery, hasFought)
                         : training.get().getPilotingPrice(piloting, hasFought);
        }
        if (Boolean.parseBoolean(settings.apply(USE_MEKHQ_COSTS))) {
            return isGunnery ?
                         PilotPersonnel.getImprovementCost(SkillType.getGunnerySkillFor(entity), gunnery) :
                         PilotPersonnel.getImprovementCost(SkillType.getDrivingSkillFor(entity), piloting);
        }

        int totalSkill = gunnery + piloting;
        if (pilot.getSkills().has(PilotSkill.NaturalAptitudeGunnerySkillID)) {
            totalSkill++;
        }
        if (pilot.getSkills().has(PilotSkill.NaturalAptitudePilotingSkillID)) {
            totalSkill++;
        }
        // a total of 10 or more would be free
        return Integer.parseInt(settings.apply("BaseRollToLevel"))
                     * Integer.parseInt(settings.apply("MultiplierPerPreviousLevel"))
                     * (10 - Math.min(9, totalSkill));
    }

    /**
     * Tells whether a pilot can train now, or must fight first. Only the Chaos Campaign limits this.
     *
     * @param pilot    the pilot
     * @param skill    {@code gunnery}, {@code piloting}, or any other text for a special ability
     * @param settings the settings of the server
     *
     * @return {@code true} if the limit between two battles allows it, whatever it costs
     */
    public static boolean isAllowedNow(Pilot pilot, String skill, UnaryOperator<String> settings) {
        Optional<PilotTrainingRules> training = getTrainingRules(settings);
        if (training.isEmpty()) {
            return true;
        }
        TrainingLimit limit = training.get().limit();
        return switch (skill.toLowerCase(Locale.ROOT)) {
            case "gunnery" -> limit.isGunneryPossible(pilot.getTrainingState());
            case "piloting" -> limit.isPilotingPossible(pilot.getTrainingState());
            default -> limit.isAbilityPossible(pilot.getTrainingState());
        };
    }

    /**
     * Takes off the discount for pilots with the skill Gifted.
     *
     * @param pilot    the pilot
     * @param cost     the full price
     * @param settings the settings of the server
     *
     * @return the price for this pilot
     */
    public static int withDiscount(Pilot pilot, int cost, UnaryOperator<String> settings) {
        if (!pilot.getSkills().has(PilotSkill.GiftedID)) {
            return cost;
        }
        return (int) Math.round(cost * (100 - getGiftedPercent(settings)) / 100);
    }

    /**
     * Reads the bonus of pilots with the skill Gifted. It is the discount for training, or the additional chance to gain a
     * skill if players do not train their pilots. Servers may still have a fraction from the time when the discount was
     * one, so 0.05 is the same as 5.
     *
     * @param settings the settings of the server
     *
     * @return the bonus in percent, from 0 to 100; 0 if the setting is not a number
     */
    public static double getGiftedPercent(UnaryOperator<String> settings) {
        double percent = MathUtility.parseDouble(settings.apply("GiftedPercent"), 0.0);
        if (percent < 1) {
            percent *= 100;
        }
        return Math.clamp(percent, 0, 100);
    }
}
