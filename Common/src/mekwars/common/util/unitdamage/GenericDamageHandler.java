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
 * Fallback {@link AbstractUnitDamageHandler} strategy used by
 * {@link UnitDamageHandlerFactory#getHandler(Entity)} when the supplied {@link Entity} doesn't
 * match any of the recognized MegaMek unit types (Mek, Tank, Aero, BattleArmor, ProtoMek,
 * Infantry). The factory logs an error before returning this handler, so its use generally
 * indicates either an unsupported/unexpected {@code Entity} subclass or a new unit type added
 * to MegaMek that this package has not yet been updated to handle.
 * <p>
 * Both methods are unconditional no-ops: {@link #buildDamageString} always returns the sentinel
 * empty-sections string {@code "%%-%%-%%"}, and {@link #applyDamageString} does nothing.
 *
 * @see UnitDamageHandlerFactory#getHandler(Entity)
 */
public class GenericDamageHandler extends AbstractUnitDamageHandler {

    /**
     * Always returns the sentinel empty damage string; this handler does not know how to
     * inspect {@code unit}'s damage state.
     *
     * @param unit     ignored
     * @param sendAmmo ignored
     * @return the sentinel empty damage string {@code "%%-%%-%%"}
     */
    @Override
    public String buildDamageString(Entity unit, boolean sendAmmo) {
        // Nothing really to do here.  We've not implemented whatever
        // unit type this is attached to
        return "%%-%%-%%";
    }

    /**
     * Does nothing; {@code unit} is left unmodified regardless of the contents of
     * {@code report}. Per the inline comment, units routed to this handler are assumed not to
     * take damage in a way this package tracks.
     *
     * @param unit        ignored
     * @param report      ignored
     * @param isRepairing ignored
     */
    @Override
    public void applyDamageString(Entity unit, String report, boolean isRepairing) {
        // Nothing to do here - this type doesn't take damage
        return;
    }

}
