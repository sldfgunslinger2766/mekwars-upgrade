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
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.ResourceBundle;
import java.util.TreeMap;

import megamek.logging.MMLogger;
import mekwars.common.chaos.CampaignParts;
import mekwars.common.chaos.CampaignParts.PriceSource;
import mekwars.common.chaos.ChaosRules;
import mekwars.server.campaign.CampaignMain;
import mekwars.server.campaign.SPlayer;

/**
 * What changes for players if support points (SP) replace the economy of MekWars: CBills, influence, reward points,
 * technicians and bays do not exist then. The rules of the books have their own prices, so nothing is converted, and commands
 * that only make sense with the other economy are refused.
 */
public final class SupportEconomy {
    private static final MMLogger LOGGER = MMLogger.create(SupportEconomy.class);
    private static final ResourceBundle MESSAGES =
          ResourceBundle.getBundle("mekwars.server.campaign.chaos.SupportEconomy");

    /** What an operation has instead of a value if that of the server counts. */
    private static final int AS_SERVER = -1;

    /** Stands for the bays of a player, who does not need any. It is small enough to calculate with. */
    public static final int UNLIMITED_BAYS = 100_000;

    /** Why a command is refused. The names are keys in the file of the texts. */
    private enum Reason {
        TECHNICIANS("BUYBAYS", "BUYPARTS", "FIRETECHS", "HIREANDMAINTAIN", "HIREANDREQUESTNEW", "HIREANDREQUESTUSED",
              "HIRETECHS", "SELLBAYS", "SETMAINTAINED", "SETUNMAINTAINED"),
        REPAIRS("REPAIRUNIT", "SALVAGEUNIT", "SIMPLEREPAIR"),
        CURRENCIES("REFRESHFACTORY", "TRANSFERINFLUENCE", "TRANSFERREWARDPOINTS", "USEINFLUENCE", "USEREWARDPOINTS"),
        TRADE("BID", "DIRECTSELLUNIT", "SELL", "TRANSFERMONEY"),
        FACTION("PURCHASEFACTORY", "RESEARCHTECHLEVEL", "RESEARCHUNIT"),
        CONTRACTS("ACCEPTCONTRACT", "OFFERCONTRACT"),
        GRANT("GRANTMONEY");

        private final String[] commands;

        Reason(String... commands) {
            this.commands = commands;
        }
    }

    private static final Map<String, Reason> REFUSED_COMMANDS = findRefusedCommands();

    private SupportEconomy() {}

    private static Map<String, Reason> findRefusedCommands() {
        Map<String, Reason> refused = new TreeMap<>();
        for (Reason reason : Reason.values()) {
            for (String command : reason.commands) {
                refused.put(command, reason);
            }
        }
        return Map.copyOf(refused);
    }

    private static ChaosRules getRules() {
        return new ChaosRules(CampaignMain.campaignMain::getConfig);
    }

    /** @return {@code true} if players pay with SP, {@code false} if the economy of MekWars counts */
    public static boolean isEnabled() {
        return getRules().getParts().usesSupportPoints();
    }

    /**
     * Checks a command before it is carried out.
     *
     * @param command the name of the command
     *
     * @return the reason for the user if the command does not exist in this economy, otherwise nothing
     */
    public static Optional<String> getRefusal(String command) {
        Reason reason = REFUSED_COMMANDS.get(command.toUpperCase(Locale.ROOT));
        if ((reason == null) || !isEnabled()) {
            return Optional.empty();
        }
        return Optional.of("AM:" + getText("refused." + reason));
    }

    /**
     * Checks if a player has too little for a new start. Everybody has 0 CBills in this economy, so they cannot decide it. The
     * size of the force is checked by {@link SPlayer#mayAcquireWelfareUnits()}.
     *
     * @param player the player
     *
     * @return {@code true} if the player has fewer SP than the setting {@code WelfareCeiling}, and not enough warchest points
     *       for a battle
     */
    public static boolean isPoor(SPlayer player) {
        if (player.getSupportPoints() >= player.getMyHouse().getIntegerConfig("WelfareCeiling")) {
            return false;
        }
        ChaosRules rules = getRules();
        if (!rules.getParts().usesWarchestPoints()) {
            return true;
        }
        // no operation replaces the values of the server here
        int battleCost = rules.getBattleRules(name -> AS_SERVER).getCost(true);
        return player.getWarchestPoints() < battleCost;
    }

    /**
     * @param price a price in the currencies of MekWars that the rules of the books do not know
     *
     * @return the price, or 0 if players pay with SP: then this is free
     */
    public static int getClassicPrice(int price) {
        return isEnabled() ? 0 : price;
    }

    /**
     * Writes an error if something still moves CBills although players pay with SP, because this must be a mistake in MekWars.
     *
     * @param player the player
     * @param amount the CBills
     */
    public static void checkMoney(SPlayer player, int amount) {
        if ((amount != 0) && isEnabled()) {
            LOGGER.error(new IllegalStateException("CBills in a campaign with support points"),
                  "{} gets {} CBills, which do not exist in this campaign. Please report this.", player.getName(), amount);
        }
    }

    /** Warns the operator about a mixture of rules that cannot work: prices in CBills, which nobody has. */
    public static void warnAboutClassicPrices() {
        CampaignParts parts = getRules().getParts();
        boolean isClassicPrice = (parts.prices() == PriceSource.CLASSIC) || (parts.repairs() == PriceSource.CLASSIC);
        if (parts.usesSupportPoints() && isClassicPrice) {
            LOGGER.warn("The campaign uses support points, but CustomPrices or CustomRepairs is \"Classic\". These prices are "
                              + "in CBills, which players do not have. Choose \"ChaosCampaign\" or \"Mercenaries\" for both.");
        }
    }

    private static String getText(String key, Object... arguments) {
        return MessageFormat.format(MESSAGES.getString(key), arguments);
    }
}
