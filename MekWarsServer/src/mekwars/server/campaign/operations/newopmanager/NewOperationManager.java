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

package mekwars.server.campaign.operations.newopmanager;

import mekwars.common.campaign.operations.Operation;

/**
 * The alternative manager of operations, for servers with the setting {@code UseNewOpManager}. So far, it passes the
 * work on to an {@code OperationManager}.
 */
public class NewOperationManager extends AbstractOperationManager implements I_OperationManager {

    private mekwars.server.campaign.operations.OperationManager tempOpManager = new mekwars.server.campaign.operations.OperationManager();

    private int nextShortID = 0;
    private int nextLongID = 0;

    @Override
    public String tick() {
        // TODO Auto-generated method stub
        return tempOpManager.tick();
    }

    @Override
    public void resolveShortAttack(Operation o, mekwars.server.campaign.operations.ShortOperation so, String report) {
        // TODO Auto-generated method stub
        tempOpManager.resolveShortAttack(o, so, report);
    }

    @Override
    public void resolveShortAttack(Operation o, mekwars.server.campaign.operations.ShortOperation so, String winnerName,
          String loserName) {
        // TODO Auto-generated method stub
        tempOpManager.resolveShortAttack(o, so, winnerName, loserName);
    }

    @Override
    public mekwars.server.campaign.operations.ShortOperation getShortOpForPlayer(mekwars.server.campaign.SPlayer p) {
        // TODO Auto-generated method stub
        return tempOpManager.getShortOpForPlayer(p);
    }

    @Override
    public Operation getOperation(String name) {
        // TODO Auto-generated method stub
        return tempOpManager.getOperation(name);
    }

    @Override
    public void checkOperations(mekwars.server.campaign.SArmy a, boolean display) {
        // TODO Auto-generated method stub
        tempOpManager.checkOperations(a, display);
    }

    @Override
    public java.util.TreeMap<Integer, mekwars.server.campaign.operations.ShortOperation> getRunningOps() {
        // TODO Auto-generated method stub
        return tempOpManager.getRunningOps();
    }

    @Override
    public void doDisconnectCheckOnPlayer(String name) {
        // TODO Auto-generated method stub
        tempOpManager.doDisconnectCheckOnPlayer(name);
    }

    @Override
    public void doReconnectCheckOnPlayer(String name) {
        // TODO Auto-generated method stub
        tempOpManager.doReconnectCheckOnPlayer(name);
    }

    @Override
    public boolean playerHasActiveChickenThread(mekwars.server.campaign.SPlayer p) {
        // TODO Auto-generated method stub
        return tempOpManager.playerHasActiveChickenThread(p);
    }

    @Override
    public void terminateOperation(mekwars.server.campaign.operations.ShortOperation so, int termCode,
          mekwars.server.campaign.SPlayer terminator) {
        // TODO Auto-generated method stub
        tempOpManager.terminateOperation(so, termCode, terminator);
    }

    @Override
    public void terminateOperation(mekwars.server.campaign.operations.ShortOperation so, int termCode,
          mekwars.server.campaign.SPlayer terminator, boolean ignoreStatus) {
        // TODO Auto-generated method stub
        tempOpManager.terminateOperation(so, termCode, terminator, ignoreStatus);
    }

    @Override
    public void clearAllDisconnectionTracks(mekwars.server.campaign.operations.ShortOperation so) {
        // TODO Auto-generated method stub
        tempOpManager.clearAllDisconnectionTracks(so);
    }

    @Override
    public void removePlayerFromAllAttackerLists(mekwars.server.campaign.SPlayer p,
          mekwars.server.campaign.operations.ShortOperation so, boolean verbose) {
        // TODO Auto-generated method stub
        tempOpManager.removePlayerFromAllAttackerLists(p, so, verbose);
    }

    @Override
    public void removePlayerFromAllDefenderLists(mekwars.server.campaign.SPlayer p,
          mekwars.server.campaign.operations.ShortOperation so, boolean verbose) {
        // TODO Auto-generated method stub
        tempOpManager.removePlayerFromAllDefenderLists(p, so, verbose);
    }

    @Override
    public void removePlayerFromAllPossibleDefenderLists(String playerName, boolean penalize) {
        // TODO Auto-generated method stub
        tempOpManager.removePlayerFromAllPossibleDefenderLists(playerName, penalize);
    }

    @Override
    public java.util.TreeMap<String, mekwars.server.campaign.operations.OpsScrapThread> getScrapThreads() {
        // TODO Auto-generated method stub
        return tempOpManager.getScrapThreads();
    }

    @Override
    public boolean hasMULOnlyOps() {
        // TODO Auto-generated method stub
        return tempOpManager.hasMULOnlyOps();
    }

    @Override
    public mekwars.server.campaign.operations.ShortValidator getShortValidator() {
        // TODO Auto-generated method stub
        return tempOpManager.getShortValidator();
    }

    @Override
    public java.util.TreeMap<String, Operation> getOperations() {
        // TODO Auto-generated method stub
        return tempOpManager.getOperations();
    }

    /**
     * Method to get a short ID.  In order to stop the issue we're seeing where scrap is being sent to the wrong
     * players, I am not reusing IDs
     *
     * @return the next available ShortID
     */
    @Override
    public int getFreeShortID() {
        return nextShortID++;
    }

    /**
     * Method to get a long ID.  In order to stop the issue we're seeing where scrap is being sent to the wrong players,
     * I am not reusing IDs
     *
     * @return the next available LongID
     *
     */
    @Override
    public int getFreeLongID() {
        // TODO Auto-generated method stub
        return nextLongID++;
    }

    @Override
    public void loadOperations() {
        // TODO Auto-generated method stub
        tempOpManager.loadOperations();
    }

    @Override
    public void addShortOperation(mekwars.server.campaign.operations.ShortOperation so, mekwars.server.campaign.SPlayer ap,
          Operation o) {
        // TODO Auto-generated method stub
        tempOpManager.addShortOperation(so, ap, o);
    }

    @Override
    public String validateShortDefense(
          mekwars.server.campaign.SPlayer dp, mekwars.server.campaign.SArmy da, Operation o, mekwars.server.campaign.SPlanet target) {
        // TODO Auto-generated method stub
        return tempOpManager.validateShortDefense(dp, da, o, target);
    }

    @Override
    public String validateShortAttack(
          mekwars.server.campaign.SPlayer ap, mekwars.server.campaign.SArmy aa, Operation o, mekwars.server.campaign.SPlanet target, int longID,
          boolean joiningAttack) {
        // TODO Auto-generated method stub
        return tempOpManager.validateShortAttack(ap, aa, o, target, longID, joiningAttack);
    }

    @Override
    public int playerIsADefender(mekwars.server.campaign.SPlayer p) {
        // TODO Auto-generated method stub
        return tempOpManager.playerIsADefender(p);
    }

    @Override
    public int playerIsAnAttacker(mekwars.server.campaign.SPlayer p) {
        // TODO Auto-generated method stub
        return tempOpManager.playerIsAnAttacker(p);
    }

    @Override
    public int getLongID(mekwars.server.campaign.SHouse h, mekwars.server.campaign.SPlanet p) {
        // TODO Auto-generated method stub
        return tempOpManager.getLongID(h, p);
    }

    @Override
    public boolean hasSpecificLongOnPlanet(mekwars.server.campaign.SHouse h, mekwars.server.campaign.SPlanet p, Operation o) {
        // TODO Auto-generated method stub
        return tempOpManager.hasSpecificLongOnPlanet(h, p, o);
    }

    @Override
    public boolean hasLongOnPlanet(mekwars.server.campaign.SHouse h, mekwars.server.campaign.SPlanet p) {
        // TODO Auto-generated method stub
        return tempOpManager.hasLongOnPlanet(h, p);
    }

}
