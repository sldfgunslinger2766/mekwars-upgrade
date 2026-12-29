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

import java.util.function.UnaryOperator;

import megamek.codeUtilities.MathUtility;
import megamek.common.units.Entity;
import mekhq.campaign.personnel.skills.SkillType;
import mekwars.common.campaign.pilot.skills.PilotSkill;

/**
 * Prices of the training that players buy for their pilots. The server charges and the client shows them, so both use
 * this class. Every method gets the settings of the server as a function from the name of a setting to its value.
 */
public final class PilotUpgradeCost {
    /** Setting: gunnery and piloting cost what MekHQ asks for them, not what BaseRollToLevel gives. */
    public static final String USE_MEKHQ_COSTS = "UseMekHQSkillCosts";
    /** Setting: the player pays with CBills, not with the experience of the pilot. */
    public static final String PAY_WITH_CBILLS = "PilotUpgradesCostCBills";
    /** Setting: the CBills for each point of experience that the training would cost. */
    public static final String CBILLS_PER_EXPERIENCE = "CBillsPerPilotExp";

    private PilotUpgradeCost() {
    }

    /**
     * Calculates the experience for the next better gunnery or piloting, before the discount for gifted pilots.
     *
     * @param pilot     the pilot, whose natural aptitudes count
     * @param gunnery   the present gunnery; not taken from the pilot, so that several steps can be added up
     * @param piloting  the present piloting
     * @param isGunnery {@code true} to improve gunnery, {@code false} for piloting
     * @param entity    the unit of the pilot, which decides the kind of skill in MekHQ
     * @param settings  the settings of the server
     *
     * @return the experience, 0 or less if the skill cannot be bought
     */
    public static int forSkill(Pilot pilot, int gunnery, int piloting, boolean isGunnery, Entity entity,
          UnaryOperator<String> settings) {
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

    /**
     * Tells whether players pay for training with CBills.
     *
     * @param settings the settings of the server
     *
     * @return {@code true} for CBills, {@code false} for the experience of the pilot
     */
    public static boolean isPaidWithCBills(UnaryOperator<String> settings) {
        return Boolean.parseBoolean(settings.apply(PAY_WITH_CBILLS));
    }

    /**
     * Converts a price in experience to CBills. Parts of a CBill are rounded up, so that no training is free.
     *
     * @param experience the price in experience
     * @param settings   the settings of the server
     *
     * @return the price in CBills, 0 or less if the server has set no price
     */
    public static int toCBills(int experience, UnaryOperator<String> settings) {
        return (int) Math.ceil(experience * Double.parseDouble(settings.apply(CBILLS_PER_EXPERIENCE)));
    }
}
