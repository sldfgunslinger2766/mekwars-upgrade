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

import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.Font;
import java.awt.FontMetrics;
import java.awt.Graphics;
import java.awt.Graphics2D;
import java.awt.Image;
import java.awt.Polygon;
import java.awt.RenderingHints;
import java.io.Serial;
import java.io.Serializable;
import java.text.MessageFormat;
import java.util.ArrayList;
import java.util.List;
import java.util.ResourceBundle;
import javax.swing.JTable;
import javax.swing.UIManager;
import javax.swing.plaf.basic.BasicGraphicsUtils;
import javax.swing.table.TableCellRenderer;

import jakarta.annotation.Nullable;
import megamek.common.units.Entity;
import megamek.common.units.Infantry;
import mekwars.common.Unit;
import mekwars.common.campaign.CArmy;
import mekwars.common.campaign.CUnit;
import mekwars.common.campaign.clientutils.protocol.IClient;
import mekwars.common.campaign.pilot.Pilot;
import mekwars.common.gui.ClientTheme;
import mekwars.common.gui.MekInfo;
import mekwars.common.gui.StatusColors;
import mekwars.common.gui.StatusColors.Meaning;
import mekwars.common.gui.ToolTipTime;
import mekwars.common.gui.WindowParts;
import mekwars.common.gui.panels.CHQPanel;
import mekwars.common.util.UnitUtils;

/**
 * Draws one unit of the headquarters as a small or large box: the picture with the camouflage, the name and Battle Value,
 * the skills of the pilot, the {@link UnitState} as symbol, word and color, and the {@link DamageLevel} as a gauge. The
 * corners have the weight class and the role in the army. The tooltip
 * has the details of the unit. In column 0 it only has the tooltip of the army or hangar; {@link UnitTable} draws the
 * heading.
 */
public class Renderer extends MekInfo implements TableCellRenderer, Serializable {
    private static final ResourceBundle MESSAGES = ResourceBundle.getBundle("mekwars.common.gui.models.Renderer");
    @Serial
    private static final long serialVersionUID = -300922977373422309L;

    /** The model being rendered; used to resolve which {@link CArmy}/unit occupies each cell. */
    private final MekTableModel mekTableModel;

    /** The setting for boxes that also have the name of the pilot. */
    public static final String LARGE_BOXES_SETTING = "LARGE_UNIT_BOXES";
    /** The setting for the gauge with the damage of the unit. */
    public static final String GAUGE_SETTING = "SHOW_DAMAGE_GAUGE";
    private static final Dimension SMALL_BOX = new Dimension(166, 54);
    private static final Dimension LARGE_BOX = new Dimension(122, 112);
    private static final int SMALL_PICTURE_TOP = -3;
    private static final double SMALL_PICTURE_SCALE = 0.82;
    /** The width of the left part of a small box, with the gauge and the picture. */
    private static final int SMALL_PICTURE_WIDTH = 82;
    /** From the letter for the weight to the signs for C3 and commander */
    private static final int ROLES_DISTANCE = 11;
    private static final int PICTURE_TOP = 0;
    private static final double PICTURE_SCALE = 0.88;
    private static final int AMMO_SIGN_WIDTH = 14;
    private static final int GAUGE_STEP_WIDTH = 6;
    private static final int GAUGE_STEP_GAP = 2;
    private static final int TEXT_MARGIN = 4;
    private static final int LINE_HEIGHT = 16;
    private static final int ARC = 10;
    private static final float[] DASHES = { 4, 4 };

    private @Nullable CUnit unit;
    private @Nullable CArmy army;
    private boolean isFreePlace;
    private final boolean isLarge;
    private final boolean isGaugeVisible;
    private final boolean isScarsVisible;

    /**
     * @param mekTableModel the model this renderer will draw cells for
     * @param client        client used to resolve unit/tileset image data (passed up to {@link MekInfo})
     */
    public Renderer(MekTableModel mekTableModel, IClient client) {
        super(client);
        this.mekTableModel = mekTableModel;
        isLarge = Boolean.parseBoolean(client.getConfigParam(LARGE_BOXES_SETTING));
        isGaugeVisible = Boolean.parseBoolean(client.getConfigParam(GAUGE_SETTING));
        isScarsVisible = Boolean.parseBoolean(client.getConfigParam(DamageScars.SETTING));
    }

    /** @return the size of the box of one unit, which the player can choose */
    Dimension getBoxSize() {
        return isLarge ? LARGE_BOX : SMALL_BOX;
    }

    /** Prepares the box of one unit. */
    @Override
    public Component getTableCellRendererComponent(JTable table, Object value, boolean isSelected, boolean hasFocus,
          int row, int column) {
        prepareCell(row, column);
        return this;
    }

    /** Sets the unit, picture and tooltip of one cell. */
    private void prepareCell(int row, int column) {
        // the table asks the cell for its tooltip, not the panel around it
        setToolTipText(null);
        unit = null;
        CArmy armyAt = mekTableModel.getArmyAt(row);
        army = armyAt;
        isFreePlace = mekTableModel.isFreePlace(row, column);
        if (column == 0) {
            setToolTipText((armyAt == null) ? MESSAGES.getString("hangar.tooltip") : armyAt.getSkillInfoForDisplay());
            return;
        }
        CUnit cm = mekTableModel.getMekAt(row, column);
        if (cm != null) {
            unit = cm;
            setUnit(cm, armyAt);
        }
    }

    /** Adds the damage to the picture of the unit; infantry has none that could be seen. */
    @Override
    public void setImage(Image picture) {
        Entity entity = (isScarsVisible && (unit != null)) ? unit.getEntity() : null;
        boolean hasScars = (entity != null) && !(entity instanceof Infantry);
        super.setImage(hasScars ? DamageScars.draw(picture, DamageLevel.find(entity), unit.getId()) : picture);
    }

    /** The tooltip of a unit is built only when the window needs it, because that takes longer than to draw the unit. */
    @Override
    public String getToolTipText() {
        if (unit == null) {
            return super.getToolTipText();
        }
        // a battle changes the time
        ToolTipTime.apply(mekTableModel.chqPanel.getClient().getConfig());
        return new UnitToolTip(mekTableModel.chqPanel, unit, army).build();
    }

    /** Draws the box, or the place for another unit. */
    @Override
    public void paint(Graphics graphics) {
        Graphics2D box = (Graphics2D) graphics.create();
        box.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);
        if (unit != null) {
            paintUnit(box, unit);
        } else if (isFreePlace) {
            box.setColor(UIManager.getColor("Component.borderColor"));
            box.setStroke(new BasicStroke(1, BasicStroke.CAP_BUTT, BasicStroke.JOIN_MITER, 10, DASHES, 0));
            paintFrame(box);
            box.setFont(getSmallFont());
            box.setColor(WindowParts.getMutedColor());
            paintCentered(box, MESSAGES.getString("emptyPlace"), "", getHeight() / 2);
        }
        box.dispose();
    }

    private void paintUnit(Graphics2D box, CUnit unit) {
        Color background = UIManager.getColor("TableHeader.background");
        box.setColor(background);
        if (WindowParts.isConsole()) {
            box.fillRect(0, 0, getWidth(), getHeight());
        } else {
            box.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
            box.fillRoundRect(0, 0, getWidth() - 1, getHeight() - 1, ARC, ARC);
        }

        CHQPanel headquarters = mekTableModel.chqPanel;
        UnitState state = UnitState.find(unit, headquarters, army == null);
        boolean isUrgent = (state.getMeaning() == Meaning.WARNING) || (state.getMeaning() == Meaning.DANGER);
        Color color = StatusColors.parse(headquarters.getClient().getConfigParam(StatusColors.SETTING))
                            .getColor(state.getMeaning(), background);
        box.setColor(isUrgent ? color : UIManager.getColor("Component.borderColor"));
        paintFrame(box);
        paintUnitPicture(box);
        if (isGaugeShown()) {
            paintGauge(box, DamageLevel.find(unit.getEntity()), background);
        }

        if (isAmmoMissing(unit)) {
            paintAmmoSign(box, background);
        }

        Font small = getSmallFont();
        box.setFont(small.deriveFont(Font.BOLD));
        box.setColor(WindowParts.getMutedColor());
        int top = box.getFontMetrics().getAscent() + 2;
        BasicGraphicsUtils.drawString(this, box, getWeightLetter(unit), getLetterStart(), top);
        // a unit without a problem needs no text
        String stateText = (state == UnitState.READY) ? "" : state.getText(headquarters.getPlayer().getArmiesUnitIsIn(unit.getId()).strip(), !isLarge);
        Font stateFont = isUrgent ? small.deriveFont(Font.BOLD) : small;
        if (isLarge) {
            paintLargeBox(box, unit, stateText, stateFont, color);
        } else {
            paintSmallBox(box, unit, stateText, stateFont, color);
        }
    }

    private void paintLargeBox(Graphics2D box, CUnit unit, String stateText, Font stateFont, Color stateColor) {
        int top = box.getFontMetrics().getAscent() + 2;
        for (String role : getRoles(unit, "")) {
            float roleWidth = BasicGraphicsUtils.getStringWidth(this, box.getFontMetrics(), role);
            BasicGraphicsUtils.drawString(this, box, role, getWidth() - roleWidth - TEXT_MARGIN, top);
            top += LINE_HEIGHT - 3;
        }

        int line = getHeight() - 7;
        box.setFont(stateFont);
        box.setColor(stateColor);
        paintCentered(box, stateText, "", line);
        box.setFont(getSmallFont());
        box.setColor(ClientTheme.getTextColor());
        if (unit.hasVacantPilot()) {
            paintCentered(box, MESSAGES.getString("noPilot"), "", line - LINE_HEIGHT);
        } else {
            paintCentered(box, unit.getPilot().getName(), "  " + getSkills(unit), line - LINE_HEIGHT);
        }
        box.setFont(UIManager.getFont("Label.font").deriveFont(Font.BOLD));
        box.setColor(WindowParts.getAccentColor());
        paintCentered(box, unit.getModelName(), "  " + getBattleValue(unit), line - (2 * LINE_HEIGHT));
    }

    /** Draws the unit first, because the letter and the signs are above it. */
    private void paintUnitPicture(Graphics2D box) {
        if (isLarge) {
            paintPicture(box, PICTURE_TOP, PICTURE_SCALE);
            return;
        }
        // the picture is drawn in the middle of the box, so move it into the left part
        Graphics2D left = (Graphics2D) box.create();
        left.clipRect(1, 1, SMALL_PICTURE_WIDTH, getHeight() - 2);
        left.translate((SMALL_PICTURE_WIDTH + (2 * GAUGE_STEP_WIDTH) - getWidth()) / 2, 0);
        paintPicture(left, SMALL_PICTURE_TOP, SMALL_PICTURE_SCALE);
        left.dispose();
    }

    /** The name of the pilot is only in the tooltip, so that many units fit into the window. */
    private void paintSmallBox(Graphics2D box, CUnit unit, String stateText, Font stateFont, Color stateColor) {
        int textStart = SMALL_PICTURE_WIDTH + 2;
        int line = LINE_HEIGHT - 1;
        int space = getWidth() - textStart - TEXT_MARGIN;
        // next to the letter for the weight
        BasicGraphicsUtils.drawString(this, box, String.join(" ", getRoles(unit, ".short")),
              getLetterStart() + ROLES_DISTANCE, box.getFontMetrics().getAscent() + 2);
        box.setFont(UIManager.getFont("Label.font").deriveFont(Font.BOLD));
        box.setColor(WindowParts.getAccentColor());
        int nameSpace = isAmmoMissing(unit) ? (space - AMMO_SIGN_WIDTH - 2) : space;
        paintShortened(box, unit.getModelName(), textStart, line, nameSpace);

        box.setFont(getSmallFont());
        box.setColor(ClientTheme.getTextColor());
        String skills = unit.hasVacantPilot() ? "" : ("  " + getSkills(unit));
        BasicGraphicsUtils.drawString(this, box, getBattleValue(unit) + skills, textStart, line + LINE_HEIGHT);
        box.setFont(stateFont);
        box.setColor(stateColor);
        paintShortened(box, stateText, textStart, line + (2 * LINE_HEIGHT), space);
    }

    private void paintShortened(Graphics2D box, String text, int x, int y, int space) {
        BasicGraphicsUtils.drawString(this, box,
              BasicGraphicsUtils.getClippedString(this, box.getFontMetrics(), text, space), x, y);
    }

    private boolean isGaugeShown() {
        return isGaugeVisible && mekTableModel.chqPanel.isKeepingDamage();
    }

    /** @return where the letter for the weight starts: to the right of the gauge, if there is one */
    private int getLetterStart() {
        return isGaugeShown() ? (TEXT_MARGIN + GAUGE_STEP_WIDTH + 4) : (TEXT_MARGIN + 1);
    }

    /** Draws the damage as steps at the left: an undamaged unit has all steps, a destroyed one has none. */
    private void paintGauge(Graphics2D box, DamageLevel damage, Color background) {
        Color color = StatusColors.parse(mekTableModel.chqPanel.getClient().getConfigParam(StatusColors.SETTING))
                            .getColor(damage.getMeaning(), background);
        boolean isEmpty = damage.getFullSteps() == 0;
        int bottom = isLarge ? 56 : (getHeight() - TEXT_MARGIN);
        int stepHeight = ((bottom - TEXT_MARGIN + GAUGE_STEP_GAP) / DamageLevel.STEPS) - GAUGE_STEP_GAP;
        for (int step = 0; step < DamageLevel.STEPS; step++) {
            int y = bottom - stepHeight - (step * (stepHeight + GAUGE_STEP_GAP));
            boolean isFull = step < damage.getFullSteps();
            box.setColor((isFull || isEmpty) ? color : UIManager.getColor("Component.borderColor"));
            if (isFull) {
                box.fillRect(TEXT_MARGIN, y, GAUGE_STEP_WIDTH, stepHeight);
            } else {
                box.drawRect(TEXT_MARGIN, y, GAUGE_STEP_WIDTH - 1, stepHeight - 1);
            }
        }
    }

    /** Ammunition only counts on servers where units keep their damage. Elsewhere, all bins are full in each battle. */
    private boolean isAmmoMissing(CUnit unit) {
        return mekTableModel.chqPanel.isKeepingDamage() && (unit.getEntity() != null)
                     && !UnitUtils.hasAllAmmo(unit.getEntity());
    }

    /** Draws three cartridges, of which one is missing: the unit would go into battle without full ammunition bins. */
    private void paintAmmoSign(Graphics2D box, Color background) {
        box.setColor(StatusColors.parse(mekTableModel.chqPanel.getClient().getConfigParam(StatusColors.SETTING))
                           .getColor(Meaning.WARNING, background));
        int left = getWidth() - TEXT_MARGIN - AMMO_SIGN_WIDTH;
        int top = isLarge ? 44 : 4;
        for (int cartridge = 0; cartridge < 3; cartridge++) {
            int x = left + (cartridge * 5);
            Polygon outline = new Polygon(new int[] { x, x, x + 1, x + 2, x + 3, x + 3 },
                  new int[] { top + 11, top + 3, top, top, top + 3, top + 11 }, 6);
            if (cartridge < 2) {
                box.fillPolygon(outline);
            }
            box.drawPolygon(outline);
        }
    }

    /** @return the value of the unit with its name, such as "BV 1,299" */
    private static String getBattleValue(CUnit unit) {
        return MessageFormat.format(MESSAGES.getString("battleValue"), unit.getBVForMatch());
    }

    private void paintFrame(Graphics2D box) {
        if (WindowParts.isConsole()) {
            box.drawRect(0, 0, getWidth() - 1, getHeight() - 1);
        } else {
            box.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 1, ARC, ARC);
        }
    }

    /** Draws a line of text. If it is too long, the first part is shortened and the end stays. */
    private void paintCentered(Graphics2D box, String text, String end, int y) {
        FontMetrics metrics = box.getFontMetrics();
        int space = getWidth() - (2 * TEXT_MARGIN) - (int) Math.ceil(BasicGraphicsUtils.getStringWidth(this, metrics, end));
        String line = BasicGraphicsUtils.getClippedString(this, metrics, text, space) + end;
        float width = BasicGraphicsUtils.getStringWidth(this, metrics, line);
        BasicGraphicsUtils.drawString(this, box, line, (getWidth() - width) / 2, y);
    }

    private static Font getSmallFont() {
        Font font = UIManager.getFont("Label.font");
        return font.deriveFont((float) (font.getSize() - 1));
    }

    private String getSkills(CUnit unit) {
        Pilot pilot = unit.getPilot();
        boolean isGunneryOnly = (unit.getEntity() instanceof Infantry infantry) && !infantry.canMakeAntiMekAttacks();
        return pilot.getGunnery() + (isGunneryOnly ? "" : ("/" + pilot.getPiloting())) +
                     "*".repeat(mekTableModel.getSkillCount(unit));
    }

    private static String getWeightLetter(CUnit unit) {
        return switch (unit.getWeightClass()) {
            case Unit.LIGHT -> MESSAGES.getString("weight.light");
            case Unit.MEDIUM -> MESSAGES.getString("weight.medium");
            case Unit.HEAVY -> MESSAGES.getString("weight.heavy");
            case Unit.ASSAULT -> MESSAGES.getString("weight.assault");
            default -> "";
        };
    }

    /** @param keyEnd the end of the keys of the texts, for long or short ones */
    private List<String> getRoles(CUnit unit, String keyEnd) {
        List<String> roles = new ArrayList<>();
        if (army == null) {
            return roles;
        }
        if (unit.hasBeenC3LinkedTo(army)) {
            roles.add(MESSAGES.getString("c3Master" + keyEnd));
        } else if (army.getC3Network().get(unit.getId()) != null) {
            roles.add(MESSAGES.getString("c3Linked" + keyEnd));
        }
        if (army.isCommander(unit.getId())) {
            roles.add(MESSAGES.getString("commander" + keyEnd));
        }
        return roles;
    }
}
