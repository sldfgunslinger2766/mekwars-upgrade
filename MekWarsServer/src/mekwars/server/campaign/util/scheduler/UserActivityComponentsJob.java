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

import mekwars.common.campaign.operations.Operation;
import mekwars.server.campaign.CampaignMain;
import org.quartz.Job;
import org.quartz.JobDataMap;
import org.quartz.JobDetail;
import org.quartz.JobExecutionContext;
import org.quartz.JobExecutionException;
import org.quartz.Trigger;
import org.quartz.TriggerKey;


/**
 * A class to handle generation of Components due to player activity
 *
 * @author Spork
 * @version 2016.10.06
 */
public class UserActivityComponentsJob implements Job, MWRepeatingJob, JobIdentifiableByUser {

    // parameter names specific to this job
    public static final String PLAYER_NAME = "player name";
    public static final String FACTION_NAME = "faction name";
    public static final String ARMY_WEIGHT = "army weight";

    public UserActivityComponentsJob() {}

    /**
     * A method to build the Components Job and get it into the scheduler.  Called when the user issues an Activate
     * command
     *
     * @param userName          - the name of the user going active
     * @param weightedArmyValue the value of the player's armies
     * @param factionName       the faction the player fights for
     */
    public static void submit(String userName, Double weightedArmyValue, String factionName) {
        int frequency = CampaignMain.campaignMain.getIntegerConfig("Scheduler_PlayerActivity_comps");
        submit(userName, weightedArmyValue, factionName, frequency);
    }

    /**
     * A method to build the Components Job with a specified interval
     *
     * @param userName          - the name of the user going active
     * @param weightedArmyValue the value of the player's armies
     * @param factionName       the faction the player fights for
     * @param frequency         how often (in seconds) a player counts for production
     */
    public static void submit(String userName, Double weightedArmyValue, String factionName, int frequency) {
        JobDetail job = newJob(mekwars.server.campaign.util.scheduler.UserActivityComponentsJob.class)
                              .withIdentity(userName + "_comps", "ActivityGroup")
                              .build();

        Trigger trigger = newTrigger()
                                .withIdentity(userName + "_compsTrigger", "ActivityGroup")
                                .startAt(new java.util.Date(java.util.Calendar.getInstance().getTimeInMillis() +
                                                                  frequency * 1000L))
                                .withSchedule(simpleSchedule()
                                                    .withIntervalInSeconds(frequency)
                                                    .repeatForever())
                                .build();

        // pass initialization parameters into the job
        job.getJobDataMap()
              .put(mekwars.server.campaign.util.scheduler.UserActivityComponentsJob.ARMY_WEIGHT,
                    Double.toString(weightedArmyValue));
        job.getJobDataMap()
              .put(mekwars.server.campaign.util.scheduler.UserActivityComponentsJob.FACTION_NAME, factionName);
        job.getJobDataMap().put(mekwars.server.campaign.util.scheduler.UserActivityComponentsJob.PLAYER_NAME, userName);

        // Bug: jobs not being stopped after games - check if there is one hanging out
        stop(userName);

        MWScheduler.getInstance().scheduleJob(job, trigger);
    }

    /**
     * A method to stop execution of this job and remove it from the scheduler.  Called when the player deactivates.
     *
     * @param userName
     */
    public static void stop(String userName) {
        TriggerKey key = new TriggerKey(userName + "_compsTrigger", "ActivityGroup");
        MWScheduler.getInstance().unscheduleJob(key);
    }

    /**
     * This method is called every X seconds, where X is defined by the server config variable
     * "Scheduler_PlayerActivity_comps."
     *
     * @param context data provided by the Quartz Scheduler
     */
    @Override
    public void execute(JobExecutionContext context)
          throws JobExecutionException {

        // Grab and print passed parameters
        JobDataMap data = context.getJobDetail().getJobDataMap();
        String playerName = data.getString(PLAYER_NAME);
        //String factionName = data.getString(FACTION_NAME);
        //Double armyWeight = data.getDoubleFromString(ARMY_WEIGHT);

        mekwars.server.campaign.SPlayer p = CampaignMain.campaignMain.getPlayer(playerName);
        mekwars.server.campaign.SHouse house = p.getMyHouse();

        if (playerCountsForProduction(p)) {
            Double value = howMuch(p);
            java.text.DecimalFormat myFormatter = new java.text.DecimalFormat("###.##");
            String output = myFormatter.format(value);
            String toShow = "AM:You counted towards production (" + output + " points worth)";
            CampaignMain.campaignMain.toUser(toShow + ".", p.getName(), true);
            house.addActivityPP(value);
        }

    }

    /**
     * A method to determine if the player counts for generating components, based on server settings.
     *
     * @param p - the player
     *
     * @return true if the player qualifies, false if not
     */
    private boolean playerCountsForProduction(mekwars.server.campaign.SPlayer p) {
        if (p.getWeightedArmyNumber() <= 0) {
            return false;
        }

        if (System.currentTimeMillis() <
                  p.getActiveSince() + Long.parseLong(p.getMyHouse().getConfig("InfluenceTimeMin"))) {
            return false;
        }

        if ((p.getDutyStatus() != mekwars.server.campaign.SPlayer.STATUS_ACTIVE)
                  && (p.getDutyStatus() != mekwars.server.campaign.SPlayer.STATUS_FIGHTING)) {
            return false;
        }

        return true;
    }

    /**
     * A method to determine how much a player is worth
     *
     * @param p the Player
     *
     * @return how much he is worth in Component Generation
     */
    private double howMuch(mekwars.server.campaign.SPlayer p) {
        if (p.getDutyStatus() == mekwars.server.campaign.SPlayer.STATUS_ACTIVE) {
            return p.getWeightedArmyNumber();
        }

        if (p.getDutyStatus() == mekwars.server.campaign.SPlayer.STATUS_FIGHTING) {
            mekwars.server.campaign.operations.ShortOperation so = CampaignMain.campaignMain.getOpsManager()
                                                                 .getShortOpForPlayer(p);
            if (so == null) {
                return 0.0;
            }

            Operation o = CampaignMain.campaignMain.getOpsManager().getOperation(so.getName());
            double value = o.getDoubleValue("CountGameForProduction");
            if (value < 0) {
                value = 0.0;
            }
            return value;
        }
        return 0.0;
    }

    /**
     * A method to reschedule the job given a JobExecutionContext and a flexible time constraint
     *
     * @param frequency the number of intervals at which the job will fire
     * @param interval  how long (second, hour, day, etc) each interval is
     * @param context   the JobExecutionContext containins the information required by the job
     */
    @Override
    public void reschedule(int frequency, int interval,
          JobExecutionContext context) {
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


        mekwars.server.campaign.util.scheduler.UserActivityComponentsJob.stop(playerName);
        mekwars.server.campaign.util.scheduler.UserActivityComponentsJob.submit(playerName,
              armyWeight,
              factionName,
              seconds);

    }

    /**
     * A method to reschedule a player's component job at a given frequency This is called when the admin changes the
     * frequency of the jobs, so the users do not have to be deactivated.
     *
     * @param frequency how often (in seconds) the player will count for production
     * @param userName  the user we are rescheduling
     */
    @Override
    public void rescheduleJob(int frequency, String userName) {
        TriggerKey key = getKey(userName);
        Trigger trigger = newTrigger()
                                .withIdentity(userName + "_compsTrigger", "ActivityGroup")
                                .startAt(new java.util.Date(java.util.Calendar.getInstance().getTimeInMillis() +
                                                                  frequency * 1000L))
                                .withSchedule(simpleSchedule()
                                                    .withIntervalInSeconds(frequency)
                                                    .repeatForever())
                                .build();
        MWScheduler.getInstance().rescheduleJob(key, trigger);
    }

    /**
     * A method to find the TriggerKey identifying the components job for a particular player
     *
     * @param userName the player we're searching for
     *
     * @return the TriggerKey identifying the player's components job
     */
    @Override
    public TriggerKey getKey(String userName) {
        return new TriggerKey(userName + "_compsTrigger", "ActivityGroup");
    }

}
