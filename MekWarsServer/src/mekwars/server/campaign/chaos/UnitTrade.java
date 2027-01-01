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

package mekwars.server.campaign.chaos;

import java.text.MessageFormat;
import java.util.List;
import java.util.Optional;
import java.util.OptionalInt;
import java.util.ResourceBundle;
import java.util.StringTokenizer;
import java.util.stream.Collectors;

import jakarta.annotation.Nullable;
import megamek.common.units.Entity;
import megamek.logging.MMLogger;
import mekwars.common.Unit;
import mekwars.common.chaos.ChaosRules;
import mekwars.common.chaos.CrewRules;
import mekwars.common.chaos.PriceRules;
import mekwars.common.chaos.PriceRules.Crew;
import mekwars.common.chaos.PriceRules.Experience;
import mekwars.common.chaos.PriceRules.Ware;
import mekwars.common.util.unitdamage.UnitAssessment;
import mekwars.server.campaign.CampaignMain;
import mekwars.server.campaign.RepairShop;
import mekwars.server.campaign.SHouse;
import mekwars.server.campaign.SPlayer;
import mekwars.server.campaign.SUnit;
import mekwars.server.campaign.SUnitFactory;
import mekwars.server.campaign.chaos.UnitOffers.Offer;
import mekwars.server.campaign.pilot.SPilot;

/**
 * Buys, sells and reconfigures units for support points (SP), with the prices of {@link PriceRules}. The price of a unit
 * depends on the unit, so players first get an offer, and buy it with a second command.
 */
public final class UnitTrade {
    private static final MMLogger LOGGER = MMLogger.create(UnitTrade.class);
    private static final ResourceBundle MESSAGES = ResourceBundle.getBundle("mekwars.server.campaign.chaos.UnitTrade");

    private static final String BUY = "buy";
    private static final String SEPARATOR = "#";

    /**
     * What a player agrees to.
     *
     * @param offer        the offer
     * @param experience   the experience of the crew; it does not matter if the player cannot choose one
     * @param highestPrice the price that the player has seen
     */
    public record Order(Offer offer, Experience experience, int highestPrice) {
        /** @return the arguments with which the player asked for the offer, so that everything is checked again */
        public StringTokenizer getRequest() {
            return new StringTokenizer(offer.request(), SEPARATOR);
        }
    }

    /** What decides the price for a player. */
    private record Terms(PriceRules prices, CrewRules crews, boolean isClan, boolean hasOwnBarracks) {
        static Terms find(SPlayer player) {
            ChaosRules rules = getRules();
            return new Terms(rules.getPrices().orElseThrow(), rules.getCrewRules().orElseThrow(),
                  player.getMyHouse().isClan(),
                  CampaignMain.campaignMain.getBooleanConfig("AllowPersonalPilotQueues"));
        }

        /** @return {@code false} if the player puts a pilot from the own barracks into the unit */
        boolean isSoldWithCrew(SUnit unit) {
            return !(hasOwnBarracks && unit.isSinglePilotUnit());
        }

        boolean isCrewChosen(SUnit unit) {
            return isSoldWithCrew(unit) && unit.hasVacantPilot();
        }

        /** @return the SP for a crew that is already there; better than what can be hired costs like the best one */
        int getPriceOfPresentCrew(SUnit unit) {
            Crew crew = UnitAssessment.getCrew(unit.getEntity());
            int reached = crews.getExperience(crew, unit.getPilot().getGunnery(), unit.getPilot().getPiloting())
                                .ordinal();
            for (int index = reached; index >= 0; index--) {
                OptionalInt price = getHiringPrice(unit, Experience.values()[index]);
                if (price.isPresent()) {
                    return price.getAsInt();
                }
            }
            return 0;
        }

        OptionalInt getHiringPrice(SUnit unit, Experience experience) {
            Entity entity = unit.getEntity();
            return prices.getHiringPrice(UnitAssessment.getCrew(entity), UnitAssessment.countTroopers(entity), experience,
                  isClan);
        }

        /** @return the experience that the crew really gets: some personnel is always green */
        Experience limit(SUnit unit, Experience experience) {
            return crews.getPossible(UnitAssessment.getCrew(unit.getEntity())).contains(experience) ? experience
                         : Experience.GREEN;
        }
    }

    private UnitTrade() {}

    private static ChaosRules getRules() {
        return new ChaosRules(CampaignMain.campaignMain::getConfig);
    }

    /** @return {@code true} if units have a price in SP */
    public static boolean isEnabled() {
        return SupportEconomy.isEnabled() && getRules().getPrices().isPresent();
    }

    /**
     * @param word the first argument of a command for buying
     *
     * @return {@code true} if the player accepts an offer
     */
    public static boolean isOrder(String word) {
        return BUY.equalsIgnoreCase(word) && isEnabled();
    }

    /**
     * Reads what a player wants to buy, or tells them that it is not for sale any more.
     *
     * @param player    the player
     * @param arguments the arguments after the word for which {@link #isOrder(String)} is {@code true}
     *
     * @return the order, or {@code null}
     */
    @Nullable
    public static Order findOrder(SPlayer player, StringTokenizer arguments) {
        try {
            Optional<Offer> offer = player.getUnitOffers().find(Integer.parseInt(arguments.nextToken()));
            Experience experience = Experience.valueOf(arguments.nextToken());
            int highestPrice = Integer.parseInt(arguments.nextToken());
            if (offer.isPresent()) {
                return new Order(offer.get(), experience, highestPrice);
            }
        } catch (RuntimeException ex) {
            LOGGER.debug("An order of {} is not valid", player.getName(), ex);
        }
        tell(player, "expired");
        return null;
    }

    /**
     * Offers a new unit, or sells it if the player has accepted the offer. All other conditions are already checked.
     *
     * @param player      the player
     * @param factory     the factory that builds it
     * @param weightClass the weight class
     * @param type        the type of unit
     * @param components  the components that the faction needs for it
     * @param order       what the player accepts, or {@code null} to ask for an offer
     */
    public static void requestNew(SPlayer player, SUnitFactory factory, int weightClass, int type, int components,
          @Nullable Order order) {
        SHouse house = player.getMyHouse();
        if (house.getPP(weightClass, type) < components) {
            tell(player, "noComponents");
            return;
        }
        String request = weightClass + SEPARATOR + type
                               + (factory.isWithoutFactory() ? ""
                                        : (SEPARATOR + factory.getPlanet().getName() + SEPARATOR + factory.getName()));
        String key = String.join(SEPARATOR, "new", house.getName(), request);
        Offer offer = findValid(player, key).orElse(null);
        if (offer == null) {
            List<SUnit> units = List.copyOf(factory.getMechProduced(type, createVacancy()));
            Optional<SUnit> missing = units.stream().filter(SUnit::isOMGUnit).findFirst();
            if (units.isEmpty() || missing.isPresent()) {
                LOGGER.error("The unit file {} from the build tables of {} cannot be loaded",
                      missing.map(SUnit::getUnitFilename).orElse("?"), house.getName());
                tell(player, "noUnit");
                return;
            }
            offer = addOffer(player, key, request, units);
        }

        if (!accept(player, "request", offer, order)) {
            return;
        }
        for (SUnit unit : offer.units()) {
            RepairShop.receivePurchase(unit);
            player.addUnit(unit, true);
        }
        CampaignMain campaign = CampaignMain.campaignMain;
        int refresh = campaign.getIntegerConfig(Unit.getWeightClassDesc(factory.getWeightclass()) + "Refresh");
        String updates = factory.addRefresh((refresh * 100) / factory.getRefreshSpeed(), false)
                               + house.addPP(weightClass, type, -components, false);
        campaign.doSendToAllOnlinePlayers(house, "HS|" + updates, false);
        campaign.doSendHouseMail(house, "NOTE",
              getText("mail.new", player.getName(), getNames(offer), factory.getOrigin()));
    }

    /**
     * Offers a unit of the faction bay, or sells it if the player has accepted the offer. All other conditions are already
     * checked.
     *
     * @param player the player
     * @param any    a unit in the bay, for a player who has no offer yet
     * @param order  what the player accepts, or {@code null} to ask for an offer
     */
    public static void requestUsed(SPlayer player, SUnit any, @Nullable Order order) {
        SHouse house = player.getMyHouse();
        String request = any.getWeightClass() + SEPARATOR + any.getType();
        String key = String.join(SEPARATOR, "used", house.getName(), request);
        Offer offer = findValid(player, key).filter(old -> isInBay(house, old.units().getFirst())).orElse(null);
        if (offer == null) {
            offer = addOffer(player, key, request, List.of(any));
        }

        if (!accept(player, "requestdonated", offer, order)) {
            return;
        }
        SUnit unit = offer.units().getFirst();
        house.removeUnit(unit, true);
        RepairShop.receivePurchase(unit);
        player.addUnit(unit, true);
        CampaignMain.campaignMain.doSendHouseMail(house, "NOTE", getText("mail.used", player.getName(), getNames(offer)));
    }

    private static boolean isInBay(SHouse house, SUnit unit) {
        return (unit.getStatus() != Unit.STATUS_FOR_SALE)
                     && house.getHangar(unit.getType()).elementAt(unit.getWeightClass()).contains(unit);
    }

    private static boolean isUsed(Offer offer) {
        return offer.key().startsWith("used" + SEPARATOR);
    }

    /** Finds an offer of this month. The crew of an older one goes back to the faction. */
    private static Optional<Offer> findValid(SPlayer player, String key) {
        Optional<Offer> offer = player.getUnitOffers().find(key);
        if (offer.isPresent() && !offer.get().period().equals(WarchestExchange.getPeriod(player))) {
            player.getUnitOffers().remove(offer.get());
            if (!isUsed(offer.get())) {
                offer.get().units().forEach(unit -> player.getMyHouse().addDispossessedPilot(unit, true));
            }
            return Optional.empty();
        }
        return offer;
    }

    private static Offer addOffer(SPlayer player, String key, String request, List<SUnit> units) {
        Terms terms = Terms.find(player);
        for (SUnit unit : units) {
            if (!terms.isSoldWithCrew(unit)) {
                unit.setPilot(createVacancy());
            } else if (!terms.crews().isChosenByPlayer() && unit.hasVacantPilot()) {
                unit.setPilot(player.getMyHouse().getNewPilot(unit.getType()));
            }
        }
        Offer offer = new Offer(key, request, WarchestExchange.getPeriod(player), units);
        player.getUnitOffers().add(offer);
        return offer;
    }

    private static SPilot createVacancy() {
        return new SPilot("Vacant", 99, 99);
    }

    /**
     * Takes the SP and hires the crews if the player has accepted the present price, otherwise shows the offer.
     *
     * @return {@code true} if the units belong to the player now
     */
    private static boolean accept(SPlayer player, String command, Offer offer, @Nullable Order order) {
        Terms terms = Terms.find(player);
        boolean isAccepted = (order != null) && (order.offer() == offer);
        OptionalInt price = isAccepted ? getPrice(terms, offer, order.experience()) : OptionalInt.empty();
        if (price.isEmpty() || (price.getAsInt() > order.highestPrice())) {
            showOffer(player, command, offer, terms);
            return false;
        }
        if (!canPay(player, price.getAsInt())) {
            return false;
        }

        player.getUnitOffers().remove(offer);
        for (SUnit unit : offer.units()) {
            if (terms.isCrewChosen(unit)) {
                CrewRules.Skills skills = terms.crews().skills().get(terms.limit(unit, order.experience()));
                unit.setPilot(player.getMyHouse().getPilotQueues().createPilot(skills.gunnery(), skills.piloting()));
            }
        }
        pay(player, price.getAsInt());
        LOGGER.info("{} bought {} for {} SP", player.getName(), getNames(offer), price.getAsInt());
        tell(player, "bought", getNames(offer), price.getAsInt(), player.getSupportPoints());
        return true;
    }

    private static void showOffer(SPlayer player, String command, Offer offer, Terms terms) {
        List<SUnit> choices = offer.units().stream().filter(terms::isCrewChosen).toList();
        StringBuilder text = new StringBuilder(getText(isUsed(offer) ? "offer.used" : "offer.new", getNames(offer)));
        if (offer.units().stream().anyMatch(unit -> !terms.isSoldWithCrew(unit))) {
            text.append(getText("offer.withoutPilot"));
        }

        boolean isForSale = false;
        for (Experience experience : Experience.values()) {
            OptionalInt price = getPrice(terms, offer, experience);
            boolean isDifferent = (experience == Experience.GREEN)
                                        || choices.stream().anyMatch(unit -> terms.limit(unit, experience) == experience);
            if (price.isPresent() && isDifferent) {
                isForSale = true;
                String link = String.join(SEPARATOR, command, BUY, String.valueOf(offer.getId()), experience.name(),
                      String.valueOf(price.getAsInt()));
                CrewRules.Skills skills = terms.crews().skills().get(experience);
                text.append("<br>").append(choices.isEmpty() ? getText("link", price.getAsInt(), link)
                                                 : getText("link." + experience, price.getAsInt(), link,
                                                       skills.gunnery(), skills.piloting()));
            }
        }
        if (!isForSale) {
            text.append(getText("offer.noCrew"));
        }
        text.append(getText("offer.points", player.getSupportPoints()));
        CampaignMain.campaignMain.toUser("AM:" + text, player.getName(), true);
    }

    /** @return the SP for the units and their crews, or empty if nobody with this experience can be hired */
    private static OptionalInt getPrice(Terms terms, Offer offer, Experience experience) {
        int price = 0;
        for (SUnit unit : offer.units()) {
            price += isUsed(offer) ? getUsedPrice(terms.prices(), unit) : terms.prices().getBuyingPrice(getWare(unit));
            if (terms.isCrewChosen(unit)) {
                OptionalInt crewPrice = terms.getHiringPrice(unit, terms.limit(unit, experience));
                if (crewPrice.isEmpty()) {
                    return crewPrice;
                }
                price += crewPrice.getAsInt();
            } else if (terms.isSoldWithCrew(unit)) {
                price += terms.getPriceOfPresentCrew(unit);
            }
        }
        return OptionalInt.of(price);
    }

    /** Never less than what an intact unit brings, or players could earn SP by buying, repairing and selling. */
    private static int getUsedPrice(PriceRules prices, SUnit unit) {
        Ware ware = getWare(unit);
        float factor = CampaignMain.campaignMain.getFloatConfig("UsedPurchaseCostMulti");
        return Math.max(Math.round(prices.getBuyingPrice(ware) * factor), prices.getSellingPrice(ware, true));
    }

    /** Describes a unit as if it had no damage: the rules reduce the price of a damaged one on their own. */
    private static Ware getWare(SUnit unit) {
        Entity entity = unit.getEntity();
        if (UnitAssessment.isDamaged(entity)) {
            Entity intact = SUnit.loadMech(unit.getUnitFilename());
            // a missing file gives a placeholder, which must not decide the price
            if ((intact != null) && intact.getShortNameRaw().equals(entity.getShortNameRaw())) {
                entity = intact;
            }
        }
        return UnitAssessment.getWare(entity);
    }

    /**
     * Sells a unit, or tells the player the price. The caller removes the unit.
     *
     * @param player      the player
     * @param unit        a unit of the player
     * @param isConfirmed {@code false} to ask for the price
     *
     * @return {@code true} if the player has got the SP
     */
    public static boolean sell(SPlayer player, SUnit unit, boolean isConfirmed) {
        boolean isIntact = !UnitAssessment.isDamaged(unit.getEntity());
        int price = Terms.find(player).prices().getSellingPrice(getWare(unit), isIntact);
        String name = getName(unit);
        if (!isConfirmed) {
            tell(player, isIntact ? "sell.offer" : "sell.offerDamaged", name, price,
                  String.join(SEPARATOR, "scrap", String.valueOf(unit.getId()), "CONFIRM"));
            return false;
        }
        pay(player, -price);
        LOGGER.info("{} sold {} for {} SP", player.getName(), name, price);
        tell(player, "sell.done", name, price, player.getSupportPoints());
        return true;
    }

    /**
     * @param unit    an Omni unit
     * @param percent the part of the price that counts, for a random configuration
     *
     * @return the SP for another configuration
     */
    public static int getReconfigurePrice(SUnit unit, int percent) {
        Ware ware = getWare(unit);
        int price = getRules().getPrices().orElseThrow().getReconfigurePrice(ware.tonnage(), ware.isClan());
        return (price * percent) / 100;
    }

    /**
     * Takes the SP for another configuration, or tells the player that there are too few.
     *
     * @param player  the player
     * @param unit    an Omni unit of the player
     * @param percent the part of the price that counts, for a random configuration
     *
     * @return {@code true} if the player has paid
     */
    public static boolean payReconfiguration(SPlayer player, SUnit unit, int percent) {
        int price = getReconfigurePrice(unit, percent);
        if (!canPay(player, price)) {
            return false;
        }
        pay(player, price);
        tell(player, "reconfigured", price, player.getSupportPoints());
        return true;
    }

    private static boolean canPay(SPlayer player, int price) {
        if (price <= player.getSupportPoints()) {
            return true;
        }
        tell(player, "tooExpensive", price, player.getSupportPoints());
        return false;
    }

    private static void pay(SPlayer player, int price) {
        if (price != 0) {
            player.addSupportPoints(-price);
        }
    }

    private static String getNames(Offer offer) {
        return offer.units().stream().map(UnitTrade::getName).collect(Collectors.joining(", "));
    }

    private static String getName(SUnit unit) {
        return unit.getVerboseModelName();
    }

    private static void tell(SPlayer player, String key, Object... arguments) {
        CampaignMain.campaignMain.toUser("AM:" + getText(key, arguments), player.getName(), true);
    }

    private static String getText(String key, Object... arguments) {
        return MessageFormat.format(MESSAGES.getString(key), arguments);
    }
}
