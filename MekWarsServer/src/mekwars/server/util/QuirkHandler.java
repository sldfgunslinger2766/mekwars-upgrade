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

package mekwars.server.util;

import java.util.Enumeration;
import java.util.StringJoiner;

import megamek.common.options.IOption;
import megamek.common.options.IOptionGroup;
import megamek.logging.MMLogger;
import mekwars.server.campaign.CampaignMain;
import mekwars.server.campaign.SUnit;

//@Salient this is a wrapper class for MM's QuirksHandler
/**
 * Reads the quirks of units, which are the special properties that MegaMek gives them, and makes lists of them for
 * players and for saved data.
 */
public class QuirkHandler {
    private static final MMLogger LOGGER = MMLogger.create(QuirkHandler.class);
    private static QuirkHandler handler;

    protected QuirkHandler() {
    }

    public static QuirkHandler getInstance() {
        if (handler == null) {
            try {
                handler = new QuirkHandler();
            } catch (Exception e) {
                LOGGER.error(e);
            }
        }

        return handler;
    }

    public void setQuirks(SUnit unit) {
        if (CampaignMain.campaignMain.getBooleanConfig("EnableQuirks")) {
            LOGGER.debug(String.format("%s %s Quirks: %s", unit.getModelName(), unit.getId(), returnQuirkList(unit)));
        }
    }

    /**
     * @return quirksList
     */
    public String returnQuirkList(SUnit unit) {
        StringJoiner quirksList = new StringJoiner("&");

        for (Enumeration<IOptionGroup> optionGroups = unit.getEntity().getQuirks().getGroups();
              optionGroups.hasMoreElements(); ) {
            IOptionGroup group = optionGroups.nextElement();
            if (unit.getEntity().getQuirks().count(group.getKey()) > 0) {
                for (Enumeration<IOption> options = group.getOptions(); options.hasMoreElements(); ) {
                    IOption option = options.nextElement();

                    if (option != null && option.booleanValue()) {
                        quirksList.add(option.getName());
                    }
                }
            }
        }

        if (StringUtil.isNullOrEmpty(quirksList.toString())) {
            quirksList.add("None");
        }

        return quirksList.toString();
    }

    /**
     * @return quirksList
     */
    public String returnQuirkSave(SUnit unit) {
        if (CampaignMain.campaignMain.getBooleanConfig("EnableQuirks")) {
            StringJoiner quirksList = new StringJoiner("!");
            quirksList.add(returnHtmlQuirkList(unit));
            quirksList.add(returnQuirkList(unit));

            LOGGER.debug(String.format("%s: %s", unit.getVerboseModelName(), quirksList.toString()));

            return quirksList.toString(); // if a unit has no quirks, it will return a "!"
        }

        return " ";
    }

    /**
     * @return quirksList
     */
    public String returnHtmlQuirkList(SUnit unit) {
        StringJoiner quirksList = new StringJoiner("<br>*");

        for (Enumeration<IOptionGroup> optionGroups = unit.getEntity().getQuirks().getGroups();
              optionGroups.hasMoreElements(); ) {
            IOptionGroup group = optionGroups.nextElement();

            if (unit.getEntity().getQuirks().count(group.getKey()) > 0) {
                for (Enumeration<IOption> options = group.getOptions(); options.hasMoreElements(); ) {
                    IOption option = options.nextElement();
                    if (option != null && option.booleanValue()) {
                        quirksList.add(option.getDisplayableNameWithValue());
                    }
                }
            }
        }

        if (StringUtil.isNullOrEmpty(quirksList.toString())) {
            quirksList.add("None");
        }

        return quirksList.toString();
    }

    public boolean hasQuirks(SUnit unit) {
        for (Enumeration<IOptionGroup> optionGroups = unit.getEntity().getQuirks().getGroups();
              optionGroups.hasMoreElements(); ) {
            IOptionGroup group = optionGroups.nextElement();

            if (unit.getEntity().getQuirks().count(group.getKey()) > 0) {
                for (Enumeration<IOption> options = group.getOptions(); options.hasMoreElements(); ) {
                    IOption option = options.nextElement();

                    if (option != null && option.booleanValue()) {
                        return true;
                    }
                }
            }
        }
        return false;
    }
}

