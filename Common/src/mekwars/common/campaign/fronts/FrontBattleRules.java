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
package mekwars.common.campaign.fronts;

/**
 * The rules for battles on fronts that the operator can change at any time. What the file of a front says counts more.
 *
 * @param operation       the name of the operation with which battles are fought
 * @param planet          the name of the planet on which they take place
 * @param isChallenge     {@code true} if players choose their opponents, {@code false} if the first one who is ready fights
 * @param percent         the part of its whole force that the first side can bring
 * @param opposingPercent the size of the other side in percent of the first one
 * @param armyMinutes     how long a player can choose an army; 0 for no limit
 * @param isLateLosing    {@code true} if a player who takes longer loses, {@code false} if the battle is cancelled
 * @param hasAerospace    whether armies can have aerospace units
 * @param hasArtillery    whether armies can have units with artillery weapons
 */
public record FrontBattleRules(String operation, String planet, boolean isChallenge, int percent, int opposingPercent,
                               int armyMinutes, boolean isLateLosing, boolean hasAerospace, boolean hasArtillery) {
    /**
     * @param front a front
     * @param track one of its tracks
     *
     * @return the name of the operation with which the track is fought
     */
    public String getOperation(Front front, FrontTrack track) {
        if (!track.operation().isEmpty()) {
            return track.operation();
        }
        return front.operation().isEmpty() ? operation : front.operation();
    }

    /**
     * @param front a front
     *
     * @return the name of the planet on which its battles take place
     */
    public String getPlanet(Front front) {
        return front.planet().isEmpty() ? planet : front.planet();
    }

    /**
     * @param track a track
     *
     * @return the part of its whole force that the first side can bring
     */
    public int getPercent(FrontTrack track) {
        return (track.percent() > 0) ? track.percent() : percent;
    }

    /**
     * @param track a track
     *
     * @return the size of the other side in percent of the first one
     */
    public int getOpposingPercent(FrontTrack track) {
        return (track.opposingPercent() > 0) ? track.opposingPercent() : opposingPercent;
    }
}
