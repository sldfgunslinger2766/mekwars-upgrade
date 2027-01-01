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
 * Sorts players by their experience, for the ranking.
 */
public class EXPRankingContainer implements Comparable<Object> {

    mekwars.server.campaign.SmallPlayer player;

    public EXPRankingContainer(mekwars.server.campaign.SmallPlayer p) {
        player = p;
    }

    public mekwars.server.campaign.SHouse getMyHouse() {
        return player.getMyHouse();
    }

    public String getFluffText() {
        return player.getFluffText();
    }

    @Override
    public int compareTo(Object o) {
        mekwars.server.campaign.util.EXPRankingContainer p = (mekwars.server.campaign.util.EXPRankingContainer) o;
        if (this.getExperience() > p.getExperience()) {return 1;} else if (this.getExperience() < p.getExperience()) {
            return -1;
        }
        return p.getName().compareTo(this.getName());
    }

    public int getExperience() {
        return player.getExperience();
    }

    public String getName() {
        return player.getName();
    }
}
