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

package mekwars.server.util;

class BoolMatrixOps {
    public BoolMatrixOps() {

    }

    public static boolean[] and(boolean[] a, boolean[] b) {
        if (a.length != b.length) {
            return null;
        }
        boolean[] r = new boolean[a.length];
        for (int i = 0; i < r.length; i++) {
            r[i] = a[i] && b[i];
        }
        return r;
    }

    public static boolean equal(boolean[] a, boolean[] b) {
        if (a.length != b.length) {
            return false;
        }
        boolean res = true;
        for (int i = 0; i < a.length; i++) {
            res &= a[i] == b[i];
        }
        return res;
    }

    public static boolean GreaterOrEqual(boolean[] a, boolean[] b) throws ArrayIndexOutOfBoundsException {
        if (a.length != b.length) {
            throw new ArrayIndexOutOfBoundsException();
        }
        boolean res = true;
        for (int i = 0; i < a.length; i++) {
            if (a[i] != b[i]) {
                res = a[i];
                break;
            }
        }
        return res;
    }
}
