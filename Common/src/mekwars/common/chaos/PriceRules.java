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

package mekwars.common.chaos;

import java.util.Map;
import java.util.OptionalInt;

import mekwars.common.chaos.RepairRules.UnitKind;

/**
 * What units and personnel cost in support points (SP). The operator can change all numbers. Prices are rounded up, and what
 * a player gets is rounded down.
 *
 * @param buying                the prices for units
 * @param hiring                the prices for personnel
 * @param healing               the prices for wounds
 * @param sellingPercent        what a player gets for a unit, in percent of its BV, or of the price for buying if that goes by tonnage; also the value of salvage
 * @param damagedSellingPercent the same for a unit with damage
 * @param reconfigurePercent    the price for another configuration of an Omni unit, in percent of its tonnage
 */
public record PriceRules(Buying buying, Hiring hiring, Healing healing, int sellingPercent, int damagedSellingPercent,
                         int reconfigurePercent) {
    /** The kinds of personnel. */
    public enum Crew {
        /** The pilot of a Mek. */
        MEK_PILOT,
        /** The pilot of a fighter. */
        FIGHTER_PILOT,
        /** The crew of a vehicle. */
        VEHICLE_CREW,
        /** The pilot of a ProtoMek. */
        PROTOMEK_PILOT,
        /** A squad or Point of battle armor. */
        BATTLE_ARMOR,
        /** A platoon of foot infantry. */
        FOOT_INFANTRY,
        /** A platoon of motorized infantry. */
        MOTORIZED_INFANTRY,
        /** A platoon of jump infantry. */
        JUMP_INFANTRY
    }

    /** The experience of new personnel. */
    public enum Experience {
        /** Less than average. */
        GREEN,
        /** Average. */
        REGULAR,
        /** Better than average. */
        VETERAN
    }

    /**
     * The prices for units.
     *
     * @param battleValuePercent  the price in percent of the BV; 0: by tonnage, with the other values
     * @param introductoryPercent the price of a unit with introductory technology, in percent of its tonnage
     * @param standardPercent     the price of other units, in percent of their tonnage
     * @param vehiclePercent      the price of vehicles, in percent of that for a Mek
     * @param suitPrice           the price for each suit of battle armor
     * @param protoMekPercent     the price of ProtoMeks, in percent of their tonnage
     * @param clanPercent         the price of Clan units, in percent of the normal one
     */
    public record Buying(int battleValuePercent, int introductoryPercent, int standardPercent, int vehiclePercent,
                         double suitPrice, int protoMekPercent, int clanPercent) {}

    /**
     * The prices for personnel.
     *
     * @param prices             the price for each kind
     * @param trooperPrice       what each trooper of battle armor costs in addition
     * @param experiencePercents the price by experience, in percent; a negative number if they cannot be hired
     * @param clanPercent        the price for Clan personnel, in percent, also for healing
     */
    public record Hiring(Map<Crew, Integer> prices, int trooperPrice, Map<Experience, Integer> experiencePercents,
                         int clanPercent) {
        /** Refuses missing prices, and copies the maps. */
        public Hiring {
            prices = Map.copyOf(prices);
            experiencePercents = Map.copyOf(experiencePercents);
            if ((prices.size() != Crew.values().length) || (experiencePercents.size() != Experience.values().length)) {
                throw new IllegalArgumentException("A price for personnel is missing");
            }
        }
    }

    /**
     * The prices for wounds.
     *
     * @param pilotWound     for each wound of a pilot
     * @param crewHit        for each hit on the commander or driver of a vehicle
     * @param trooper        for each trooper of infantry or battle armor
     * @param woundsPerMonth how many wounds of a pilot heal in a month
     */
    public record Healing(int pilotWound, int crewHit, int trooper, int woundsPerMonth) {}

    /**
     * A unit that is bought or sold.
     *
     * @param kind           the kind of unit
     * @param tonnage        its tonnage
     * @param suits          the number of suits, for battle armor
     * @param battleValue    its BV without the skill of a pilot
     * @param isClan         {@code true} if it has Clan technology
     * @param isIntroductory {@code true} if it only has introductory technology
     */
    public record Ware(UnitKind kind, double tonnage, int suits, int battleValue, boolean isClan,
                       boolean isIntroductory) {}

    /**
     * @param unit the unit
     *
     * @return the SP for buying it, without its pilot. Conventional infantry costs nothing if prices go by tonnage,
     *       because then only its personnel has a price.
     */
    public int getBuyingPrice(Ware unit) {
        return roundUp((buying.battleValuePercent() > 0)
                             ? (((double) unit.battleValue() * buying.battleValuePercent()) / 100)
                             : getPriceByTonnage(unit));
    }

    private double getPriceByTonnage(Ware unit) {
        int percent = unit.isIntroductory() ? buying.introductoryPercent() : buying.standardPercent();
        double mekPrice = (unit.tonnage() * percent) / 100;
        double price = switch (unit.kind()) {
            case MEK, LARGE_CRAFT -> mekPrice;
            case VEHICLE -> (mekPrice * buying.vehiclePercent()) / 100;
            case BATTLE_ARMOR -> buying.suitPrice() * unit.suits();
            case PROTOMEK -> (unit.tonnage() * buying.protoMekPercent()) / 100;
            case INFANTRY -> 0;
        };
        return unit.isClan() ? ((price * buying.clanPercent()) / 100) : price;
    }

    /** @return what a unit is worth when it is sold: its BV, or the price for buying it if prices go by tonnage */
    private int getValue(Ware unit) {
        return (buying.battleValuePercent() > 0) ? unit.battleValue() : getBuyingPrice(unit);
    }

    /**
     * @param unit       the unit
     * @param isRepaired {@code false} if it has damage
     *
     * @return the SP for selling it
     */
    public int getSellingPrice(Ware unit, boolean isRepaired) {
        int percent = isRepaired ? sellingPercent : damagedSellingPercent;
        return Math.toIntExact(((long) getValue(unit) * percent) / 100);
    }

    /**
     * @param unit    a unit that was salvaged; its damage does not matter
     * @param percent the salvage rights of the contract
     *
     * @return the SP that the player gets for it
     */
    public int getSalvageShare(Ware unit, int percent) {
        return Math.toIntExact(((long) getSellingPrice(unit, true) * percent) / 100);
    }

    /**
     * @param tonnage the tonnage of an Omni unit
     * @param isClan  {@code true} if it has Clan technology
     *
     * @return the SP for another configuration
     */
    public int getReconfigurePrice(double tonnage, boolean isClan) {
        double price = (tonnage * reconfigurePercent) / 100;
        return roundUp(isClan ? ((price * buying.clanPercent()) / 100) : price);
    }

    /**
     * @param crew       the kind of personnel
     * @param troopers   the number of troopers, for battle armor
     * @param experience the experience
     * @param isClan     {@code true} for personnel of the Clans
     *
     * @return the SP for hiring, or empty if nobody with this experience can be hired
     */
    public OptionalInt getHiringPrice(Crew crew, int troopers, Experience experience, boolean isClan) {
        int percent = hiring.experiencePercents().get(experience);
        if (percent < 0) {
            return OptionalInt.empty();
        }
        double price = hiring.prices().get(crew);
        if (crew == Crew.BATTLE_ARMOR) {
            price += (double) hiring.trooperPrice() * troopers;
        }
        return OptionalInt.of(roundUp((price * percent * getPersonnelPercent(isClan)) / 10_000));
    }

    /**
     * @param crew   the kind of personnel
     * @param wounds the wounds of a pilot, the hits of a vehicle crew, or the wounded and missing troopers
     * @param isClan {@code true} for personnel of the Clans
     *
     * @return the SP for healing all of them
     */
    public int getHealingPrice(Crew crew, int wounds, boolean isClan) {
        int price = switch (crew) {
            case MEK_PILOT, FIGHTER_PILOT, PROTOMEK_PILOT -> healing.pilotWound();
            case VEHICLE_CREW -> healing.crewHit();
            case BATTLE_ARMOR, FOOT_INFANTRY, MOTORIZED_INFANTRY, JUMP_INFANTRY -> healing.trooper();
        };
        return roundUp(((double) price * wounds * getPersonnelPercent(isClan)) / 100);
    }

    private int getPersonnelPercent(boolean isClan) {
        return isClan ? hiring.clanPercent() : 100;
    }

    /** Without the small number, the inexact result of a multiplication could cost a point more. */
    private static int roundUp(double price) {
        return Math.toIntExact((long) Math.ceil(price - 0.000001));
    }
}
