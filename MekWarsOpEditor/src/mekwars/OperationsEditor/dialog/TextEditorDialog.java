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
 * MekWars - Copyright (C) 2004, 2005, 2006, 2007, 2008, 2009
 *
 * This program is free software; you can redistribute it and/or modify it under the terms of the GNU General Public License as published by the Free Software
 * Foundation; either version 2 of the License, or (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful, but WITHOUT ANY WARRANTY; without even the implied warranty of MERCHANTABILITY or FITNESS FOR
 * A PARTICULAR PURPOSE. See the GNU General Public License for more details.
 */

/*
 * MechSelectorJDialog.java - Copyright (C) 2002,2004 Josh Yockey
 *
 *  This program is free software; you can redistribute it and/or modify it
 *  under the terms of the GNU General Public License as published by the Free
 *  Software Foundation; either version 2 of the License, or (at your option)
 *  any later version.
 *
 *  This program is distributed in the hope that it will be useful, but
 *  WITHOUT ANY WARRANTY; without even the implied warranty of MERCHANTABILITY
 *  or FITNESS FOR A PARTICULAR PURPOSE. See the GNU General Public License
 *  for more details.
 */

package mekwars.OperationsEditor.dialog;

import java.awt.Dimension;
import java.awt.event.ActionEvent;
import java.awt.event.ActionListener;
import java.awt.event.KeyEvent;
import java.awt.event.KeyListener;
import java.io.Serial;
import java.util.ResourceBundle;
import javax.swing.JButton;
import javax.swing.JDialog;
import javax.swing.JPanel;
import javax.swing.JTextArea;
import javax.swing.JTextField;
import javax.swing.SpringLayout;

import mekwars.common.util.SpringLayoutHelper;


/*
 * Allows a user to sort through a list of MechSummaries and select one
 */

/**
 * Window to edit a longer text, such as a message. It opens with a right click on a text field of the operation editor.
 */
public class TextEditorDialog extends JDialog implements ActionListener, KeyListener {
    private static final ResourceBundle MESSAGES =
          ResourceBundle.getBundle("mekwars.OperationsEditor.dialog.TextEditorDialog");

    /**
     *
     */
    @Serial
    private static final long serialVersionUID = -3851019509649287454L;


    private JButton bCancel = new JButton(MESSAGES.getString("close"));
    private JButton bSave = new JButton(MESSAGES.getString("save"));

    private JTextArea textField = new JTextArea();
    private JTextField textBox = null;
    private OperationsDialog opDialog = null;

    public TextEditorDialog(OperationsDialog opDialog, JTextField textBox) {
        //save params
        this.textBox = textBox;
        this.opDialog = opDialog;
        textField.setText(textBox.getText());


        Dimension maxSize = new Dimension(200, 200);
        textField.setMaximumSize(maxSize);
        textField.setMinimumSize(maxSize);
        textField.setPreferredSize(maxSize);
        textField.setWrapStyleWord(true);
        textField.setLineWrap(true);

        //set up a formatting holder for the cancel button
        JPanel buttonHolder = new JPanel();
        buttonHolder.add(bSave);
        buttonHolder.add(bCancel);

        bSave.addActionListener(this);
        bCancel.addActionListener(this);

        bCancel.setMnemonic(KeyEvent.VK_ESCAPE);
        bCancel.addKeyListener(this);
        addKeyListener(this);
        textField.addKeyListener(this);

        //set up the overall SpringLayout
        JPanel springHolder = new JPanel(new SpringLayout());
        springHolder.add(textField);
        springHolder.add(buttonHolder);
        SpringLayoutHelper.setupSpringGrid(springHolder, 1);
        getContentPane().add(springHolder);
        getRootPane().setDefaultButton(bSave);

        setSize(785, 560);
        setResizable(false);

        setModal(false);
        pack();
        setVisible(true);
    }

    @Override
    public void setVisible(boolean show) {
        setLocationRelativeTo(null);
        super.setVisible(show);
        pack();
    }

    @Override
    public void keyTyped(KeyEvent ke) {

    }

    @Override
    public void keyPressed(KeyEvent ke) {
        if (ke.getKeyCode() == KeyEvent.VK_ESCAPE) {
            actionPerformed(new ActionEvent(bCancel, ActionEvent.ACTION_PERFORMED, ""));
        } else if (ke.getKeyCode() == KeyEvent.VK_ENTER) {
            actionPerformed(new ActionEvent(bSave, ActionEvent.ACTION_PERFORMED, ""));
        }
    }

    @Override
    public void actionPerformed(ActionEvent ae) {
        if (ae.getSource() == bCancel) {
            dispose();
        } else if (ae.getSource() == bSave) {
            textBox.setText(textField.getText());
            opDialog.keyPressed(new KeyEvent(textBox, 0, KeyEvent.KEY_PRESSED, 0, KeyEvent.VK_0, '0'));
            dispose();
        }
    }

    @Override
    public void keyReleased(KeyEvent arg0) {
        // TODO Auto-generated method stub

    }
}
