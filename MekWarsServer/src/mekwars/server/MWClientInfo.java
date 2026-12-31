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

package mekwars.server;

//A Class Holding a client Object might need some more information
//@Author Helge Richter (McWizard@gmx.de)
//@Version 0.1


import java.util.Objects;

import mekwars.server.MWChatServer.auth.IAuthenticator;

/*
 * TODO: As of 7.9.06, this class is referenced only by the server. Can
 *       probably be safely repackaged as a server.* class.
 */
/**
 * What the server knows about a connected client: name, address, user level, color and visibility.
 */
public class MWClientInfo implements java.io.Serializable, Comparable<MWClientInfo> {

    /**
     *
     */
    private static final long serialVersionUID = 831681934723434725L;
    //VARIABLES
    String name = "Nobody";//should be unique
    String color = "black";
    String country = "unknown";

    int level = IAuthenticator.REGISTERED;
    long Checktime;

    boolean isInvis = false;
    boolean latestVersion = true;

    java.net.InetAddress Adr;

    //CONSTRUCTORS
    public MWClientInfo() {
    }

    public MWClientInfo(String name, java.net.InetAddress Adr, long time, int level, boolean invis) {
        this.name = name;
        this.Adr = Adr;
        Checktime = time;
        this.level = level;
        this.isInvis = invis;
    }

    //METHODS
    public long getChecktime() {
        return Checktime;
    }

    public void setChecktime(long Checktime) {
        this.Checktime = Checktime;
    }

    public java.net.InetAddress getAdr() {
        return Adr;
    }

    public void setAdr(java.net.InetAddress Adr) {
        this.Adr = Adr;
    }

    public String getColor() {
        return color;
    }

    public void setColor(String c) {

        //check if its hex without the #
        if (!c.startsWith("#")) {
            try {
                Integer.parseInt(c, 16);
                c = "#" + c;
            } catch (Exception ex) {}
        }

        color = c;
    }

    @Override
    public boolean equals(Object _mmci) {
        return (_mmci instanceof MWClientInfo other) && Objects.equals(other.getName(), getName());
    }

    @Override
    public int hashCode() {
        return Objects.hashCode(getName());
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name;
    }

    @Override
    public String toString() {
        return name + "~" + color + "~" + country + "~" + level + "~" + isInvis;
    }

    public String getCountry() {
        return country;
    }

    public void setCountry(String country) {
        this.country = country;
    }

    @Override
    public int compareTo(mekwars.server.MWClientInfo info) {
        return this.name.compareTo(info.getName());
    }

    public int getLevel() {
        return level;
    }

    public void setLevel(int level) {
        this.level = level;
    }

    public boolean isLatestVersion() {
        return latestVersion;
    }

    public void setLatestVersion(boolean latestVersion) {
        this.latestVersion = latestVersion;
    }

    public boolean isInvis() {
        return this.isInvis;
    }

    public void setInvis(Boolean invis) {
        this.isInvis = invis;
    }

}
