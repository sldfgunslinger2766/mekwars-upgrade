/*
 * Copyright (C) 2027 The MegaMek Team. All Rights Reserved.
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

package mekwars.server.campaign.commands;

import java.util.StringTokenizer;

import jakarta.annotation.Nullable;
import mekwars.common.campaign.pilot.Pilot;
import mekwars.server.campaign.CampaignMain;
import mekwars.server.campaign.SPlayer;
import mekwars.server.campaign.SUnit;
import mekwars.server.campaign.chaos.PilotCare;
import mekwars.server.campaign.pilot.SPilot;

/** Heals a wound of a pilot for support points. Without a price the player only learns what it costs. */
public class HealPilotCommand implements Command {
    private int accessLevel = 0;

    @Override
    public void process(StringTokenizer command, String userName) {
        CampaignMain campaign = CampaignMain.campaignMain;
        int userLevel = campaign.getServer().getUserLevel(userName);
        if (userLevel < accessLevel) {
            Answers.send(userName, "repairShop.noAccess", userLevel, accessLevel);
            return;
        }

        SPlayer player = campaign.getPlayer(userName);
        SPilot pilot;
        int highestPrice;
        try {
            pilot = findPilot(player, command);
            highestPrice = command.hasMoreTokens() ? Integer.parseInt(command.nextToken().trim()) : -1;
        } catch (RuntimeException ex) {
            Answers.send(userName, "repairShop.syntax", getSyntax());
            return;
        }
        if (pilot == null) {
            Answers.send(userName, "healPilot.notFound");
            return;
        }
        PilotCare.heal(player, pilot, highestPrice);
    }

    @Nullable
    private static SPilot findPilot(SPlayer player, StringTokenizer command) {
        String place = command.nextToken().trim();
        int number = Integer.parseInt(command.nextToken().trim());
        return switch (place) {
            case "pilot" -> PilotCare.findPilot(player, number);
            case "unit" -> {
                SUnit unit = player.getUnit(number);
                yield ((unit == null) || unit.hasVacantPilot()) ? null : (SPilot) unit.getPilot();
            }
            case "barracks" -> {
                int weightClass = Integer.parseInt(command.nextToken().trim());
                int position = Integer.parseInt(command.nextToken().trim());
                Pilot pilot = player.getPersonalPilotQueue().getPilotQueue(number, weightClass).get(position);
                yield (SPilot) pilot;
            }
            default -> throw new IllegalArgumentException("Unknown place: " + place);
        };
    }

    @Override
    public int getExecutionLevel() {
        return accessLevel;
    }

    @Override
    public void setExecutionLevel(int level) {
        accessLevel = level;
    }

    @Override
    public String getSyntax() {
        return "unit#Unit ID#Highest price or barracks#Unit type#Weight class#Position#Highest price";
    }
}
