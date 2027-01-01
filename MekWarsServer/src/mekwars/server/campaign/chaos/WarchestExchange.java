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

package mekwars.server.campaign.chaos;

import java.text.MessageFormat;
import java.time.YearMonth;
import java.util.List;
import java.util.ResourceBundle;

import megamek.common.SimpleTechLevel;
import megamek.common.units.Entity;
import mekwars.common.campaign.WarchestInfo;
import mekwars.common.chaos.ChaosRules;
import mekwars.common.chaos.WarchestConversion;
import mekwars.common.chaos.WarchestRules;
import mekwars.server.campaign.CampaignMain;
import mekwars.server.campaign.SPlayer;
import mekwars.server.campaign.SUnit;
import mekwars.server.campaign.months.CampaignMonths;

/**
 * Exchanges the warchest points (WP) of players for support points (SP) and back, by the rules of the Chaos Campaign.
 * <p>
 * The rate is the number of formations times the modifier for technology. The number is that of the first exchange. Buying
 * WP back costs the highest rate that the player ever had, so that nobody gains points by changing their units. The
 * operator can also choose a fixed rate for the Clans and one for all others.
 */
public final class WarchestExchange {
    private static final ResourceBundle MESSAGES =
          ResourceBundle.getBundle("mekwars.server.campaign.chaos.WarchestExchange");

    private WarchestExchange() {}

    private static ChaosRules getRules() {
        return new ChaosRules(CampaignMain.campaignMain::getConfig);
    }

    /** @return {@code true} if the players of this campaign have WP */
    public static boolean isEnabled() {
        return getRules().getParts().usesWarchestPoints();
    }

    /**
     * Gives the month for which the limit counts. Without campaign months it is that of the calendar, because otherwise
     * players could exchange all their WP at once, or only once in the whole campaign.
     */
    private static String getPeriod(SPlayer player) {
        return CampaignMonths.isEnabled() ? ("m" + player.getPlayerMonth().getNumber()) : YearMonth.now().toString();
    }

    /** @return the number of formations of the player, or 0 if they have no units */
    private static int getForceSize(SPlayer player, WarchestRules rules) {
        int fixedSize = player.getPoints().getForceSize();
        if (fixedSize > 0) {
            return fixedSize;
        }
        int units = player.getUnits().size();
        return (units == 0) ? 0 : WarchestConversion.getForceSize(units, rules.unitsPerFormation());
    }

    private static int getTechnology(SPlayer player, WarchestRules rules) {
        List<Entity> entities = player.getUnits().stream()
                                      .map(SUnit::getEntity)
                                      .filter(entity -> (entity != null) && !entity.isConventionalInfantry())
                                      .toList();
        int clanUnits = (int) entities.stream().filter(Entity::isClan).count();
        int advancedUnits = (int) entities.stream()
                                        .filter(entity -> !entity.isClan())
                                        .filter(entity -> entity.getStaticTechLevel() != SimpleTechLevel.INTRO)
                                        .count();
        return rules.getTechnologyModifier(
              WarchestConversion.getTechnologyShare(entities.size(), advancedUnits, clanUnits));
    }

    /**
     * Describes the WP of a player and what an exchange would give now.
     *
     * @param player the player
     *
     * @return the values for the client
     */
    public static WarchestInfo describe(SPlayer player) {
        if (!isEnabled()) {
            return WarchestInfo.NONE;
        }
        WarchestRules rules = getRules().getWarchestRules();
        int left = Math.max(0, rules.warchestPointsPerMonth() - player.getPoints().getExchanged(getPeriod(player)));
        return new WarchestInfo(player.getWarchestPoints(), getRate(player, rules, 0),
              rules.allowsSupportToWarchest() ? getReturnRate(player, rules) : 0, left);
    }

    /** @return the SP for 100 WP, or 0 if the player has no units and the rate depends on them */
    private static int getRate(SPlayer player, WarchestRules rules, int leastTechnology) {
        int fixedRate = getFixedRate(player, rules);
        return (fixedRate > 0) ? (fixedRate * 100) :
                     (getForceSize(player, rules) * Math.max(leastTechnology, getTechnology(player, rules)));
    }

    private static int getReturnRate(SPlayer player, WarchestRules rules) {
        return getRate(player, rules, player.getPoints().getBestTechnology());
    }

    private static int getFixedRate(SPlayer player, WarchestRules rules) {
        return rules.getFixedRate(player.getMyHouse().isClan());
    }

    /**
     * Turns the SP that a player has left at a battle back into WP, rounded down, if the operator has chosen that SP only
     * last from one battle to the next.
     *
     * @param player a player of the battle
     */
    public static void expireSupportPoints(SPlayer player) {
        if (!isEnabled()) {
            return;
        }
        WarchestRules rules = getRules().getWarchestRules();
        int supportPoints = player.getSupportPoints();
        if (!rules.doSupportPointsExpire() || (supportPoints <= 0)) {
            return;
        }
        int rate = getReturnRate(player, rules);
        int warchestPoints = (rate > 0) ? new WarchestConversion(1, rate).toWarchestPoints(supportPoints) : 0;
        player.addSupportPoints(-supportPoints);
        player.addWarchestPoints(warchestPoints);
        tell(player, "expired", supportPoints, warchestPoints);
    }

    /**
     * Sends the WP to the client of a player, for the display there, if the campaign uses them.
     *
     * @param player the player
     */
    public static void send(SPlayer player) {
        if (isEnabled()) {
            CampaignMain.campaignMain.toUser("PL|SWP|" + describe(player).toText(), player.getName(), false);
        }
    }

    /**
     * Exchanges points of a player, or tells them why not.
     *
     * @param player        the player
     * @param isToSupport   {@code true} to give WP for SP, {@code false} to buy WP back
     * @param points        the number of WP
     * @param supportPoints the SP that the player expects to get or pay. The exchange is refused if it is another number now,
     *                      for example because the player has bought units in the meantime
     */
    public static void exchange(SPlayer player, boolean isToSupport, int points, int supportPoints) {
        if (!isEnabled()) {
            tell(player, "notUsed");
            return;
        }
        WarchestInfo info = describe(player);
        String refusal = findRefusal(player, info, isToSupport, points);
        int price = (refusal != null) ? 0 : (isToSupport ? info.toSupportPoints(points) : info.getReturnPrice(points));
        if ((refusal == null) && (price != supportPoints)) {
            refusal = "changed";
        }
        if (refusal != null) {
            tell(player, refusal, info.left(), price);
            send(player);
            return;
        }

        WarchestRules rules = getRules().getWarchestRules();
        boolean isFixed = getFixedRate(player, rules) > 0;
        player.getPoints().noteExchange(isFixed ? 0 : getForceSize(player, rules),
              isFixed ? 0 : getTechnology(player, rules), getPeriod(player), isToSupport ? points : 0);
        player.addWarchestPoints(isToSupport ? -points : points);
        player.addSupportPoints(isToSupport ? price : -price);
        tell(player, isToSupport ? "toSupport" : "toWarchest", points, price);
    }

    /** @return the key of the reason, or {@code null} if the exchange is possible */
    private static String findRefusal(SPlayer player, WarchestInfo info, boolean isToSupport, int points) {
        if (points < 1) {
            return "noPoints";
        }
        if (info.ratePercent() == 0) {
            return "noUnits";
        }
        if (!isToSupport) {
            if (info.returnRatePercent() == 0) {
                return "noReturn";
            }
            return (points > info.getMostToWarchest(player.getSupportPoints())) ? "tooFewSupportPoints" : null;
        }
        if (points > info.warchestPoints()) {
            return "tooFewWarchestPoints";
        }
        if (points > info.left()) {
            return "limit";
        }
        return (info.toSupportPoints(points) == 0) ? "tooSmall" : null;
    }

    private static void tell(SPlayer player, String key, Object... arguments) {
        CampaignMain.campaignMain.toUser("AM:" + MessageFormat.format(MESSAGES.getString(key), arguments),
              player.getName(), true);
    }
}
