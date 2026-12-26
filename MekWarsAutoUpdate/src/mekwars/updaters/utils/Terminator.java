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
 * $Id: Terminator.java,v 1.2 2006/09/04 17:03:15 urgru Exp $
 *
 *  * Integerated autoupdater into MekWarsAutoupdate --Torren
 *
 */

package mekwars.updaters.utils;

import java.io.File;
import java.util.LinkedList;
import java.util.List;

/**
 * @deprecated nothing uses this any more; use {@link Runtime#addShutdownHook(Thread)}
 */
@Deprecated(since = "0.8.0.0", forRemoval = true)
public class Terminator {
    //check every 5 seconds for a kill me or killme.txt file
    public static final int KILL_CHECK_INTERVAL = 5000;
    protected static Terminator instance_;
    protected List<VoidFunction> jobsToRunOnExit_ = new LinkedList<>();

    protected Terminator() {
        //create a new thread to kill this app when a file called 'killme'
        //or 'killme.txt' is created in the directory from which the app
        //was started
        Thread killer = new Thread("killer") {
            @Override
            public void run() {
                File killer1 = new File("killme");
                File killer2 = new File("killme.txt");
                while (true) {
                    if (killer1.exists() || killer2.exists()) {
                        String killString =
                              "killme file found; deleting and " +
                                    "calling terminator.exit(-13)";
                        System.err.println(killString);
                        System.err.println(killString);

                        killer1.delete();
                        killer2.delete();
                        Terminator.instance().exit(-13);
                    }

                    try {
                        Thread.sleep(KILL_CHECK_INTERVAL);
                    } catch (Exception e) {
                    }
                }
            }
        };

        killer.setDaemon(true);
        killer.start();
    }

    public void exit(int status) {
        runExitJobs();
        System.gc();
    }

    public static Terminator instance() {
        if (instance_ == null) {
            instance_ = new Terminator();
        }

        return instance_;
    }

    public void runExitJobs() {
        for (VoidFunction vf : jobsToRunOnExit_) {
            vf.execute();
        }
    }

    //com.navtools.networking.armi.networking.test code follows
    public static void main(String[] args) {
    }

    public void runOnExit(VoidFunction vf) {
        jobsToRunOnExit_.addFirst(vf);
    }
}
