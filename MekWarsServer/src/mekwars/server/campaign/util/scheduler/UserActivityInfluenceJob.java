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
 * MekWars - Copyright (C) 2016
 *
 * Original author - Bob Eldred (billypinhead@users.sourceforge.net)
 *
 * This program is free software; you can redistribute it and/or modify it under
 * the terms of the GNU General Public License as published by the Free Software
 * Foundation; either version 2 of the License, or (at your option) any later
 * version.
 *
 * This program is distributed in the hope that it will be useful, but WITHOUT
 * FOR A PARTICULAR PURPOSE. See the GNU General Public License for more
 * details.
 */

package mekwars.server.campaign.util.scheduler;

import static org.quartz.JobBuilder.newJob;
import static org.quartz.SimpleScheduleBuilder.simpleSchedule;
import static org.quartz.TriggerBuilder.newTrigger;

import megamek.logging.MMLogger;
import mekwars.server.campaign.CampaignMain;
import org.quartz.Job;
import org.quartz.JobDataMap;
import org.quartz.JobDetail;
import org.quartz.JobExecutionContext;
import org.quartz.JobExecutionException;
import org.quartz.Trigger;
import org.quartz.TriggerKey;

/**
 * A class to handle distribution of Influence due to player activity
 *
 * @author Spork
 * @version 2016.10.10
 */
public class UserActivityInfluenceJob implements Job, MWRepeatingJob, JobIdentifiableByUser {
    private static final MMLogger LOGGER = MMLogger.create(UserActivityInfluenceJob.class);

    // parameter names specific to this job
    public static final String PLAYER_NAME = "player name";
    public static final String FACTION_NAME = "faction name";
    public static final String ARMY_WEIGHT = "army weight";

    public UserActivityInfluenceJob() {}

    /**
     * A method to build the Influence Job and get it into the scheduler.  Called when the user issues an Activate
     * command
     *
     * @param userName          - the name of the user going active
     * @param weightedArmyValue the value of the player's armies
     * @param factionName       the faction the player fights for
     */
    public static void submit(String userName, Double weightedArmyValue, String factionName) {
        int frequency = CampaignMain.campaignMain.getIntegerConfig("Scheduler_PlayerActivity_flu");

        submit(userName, weightedArmyValue, factionName, frequency);
    }

    /**
     * A method to build the Influence Job with a specified interval
     *
     * @param userName          - the name of the user going active
     * @param weightedArmyValue the value of the player's armies
     * @param factionName       the faction the player fights for
     * @param frequency         how often (in seconds) the player is granted flu
     */
    public static void submit(String userName, Double weightedArmyValue, String factionName, int frequency) {
        JobDetail job = newJob(mekwars.server.campaign.util.scheduler.UserActivityInfluenceJob.class)
                              .withIdentity(userName + "_flu", "ActivityGroup")
                              .build();

        Trigger trigger = newTrigger()
                                .withIdentity(userName + "_fluTrigger", "ActivityGroup")
                                .startAt(new java.util.Date(java.util.Calendar.getInstance().getTimeInMillis() +
                                                                  frequency * 1000L))
                                .withSchedule(simpleSchedule()
                                                    .withIntervalInSeconds(frequency)
                                                    .repeatForever())
                                .build();

        // pass initialization parameters into the job
        job.getJobDataMap().put(UserActivityComponentsJob.ARMY_WEIGHT, Double.toString(weightedArmyValue));
        job.getJobDataMap().put(UserActivityComponentsJob.FACTION_NAME, factionName);
        job.getJobDataMap().put(UserActivityComponentsJob.PLAYER_NAME, userName);

        // Bug: jobs not getting removed after games - check if there is one hanging out
        stop(userName);

        MWScheduler.getInstance().scheduleJob(job, trigger);
    }

    /**
     * A method to stop execution of this job and remove it from the scheduler.  Called when the player deactivates.
     *
     * @param userName
     */
    public static void stop(String userName) {
        TriggerKey key = new TriggerKey(userName + "_fluTrigger", "ActivityGroup");
        MWScheduler.getInstance().unscheduleJob(key);
    }

    /**
     * This method is called every X seconds, where X is defined by the server config variable
     * "Scheduler_PlayerActivity_flu."
     *
     * @param context data provided by the Quartz Scheduler
     */
    @Override
    public void execute(JobExecutionContext context)
          throws JobExecutionException {

        JobDataMap data = context.getJobDetail().getJobDataMap();
        String playerName = data.getString(PLAYER_NAME);
        //String factionName = data.getString(FACTION_NAME);
        //Double armyWeight = data.getDoubleFromString(ARMY_WEIGHT);

        mekwars.server.campaign.SPlayer p = CampaignMain.campaignMain.getPlayer(playerName);
        if (p == null) {
            LOGGER.error("Null player " + playerName + " in UserActivityInfluenceJob.");
            mekwars.server.campaign.util.scheduler.UserActivityInfluenceJob.stop(playerName);
            return;
        }
        if (userGetsInfluence(p)) {
            int flu = calculateInfluence(p);
            p.addInfluence(flu);
            String fluMessage = getInfluenceMessage(p, flu);
            CampaignMain.campaignMain.toUser(fluMessage, playerName);
        }
    }

    /**
     * A method to determine if the player qualifies for influence distribution.
     *
     * @param p - the player
     *
     * @return true if the player qualifies, false if not
     */
    private boolean userGetsInfluence(mekwars.server.campaign.SPlayer p) {
        // cant get any inf beyond ceiling, so no reason to do the math
        int fluCeiling = Integer.parseInt(p.getMyHouse().getConfig("InfluenceCeiling"));
        int influence = p.getInfluence();
        if (influence >= fluCeiling) {
            return false;
        }

        // mercs who are active but w/o contract get no flu
        if (p.getHouseFightingFor().isMercHouse()) {
            return false;
        }

        boolean activeLongEnough = (System.currentTimeMillis() - p.getActiveSince()) >
                                         Integer.parseInt(p.getMyHouse().getConfig("InfluenceTimeMin"));
        if (!activeLongEnough) {
            return false;
        }

        if (p.getDutyStatus() != mekwars.server.campaign.SPlayer.STATUS_ACTIVE) {
            return false;
        }

        if (p.getWeightedArmyNumber() <= 0) {
            return false;
        }

        if (p.getDutyStatus() != mekwars.server.campaign.SPlayer.STATUS_ACTIVE) {
            return false;
        }

        return true;
    }

    /**
     * A method to calculate how much influence the player will receive, based on the army weight, and the settings of
     * the server
     *
     * @param p - the player
     *
     * @return How much influence the player receives.
     */
    private int calculateInfluence(mekwars.server.campaign.SPlayer p) {
        double weightedNumArmies = p.getWeightedArmyNumber();
        double totalInfluenceGrant = 0;
        double baseFlu = Double.parseDouble(p.getMyHouse().getConfig("BaseInfluence"));
        totalInfluenceGrant = (baseFlu * weightedNumArmies);
        int influence = p.getInfluence();
        int fluCeiling = Integer.parseInt(p.getMyHouse().getConfig("InfluenceCeiling"));

        /*
         * Reduce flu gain for folks who have a lot of flu already.  80% yield
         * above half max, 60% above 3/4 max
         */
        if ((influence > (fluCeiling * .5)) && (influence < (fluCeiling * .75))) {
            totalInfluenceGrant = totalInfluenceGrant * .80;
        } else if (influence >= fluCeiling * .75) {
            totalInfluenceGrant = totalInfluenceGrant * .60;
        }

        int intFluToAdd = (int) totalInfluenceGrant;
        int newFlu = influence + intFluToAdd;
        if (newFlu > fluCeiling) {
            intFluToAdd -= (newFlu - fluCeiling);
        }
        return intFluToAdd;
    }

    /**
     * Builds a string with the message the player will receive when he gets his flu.
     *
     * @param p   - the player
     * @param flu - how much influence
     *
     * @return the message
     */
    private String getInfluenceMessage(mekwars.server.campaign.SPlayer p, int flu) {
        String fileName = "";
        mekwars.server.campaign.SHouse faction = p.getHouseFightingFor();

        if (faction == null) {
            fileName = "./data/influencemessages/CommonInfluenceMessages.txt";
        } else {
            fileName = "./data/influencemessages/" + faction.getHouseFluFile() + "InfluenceMessages.txt";
        }

        java.io.File messageFile = new java.io.File(fileName);
        if (!messageFile.exists()) {
            fileName = "./data/influencemessages/CommonInfluenceMessages.txt";
            messageFile = new java.io.File(fileName);
            if (!messageFile.exists()) {
                LOGGER.error("A problem occured with your CommonInfluenceMessages File!");
                return "";
            }
        }

        java.util.Random rand = new java.util.Random();
        String fluMessage = "";
        java.io.FileInputStream fis = null;
        java.io.BufferedReader dis = null;
        try {
            fis = new java.io.FileInputStream(messageFile);
            dis = new java.io.BufferedReader(new java.io.InputStreamReader(fis));

            LOGGER.debug("getting random flu message");
            int messages = Integer.parseInt(dis.readLine());
            int messageLine = rand.nextInt(messages);
            while (dis.ready()) {
                fluMessage = dis.readLine();
                if (messageLine <= 0) {
                    break;
                }
                messageLine--;
            }

            dis.close();
            fis.close();
        } catch (NumberFormatException e) {
            LOGGER.error(e, "");
        } catch (java.io.FileNotFoundException e) {
            LOGGER.error(e, "");
        } catch (java.io.IOException e) {
            LOGGER.error(e, "");
        } finally {
            if (dis != null) {
                try {
                    dis.close();
                } catch (java.io.IOException e) {
                    LOGGER.error(e, "");
                }
            }
            if (fis != null) {
                try {
                    fis.close();
                } catch (java.io.IOException e) {
                    LOGGER.error(e, "");
                }
            }
        }

        java.util.Vector<mekwars.server.campaign.SUnit> units = p.getUnits();
        int unitId = rand.nextInt(units.size());// random
        mekwars.server.campaign.SUnit unitForMessages = units.elementAt(unitId);
        String fluMessageWithPilotName = fluMessage.replaceAll("PILOT", unitForMessages.getPilot().getName());
        String fluMessageWithModelName = fluMessageWithPilotName.replaceAll("UNIT", unitForMessages.getModelName());
        String fluMessageWithPlayerName = fluMessageWithModelName.replaceAll("PLAYER", p.getName());

        fluMessageWithPlayerName += " (" +
                                          CampaignMain.campaignMain.moneyOrFluMessage(false, false, flu, true) +
                                          ")";
        return fluMessageWithPlayerName;
    }


    /**
     * A method to reschedule the job given a JobExecutionContext and a flexible time constraint
     *
     * @param frequency the number of intervals at which the job will fire
     * @param interval  how long (second, hour, day, etc) each interval is
     * @param context   the JobExecutionContext containins the information required by the job
     */
    @Override
    public void reschedule(int frequency, int interval, JobExecutionContext context) {
        if (interval == ScheduleHandler.INTERVAL_SECONDS) {
            rescheduleByContext(frequency, context);
        }
    }

    /**
     * A method to reschedule the job given a JobExecutionContext
     *
     * @param seconds the frequency of the job
     * @param context the JobExecutionContext containins the information required by the job
     */
    @Override
    public void rescheduleByContext(int seconds, JobExecutionContext context) {
        JobDataMap data = context.getJobDetail().getJobDataMap();
        String playerName = data.getString(PLAYER_NAME);
        String factionName = data.getString(FACTION_NAME);
        Double armyWeight = data.getDoubleFromString(ARMY_WEIGHT);

        mekwars.server.campaign.util.scheduler.UserActivityInfluenceJob.stop(playerName);
        mekwars.server.campaign.util.scheduler.UserActivityInfluenceJob.submit(playerName,
              armyWeight,
              factionName,
              seconds);
    }

    /**
     * A method to get the TriggerKey identifying the influence job for a particular user
     *
     * @param userName the name of the user we're searching for
     *
     * @return TriggerKey
     */
    @Override
    public TriggerKey getKey(String userName) {
        return new TriggerKey(userName + "_fluTrigger", "ActivityGroup");
    }

    /**
     * A method to reschedule a particular user's influence job at a given frequency This is called if the admin changes
     * the influence frequency, so users are not forced inactive.
     *
     * @param frequency the new frequency in seconds
     * @param userName  the name of the user to change the job for
     */
    @Override
    public void rescheduleJob(int frequency, String userName) {
        TriggerKey key = getKey(userName);
        Trigger trigger = newTrigger()
                                .withIdentity(userName + "_fluTrigger", "ActivityGroup")
                                .startAt(new java.util.Date(java.util.Calendar.getInstance().getTimeInMillis() +
                                                                  frequency * 1000L))
                                .withSchedule(simpleSchedule()
                                                    .withIntervalInSeconds(frequency)
                                                    .repeatForever())
                                .build();
        MWScheduler.getInstance().rescheduleJob(key, trigger);
    }
}
