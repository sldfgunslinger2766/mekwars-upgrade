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

/**
 * SmallPlayer is a lightweight player file which is NOT paged out of memory. Mirrors basic player information which is
 * needed when players are out of memoy (XP, Rating, Name) in order to publish complete rankings and give accurate
 * faction size information.
 *
 * @author Nathan Morris (12/9/04)
 */

//imports
package mekwars.server.campaign;

import java.util.Objects;

/**
 * The few data of a player that stay in memory while the player is offline, for rankings and the size of factions.
 */
public final class SmallPlayer implements Comparable<Object> {

    //VARIABLES
    private int experience = 0;
    private long lastonline = 0;
    private double rating = 0;
    private String name = "";
    private String fluff = "";
    private SHouse faction = null;

    //CONSTRUCTORS
    public SmallPlayer() {
        //empty
    }

    public SmallPlayer(int i, long l, double d, String s, String f, SHouse h) {
        experience = i;
        lastonline = l;
        rating = d;
        name = s;
        fluff = f;
        faction = h;
    }

    //METHODS
    public int getExperience() {
        return experience;
    }

    public void setExperience(int i) {
        experience = i;
    }

    public long getLastOnline() {
        return lastonline;
    }

    public void setLastOnline(long l) {
        lastonline = l;
    }

    public SHouse getMyHouse() {
        return faction;
    }

    public String getFluffText() {
        return fluff;
    }

    public void setFluffText(String s) {
        fluff = s;
    }

    @Override
    public boolean equals(Object o) {
        return (o instanceof SmallPlayer other) && Objects.equals(other.getName(), getName());
    }

    @Override
    public int hashCode() {
        return Objects.hashCode(getName());
    }

    public String getName() {
        return name;
    }

    public void setName(String s) {
        name = s;
    }

    /*
     * Comparable - used in Statistics to construct ranking
     * pages. If ratings are equal, sort in alpha order.
     */
    @Override
    public int compareTo(Object o) {
        mekwars.server.campaign.SmallPlayer p = (mekwars.server.campaign.SmallPlayer) o;
        if (this.getRating() > p.getRating()) {return 1;} else if (this.getRating() < p.getRating()) {return -1;}
        return p.getName().compareTo(this.getName());
    }

    public double getRating() {
        return rating;
    }

    public void setRating(double d) {
        rating = d;
    }

    //rounded rating for HTML output. copied from splayer.
    public double getRatingRounded() {
        double r = getRating();
        java.math.BigDecimal bd = new java.math.BigDecimal(r);
        bd = bd.setScale(2, java.math.RoundingMode.HALF_UP);
        r = bd.doubleValue();
        return r;
    }


}//end SmallPlayer class
