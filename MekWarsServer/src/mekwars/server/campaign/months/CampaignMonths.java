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

package mekwars.server.campaign.months;

import java.text.MessageFormat;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.ResourceBundle;
import java.util.Set;

import jakarta.annotation.Nullable;
import mekwars.common.chaos.ChaosValue;
import mekwars.common.chaos.RepairTime;
import mekwars.common.chaos.RepairTimeSetting;
import mekwars.server.campaign.CampaignMain;
import mekwars.server.campaign.RepairShop;
import mekwars.server.campaign.SPlayer;
import mekwars.server.campaign.bot.BotPlayers;
import mekwars.server.campaign.chaos.StartForce;
import mekwars.server.campaign.chaos.BattlePoints;
import mekwars.server.campaign.chaos.PilotTraining;
import mekwars.server.campaign.chaos.WarchestExchange;

/**
 * The rules of campaign months: when a player may fight, and when they may repair, buy and train. Without the setting
 * {@code UseCampaignMonths} everything is always possible, as if this class did not exist.
 *
 * @see PlayerMonth
 */
public final class CampaignMonths {
    private static final ResourceBundle MESSAGES = ResourceBundle.getBundle("mekwars.server.campaign.months.messages");
    /** The commands with which a player gets into a battle. */
    static final Set<String> BATTLE_COMMANDS = Set.of("ACCEPTATTACKFROMRESERVE", "ACTIVATE", "ATTACK",
          "ATTACKFROMRESERVE", "DEFEND", "JOINATTACK");

    private static final int DEFAULT_BATTLES = 1;

    private static final int DIE_SIDES = 6;

    /**
     * How much time there is for repairs after a battle. It is the same for both sides.
     *
     * @param dice the sum of 2D6, or 0 if nobody rolled because the operator does not want it
     * @param time the time for repairs
     */
    public record RepairTimeRoll(int dice, RepairTime time) {}

    private CampaignMonths() {}

    /**
     * Rolls the time for repairs after a battle. Call this once for a battle and give the result to
     * {@link #endBattle(SPlayer, boolean, RepairTimeRoll)} for each player.
     *
     * @return the result; without the setting {@code RepairTimeRoll}, months or a Repair Shop always the standard time
     */
    public static RepairTimeRoll rollRepairTime() {
        CampaignMain campaign = CampaignMain.campaignMain;
        boolean isRolling = isEnabled()
                                  && campaign.isUsingRepairShop()
                                  && Boolean.parseBoolean(RepairTimeSetting.ROLL.read(campaign::getConfig));
        if (!isRolling) {
            return new RepairTimeRoll(0, RepairTime.STANDARD);
        }
        int dice = campaign.getRandomNumber(DIE_SIDES) + campaign.getRandomNumber(DIE_SIDES) + 2;
        return new RepairTimeRoll(dice, RepairTime.find(dice, campaign::getConfig));
    }

    /**
     * @param player a player
     *
     * @return the time for repairs if the player is between two battles of the same month, otherwise {@code null}
     */
    @Nullable
    public static RepairTime getPauseRepairTime(SPlayer player) {
        PlayerMonth month = isEnabled() ? player.getPlayerMonth() : null;
        return ((month != null) && month.isPause()) ? month.getRepairTime() : null;
    }

    /** What players can do in a pause depends on the kind of repairs and on the time for them. */
    private static String getPauseServices(PlayerMonth month) {
        boolean hasShop = CampaignMain.campaignMain.isUsingRepairShop();
        return getText(hasShop ? ("pauseServices." + month.getRepairTime()) : "pauseServices");
    }

    /**
     * @return {@code true} if the operator has turned on campaign months
     */
    public static boolean isEnabled() {
        return CampaignMain.campaignMain.getBooleanConfig("UseCampaignMonths");
    }

    /**
     * @return how many battles a player can fight in a month before the downtime. With 0 nobody can fight
     */
    static int getBattlesPerMonth() {
        String battles = CampaignMain.campaignMain.getConfig("BattlesPerMonth");
        return ChaosValue.BATTLES_PER_MONTH.isValid(battles) ? Integer.parseInt(battles) : DEFAULT_BATTLES;
    }

    /**
     * Checks a command before it is carried out.
     *
     * @param command   the name of the command
     * @param arguments what follows the name
     * @param userName  who sent it, not always a player
     *
     * @return the reason for the player if the command is not possible in their month, otherwise nothing
     */
    public static Optional<String> getRefusal(String command, List<String> arguments, String userName) {
        SPlayer player = isEnabled() ? CampaignMain.campaignMain.getPlayer(userName) : null;
        if (player == null) {
            return Optional.empty();
        }

        if (command.equalsIgnoreCase("SOLCREATEUNIT") && StartForce.isOpen(player)) {
            // the months of this player begin with the finished force
            return Optional.empty();
        }
        PlayerMonth month = player.getPlayerMonth();
        if (month.isDowntime()) {
            boolean isBattle = BATTLE_COMMANDS.contains(command.toUpperCase(Locale.ROOT));
            return isBattle ? Optional.of(getText("noBattle", next(month))) : Optional.empty();
        }
        if (DowntimeActivity.ofCommand(command).isEmpty()) {
            return Optional.empty();
        }
        if (!month.isPause()) {
            return Optional.of(getText(canSitOut(player) ? "noServiceSitOut" : "noService"));
        }
        if (player.getDutyStatus() != SPlayer.STATUS_RESERVE) {
            return Optional.of(getText("noServiceOnDuty"));
        }
        boolean isPossible = DowntimeActivity.isPossibleInPause(command, arguments, player);
        return isPossible ? Optional.empty() : Optional.of(getText("noServicePause", getPauseServices(month)));
    }

    /**
     * @param command the name of a command
     *
     * @return {@code true} if players go into a battle with it
     */
    public static boolean isBattleCommand(String command) {
        return BATTLE_COMMANDS.contains(command.toUpperCase(Locale.ROOT));
    }

    /**
     * @param player a player
     *
     * @return {@code true} if the player may take part in a battle now
     */
    public static boolean isReadyForBattle(SPlayer player) {
        return !isEnabled() || !player.getPlayerMonth().isDowntime();
    }

    /**
     * Begins the downtime of a player whose battle has a result, or a pause if the month has more battles.
     *
     * @param player           a player of the battle
     * @param isWithoutEffects {@code true} if the battle was only for training, which takes no time
     * @param roll             the time for repairs after this battle
     *
     * @return {@code true} if the downtime or a pause has begun, so that the player must leave the front lines
     */
    public static boolean endBattle(SPlayer player, boolean isWithoutEffects, RepairTimeRoll roll) {
        if (isWithoutEffects || BotPlayers.isBot(player.getName())) {
            return false;
        }
        RepairShop.endWaits(player);
        if (!isEnabled()) {
            return false;
        }
        PlayerMonth month = player.getPlayerMonth();
        boolean isDowntime = month.endBattle(getBattlesPerMonth(), roll.time());
        String number = String.valueOf(month.getNumber());
        String battlesLeft = String.valueOf(month.getBattlesLeft());
        player.setSave();
        if (isDowntime) {
            MonthHistory.add(player.getName(), getText("historyBattle", number));
            tell(player, getText("downtime", number, next(month)));
        } else {
            String dice = (roll.dice() > 0) ? getText("repairTimeRoll", String.valueOf(roll.dice()),
                  getText("repairTime." + roll.time())) : "";
            MonthHistory.add(player.getName(), getText("historyPause", number, battlesLeft, dice));
            tell(player, getText("pause", number, battlesLeft, getPauseServices(month), dice));
        }
        sendMonth(player);
        return true;
    }

    /**
     * Ends the downtime of a player, or tells them why not.
     *
     * @param player the player
     */
    public static void advance(SPlayer player) {
        PlayerMonth month = player.getPlayerMonth();
        if (!isEnabled()) {
            tell(player, getText("disabled"));
        } else if (month.advance(getBattlesPerMonth())) {
            String number = String.valueOf(month.getNumber());
            player.setSave();
            if (month.isDowntime()) {
                PilotTraining.noteIdleMonth(player);
                MonthHistory.add(player.getName(), getText("historyNoBattle", number));
                tell(player, getText("advancedNoBattle", number, next(month)));
            } else {
                MonthHistory.add(player.getName(), getText("historyAdvanced", number));
                tell(player, getText("advanced", number, String.valueOf(month.getBattlesLeft())));
            }
            sendMonth(player);
        } else {
            tell(player, getText(month.isPause() ? "noDowntimePause" : "noDowntime", String.valueOf(month.getNumber())));
        }
    }

    /**
     * Begins the downtime of a player who has fought in this month and does not want the other battles, or tells them why
     * not.
     *
     * @param player the player
     */
    public static void endEarly(SPlayer player) {
        PlayerMonth month = player.getPlayerMonth();
        if (!isEnabled()) {
            tell(player, getText("disabled"));
        } else if (month.isDowntime()) {
            tell(player, getText("alreadyDowntime", next(month)));
        } else if (!month.isPause()) {
            tell(player, getText(canSitOut(player) ? "noBattleYetSitOut" : "noBattleYet"));
        } else if (player.getDutyStatus() != SPlayer.STATUS_RESERVE) {
            tell(player, getText("endEarlyOnDuty"));
        } else if (month.endEarly()) {
            RepairShop.endWaitsOfPause(player);
            player.setSave();
            MonthHistory.add(player.getName(), getText("historyEndedEarly", String.valueOf(month.getNumber())));
            tell(player, getText("downtime", String.valueOf(month.getNumber()), next(month)));
            sendMonth(player);
        }
    }

    /**
     * Gives a player a downtime without a battle, or tells them why not. During a pause this is the same as
     * {@link #endEarly(SPlayer)}, because the player has fought in this month.
     *
     * @param player the player
     */
    public static void sitOut(SPlayer player) {
        PlayerMonth month = player.getPlayerMonth();
        if (!isEnabled()) {
            tell(player, getText("disabled"));
        } else if (month.isPause()) {
            endEarly(player);
        } else if (!CampaignMain.campaignMain.getBooleanConfig("AllowSittingOut")) {
            tell(player, getText("sitOutForbidden"));
        } else if (player.getDutyStatus() != SPlayer.STATUS_RESERVE) {
            tell(player, getText("sitOutOnDuty"));
        } else if (!month.isDowntime() && BattlePoints.getSkipRefusal(player).isPresent()) {
            tell(player, "AM:" + BattlePoints.getSkipRefusal(player).get());
        } else if (month.sitOut()) {
            BattlePoints.noteSkip(player);
            PilotTraining.noteIdleMonth(player);
            RepairShop.endWaits(player);
            player.setSave();
            MonthHistory.add(player.getName(), getText("historySatOut", String.valueOf(month.getNumber())));
            tell(player, getText("satOut", String.valueOf(month.getNumber()), next(month)));
            sendMonth(player);
        } else {
            tell(player, getText(month.isDowntime() ? "alreadyDowntime" : "sitOutTwice", next(month)));
        }
    }

    /**
     * Tells a player their month.
     *
     * @param player the player
     */
    public static void describe(SPlayer player) {
        if (!isEnabled()) {
            tell(player, getText("disabled"));
            return;
        }
        PlayerMonth month = player.getPlayerMonth();
        String number = String.valueOf(month.getNumber());
        if (month.isDowntime()) {
            tell(player, getText("statusDowntime", number, next(month)));
        } else {
            String key = month.isPause() ? "pause" : (canSitOut(player) ? "statusReadySitOut" : "statusReady");
            tell(player, getText(key, number, String.valueOf(month.getBattlesLeft()), getPauseServices(month), ""));
        }
    }

    /**
     * Gives a player the months that the staff has given to everyone or to their faction in the meantime. This is
     * necessary at login, and at logout because the player may have changed the faction.
     *
     * @param player the player
     */
    public static void receiveGroupMonths(SPlayer player) {
        boolean isPause = getPauseRepairTime(player) != null;
        int added = isEnabled() ? MonthGrants.receive(player) : 0;
        if (isPause && (added > 0)) {
            RepairShop.endWaitsOfPause(player);
        }
        if (added > 0) {
            PilotTraining.noteIdleMonth(player);
            tell(player, getText("groupMonths", String.valueOf(added),
                  String.valueOf(player.getPlayerMonth().getNumber())));
        }
    }

    /**
     * Sends the month to the client of a player, for the display there. Without campaign months nothing is sent.
     *
     * @param player the player
     */
    public static void sendMonth(SPlayer player) {
        if (isEnabled()) {
            PlayerMonth month = player.getPlayerMonth();
            CampaignMain.campaignMain.toUser("PL|SCM|" + month.getNumber() + "#" + month.isDowntime() + "#"
                                                   + canSitOut(player) + "#" + month.getBattlesLeft() + "#"
                                                   + month.isPause() + "#" + month.getRepairTime(), player.getName(), false);
            // a new month has a new limit
            WarchestExchange.send(player);
        }
    }

    /**
     * @param key       the key of a text for players
     * @param arguments the values for its placeholders
     *
     * @return the text
     */
    public static String getText(String key, String... arguments) {
        return MessageFormat.format(MESSAGES.getString(key), (Object[]) arguments);
    }

    private static boolean canSitOut(SPlayer player) {
        PlayerMonth month = player.getPlayerMonth();
        return !month.isDowntime()
                     && !month.isPause()
                     && !month.hasSatOut()
                     && CampaignMain.campaignMain.getBooleanConfig("AllowSittingOut")
                     && BattlePoints.getSkipRefusal(player).isEmpty();
    }

    private static String next(PlayerMonth month) {
        return String.valueOf(month.getNumber() + 1);
    }

    private static void tell(SPlayer player, String text) {
        CampaignMain.campaignMain.toUser(text, player.getName(), true);
    }
}
