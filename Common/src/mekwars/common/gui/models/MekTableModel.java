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

package mekwars.common.gui.models;

import java.io.Serial;
import java.text.MessageFormat;
import java.util.ArrayList;
import java.util.List;
import java.util.ResourceBundle;
import java.util.StringTokenizer;
import java.util.Vector;
import javax.swing.table.AbstractTableModel;

import megamek.codeUtilities.MathUtility;
import mekwars.common.Army;
import mekwars.common.House;
import mekwars.common.Unit;
import mekwars.common.campaign.CArmy;
import mekwars.common.campaign.CUnit;
import mekwars.common.gui.panels.CHQPanel;

/**
 * The armies and the hangar of the headquarters ({@link CHQPanel}), as {@link UnitTable} shows them. Each {@link CArmy}
 * has as many rows as its units need, and at least one. The rows of the hangar follow. Column 0 stands for the whole army
 * or hangar; the other columns have one unit each.
 */
public class MekTableModel extends AbstractTableModel {
    private static final ResourceBundle MESSAGES =
          ResourceBundle.getBundle("mekwars.common.gui.models.MekTableModel");

    @Serial
    private static final long serialVersionUID = -7918520064078379615L;

    /** Owning HQ panel; supplies the client, player, armies, and hangar this model displays. */
    final CHQPanel chqPanel;

    private int unitsThatFit = Integer.MAX_VALUE;

    /** @param chqPanel the HQ panel this model backs */
    public MekTableModel(CHQPanel chqPanel) {
        this.chqPanel = chqPanel;
    }

    /**
     * @return true if {@code armyName} is one of the recognized "no real name set" placeholder
     * values (blank, a single space, or case-insensitively "no name"/"none"/"clear"/"untitled"), in
     * which case {@link #getValueAt(int, int)} skips displaying it as a custom army name.
     */
    private static boolean isFakeName(String armyName) {
        boolean fakeName = false;

        if (armyName.isEmpty() || armyName.equals(" ")) {
            fakeName = true;
        } else if (armyName.equalsIgnoreCase("no name")) {
            fakeName = true;
        } else if (armyName.equalsIgnoreCase("none")) {
            fakeName = true;
        } else if (armyName.equalsIgnoreCase("clear")) {
            fakeName = true;
        } else if (armyName.equalsIgnoreCase("untitled")) {
            fakeName = true;
        }
        return fakeName;
    }

    // should be based on the number of meks you can own
    /** @return total grid rows: all army blocks ({@link #getRowsForArmies()}) followed by the
     *  hangar block ({@link #getRowsForHangar()}). */
    @Override
    public int getRowCount() {
        int hangarRows = getRowsForHangar();
        int armyRows = getRowsForArmies();
        return hangarRows + armyRows;
    }

    /** @return the number of units in a row, plus one for column 0, which stands for the army or hangar */
    @Override
    public int getColumnCount() {
        int chosen = MathUtility.parseInt(chqPanel.getClient().getConfigParam("UNIT_AMOUNT"), 10);
        return Math.clamp(unitsThatFit, 1, Math.max(1, chosen)) + 1;
    }

    /**
     * Changes the number of units in a row, if the width of the window has changed.
     *
     * @param unitsThatFit the number of units that fit into the window
     */
    void setUnitsThatFit(int unitsThatFit) {
        int oldCount = getColumnCount();
        this.unitsThatFit = unitsThatFit;
        if (getColumnCount() != oldCount) {
            fireTableStructureChanged();
        }
    }

    /** @return {@code true} if an army or the hangar begins with this row, so that its heading is above the row */
    boolean isFirstRow(int row) {
        return (row == 0) || (getArmyAt(row) != getArmyAt(row - 1));
    }

    /** @return the heading of the army or hangar in column 0, and the name of a unit or nothing in the others */
    @Override
    public String getValueAt(int row, int col) {
        if (row < 0) {
            return "";
        }
        if (col == 0) {
            return isFirstRow(row) ? getHeading(row) : "";
        }
        CUnit unit = getMekAt(row, col);
        return (unit == null) ? "" : unit.getModelName();
    }

    /** @return the name of the army that this row belongs to, or of the hangar */
    String getHeading(int row) {
        CArmy army = getArmyAt(row);
        if (army == null) {
            return MESSAGES.getString("hangar");
        }
        StringBuilder heading = new StringBuilder(isFakeName(army.getName()) ? format("army", army.getID())
                                                        : format("army.named", army.getID(), army.getName()));
        if (army.isLocked()) {
            heading.append(' ').append(MESSAGES.getString("army.battle"));
        }
        if (army.isPlayerLocked()) {
            heading.append(' ').append(MESSAGES.getString("army.locked"));
        }
        if (army.isDisabled()) {
            heading.append(' ').append(MESSAGES.getString("army.disabled"));
        }
        return heading.toString();
    }

    /** @return the most important numbers of the army that this row belongs to, or of the hangar */
    String getNote(int row) {
        CArmy army = getArmyAt(row);
        if (army == null) {
            return format("units", chqPanel.getPlayer().getHangar().size()) + "   " +
                         format(chqPanel.useAdvanceRepairs() ? "freeBays" : "idleTechs",
                               chqPanel.getPlayer().getFreeBays());
        }

        List<String> notes = new ArrayList<>();
        notes.add(format("units", army.getAmountOfUnits()));
        boolean isLargerForceFaced = MathUtility.parseBoolean(
              chqPanel.getClient().getServerConfigs("UseOperationsRule"), false) &&
                                           (army.getOpForceSize() > 0) &&
                                           (army.getOpForceSize() < army.getUnits().size());
        if (isLargerForceFaced) {
            notes.add(format("bv.modified", army.getBV(),
                  Math.round(army.getBV() * army.forceSizeModifier(army.getOpForceSize()))));
        } else {
            notes.add(format("bv", army.getBV()));
        }
        notes.add(format("tons", army.getTotalTonnage()));
        if (isLargerForceFaced) {
            notes.add(format("forceSize", army.getOpForceSize()));
        }
        if (Boolean.parseBoolean(chqPanel.getClient().getServerConfigs("AllowLimiters"))) {
            notes.add(getLimits(army));
        }
        return String.join("   ", notes);
    }

    private static String getLimits(CArmy army) {
        boolean hasLower = army.getLowerLimiter() != Army.NO_LIMIT;
        boolean hasUpper = army.getUpperLimiter() != Army.NO_LIMIT;
        if (!hasLower && !hasUpper) {
            return MESSAGES.getString("limits.none");
        }
        int units = army.getAmountOfUnits();
        return format("limits",
              hasLower ? Integer.toString(Math.max(1, units - army.getLowerLimiter())) :
                    MESSAGES.getString("limits.noLower"),
              hasUpper ? Integer.toString(units + army.getUpperLimiter()) : MESSAGES.getString("limits.noUpper"));
    }

    private static String format(String key, Object... values) {
        return MessageFormat.format(MESSAGES.getString(key), values);
    }

    /** @return {@code true} if this is the first empty place of an army that can still get units */
    boolean isFreePlace(int row, int col) {
        CArmy army = getArmyAt(row);
        return (army != null) && !army.isLocked() && !army.isPlayerLocked() && (col > 0) &&
                     (((getOffset(row) + col) - 1) == army.getAmountOfUnits());
    }

    /** @return the number of skills that the pilot of a unit has besides those of all pilots of the faction */
    int getSkillCount(CUnit unit) {
        // a new player's units arrive before their faction does
        House house = chqPanel.getClient().getData().getHouseByName(chqPanel.getPlayer().getHouse());
        return (house == null) ? 0 :
                     new StringTokenizer(unit.getPilot().getSkillString(false, house.getBasePilotSkill(unit.getType())),
                           ",").countTokens();
    }

    /** @return the number of rows of the hangar; at least one, so that units can be dragged into an empty hangar */
    public int getRowsForHangar() {
        return Math.max(1, Math.ceilDiv(chqPanel.getPlayer().getHangar().size(), getColumnCount() - 1));
    }

    /** @return total grid rows consumed by all of the player's armies, summing
     *  {@link #getRowsForArmy(CArmy)} over each. */
    public int getRowsForArmies() {

        int total = 0;
        for (CArmy currA : chqPanel.getPlayer().getArmies()) {
            total += getRowsForArmy(currA);
        }

        return total;
    }

    // number of rows consumed by given army
    /** @return rows needed to lay out {@code army}'s units at {@code getColumnCount() - 1} units
     *  per row, always at least 1 (so an empty army still occupies a labeled row). */
    public int getRowsForArmy(CArmy army) {
        int toReturn = (int) Math.ceil((double) army.getAmountOfUnits() / (double) (getColumnCount() - 1));
        return Math.max(toReturn, 1);
    }

    @Override
    public String getColumnName(int col) {
        if (col == 0) {
            return "Army";
        }
        return String.format("Unit %s", col);
    }

    /**
     * Walks the player's armies in order, subtracting each one's {@link #getRowsForArmy(CArmy)}
     * from {@code row} until the remainder falls within an army's block.
     *
     * @param row grid row to resolve
     * @return the {@link CArmy} occupying that row, or {@code null} if the row is past all army
     * blocks (i.e. it's in the hangar section)
     */
    public CArmy getArmyAt(int row) {

        for (CArmy currA : chqPanel.getPlayer().getArmies()) {
            int uses = getRowsForArmy(currA);
            if (uses > row) {
                return (currA);
            }
            row -= uses;
        }

        return null;
    }

    /**
     * Computes the starting unit-index offset for the army block row that {@code row} falls into
     * (the number of unit slots consumed by the earlier rows of that same army), for use by
     * {@link #getMekAt(int, int)} when indexing into that army's unit vector.
     *
     * @param row grid row to resolve
     * @return unit-index offset within the owning army's units, or {@code 0} if {@code row} is past
     * all army blocks
     */
    public int getOffset(int row) {

        for (CArmy currA : chqPanel.getPlayer().getArmies()) {

            int uses = getRowsForArmy(currA);
            if (uses > row) {
                return row * (getColumnCount() - 1);
            }

            row -= uses;
        }

        return 0;
    }

    /**
     * Resolves the actual {@link CUnit} occupying a grid cell, or {@code null} if the cell is
     * column 0 (army/label column, never a unit), empty, or out of range. For rows within an
     * army's block, indexes into a snapshot {@link Vector} of that army's units at
     * {@code getOffset(row) + col - 1}. For hangar rows, computes a flat hangar index
     * ({@code (row - getRowsForArmies()) * (getColumnCount() - 1) + col - 1}) into the player's
     * hangar list.
     */
    public CUnit getMekAt(int row, int col) {
        if (row < 0) {
            return null;
        }
        if (col != 0) {
            if (row < getRowsForArmies()) {
                CArmy army = getArmyAt(row);
                Vector<Unit> meks = new Vector<>(army.getUnits());
                int offset = (getOffset(row) + col) - 1;

                if (offset < meks.size()) {
                    return (CUnit) meks.elementAt(offset);
                }

                return null;
            }

            int hangerNum = (((row - getRowsForArmies()) * (getColumnCount() - 1)) + col) - 1;

            if ((hangerNum >= 0) && (hangerNum < chqPanel.getPlayer().getHangar().size())) {
                return chqPanel.getPlayer().getHangar().get(hangerNum);
            }
        }
        return null;
    }

    /** Notifies listeners that the entire grid's contents may have changed (e.g. after a unit is
     *  bought/sold/moved between army and hangar). */
    public void refreshModel() {
        fireTableDataChanged();
    }

    /** @return a fresh {@link Renderer} bound to this model and the HQ panel's client. */
    public Renderer getRenderer() {
        return new Renderer(this, chqPanel.getClient());
    }

}// end MekTableModel
