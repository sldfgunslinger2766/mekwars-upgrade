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

package mekwars.server.campaign.mercenaries;

import java.io.Serial;
import java.text.MessageFormat;
import java.util.Hashtable;
import java.util.List;
import java.util.ResourceBundle;

import mekwars.server.campaign.CampaignMain;
import mekwars.server.campaign.SHouse;
import mekwars.server.campaign.SPlanet;
import mekwars.server.campaign.SPlayer;
import mekwars.server.campaign.saves.SaveGroup;

/**
 * A faction of mercenaries. Its players fight for the faction whose contract they have accepted.
 */
public class MercHouse extends SHouse {


    /**
     *
     */
    @Serial
    private static final long serialVersionUID = 5440419107794020517L;
    private static final ResourceBundle MESSAGES =
          ResourceBundle.getBundle("mekwars.server.campaign.commands.messages");
    //merc vars
    private Hashtable<String, ContractInfo> OutstandingContracts = new Hashtable<>();

    //constructor
    public MercHouse(int id, String name, String HouseColor, int BaseGunner, int BasePilot, String abbreviation) {
        super(id, name, HouseColor, BaseGunner, BasePilot, abbreviation);
    }//end constructor

    public MercHouse(int id) {
        super(id);
    }

    /**
     * Constructor used for serialization
     */
    public MercHouse() {
        super();
    }

    /**
     * A method which override's SHouse's isMerc() and returns true.
     *
     * @return boolean - true
     */
    @Override
    public boolean isMercHouse() {
        return true;
    }

    /**
     * COULD USE containsKey(k) IN PLACE OF NULL CHECK! SHOULD PROLLY CHANGE.
     * <p>
     * A method which determines which faction a mercenary is currently fighting for by checking his contract
     * information.
     *
     * @param player - a player to use as hash key
     *
     * @return SHouse - the faction the player is fighting for
     */
    @Override
    public SHouse getHouseFightingFor(SPlayer player) {

        ContractInfo playerContract = getOutstandingContracts().get(player.getName().toLowerCase());
        if (playerContract != null) { //if a contract exists, return employer
            return playerContract.getEmployingHouse();
        }
        return this;
    }

    /**
     * @return int number of bays given to SOLies
     *
     * urgru 8/18/04
     *       <p>
     *       Override the getBaysProvided from SHouse and return MercHouseBays from the campaignconfig.txt
     */
    @Override
    public int getBaysProvided() {
        int mercBays = CampaignMain.campaignMain.getIntegerConfig("MercHouseBays");
        return mercBays;
    }

    //Wiz's save code.
    @Override
    public String toString() {
        StringBuilder result = new StringBuilder();
        result.append("[M]");
        result.append(super.toString());
        //Also save the contracts
        //First check all contracts if they're legal and delete illegal ones
        for (ContractInfo contract : List.copyOf(getOutstandingContracts().values())) {
            if (!contract.isLegal()) {
                getOutstandingContracts().values().remove(contract);
            }
        }
        //Store the contracts to the Save
        result.append(getOutstandingContracts().size());
        result.append("|");
        java.util.Enumeration<ContractInfo> e = getOutstandingContracts().elements();
        while (e.hasMoreElements()) {
            ContractInfo ci = e.nextElement();
            result.append(ci.toString());
            result.append("|");
        }
        return result.toString();
    }

    public java.util.Hashtable<String, ContractInfo> getOutstandingContracts() {
        return OutstandingContracts;
    }

    public void setOutstandingContracts(java.util.Hashtable<String, ContractInfo> h) {
        OutstandingContracts = h;
    }

    /**
     * A method which overrides SHouse's getDistance. returns distance in terms of employer's reach, or a maxval if a
     * merc has no employer.
     *
     * @param sPlanet - planet one is attempting to reach
     * @param player  - used to draw out contract info, ascertain employer
     *
     * @return int - distance to the planet being checked
     */
    @Override
    public int getDistanceTo(SPlanet sPlanet, SPlayer player) {
        if (this.getHouseFightingFor(player).isMercHouse()) {
            return Integer.MAX_VALUE - 2;
        }
        //else
        return this.getHouseFightingFor(player).getDistanceTo(sPlanet, player);
    }

    /**
     * A method which adds a player contract to the OutstandingContracts hash
     *
     * @param cToAdd - contract to add to the hash
     * @param player - SPlayer to use as key in hash
     */
    public void setContract(ContractInfo cToAdd, SPlayer player) {
        //add contract to hash, with player as key.
        getOutstandingContracts().put(player.getName().toLowerCase(), cToAdd);
        setOutstandingContracts(getOutstandingContracts());
        SaveGroup.addFaction(this);
    }

    /**
     * A method which deletes contracts, making players employable as a result
     *
     * @param player - an SPlayer player, used as a key to search hash for the contract
     *
     * @return boolean - boolean indicating whether or not a contract was removed
     */
    public boolean endContract(SPlayer player) {
        boolean terminated = false;
        if (getOutstandingContracts().containsKey(player.getName().toLowerCase())) { // proced to remove
            getOutstandingContracts().remove(player.getName().toLowerCase());
            //and then add the player to the potential hires list
            //UnemployedPlayers.put(player, player.getName());
            //and set a boolean to return..
            terminated = true;
            // the payment is saved at the end of the action, so the contract must be, too
            SaveGroup.addFaction(this);
        }//end if(contract exists to terminate)
        return terminated;
    }

    /**
     * Ends the contract of a mercenary early. The half of the payment that was held back returns to the player who
     * offered the contract, or to the employing faction if that player is gone.
     *
     * @param player the mercenary
     *
     * @return the amount that was paid back; 0 without a contract
     */
    public int endContractWithRefund(SPlayer player) {
        ContractInfo contract = getContractInfo(player);
        if (contract == null) {
            return 0;
        }
        endContract(player);
        return refund(contract);
    }

    private static int refund(ContractInfo contract) {
        // the mercenary got the other half, or 1 less, with the acceptance
        int refund = contract.getPayment() / 2;
        SPlayer offeringPlayer = contract.getOfferingPlayer();
        SHouse employer = contract.getEmployingHouse();
        if (offeringPlayer != null) {
            offeringPlayer.addMoney(refund);
        } else if (employer != null) {
            employer.setMoney(employer.getMoney() + refund);
        }
        return refund;
    }

    /**
     * Ends a contract because its employer leaves the campaign, with the same refund as
     * {@link #endContractWithRefund(SPlayer)}, and tells the mercenary.
     *
     * @param contract the contract, which can belong to a player who is offline
     */
    public void endContractOfEmployer(ContractInfo contract) {
        getOutstandingContracts().values().remove(contract);
        SaveGroup.addFaction(this);
        refund(contract);
        String mercenary = contract.getPlayerName();
        CampaignMain.campaignMain.toUser("AM:" + getText("contract.employerLeft", contract.getEmployingFactionName()),
              mercenary,
              true);
        CampaignMain.campaignMain.toUser("PL|SHFF|" + getName(), mercenary, false);
    }

    /**
     * Removes a player, whose contract ends with a refund for the employer. Offers to this player are withdrawn.
     */
    @Override
    public void removePlayer(SPlayer player, boolean donateMeks) {
        if (player != null) {
            ContractInfo contract = getContractInfo(player);
            if (contract != null) {
                int refund = endContractWithRefund(player);
                CampaignMain.campaignMain.toUser("AM:" + getText("contract.mercenaryLeft", player.getName(),
                            CampaignMain.campaignMain.moneyOrFluMessage(true, true, refund)),
                      contract.getOfferingPlayerName(),
                      true);
            }
            CampaignMain.campaignMain.getUnresolvedContracts()
                  .removeIf(offer -> offer.getPlayerName().equalsIgnoreCase(player.getName()));
        }
        super.removePlayer(player, donateMeks);
    }

    private static String getText(String key, Object... arguments) {
        return MessageFormat.format(MESSAGES.getString(key), arguments);
    }

    /**
     * A method which returns the contract a given player is performing
     *
     * @param player - a player to search hash with
     *
     * @return ContractInfo - the player's contract
     */
    public ContractInfo getContractInfo(SPlayer player) {
        ContractInfo currentContract = null;
        currentContract = getOutstandingContracts().get(player.getName().toLowerCase());
        return currentContract;
    }

    /**
     * Mercs get no welfare, instead a loan rec. urgru 11/11/02
     * <p>
     * A method which overrides standard faction welfare, removing financial assistance for mercs.
     *
     * @param sPlayer - player being checked
     *
     * @return string - a string, indicating result of welfare check
     */
    public String payWelfare(SPlayer sPlayer) {
        String s = "";
        if (sPlayer.getMoney() < 30) {
            s = "You're running low on funds. It may be time to secure a loan.";
        } else {
            s = "";
        }//end else
        return s;
    }//end merc modified welfare

    public boolean canConquerPlanets() {
        return false;
    }

}//end MercHouse
