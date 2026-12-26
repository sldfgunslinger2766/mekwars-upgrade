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

package mekwars.server.campaign.bot;

import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import java.util.function.Predicate;
import java.util.function.Supplier;
import java.util.function.ToIntFunction;

import jakarta.annotation.Nullable;
import megamek.logging.MMLogger;
import mekwars.common.Unit;
import mekwars.common.campaign.operations.Operation;
import mekwars.server.campaign.BuildTable;
import mekwars.server.campaign.CampaignMain;
import mekwars.server.campaign.SArmy;
import mekwars.server.campaign.SHouse;
import mekwars.server.campaign.SPlayer;
import mekwars.server.campaign.SUnit;
import mekwars.server.campaign.pilot.SPilot;

/**
 * Puts the armies of the bot players together, from the units that the factories of their faction build.
 */
class GarrisonGenerator {
    private static final MMLogger LOGGER = MMLogger.create(GarrisonGenerator.class);

    /** The number of armies that are tried. The best one is used if none has the right battle value. */
    private static final int ROUNDS = 50;
    /** An army is complete when this many units in a row did not fit */
    private static final int MISSES = 25;
    private static final int MAXIMUM_UNITS = 24;

    private final BotSettings settings;
    private final Random random;

    GarrisonGenerator(BotSettings settings, Random random) {
        this.settings = settings;
        this.random = random;
    }

    /**
     * Gives a bot player an army for a battle.
     *
     * @param bot         the bot player, without units
     * @param operation   the kind of the attack, which limits the army
     * @param battleValue the battle value of the attacking army
     * @param isValid     checks an army against the limits of the operation
     *
     * @return the army, or {@code null} if the faction has no units that may defend
     */
    @Nullable SArmy createArmy(SPlayer bot, Operation operation, int battleValue, Predicate<SArmy> isValid) {
        List<Integer> types = settings.getUnitTypes();
        types.removeIf(type -> !isAllowed(operation, type));
        if (types.isEmpty()) {
            LOGGER.warn("No type in the setting BotUnitTypes may defend against {}. Change that setting, or the "
                              + "operation.", operation.getName());
            return null;
        }

        int target = settings.getGarrisonBattleValue(battleValue);
        int tolerance = settings.getTolerance(target);
        SArmy best = null;
        int bestDifference = Integer.MAX_VALUE;
        for (int round = 0; (round < ROUNDS) && (bestDifference > tolerance); round++) {
            List<SUnit> units = select(() -> drawUnit(bot.getMyHouse(), types),
                  SUnit::getBV,
                  target,
                  tolerance,
                  MAXIMUM_UNITS);
            SArmy army = new SArmy(0, bot.getName());
            units.forEach(army::addUnit);
            int difference = Math.abs(army.getOperationsBV(null) - target);
            if (!units.isEmpty() && (difference < bestDifference) && isValid.test(army)) {
                best = army;
                bestDifference = difference;
            }
        }
        if (best == null) {
            return null;
        }

        best.setName(BotMessages.get("army"));
        for (Unit unit : best.getUnits()) {
            // only now, because the numbers of all other units that were drawn would be lost
            unit.setId(CampaignMain.campaignMain.getAndUpdateCurrentUnitID());
            bot.addUnit((SUnit) unit, true, false);
        }
        bot.getArmies().add(best);
        return best;
    }

    /**
     * Draws things until their values add up to a target.
     *
     * @param draw      returns another thing, or {@code null} if there was none this time
     * @param value     returns the value of a thing
     * @param target    the sum that the values should have
     * @param tolerance how far the sum may be above the target, or below it to be good enough
     * @param maximum   the highest number of things
     * @param <T>       the type of the things
     *
     * @return the things, which can have a sum below the target if nothing else fitted
     */
    static <T> List<T> select(Supplier<T> draw, ToIntFunction<T> value, int target, int tolerance, int maximum) {
        List<T> selection = new ArrayList<>();
        int sum = 0;
        int misses = 0;
        while ((sum < (target - tolerance)) && (selection.size() < maximum) && (misses < MISSES)) {
            T candidate = draw.get();
            int candidateValue = (candidate == null) ? 0 : value.applyAsInt(candidate);
            if ((candidateValue > 0) && ((sum + candidateValue) <= (target + tolerance))) {
                selection.add(candidate);
                sum += candidateValue;
                misses = 0;
            } else {
                misses++;
            }
        }
        return selection;
    }

    private static boolean isAllowed(Operation operation, int type) {
        return switch (type) {
            case Unit.MEK -> operation.getBooleanValue("DefenderAllowedMeks");
            case Unit.VEHICLE -> operation.getBooleanValue("DefenderAllowedVehs");
            case Unit.AERO -> operation.getBooleanValue("DefenderAllowedAeros");
            default -> operation.getBooleanValue("DefenderAllowedInf");
        };
    }

    private @Nullable SUnit drawUnit(SHouse house, List<Integer> types) {
        int type = types.get(random.nextInt(types.size()));
        int weightClass = random.nextInt(Unit.ASSAULT + 1);
        String fileName = BuildTable.getUnitFilename(house.getName(),
              Unit.getWeightClassDesc(weightClass),
              type,
              BuildTable.STANDARD);
        // a missing table has the error unit, and a unit list would need several units at once
        boolean isUnit = !BuildTable.isErrorUnit(fileName) && !fileName.toLowerCase().trim().endsWith(".mul");
        if (!isUnit) {
            return null;
        }
        SUnit unit = new SUnit(0, BotMessages.get("producer"), fileName);
        unit.setWeightClass(weightClass);
        String pilotName = SPilot.getRandomPilotName(random, house.getAbbreviation());
        SPilot pilot = new SPilot(pilotName, settings.getGunnery(), settings.getPiloting());
        pilot.setCurrentFaction(house.getName());
        unit.setPilot(pilot);
        return unit;
    }
}
