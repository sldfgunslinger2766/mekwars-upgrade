/*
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

package mekwars.common.gui;

import java.awt.Color;
import java.awt.Component;
import java.awt.Dimension;
import java.awt.Font;
import java.io.Serial;
import java.text.MessageFormat;
import java.util.ResourceBundle;
import javax.swing.BorderFactory;
import javax.swing.BoxLayout;
import javax.swing.JLabel;
import javax.swing.JList;
import javax.swing.JPanel;
import javax.swing.ListCellRenderer;
import javax.swing.UIManager;

import jakarta.annotation.Nullable;
import mekwars.common.campaign.CUser;
import mekwars.common.campaign.clientutils.protocol.IClient;
import mekwars.common.gui.StatusColors.Meaning;
import mekwars.common.gui.models.CUserListModel;

/**
 * Draws the users of the list beside the main window: the name, the faction and what the player is doing. Players who
 * look for a game stand out. A mark before the name shows the staff, and one behind it users that the player has muted or
 * does not want to play with. While the player is not logged in, the list has only the names.
 */
public class UserListCellRenderer extends JPanel implements ListCellRenderer<CUser> {
    private static final ResourceBundle MESSAGES =
          ResourceBundle.getBundle("mekwars.common.gui.UserListCellRenderer");

    @Serial
    private static final long serialVersionUID = 4400213401819469963L;

    private static final String ACTIVE_SYMBOL = "\u25CF ";
    private static final int LEVEL_MODERATOR = 30;
    private static final int LEVEL_ADMIN = 100;
    private static final int LEVEL_OWNER = 200;

    private final IClient client;
    private final CUserListModel model;
    private final JLabel nameLabel = new JLabel();
    private final JLabel factionLabel = new JLabel();
    private final JLabel stateLabel = new JLabel();
    private boolean isLoggedIn = false;
    private boolean hasBoldNames;
    private boolean hasFactionColors;
    private boolean hasSymbols;

    /** @param model the users of the list */
    public UserListCellRenderer(CUserListModel model) {
        this.model = model;
        client = model.getClient();
        setLayout(new BoxLayout(this, BoxLayout.Y_AXIS));
        setBorder(BorderFactory.createEmptyBorder(4, 8, 5, 4));
        for (JLabel label : new JLabel[] { nameLabel, factionLabel, stateLabel }) {
            // the whole width, as drawn text can be wider than Swing expects
            label.setMaximumSize(new Dimension(Short.MAX_VALUE, Short.MAX_VALUE));
            // user names must not become HTML
            label.putClientProperty("html.disable", true);
            add(label);
        }
        refreshParams();
    }

    /** @param loggedIn {@code true} if the player is logged in and sees more than the names of the users */
    public void setLoggedIn(boolean loggedIn) {
        isLoggedIn = loggedIn;
    }

    /** Reads the settings of the player for this list again. */
    public void refreshParams() {
        hasBoldNames = client.getConfig().isParam("USER_LIST_BOLD");
        hasFactionColors = client.getConfig().isParam("USER_LIST_COLOR");
        hasSymbols = client.getConfig().isParam("USER_LIST_IMAGE");
    }

    @Override
    public Component getListCellRendererComponent(JList<? extends CUser> list, @Nullable CUser value, int index,
          boolean isSelected, boolean cellHasFocus) {
        CUser user = model.getUser(index);
        if (user == null) {
            user = value;
        }
        if (user == null) {
            nameLabel.setText(" ");
            factionLabel.setVisible(false);
            stateLabel.setVisible(false);
            return this;
        }

        Color background = isSelected ? list.getSelectionBackground() : UIManager.getColor("Panel.background");
        setBackground(background);
        boolean isInCampaign = isLoggedIn && (user.getStatus() != IClient.STATUS_LOGGED_OUT);
        boolean isActive = isInCampaign && (user.getStatus() == IClient.STATUS_ACTIVE);
        Color muted = ClientTheme.readable(WindowParts.getMutedColor(), background);
        Color active = StatusColors.parse(client.getConfigParam(StatusColors.SETTING))
                             .getColor(Meaning.GOOD, background);
        Font font = UIManager.getFont("Label.font");
        Font small = font.deriveFont((float) (font.getSize() - 1));

        nameLabel.setText(getNameText(user));
        nameLabel.setFont(font.deriveFont((isInCampaign && hasBoldNames) ? Font.BOLD : Font.PLAIN));
        nameLabel.setForeground(isActive ? active : ClientTheme.readable(ClientTheme.getTextColor(), background));

        factionLabel.setVisible(isInCampaign && !user.getHouse().isBlank());
        factionLabel.setText(user.getHouse());
        factionLabel.setFont(small);
        factionLabel.setForeground(hasFactionColors ? ClientTheme.readable(user.getRGBColor(), background) : muted);

        stateLabel.setVisible(isLoggedIn);
        stateLabel.setText(((isActive && hasSymbols) ? ACTIVE_SYMBOL : "") + getStateText(user.getStatus()));
        stateLabel.setFont(small);
        stateLabel.setForeground(isActive ? active : muted);

        setToolTipText(isLoggedIn ? user.getInfo(client.getConfig().isParam("NO_IMG_IN_CHAT")) : user.getShortInfo());
        return this;
    }

    private String getStateText(int status) {
        boolean isClassic = Boolean.parseBoolean(client.getServerConfigs(IClient.CLASSIC_STATES_SETTING));
        return MESSAGES.getString(switch (status) {
            case IClient.STATUS_RESERVE -> isClassic ? "state.reserve.classic" : "state.reserve";
            case IClient.STATUS_ACTIVE -> isClassic ? "state.active.classic" : "state.active";
            case IClient.STATUS_FIGHTING -> "state.fighting";
            default -> "state.loggedOut";
        });
    }

    private String getNameText(CUser user) {
        int level = user.getUserLevel();
        String name = user.getName();
        if (level >= LEVEL_MODERATOR) {
            String hidden = user.isInvisible() ? MESSAGES.getString("name.hidden") : "";
            String key = (level >= LEVEL_OWNER) ? "name.owner" :
                               ((level >= LEVEL_ADMIN) ? "name.admin" : "name.moderator");
            name = MessageFormat.format(MESSAGES.getString(key), hidden + ' ' + name);
        }

        String lowerCaseName = user.getName().toLowerCase();
        boolean isNotPlayed = client.getPlayer().getAdminExcludes().contains(lowerCaseName) ||
                                    client.getPlayer().getPlayerExcludes().contains(lowerCaseName);
        int mutes = (level < LEVEL_ADMIN) ? countMutes(user) : 0;
        if ((mutes == 0) && !isNotPlayed) {
            return name;
        }
        String key = (mutes == 0) ? "name.noPlay" : (isNotPlayed ? "name.mutedNoPlay" : "name.muted");
        return name + ' ' + MessageFormat.format(MESSAGES.getString(key), "+".repeat(Math.max(0, mutes - 1)));
    }

    /** @return in how many kinds of chat the player has muted a user */
    private int countMutes(CUser user) {
        int mutes = countNames("IGNORE_PUBLIC", user) + countNames("IGNORE_PRIVATE", user);
        boolean isOfSameFaction = user.getHouse().equals(client.getPlayer().getHouse());
        return isOfSameFaction ? (mutes + countNames("IGNORE_HOUSE", user)) : mutes;
    }

    private int countNames(String setting, CUser user) {
        int count = 0;
        for (String name : client.getConfig().getParam(setting).split(",")) {
            if (name.strip().equalsIgnoreCase(user.getName().strip())) {
                count++;
            }
        }
        return count;
    }
}
