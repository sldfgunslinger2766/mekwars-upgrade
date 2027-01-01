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
 * Created on 10.01.2004
 *
 */
package mekwars.server.campaign.commands;

import mekwars.common.Unit;
import mekwars.common.util.StringUtils;
import mekwars.common.util.UnitUtils;
import mekwars.server.campaign.CampaignMain;
import mekwars.server.campaign.SHouse;
import mekwars.server.campaign.SPlayer;
import mekwars.server.campaign.SUnit;
import mekwars.server.campaign.chaos.UnitTrade;
import mekwars.server.campaign.pilot.SPilot;

/**
 * @author Helge Richter
 *
 */
public class ScrapCommand implements Command {

    int accessLevel = 0;
    String syntax = "";

    @Override
    public void process(java.util.StringTokenizer command, String Username) {

        if (accessLevel != 0) {
            int userLevel = CampaignMain.campaignMain.getServer().getUserLevel(Username);
            if (userLevel < getExecutionLevel()) {
                CampaignMain.campaignMain.toUser("AM:Insufficient access level for command. Level: " +
                                                       userLevel +
                                                       ". Required: " +
                                                       accessLevel +
                                                       ".", Username, true);
                return;
            }
        }

        mekwars.server.campaign.SPlayer p = CampaignMain.campaignMain.getPlayer(Username);
        mekwars.server.campaign.SHouse house = p.getMyHouse();

        int scrapsAllowed = Integer.parseInt(house.getConfig("ScrapsAllowed"));
        if (scrapsAllowed <= 0) {
            CampaignMain.campaignMain.toUser("AM:Scrapping is not allowed on this server.", Username, true);
            return;
        }

        if (house.isNewbieHouse()) {
            CampaignMain.campaignMain.toUser("AM:SOL players may not Sell, Scrap or Donate their units!",
                  Username,
                  true);
            return;
        }

        if (p.mayAcquireWelfareUnits()) {
            CampaignMain.campaignMain.toUser("AM:You may not scrap any of your units while you are on welfare.",
                  Username,
                  true);
            return;
        }

        int mechid = -1;
        try {
            mechid = Integer.parseInt((String) command.nextElement());
        } catch (Exception e) {
            CampaignMain.campaignMain.toUser("AM:Formatting error. Try: /c scrap#ID Number", Username, true);
            return;
        }

        String strConfirm = "";
        if (command.hasMoreTokens()) {
            strConfirm = command.nextToken();
        }

        mekwars.server.campaign.SUnit m = p.getUnit(mechid);
        if (m == null) {
            CampaignMain.campaignMain.toUser("AM:Could not find a unit with the given ID.", Username, true);
            return;
        }

        if (Answers.refuseMissingFile(m, Username)) {
            return;
        }

        if (UnitUtils.isRepairing(m.getEntity())) {
            CampaignMain.campaignMain.toUser(
                  "AM:This unit is currently being repaired. You cannot scrap it until the repairs are complete!",
                  Username,
                  true);
            return;
        }

        if (m.getStatus() == Unit.STATUS_FOR_SALE) {
            CampaignMain.campaignMain.toUser("AM:Units that are for sale on the Market may not be scrapped.",
                  Username,
                  true);
            return;
        }

        if (m.isChristmasUnit() && !CampaignMain.campaignMain.getBooleanConfig("Christmas_AllowScrap")) {
            CampaignMain.campaignMain.toUser("AM:Scrapping a Christmas gift?  Bad form.", Username);
            return;
        }

        if (p.getAmountOfTimesUnitExistsInArmies(mechid) > 0 &&
                  p.getDutyStatus() == mekwars.server.campaign.SPlayer.STATUS_ACTIVE) {
            CampaignMain.campaignMain.toUser("AM:You may not scrap units which are in active armies.",
                  Username,
                  true);
            return;
        }//end (unit is in armies and player is active)

        if (p.isUnitInLockedArmy(m.getId())) {
            CampaignMain.campaignMain.toUser("AM:You may not scrap units which are in fighting armies.",
                  Username,
                  true);
            return;
        }

        boolean isConfirmed = strConfirm.equals("CONFIRM");
        boolean isSold = UnitTrade.isEnabled() ? UnitTrade.sell(p, m, isConfirmed)
                               : payScrap(p, house, m, scrapsAllowed, isConfirmed, Username);
        if (!isSold) {
            return;
        }

        //notify house and, if needed, send warning to mod channel
        CampaignMain.campaignMain.doSendHouseMail(p.getMyHouse(),
              "NOTE",
              p.getName() + " scrapped " + StringUtils.aOrAn(m.getVerboseModelName(), true) + ".");
        if (p.mayAcquireWelfareUnits()) {
            CampaignMain.campaignMain.doSendModMail("NOTE",
                  Username + " scrapped a unit and sent himself into welfare.");
        }

        //do the actual remove last, so the checkops show under the scrap string
        p.removeUnit(mechid, true);

        //if the player has an ops scrap thread running, try to remove this unit
        mekwars.server.campaign.operations.OpsScrapThread scrapT = CampaignMain.campaignMain.getOpsManager()
                                                                 .getScrapThreads()
                                                                 .get(p.getName().toLowerCase());
        if (scrapT != null) {scrapT.scrapUnit(mechid);}

        //if PPQ's are on the pilot goes to the players barraks - no free getting rid of pilots.
        if (Boolean.parseBoolean(house.getConfig("AllowPersonalPilotQueues"))
                  && !m.hasVacantPilot()
                  && m.isSinglePilotUnit()) {
            SPilot pilot = (SPilot) m.getPilot();
            p.getPersonalPilotQueue().addPilot(m.getPilot(), m.getWeightClass());
            CampaignMain.campaignMain.toUser("PL|AP2PPQ|" +
                                                   m.getType() +
                                                   "|" +
                                                   m.getWeightClass() +
                                                   "|" +
                                                   pilot.toClientText("#"), Username, false);
            CampaignMain.campaignMain.toUser(pilot.getName() + " was moved to your barracks.", Username, true);
            p.getPersonalPilotQueue().checkQueueAndWarn(p.getName(), m.getType(), m.getWeightClass());

        } else {p.getMyHouse().addDispossessedPilot(m, false);}

        CampaignMain.campaignMain.addMechStat(m.getUnitFilename(), m.getWeightClass(), 0, 0, 1);

        //add PP to the faction for the scrapped unit. 1/4th of original components.
        int initialPP = p.getMyHouse().getPPCost(m.getWeightClass(), m.getType());
        p.getMyHouse().addPP(m.getWeightClass(), m.getType(), initialPP / 4, true);
    }//end process()

    /**
     * Takes or gives the CBills and influence for scrapping a unit, or asks the player for a confirmation.
     *
     * @return {@code true} if it is paid, and the unit must be removed
     */
    private static boolean payScrap(SPlayer p, SHouse house, SUnit m, int scrapsAllowed, boolean isConfirmed,
          String Username) {
        //If he has not scrapped this tick and Scrapping is allowed, OR if the entity was salvaged recently
        if (p.getScrapsThisTick() >= scrapsAllowed && m.getScrappableFor() <= 0) {
            CampaignMain.campaignMain.toUser("AM:You may only scrap " + scrapsAllowed + " unit(s) per tick.",
                  Username,
                  true);
            return false;
        }

        //Determine scrap cost multiplier
        float costMulti = 0;
        if (!CampaignMain.campaignMain.isKeepingDamage() || m.getType() != Unit.MEK) {
            costMulti = Float.parseFloat(house.getConfig("ScrapCostMultiplier"));
        } else if (UnitUtils.getNumberOfDamagedEngineCrits(m.getEntity()) >= 3) {
            costMulti = Float.parseFloat(house.getConfig("CostToScrapEngined"));
        } else if (UnitUtils.hasCriticalDamage(m.getEntity())) {
            costMulti = Float.parseFloat(house.getConfig("CostToScrapCriticallyDamaged"));
        } else if (UnitUtils.hasArmorDamage(m.getEntity())) {
            costMulti = Float.parseFloat(house.getConfig("CostToScrapOnlArmorDamage"));
        } else {costMulti = Float.parseFloat(house.getConfig("ScrapCostMultiplier"));}

        //Now that we have the multimpliers, determine how much the scarp costs (or gives)
        int moneyToScrap = Math.round(p.getMyHouse().getPriceForUnit(m.getWeightClass(), m.getType()) * costMulti);
        int infToScrap = (int) (p.getMyHouse().getInfluenceForUnit(m.getWeightClass(), m.getType()) * costMulti);

        //Allow negative monetary costs (give money back), but don't allow scrapping to grant flu.
        if (infToScrap < 0) {infToScrap = 0;}

        //Check to ensure player can afford the scrap. A unit with a scrap value brings money instead.
        boolean isTooExpensive = (p.getMoney() < moneyToScrap) || (p.getInfluence() < infToScrap);
        if (isTooExpensive && (m.getScrappableFor() < 0)) {
            CampaignMain.campaignMain.toUser("AM:You cannot afford to scrap this unit. You need " +
                                                   CampaignMain.campaignMain.moneyOrFluMessage(true,
                                                         true,
                                                         moneyToScrap) +
                                                   " and " +
                                                   CampaignMain.campaignMain.moneyOrFluMessage(false,
                                                         true,
                                                         infToScrap) +
                                                   ".", Username, true);
            return false;
        }

        //Give the player the amount the unit can be scrapped for (post-game), or add/deduct the standard cost
        if (m.getScrappableFor() >= 0) {
            p.addMoney(m.getScrappableFor());
            CampaignMain.campaignMain.toUser("AM:You scrapped the " +
                                                   m.getModelName() +
                                                   " (" +
                                                   CampaignMain.campaignMain.moneyOrFluMessage(true,
                                                         true,
                                                         m.getScrappableFor(),
                                                         true) +
                                                   ").", Username, true);
        } else {
            // it was intentional to allow the post-game scrap to process without a confirm... you don't want the guy getting a message "scrap for +1 cbill" then getting "scrapped for -1800cb" because of the time lag
            if (!isConfirmed) {
                String result = "AM:Quartermaster command will charge you " +
                                      CampaignMain.campaignMain.moneyOrFluMessage(true, false, moneyToScrap) +
                                      " to scrap #" +
                                      m.getId() +
                                      " " +
                                      m.getModelName() +
                                      ".";
                result += "<br><a href=\"MEKWARS/c scrap#" + m.getId() + "#CONFIRM";
                result += "\">Click here to scrap the unit.</a>";
                CampaignMain.campaignMain.toUser(result, Username, true);
                return false;
            } else {
                p.addMoney(-moneyToScrap);
                p.addInfluence(-infToScrap);
                p.addScrapThisTick();
                CampaignMain.campaignMain.toUser("AM:You scrapped the " +
                                                       m.getModelName() +
                                                       " (" +
                                                       CampaignMain.campaignMain.moneyOrFluMessage(true,
                                                             true,
                                                             -moneyToScrap,
                                                             true) +
                                                       ", " +
                                                       CampaignMain.campaignMain.moneyOrFluMessage(false,
                                                             true,
                                                             -infToScrap,
                                                             true) +
                                                       ").", Username, true);
            }
        }
        return true;
    }

    @Override
    public int getExecutionLevel() {return accessLevel;}

    @Override
    public void setExecutionLevel(int i) {accessLevel = i;}

    @Override
    public String getSyntax() {return syntax;}

}//end ScrapCommand
