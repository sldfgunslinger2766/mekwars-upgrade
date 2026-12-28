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
 * MekWars - Copyright (C) 2005
 *
 * original author: N. Morris (urgru@users.sourceforge.net)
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

package mekwars.server.campaign.market;

import java.util.Objects;

/**
 * Simple object which stores a bid's two variables: amount and time placed. Bidder name is saved here for use in the
 * Market's auctionType; however, the MarketListing used a player name key in lieu of the stored bidder name.
 * <p>
 * The bidAmount may be changed after construction. This is used by some auction types (Dutch, Vickrey) to modify the
 * price paid by the winner.
 */
public final class MarketBid implements Comparable<Object> {

    //IVARS
    private int bidAmount;
    private long bidTime;
    private String bidderName;

    //CONSTRUCTOR
    public MarketBid(int amount, long time) {
        bidAmount = amount;
        bidTime = time;
    }

    /**
     * Implement comparable in order to make post-auction bid sorting simpler: the higher bid comes first, and the
     * earlier one of two equal bids.
     */
    @Override
    public int compareTo(Object o) {

        if (o instanceof mekwars.server.campaign.market.MarketBid == false) {return 0;}

        mekwars.server.campaign.market.MarketBid compareBid = (mekwars.server.campaign.market.MarketBid) o;
        if (this.bidAmount > compareBid.getAmount()) {return -1;} else if (this.bidAmount < compareBid.getAmount()) {
            return 1;
        }

        if (this.bidTime != compareBid.getTime()) {
            return Long.compare(this.bidTime, compareBid.getTime());
        }

        /*
         * In the event of an exact time-of-submission tie, pick
         * a winner by alpha-order. This will probably NEVER happen.
         */
        return this.bidderName.compareTo(compareBid.getBidderName());
    }

    //METHDOS
    public int getAmount() {
        return bidAmount;
    }

    /**
     * Some auction types (eg - Vickrey) modify the amount a winner should pay. ONLY a MekWarsAuction should change the
     * bid amount.
     */
    public void setAmount(int newAmount) {
        bidAmount = newAmount;
    }

    public long getTime() {
        return bidTime;
    }

    public String getBidderName() {
        return bidderName;
    }

    public void setBidderName(String bidder) {
        bidderName = bidder;
    }

    /**
     * Implement .equals(Object o) because it's good practice when something is comparable; however, this probably won't
     * ever be used ...
     */
    @Override
    public boolean equals(Object o) {

        if (o instanceof mekwars.server.campaign.market.MarketBid == false) {return false;}

        mekwars.server.campaign.market.MarketBid compareBid = (mekwars.server.campaign.market.MarketBid) o;
        return (this.bidAmount == compareBid.getAmount()) && (this.bidTime == compareBid.getTime());
    }

    @Override
    public int hashCode() {
        return Objects.hash(bidAmount, bidTime);
    }
}
