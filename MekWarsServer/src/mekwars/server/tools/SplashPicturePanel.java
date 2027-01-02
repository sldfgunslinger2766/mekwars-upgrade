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

package mekwars.server.tools;

import java.awt.Dimension;
import java.awt.FlowLayout;
import java.awt.Image;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.io.Serial;
import java.nio.file.Path;
import javax.swing.BorderFactory;
import javax.swing.ImageIcon;
import javax.swing.JButton;
import javax.swing.JFileChooser;
import javax.swing.JLabel;
import javax.swing.JOptionPane;
import javax.swing.JPanel;
import javax.swing.SwingConstants;
import javax.swing.UIManager;
import javax.swing.filechooser.FileNameExtensionFilter;

import jakarta.annotation.Nullable;
import megamek.logging.MMLogger;

/** Lets the operator choose the picture on the splash screen of the clients, and shows a small preview of it. */
class SplashPicturePanel extends JPanel {
    @Serial
    private static final long serialVersionUID = 1L;
    private static final MMLogger LOGGER = MMLogger.create(SplashPicturePanel.class);
    private static final int PREVIEW_SIZE = 96;

    private final JLabel preview = new JLabel("", SwingConstants.CENTER);
    private final JButton standardButton = new JButton(FactionGeneratorMessages.get("wizard.splash.standard"));
    private transient BufferedImage picture;

    SplashPicturePanel() {
        super(new FlowLayout(FlowLayout.LEADING, 4, 0));
        preview.setPreferredSize(new Dimension(PREVIEW_SIZE + 4, PREVIEW_SIZE + 4));
        preview.setBorder(BorderFactory.createLineBorder(UIManager.getColor("Component.borderColor")));
        JButton chooseButton = new JButton(FactionGeneratorMessages.get("wizard.splash.choose"));
        chooseButton.setToolTipText(FactionGeneratorMessages.get("wizard.splash.tooltip"));
        chooseButton.addActionListener(event -> choose());
        standardButton.addActionListener(event -> setPicture(null));
        add(preview);
        add(chooseButton);
        add(standardButton);
        setPicture(null);
    }

    /** @return the chosen picture, or {@code null} for the one that the clients come with */
    @Nullable BufferedImage getPicture() {
        return picture;
    }

    /** @param picture the picture for the clients, or {@code null} for the one that they come with */
    final void setPicture(@Nullable BufferedImage picture) {
        this.picture = picture;
        preview.setText((picture == null) ? FactionGeneratorMessages.get("wizard.splash.preview") : "");
        preview.setIcon((picture == null) ? null : createPreview(picture));
        standardButton.setEnabled(picture != null);
    }

    private static ImageIcon createPreview(BufferedImage picture) {
        double scale = (double) PREVIEW_SIZE / Math.max(picture.getWidth(), picture.getHeight());
        int width = Math.max(1, (int) Math.round(picture.getWidth() * scale));
        int height = Math.max(1, (int) Math.round(picture.getHeight() * scale));
        return new ImageIcon(picture.getScaledInstance(width, height, Image.SCALE_SMOOTH));
    }

    private void choose() {
        JFileChooser chooser = new JFileChooser();
        chooser.setDialogTitle(FactionGeneratorMessages.get("wizard.splash.chooser.title"));
        chooser.setFileFilter(new FileNameExtensionFilter(FactionGeneratorMessages.get("wizard.splash.chooser.files"),
              "png", "jpg", "jpeg", "gif", "bmp"));
        if (chooser.showOpenDialog(this) != JFileChooser.APPROVE_OPTION) {
            return;
        }
        Path file = chooser.getSelectedFile().toPath();
        try {
            setPicture(SplashPicture.read(file));
        } catch (IOException exception) {
            LOGGER.warn(exception, "Could not read the picture {}", file);
            JOptionPane.showMessageDialog(this,
                  FactionGeneratorMessages.get("wizard.splash.noPicture", file.getFileName()),
                  FactionGeneratorMessages.get("wizard.title"), JOptionPane.ERROR_MESSAGE);
        }
    }
}
