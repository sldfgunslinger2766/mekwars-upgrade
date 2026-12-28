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

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.net.Socket;
import java.util.Date;
import java.util.StringTokenizer;


/**
 * Thread which processes information transmitted to the tracker by MekWarsServers. Servers send simple strings which
 * note the type of information to follow with a header, and use %'s as delimits.
 * <p>
 * Types are as follows: 1) ServerStart - SS% header. Sent when a server boots. Contains vital information like server
 * name and link to homepage. 2) UpdateInfo  - Overwrites select information from SS%, including the description and
 * link. Server name may not be changed. Uses UI% as lead. 3) PhoneHome   - Most common command. Sent by server on a
 * schedule set by a server operator (eg - every 10 minutes). Contains information re: number of players currently
 * online, the number of running/recently completed games, and more. Uses PH% as lead.
 */
public class HPGProcessingThread extends Thread {

    //VARIABLES
    Socket sock;
    HPGNet tracker;

    //CONSTRUCTOR
    public HPGProcessingThread(Socket s, HPGNet t) {
        sock = s;
        tracker = t;
        tracker.addToLog("- new processing thread");
    }

    @Override
    public synchronized void run() {

        String line = "";
        try {
            BufferedReader reader = new BufferedReader(new InputStreamReader(sock.getInputStream()));
            line = reader.readLine();
            reader.close();
            sock.close();
            tracker.addToLog("- line read, socket closed.");
        } catch (Exception e) {
            tracker.addToLog("- line read failed. terminating this processing thread.");
            return;//kill this processing attempt if cant read line
        }

        /*
         * Line was read and stored, and socket is closed. Ensure
         * that writing to the record now would not interfere with a
         * purge or page generation by pausing until neither operation
         * is in progress, then process the line.
         */
        while (tracker.isGeneratingHTML() || tracker.isPurging()) {
            try {
                tracker.addToLog("- processing blocked. wait 5 seconds.");
                this.wait(5000);//5 seconds
            } catch (Exception e) {
                //do nothing on interrupt
            }
        }

        /*
         * Now that we're going to start processing the line, add
         * to the vector to block other operations. Note that
         * multiple processing threads can be run simultaneously as they
         * will be writing to different files.
         */
        //add this thread to the processing vector
        tracker.getProcessingThreads().add(this);
        tracker.addToLog("- being processing line. block other threads (" +
                               tracker.getProcessingThreads().size() +
                               " record(s) being processed)");
        tracker.addToLog(line);

        try {
            processLine(line);
        } catch (RuntimeException ex) {
            // such as a line with missing fields, which anybody can send
            tracker.addToLog("- incomplete or wrong line. stop processing.");
            tracker.addToLog(ex);
        } finally {
            //the page is only generated while nothing is processed
            tracker.getProcessingThreads().remove(this);
        }
    }

    /** Stores the content of one report and updates the page. */
    private void processLine(String line) {
        //break out if there's no actual text in line
        if (line == null || line.trim().isEmpty()) {
            tracker.addToLog("- empty line. stop processing. unblock.");
            return;
        }

        //Create tokenizer and draw header
        StringTokenizer stringTokenizer = new StringTokenizer(line, "%");
        String lead = stringTokenizer.nextToken();

        /*
         * If the header is SS%, this is a server starting up. Delete
         * any old info file and replace with these values.
         *
         * This indicates a legacy system.  Not all the functionality will
         * be available
         */
        switch (lead) {
            case "SS" -> {
                String name = stringTokenizer.nextToken();
                HPGSubscriber sub = tracker.getSubscriber(name);

                boolean isNew = false;

                if (sub == null) {
                    sub = new HPGSubscriber();
                    sub.setTracker(tracker);
                    isNew = true;
                }

                String url = stringTokenizer.nextToken();
                String version = stringTokenizer.nextToken();
                String desc = stringTokenizer.nextToken();

                if (isNew) {
                    sub.setName(name);
                } else {
                    tracker.rename(sub, name);
                }
                sub.setUrl(url);
                sub.setMWVersion(version);
                sub.setDescription(desc);
                sub.setLegacy(true);
                sub.update(0, 0, 0);

                if (isNew) {
                    tracker.registerNewSubscriber(sub);
                }

                sub.setLastUpdated(new Date());
                sub.calculateThreatLevel();
                sub.generateHTMLString();
                tracker.save(sub);

            }


            /*
             * If the header begins with UI%, update link and
             * description but leave server name in-tact.
             *
             * Also for legacy servers
             */
            case "UI" -> {
                String name = stringTokenizer.nextToken();
                String url = stringTokenizer.nextToken();
                String version = stringTokenizer.nextToken();
                String desc = stringTokenizer.nextToken();

                tracker.addToLog("Updating " + name);

                HPGSubscriber sub = tracker.getSubscriber(name);

                boolean isNew = false;

                if (sub == null) {
                    sub = new HPGSubscriber();
                    sub.setTracker(tracker);
                    isNew = true;
                }

                if (isNew) {
                    sub.setName(name);
                } else {
                    tracker.rename(sub, name);
                }
                sub.setUrl(url);
                sub.setMWVersion(version);
                sub.setDescription(desc);
                sub.setLegacy(true);

                if (isNew) {
                    sub.update(0, 0, 0);
                    tracker.registerNewSubscriber(sub);
                }

                sub.setLastUpdated(new Date());
                sub.calculateThreatLevel();
                sub.generateHTMLString();
                tracker.save(sub);
            }


            /*
             * Phone Home - update the players, etc
             *
             * This is for legacy systems
             */
            case "PH" -> {
                String name = stringTokenizer.nextToken();
                tracker.addToLog("PH% from " + name);
                String numPlayers = stringTokenizer.nextToken();
                String numGames = stringTokenizer.nextToken();
                String completedGames = stringTokenizer.nextToken();

                HPGSubscriber sub = tracker.getSubscriber(name);

                boolean isNew = false;

                if (sub == null) {
                    sub = new HPGSubscriber();
                    sub.setTracker(tracker);
                    isNew = true;
                }

                if (isNew) {
                    sub.setName(name);
                } else {
                    tracker.rename(sub, name);
                }
                sub.setLegacy(true);
                //sub.setCompletedGames(Integer.parseInt(completedGames));

                sub.update(Integer.parseInt(numPlayers),
                      Integer.parseInt(numGames),
                      Integer.parseInt(completedGames));
                if (isNew) {
                    tracker.registerNewSubscriber(sub);
                }

                sub.setLastUpdated(new Date());
                tracker.save(sub);
            }
        }

        // Things have been updated, let's generate some HTML.  I don't see a need to
        // wait on a schedule
        tracker.generateHTML();
    }
}//end ProcessingThread
