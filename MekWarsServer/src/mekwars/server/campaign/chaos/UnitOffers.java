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

package mekwars.server.campaign.chaos;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;

import mekwars.server.campaign.SUnit;
import mekwars.server.campaign.pilot.SPilot;

/**
 * The units and pilots that a faction offers to one player. An offer stays the same until the player buys it or the month ends, so nobody
 * can ask again and again for a better unit. Offers are not saved: a restart of the server forgets them.
 */
public final class UnitOffers {
    /**
     * Units for a player.
     *
     * @param key     the faction and what the player asked for
     * @param request the arguments of the command with which the player asked
     * @param period  the month of the offer
     * @param units   the units, at least one
     */
    record Offer(String key, String request, String period, List<SUnit> units) {
        /** @return the number with which the player buys */
        int getId() {
            return units.getFirst().getId();
        }
    }

    /**
     * A pilot for a player who cannot choose one.
     *
     * @param factionId the faction that offers the pilot
     * @param period    the month of the offer
     * @param pilot     the pilot
     */
    record PilotOffer(int factionId, String period, SPilot pilot) {}

    private final Map<String, Offer> offers = new HashMap<>();
    private final Map<Integer, PilotOffer> pilots = new HashMap<>();

    synchronized Optional<Offer> find(String key) {
        return Optional.ofNullable(offers.get(key));
    }

    synchronized Optional<Offer> find(int id) {
        return offers.values().stream().filter(offer -> offer.getId() == id).findFirst();
    }

    synchronized void add(Offer offer) {
        offers.put(offer.key(), offer);
    }

    synchronized void remove(Offer offer) {
        offers.remove(offer.key(), offer);
    }

    synchronized Optional<PilotOffer> findPilot(int unitType) {
        return Optional.ofNullable(pilots.get(unitType));
    }

    synchronized void addPilot(int unitType, PilotOffer offer) {
        pilots.put(unitType, offer);
    }

    synchronized void removePilot(int unitType) {
        pilots.remove(unitType);
    }
}
