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

package mekwars.server.campaign.chaos;

import java.util.OptionalInt;

import megamek.common.units.Entity;
import mekwars.common.campaign.pilot.Pilot;
import mekwars.common.chaos.ChaosRules;
import mekwars.common.chaos.CrewRules;
import mekwars.common.chaos.PriceRules;
import mekwars.common.chaos.PriceRules.Crew;
import mekwars.common.chaos.PriceRules.Experience;
import mekwars.common.util.unitdamage.UnitAssessment;
import mekwars.server.campaign.CampaignMain;
import mekwars.server.campaign.SPlayer;
import mekwars.server.campaign.SUnit;

/**
 * What decides the price of personnel for a player.
 *
 * @param prices         the prices
 * @param crews          which personnel there is
 * @param isClan         {@code true} if the faction of the player belongs to the Clans
 * @param hasOwnBarracks {@code true} if the player has a pool of pilots for units with one pilot
 */
record CrewTerms(PriceRules prices, CrewRules crews, boolean isClan, boolean hasOwnBarracks) {
    /**
     * @param player a player in a campaign for which {@link UnitTrade#isEnabled()} is {@code true}
     *
     * @return the terms for the player
     */
    static CrewTerms find(SPlayer player) {
        ChaosRules rules = new ChaosRules(CampaignMain.campaignMain::getConfig);
        return new CrewTerms(rules.getPrices().orElseThrow(), rules.getCrewRules().orElseThrow(),
              player.getMyHouse().isClan(), CampaignMain.campaignMain.getBooleanConfig("AllowPersonalPilotQueues"));
    }

    /** @return {@code false} if the player puts a pilot from the own barracks into the unit */
    boolean isSoldWithCrew(SUnit unit) {
        return !(hasOwnBarracks && unit.isSinglePilotUnit());
    }

    /** @return {@code true} if the unit is sold with a crew that somebody must still choose */
    boolean isCrewChosen(SUnit unit) {
        return isSoldWithCrew(unit) && unit.hasVacantPilot();
    }

    /** @return the SP for a crew that is already there; better than what can be hired costs like the best one */
    int getPriceOfPresentCrew(SUnit unit) {
        Entity entity = unit.getEntity();
        return getPriceBySkill(UnitAssessment.getCrew(entity), UnitAssessment.countTroopers(entity), unit.getPilot());
    }

    /** @return the SP for a certain pilot; better than what can be hired costs like the best one */
    int getPriceBySkill(Crew crew, int troopers, Pilot pilot) {
        int reached = crews.getExperience(crew, pilot.getGunnery(), pilot.getPiloting()).ordinal();
        for (int index = reached; index >= 0; index--) {
            OptionalInt price = prices.getHiringPrice(crew, troopers, Experience.values()[index], isClan);
            if (price.isPresent()) {
                return price.getAsInt();
            }
        }
        return 0;
    }

    /** @return the SP for a new crew, or empty if nobody with this experience can be hired */
    OptionalInt getHiringPrice(SUnit unit, Experience experience) {
        Entity entity = unit.getEntity();
        return prices.getHiringPrice(UnitAssessment.getCrew(entity), UnitAssessment.countTroopers(entity), experience,
              isClan);
    }

    /** @return the experience that the crew really gets: some personnel is always green */
    Experience limit(SUnit unit, Experience experience) {
        return crews.getPossible(UnitAssessment.getCrew(unit.getEntity())).contains(experience) ? experience
                     : Experience.GREEN;
    }
}
