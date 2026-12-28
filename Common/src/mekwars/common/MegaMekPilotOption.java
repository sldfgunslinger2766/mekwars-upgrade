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
 *
 * This program is free software; you can redistribute it and/or modify it
 * under the terms of the GNU General Public License as published by the Free
 * Software Foundation; either version 2 of the License, or (at your option)
 * any later version.
 *
 * This program is distributed in the hope that it will be useful, but
 * WITHOUT ANY WARRANTY; without even the implied warranty of MERCHANTABILITY
 * or FITNESS FOR A PARTICULAR PURPOSE. See the GNU General Public License
 * for more details.
 */

/*
 * Created on 18.04.2004
 *
 */
package mekwars.common;

/**
 * Immutable-in-practice wrapper pairing the internal MegaMek name of a "Level 3" pilot option (a Special Pilot
 * Ability / quirk toggle from MegaMek's pilot options list) with a boolean on/off value.
 * <p>
 * Used as a simple carrier when MekWars needs to communicate/store a single pilot option's name and state (e.g.
 * when transmitting a pilot's selected SPAs between server and client), rather than depending directly on
 * MegaMek's own pilot-option data structures.
 *
 * @author Helge Richter
 */
public class MegaMekPilotOption {
    /** The internal (MegaMek) name of the pilot option/SPA, as used by MegaMek's option lookup. */
    private String megaMekName;
    /** Whether the option is enabled ({@code true}) or disabled ({@code false}) for the pilot. */
    private boolean value;

    /**
     * No-arg constructor leaving {@link #megaMekName} {@code null} and {@link #value} {@code false}. Fields must be
     * populated by other means (e.g. reflection/deserialization) since there are no setters.
     */
    public MegaMekPilotOption() {

    }

    /**
     * @param name  the internal MegaMek name of the pilot option.
     * @param value whether the option is currently enabled for the pilot.
     */
    public MegaMekPilotOption(String name, boolean value) {
        megaMekName = name;
        this.value = value;
    }

    /**
     * @return Returns the megaMekName.
     */
    public String getMegaMekName() {
        return megaMekName;
    }

    /**
     * @return Returns the value.
     */
    public boolean isValue() {
        return value;
    }
}
