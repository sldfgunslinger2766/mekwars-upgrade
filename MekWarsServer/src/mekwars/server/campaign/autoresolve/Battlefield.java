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

package mekwars.server.campaign.autoresolve;

import megamek.common.units.Entity;
import mekwars.common.GameInterface;

/**
 * The state of a battle that the server resolves without MegaMek: the units of both sides, the distances between them,
 * and who has won.
 */
public class Battlefield implements GameInterface {

    private java.util.Hashtable<VirtualUnit, java.util.Hashtable<VirtualUnit, Integer>> distance = new java.util.Hashtable<VirtualUnit, java.util.Hashtable<VirtualUnit, Integer>>();
    private java.util.List<VirtualUnit> attackers;
    private java.util.List<VirtualUnit> defenders;
    private java.util.List<VirtualUnit> allUnits;
    private BattleReport battleReport;

    private int startingBVAttacker = 0;
    private int startingBVDefender = 0;

    private java.util.List<String> winners = new java.util.ArrayList<String>();

    public Battlefield(java.util.List<VirtualUnit> attackers, java.util.List<VirtualUnit> defenders,
          BattleReport battleReport) {
        this.attackers = attackers;
        for (VirtualUnit unit : attackers) {
            startingBVAttacker += unit.getUnit().getBV();
        }
        this.defenders = defenders;
        for (VirtualUnit unit : defenders) {
            startingBVDefender += unit.getUnit().getBV();
        }
        this.battleReport = battleReport;
        allUnits = new java.util.ArrayList<VirtualUnit>();
        allUnits.addAll(attackers);
        allUnits.addAll(defenders);
    }

    public int getDistance(VirtualUnit a, VirtualUnit b) {
        return distance.get(a).get(b);
    }

    public void setDistance(VirtualUnit a, VirtualUnit b, int newDistance) {
        //Do it in both ways, so we don't have to care..
        fillDistance(a, b, newDistance);
        fillDistance(b, a, newDistance);
    }

    private void fillDistance(VirtualUnit a, VirtualUnit b, int newDistance) {
        java.util.Hashtable<VirtualUnit, Integer> dist = distance.get(a);
        if (dist == null) {
            dist = new java.util.Hashtable<VirtualUnit, Integer>();
            distance.put(a, dist);
        }
        dist.put(b, newDistance);
    }

    public java.util.List<VirtualUnit> getAttackers() {
        return attackers;
    }

    public java.util.List<VirtualUnit> getDefenders() {
        return defenders;
    }

    public BattleReport getBattleReport() {
        return battleReport;
    }

    @Override
    public java.util.List<String> getWinners() {
        return winners;
    }

    @Override
    public boolean hasWinner() {
        return true; //For now there is no draw..
    }

    @Override
    public java.util.Enumeration<Entity> getDevastatedEntities() {
        //For now there is no way to retreat
        return new java.util.Vector<Entity>().elements();
    }

    @Override
    public java.util.Enumeration<Entity> getGraveyardEntities() {
        //For now there is no way to retreat
        return new java.util.Vector<Entity>().elements();
    }

    @Override
    public java.util.Iterator<Entity> getEntities() {
        java.util.Vector<Entity> result = new java.util.Vector<Entity>();
        for (VirtualUnit unit : getAllUnits()) {
            result.add(unit.getUnit().getEntity());
        }
        return result.iterator();
    }

    public java.util.List<VirtualUnit> getAllUnits() {
        return allUnits;
    }

    @Override
    public java.util.Enumeration<Entity> getRetreatedEntities() {
        //For now there is no way to retreat
        return new java.util.Vector<Entity>().elements();
    }

    protected void addWinner(String winnerName) {
        winners.add(winnerName);
    }

    public int getStartingBVAttacker() {
        return startingBVAttacker;
    }

    public void setStartingBVAttacker(int startingBVAttacker) {
        this.startingBVAttacker = startingBVAttacker;
    }

    public int getStartingBVDefender() {
        return startingBVDefender;
    }

    public void setStartingBVDefender(int startingBVDefender) {
        this.startingBVDefender = startingBVDefender;
    }


}
