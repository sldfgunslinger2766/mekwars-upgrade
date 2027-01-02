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

package mekwars.common.gui.models;

import java.text.MessageFormat;
import java.util.ResourceBundle;

import mekwars.common.Unit;
import mekwars.common.campaign.CUnit;
import mekwars.common.campaign.clientutils.protocol.IClient;
import mekwars.common.gui.StatusColors.Meaning;
import mekwars.common.gui.panels.CHQPanel;
import mekwars.common.util.UnitUtils;

/** The states of a unit that the headquarters shows, each with a symbol and a word. A unit shows only one of them. */
public enum UnitState {
    FOR_SALE("$", Meaning.NEUTRAL),
    UNMAINTAINED("\u2715", Meaning.DANGER),
    /** It cannot be used for now, because of the locks of a mini campaign. */
    LOCKED("\u25A0", Meaning.NEUTRAL),
    NO_PILOT("\u25CB", Meaning.NEUTRAL),
    IN_REPAIR("\u25C6", Meaning.WARNING),
    REPAIR_WAITS("\u25C7", Meaning.WARNING),
    DESTROYED("\u25B2", Meaning.DANGER),
    CRIPPLED("\u25B2", Meaning.DANGER),
    STRUCTURE_DAMAGE("\u25B3", Meaning.WARNING),
    ARMOR_DAMAGE("\u25B3", Meaning.WARNING),
    /** A unit of the hangar that an army has already. */
    IN_ARMY("\u25A1", Meaning.NEUTRAL),
    READY("\u25CF", Meaning.GOOD);

    private static final ResourceBundle MESSAGES = ResourceBundle.getBundle("mekwars.common.gui.models.UnitState");

    private final String symbol;
    private final Meaning meaning;

    UnitState(String symbol, Meaning meaning) {
        this.symbol = symbol;
        this.meaning = meaning;
    }

    /**
     * @param unit         the unit
     * @param headquarters the panel that shows the unit
     * @param isInHangar   {@code true} if the unit is shown in the hangar, {@code false} if in an army
     *
     * @return the most important state of the unit
     */
    static UnitState find(CUnit unit, CHQPanel headquarters, boolean isInHangar) {
        if (unit.getStatus() == Unit.STATUS_FOR_SALE) {
            return FOR_SALE;
        }
        if (unit.getStatus() == Unit.STATUS_UNMAINTAINED) {
            return UNMAINTAINED;
        }
        if (headquarters.isUseUnitLocking() && unit.isLocked()) {
            return LOCKED;
        }
        if (unit.hasVacantPilot()) {
            return NO_PILOT;
        }
        IClient client = headquarters.getClient();
        if (headquarters.useAdvanceRepairs()) {
            if (UnitUtils.isRepairing(unit.getEntity())) {
                return IN_REPAIR;
            }
            if ((client.getRMT() != null) && client.getRMT().hasQueuedOrders(unit.getId())) {
                return REPAIR_WAITS;
            }
        }
        if (headquarters.isKeepingDamage()) {
            DamageLevel damage = DamageLevel.find(unit.getEntity());
            if (damage != DamageLevel.NONE) {
                return switch (damage) {
                    case DESTROYED -> DESTROYED;
                    case CRIPPLED -> CRIPPLED;
                    case STRUCTURE -> STRUCTURE_DAMAGE;
                    default -> ARMOR_DAMAGE;
                };
            }
        }
        if (isInHangar && (headquarters.getPlayer().getAmountOfTimesUnitExistsInArmies(unit.getId()) > 0)) {
            return IN_ARMY;
        }
        return READY;
    }

    /** @return what the color of this state has to say */
    public Meaning getMeaning() {
        return meaning;
    }

    /**
     * @param armies  the numbers of the armies with the unit
     * @param isShort {@code true} for a short name, which fits into the small boxes
     *
     * @return the symbol and the name of this state
     */
    public String getText(String armies, boolean isShort) {
        String shortKey = name() + ".short";
        String key = (isShort && MESSAGES.containsKey(shortKey)) ? shortKey : name();
        return symbol + ' ' + MessageFormat.format(MESSAGES.getString(key), armies);
    }
}
