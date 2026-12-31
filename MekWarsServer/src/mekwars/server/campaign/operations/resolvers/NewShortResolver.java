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

package mekwars.server.campaign.operations.resolvers;

import mekwars.common.UnitFactory;
import mekwars.server.campaign.SPlanet;
import mekwars.server.campaign.operations.ShortOperation;

/**
 * Beginning of a new class to work out the results of battles. It does not calculate anything yet;
 * {@code ShortResolver} does this work.
 */
public class NewShortResolver {
    private int gameID;
    private ShortOpPlayers players;
    private SPlanet planet;
    private ShortOperation op;
    private UnitFactory factory;
    private String opName;

    private boolean canTakeLand;
    private boolean canTakeUnits;
    private boolean canTakeComponents;
    private boolean affectsELO;

    public NewShortResolver(int gameId, SPlanet sPlanet, ShortOperation shortOperation, ShortOpPlayers shortOpPlayers) {
        this.gameID = gameId;
        planet = sPlanet;
        op = shortOperation;
        players = shortOpPlayers;
        opName = op.getName();
    }

    private int calculateLandExchange() {
        return 0;
    }

    private int calculateUnitExchange() {
        return 0;
    }

    private int calculateComponentExchange() {
        return 0;
    }
}
