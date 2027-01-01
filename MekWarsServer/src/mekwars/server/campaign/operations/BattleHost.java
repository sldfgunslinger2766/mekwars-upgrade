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

package mekwars.server.campaign.operations;

import java.net.InetAddress;

import jakarta.annotation.Nullable;

/**
 * A host as a player has joined it. Dedicated hosts sign on without a password, so another program could take the name of
 * one that is gone, or even replace it. That is why the network address belongs to it, too.
 *
 * @param name    the name under which the host has signed on
 * @param address its network address, or {@code null} if that is unknown
 */
public record BattleHost(String name, @Nullable InetAddress address) {
    /**
     * @param otherName    the name of a user
     * @param otherAddress the network address of the user
     *
     * @return {@code true} if the user is this host, also after it has signed on again from the same address
     */
    public boolean isSame(String otherName, @Nullable InetAddress otherAddress) {
        return name.equalsIgnoreCase(otherName) && (address != null) && address.equals(otherAddress);
    }
}
