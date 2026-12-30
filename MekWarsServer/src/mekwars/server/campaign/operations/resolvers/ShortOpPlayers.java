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

import java.util.HashMap;
import java.util.Vector;

import megamek.logging.MMLogger;
import mekwars.server.campaign.SPlayer;

/**
 * The teams of a battle, by their numbers.
 */
public class ShortOpPlayers {
    private final static MMLogger LOGGER = MMLogger.create(ShortOpPlayers.class);
    private final HashMap<Integer, Team> teams;

    public ShortOpPlayers() {
        teams = new java.util.HashMap<>();
    }

    public void addTeam(int id, Vector<SPlayer> players) {
        Team t = new Team(id, players);
        teams.put(id, t);
    }

    /**
     * Temporary method for troubleshooting
     */
    public void reportTeams() {
        for (int id : teams.keySet()) {
            LOGGER.debug(String.format("SOP Reporting: TeamID %s", id));
            Team t = getTeam(id);
            for (SPlayer p : t.getPlayers()) {
                LOGGER.debug("==> {}", p.getName());
            }
        }
    }

    /**
     * @param id
     *
     * @return Team if the id exists, null if not
     *
     * @author Spork
     */
    public Team getTeam(int id) {
        return teams.get(id);
    }

    /**
     * @param pName - the name of the player to find
     *
     * @return int teamID.  If the player is not found, the method returns -1
     *
     * @author Spork
     */
    int getTeamByPlayer(String pName) {
        for (Team t : teams.values()) {
            if (t.playerPlaysFor(pName)) {
                return t.getID();
            }
        }
        return -1;
    }
}
