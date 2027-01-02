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
import java.util.ResourceBundle;

import jakarta.annotation.Nullable;
import mekwars.common.Unit;
import mekwars.common.campaign.pilot.Pilot;
import mekwars.common.chaos.PriceRules;
import mekwars.common.chaos.PriceRules.Crew;
import mekwars.common.util.unitdamage.UnitAssessment;
import mekwars.server.campaign.CampaignMain;
import mekwars.server.campaign.SPlayer;
import mekwars.server.campaign.SUnit;
import mekwars.server.campaign.contracts.ContractSupport;
import mekwars.server.campaign.pilot.SPilot;

/**
 * Heals the wounds of pilots for support points (SP). In such a campaign wounds always stay after a battle, and nobody heals
 * with time.
 */
public final class PilotCare {
    private static final ResourceBundle MESSAGES = ResourceBundle.getBundle("mekwars.server.campaign.chaos.PilotCare");

    private PilotCare() {}

    /** @return {@code true} if players pay for the healing of their pilots */
    public static boolean isEnabled() {
        return UnitTrade.isEnabled();
    }

    /** @return {@code true} if pilots keep their wounds after a battle */
    public static boolean areWoundsKept() {
        return isEnabled() || CampaignMain.campaignMain.getBooleanConfig("AllowPilotDamageToTransfer");
    }

    /** @return the number that stands for a wound in {@link Pilot#getHits()} */
    public static int getDamagePerWound() {
        return isEnabled() ? 1 : CampaignMain.campaignMain.getIntegerConfig("AmountOfDamagePerPilotHit");
    }

    /**
     * @param player  the player
     * @param pilotId the number of a pilot
     *
     * @return the pilot in a unit or in the barracks, or {@code null}
     */
    @Nullable
    public static SPilot findPilot(SPlayer player, int pilotId) {
        for (SUnit unit : player.getUnits()) {
            if (!unit.hasVacantPilot() && (unit.getPilot() instanceof SPilot pilot) && (pilot.getPilotId() == pilotId)) {
                return pilot;
            }
        }
        for (int unitType : PilotTraining.QUEUE_TYPES) {
            for (int weightClass = Unit.LIGHT; weightClass <= Unit.ASSAULT; weightClass++) {
                for (Pilot present : player.getPersonalPilotQueue().getPilotQueue(unitType, weightClass)) {
                    if ((present instanceof SPilot pilot) && (pilot.getPilotId() == pilotId)) {
                        return pilot;
                    }
                }
            }
        }
        return null;
    }

    /**
     * Heals one wound. If the price is higher than the player has agreed to, they only get a link with the right price.
     *
     * @param player       the player
     * @param pilot        a pilot of the player
     * @param highestPrice what the player agrees to pay, or a negative number to ask for the price
     */
    public static void heal(SPlayer player, SPilot pilot, int highestPrice) {
        if (!isEnabled()) {
            tell(player, "closed");
            return;
        }
        SUnit unit = player.getUnits().stream().filter(candidate -> candidate.getPilot() == pilot).findFirst().orElse(null);
        if ((unit != null) && isInUse(player, unit)) {
            tell(player, "inUse", pilot.getName());
            return;
        }
        if (pilot.getHits() <= 0) {
            tell(player, "healthy", pilot.getName());
            return;
        }
        CrewTerms terms = CrewTerms.find(player);
        PriceRules prices = terms.prices();
        String period = WarchestExchange.getPeriod(player);
        int limit = prices.healing().woundsPerMonth();
        if (pilot.getHealedWounds(period) >= limit) {
            tell(player, "limit", pilot.getName(), limit);
            return;
        }

        int price = ContractSupport.getHealingPrice(player, unit,
              prices.getHealingPrice(getCrew(pilot, unit), 1, terms.isClan()));
        if (price > highestPrice) {
            tell(player, "offer", pilot.getName(), pilot.getHits(), price,
                  String.join("#", "healpilot", "pilot", String.valueOf(pilot.getPilotId()), String.valueOf(price)));
            return;
        }
        if (!UnitTrade.canPay(player, price)) {
            return;
        }
        UnitTrade.pay(player, price);
        pilot.healWound(period);
        if (unit != null) {
            ContractSupport.noteService(player, unit);
        }
        player.setSave();
        update(player, unit);
        tell(player, "healed", pilot.getName(), price, pilot.getHits(), player.getSupportPoints());
    }

    private static boolean isInUse(SPlayer player, SUnit unit) {
        boolean isActive = (player.getDutyStatus() == SPlayer.STATUS_ACTIVE)
                                 && (player.getAmountOfTimesUnitExistsInArmies(unit.getId()) > 0);
        return isActive || player.isUnitInLockedArmy(unit.getId());
    }

    private static Crew getCrew(SPilot pilot, @Nullable SUnit unit) {
        return (unit == null) ? PilotMarket.findCrew(pilot.getUnitType()).orElse(Crew.MEK_PILOT)
                     : UnitAssessment.getCrew(unit.getEntity());
    }

    private static void update(SPlayer player, @Nullable SUnit unit) {
        String message = (unit == null) ? ("PL|PPQ|" + player.getPersonalPilotQueue().toClientText())
                               : ("PL|UU|" + unit.getId() + "|" + unit.toClientText());
        CampaignMain.campaignMain.toUser(message, player.getName(), false);
    }

    private static void tell(SPlayer player, String key, Object... arguments) {
        CampaignMain.campaignMain.toUser("AM:" + MessageFormat.format(MESSAGES.getString(key), arguments),
              player.getName(), true);
    }
}
