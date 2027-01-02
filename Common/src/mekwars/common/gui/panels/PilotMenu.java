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

package mekwars.common.gui.panels;

import java.text.MessageFormat;
import java.util.ArrayList;
import java.util.List;
import java.util.ResourceBundle;
import javax.swing.JComponent;
import javax.swing.JMenu;
import javax.swing.JMenuItem;
import javax.swing.JPopupMenu;

import megamek.common.units.Entity;
import mekwars.common.campaign.CUnit;
import mekwars.common.campaign.clientutils.protocol.IClient;
import mekwars.common.campaign.pilot.Pilot;
import mekwars.common.chaos.PriceRules.Crew;
import mekwars.common.gui.SupportPrices;
import mekwars.common.gui.dialogs.PromotePilotDialog;
import mekwars.common.gui.panels.PersonnelPanel.PilotRow;
import mekwars.common.util.unitdamage.UnitAssessment;

/**
 * The menu of a pilot or crew in the {@link PersonnelPanel}. What is not possible now stays in the menu with the reason as
 * its tooltip.
 */
final class PilotMenu {
    private static final ResourceBundle MESSAGES = ResourceBundle.getBundle("mekwars.common.gui.panels.PilotMenu");

    private final IClient client;
    private final PilotRow row;

    /**
     * @param client the client of the player
     * @param row    the pilot or crew
     */
    PilotMenu(IClient client, PilotRow row) {
        this.client = client;
        this.row = row;
    }

    JPopupMenu create() {
        JPopupMenu menu = new JPopupMenu();
        menu.add(createAssignMenu());
        menu.add(createTrainingItem());
        SupportPrices prices = SupportPrices.find(client);
        int wounds = row.pilot().getHits();
        if (prices.hasPrices() && (wounds > 0)) {
            boolean isInUnit = (row.unit() != null) && (row.unit().getEntity() != null);
            Crew crew = isInUnit ? UnitAssessment.getCrew(row.unit().getEntity()) : Crew.MEK_PILOT;
            JMenuItem item = new JMenuItem(prices.getHealingText(crew, wounds));
            // without a price: the queue can have changed, so the server names the pilot first
            item.addActionListener(event -> send("healpilot#" + row.place()));
            menu.add(item);
        }
        return menu;
    }

    private boolean isCrew() {
        return (row.unit() != null) && !row.unit().isSinglePilotUnit();
    }

    private JMenu createAssignMenu() {
        JMenu menu = new JMenu(MESSAGES.getString(isCrew() ? "assignCrew" : "assignPilot"));
        if (isCrew()) {
            return disable(menu, "assign.crewStays");
        }
        if (!isServerSetting("AllowPersonalPilotQueues")) {
            return disable(menu, "assign.noQueues");
        }
        if (row.unit() != null) {
            JMenuItem item = new JMenuItem(MESSAGES.getString("assign.toQueue"));
            item.addActionListener(event -> send("EXP#" + row.unit().getId() + "#-1"));
            menu.add(item);
            return menu;
        }
        for (CUnit unit : findUnits()) {
            JMenuItem item = new JMenuItem(describe(unit));
            item.addActionListener(event -> send("EXP#" + unit.getId() + '#' + row.position()));
            menu.add(item);
        }
        return (menu.getItemCount() == 0) ? disable(menu, "assign.noUnit") : menu;
    }

    /** @return the units that this pilot can take over: first those without a pilot */
    private List<CUnit> findUnits() {
        List<CUnit> empty = new ArrayList<>();
        List<CUnit> occupied = new ArrayList<>();
        for (CUnit unit : new ArrayList<>(client.getPlayer().getHangar())) {
            if (unit.isSinglePilotUnit() && (unit.getType() == row.unitType())
                      && (unit.getWeightClass() == row.weightClass())) {
                (unit.hasVacantPilot() ? empty : occupied).add(unit);
            }
        }
        empty.addAll(occupied);
        return empty;
    }

    private static String describe(CUnit unit) {
        Entity entity = unit.getEntity();
        String name = (entity == null) ? unit.getModelName() : (entity.getChassis() + ' ' + entity.getModel()).strip();
        if (unit.hasVacantPilot()) {
            return format("assign.emptyUnit", name, unit.getId());
        }
        Pilot pilot = unit.getPilot();
        return format("assign.occupiedUnit", name, unit.getId(), pilot.getName(), pilot.getGunnery(), pilot.getPiloting());
    }

    private JMenuItem createTrainingItem() {
        JMenuItem item = new JMenuItem(MESSAGES.getString(isCrew() ? "trainCrew" : "trainPilot"));
        if (!isServerSetting("PlayersCanBuyPilotUpgrades")) {
            return disable(item, "train.notAllowed");
        }
        if (row.unit() == null) {
            return disable(item, "train.needsUnit");
        }
        item.addActionListener(event -> new PromotePilotDialog(client, row.unit().getId(), false));
        return item;
    }

    private static <T extends JComponent> T disable(T item, String reason) {
        item.setEnabled(false);
        item.setToolTipText(MESSAGES.getString(reason));
        return item;
    }

    private boolean isServerSetting(String setting) {
        return Boolean.parseBoolean(client.getServerConfigs(setting));
    }

    private void send(String command) {
        client.sendChat(IClient.CAMPAIGN_PREFIX + "c " + command);
    }

    private static String format(String key, Object... values) {
        return MessageFormat.format(MESSAGES.getString(key), values);
    }
}
