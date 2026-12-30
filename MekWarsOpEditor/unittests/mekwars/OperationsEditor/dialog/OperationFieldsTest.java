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

package mekwars.OperationsEditor.dialog;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.mockito.Mockito.CALLS_REAL_METHODS;
import static org.mockito.Mockito.mock;

import java.awt.Component;
import java.awt.Container;
import java.awt.Dimension;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.PrintStream;
import java.lang.reflect.Field;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.regex.Pattern;
import javax.swing.JCheckBox;
import javax.swing.JComboBox;
import javax.swing.JPanel;
import javax.swing.JTextField;

import mekwars.common.campaign.operations.DefaultOperation;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;

/** Tests how the editor fills its fields from an operation and which settings it writes to the file. */
class OperationFieldsTest {
    private final DefaultOperation defaults = new DefaultOperation();
    private final OperationsDialog editor = mock(OperationsDialog.class, CALLS_REAL_METHODS);

    @BeforeEach
    void setUp() throws ReflectiveOperationException {
        set("defaultOperationInfo", defaults);
        set("textBoxSize", new Dimension(70, 22));
    }

    private void set(String name, Object value) throws ReflectiveOperationException {
        Field field = OperationsDialog.class.getDeclaredField(name);
        field.setAccessible(true);
        field.set(editor, value);
    }

    private static List<Component> fields(Container container) {
        List<Component> fields = new ArrayList<>();
        for (Component component : container.getComponents()) {
            if (component instanceof JPanel panel) {
                fields.addAll(fields(panel));
            } else if ((component instanceof JTextField) || (component instanceof JCheckBox)
                             || (component instanceof JComboBox)) {
                fields.add(component);
            }
        }
        return fields;
    }

    private static Component field(Container container, String name) {
        return fields(container).stream().filter(field -> name.equals(field.getName())).findFirst().orElseThrow();
    }

    private Set<String> saved(JPanel panel) {
        ByteArrayOutputStream bytes = new ByteArrayOutputStream();
        editor.findAndSaveConfigs(panel, new PrintStream(bytes, true));
        return Set.copyOf(bytes.toString().lines().toList());
    }

    private static JPanel panels() {
        JPanel panel = new JPanel();
        panel.add(new TurnTimerPanel());
        panel.add(new DeploymentOptionsPanel());
        panel.add(new BotOptionsPanel());
        return panel;
    }

    @Test
    void everyFieldOfTheTimerAndDeploymentPagesHasADefault() {
        for (Component field : fields(panels())) {
            assertNotNull(field.getName());
            assertNotNull(defaults.getDefault(field.getName()), field.getName());
        }
    }

    @Test
    void theServerKnowsTheNamesOfAllFields() throws IOException {
        String source = Files.readString(Path.of("..", "..", "src", "mekwars", "OperationsEditor", "dialog",
              "OperationsDialog.java"));
        // only statements, not the example in the Javadoc
        List<String> unknown = Pattern.compile("(?m)^ +\\w+\\.setName\\(\"(\\w+)\"\\)").matcher(source).results()
                                     .map(match -> match.group(1))
                                     .filter(name -> defaults.getDefault(name) == null).toList();

        assertEquals(List.of(), unknown);
    }

    @Test
    void aNewOperationWritesNothing() {
        JPanel panel = panels();

        editor.findAndPopulateTextAndCheckBoxes(panel);

        assertEquals(Set.of(), saved(panel));
    }

    @Test
    void onlyChangedSettingsAreWritten() {
        JPanel panel = panels();
        editor.findAndPopulateTextAndCheckBoxes(panel);

        ((JTextField) field(panel, "TurnTimerMovement")).setText("90");
        ((JTextField) field(panel, "TurnTimerFiring")).setText("");
        ((JCheckBox) field(panel, "UseOperationTurnTimer")).setSelected(
              !Boolean.parseBoolean(defaults.getDefault("UseOperationTurnTimer")));
        ((JComboBox<?>) field(panel, "WalkOnDeployment")).setSelectedIndex(2);

        String timer = "UseOperationTurnTimer=" + !Boolean.parseBoolean(defaults.getDefault("UseOperationTurnTimer"));
        assertEquals(Set.of("TurnTimerMovement=90", timer, "WalkOnDeployment=2"), saved(panel));
    }

    @Test
    void aLoadedOperationFillsTheFieldsAndDefaultsFillTheRest() {
        JPanel panel = panels();
        BackedTreeMap operation = new BackedTreeMap(defaults);
        operation.put("TurnTimerMovement", "90");
        operation.put("HiddenUnits", "1");

        editor.findAndPopulateTextAndCheckBoxes(panel, operation);

        assertEquals("90", ((JTextField) field(panel, "TurnTimerMovement")).getText());
        assertEquals(1, ((JComboBox<?>) field(panel, "HiddenUnits")).getSelectedIndex());
        assertEquals(Set.of("TurnTimerMovement=90", "HiddenUnits=1"), saved(panel));
    }
}
