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

import megamek.logging.MMLogger;
import mekwars.common.chaos.ChaosRules;
import mekwars.common.chaos.PriceRules;
import mekwars.server.campaign.CampaignMain;
import mekwars.server.campaign.SPlayer;
import mekwars.server.campaign.SUnit;
import mekwars.server.campaign.chaos.UnitTrade;

/**
 * Who gets the salvage of a battle under a contract (Hot Spots: Draconis Reach, pp. 31 and 32). If nobody has won, both sides
 * keep their own units.
 */
public final class ContractSalvage {
    private static final MMLogger LOGGER = MMLogger.create(ContractSalvage.class);

    /** What happens to the salvage if this player wins. */
    public enum Claim {
        /** Contracts do not matter: the operation decides. */
        OPERATION,
        /** Everybody keeps their own units. */
        NONE,
        /** The employer takes the units of the enemy, and the winner gets a share of their value. */
        EMPLOYER
    }

    private ContractSalvage() {}

    private static ChaosRules getRules() {
        return new ChaosRules(CampaignMain.campaignMain::getConfig);
    }

    /**
     * Finds out by which rules a player fights. Ask before the month of the player counts the battle.
     *
     * @param player a player of a battle
     *
     * @return what happens to the salvage if this player wins
     */
    public static Claim getClaim(SPlayer player) {
        if (!Contracts.appliesTo(player)) {
            return Claim.OPERATION;
        }
        PlayerContract contract = player.getContract().orElse(null);
        if (contract != null) {
            return (contract.battlesLeft() > 0) ? Claim.EMPLOYER : Claim.NONE;
        }
        boolean isMissionWithSalvage = getRules().getMissions().filter(missions -> missions.hasSalvage()).isPresent();
        return isMissionWithSalvage ? Claim.OPERATION : Claim.NONE;
    }

    /**
     * Pays a player for a unit that the employer takes. Its damage does not matter.
     *
     * @param winner a player whose claim is {@link Claim#EMPLOYER}
     * @param unit   the unit of the enemy
     *
     * @return the SP that the player has got
     */
    public static int pay(SPlayer winner, SUnit unit) {
        int percent = winner.getContract().orElseThrow().terms().salvagePercent();
        PriceRules prices = getRules().getPrices().orElseThrow();
        int added = winner.addSupportPoints(prices.getSalvageShare(UnitTrade.getWare(unit), percent));
        winner.changeContract(contract -> contract.withPay(added));
        LOGGER.info("{} earned {} SP for the salvage of {} #{}.", winner.getName(), added, unit.getModelName(),
              unit.getId());
        return added;
    }
}
