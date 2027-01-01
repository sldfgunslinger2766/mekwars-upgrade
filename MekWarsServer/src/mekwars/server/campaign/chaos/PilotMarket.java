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
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.OptionalInt;
import java.util.ResourceBundle;
import java.util.StringTokenizer;

import jakarta.annotation.Nullable;
import mekwars.common.Unit;
import mekwars.common.chaos.ChaosRules;
import mekwars.common.chaos.CrewRules.Skills;
import mekwars.common.chaos.PriceRules.Crew;
import mekwars.common.chaos.PriceRules.Experience;
import mekwars.common.util.unitdamage.UnitAssessment;
import mekwars.server.campaign.CampaignMain;
import mekwars.server.campaign.SArmy;
import mekwars.server.campaign.SHouse;
import mekwars.server.campaign.SPlayer;
import mekwars.server.campaign.SUnit;
import mekwars.server.campaign.bot.BotPlayers;
import mekwars.server.campaign.chaos.UnitOffers.PilotOffer;
import mekwars.server.campaign.pilot.SPilot;

/**
 * Hires pilots for support points (SP), for the barracks of a player or as successors of dismissed ones. Players choose the
 * experience, or get an offer of the faction, which stays the same until they accept it or the month ends.
 */
public final class PilotMarket {
    private static final ResourceBundle MESSAGES = ResourceBundle.getBundle("mekwars.server.campaign.chaos.PilotMarket");

    private static final String HIRE = "hire";
    private static final String SEPARATOR = "#";

    /**
     * What a player agrees to.
     *
     * @param experience   the experience of the pilot; it does not matter if the player cannot choose one
     * @param highestPrice the price that the player has seen
     */
    public record Order(Experience experience, int highestPrice) {}

    /** Who is needed, and the command with which the player hires. */
    private record Vacancy(Crew crew, int troopers, int unitType, String command) {
        String getLink(Experience experience, int price) {
            return String.join(SEPARATOR, command, HIRE, experience.name(), String.valueOf(price));
        }
    }

    private PilotMarket() {}

    /** @return {@code true} if players hire for SP */
    public static boolean isEnabled() {
        return UnitTrade.isEnabled();
    }

    /**
     * Reads the end of a command for hiring.
     *
     * @param arguments the rest of the command; if it is an order, it is used up
     *
     * @return the order, or {@code null} if the player only asks for the prices
     */
    @Nullable
    public static Order findOrder(StringTokenizer arguments) {
        try {
            if (arguments.hasMoreTokens() && HIRE.equalsIgnoreCase(arguments.nextToken())) {
                return new Order(Experience.valueOf(arguments.nextToken()), Integer.parseInt(arguments.nextToken()));
            }
        } catch (RuntimeException ex) {
            // a command that somebody wrote by hand: show the prices
            return null;
        }
        return null;
    }

    /**
     * @param unitType a type of unit
     *
     * @return the kind of its pilots, or empty if they do not live in the barracks
     */
    static Optional<Crew> findCrew(int unitType) {
        return switch (unitType) {
            case Unit.MEK -> Optional.of(Crew.MEK_PILOT);
            case Unit.PROTOMEK -> Optional.of(Crew.PROTOMEK_PILOT);
            case Unit.AERO -> Optional.of(Crew.FIGHTER_PILOT);
            default -> Optional.empty();
        };
    }

    /**
     * Hires a pilot for the barracks, or shows the prices. The other conditions are already checked.
     *
     * @param player      the player
     * @param unitType    the type of unit
     * @param weightClass the weight class
     * @param order       what the player accepts, or {@code null} to ask for the prices
     */
    public static void hire(SPlayer player, int unitType, int weightClass, @Nullable Order order) {
        Optional<Crew> crew = findCrew(unitType);
        if (crew.isEmpty() || (weightClass < Unit.LIGHT) || (weightClass > Unit.ASSAULT)) {
            tell(player, "unknown");
            return;
        }
        String command = String.join(SEPARATOR, "buypilotsfromhouse", String.valueOf(unitType),
              String.valueOf(weightClass));
        SPilot pilot = find(player, new Vacancy(crew.get(), 0, unitType, command), order);
        if (pilot != null) {
            player.getPersonalPilotQueue().addPilot(pilot, unitType, weightClass);
            player.setSave();
            CampaignMain.campaignMain.toUser("PL|AP2PPQ|" + unitType + "|" + weightClass + "|" + pilot.toClientText("#"),
                  player.getName(), false);
        }
    }

    /**
     * Tells if a unit stays empty until its player hires a crew. Otherwise the faction sends one for free.
     *
     * @param playerName the name of the owner
     *
     * @return {@code true} if only the force at the start of the campaign has crews; never for bots, who cannot hire
     */
    public static boolean areCrewsHired(String playerName) {
        return isEnabled() && !BotPlayers.isBot(playerName)
                     && new ChaosRules(CampaignMain.campaignMain::getConfig).getCrewRules().orElseThrow().isEveryCrewHired();
    }

    /**
     * Hires the crew of an empty unit, or shows the prices.
     *
     * @param player the player
     * @param unit   a unit of the player
     * @param order  what the player accepts, or {@code null} to ask for the prices
     */
    public static void hireCrew(SPlayer player, SUnit unit, @Nullable Order order) {
        if (!isEnabled()) {
            tell(player, "closed");
            return;
        }
        if (!unit.hasVacantPilot()) {
            tell(player, "occupied", unit.getModelName());
            return;
        }
        SPilot crew = find(player, createVacancy(unit, "hirecrew"), order);
        if (crew == null) {
            return;
        }
        unit.setPilot(crew);
        unit.setExperience(0);
        player.setSave();
        CampaignMain campaign = CampaignMain.campaignMain;
        campaign.toUser("PL|UU|" + unit.getId() + "|" + unit.toClientText(), player.getName(), false);
        for (SArmy army : player.getArmies()) {
            if (army.getUnit(unit.getId()) != null) {
                army.setBV(0);
                campaign.toUser("PL|SAD|" + army.toClientText("%"), player.getName(), false);
                campaign.getOpsManager().checkOperations(army, true);
            }
        }
    }

    private static Vacancy createVacancy(SUnit unit, String command) {
        return new Vacancy(UnitAssessment.getCrew(unit.getEntity()), UnitAssessment.countTroopers(unit.getEntity()),
              unit.getType(), command + SEPARATOR + unit.getId());
    }

    /**
     * @param player a player
     * @param unit   a unit of the player
     *
     * @return {@code true} if the player must pay for the successor when the pilot of this unit is dismissed
     */
    public static boolean isReplacementPaid(SPlayer player, SUnit unit) {
        if (!isEnabled()) {
            return false;
        }
        CrewTerms terms = CrewTerms.find(player);
        return terms.isSoldWithCrew(unit) && terms.crews().isReplacementPaid();
    }

    /**
     * Hires a successor for the pilot of a unit, or shows the prices. The caller puts the successor into the unit.
     *
     * @param player the player
     * @param unit   a unit of the player
     * @param order  what the player accepts, or {@code null} to ask for the prices
     *
     * @return the successor, or {@code null} if nobody was hired
     */
    @Nullable
    public static SPilot hireReplacement(SPlayer player, SUnit unit, @Nullable Order order) {
        return find(player, createVacancy(unit, "retirepilot"), order);
    }

    @Nullable
    private static SPilot find(SPlayer player, Vacancy vacancy, @Nullable Order order) {
        CrewTerms terms = CrewTerms.find(player);
        return terms.crews().isChosenByPlayer() ? choose(player, vacancy, terms, order)
                     : acceptOffer(player, vacancy, terms, order);
    }

    @Nullable
    private static SPilot choose(SPlayer player, Vacancy vacancy, CrewTerms terms, @Nullable Order order) {
        List<String> links = new ArrayList<>();
        for (Experience experience : terms.crews().getPossible(vacancy.crew())) {
            OptionalInt price = terms.prices().getHiringPrice(vacancy.crew(), vacancy.troopers(), experience,
                  terms.isClan());
            if (price.isEmpty()) {
                continue;
            }
            Skills skills = terms.crews().skills().get(experience);
            if ((order != null) && (order.experience() == experience) && (price.getAsInt() <= order.highestPrice())) {
                if (!UnitTrade.canPay(player, price.getAsInt())) {
                    return null;
                }
                SPilot pilot = player.getMyHouse().getPilotQueues().createPilot(skills.gunnery(), skills.piloting());
                pay(player, pilot, price.getAsInt());
                return pilot;
            }
            links.add(getText("link." + experience, price.getAsInt(), vacancy.getLink(experience, price.getAsInt()),
                  skills.gunnery(), skills.piloting()));
        }
        String text = links.isEmpty() ? getText("nobody")
                            : getText("choose", String.join("<br>", links), player.getSupportPoints());
        CampaignMain.campaignMain.toUser("AM:" + text, player.getName(), true);
        return null;
    }

    @Nullable
    private static SPilot acceptOffer(SPlayer player, Vacancy vacancy, CrewTerms terms, @Nullable Order order) {
        SPilot pilot = getOfferedPilot(player, vacancy.unitType());
        int price = terms.getPriceBySkill(vacancy.crew(), vacancy.troopers(), pilot);
        if ((order == null) || (price > order.highestPrice())) {
            tell(player, "offer", getName(pilot), price, vacancy.getLink(Experience.GREEN, price),
                  player.getSupportPoints());
            return null;
        }
        if (!UnitTrade.canPay(player, price)) {
            return null;
        }
        player.getUnitOffers().removePilot(vacancy.unitType());
        pay(player, pilot, price);
        return pilot;
    }

    /** Gives the pilot of this month. One from an older offer goes back to the faction. */
    private static SPilot getOfferedPilot(SPlayer player, int unitType) {
        SHouse house = player.getMyHouse();
        String period = WarchestExchange.getPeriod(player);
        UnitOffers offers = player.getUnitOffers();
        Optional<PilotOffer> old = offers.findPilot(unitType);
        if (old.isPresent() && (old.get().factionId() == house.getId())) {
            if (old.get().period().equals(period)) {
                return old.get().pilot();
            }
            house.getPilotQueues().addPilot(unitType, old.get().pilot(), true);
        }
        SPilot pilot = house.getNewPilot(unitType);
        offers.addPilot(unitType, new PilotOffer(house.getId(), period, pilot));
        return pilot;
    }

    private static void pay(SPlayer player, SPilot pilot, int price) {
        UnitTrade.pay(player, price);
        tell(player, "hired", getName(pilot), price, player.getSupportPoints());
    }

    private static String getName(SPilot pilot) {
        return pilot.getName() + " (" + pilot.getGunnery() + "/" + pilot.getPiloting() + ")";
    }

    private static void tell(SPlayer player, String key, Object... arguments) {
        CampaignMain.campaignMain.toUser("AM:" + getText(key, arguments), player.getName(), true);
    }

    private static String getText(String key, Object... arguments) {
        return MessageFormat.format(MESSAGES.getString(key), arguments);
    }
}
