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

package mekwars.common.util.unitdamage;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.StringTokenizer;

import megamek.codeUtilities.MathUtility;
import megamek.common.bays.Bay;
import megamek.common.equipment.DockingCollar;
import megamek.common.equipment.Mounted;
import megamek.common.units.Aero;
import megamek.common.units.Dropship;
import megamek.common.units.Entity;
import megamek.common.units.Jumpship;
import megamek.common.units.Mek;
import megamek.common.units.ProtoMek;
import megamek.common.units.Tank;

/**
 * The damage of a unit that is neither in its armor or structure nor in a critical slot: hits on the systems of fighters
 * and vehicles, and destroyed equipment. MegaMek keeps it in fields of its own for each type of unit. Meks have none,
 * because critical slots hold all of it.
 * <p>
 * Hits on the crew of a vehicle are not in here, because the crew is healed and not repaired. The lock of a second turret is
 * missing, too: MegaMek has no way to remove it.
 */
final class SystemDamage {
    private static final String DELIMITER = "%";

    private static final String STRUCTURAL_INTEGRITY = "SI";
    private static final String SENSORS = "SENSORS";
    private static final String FIRE_CONTROL = "FCS";
    private static final String ENGINE = "ENGINE";
    private static final String AVIONICS = "AVIONICS";
    private static final String COMBAT_CENTER = "CIC";
    private static final String FUEL_TANK = "FUEL";
    private static final String LANDING_GEAR = "GEAR";
    private static final String LIFE_SUPPORT = "LIFE";
    private static final String LEFT_THRUSTER = "LEFT";
    private static final String RIGHT_THRUSTER = "RIGHT";
    private static final String HEAT_SINKS = "SINKS";
    private static final String DOCKING_COLLAR = "COLLAR";
    private static final String DRIVE_BOOM = "BOOM";
    private static final String MOTIVE_DAMAGE = "MOTIVE";
    private static final String MOTIVE_PENALTY = "PENALTY";
    private static final String MOTIVE_MINOR = "MINOR";
    private static final String MOTIVE_MODERATE = "MODERATE";
    private static final String MOTIVE_HEAVY = "HEAVY";
    private static final String IMMOBILE = "IMMOBILE";
    private static final String STABILIZERS = "STABILIZERS";
    private static final String TURRET = "TURRET";
    private static final String WINGS = "WINGS";
    /** The start of the key of a piece of equipment; its place in the list of equipment follows. */
    private static final String EQUIPMENT = "E";
    /** The start of the keys of docking collars, of bays with lost doors, and of grav decks. */
    private static final String COLLAR = "D";
    private static final String BAY_DOORS = "B";
    private static final String GRAV_DECK = "G";
    private static final String JUMP_DRIVE = "KF";
    private static final String HELIUM_TANK = "HELIUM";
    private static final String DRIVE_COIL = "COIL";
    private static final String FIELD_INITIATOR = "INITIATOR";
    private static final String CHARGING_SYSTEM = "CHARGER";
    private static final String DRIVE_CONTROLLER = "CONTROLLER";
    private static final String FUSION_BATTERY = "BATTERY";
    private static final String SAIL = "SAIL";

    private SystemDamage() {}

    /**
     * @param unit a unit
     *
     * @return its hits by their keys, without the systems that are whole
     */
    static Map<String, Integer> get(Entity unit) {
        Map<String, Integer> hits = new LinkedHashMap<>();
        switch (unit) {
            case Mek ignored -> {
                return hits;
            }
            case Aero aero -> addHits(aero, hits);
            case Tank tank -> addHits(tank, hits);
            case ProtoMek protoMek -> {
                add(hits, ENGINE, protoMek.isEngineHit());
                add(hits, WINGS, protoMek.getWingHits());
            }
            default -> {}
        }

        List<Mounted<?>> equipment = unit.getEquipment();
        for (int index = 0; index < equipment.size(); index++) {
            add(hits, EQUIPMENT + index, isDestroyed(equipment.get(index)));
        }
        return hits;
    }

    /**
     * @param mounted a piece of equipment
     *
     * @return {@code true} if it must be repaired; equipment that only has no power is whole
     */
    static boolean isDestroyed(Mounted<?> mounted) {
        return mounted.isHit() || mounted.isDestroyed() || mounted.isMissing();
    }

    private static void addHits(Aero aero, Map<String, Integer> hits) {
        if (aero.getSI() != aero.getOSI()) {
            hits.put(STRUCTURAL_INTEGRITY, Math.max(aero.getSI(), 0));
        }
        add(hits, SENSORS, aero.getSensorHits());
        add(hits, FIRE_CONTROL, aero.getFCSHits());
        add(hits, ENGINE, aero.getEngineHits());
        add(hits, AVIONICS, aero.getAvionicsHits());
        add(hits, COMBAT_CENTER, aero.getCICHits());
        add(hits, FUEL_TANK, aero.fuelTankHit());
        add(hits, LANDING_GEAR, aero.isGearHit());
        add(hits, LIFE_SUPPORT, !aero.hasLifeSupport());
        add(hits, LEFT_THRUSTER, aero.getLeftThrustHits());
        add(hits, RIGHT_THRUSTER, aero.getRightThrustHits());
        add(hits, HEAT_SINKS, aero.getHeatSinkHits());
        add(hits, WINGS, aero.areWingsHit());
        if (aero instanceof Dropship dropship) {
            add(hits, DOCKING_COLLAR, dropship.isDockCollarDamaged());
            add(hits, DRIVE_BOOM, dropship.isKFBoomDamaged());
        }
        List<DockingCollar> collars = aero.getDockingCollars();
        for (int index = 0; index < collars.size(); index++) {
            add(hits, COLLAR + index, collars.get(index).isDamaged());
        }
        List<Bay> bays = aero.getTransportBays();
        for (int index = 0; index < bays.size(); index++) {
            add(hits, BAY_DOORS + index, bays.get(index).getDoors() - bays.get(index).getCurrentDoors());
        }
        if (aero instanceof Jumpship jumpship) {
            addJumpHits(jumpship, hits);
        }
    }

    /** JumpShips, WarShips and space stations. */
    private static void addJumpHits(Jumpship ship, Map<String, Integer> hits) {
        if (ship.getKFIntegrity() != ship.getOKFIntegrity()) {
            hits.put(JUMP_DRIVE, Math.max(ship.getKFIntegrity(), 0));
        }
        if (ship.getSailIntegrity() != ship.getOSailIntegrity()) {
            hits.put(SAIL, Math.max(ship.getSailIntegrity(), 0));
        }
        add(hits, HELIUM_TANK, ship.getKFHeliumTankHit());
        add(hits, DRIVE_COIL, ship.getKFDriveCoilHit());
        add(hits, FIELD_INITIATOR, ship.getKFFieldInitiatorHit());
        add(hits, CHARGING_SYSTEM, ship.getKFChargingSystemHit());
        add(hits, DRIVE_CONTROLLER, ship.getKFDriveControllerHit());
        add(hits, FUSION_BATTERY, ship.getLFBatteryHit());
        for (int deck = 0; deck < ship.getTotalGravDeck(); deck++) {
            add(hits, GRAV_DECK + deck, ship.getGravDeckDamageFlag(deck));
        }
    }

    private static void addHits(Tank tank, Map<String, Integer> hits) {
        add(hits, ENGINE, tank.isEngineHit());
        add(hits, SENSORS, tank.getSensorHits());
        add(hits, MOTIVE_MINOR, tank.hasMinorMovementDamage());
        add(hits, MOTIVE_MODERATE, tank.hasModerateMovementDamage());
        add(hits, MOTIVE_HEAVY, tank.hasHeavyMovementDamage());
        add(hits, MOTIVE_DAMAGE, tank.getMotiveDamage());
        add(hits, MOTIVE_PENALTY, tank.getMotivePenalty());
        add(hits, IMMOBILE, tank.isMovementHit());
        add(hits, TURRET, !tank.hasNoTurret() && tank.isTurretLocked(tank.getLocTurret()));
        int stabilizers = 0;
        for (int location = 0; location < tank.locations(); location++) {
            if (tank.isStabiliserHit(location)) {
                stabilizers |= 1 << location;
            }
        }
        add(hits, STABILIZERS, stabilizers);
    }

    private static void add(Map<String, Integer> hits, String key, int count) {
        if (count > 0) {
            hits.put(key, count);
        }
    }

    private static void add(Map<String, Integer> hits, String key, boolean isHit) {
        add(hits, key, isHit ? 1 : 0);
    }

    /**
     * @param unit a unit
     *
     * @return its hits as a part of the text that the handlers write; empty if there are none
     */
    static String toText(Entity unit) {
        StringBuilder text = new StringBuilder();
        get(unit).forEach((key, count) -> text.append(key).append(DELIMITER).append(count).append(DELIMITER));
        return text.toString();
    }

    /**
     * Gives a unit without such damage the hits of a text.
     *
     * @param unit the unit
     * @param text what {@link #toText} has written
     */
    static void apply(Entity unit, String text) {
        StringTokenizer tokens = new StringTokenizer(text, DELIMITER);
        Map<String, Integer> hits = new LinkedHashMap<>();
        while (tokens.countTokens() > 1) {
            hits.put(tokens.nextToken(), MathUtility.parseInt(tokens.nextToken(), 0));
        }
        hits.forEach((key, count) -> applyToEquipment(unit, key));

        switch (unit) {
            case Aero aero -> apply(aero, hits);
            case Tank tank -> apply(tank, hits);
            case ProtoMek protoMek -> {
                protoMek.setEngineHit(hits.containsKey(ENGINE));
                protoMek.setWingHits(hits.getOrDefault(WINGS, 0));
            }
            default -> {}
        }
    }

    private static void applyToEquipment(Entity unit, String key) {
        if (!key.startsWith(EQUIPMENT)) {
            return;
        }
        int index = MathUtility.parseInt(key.substring(EQUIPMENT.length()), -1);
        // MegaMek can change a unit, so that it has less equipment than before
        if ((index >= 0) && (index < unit.getEquipment().size())) {
            Mounted<?> mounted = unit.getEquipment().get(index);
            mounted.setShotsLeft(0);
            mounted.setDestroyed(true);
        }
    }

    private static void apply(Aero aero, Map<String, Integer> hits) {
        aero.setSI(hits.getOrDefault(STRUCTURAL_INTEGRITY, aero.getOSI()));
        aero.setSensorHits(hits.getOrDefault(SENSORS, 0));
        aero.setFCSHits(hits.getOrDefault(FIRE_CONTROL, 0));
        aero.setEngineHits(hits.getOrDefault(ENGINE, 0));
        aero.setAvionicsHits(hits.getOrDefault(AVIONICS, 0));
        aero.setCICHits(hits.getOrDefault(COMBAT_CENTER, 0));
        aero.setFuelTankHit(hits.containsKey(FUEL_TANK));
        aero.setGearHit(hits.containsKey(LANDING_GEAR));
        aero.setLifeSupport(!hits.containsKey(LIFE_SUPPORT));
        aero.setLeftThrustHits(hits.getOrDefault(LEFT_THRUSTER, 0));
        aero.setRightThrustHits(hits.getOrDefault(RIGHT_THRUSTER, 0));
        aero.setHeatSinks(aero.getOHeatSinks() - hits.getOrDefault(HEAT_SINKS, 0));
        if (aero instanceof Dropship dropship) {
            dropship.setDamageDockCollar(hits.containsKey(DOCKING_COLLAR));
            dropship.setDamageKFBoom(hits.containsKey(DRIVE_BOOM));
        }
        aero.setWingsHit(hits.containsKey(WINGS));
        List<DockingCollar> collars = aero.getDockingCollars();
        for (int index = 0; index < collars.size(); index++) {
            collars.get(index).setDamaged(hits.containsKey(COLLAR + index));
        }
        List<Bay> bays = aero.getTransportBays();
        for (int index = 0; index < bays.size(); index++) {
            Bay bay = bays.get(index);
            bay.setCurrentDoors(Math.max(bay.getDoors() - hits.getOrDefault(BAY_DOORS + index, 0), 0));
        }
        if (aero instanceof Jumpship jumpship) {
            applyJumpHits(jumpship, hits);
        }
    }

    private static void applyJumpHits(Jumpship ship, Map<String, Integer> hits) {
        ship.setKFIntegrity(hits.getOrDefault(JUMP_DRIVE, ship.getOKFIntegrity()));
        ship.setSailIntegrity(hits.getOrDefault(SAIL, ship.getOSailIntegrity()));
        ship.setKFHeliumTankHit(hits.containsKey(HELIUM_TANK));
        ship.setKFDriveCoilHit(hits.containsKey(DRIVE_COIL));
        ship.setKFFieldInitiatorHit(hits.containsKey(FIELD_INITIATOR));
        ship.setKFChargingSystemHit(hits.containsKey(CHARGING_SYSTEM));
        ship.setKFDriveControllerHit(hits.containsKey(DRIVE_CONTROLLER));
        ship.setLFBatteryHit(hits.containsKey(FUSION_BATTERY));
        for (int deck = 0; deck < ship.getTotalGravDeck(); deck++) {
            ship.setGravDeckDamageFlag(deck, hits.getOrDefault(GRAV_DECK + deck, 0));
        }
    }

    private static void apply(Tank tank, Map<String, Integer> hits) {
        tank.setSensorHits(hits.getOrDefault(SENSORS, 0));
        for (int location = 0; location < tank.locations(); location++) {
            if ((hits.getOrDefault(STABILIZERS, 0) & (1 << location)) != 0) {
                tank.setStabiliserHit(location);
            } else {
                tank.clearStabiliserHit(location);
            }
        }

        tank.engineFix();
        tank.unjamTurret(tank.getLocTurret());
        tank.resetMovementDamage();
        if (hits.containsKey(ENGINE)) {
            tank.engineHit();
        }
        if (hits.containsKey(TURRET)) {
            tank.lockTurret(tank.getLocTurret());
        }
        // these only set their marks here: the numbers that they change are replaced below
        List<String> levels = List.of(MOTIVE_MINOR, MOTIVE_MODERATE, MOTIVE_HEAVY);
        for (int level = 1; level <= levels.size(); level++) {
            if (hits.containsKey(levels.get(level - 1))) {
                tank.addMovementDamage(level);
            }
        }
        tank.setMotiveDamage(hits.getOrDefault(MOTIVE_DAMAGE, 0));
        tank.setMotivePenalty(hits.getOrDefault(MOTIVE_PENALTY, 0));
        if (hits.containsKey(IMMOBILE)) {
            tank.immobilize();
        }
        tank.applyMovementDamage();
    }

    /**
     * Repairs all systems of a unit. Its equipment stays as it is.
     *
     * @param unit the unit
     */
    static void repair(Entity unit) {
        apply(unit, "");
        if (unit instanceof Aero aero) {
            aero.setEnginesLostRound(Integer.MAX_VALUE);
        }
    }
}
