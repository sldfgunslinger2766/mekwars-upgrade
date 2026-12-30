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

package mekwars.server.campaign.autoresolve;

import mekwars.server.campaign.SPlayer;
import mekwars.server.campaign.SUnit;

/**
 * A unit in a battle that the server resolves itself, with its side, its movement and its target.
 */
public class VirtualUnit {

    private final SUnit unit;
    private final SPlayer player;
    private final boolean attacker;
    private VirtualUnit.MovementMode movementMode;
    private int movementDistance;
    private VirtualUnit target;

    public VirtualUnit(SUnit unit, SPlayer player, boolean attacker) {
        this.unit = unit;
        this.player = player;
        this.attacker = attacker;
    }

    /**
     * Reports the State of the Unit to the Player
     */
    public void reportStateToPlayer() {
        unit.reportStateToPlayer(player);
    }

    public void setMovement(VirtualUnit.MovementMode mode, int distance) {
        this.movementMode = mode;
        this.movementDistance = distance;
    }

    public VirtualUnit.MovementMode getMovementMode() {
        return movementMode;
    }

    public int getMovementDistance() {
        return movementDistance;
    }

    public SUnit getUnit() {
        return unit;
    }

    public SPlayer getPlayer() {
        return player;
    }

    public boolean isAttacker() {
        return attacker;
    }

    public VirtualUnit getTarget() {
        return target;
    }

    public void setTarget(VirtualUnit target) {
        this.target = target;
    }

    public int getId() {
        return unit.getId();
    }

    /**
     * How a unit moves in a turn.
     */
    public enum MovementMode {
        STANDING, WALKING, RUNNING, JUMPING
    }
}
