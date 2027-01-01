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

//urgru @ 11/11/02
//Simple class which holds contract data.

package mekwars.server.campaign.mercenaries;


import java.io.Serializable;

import mekwars.server.campaign.CampaignMain;
import mekwars.server.campaign.SHouse;
import mekwars.server.campaign.SPlayer;

/**
 * A contract between a mercenary and an employer: payment, duration, type, and how much of it is fulfilled.
 */
public class ContractInfo implements Serializable {

    public static final int CONTRACT_EXP = 0;
    public static final int CONTRACT_LAND = 1;
    public static final int CONTRACT_UNITS = 2;
    public static final int CONTRACT_COMPONENTS = 3;
    public static final int CONTRACT_DELAY = 4;
    /**
     *
     */
    private static final long serialVersionUID = 3985382192530405331L;
    //simply, obviously, named vars
    private int _contractDuration;
    private int _earnedAmount;
    private int _payment;
    private int _type = 0;
    private String _contractingHouse;
    private String _playerName;
    private String _offeringPlayer;
    private int DBId = 0;

    //constructor
    public ContractInfo(int duration, int payment, SHouse contractHouse, String name, int type) {
        _contractDuration = duration;
        _earnedAmount = 0;
        _payment = payment;
        _contractingHouse = contractHouse.getName();
        _playerName = name;
        _type = type;
    }//end constructor

    public ContractInfo() {
        //For Serialisation
    }

    public static int getContractType(String type) {

        if (type.equalsIgnoreCase("land")) {return mekwars.server.campaign.mercenaries.ContractInfo.CONTRACT_LAND;}

        if (type.equalsIgnoreCase("units")) {return mekwars.server.campaign.mercenaries.ContractInfo.CONTRACT_UNITS;}

        if (type.equalsIgnoreCase("components")) {
            return mekwars.server.campaign.mercenaries.ContractInfo.CONTRACT_COMPONENTS;
        }

        if (type.equalsIgnoreCase("delay")) {return mekwars.server.campaign.mercenaries.ContractInfo.CONTRACT_DELAY;}

        //always exp if nothing else
        return mekwars.server.campaign.mercenaries.ContractInfo.CONTRACT_EXP;
    }

    public SHouse getEmployingHouse() {
        return CampaignMain.campaignMain.getHouseFromPartialString(_contractingHouse, null);
    }//end getEmployer

    public String getPlayerName() {
        return _playerName;
    }//end getName

    public int getPayment() {
        return _payment;
    }//end getPayment

    public SPlayer getOfferingPlayer() {
        return CampaignMain.campaignMain.getPlayer(_offeringPlayer);
    }//end get offering player

    public void setOfferingPlayer(SPlayer p) {
        _offeringPlayer = p.getName().toLowerCase();
    }//end setOffer

    public String getOfferingPlayerName() {
        return _offeringPlayer;
    }

    /**
     * @param name the new name of the player who offered the contract
     */
    public void setOfferingPlayerName(String name) {
        _offeringPlayer = name.toLowerCase();
    }

    /**
     * @param name the new name of the mercenary
     */
    public void setPlayerName(String name) {
        _playerName = name;
    }

    /**
     * @return the name of the employing faction, also if it does not exist anymore
     */
    public String getEmployingFactionName() {
        return _contractingHouse;
    }

    //Code from the Wiz
    public boolean isLegal() {
        if (CampaignMain.campaignMain.getHouseFromPartialString(this._contractingHouse) == null) {return false;}
        if (CampaignMain.campaignMain.getPlayer(this._offeringPlayer) == null) {return false;}
        if (CampaignMain.campaignMain.getPlayer(this._playerName) == null) {return false;}
        return true;

    }

    //cancelation is the only possible major modification, and this is handled elsewhere by blowing
    //up the contract. setOfferingPlayer is used in CampaignMain to keep track of contracts before
    //offers are accepted, but subsequent to acceptance, offering player is not checked.

    @Override
    public String toString() {
        String result = "CON$";
        result += _contractDuration;
        result += "$";
        result += _earnedAmount;
        result += "$";
        result += _payment;
        result += "$";
        result += _contractingHouse;
        result += "$";
        result += _playerName.toLowerCase();
        result += "$";
        result += _offeringPlayer;
        result += "$";
        result += _type;
        return result;
    }

    public void fromString(String s) {
        s = s.substring(4);
        java.util.StringTokenizer ST = new java.util.StringTokenizer(s, "$");
        _contractDuration = Integer.parseInt(ST.nextToken());
        _earnedAmount = Integer.parseInt((String) ST.nextElement());
        _payment = Integer.parseInt((String) ST.nextElement());
        _contractingHouse = ST.nextToken();
        _playerName = ST.nextToken();
        _offeringPlayer = ST.nextToken();
        if (ST.hasMoreElements()) {_type = Integer.parseInt(ST.nextToken());}
    }

    public String getInfo(SPlayer player) {
        StringBuilder info = new StringBuilder("Contract Status: ");
        int duration = getContractDuration();
        int performedXP = getEarnedAmount();
        info.append(performedXP)
              .append(" of ")
              .append(duration)
              .append(" ")
              .append(ContractInfo.getContractName(getType()))
              .append(" performed.<br>");

        return info.toString();
    }

    //get methods
    public int getContractDuration() {
        return _contractDuration;
    }//end getCon

    public int getEarnedAmount() {
        return _earnedAmount;
    }//end getEarnedAmount

    public static String getContractName(int type) {
        String contract = "Exp";

        switch (type) {
            case CONTRACT_LAND:
                contract = "Land";
                break;
            case CONTRACT_UNITS:
                contract = "Units";
                break;
            case CONTRACT_COMPONENTS:
                contract = "Components";
                break;
            case CONTRACT_DELAY:
                contract = "Delay";
                break;
            default:
                contract = "Exp";
                break;
        }

        return contract;
    }

    public int getType() {
        return _type;
    }//end getType

    public void setEarnedAmount(int amount) {
        this._earnedAmount = amount;
    }

    public int getDBId() {
        return DBId;
    }

    public void setDBId(int dbID) {
        this.DBId = dbID;
    }
}
