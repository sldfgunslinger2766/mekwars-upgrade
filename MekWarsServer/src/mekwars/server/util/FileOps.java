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

class FileOps {
    private java.io.File file;
    private java.io.FileInputStream fis;
    private java.io.BufferedReader br;

    public FileOps(String file) {
        this();
        this.file = new java.io.File(file);
    }

    public FileOps() {

    }

    public int openFile() {
        try {
            fis = new java.io.FileInputStream(file);
            br = new java.io.BufferedReader(new java.io.InputStreamReader(fis));
            return 0;
        } catch (java.io.FileNotFoundException ex) {
            return 1;
        }
    }

    public int closeFile() {
        try {
            fis.close();
            br.close();
            return 0;
        } catch (java.io.IOException ex) {
            return 1;
        }
    }

    public String getTextFromFile() {

        try {
            return br.readLine();
        } catch (java.io.IOException ex) {
            return "";
        }
    }

    public boolean eofFile() {
        try {
            return !br.ready();
        } catch (java.io.IOException ex) {
            return true;
        }
    }
}
