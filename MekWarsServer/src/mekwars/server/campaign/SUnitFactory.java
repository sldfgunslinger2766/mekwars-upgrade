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

/*
 * the original author - @McWizard
 * rewritten extensively on 2/04/03. @urgru.
 *
 * factories now produce on demand, and only decrement
 * their reset counters during ticks.
 */

package mekwars.server.campaign;

import java.io.File;
import java.io.Serial;
import java.io.Serializable;
import java.util.Random;
import java.util.StringTokenizer;
import java.util.UUID;
import java.util.Vector;

import megamek.logging.MMLogger;
import mekwars.common.Unit;
import mekwars.common.UnitFactory;
import mekwars.common.util.StringUtils;
import mekwars.common.util.TokenReader;
import mekwars.server.campaign.pilot.SPilot;
import mekwars.server.campaign.util.SerializedMessage;

/**
 * A factory on a planet that produces units for its faction. After each unit, it needs a number of ticks until it can
 * produce again.
 */
public class SUnitFactory extends UnitFactory implements Serializable {
    private static final MMLogger LOGGER = MMLogger.create(SUnitFactory.class);
    /** The ticks that a factory gets when an administrator locks it. */
    private static final int LOCKED_REFRESH = 9999;
    /** No factory needs more ticks than this. */
    private static final int LONGEST_REFRESH = 1_000_000;

    @Serial
    private static final long serialVersionUID = 1735176578439214960L;
    // VARIABLES
    private SPlanet planet;

    // CONSTRUCTORS
    public SUnitFactory() {
        // empty
    }

    public SUnitFactory(String Name, SPlanet sPlanet, String Size, String Faction, int ticksUntilRefresh,
          int refreshSpeed, int type, String buildTableFolder, int accessLevel) {
        setName(Name);
        setPlanet(sPlanet);
        setSize(Size);
        setFounder(Faction);
        setTicksUntilRefresh(ticksUntilRefresh);
        setRefreshSpeed(refreshSpeed);
        setType(type);
        setBuildTableFolder(buildTableFolder);
        setAccessLevel(accessLevel);
    }

    /**
     * Creates what builds a unit for a faction that needs no factory for it. It is on no planet, is never refreshing,
     * and uses the standard build tables of the faction.
     *
     * @param faction     the name of the faction
     * @param weightClass the weight class of the unit
     *
     * @return the replacement of a factory; it must not be saved or sent to clients
     */
    static SUnitFactory createWithoutFactory(String faction, int weightClass) {
        return new SUnitFactory("", null, Unit.getWeightClassDesc(weightClass), faction, 0, 100, 0,
              BuildTable.STANDARD, 0);
    }

    /**
     * @return {@code true} if this only stands for a factory, because the faction builds without one
     */
    public boolean isWithoutFactory() {
        return planet == null;
    }

    /**
     * @return where units are built, for messages, for example " from Defiance Works on Hesperus II"; empty if there is
     *       no factory
     */
    public String getOrigin() {
        return isWithoutFactory() ? "" : String.format(" from %s on %s", getName(), getPlanet().getName());
    }

    // STRING SAVE METHODS

    /**
     * Used for Serialization
     *
     * @return A Serialized form of the UnitFactory
     */
    @Override
    public String toString() {
        SerializedMessage result = new SerializedMessage("*");
        result.append("MF");
        result.append(getName());
        result.append(getSize());
        result.append(getFounder());
        result.append(getSavedTicksUntilRefresh());
        result.append(getRefreshSpeed());

        String buildTableFolder = getBuildTableFolder().replace(BuildTable.STANDARD + File.separatorChar, "");

        if (buildTableFolder.trim().isEmpty() || buildTableFolder.equals(BuildTable.STANDARD)) {
            result.append("0");
        } else {
            result.append(buildTableFolder);
        }

        result.append(getType());
        result.append(isLocked());
        result.append(getAccessLevel());
        result.append(getID());
        return result.toString();
    }

    /**
     * Used to DE-Serialize a MF
     *
     * @param string  The Serialized Version
     * @param sPlanet A SPlanet where this MF is placed upon
     * @param random  The Random Object
     */
    public void fromString(String string, SPlanet sPlanet, Random random) {
        string = string.substring(3);
        StringTokenizer stringTokenizer = new StringTokenizer(string, "*");
        setName(TokenReader.readString(stringTokenizer));
        setSize(TokenReader.readString(stringTokenizer));
        setFounder(TokenReader.readString(stringTokenizer));
        setTicksUntilRefresh(TokenReader.readInt(stringTokenizer));
        setRefreshSpeed(TokenReader.readInt(stringTokenizer));

        setBuildTableFolder(TokenReader.readString(stringTokenizer));

        setType(TokenReader.readInt(stringTokenizer));
        setLock(TokenReader.readBoolean(stringTokenizer));
        repairTicksUntilRefresh();
        setAccessLevel(TokenReader.readInt(stringTokenizer));

        if (stringTokenizer.hasMoreTokens()) {
            setID(TokenReader.readString(stringTokenizer));
        } else {
            setID(UUID.randomUUID().toString());
        }

        setPlanet(sPlanet);
    }

    /** Older versions saved the largest possible number for a locked factory, which then was never ready again. */
    private void repairTicksUntilRefresh() {
        int ticks = getSavedTicksUntilRefresh();
        if ((ticks < 0) || (ticks > LONGEST_REFRESH)) {
            setTicksUntilRefresh(isLocked() ? LOCKED_REFRESH : 0);
        }
    }

    // METHODS
    public String getIcons() {
        // TODO: Add more icons to make this unambiguous
        String sizeid = "";
        String result = "";
        int size = getWeightclass();

        if (size == Unit.LIGHT) {
            sizeid += "l";
        } else if (size == Unit.MEDIUM) {
            sizeid += "m";
        } else if (size == Unit.HEAVY) {
            sizeid += "h";
        } else if (size == Unit.ASSAULT) {
            sizeid += "a";
        }

        if (canProduce(Unit.MEK)) {
            sizeid += "m";
        } else if (canProduce(Unit.VEHICLE)) {
            sizeid += "v";
        } else if (canProduce(Unit.INFANTRY)) {
            sizeid += "li";// override size w/ light
        } else if (canProduce(Unit.BATTLEARMOR)) {
            sizeid += "b";
        } else if (canProduce(Unit.PROTOMEK)) {
            sizeid += "p";
        } else if (canProduce(Unit.AERO)) {
            sizeid += "ae";
        }

        result += String.format("<img src=\"data/images/%s.gif\">", sizeid);
        return result;
    }

    /**
     * Have the factory build a unit. This should be called only as the result of a tick (overflow production) or
     * RequestCommand. Any other use should be avoided.
     *
     * @return the Mek Produced
     */
    public Vector<SUnit> getMechProduced(int type_id, SPilot pilot) {
        // Build the fluff text for the mek
        String filename = "";
        String producer = "Built by ";
        Vector<SUnit> units = new Vector<>(1, 1);

        SHouse owner = isWithoutFactory() ? null : this.getPlanet().getOwner();
        if (owner != null) {
            producer += owner.getName();
        } else {
            producer += this.getFounder();
        }

        /*
         * add a production location to the fluff, if from a normal planet. null planet will normally be a reward point
         *  production.
         */
        if (!isWithoutFactory() && (this.getPlanet().getName() != null)) {
            producer += String.format(" on %s", this.getPlanet().getName());
        }

        String unitSize = getSize();

        if (CampaignMain.campaignMain.getBooleanConfig("UseOnlyOneVehicleSize") && type_id == Unit.VEHICLE) {
            unitSize = Unit.getWeightClassDesc(CampaignMain.campaignMain.getRandomNumber(4));
        }

        filename = BuildTable.getUnitFilename(this.getFounder(), unitSize, type_id, getBuildTableFolder());
        // log the creation
        String buildtableName = String.format("%s_%s", this.getFounder(), this.getSize());

        if (type_id != Unit.MEK) {
            buildtableName += Unit.getTypeClassDesc(type_id);
        }

        if (isWithoutFactory()) {
            LOGGER.info("New unit for {} without a factory: {}(Table: {})", this.getFounder(), filename,
                  buildtableName);
        } else if (owner != null) {
            LOGGER.info(String.format("New unit for %s on %s: %s(Table: %s)", this.getPlanet().getOwner().getName(), this.getPlanet()
                                                                                              .getName(), filename, buildtableName));
        } else {
            LOGGER.info(String.format("New unit for %s on %s: %s(Table: %s)", this.getFounder(), this.getPlanet()
                                                                          .getName(), filename, buildtableName));
        }

        if (filename.toLowerCase().trim().endsWith(".mul")) {
            units.addAll(SUnit.createMULUnits(filename, producer));
        } else {
            // Build the unit & create history entry
            SUnit sUnit = new SUnit(producer, filename, this.getWeightclass());
            sUnit.setPilot(pilot);
            units.add(sUnit);
        }

        return units;
    }

    /**
     * Checks a name that a user has entered. It is saved between separators and shown in HTML.
     *
     * @param name the name of a factory
     *
     * @return {@code true} if it has no special characters
     */
    public static boolean isAllowedName(String name) {
        boolean hasBrackets = (name.indexOf('<') != -1) || (name.indexOf('>') != -1);
        return !hasBrackets && StringUtils.hasBadChars(name).isEmpty();
    }

    /**
     * @return Returns the planet.
     */
    public SPlanet getPlanet() {
        return planet;
    }

    /**
     * @param sPlanet The planet to set.
     */
    public void setPlanet(SPlanet sPlanet) {
        this.planet = sPlanet;
    }

    /**
     * Add or remove refresh time to a factory. This should ALWAYS be used in lieu of super.setTicksUntilRefresh(), as
     * it properly (albeit hackishly) updates players' clients with accurate refresh times.
     */
    public String addRefresh(int i, boolean sendHSUpdate) {
        if (isWithoutFactory()) {
            return "";
        }
        LOGGER.debug("Starting refresh on {}, adding {}", getName(), i);
        int startRefresh = getTicksUntilRefresh();

        setTicksUntilRefresh(getTicksUntilRefresh() + i);

        if (getTicksUntilRefresh() < 0) {
            setTicksUntilRefresh(0);
        }

        if (getTicksUntilRefresh() == startRefresh) {
            return "";
        }

        /*
         * Change the factory's information (refresh time) Format:
         * HS|CF|weight$metatype$planet$name$timetorefresh$accessLevel$ID|
         */
        String hsUpdate = String.format("CF|%s$%s$%s$%s$%s$%s$%s|",
              getWeightclass(),
              getType(),
              getPlanet().getName(),
              getName(),
              getTicksUntilRefresh(),
              getAccessLevel(),
              getID());

        if (sendHSUpdate) {
            SHouse owner = getPlanet().getOwner();

            if (owner != null) {
                CampaignMain.campaignMain.doSendToAllOnlinePlayers(owner, String.format("HS|%s", hsUpdate), false);
            }
        }

        return hsUpdate;
    }

    /**
     * @return the command that adds this factory to the faction status of a client:
     *       {@code AF|weight$metatype$founder$planet$name$timetorefresh$accessLevel$ID|}
     */
    public String getHSAdditionString() {
        return String.format("AF|%s$%s$%s$%s$%s$%s$%s$%s|",
              getWeightclass(),
              getType(),
              getFounder(),
              getPlanet().getName(),
              getName(),
              getTicksUntilRefresh(),
              getAccessLevel(),
              getID());
    }

    /**
     * The cost (money) of a unit from this factory. Back referenced to the faction that originally owned the world.
     * Hacky. Ugly.
     */
    public int getPriceForUnit(int weightClass, int typeID) {
        SHouse originalHouse = (SHouse) CampaignMain.campaignMain.getData().getHouseByName(this.getFounder());

        if (originalHouse != null) {
            return originalHouse.getPriceForUnit(weightClass, typeID);
        }

        return -1;
    }

    /**
     * The cost (flu) of a unit from this factory. Back referenced to the faction that originally owned the world.
     * Hacky. Ugly.
     */
    public int getInfluenceForUnit(int weightClass, int typeID) {
        SHouse originalHouse = (SHouse) CampaignMain.campaignMain.getData().getHouseByName(this.getFounder());

        if (originalHouse != null) {
            return originalHouse.getInfluenceForUnit(weightClass, typeID);
        }

        return -1;
    }

    /**
     * The cost (PP) of a unit from this factory. Back referenced to the faction that originally owned the world. Hacky.
     * Ugly.
     */
    public int getPPCost(int weightClass, int typeID) {
        SHouse originalHouse = (SHouse) CampaignMain.campaignMain.getData().getHouseByName(this.getFounder());

        if (originalHouse != null) {
            return originalHouse.getPPCost(weightClass, typeID);
        }

        return -1;
    }

    /**
     * This is used for tech raids. to increase other players build tables.
     *
     */
    public String getTechProduced(int type_id) {

        // Build the fluff text for the mek
        String Filename = "";

        String unitSize = getSize();
        if (CampaignMain.campaignMain.getBooleanConfig("UseOnlyOneVehicleSize") && type_id == Unit.VEHICLE) {
            unitSize = Unit.getWeightClassDesc(CampaignMain.campaignMain.getRandomNumber(4));
        }

        Filename = BuildTable.getUnitFilename(this.getFounder(), unitSize, type_id, getBuildTableFolder());

        return Filename;
    }
}
