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

package mekwars.common.chaos;

import java.util.Optional;
import java.util.ResourceBundle;

/** The system of rules and money that a campaign uses. It is chosen for a new campaign and cannot change later. */
public enum CampaignSystem {
    /** Money, influence and reward points, as MekWars always had them. */
    CLASSIC("Classic"),
    /** Warchest and support points, by the rules of Campaign Operations. */
    CHAOS_CAMPAIGN("ChaosCampaign"),
    /** Contracts and support points, by the rules of the Hot Spots books. */
    MERCENARIES("ChaosCampaignMercenaries");

    private static final ResourceBundle MESSAGES =
          ResourceBundle.getBundle("mekwars.common.chaos.CampaignSystem");

    private final String key;

    CampaignSystem(String key) {
        this.key = key;
    }

    /** @return the name in settings and saved files, which never changes */
    public String getKey() {
        return key;
    }

    /** @return the name that people see */
    public String getDisplayName() {
        return MESSAGES.getString(key);
    }

    /** @return {@code true} if players have warchest points */
    public boolean usesWarchestPoints() {
        return this == CHAOS_CAMPAIGN;
    }

    /** @return {@code true} if players have support points; they then replace the money of {@link #CLASSIC} */
    public boolean usesSupportPoints() {
        return this != CLASSIC;
    }

    /** @return {@code true} if players have a Reputation, see {@link ReputationRules} */
    public boolean usesReputation() {
        return this == MERCENARIES;
    }

    /**
     * Finds a system by its name in settings and saved files.
     *
     * @param key the name
     *
     * @return the system, or empty if the name is unknown; it must not be replaced by a default for a saved campaign
     */
    public static Optional<CampaignSystem> find(String key) {
        for (CampaignSystem system : values()) {
            if (system.key.equals(key)) {
                return Optional.of(system);
            }
        }
        return Optional.empty();
    }
}
