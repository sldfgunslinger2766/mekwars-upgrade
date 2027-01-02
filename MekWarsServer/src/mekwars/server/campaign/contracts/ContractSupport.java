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

package mekwars.server.campaign.contracts;

import jakarta.annotation.Nullable;
import mekwars.common.chaos.ChaosRules;
import mekwars.common.util.unitdamage.UnitAssessment;
import mekwars.server.campaign.CampaignMain;
import mekwars.server.campaign.SPlayer;
import mekwars.server.campaign.SUnit;

/**
 * The share of the employer in the price of repairs, ammunition and healing. It begins with the first month of the contract
 * and ends when the player goes on after the last one.
 *
 * <p>The employer does not pay for damage from elsewhere. A unit that is damaged at the signing, or comes damaged to the
 * player, is paid by the player until it has been completely repaired once.</p>
 */
public final class ContractSupport {
    private ContractSupport() {}

    private static boolean isHealingCovered() {
        return new ChaosRules(CampaignMain.campaignMain::getConfig).isHealingCovered();
    }

    /**
     * @param player the player
     * @param unit   the unit that gets repairs or ammunition
     * @param price  the normal price
     *
     * @return what the player pays
     */
    public static int getPrice(SPlayer player, SUnit unit, int price) {
        return getShare(player, unit, price);
    }

    /**
     * @param player the player
     * @param unit   the unit of the pilot, or {@code null} for a pilot in the barracks
     * @param price  the normal price of the healing
     *
     * @return what the player pays
     */
    public static int getHealingPrice(SPlayer player, @Nullable SUnit unit, int price) {
        return isHealingCovered() ? getShare(player, unit, price) : price;
    }

    private static int getShare(SPlayer player, @Nullable SUnit unit, int price) {
        PlayerContract contract = Contracts.appliesTo(player) ? player.getContract().orElse(null) : null;
        boolean isCovered = (contract != null)
                                  && (contract.month() > 0)
                                  && ((unit == null) || contract.isCovered(unit.getId()));
        return isCovered ? contract.terms().getOwnShare(price) : price;
    }

    /**
     * @param unit a unit
     *
     * @return {@code true} if the unit needs something now that a contract would pay; missing ammunition does not count
     */
    static boolean isDamaged(SUnit unit) {
        boolean isPilotWounded = !unit.hasVacantPilot() && (unit.getPilot() != null) && (unit.getPilot().getHits() > 0);
        return UnitAssessment.isDamaged(unit.getEntity()) || (isPilotWounded && isHealingCovered());
    }

    /**
     * Notes that a unit was repaired or its pilot healed. If nothing is left to do, the employer pays from now on.
     *
     * @param player the player
     * @param unit   the unit
     */
    public static void noteService(SPlayer player, SUnit unit) {
        boolean isListed = player.getContract().filter(contract -> !contract.isCovered(unit.getId())).isPresent();
        if (isListed && !isDamaged(unit)) {
            player.changeContract(contract -> contract.withUnit(unit.getId(), true));
        }
    }

    /**
     * Notes a unit that comes to a player from elsewhere, for example bought or from salvage.
     *
     * @param player the player
     * @param unit   the unit
     */
    public static void noteArrival(SPlayer player, SUnit unit) {
        if (player.getContract().isPresent() && isDamaged(unit)) {
            player.changeContract(contract -> contract.withUnit(unit.getId(), false));
        }
    }
}
