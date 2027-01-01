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

/**
 * Which rules each part of a campaign uses. Code that needs to know whether a rule counts asks here and not for the
 * {@link CampaignSystem}, because {@link CampaignSystem#CUSTOM} can mix them.
 *
 * @param usesWarchestPoints {@code true} if players have warchest points
 * @param usesSupportPoints  {@code true} if players have support points, which then replace CBills
 * @param pilots             how pilots improve
 * @param prices             the prices for buying, selling, hiring and healing
 * @param repairs            the prices for repairs and ammunition
 * @param hasContracts       {@code true} if players have contracts
 * @param hasForceLimits     {@code true} if the Scale limits the forces
 * @param hasReputation      {@code true} if players have a Reputation
 */
public record CampaignParts(boolean usesWarchestPoints, boolean usesSupportPoints, PilotRules pilots, PriceSource prices,
                            PriceSource repairs, boolean hasContracts, boolean hasForceLimits, boolean hasReputation) {
    /** How pilots improve. */
    public enum PilotRules {
        /** As MekWars always did it. */
        CLASSIC("Classic"),
        /** Training for support points after each battle, by the rules of Campaign Operations. */
        CHAOS_CAMPAIGN("ChaosCampaign"),
        /** See {@link MercenaryPilots#NAMED_PILOTS}. */
        NAMED_PILOTS("NamedPilots"),
        /** See {@link MercenaryPilots#ALL_PILOTS}. */
        ALL_PILOTS("AllPilots");

        private final String key;

        PilotRules(String key) {
            this.key = key;
        }

        static Optional<PilotRules> find(String key) {
            for (PilotRules rules : values()) {
                if (rules.key.equals(key)) {
                    return Optional.of(rules);
                }
            }
            return Optional.empty();
        }
    }

    /** Where prices come from. */
    public enum PriceSource {
        /** The prices of MekWars, converted from CBills if the campaign uses support points. */
        CLASSIC("Classic"),
        /** The prices of the Chaos Campaign. */
        CHAOS_CAMPAIGN("ChaosCampaign"),
        /** The prices of Chaos Campaign: Mercenaries. */
        MERCENARIES("Mercenaries");

        private final String key;

        PriceSource(String key) {
            this.key = key;
        }

        static Optional<PriceSource> find(String key) {
            for (PriceSource source : values()) {
                if (source.key.equals(key)) {
                    return Optional.of(source);
                }
            }
            return Optional.empty();
        }
    }
}
