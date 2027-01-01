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

package mekwars.common.chaos;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertThrows;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.List;
import java.util.Map;
import java.util.Optional;

import mekwars.common.chaos.CrewRules.Skills;
import mekwars.common.chaos.PriceRules.Crew;
import mekwars.common.chaos.PriceRules.Experience;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

/** Tests which personnel players can hire. */
class CrewRulesTest {
    private static CrewRules rules(Map<String, String> settings) {
        return ChaosRulesTest.rules(settings).getCrewRules().orElseThrow();
    }

    @Test
    void theBooksLetPlayersChoose() {
        CrewRules chaos = rules(Map.of("CampaignSystem", "ChaosCampaign"));
        CrewRules mercenaries = rules(Map.of("CampaignSystem", "ChaosCampaignMercenaries"));

        assertTrue(chaos.isChosenByPlayer());
        assertTrue(mercenaries.isChosenByPlayer());
        assertEquals(new Skills(4, 5), chaos.skills().get(Experience.REGULAR));
        assertEquals(List.of(Experience.GREEN), chaos.getPossible(Crew.FOOT_INFANTRY));
        assertEquals(List.of(Experience.values()), chaos.getPossible(Crew.MEK_PILOT));
        assertEquals(List.of(Experience.values()), mercenaries.getPossible(Crew.PROTOMEK_PILOT));
        assertTrue(chaos.isReplacementPaid());
        assertTrue(mercenaries.isReplacementPaid());
    }

    @Test
    void operatorsCanChangeEverything() {
        CrewRules rules = rules(Map.of("CampaignSystem", "ChaosCampaign", "ChaosCrewChoice", "Random",
              "ChaosVeteranSkills", "2, 3", "ChaosExperiencedTroops", "true", "ChaosPaidReplacement", "false"));

        assertFalse(rules.isChosenByPlayer());
        assertFalse(rules.isReplacementPaid());
        assertEquals(new Skills(2, 3), rules.skills().get(Experience.VETERAN));
        assertEquals(List.of(Experience.values()), rules.getPossible(Crew.JUMP_INFANTRY));
    }

    @Test
    void classicCampaignsHaveNone() {
        assertEquals(Optional.empty(), ChaosRulesTest.rules(Map.of("CampaignSystem", "Classic")).getCrewRules());
        assertThrows(IllegalArgumentException.class, () -> new CrewRules(true, Map.of(), false, true, true));
    }

    @ParameterizedTest(name = "{0} with {1}/{2} is {3}")
    @CsvSource({ "MEK_PILOT, 7, 8, GREEN", "MEK_PILOT, 5, 5, GREEN", "MEK_PILOT, 4, 5, REGULAR", "MEK_PILOT, 3, 5, REGULAR",
          "MEK_PILOT, 3, 4, VETERAN", "MEK_PILOT, 0, 1, VETERAN", "FOOT_INFANTRY, 3, 4, GREEN" })
    void skillsDecideTheExperience(Crew crew, int gunnery, int piloting, Experience experience) {
        assertEquals(experience,
              rules(Map.of("CampaignSystem", "ChaosCampaign")).getExperience(crew, gunnery, piloting));
    }
}
