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

package mekwars.server.campaign.votes;

/**
 * A vote that one player has cast for or against another.
 */
public class Vote {

    //NOTE: Abstain must always be the lowest int
    //NOTE: Negative must always be the greatest int
    public static final int POSITIVE_VOTE = 1;
    public static final int NEGATIVE_VOTE = 2;
    public static final int ABSTAIN_VOTE = 0;//polling vote?
    //ivars
    private int voteType = 0;//default to abstainance
    private String caster;
    private String recipient;

    //CONSTRUCTOR
    public Vote(int i, String castingname, String receivingname) {
        voteType = i;
        caster = castingname;
        recipient = receivingname;
    }

    //METHODS
    //all getters and setters

    /**
     *
     * @param v          a vote to compare against
     * @param typeCounts boolean if type should be considered in equality
     *
     * @return boolean true is votes have same elements
     *       <p>
     *       Take two votes and see if they have the same elements: Caster, Recipient and Type.
     */
    public boolean isEqualTo(mekwars.server.campaign.votes.Vote v, boolean typeCounts) {
        boolean sameCaster = false;
        boolean sameRecipient = false;
        boolean sameType = false;

        boolean toReturn = false;

        if (this.getCaster().equals(v.getCaster())) {sameCaster = true;}
        if (this.getRecipient().equals(v.getRecipient())) {sameRecipient = true;}
        if (this.getType() == v.getType()) {sameType = true;}

        //if type doesnt matter, and the other 2 elements match
        if (!typeCounts && sameCaster && sameRecipient) {
            toReturn = true;
        }
        //else, if all match ...
        else if (sameCaster && sameRecipient && sameType) {
            toReturn = true;
        }

        return toReturn;
    }//end isEqualTo

    /**
     *
     * @return string name of vote caster
     */
    public String getCaster() {
        return caster;
    }

    /**
     *
     * @param s player name to set as caster
     */
    public void setCaster(String s) {
        caster = s;
    }

    /**
     *
     * @return String name of receiving player
     */
    public String getRecipient() {
        return recipient;
    }

    /**
     *
     * @param s String name to set as receiving player
     */
    public void setRecipient(String s) {
        recipient = s;
    }

    /**
     * @return int vote type
     *       <p>
     *       Types are declared as public final ints in Vote.java
     */
    public int getType() {
        return voteType;
    }

    /**
     *
     * @param i type of vote to set
     */
    public void setType(int i) {
        voteType = i;
    }

}//end VoteManager class
