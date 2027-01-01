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

/*
 * MekWars - Copyright (C) 2004
 *
 * Derived from MegaMekNET (http://www.sourceforge.net/projects/megameknet)
 *
 * This program is free software; you can redistribute it and/or modify it
 * under the terms of the GNU General Public License as published by the Free
 * Software Foundation; either version 2 of the License, or (at your option)
 * any later version.
 *
 * This program is distributed in the hope that it will be useful, but
 * WITHOUT ANY WARRANTY; without even the implied warranty of MERCHANTABILITY
 * or FITNESS FOR A PARTICULAR PURPOSE. See the GNU General Public License
 * for more details.
 */

package mekwars.server.campaign.operations;

import java.util.StringTokenizer;

import megamek.common.interfaces.IEntityRemovalConditions;
import megamek.common.units.Mek;
import megamek.logging.MMLogger;
import mekwars.common.Unit;
import mekwars.server.campaign.CampaignMain;
import mekwars.server.campaign.RepairShop;


/**
 * A unit as MegaMek reports it at the end of a battle: its damage, the state of its crew, its kills, and whether it can
 * be salvaged. {@code ShortResolver} decides with it what happens to the unit in the campaign.
 */
public class OperationEntity {
    private static final MMLogger LOGGER = MMLogger.create(OperationEntity.class);

    //IVARS
    private String ownerName;

    private int CTint = 1;
    private int HDint = 1;
    private int LLint = 1;
    private int RLint = 1;
    private int RAint = 1;
    private int LAint = 1;
    private int gyrohits = 0;
    private int pilothits = 0;
    private int offBoardRange = 0;
    private int cockpitType = Mek.COCKPIT_STANDARD;

    private boolean isSalvage = false;
    private boolean pilotUnconscious = false;
    private boolean isImmobile = false;//for correct forceSalvage on vehs
    private boolean crewDead = false;//for correct forceSalvage on vehs

    private int MMUnitType;
    private int ID;
    private int RemovalReason;
    private String unitFileName = "";
    private String unitDamage = "";

    private java.util.Vector<Integer> kills = new java.util.Vector<Integer>(1, 1);

    //CONSTRUCTOR

    /**
     * Primary constructor. Uses autoreport strings.
     */
    public OperationEntity(String s) {

        try {
            java.util.StringTokenizer ST = new java.util.StringTokenizer(s, "*");
            ID = Integer.parseInt(ST.nextToken());

            //get the player's name from the unit string
            java.util.StringTokenizer nameT = new java.util.StringTokenizer(ST.nextToken(), "~");
            String pname = "";
            while (nameT.hasMoreElements()) {pname = nameT.nextToken().trim();}

            ownerName = pname;
            pilothits = Integer.parseInt(ST.nextToken());
            RemovalReason = Integer.parseInt(ST.nextToken());
            MMUnitType = Integer.parseInt(ST.nextToken());

            //get the unit's kills
            java.util.StringTokenizer STR = new java.util.StringTokenizer(ST.nextToken(), "~");
            while (STR.hasMoreElements()) {
                String kill = STR.nextToken();
                if (!kill.trim().isEmpty()) {
                    Integer killid = Integer.parseInt(kill);
                    kills.add(killid);
                }
            }

            //if mek, load internals
            if (MMUnitType == Unit.MEK || MMUnitType == Unit.QUAD) {
                pilotUnconscious = Boolean.parseBoolean(ST.nextToken());
                CTint = Integer.parseInt(ST.nextToken());
                HDint = Integer.parseInt(ST.nextToken());
                LLint = Integer.parseInt(ST.nextToken());
                RLint = Integer.parseInt(ST.nextToken());
                LAint = Integer.parseInt(ST.nextToken());
                RAint = Integer.parseInt(ST.nextToken());
                gyrohits = Integer.parseInt(ST.nextToken());
                cockpitType = Integer.parseInt(ST.nextToken());
                readDamage(ST, true);
                unitFileName = ST.nextToken();
                mekwars.server.campaign.SPlayer player = CampaignMain.campaignMain.getPlayer(ownerName);
                if (player != null) {
                    mekwars.server.campaign.SUnit currUnit = player.getUnit(ID);
                    if (currUnit != null) {currUnit.setLastCombatPilot(currUnit.getPilot().getPilotId());}
                }

            }

            //if vehicle, check salvage flag
            else if (MMUnitType == Unit.VEHICLE) {
                isSalvage = Boolean.parseBoolean(ST.nextToken());
                isImmobile = Boolean.parseBoolean(ST.nextToken());
                crewDead = Boolean.parseBoolean(ST.nextToken());
                mekwars.server.campaign.SPlayer player = CampaignMain.campaignMain.getPlayer(ownerName);
                readDamage(ST, true);
                if (player != null && ID != -1) {
                    mekwars.server.campaign.SUnit currUnit = player.getUnit(ID);
                    if (currUnit != null && currUnit.getPilot() != null) //auto-assigned artillery throwing NPEs
                    {currUnit.setLastCombatPilot(currUnit.getPilot().getPilotId());}
                }
                unitFileName = ST.nextToken();
            } else if (MMUnitType == Unit.AERO) {
                isSalvage = Boolean.parseBoolean(ST.nextToken());
                isImmobile = Boolean.parseBoolean(ST.nextToken());
                crewDead = Boolean.parseBoolean(ST.nextToken());
                mekwars.server.campaign.SPlayer player = CampaignMain.campaignMain.getPlayer(ownerName);
                if (player != null && ID != -1) {
                    mekwars.server.campaign.SUnit currUnit = player.getUnit(ID);
                    if (currUnit != null && currUnit.getPilot() != null) //auto-assigned artillery throwing NPEs
                    {currUnit.setLastCombatPilot(currUnit.getPilot().getPilotId());}
                }
                readDamage(ST, false);
                unitFileName = ST.nextToken();
            }

            // ProtoMeks, battle armor and infantry only have their damage here. Crews on foot do not even have that.
            while (ST.hasMoreTokens()) {
                String field = ST.nextToken();
                if (field.contains("%")) {
                    unitDamage = RepairShop.getKeptDamage(false, field);
                } else {
                    //check range. used to determine whether or not arty is overun.
                    setOffBoardRange(Integer.parseInt(field));
                }
            }
        } catch (Exception ex) {
            LOGGER.error("Error while parsing the following String: " + s);
            LOGGER.error(ex, "");
        }
    }//end OperationEntity()

    private void readDamage(StringTokenizer report, boolean isMekOrVehicle) {
        if (CampaignMain.campaignMain.isKeepingDamage() && report.hasMoreTokens()) {
            unitDamage = RepairShop.getKeptDamage(isMekOrVehicle, report.nextToken());
        }
    }

    /**
     * Secondary constructor. Uses information from DeathTree.
     */
    public OperationEntity(String playername, int unitID, int removalReason, int ctIS, int headIS, boolean repairable) {

        //same for all states
        ID = unitID;
        RemovalReason = removalReason;
        CTint = ctIS;
        HDint = headIS;
        isSalvage = repairable;
        ownerName = playername;

        try {
            MMUnitType = CampaignMain.campaignMain.getPlayer(ownerName).getUnit(ID).getType();
        } catch (Exception ex) {}//unit is not owned by the player. most likely auto artillary or gun emplacements.

    }//end Secondary Constructor

    /**
     * @return the entity's kills.
     */
    public java.util.Vector<Integer> getKills() {
        return kills;
    }

    /**
     * @return The IS remaning for entity's head.
     */
    public int getHDint() {
        return HDint;
    }

    /**
     * @return the number of hits taken by the pilot
     */
    public int getPilothits() {
        return pilothits;
    }

    public void setPilothits(int hits) {
        pilothits = hits;
    }

    public String getOwnerName() {
        return ownerName;
    }

    public mekwars.server.campaign.SPlayer getOwner() {
        return CampaignMain.campaignMain.getPlayer(ownerName);
    }

    /**
     * @return the entity's unit type in MM.
     */
    public int getType() {
        return MMUnitType;
    }

    /**
     * The entity's ID. Megamek External ID.
     */
    public int getID() {
        return ID;
    }

    public boolean isSalvagable() {


        if (this.getRemovalReason() == IEntityRemovalConditions.REMOVE_DEVASTATED) {return false;}

        if (CampaignMain.campaignMain.getBooleanConfig("UsePartsRepair") &&
                  (MMUnitType == Unit.MEK || MMUnitType == Unit.QUAD || MMUnitType == Unit.VEHICLE)) {return true;}

        if (MMUnitType == Unit.MEK || MMUnitType == Unit.QUAD) {return (this.getCTint() > 0);} else if (MMUnitType ==
                                                                                                              Unit.VEHICLE) {
            return isSalvage;
        }

        //Infantry can never be salvaged (unless we introduce necromancers?)
        //This includes Protos and BA.
        return false;
    }

    /**
     * Makes a Mek salvage that MegaMek has counted as lost, although its center torso has structure left. Such Meks can be
     * repaired after a battle of Tukayyid. Other units do not change.
     */
    public void recoverMek() {
        boolean isMek = (MMUnitType == Unit.MEK) || (MMUnitType == Unit.QUAD);
        if (isMek && (CTint > 0) && (RemovalReason == IEntityRemovalConditions.REMOVE_DEVASTATED)) {
            RemovalReason = IEntityRemovalConditions.REMOVE_SALVAGEABLE;
            isSalvage = true;
        }
    }

    public int getRemovalReason() {
        return RemovalReason;
    }

    public void setRemovalReason(int reason) {
        RemovalReason = reason;
    }

    /**
     * @return the entity's CT internals
     */
    public int getCTint() {
        return CTint;
    }

    /**
     * @param newInternals CT internals to set. used to kill offboard artillery in ShortResolver
     */
    public void setCTint(int newInternals) {
        CTint = newInternals;
    }

    public boolean isLiving() {

        if (this.getCTint() <= 0) {return false;}

        switch (this.getRemovalReason()) {
            //destroyed, devastated, ejected and salvage units aren't living
            case IEntityRemovalConditions.REMOVE_DEVASTATED:
            case IEntityRemovalConditions.REMOVE_EJECTED:
            case IEntityRemovalConditions.REMOVE_SALVAGEABLE:
                return false;
            //we can assume that any unit which makes it off map IS living.
            case IEntityRemovalConditions.REMOVE_IN_RETREAT:
            case IEntityRemovalConditions.REMOVE_PUSHED:
                return true;
        }


        return canStand();
    }

    public boolean canStand() {

        /*
         * Retreating units have already been returned as living. Anything on board
         * with no leg or a destroyed gyro is presumed salvageable. Vehicles which
         * are immobile are also returned as potential salvage.
         */
        if (CampaignMain.campaignMain.getBooleanConfig("ForceSalvage")) {
            if (MMUnitType == Unit.MEK) {
                if (this.getLLint() <= 0 || this.getRLint() <= 0 || this.getGyrohits() >= 2) {return false;}
            } else if (MMUnitType == Unit.QUAD) {
                //Quads
                int missingLegsCount = 0;
                if (getLLint() <= 0) {missingLegsCount++;}
                if (getRLint() <= 0) {missingLegsCount++;}
                if (getRAint() <= 0) {missingLegsCount++;}
                if (getLAint() <= 0) {missingLegsCount++;}
                if (missingLegsCount >= 2 || this.getGyrohits() >= 2) {return false;}
            } else if (MMUnitType == Unit.VEHICLE) {
                return !isImmobile;
            }
        }

        return true;
    }

    /**
     * @return Returns the lLint.
     */
    public int getLLint() {
        return LLint;
    }

    /**
     * @return Returns the rLint.
     */
    public int getRLint() {
        return RLint;
    }

    /**
     * @return Returns the gyrohits.
     */
    public int getGyrohits() {
        return gyrohits;
    }

    /**
     * @return Returns the rAint.
     */
    public int getRAint() {
        return RAint;
    }

    /**
     * @return Returns the lAint.
     */
    public int getLAint() {
        return LAint;
    }

    /**
     * @return true if this is a Mek with one or more missing legs
     */
    public boolean isLegged() {
        if (MMUnitType == Unit.MEK) {
            return (this.getLLint() <= 0 || this.getRLint() <= 0);
        } else if (MMUnitType == Unit.QUAD) {
            //Quads
            int missingLegsCount = 0;
            if (getLLint() <= 0) {missingLegsCount++;}
            if (getRLint() <= 0) {missingLegsCount++;}
            if (getRAint() <= 0) {missingLegsCount++;}
            if (getLAint() <= 0) {missingLegsCount++;}
            if (missingLegsCount >= 2) {return true;}
        }
        return false;
    }

    /**
     * @return true if this is a Mek with a missing gyro, or an immobile vehicle
     */
    public boolean isGyroed() {
        if (MMUnitType == Unit.MEK || MMUnitType == Unit.QUAD) {
            return (this.getGyrohits() >= 2);
        } else if (MMUnitType == Unit.VEHICLE) {
            return isImmobile;
        }
        return false;
    }

    /**
     * @return Returns the isSalvage.
     */
    public boolean isSalvage() {
        return isSalvage;
    }

    /**
     * @param newSalvage used to set salvage to false when overrun.
     */
    public void setSalvage(boolean newSalvage) {
        isSalvage = newSalvage;
    }

    /**
     * @return Returns the crew's status. Should only use when checking veh salvage.
     */
    public boolean isCrewDead() {
        return crewDead;
    }

    /**
     * @return Returns the pilotUnconscious.
     */
    public boolean isPilotUnconscious() {
        return pilotUnconscious;
    }

    public boolean isOffBoard() {
        return offBoardRange > 0;
    }

    public int getOffBoardRange() {
        return offBoardRange;
    }

    public void setOffBoardRange(int range) {
        offBoardRange = range;
    }

    public int getCockpitType() {
        return cockpitType;
    }

    public String getUnitDamage() {
        return unitDamage;
    }

    public String getUnitFileName() {
        return unitFileName;
    }

}//end OperationEntity
