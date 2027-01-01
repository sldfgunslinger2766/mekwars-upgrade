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

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.HashMap;
import java.util.Map;

import megamek.common.units.BipedMek;
import mekwars.common.campaign.pilot.skills.PilotSkill;
import mekwars.common.chaos.TrainingState;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

/** Tests the prices of training for pilots. */
class PilotUpgradeCostTest {
    private final Map<String, String> settings = new HashMap<>(Map.of("BaseRollToLevel", "100",
          "MultiplierPerPreviousLevel", "2", "GiftedPercent", "0.25"));
    private final Pilot pilot = new Pilot("Cara", 4, 5);

    private int cost(int gunnery, int piloting, boolean isGunnery) {
        return PilotUpgradeCost.forSkill(pilot, gunnery, piloting, isGunnery, new BipedMek(), settings::get);
    }

    @Test
    void priceDependsOnBothSkills() {
        assertEquals(200, cost(4, 5, true));
        assertEquals(200, cost(4, 5, false));
        assertEquals(400, cost(3, 5, false));
        // never free
        assertEquals(200, cost(8, 8, true));
    }

    @Test
    void chaosCampaignHasPricesInSupportPoints() {
        assertFalse(PilotUpgradeCost.isPaidWithSupportPoints(settings::get));
        assertEquals(40, PilotUpgradeCost.forAbility(20, 2, settings::get));

        settings.putAll(Map.of("CampaignSystem", "ChaosCampaign", "ChaosGunneryPrices", "200", "ChaosPilotingPrices",
              "150", "ChaosAbilityPrice", "100"));
        assertTrue(PilotUpgradeCost.isPaidWithSupportPoints(settings::get));
        // a pilot who has not fought pays three times as much
        assertEquals(600, cost(4, 5, true));
        pilot.setTrainingState(TrainingState.FOUGHT);
        assertEquals(200, cost(4, 5, true));
        assertEquals(150, cost(4, 5, false));
        assertEquals(0, cost(0, 5, true));
        assertEquals(200, PilotUpgradeCost.forAbility(20, 2, settings::get));
        assertEquals(0, PilotUpgradeCost.forAbility(0, 1, settings::get));
    }

    @Test
    void naturalAptitudeDoesNotMakeTrainingMoreExpensive() {
        pilot.getSkills().add(new PilotSkill(PilotSkill.NaturalAptitudeGunnerySkillID, "Natural Aptitude", -1));

        assertEquals(200, cost(3, 5, true));
    }

    @ParameterizedTest
    @CsvSource({ "8, 10", "4, 50", "1, 80" })
    void mekHqPriceDependsOnOneSkill(int value, int price) {
        settings.put(PilotUpgradeCost.USE_MEKHQ_COSTS, "true");

        assertEquals(price, cost(value, 5, true));
        assertEquals(price, cost(4, value, false));
    }

    @Test
    void onlyGiftedPilotsHaveADiscount() {
        assertEquals(200, PilotUpgradeCost.withDiscount(pilot, 200, settings::get));

        pilot.getSkills().add(new PilotSkill(PilotSkill.GiftedID, "Gifted", -1));
        assertEquals(150, PilotUpgradeCost.withDiscount(pilot, 200, settings::get));
    }

    @ParameterizedTest
    @CsvSource({ "5, 5, 190", "0.05, 5, 190", "0, 0, 200", "25, 25, 150", "150, 100, 0", "-1, 0, 200", "'', 0, 200", "x, 0, 200" })
    void giftedPercentCanAlsoBeAFraction(String setting, double percent, int price) {
        settings.put("GiftedPercent", setting);
        pilot.getSkills().add(new PilotSkill(PilotSkill.GiftedID, "Gifted", -1));

        assertEquals(percent, PilotUpgradeCost.getGiftedPercent(settings::get), 0.001);
        assertEquals(price, PilotUpgradeCost.withDiscount(pilot, 200, settings::get));
    }
}
