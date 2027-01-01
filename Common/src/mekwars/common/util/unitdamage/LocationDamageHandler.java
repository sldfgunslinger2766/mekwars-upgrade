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

import java.util.List;
import java.util.StringTokenizer;

import megamek.codeUtilities.MathUtility;
import megamek.common.CriticalSlot;
import megamek.common.equipment.AmmoMounted;
import megamek.common.equipment.IArmorState;
import megamek.common.equipment.Mounted;
import megamek.common.units.Entity;

/**
 * Writes and reads the damage of fighters, ProtoMeks, battle armor and infantry. The text has the same parts as that of
 * {@link MekDamageHandler}, separated by "-": armor, internal structure, critical slots and ammunition. The fifth part,
 * {@link SystemDamage}, is only there if it is needed. A location of battle armor is a suit, and the structure of infantry
 * its number of troopers.
 */
public class LocationDamageHandler extends AbstractUnitDamageHandler {
    private static final String PART_DELIMITER = "-";
    private static final String DELIMITER = "%";
    private static final String EMPTY_PART = "%%";
    private static final String DAMAGED = "^";
    private static final String BREACHED = "X";
    /** The place of {@link SystemDamage} in the text. */
    static final int SYSTEMS_PART = 4;

    @Override
    public String buildDamageString(Entity unit, boolean sendAmmo) {
        StringBuilder armor = new StringBuilder();
        StringBuilder internal = new StringBuilder();
        StringBuilder slots = new StringBuilder();
        for (int location = 0; location < unit.locations(); location++) {
            if (UnitAssessment.isArmorDamaged(unit, location, false)) {
                add(armor, location, Math.max(unit.getArmor(location), 0));
            }
            if (UnitAssessment.isInternalDamaged(unit, location)) {
                add(internal, location, Math.max(unit.getInternal(location), 0));
            }
            for (int index = 0; index < unit.getNumberOfCriticalSlots(location); index++) {
                CriticalSlot slot = unit.getCritical(location, index);
                if (slot == null) {
                    continue;
                }
                if (slot.isDamaged()) {
                    add(slots, location, index, DAMAGED);
                }
                if (slot.isBreached()) {
                    add(slots, location, index, BREACHED);
                }
            }
        }

        StringBuilder ammo = new StringBuilder();
        if (sendAmmo) {
            List<AmmoMounted> bins = unit.getAmmo();
            for (int index = 0; index < bins.size(); index++) {
                AmmoMounted bin = bins.get(index);
                if (bin.getUsableShotsLeft() != UnitRestorer.getFullShots(bin)) {
                    add(ammo, index, bin.getUsableShotsLeft());
                }
            }
        }
        return toPart(armor) + toPart(internal) + toPart(slots) + toPart(ammo) + getSystemsPart(unit);
    }

    private static void add(StringBuilder part, Object... values) {
        for (Object value : values) {
            part.append(value).append(DELIMITER);
        }
    }

    private static String toPart(StringBuilder values) {
        return (values.isEmpty() ? EMPTY_PART : values) + PART_DELIMITER;
    }

    /**
     * @param unit a unit
     *
     * @return the last part of the text, with the delimiter; empty if it is not needed
     */
    static String getSystemsPart(Entity unit) {
        String systems = SystemDamage.toText(unit);
        return systems.isEmpty() ? "" : (systems + PART_DELIMITER);
    }

    /**
     * Reads the last part of a text, if there is one.
     *
     * @param unit   the unit that gets the damage
     * @param report the text
     */
    static void applySystemsPart(Entity unit, String report) {
        String[] parts = report.split(PART_DELIMITER);
        if (parts.length > SYSTEMS_PART) {
            SystemDamage.apply(unit, parts[SYSTEMS_PART]);
        }
    }

    /**
     * Takes away what only the Repair Shop can repair, for campaigns with other repairs.
     *
     * @param report the damage of a Mek or vehicle
     *
     * @return the damage without hits on systems outside of critical slots
     */
    public static String withoutSystems(String report) {
        String[] parts = report.split(PART_DELIMITER);
        if (parts.length <= SYSTEMS_PART) {
            return report;
        }
        return String.join(PART_DELIMITER, List.of(parts).subList(0, SYSTEMS_PART)) + PART_DELIMITER;
    }

    @Override
    public void applyDamageString(Entity unit, String report, boolean isRepairing) {
        String[] parts = report.split(PART_DELIMITER);
        StringTokenizer armor = getTokens(parts, 0);
        while (armor.countTokens() > 1) {
            int location = readNumber(armor);
            int points = readNumber(armor);
            if (location < unit.locations()) {
                unit.setArmor(points, location);
            }
        }

        StringTokenizer slots = getTokens(parts, 2);
        while (slots.countTokens() > 2) {
            applyToSlot(unit, readNumber(slots), readNumber(slots), slots.nextToken());
        }

        StringTokenizer ammo = getTokens(parts, 3);
        List<AmmoMounted> bins = unit.getAmmo();
        while (ammo.countTokens() > 1) {
            int index = readNumber(ammo);
            int shots = readNumber(ammo);
            if (index < bins.size()) {
                bins.get(index).setShotsLeft(shots);
            }
        }
        applySystemsPart(unit, report);

        // after the equipment, because field guns without a crew are lost
        StringTokenizer internal = getTokens(parts, 1);
        while (internal.countTokens() > 1) {
            int location = readNumber(internal);
            int points = readNumber(internal);
            if (location < unit.locations()) {
                unit.setInternal((points > 0) ? points : IArmorState.ARMOR_DESTROYED, location);
            }
        }
        // counts the troopers that can shoot
        unit.applyDamage();
    }

    private static StringTokenizer getTokens(String[] parts, int index) {
        return new StringTokenizer((index < parts.length) ? parts[index] : "", DELIMITER);
    }

    private static int readNumber(StringTokenizer tokens) {
        return Math.max(MathUtility.parseInt(tokens.nextToken(), 0), 0);
    }

    private static void applyToSlot(Entity unit, int location, int index, String damage) {
        boolean isThere = (location < unit.locations()) && (index < unit.getNumberOfCriticalSlots(location));
        CriticalSlot slot = isThere ? unit.getCritical(location, index) : null;
        if (slot == null) {
            return;
        }
        Mounted<?> mounted = slot.getMount();
        if (damage.equals(BREACHED)) {
            slot.setBreached(true);
            if (mounted != null) {
                mounted.setBreached(true);
            }
            return;
        }
        slot.setDestroyed(true);
        if (mounted != null) {
            mounted.setShotsLeft(0);
            mounted.setDestroyed(true);
        }
    }
}
