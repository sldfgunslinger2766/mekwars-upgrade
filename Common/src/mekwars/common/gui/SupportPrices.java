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
package mekwars.common.gui;

import java.text.MessageFormat;
import java.util.Optional;
import java.util.OptionalInt;
import java.util.ResourceBundle;
import java.util.function.UnaryOperator;

import megamek.common.units.Entity;
import mekwars.common.House;
import mekwars.common.campaign.PlayerContractInfo;
import mekwars.common.campaign.clientutils.protocol.IClient;
import mekwars.common.chaos.ChaosRules;
import mekwars.common.chaos.ClosedCommands;
import mekwars.common.chaos.PriceRules;
import mekwars.common.chaos.PriceRules.Crew;
import mekwars.common.chaos.PriceRules.Experience;
import mekwars.common.util.unitdamage.UnitAssessment;

/**
 * What the client shows if players pay with support points (SP): which commands exist, and the prices. The prices are only
 * shown; the server calculates them again and asks the player before it takes more.
 */
public final class SupportPrices {
    private static final ResourceBundle MESSAGES = ResourceBundle.getBundle("mekwars.common.gui.SupportPrices");

    private final boolean isEnabled;
    private final Optional<PriceRules> prices;
    private final boolean isClan;
    /** The contract that pays for healing, or one that does not. */
    private final PlayerContractInfo healingContract;

    /**
     * @param settings gives the value of a server setting by its name
     * @param isClan   {@code true} if the faction of the player belongs to the Clans
     */
    SupportPrices(UnaryOperator<String> settings, boolean isClan) {
        this(settings, isClan, PlayerContractInfo.UNKNOWN);
    }

    /**
     * @param settings gives the value of a server setting by its name
     * @param isClan   {@code true} if the faction of the player belongs to the Clans
     * @param contract the contract of the player
     */
    SupportPrices(UnaryOperator<String> settings, boolean isClan, PlayerContractInfo contract) {
        ChaosRules rules = new ChaosRules(settings);
        isEnabled = rules.getParts().usesSupportPoints();
        prices = isEnabled ? rules.getPrices() : Optional.empty();
        this.isClan = isClan;
        healingContract = rules.isHealingCovered() ? contract : PlayerContractInfo.UNKNOWN;
    }

    /**
     * @param client the client
     *
     * @return the prices for its player
     */
    public static SupportPrices find(IClient client) {
        House house = client.getPlayer().getMyHouse();
        return new SupportPrices(client::getServerConfigs, (house != null) && house.isClan(),
              client.getPlayer().getContract());
    }

    /**
     * @param client the client
     *
     * @return {@code true} if players pay with SP, so that there are no CBills, influence and reward points
     */
    public static boolean areUsed(IClient client) {
        return new ChaosRules(client::getServerConfigs).getParts().usesSupportPoints();
    }

    /**
     * @param client  the client
     * @param command the name of a command of the server
     *
     * @return {@code false} if the command does not exist in this campaign
     */
    public static boolean isOffered(IClient client, String command) {
        return ClosedCommands.find(command).isEmpty() || !areUsed(client);
    }

    /** @return {@code true} if units and personnel have a price in SP */
    public boolean hasPrices() {
        return prices.isPresent();
    }

    /**
     * @param unit a unit of the player
     *
     * @return the text of the menu for selling it. A damaged unit has no price there, because the server values it.
     */
    public String getSellingText(Entity unit) {
        if (UnitAssessment.isDamaged(unit)) {
            return MESSAGES.getString("sell.damaged");
        }
        return getText("sell", prices.orElseThrow().getSellingPrice(UnitAssessment.getWare(unit), true));
    }

    /**
     * @param crew the kind of personnel
     *
     * @return the SP for healing one wound
     */
    public int getHealingPrice(Crew crew) {
        return prices.orElseThrow().getHealingPrice(crew, 1, isClan);
    }

    /**
     * @param crew   the kind of personnel
     * @param wounds the wounds of the pilot
     *
     * @return the text of the menu for healing one wound
     */
    public String getHealingText(Crew crew, int wounds) {
        return getText("heal", getHealingPrice(crew), wounds);
    }

    /**
     * @param crew   the kind of personnel
     * @param unitId the number of the unit, or {@link PlayerContractInfo#NO_UNIT} for a pilot in the barracks
     *
     * @return the SP that the player pays for healing one wound; a contract can pay for it
     */
    public int getHealingPrice(Crew crew, int unitId) {
        return healingContract.getPrice(unitId, getHealingPrice(crew));
    }

    /**
     * @param crew   the kind of personnel
     * @param wounds the wounds of the pilot
     * @param unitId the number of the unit, or {@link PlayerContractInfo#NO_UNIT} for a pilot in the barracks
     *
     * @return the text of the menu for healing one wound
     */
    public String getHealingText(Crew crew, int wounds, int unitId) {
        return getText("heal", getHealingPrice(crew, unitId), wounds);
    }

    /** @return the prices for the help, as HTML */
    public String getPriceList() {
        if (prices.isEmpty()) {
            return "";
        }
        PriceRules rules = prices.get();
        StringBuilder rows = new StringBuilder();
        for (Crew crew : Crew.values()) {
            int troopers = (crew == Crew.BATTLE_ARMOR) ? getUsualTroopers() : 0;
            rows.append(getText("list.row", getText("crew." + crew, troopers),
                  getHiringText(rules, crew, troopers, Experience.GREEN),
                  getHiringText(rules, crew, troopers, Experience.REGULAR),
                  getHiringText(rules, crew, troopers, Experience.VETERAN), getHealingPrice(crew)));
        }
        return getText("list", rows, rules.sellingPercent(), rules.damagedSellingPercent(),
              rules.healing().woundsPerMonth());
    }

    private int getUsualTroopers() {
        return isClan ? 5 : 4;
    }

    private String getHiringText(PriceRules rules, Crew crew, int troopers, Experience experience) {
        OptionalInt price = rules.getHiringPrice(crew, troopers, experience, isClan);
        return price.isPresent() ? String.valueOf(price.getAsInt()) : "-";
    }

    private static String getText(String key, Object... arguments) {
        return MessageFormat.format(MESSAGES.getString(key), arguments);
    }
}
