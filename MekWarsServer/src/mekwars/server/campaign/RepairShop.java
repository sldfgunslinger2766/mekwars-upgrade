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

package mekwars.server.campaign;

import java.text.MessageFormat;
import java.time.Duration;
import java.util.List;
import java.util.Optional;
import java.util.OptionalInt;
import java.util.ResourceBundle;

import megamek.common.equipment.AmmoMounted;
import megamek.common.equipment.AmmoType;
import megamek.common.units.Entity;
import mekwars.common.Unit;
import mekwars.common.chaos.ChaosRules;
import mekwars.common.chaos.RepairWait;
import mekwars.common.util.MunitionUtils;
import mekwars.common.util.unitdamage.LocationDamageHandler;
import mekwars.common.util.unitdamage.RepairOffer;
import mekwars.common.util.unitdamage.UnitAssessment;
import mekwars.common.util.unitdamage.UnitRestorer;
import mekwars.server.campaign.chaos.BattlePoints;
import mekwars.server.campaign.contracts.ContractSupport;
import mekwars.server.campaign.months.CampaignMonths;

/**
 * Repairs and rearms units for support points (SP). This is the system of repairs of the Chaos Campaign: no technicians, bays,
 * rolls or waiting. A campaign has it if its rules for repairs are not those of MekWars, see {@link ChaosRules#hasRepairShop}.
 */
public final class RepairShop {
    private static final ResourceBundle MESSAGES = ResourceBundle.getBundle("mekwars.server.campaign.RepairShop");

    /** What a player can order. */
    public enum Service {
        /** Repairs everything. */
        REPAIR("repair"),
        /** Repairs only the armor. */
        ARMOR("armor"),
        /** Fills the ammunition bins. */
        REARM("rearm");

        private final String key;

        Service(String key) {
            this.key = key;
        }

        /**
         * @param key the word in the command
         *
         * @return the service
         *
         * @throws IllegalArgumentException if there is none with this word
         */
        public static Service find(String key) {
            for (Service service : values()) {
                if (service.isCalled(key)) {
                    return service;
                }
            }
            throw new IllegalArgumentException("Unknown service: " + key);
        }

        /**
         * @param word a word in a command
         *
         * @return {@code true} if it means this service
         */
        public boolean isCalled(String word) {
            return key.equalsIgnoreCase(word.trim());
        }

        private boolean isWaiting(RepairOffer offer) {
            return switch (this) {
                case REPAIR -> offer.isWaitingAfterRepair();
                case ARMOR -> offer.isWaitingAfterArmor();
                case REARM -> false;
            };
        }

        private OptionalInt getPrice(RepairOffer offer) {
            return switch (this) {
                case REPAIR -> offer.repair();
                case ARMOR -> offer.armor();
                case REARM -> offer.rearm();
            };
        }
    }

    private RepairShop() {}

    /**
     * Carries out the order of a player. If the price is higher than the player has agreed to, they only get a link with the
     * right price.
     *
     * @param player       the player
     * @param unit         a unit of the player
     * @param service      what to do
     * @param highestPrice what the player agrees to pay, or a negative number to ask for the price
     */
    public static void order(SPlayer player, SUnit unit, Service service, int highestPrice) {
        if (!isPossible(player, unit)) {
            return;
        }
        if ((service != Service.REARM) && BattlePoints.isRepairForbidden(player)) {
            tell(player, "debt");
            return;
        }
        Entity entity = unit.getEntity();
        RepairOffer offer = RepairOffer.find(entity, getRules(), ammo -> isAvailable(player, ammo),
              CampaignMonths.getPauseRepairTime(player)).orElseThrow();
        OptionalInt offered = service.getPrice(offer);
        if (offered.isEmpty()) {
            tell(player, service.key + ".nothing", getName(unit));
            return;
        }

        int price = ContractSupport.getPrice(player, unit, offered.getAsInt());
        if (price > highestPrice) {
            String command = String.join("#", "repairshop", service.key, String.valueOf(unit.getId()),
                  String.valueOf(price));
            tell(player, service.key + ".offer", getName(unit), price, command);
            if (service.isWaiting(offer)) {
                tell(player, "wouldWait", getName(unit));
            }
            return;
        }
        if (price > player.getSupportPoints()) {
            tell(player, "tooExpensive", price, player.getSupportPoints());
            return;
        }

        switch (service) {
            case REPAIR -> UnitRestorer.repairAll(entity);
            case ARMOR -> UnitRestorer.repairArmor(entity);
            case REARM -> UnitRestorer.rearm(entity, ammo -> isAvailable(player, ammo));
        }
        if (price > 0) {
            player.addSupportPoints(-price);
        }
        ContractSupport.noteService(player, unit);
        if (service.isWaiting(offer)) {
            beginWait(unit);
        }
        update(player, unit);
        tell(player, service.key + ".done", getName(unit), price, player.getSupportPoints());
        if (unit.isWaiting()) {
            tell(player, "waits", getName(unit));
        }
    }

    /**
     * Puts another kind of ammunition into a bin. This is free, but the bin is empty until the unit is rearmed.
     *
     * @param player the player
     * @param unit   a unit of the player
     * @param bin    the bin
     * @param ammo   the new kind of ammunition
     */
    public static void changeLoad(SPlayer player, SUnit unit, AmmoMounted bin, AmmoType ammo) {
        if (!isPossible(player, unit)) {
            return;
        }
        if (!isAvailable(player, ammo)) {
            tell(player, "notAvailable", ammo.getName());
            return;
        }
        if (!bin.getType().getInternalName().equals(ammo.getInternalName())) {
            bin.changeAmmoType(ammo);
            bin.setShotsLeft(0);
            update(player, unit);
            tell(player, "loadChanged", getName(unit), ammo.getName());
        }
        order(player, unit, Service.REARM, -1);
    }

    private static void beginWait(SUnit unit) {
        int hours = getRules().getRepairWaitHours();
        unit.setWaitsUntil((hours > 0) ? (System.currentTimeMillis() + Duration.ofHours(hours).toMillis())
                                 : Long.MAX_VALUE);
    }

    /**
     * Lets a unit that a player buys miss the next battle, if the operator wants that. Call this before the player gets it.
     *
     * @param unit the unit
     */
    public static void receivePurchase(SUnit unit) {
        if (CampaignMain.campaignMain.isUsingRepairShop() && getRules().isNewUnitWaiting()) {
            beginWait(unit);
        }
    }

    /**
     * Ends the wait of all units of a player, who had a battle or sat out.
     *
     * @param player the player
     */
    public static void endWaits(SPlayer player) {
        endWaits(player, false);
    }

    /**
     * Ends the waits of a player whose month is over without the next battle: they only count in the same month. If the
     * operator wants that repaired units also wait in the next month, the waits stay, or players could avoid them.
     *
     * @param player the player, who was between two battles of a month
     */
    public static void endWaitsOfPause(SPlayer player) {
        boolean isOnlyForMonth = getRules().getRepairs().filter(rules -> rules.repairWait() == RepairWait.NONE).isPresent();
        if (isOnlyForMonth) {
            endWaits(player);
        }
    }

    /**
     * Ends the wait of the units that have waited for the longest possible time. Their armies can fight again only after this,
     * because the operations of an army are not checked all the time.
     *
     * @param player the player
     */
    public static void endExpiredWaits(SPlayer player) {
        endWaits(player, true);
    }

    private static void endWaits(SPlayer player, boolean isOnlyExpired) {
        if (!CampaignMain.campaignMain.isUsingRepairShop()) {
            return;
        }
        for (SUnit unit : List.copyOf(player.getUnits())) {
            if ((unit.getWaitsUntil() > 0) && !(isOnlyExpired && unit.isWaiting())) {
                unit.setWaitsUntil(0);
                update(player, unit);
            }
        }
    }

    /**
     * @param army an army
     *
     * @return the reason for its player if a unit in it is not ready for battle; always empty without a Repair Shop
     */
    public static Optional<String> getRefusal(SArmy army) {
        if (!CampaignMain.campaignMain.isUsingRepairShop()) {
            return Optional.empty();
        }
        for (Unit member : army.getUnits()) {
            SUnit unit = (SUnit) member;
            if (UnitAssessment.isInoperable(unit.getEntity())) {
                return Optional.of(getText("inoperable", getName(unit)));
            }
            if (unit.isWaiting()) {
                return Optional.of(getText("waits", getName(unit)));
            }
        }
        return Optional.empty();
    }

    private static boolean isPossible(SPlayer player, SUnit unit) {
        if (!CampaignMain.campaignMain.isUsingRepairShop()) {
            tell(player, "closed");
            return false;
        }
        int unitId = unit.getId();
        boolean isActive = (player.getDutyStatus() == SPlayer.STATUS_ACTIVE)
                                 && (player.getAmountOfTimesUnitExistsInArmies(unitId) > 0);
        if (isActive || player.isUnitInLockedArmy(unitId)) {
            tell(player, "inUse", getName(unit));
            return false;
        }
        if (unit.getStatus() == Unit.STATUS_FOR_SALE) {
            tell(player, "forSale", getName(unit));
            return false;
        }
        return true;
    }

    private static boolean isAvailable(SPlayer player, AmmoType ammo) {
        CampaignMain campaign = CampaignMain.campaignMain;
        return (campaign.getAmmoCost(ammo.getInternalName()) >= 0)
                     && !MunitionUtils.isBanned(campaign.getServerBannedAmmo(), ammo)
                     && !MunitionUtils.isBanned(player.getMyHouse().getBannedAmmo(), ammo);
    }

    private static void update(SPlayer player, SUnit unit) {
        player.setSave();
        // this calculates the battle value again, which the armies need
        String text = unit.toClientText();
        player.checkAndUpdateArmies(unit);
        CampaignMain.campaignMain.toUser("PL|UU|" + unit.getId() + "|" + text, player.getName(), false);
    }

    /**
     * Removes the damage that the repairs of the campaign cannot repair from what a battle or a file tells about a unit.
     * Simple and advanced repairs only know Meks and vehicles, and only their armor, structure and critical slots.
     *
     * @param isMekOrVehicle {@code true} for a Mek or vehicle
     * @param damage         the damage as the handlers in {@code mekwars.common.util.unitdamage} write it
     *
     * @return the damage that the unit keeps, empty if none
     */
    public static String getKeptDamage(boolean isMekOrVehicle, String damage) {
        CampaignMain campaign = CampaignMain.campaignMain;
        if (campaign.isUsingRepairShop()) {
            return damage;
        }
        return (isMekOrVehicle && campaign.isKeepingDamage()) ? LocationDamageHandler.withoutSystems(damage) : "";
    }

    private static ChaosRules getRules() {
        return new ChaosRules(CampaignMain.campaignMain::getConfig);
    }

    private static String getName(SUnit unit) {
        return unit.getModelName() + " (#" + unit.getId() + ")";
    }

    private static void tell(SPlayer player, String key, Object... arguments) {
        CampaignMain.campaignMain.toUser("AM:" + getText(key, arguments), player.getName(), true);
    }

    private static String getText(String key, Object... arguments) {
        return MessageFormat.format(MESSAGES.getString(key), arguments);
    }
}
