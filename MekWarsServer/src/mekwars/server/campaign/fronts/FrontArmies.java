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
package mekwars.server.campaign.fronts;

import java.util.Optional;

import megamek.common.equipment.WeaponType;
import megamek.common.units.Entity;
import mekwars.common.Unit;
import mekwars.common.campaign.fronts.Front;
import mekwars.common.campaign.fronts.FrontBattle;
import mekwars.common.campaign.fronts.FrontBattleRules;
import mekwars.common.campaign.fronts.FrontSide;
import mekwars.common.campaign.fronts.FrontTrack;
import mekwars.common.chaos.ForceAdvantage;
import mekwars.common.chaos.ForcePrice;
import mekwars.common.chaos.ForceRules;
import mekwars.common.chaos.ForceRules.Limit;
import mekwars.common.chaos.ForceRules.Price;
import mekwars.server.campaign.SArmy;
import mekwars.server.campaign.SUnit;

/** Calculates what armies for a battle on a front cost, and how much they may cost. */
final class FrontArmies {
    private FrontArmies() {}

    /**
     * @param army      an army
     * @param rules     the rules for forces
     * @param advantage the advantage of its side
     *
     * @return the price of its units with their pilots
     */
    static Price getPrice(SArmy army, ForceRules rules, ForceAdvantage advantage) {
        int steps = rules.getPilotSteps(advantage);
        int main = 0;
        int support = 0;
        int battleValue = 0;
        for (Unit member : army.getUnits()) {
            SUnit unit = (SUnit) member;
            int price = ForcePrice.getPrice(unit.getEntity(), unit.getBV(), steps);
            battleValue += unit.getBV();
            switch (unit.getType()) {
                case Unit.VEHICLE, Unit.INFANTRY, Unit.BATTLEARMOR -> support += price;
                default -> main += price;
            }
        }
        // what the army is worth in addition, for example for C3 and semi-guided ammunition
        return new Price(main + Math.max(0, army.getBV() - battleValue), support);
    }

    /**
     * Looks for units that the operator does not want in battles on fronts.
     *
     * @param army  an army
     * @param rules the rules for battles
     *
     * @return the key of the message for the player, or nothing if the army can have all of its units
     */
    static Optional<String> findForbidden(SArmy army, FrontBattleRules rules) {
        for (Unit member : army.getUnits()) {
            SUnit unit = (SUnit) member;
            if (!rules.hasAerospace() && (unit.getType() == Unit.AERO)) {
                return Optional.of("noAerospace");
            }
            if (!rules.hasArtillery() && hasArtillery(unit.getEntity())) {
                return Optional.of("noArtillery");
            }
        }
        return Optional.empty();
    }

    /** Artillery cannons do not count: they only fire at what is on the map. */
    private static boolean hasArtillery(Entity entity) {
        return entity.getWeaponList().stream().anyMatch(weapon -> weapon.getType().hasFlag(WeaponType.F_ARTILLERY));
    }

    /**
     * @param front  the front
     * @param battle the battle
     * @param forces the rules for forces from the beginning of the campaign
     * @param rules  the rules for battles
     *
     * @return the highest price for the side that chooses first. Nobody notes yet what a side has paid for its whole force,
     *       so the whole budget counts
     */
    static Limit getFirstLimit(Front front, FrontBattle battle, ForceRules forces, FrontBattleRules rules) {
        FrontTrack track = front.tracks().get(battle.track());
        FrontSide first = track.getFirst(battle.attacker());
        return forces.getBattleLimit(front.getAdvantage(first), forces.budget(), rules.getPercent(track));
    }

    /**
     * @param front      the front
     * @param battle     the battle
     * @param forces     the rules for forces from the beginning of the campaign
     * @param rules      the rules for battles
     * @param firstPrice the price of the army of the side that has chosen first
     *
     * @return the highest price for the other side
     */
    static Limit getSecondLimit(Front front, FrontBattle battle, ForceRules forces, FrontBattleRules rules,
          int firstPrice) {
        FrontTrack track = front.tracks().get(battle.track());
        FrontSide second = track.getFirst(battle.attacker()).getOpponent();
        return forces.getOpposingLimit(front.getAdvantage(second), firstPrice,
              getFirstLimit(front, battle, forces, rules), rules.getOpposingPercent(track));
    }
}
