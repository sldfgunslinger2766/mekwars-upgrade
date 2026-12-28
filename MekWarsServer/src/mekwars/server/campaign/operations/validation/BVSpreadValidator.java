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
 * MekWars - Copyright (C) 2013
 *
 * Original author - Spork (billypinhead@users.sourceforge.net)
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
package mekwars.server.campaign.operations.validation;

import mekwars.common.campaign.operations.Operation;
import megamek.logging.MMLogger;

/**
 * @author Spork
 * @version 1.0
 * @since 2013-06-19
 *       <p>
 *       Abstract class to validate unit spreads based on BV
 */
public abstract class BVSpreadValidator implements I_SpreadValidator {
    private static final MMLogger LOGGER = MMLogger.create(BVSpreadValidator.class);
    protected int maxAllowedSpread = 0;
    protected int minAllowedSpread = 99999;
    protected int maxActualBV = 0;
    protected int minActualBV = 99999;
    protected int validatorType;
    protected int error = I_SpreadValidator.ERROR_UNKNOWN;
    private int validatorClass;
    private boolean debug = false;

    @Override
    public boolean validate(mekwars.server.campaign.SArmy a, Operation o) {
        setMinActual(a, o);
        setMaxActual(a, o);

        calcError();

        if (debug) {
            logDebugInfo(a, o);
        }

        if (getError() == I_SpreadValidator.ERROR_NONE) {
            return true;
        } else {
            return false;
        }
    }

    @Override
    public void setMaxActual(mekwars.server.campaign.SArmy a, Operation o) {
        maxActualBV = BVSpreadCalculator.calcMax(a,
              o.getBooleanValue("CountSupportUnitsForSpread"),
              o.getBooleanValue("CountInfForSpread"),
              o.getBooleanValue("CountVehsForSpread"),
              o.getBooleanValue("CountAerosForSpread"),
              o.getBooleanValue("CountProtosForSpread"),
              o.getBooleanValue("IgnorePilotsForBVSpread"));
    }

    /**
     * Calculates the error for Validate()'s results
     */
    protected void calcError() {
        int spread = getMaxActual() - getMinActual();
        int spreadError;

        if (spread > getMaxAllowed()) {
            spreadError = I_SpreadValidator.ERROR_SPREAD_TOO_LARGE;
        } else if (spread < getMinAllowed()) {
            spreadError = I_SpreadValidator.ERROR_SPREAD_TOO_SMALL;
        } else if ((spread >= getMinAllowed()) && (spread <= getMaxAllowed())) {
            spreadError = I_SpreadValidator.ERROR_NONE;
        } else {
            spreadError = I_SpreadValidator.ERROR_UNKNOWN;
        }
        setError(spreadError);
    }

    @Override
    public void setMinActual(mekwars.server.campaign.SArmy a, Operation o) {
        minActualBV = BVSpreadCalculator.calcMin(a,
              o.getBooleanValue("CountSupportUnitsForSpread"),
              o.getBooleanValue("CountInfForSpread"),
              o.getBooleanValue("CountVehsForSpread"),
              o.getBooleanValue("CountAerosForSpread"),
              o.getBooleanValue("CountProtosForSpread"),
              o.getBooleanValue("IgnorePilotsForBVSpread"));
    }

    protected void logDebugInfo(mekwars.server.campaign.SArmy a, Operation o) {
        StringBuilder s = new StringBuilder("BVSpreadValidator Debug :\n");
        s.append("\tPlayer: " + a.getPlayerName() + "\n");
        s.append("\tOperation: " + o.getName() + "\n");
        s.append("\tValidatorClass: " + validatorClass + "\n");
        s.append("\tArmy: " + a.getDescription(true) + "\n");
        s.append("\tMin/Max Allowed Spread: " + minAllowedSpread + "/" + maxAllowedSpread + "\n");
        s.append("\tMin/Max Actual BV:  " + minActualBV + "/" + maxActualBV + "\n");
        s.append("\tSpread: " + getSpread() + "\n");
        s.append("\tErrorLevel Returned: " + getError());
        LOGGER.debug(s.toString());
    }

    @Override
    public void setMaxAllowed(int max) {
        maxAllowedSpread = max;
    }

    /**
     * Sets the class of the Validator. This is a specific bit of info potentially unnecessary.  Probably could just be
     * done through an instanceof call.  I'll think about this and probably will kill it going forward.
     *
     * @param type ISpreadValidator.VALIDATOR_CLASS_*
     */
    protected void setValidatorClass(int type) {
        validatorClass = type;
    }

    @Override
    public void setMinAllowed(int min) {
        minAllowedSpread = min;
    }

    @Override
    public int getMaxAllowed() {
        return maxAllowedSpread;
    }

    @Override
    public int getMinAllowed() {
        return minAllowedSpread;
    }

    @Override
    public int getMinActual() {
        return minActualBV;
    }

    @Override
    public int getMaxActual() {
        return maxActualBV;
    }

    @Override
    public int getSpreadType() {
        return validatorType;
    }

    @Override
    public void setSpreadType(int type) {
        validatorType = type;
    }

    /**
     * Sets the error level for Validate's results
     *
     * @param e ISpreadValidator.ERROR_*
     */
    protected void setError(int e) {
        error = e;
    }



    @Override
    public int getError() {
        return error;
    }



    @Override
    public void setDebug(boolean d) {
        debug = d;
    }

    @Override
    public int getSpread() {
        return getMaxActual() - getMinActual();
    }





    @Override
    public boolean getDebug() {
        return debug;
    }

}
