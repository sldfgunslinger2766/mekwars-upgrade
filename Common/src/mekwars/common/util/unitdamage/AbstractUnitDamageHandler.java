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

package mekwars.common.util.unitdamage;

import megamek.common.units.Entity;

/**
 * Strategy/template base class for encoding and decoding a unit's battle damage as a compact,
 * delimited "damage string" used by MekWars to persist and transmit post-battle
 * repair/salvage state.
 * <p>
 * MekWars does not serialize the full {@link Entity} state for repair bookkeeping; instead each
 * unit type produces (via {@link #buildDamageString}) and consumes (via {@link #applyDamageString})
 * a compact text representation covering armor, internal structure, critical hit/repair
 * status, and (optionally) remaining ammunition. This lets the repair bay UI and the
 * server-side campaign persistence layer store/replay damage without needing a full unit
 * snapshot.
 * <p>
 * Concrete subclasses implement the unit-type-specific encoding rules (the location indices,
 * whether rear/turret armor exists, whether crit slots even apply, etc.). Instances are
 * obtained through {@link UnitDamageHandlerFactory#getHandler(Entity)}, which inspects the
 * runtime type of the {@link Entity} and picks the matching handler:
 * <ul>
 * <li>{@link MekDamageHandler} - BattleMeks (fully implemented, most complex)</li>
 * <li>{@link VehicleDamageHandler} - Combat vehicles/tanks (fully implemented)</li>
 * <li>{@link AeroDamageHandler} - Aerospace units (stub, not yet implemented)</li>
 * <li>{@link BattleArmorDamageHandler} - Battle armor (stub, not yet implemented)</li>
 * <li>{@link InfantryDamageHandler} - Conventional infantry (stub, not yet implemented)</li>
 * <li>{@link ProtoDamageHandler} - ProtoMeks (stub, not yet implemented)</li>
 * <li>{@link GenericDamageHandler} - Fallback for any unrecognized entity type</li>
 * </ul>
 *
 * @see UnitDamageHandlerFactory
 */
public abstract class AbstractUnitDamageHandler {

    /**
     * Default no-arg constructor. Subclasses are stateless; a new handler instance is created
     * per call to {@link UnitDamageHandlerFactory#getHandler(Entity)}.
     */
    public AbstractUnitDamageHandler() {
    }

    /**
     * Encodes the current damage/repair state of {@code unit} (armor, internal structure,
     * critical slot status, and optionally ammo) into a compact delimited string suitable for
     * storage or transmission, and later replay via {@link #applyDamageString}.
     *
     * @param unit     the entity whose current damage state should be captured
     * @param sendAmmo whether remaining ammunition counts should also be included in the
     *                 resulting string
     * @return an implementation-defined delimited damage string; the exact format is
     *         unit-type-specific and only guaranteed to round-trip through the same
     *         handler's {@link #applyDamageString}
     */
    public abstract String buildDamageString(Entity unit, boolean sendAmmo);

    /**
     * Parses a damage string previously produced by {@link #buildDamageString} and applies the
     * encoded armor, internal structure, critical slot, and ammo state back onto {@code unit}.
     *
     * @param unit        the entity to mutate in place
     * @param report      the delimited damage string to parse, as produced by
     *                    {@link #buildDamageString}
     * @param isRepairing {@code true} when this application represents a repair-bay action
     *                    (e.g. re-flagging equipment as under repair rather than fully
     *                    clearing outstanding repair-queue bookkeeping); {@code false} when
     *                    simply restoring/recording damage
     */
    public abstract void applyDamageString(Entity unit, String report, boolean isRepairing);
}
