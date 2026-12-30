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
 * MekWars - Copyright (C) 2018
 *
 * Original author - Bob Eldred (spork@mekwars.org)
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

package mekwars.hpgnet;

import java.util.Vector;
import java.util.concurrent.TimeUnit;

/**
 * Regularly deletes servers that have not reported for a long time, and then makes the web pages again.
 */
public class HPGPurgeThread extends Thread {

    HPGNet tracker;

    /**
     * The thread in charge of deleting expired tracker entries
     *
     */
    public HPGPurgeThread(HPGNet tracker) {
        this.tracker = tracker;
    }

    /**
     * Start running the purge thread
     */
    @Override
    public synchronized void run() {

        /*
         * Pause the thread for 10 minutes initially - this is the default period between
         * updates from servers and will allow for servers to get reconnected just in case
         */
        this.extendedWait(600000);

        // the thread is a daemon, so the loop ends with the program
        while (true) {
            purge();

            int hours = Integer.parseInt(tracker.getConfig().getProperty("purgefrequency", "12"));
            extendedWait(TimeUnit.HOURS.toMillis(Math.max(1, hours)));
        }
    }

    /** Removes the servers that were silent for too long, and renews the warnings of the others on the page. */
    private void purge() {
        if (tracker.isBusy()) {
            this.extendedWait(90000);
        }

        /*
         * Begin blocking
         */
        tracker.getPurgingThreads().add(this);

        try {
            Vector<HPGSubscriber> toDelete = new Vector<>();

            for (HPGSubscriber sub : tracker.getSubscribers()) {
                sub.calculateThreatLevel();
                // silent servers send no reports that would renew their warning on the page
                sub.generateHTMLString();
                if (sub.getThreatLevel() == HPGSubscriber.THREAT_LEVEL_PURGE) {
                    toDelete.add(sub);
                }
            }

            for (HPGSubscriber sub : toDelete) {
                tracker.delete(sub);
            }

            tracker.generateHTML();
        } catch (RuntimeException ex) {
            // such as a report that changed the list at the same time; the next purge tries again
            tracker.addToLog("- purge failed.");
            tracker.addToLog(ex);
        } finally {
            // reports are only processed while nothing is purged
            tracker.getPurgingThreads().remove(this);
        }
    }

    /**
     * Waits.  Because that's what threads do
     *
     */
    private void extendedWait(long time) {
        try {
            wait(time);
        } catch (InterruptedException e) {
            tracker.addToLog(e);
        }
    }
}
