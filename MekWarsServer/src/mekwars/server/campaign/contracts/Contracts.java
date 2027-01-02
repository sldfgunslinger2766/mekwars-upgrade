/*
 * Copyright (C) 2027 The MegaMek Team. All Rights Reserved.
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

package mekwars.server.campaign.contracts;

import java.text.MessageFormat;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import java.util.OptionalInt;
import java.util.ResourceBundle;
import java.util.Set;

import mekwars.common.House;
import mekwars.common.campaign.PlayerContractInfo;
import mekwars.common.campaign.PlayerContractInfo.State;
import mekwars.common.chaos.ChaosRules;
import mekwars.common.chaos.ContractTerms;
import mekwars.common.chaos.MissionRules;
import mekwars.common.chaos.TrackRules;
import mekwars.server.campaign.CampaignMain;
import mekwars.server.campaign.SPlayer;
import mekwars.server.campaign.SUnit;
import mekwars.server.campaign.bot.BotPlayers;
import mekwars.server.campaign.chaos.StartForce;
import mekwars.server.campaign.months.CampaignMonths;
import mekwars.server.campaign.months.MonthHistory;

/**
 * The contracts of mercenaries: what players can sign, and how a contract goes on with the months of the player. At present
 * there is one offer for everybody, the simple contract of Hot Spots: Draconis Reach, p. 25.
 *
 * <p>Nothing here tells players how many battles later months have: they only learn it when a month begins.</p>
 */
public final class Contracts {
    private static final ResourceBundle MESSAGES =
          ResourceBundle.getBundle("mekwars.server.campaign.contracts.messages");
    /** The contracts between players of earlier versions, which would pay a second time. */
    private static final Set<String> OLD_COMMANDS = Set.of("ACCEPTCONTRACT", "OFFERCONTRACT", "REFUSECONTRACT",
          "TERMINATECONTRACT");
    private static final int DIE_SIDES = 6;

    private Contracts() {}

    private static ChaosRules getRules() {
        return new ChaosRules(CampaignMain.campaignMain::getConfig);
    }

    /** @return {@code true} if players sign contracts; this also needs campaign months */
    public static boolean isEnabled() {
        return CampaignMonths.isEnabled() && getRules().usesContracts();
    }

    /**
     * @param player a player
     *
     * @return {@code true} if the battles of this player depend on a contract. In the training faction, they do not
     */
    public static boolean appliesTo(SPlayer player) {
        return isEnabled() && !BotPlayers.isBot(player.getName()) && !player.getMyHouse().isNewbieHouse();
    }

    /**
     * @param player a player
     *
     * @return the contract, if it still has months or battles
     */
    public static Optional<PlayerContract> getRunning(SPlayer player) {
        return appliesTo(player) ? player.getContract().filter(contract -> !contract.isFulfilled()) : Optional.empty();
    }

    /**
     * Checks a command of a player.
     *
     * @param command  the name of the command
     * @param userName who sent it, not always a player
     *
     * @return the reason for the user if it is not possible because of contracts, otherwise nothing
     */
    public static Optional<String> getRefusal(String command, String userName) {
        String name = command.toUpperCase(Locale.ROOT);
        boolean isOld = OLD_COMMANDS.contains(name);
        if ((!isOld && !name.equals("DEFECT")) || !isEnabled()) {
            return Optional.empty();
        }
        if (isOld) {
            return Optional.of(getText("oldContracts"));
        }
        SPlayer player = CampaignMain.campaignMain.getPlayer(userName);
        boolean isBound = (player != null) && getRunning(player).isPresent();
        return isBound ? Optional.of(getText("noDefection")) : Optional.empty();
    }

    // ---- The months of the player

    /**
     * @param player a player
     *
     * @return how many battles the player can still fight in this month by their contract, or how many a month without one
     *       has; empty if contracts do not matter for this player
     */
    public static OptionalInt getBattles(SPlayer player) {
        if (!appliesTo(player)) {
            return OptionalInt.empty();
        }
        return OptionalInt.of(player.getContract().map(PlayerContract::battlesLeft)
                                    .orElseGet(() -> getRules().getMissions().map(MissionRules::battles).orElse(0)));
    }

    /**
     * Lets the contract go on with the next month of the player. After its last month it ends. Call this only if the
     * player really goes on.
     *
     * @param player the player
     */
    public static void beginMonth(SPlayer player) {
        PlayerContract contract = appliesTo(player) ? player.getContract().orElse(null) : null;
        if (contract == null) {
            return;
        }
        if (contract.month() == contract.length()) {
            player.setContract(null);
        } else {
            player.changeContract(PlayerContract::withNextMonth);
            ContractPay.bookMonth(player);
        }
    }

    /**
     * Counts a battle of the player. A battle beyond those of the contract changes nothing.
     *
     * @param player the player
     */
    public static void countBattle(SPlayer player) {
        if (appliesTo(player)) {
            player.changeContract(contract -> (contract.battlesLeft() > 0) ? contract.withBattle() : contract);
        }
    }

    /**
     * Takes the battles that are left in this month from the contract, because the downtime of the player begins.
     *
     * @param player the player
     */
    public static void giveUpBattles(SPlayer player) {
        if (appliesTo(player)) {
            player.changeContract(PlayerContract::withoutBattlesLeft);
        }
    }

    /**
     * Tells a player about the contract after the start or the end of a month.
     *
     * @param player the player
     */
    public static void report(SPlayer player) {
        PlayerContract contract = appliesTo(player) ? player.getContract().orElse(null) : null;
        if ((contract != null) && contract.isFulfilled()) {
            MonthHistory.add(player.getName(), getText("historyFulfilled"));
            tell(player, "fulfilled", contract.length(), contract.victories(), contract.earned());
        } else if (contract != null) {
            tell(player, "month", contract.month(), contract.length());
        }
    }

    // ---- What players do

    /**
     * Shows the contract of a player, or the offer if there is none.
     *
     * @param player the player
     */
    public static void describe(SPlayer player) {
        PlayerContract contract = player.getContract().orElse(null);
        if (!isPossible(player)) {
            return;
        }
        if (contract == null) {
            offer(player);
        } else {
            tell(player, "status", describe(contract));
        }
    }

    /**
     * Shows a player what they can sign.
     *
     * @param player the player
     */
    public static void offer(SPlayer player) {
        if (isPossible(player)) {
            ChaosRules rules = getRules();
            ContractTerms terms = rules.getSimpleContract();
            tell(player, "offer", player.getMyHouse().getName(), rules.getTrackRules().getLength(terms.type()),
                  describe(terms), terms.travelPrice());
        }
    }

    /**
     * Signs the offer, which begins with the next month of the player. Battles that are left in a month without a contract
     * are given up.
     *
     * @param player the player
     */
    public static void sign(SPlayer player) {
        if (!isPossible(player)) {
            return;
        }
        if (getRunning(player).isPresent()) {
            tell(player, "alreadySigned");
            return;
        }
        if (StartForce.isOpen(player)) {
            tell(player, "noForce");
            return;
        }
        if (!CampaignMonths.closeMonth(player)) {
            tell(player, "onDuty");
            return;
        }
        ChaosRules rules = getRules();
        ContractTerms terms = rules.getSimpleContract();
        TrackRules tracks = rules.getTrackRules();
        int count = tracks.getTrackCount(terms.type(), rollDie() + rollDie());
        List<Integer> schedule = tracks.rollMonths(count, tracks.getLength(terms.type()), Contracts::rollDie);
        List<Integer> damagedUnits = List.copyOf(player.getUnits()).stream()
                                           .filter(ContractSupport::isDamaged)
                                           .map(SUnit::getId).toList();
        player.setContract(PlayerContract.sign(player.getMyHouse().getId(), terms, schedule, damagedUnits));
        MonthHistory.add(player.getName(), getText("historySigned"));
        tell(player, "signed", player.getMyHouse().getName(), schedule.size());
        if (!damagedUnits.isEmpty()) {
            tell(player, "damagedUnits", damagedUnits.size());
        }
    }

    private static int rollDie() {
        return CampaignMain.campaignMain.getRandomNumber(DIE_SIDES) + 1;
    }

    /**
     * Ends the contract of a player at once.
     *
     * @param player      the player
     * @param isConfirmed {@code false} if the player has to confirm it first
     */
    public static void breakContract(SPlayer player, boolean isConfirmed) {
        if (!isPossible(player)) {
            return;
        }
        if (getRunning(player).isEmpty()) {
            tell(player, "noContract");
        } else if (!isConfirmed) {
            tell(player, "confirmBreak");
        } else if (end(player)) {
            MonthHistory.add(player.getName(), getText("historyBroken"));
            tell(player, "broken");
        } else {
            tell(player, "onDuty");
        }
    }

    /** Ends the contract, and the month with it. During a battle nothing happens, and the result is {@code false}. */
    private static boolean end(SPlayer player) {
        if (!CampaignMonths.closeMonth(player)) {
            return false;
        }
        player.setContract(null);
        return true;
    }

    /** Tells the player if there are no contracts for them. */
    private static boolean isPossible(SPlayer player) {
        if (appliesTo(player)) {
            return true;
        }
        boolean isMonthMissing = getRules().usesContracts() && !CampaignMonths.isEnabled();
        tell(player, isMonthMissing ? "needsMonths" : (isEnabled() ? "training" : "disabled"));
        return false;
    }

    // ---- What the staff does

    /**
     * Shows the contract of a player to the staff.
     *
     * @param staff  who asks
     * @param player the player
     */
    public static void show(String staff, SPlayer player) {
        String text = player.getContract().map(contract -> getText("staffStatus", player.getName(), describe(contract)))
                            .orElseGet(() -> getText("staffNoContract", player.getName()));
        CampaignMain.campaignMain.toUser(text, staff, true);
    }

    /**
     * Ends the contract of a player by order of the staff.
     *
     * @param staff  who gives the order
     * @param player the player
     */
    public static void end(String staff, SPlayer player) {
        CampaignMain campaign = CampaignMain.campaignMain;
        if (player.getContract().isEmpty()) {
            campaign.toUser(getText("staffNoContract", player.getName()), staff, true);
            return;
        }
        if (!end(player)) {
            campaign.toUser(CampaignMonths.getText("staffOnDuty", player.getName()), staff, true);
            return;
        }
        String note = getText("staffEnded", staff, player.getName());
        MonthHistory.add(player.getName(), note);
        tell(player, "endedByStaff", staff);
        campaign.toUser("AM:" + note, staff, true);
        campaign.doSendModMail("NOTE", note);
    }

    /**
     * Sends the contract to the client of a player. Without contracts nothing is sent. The client never gets the battles of
     * later months.
     *
     * @param player the player
     */
    public static void send(SPlayer player) {
        if (appliesTo(player)) {
            String text = player.getContract().map(Contracts::getInfo).orElse(PlayerContractInfo.NONE).toText();
            CampaignMain.campaignMain.toUser("PL|SCT|" + text, player.getName(), false);
        }
    }

    private static PlayerContractInfo getInfo(PlayerContract contract) {
        State state = contract.isFulfilled() ? State.FULFILLED : ((contract.month() == 0) ? State.SIGNED : State.RUNNING);
        return new PlayerContractInfo(state, contract.month(), contract.length(), contract.battlesLeft(),
              contract.earned(), contract.terms().supportPercent(), contract.uncoveredUnits());
    }

    // ---- Texts

    private static String describe(PlayerContract contract) {
        House employer = CampaignMain.campaignMain.getData().getHouse(contract.employerId());
        String state = (contract.month() == 0) ? getText("state.signed")
                             : getText("state.month", contract.month(), contract.length(), contract.battlesLeft());
        return getText("contract", (employer == null) ? "?" : employer.getName(),
              contract.isFulfilled() ? getText("state.fulfilled") : state, describe(contract.terms()),
              contract.victories(), contract.earned());
    }

    private static String describe(ContractTerms terms) {
        return getText("terms", terms.basePay(), terms.maintenance(), terms.successPay(), terms.unsuccessfulPay(),
              terms.supportPercent(), terms.salvagePercent());
    }

    /**
     * @param key       the key of a text
     * @param arguments the values for its placeholders
     *
     * @return the text
     */
    public static String getText(String key, Object... arguments) {
        // as text, because numbers would get separators for thousands
        Object[] values = List.of(arguments).stream().map(String::valueOf).toArray();
        return MessageFormat.format(MESSAGES.getString(key), values);
    }

    private static void tell(SPlayer player, String key, Object... arguments) {
        CampaignMain.campaignMain.toUser(getText(key, arguments), player.getName(), true);
    }
}
