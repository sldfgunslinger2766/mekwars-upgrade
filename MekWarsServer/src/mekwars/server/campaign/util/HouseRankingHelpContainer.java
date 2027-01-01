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

/*
 * MekWars - Copyright (C) 2004
 *
 * Derived from MegaMekNET (http://www.sourceforge.net/projects/megameknet)
 *
 * This program is free software; you can redistribute it and/or modify it
 * under the terms of the GNU General Public License as published by the Free
 * Software Foundation; either version 2 of the License, or (at your option)
 * any later version.
 *
 * This program is distributed in the hope that it will be useful, but
 * WITHOUT ANY WARRANTY; without even the implied warranty of MERCHANTABILITY
 * or FITNESS FOR A PARTICULAR PURPOSE. See the GNU General Public License
 * for more details.
 */

package mekwars.server.campaign.util;

/**
 * Sorts factions by how much their influence has changed since the start, for the ranking.
 */
public class HouseRankingHelpContainer implements Comparable<Object> {
    mekwars.server.campaign.SHouse faction;
    int amount;

    public HouseRankingHelpContainer(mekwars.server.campaign.SHouse h) {
        this.faction = h;
        amount = 0;
    }

    public void addAmount(int a) {
        amount += a;
    }

    @Override
    public int compareTo(Object o) {
        mekwars.server.campaign.util.HouseRankingHelpContainer h = (mekwars.server.campaign.util.HouseRankingHelpContainer) o;
        if (amount - faction.getInitialHouseRanking() > h.getAmount() - h.getHouse().getInitialHouseRanking()) {
            return 1;
        } else if (amount - faction.getInitialHouseRanking() < h.getAmount() - h.getHouse().getInitialHouseRanking()) {
            return -1;
        }
        return this.getHouse().compareTo(h.getHouse());
    }

    public int getAmount() {
        return amount;
    }

    public void setAmount(int amount) {
        this.amount = amount;
    }

    public mekwars.server.campaign.SHouse getHouse() {
        return faction;
    }

    public void setHouse(mekwars.server.campaign.SHouse h) {
        this.faction = h;
    }

}
