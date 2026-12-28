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

/*
 * MekWars - Copyright (C) 2004
 *
 * Derived from MegaMekNET (http://www.sourceforge.net/projects/megameknet)
 * Original author Helge Richter (McWizard)
 *
 * This program is free software; you can redistribute it and/or modify it under
 * the terms of the GNU General Public License as published by the Free Software
 * Foundation; either version 2 of the License, or (at your option) any later
 * version.
 *
 * This program is distributed in the hope that it will be useful, but WITHOUT
 * ANY WARRANTY; without even the implied warranty of MERCHANTABILITY or FITNESS
 * FOR A PARTICULAR PURPOSE. See the GNU General Public License for more
 * details.
 */
package mekwars.common.gui.dialogs.buildtableviewer;

import mekwars.common.util.UnitFileNames;

/**
 * An object representing one line of a build table, either a unit or a link to another table
 *
 * @author Spork
 *
 */
public class BuildTableEntry implements Comparable<BuildTableEntry> {

    /** Entry type indicating this line is a link/reference to another {@link BuildTable}, not a unit. */
    public final static int ENTRY_TYPE_TABLE = 0;
    /** Entry type indicating this line refers directly to a specific unit. */
    public final static int ENTRY_TYPE_UNIT = 1;

    /** Relative frequency/weight of this entry within its build table; higher values are more likely to be picked. */
    private int chance = 0;
    /** The entry's text: either a unit file reference or the name of a linked build table, depending on {@link #type}. */
    private String entry = "";
    /** The kind of entry this is: {@link #ENTRY_TYPE_TABLE} or {@link #ENTRY_TYPE_UNIT} (defaults to -1/unset). */
    private int type = -1;

    /**
     * Constructor
     */
    public BuildTableEntry() {

    }

    /**
     * Constructor
     *
     * @param type   the type of entry (table, unit)
     * @param chance the frequency of the entry
     * @param entry  the String describing the entry
     */
    public BuildTableEntry(int type, int chance, String entry) {
        this.type = type;
        this.chance = chance;
        this.entry = entry;
    }

    /**
     * Get the entry text
     *
     * @return the entry text
     */
    public String getEntry() {
        return entry;
    }

    /**
     * Get the text to show for the entry: the name of the table, or the unit without the extension of its file
     *
     * @return the text
     */
    public String getDescription() {
        return (type == ENTRY_TYPE_UNIT) ? UnitFileNames.removeExtension(entry) : entry;
    }

    /**
     * Set the text of the entry
     *
     * @param entry the text to set
     */
    public void setEntry(String entry) {
        this.entry = entry;
    }

    /**
     * Compare to another BuildTableEntry.  Sorts by type first, then by frequency
     */
    @Override
    public int compareTo(BuildTableEntry buildTableEntry) {
        int result;

        result = Integer.compare(getType(), buildTableEntry.getType());
        if (result != 0) {
            return result;
        }

        return (Integer.compare(getChance(), buildTableEntry.getChance())) * -1;
    }

    /**
     * Get the type of entry
     *
     * @return the type
     */
    public int getType() {
        return type;
    }

    /**
     * Set the type of entry (table, unit)
     *
     * @param type the type to set
     */
    public void setType(int type) {
        this.type = type;
    }

    /**
     * Get the frequency of the entry
     *
     * @return the frequency
     */
    public int getChance() {
        return chance;
    }

    /**
     * Set the frequency of the entry
     *
     * @param chance the chance to set
     */
    public void setChance(int chance) {
        this.chance = chance;
    }
}
