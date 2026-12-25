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

package mekwars.client;

import megamek.logging.MMLogger;

class PurgeAutoSaves implements Runnable {
    private static final MMLogger LOGGER = MMLogger.create(PurgeAutoSaves.class);

    public PurgeAutoSaves() {
        super();
    }

    @Override
    public void run() {
        long twoHours = 2 * 60 * 60 * 1000;
        try {
            while (true) {
                java.io.File saveFiles = new java.io.File("./savegames");
                if (!saveFiles.exists()) {
                    return;
                }
                java.io.FilenameFilter filter = new AutoSaveFilter();
                java.io.File[] fileList = saveFiles.listFiles(filter);
                for (java.io.File savedFile : fileList) {
                    long lastTime = savedFile.lastModified();
                    if (savedFile.exists()
                              && savedFile.isFile()
                              && (lastTime < (System.currentTimeMillis() - twoHours))) {
                        try {
                            LOGGER.info("Purging File: "
                                                   + savedFile.getName()
                                                   + " Time: "
                                                   + lastTime
                                                   + " purge Time: "
                                                   + (System.currentTimeMillis() - twoHours));
                            savedFile.delete();
                        } catch (Exception ex) {
                            LOGGER.error("Error trying to delete these files!");
                            LOGGER.error(ex, "");
                        }
                    }
                }
                Thread.sleep(twoHours);
            }
        } catch (Exception ex) {
            return;
        }
    }
}// end PurgeAutoSaves
