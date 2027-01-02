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

package mekwars.common.gui.models;

import java.awt.Component;
import java.awt.Dimension;
import java.awt.Graphics;
import java.awt.Point;
import java.awt.Rectangle;
import java.io.Serial;
import javax.swing.JLabel;
import javax.swing.JTable;
import javax.swing.ListSelectionModel;
import javax.swing.UIManager;
import javax.swing.table.TableCellRenderer;

import mekwars.common.gui.WindowParts;

/**
 * The armies and the hangar of the headquarters. Each of them has a heading, and boxes with the units below it. Columns 1
 * and up are the boxes. Everything else belongs to column 0, which stands for the whole army or hangar. The table has as
 * many boxes in a row as fit into the window, but not more than the player has chosen.
 */
public class UnitTable extends JTable {
    @Serial
    private static final long serialVersionUID = 1L;

    private static final int MARGIN = 8;
    private static final int GAP = 8;
    private static final int HEADING_HEIGHT = 28;
    private static final int LINE_GAP = 14;

    private final Renderer renderer;

    /** @param model the units to show */
    public UnitTable(MekTableModel model) {
        super(model);
        renderer = model.getRenderer();
        setTableHeader(null);
        setCellSelectionEnabled(true);
        setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
    }

    private MekTableModel getUnits() {
        return (MekTableModel) getModel();
    }

    private int getUnitRowHeight(int row) {
        return (getUnits().isFirstRow(row) ? HEADING_HEIGHT : 0) + renderer.getBoxSize().height + GAP;
    }

    private int getRowTop(int row) {
        int top = 0;
        for (int i = 0; i < row; i++) {
            top += getUnitRowHeight(i);
        }
        return top;
    }

    /** @return the row at a point; what is below the last row belongs to it */
    @Override
    public int rowAtPoint(Point point) {
        if (point.y < 0) {
            return -1;
        }
        int bottom = 0;
        for (int row = 0; row < getRowCount(); row++) {
            bottom += getUnitRowHeight(row);
            if (point.y < bottom) {
                return row;
            }
        }
        return getRowCount() - 1;
    }

    /** @return the column of the box at a point, or 0 if there is none */
    @Override
    public int columnAtPoint(Point point) {
        int row = rowAtPoint(point);
        if ((row < 0) || (point.x < MARGIN)) {
            return 0;
        }
        int boxTop = getCellRect(row, 1, false).y;
        int column = ((point.x - MARGIN) / (renderer.getBoxSize().width + GAP)) + 1;
        boolean isBeside = (point.y < boxTop) || (point.y >= (boxTop + renderer.getBoxSize().height + GAP));
        return (isBeside || (column >= getColumnCount())) ? 0 : column;
    }

    @Override
    public Rectangle getCellRect(int row, int column, boolean includeSpacing) {
        if ((row < 0) || (column < 0) || (row >= getRowCount())) {
            return new Rectangle();
        }
        int top = getRowTop(row);
        int headingHeight = getUnits().isFirstRow(row) ? HEADING_HEIGHT : 0;
        if (column == 0) {
            return new Rectangle(0, top, getWidth(), headingHeight);
        }
        return new Rectangle(MARGIN + ((column - 1) * (renderer.getBoxSize().width + GAP)), top + headingHeight,
              renderer.getBoxSize().width, renderer.getBoxSize().height);
    }

    @Override
    public TableCellRenderer getCellRenderer(int row, int column) {
        return renderer;
    }

    @Override
    public Dimension getPreferredSize() {
        return new Dimension(MARGIN + renderer.getBoxSize().width + GAP, getRowTop(getRowCount()));
    }

    @Override
    public boolean getScrollableTracksViewportWidth() {
        return true;
    }

    @Override
    public boolean getScrollableTracksViewportHeight() {
        return (getParent() != null) && (getParent().getHeight() > getPreferredSize().height);
    }

    @Override
    public int getScrollableUnitIncrement(Rectangle visible, int orientation, int direction) {
        return (renderer.getBoxSize().height + GAP) / 2;
    }

    @Override
    public void setBounds(int x, int y, int width, int height) {
        super.setBounds(x, y, width, height);
        if (width > 0) {
            getUnits().setUnitsThatFit((width - MARGIN) / (renderer.getBoxSize().width + GAP));
        }
    }

    @Override
    protected void paintComponent(Graphics graphics) {
        graphics.setColor(UIManager.getColor("Panel.background"));
        graphics.fillRect(0, 0, getWidth(), getHeight());
        Rectangle clip = graphics.getClipBounds();
        int top = 0;
        for (int row = 0; row < getRowCount(); row++) {
            int height = getUnitRowHeight(row);
            if (clip.intersects(new Rectangle(0, top, getWidth(), height))) {
                paintRow(graphics, clip, row);
            }
            top += height;
        }
    }

    private void paintRow(Graphics graphics, Rectangle clip, int row) {
        if (getUnits().isFirstRow(row)) {
            paintHeading(graphics, row);
        }
        for (int column = 1; column < getColumnCount(); column++) {
            Rectangle box = getCellRect(row, column, false);
            if (clip.intersects(box)) {
                paint(graphics, renderer.getTableCellRendererComponent(this, null, false, false, row, column), box);
            }
        }
    }

    private void paintHeading(Graphics graphics, int row) {
        Rectangle area = getCellRect(row, 0, false);
        JLabel heading = WindowParts.createHeading(getUnits().getHeading(row));
        Dimension size = heading.getPreferredSize();
        int headingWidth = size.width + WindowParts.TEXT_PADDING;
        paint(graphics, heading, new Rectangle(0, area.y, headingWidth, area.height));

        JLabel note = WindowParts.createNote(getUnits().getNote(row));
        int noteWidth = note.getPreferredSize().width;
        int lineStart = headingWidth + LINE_GAP;
        int noteStart = area.width - noteWidth - MARGIN;
        if (noteStart < lineStart) {
            return;
        }
        paint(graphics, note, new Rectangle(noteStart, area.y, noteWidth, area.height));
        int lineEnd = noteStart - LINE_GAP;
        if (lineEnd > lineStart) {
            graphics.setColor(UIManager.getColor("Component.borderColor"));
            graphics.drawLine(lineStart, area.y + (area.height / 2), lineEnd, area.y + (area.height / 2));
        }
    }

    private static void paint(Graphics graphics, Component component, Rectangle area) {
        component.setSize(area.getSize());
        Graphics part = graphics.create(area.x, area.y, area.width, area.height);
        component.paint(part);
        part.dispose();
    }
}
