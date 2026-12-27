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

package mekwars.common;

/**
 * Makes an empty campaign for one test. {@link CampaignData} registers itself in static fields; {@link #close()} puts the
 * old values back.
 */
public final class CampaignFixture implements AutoCloseable {
    private final CampaignData oldData = CampaignData.cd;
    private final TerrainProvider oldTerrains = PlanetEnvironments.data;
    private final CampaignData data = new CampaignData();

    public CampaignData data() {
        return data;
    }

    public House house(int id, String name) {
        House house = new House(id);
        house.setName(name);
        data.addHouse(house);
        return house;
    }

    @Override
    public void close() {
        CampaignData.cd = oldData;
        PlanetEnvironments.data = oldTerrains;
    }
}
