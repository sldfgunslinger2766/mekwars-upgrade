/*
 * Copyright (C) 2004 Helge Richter (McWizard)
 * Copyright (C) 2026-2027 The MegaMek Team. All Rights Reserved.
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

import java.awt.BorderLayout;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Font;
import java.awt.event.ComponentAdapter;
import java.awt.event.ComponentEvent;
import java.io.Serial;
import java.text.DecimalFormat;
import java.text.MessageFormat;
import java.text.NumberFormat;
import java.util.List;
import java.util.ResourceBundle;
import javax.swing.BorderFactory;
import javax.swing.Box;
import javax.swing.BoxLayout;
import javax.swing.JButton;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;

import megamek.client.ui.WrapLayout;
import mekwars.common.campaign.CPlayer;
import mekwars.common.campaign.PlayerMonthInfo;
import mekwars.common.campaign.clientutils.protocol.IClient;
import mekwars.common.chaos.CampaignParts;
import mekwars.common.chaos.ChaosRules;
import mekwars.common.gui.WindowParts;
import mekwars.common.gui.dialogs.WarchestExchangeDialog;
import mekwars.common.util.UnitUtils;

/**
 * The bar at the top of the main window with the most important values of the player: logo, name, status, and a
 * {@link StatTile} for each value that this server uses, such as money, warchest points or the campaign month. The
 * buttons for the next steps of the player are at its right end. In a narrow window, the tiles use more than one row.
 */
public class CPlayerPanel extends JPanel {
    private static final ResourceBundle MESSAGES = ResourceBundle.getBundle("mekwars.common.gui.panels.CPlayerPanel");

    @Serial
    private static final long serialVersionUID = -7036003412110367753L;
    private static final int GAP = 6;
    private static final int STATUS_WIDTH = 140;
    private static final float NAME_TEXT = 1.3f;

    private final transient IClient client;
    private static final int GROUP_GAP = 24;

    private final transient CPlayer player;
    private final LogoView logoView = new LogoView();
    private final JPanel identity = new JPanel(new BorderLayout(2 * GAP, 0));
    private final JLabel nameLabel = new JLabel(" ");
    private final JLabel statusLabel = WindowParts.createNote(" ");
    private final JPanel tiles = new JPanel(new WrapLayout(FlowLayout.LEADING, GAP, GAP));
    private final JPanel buttons = new JPanel(new FlowLayout(FlowLayout.TRAILING, GAP, GAP));

    private final StatTile experienceTile = createTile("experience");
    /** The campaign has no reputation of players yet, so this box is still empty. */
    private final StatTile reputationTile = createTile("reputation");
    private final StatTile ratingTile = createTile("rating");
    private final StatTile moneyTile;
    private final StatTile influenceTile;
    private final StatTile supportPointsTile = createTile("supportPoints");
    private final StatTile warchestPointsTile = createTile("warchestPoints");
    private final StatTile techsTile;
    private final StatTile freeTechsTile;
    private final StatTile rewardPointsTile;
    private final StatTile freeUnitsTile = createTile("freeUnits");
    private final StatTile monthTile = createTile("month");
    /** Separate the values of the player, the points and the campaign month */
    private final Component pointsGap = Box.createRigidArea(new Dimension(GROUP_GAP, 1));
    private final Component monthGap = Box.createRigidArea(new Dimension(GROUP_GAP, 1));
    private final JButton exchangeButton = createTileButton(MESSAGES.getString("exchange"));
    private final JButton monthButton = createTileButton("");

    /** @param client knows the player and the settings of the server, which decide what the bar shows */
    public CPlayerPanel(IClient client) {
        super(new BorderLayout(GAP, 0));
        this.client = client;
        player = client.getPlayer();
        moneyTile = new StatTile(client.getServerConfigs("MoneyLongName"));
        influenceTile = new StatTile(client.getServerConfigs("FluLongName"));
        rewardPointsTile = new StatTile(client.getServerConfigs("RPLongName"));
        techsTile = createTile(client.isUsingAdvanceRepairs() ? "bays" : "techs");
        freeTechsTile = createTile(client.isUsingAdvanceRepairs() ? "idleTechs" : "paidTechs");

        nameLabel.setFont(nameLabel.getFont().deriveFont(Font.BOLD,
              Math.round(nameLabel.getFont().getSize2D() * NAME_TEXT)));
        WindowParts.addTextPadding(nameLabel);
        nameLabel.setForeground(WindowParts.getAccentColor());
        JPanel names = new JPanel();
        names.setLayout(new BoxLayout(names, BoxLayout.Y_AXIS));
        // room for the longest status, so that the tiles stay where they are when it changes
        Dimension statusSize = new Dimension(STATUS_WIDTH, 0);
        Box.Filler statusRoom = new Box.Filler(statusSize, statusSize, statusSize);
        statusRoom.setAlignmentX(LEFT_ALIGNMENT);
        names.add(statusRoom);
        names.add(Box.createVerticalGlue());
        names.add(nameLabel);
        names.add(statusLabel);
        names.add(Box.createVerticalGlue());
        identity.add(logoView, BorderLayout.WEST);
        identity.add(names, BorderLayout.CENTER);

        addTiles();
        exchangeButton.setToolTipText(MESSAGES.getString("exchange.toolTip"));
        exchangeButton.addActionListener(event -> WarchestExchangeDialog.open(this, client));
        monthButton.addActionListener(event -> changeMonth());

        setBorder(BorderFactory.createEmptyBorder(GAP, GAP, GAP, GAP));
        add(identity, BorderLayout.WEST);
        add(tiles, BorderLayout.CENTER);
        add(buttons, BorderLayout.EAST);
        // the height of the bar depends on the width of the tiles, because they can need another row
        tiles.addComponentListener(new ComponentAdapter() {
            @Override
            public void componentResized(ComponentEvent event) {
                tiles.revalidate();
            }
        });
    }

    /** @return a button that is as high as the tiles beside it */
    private JButton createTileButton(String text) {
        return new JButton(text) {
            @Override
            public Dimension getPreferredSize() {
                return new Dimension(super.getPreferredSize().width, experienceTile.getPreferredSize().height);
            }
        };
    }

    private static StatTile createTile(String nameKey) {
        return new StatTile(MESSAGES.getString(nameKey));
    }

    private void addTiles() {
        CampaignParts parts = new ChaosRules(client::getServerConfigs).getParts();
        boolean isUsingSupportPoints = parts.usesSupportPoints();
        reputationTile.setValue(MESSAGES.getString("unknownValue"));
        reputationTile.setToolTipText(MESSAGES.getString("reputation.toolTip"));
        if (isUsingSupportPoints) {
            tiles.add(experienceTile);
            tiles.add(reputationTile);
            addTile(ratingTile, !isServerSetting("HideELO"));
            tiles.add(pointsGap);
        } else {
            // a classic campaign has no reputation, and its experience belongs to the other values
            addTile(ratingTile, !isServerSetting("HideELO"));
            tiles.add(experienceTile);
        }
        addTile(moneyTile, !isUsingSupportPoints);
        addTile(influenceTile, !isUsingSupportPoints);
        addTile(warchestPointsTile, parts.usesWarchestPoints());
        // between the two kinds of points that it converts
        tiles.add(exchangeButton);
        addTile(supportPointsTile, isUsingSupportPoints);
        addTile(techsTile, !isUsingSupportPoints);
        addTile(freeTechsTile, !isUsingSupportPoints);
        addTile(rewardPointsTile, !isUsingSupportPoints && isServerSetting("ShowReward"));
        addTile(freeUnitsTile, getFreeUnitLimit() > 0);
        // the month is only visible when the server has told it
        tiles.add(monthGap);
        addTile(monthTile, isServerSetting("UseCampaignMonths"));
        tiles.add(monthButton);
        monthTile.setVisible(false);
        monthGap.setVisible(false);
        monthButton.setVisible(false);
        exchangeButton.setVisible(parts.usesWarchestPoints());
    }

    private void addTile(StatTile tile, boolean isUsed) {
        if (isUsed) {
            tiles.add(tile);
        }
    }

    private boolean isServerSetting(String name) {
        return Boolean.parseBoolean(client.getServerConfigs(name));
    }

    private int getFreeUnitLimit() {
        return Integer.parseInt(client.getServerConfigs("FreeBuild_Limit"));
    }

    /**
     * Adds the button with which the player becomes active or inactive. It belongs to the list of players, and is only here
     * while that list is hidden.
     *
     * @param button the button
     */
    void addActivateButton(JButton button) {
        if (button.getParent() != buttons) {
            buttons.add(button);
            buttons.revalidate();
        }
    }

    LogoView getLogoView() {
        return logoView;
    }

    /** Takes the logo back from the list of players, which shows it while it is visible. */
    void addLogo() {
        if (logoView.getParent() != identity) {
            logoView.setLogoSize(LogoView.SMALL);
            identity.add(logoView, BorderLayout.WEST);
            identity.revalidate();
        }
    }

    /** Shows the current values of the player. */
    public void refresh() {
        logoView.setBackgroundVisible(client.getConfig().isParam("LOGO_BACKGROUND"));
        logoView.setAddress(client.getConfig().isParam("LOGO") ? player.getMyLogo() : "");
        nameLabel.setText(player.getName());
        statusLabel.setText(client.getStatus());

        NumberFormat numbers = NumberFormat.getInstance();
        experienceTile.setValue(numbers.format(player.getExp()));
        experienceTile.setVisible(client.getConfig().isParam("SHOW_EXPERIENCE"));
        reputationTile.setVisible(client.getConfig().isParam("SHOW_REPUTATION"));
        ratingTile.setVisible(client.getConfig().isParam("SHOW_RATING"));
        pointsGap.setVisible(experienceTile.isVisible() || reputationTile.isVisible()
                                     || ((ratingTile.getParent() != null) && ratingTile.isVisible()));
        ratingTile.setValue(new DecimalFormat("###.##").format(player.getRating()));
        moneyTile.setValue(numbers.format(player.getMoney()));
        influenceTile.setValue(numbers.format(player.getInfluence()));
        supportPointsTile.setValue(numbers.format(player.getSupportPoints()));
        warchestPointsTile.setValue(numbers.format(player.getWarchest().warchestPoints()));
        refreshTechs();
        rewardPointsTile.setValue(player.getRewardPoints() + "/" + client.getServerConfigs("XPRewardCap"));
        freeUnitsTile.setValue(numbers.format(getFreeUnitLimit() - player.getMekToken()));
        showMonth();
        revalidate();
    }

    private void refreshTechs() {
        String bays = player.getFreeBays() + "/" + player.getBays();
        String cost = client.moneyOrFluMessage(true, true, player.getTechCost());
        if (!client.isUsingAdvanceRepairs()) {
            techsTile.setValue(bays);
            freeTechsTile.setValue(player.getTechs() + " (" + cost + ")");
            return;
        }
        techsTile.setValue(bays + " (" + cost + ")");
        List<Integer> techs = player.getAvailableTechs();
        // the list is empty until the server has sent the player
        if (techs.size() > UnitUtils.TECH_ELITE) {
            freeTechsTile.setValue(techs.get(UnitUtils.TECH_GREEN) + "/" + techs.get(UnitUtils.TECH_REG) + "/"
                  + techs.get(UnitUtils.TECH_VET) + "/" + techs.get(UnitUtils.TECH_ELITE));
            freeTechsTile.setToolTipText(MESSAGES.getString("idleTechs.toolTip"));
        }
    }

    private void showMonth() {
        if (!isServerSetting("UseCampaignMonths")) {
            return;
        }
        PlayerMonthInfo month = player.getCampaignMonth();
        monthTile.setVisible(month.isKnown());
        monthGap.setVisible(month.isKnown());
        monthButton.setVisible(month.isDowntime() || month.isPause() || month.canSitOut());
        String number = String.valueOf(month.number());
        String next = String.valueOf(month.number() + 1);
        monthTile.setValue(MessageFormat.format(MESSAGES.getString(getStateKey(month)), number, month.battlesLeft()));
        String buttonKey = getButtonKey(month);
        monthButton.setText(MessageFormat.format(MESSAGES.getString(buttonKey), next));
        monthButton.setToolTipText(MESSAGES.getString(buttonKey + ".toolTip"));
    }

    private static String getStateKey(PlayerMonthInfo month) {
        if (month.isDowntime()) {
            return "month.downtime";
        } else if (month.isPause()) {
            return "month.pause";
        }
        return (month.battlesLeft() > 1) ? "month.readyBattles" : "month.ready";
    }

    /** @return the key of the texts for the step that is possible now */
    private static String getButtonKey(PlayerMonthInfo month) {
        if (month.isDowntime()) {
            return "month.advance";
        }
        return month.isPause() ? "month.end" : "month.sitOut";
    }

    private static String getCommand(PlayerMonthInfo month) {
        if (month.isDowntime()) {
            return "c advancemonth";
        }
        return month.isPause() ? "c endmonth" : "c sitout";
    }

    /** Asks the player, because none of these steps can be undone, and tells the server. */
    private void changeMonth() {
        PlayerMonthInfo month = player.getCampaignMonth();
        String key = getButtonKey(month);
        int answer = JOptionPane.showConfirmDialog(this, MESSAGES.getString(key + ".question"),
              MESSAGES.getString("month.title"), JOptionPane.YES_NO_OPTION);
        if (answer == JOptionPane.YES_OPTION) {
            client.sendChat(IClient.CAMPAIGN_PREFIX + getCommand(month));
        }
    }

    /**
     * Does nothing: the bar does not show the next tick any more.
     *
     * @param nextTick when the next tick of the campaign is
     * @deprecated there is no replacement
     */
    @Deprecated(since = "0.8.0", forRemoval = true)
    public void setNextTick(long nextTick) {}

    /**
     * Does nothing: the bar does not show the next tick any more.
     *
     * @deprecated there is no replacement
     */
    @Deprecated(since = "0.8.0", forRemoval = true)
    public void updateClock() {}

    JButton getMonthButton() {
        return monthButton;
    }

    JPanel getTiles() {
        return tiles;
    }

    JPanel getButtons() {
        return buttons;
    }
}
