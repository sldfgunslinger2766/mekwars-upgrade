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

package mekwars.server.campaign.commands;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertNotNull;
import static org.junit.jupiter.api.Assertions.assertTrue;
import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.mockingDetails;
import static org.mockito.Mockito.when;

import java.io.IOException;
import java.lang.reflect.Modifier;
import java.net.URISyntaxException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Set;
import java.util.StringTokenizer;
import java.util.stream.Stream;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;

/** Tests that all commands of the server refuse players whose level is too low. */
class CommandAccessTest extends CommandTestBase {
    private static final int REQUIRED_LEVEL = 200;
    private static final String PACKAGE = "mekwars.server.campaign.commands";

    /**
     * Commands without a check on purpose: everybody needs them before or without an account, they do nothing, or they
     * only show or change something of the player.
     */
    private static final Set<String> OPEN_COMMANDS = Set.of("AdminDestroyFactionCommand",
          "AdminSetPlanetGravityCommand", "AdminSetPlanetTemperatureCommand", "AdminSetPlanetVacuumCommand",
          "AutoPlanetStatusCommand", "CodeTestCommand", "EnrollCommand", "GetFactionConfigsCommand",
          "GetServerMegaMekGameOptionsCommand", "LoginCommand", "LogoutCommand", "RegisterCommand", "SendClientDataCommand", "SendToMiscCommand",
          "ServerVersionCommand", "SetClientVersionCommand", "SignOffCommand", "UnitPositionCommand");

    /** Commands whose level cannot be changed */
    private static final Set<String> FIXED_LEVELS = Set.of("AutoPlanetStatusCommand", "CodeTestCommand",
          "GetFactionConfigsCommand", "GetServerMegaMekGameOptionsCommand", "LoginCommand", "LogoutCommand",
          "SendClientDataCommand", "SendToMiscCommand", "ServerVersionCommand", "SetClientVersionCommand",
          "SignOffCommand", "UnitPositionCommand");

    @BeforeEach
    void lowerTheLevel() {
        when(campaign.server().getUserLevel(anyString())).thenReturn(REQUIRED_LEVEL - 1);
        // commands that check a setting first
        campaign.set("AllowPersonalPilotQueues", true).set("Self_Promote_Subfaction", true);
    }

    static List<Class<? extends Command>> protectedCommands() throws IOException, URISyntaxException {
        return findCommands().stream().filter(type -> !OPEN_COMMANDS.contains(type.getSimpleName())).toList();
    }

    @ParameterizedTest
    @MethodSource("protectedCommands")
    void lowLevelIsRefused(Class<? extends Command> type) throws ReflectiveOperationException {
        Command command = create(type);
        command.setExecutionLevel(REQUIRED_LEVEL);

        command.process(new StringTokenizer("1#2#3#4#5#6", "#"), "Hanse");

        assertFalse(campaign.messages().isEmpty());
        String answer = campaign.messages().getFirst();
        assertTrue(answer.contains("Insufficient access level") || answer.contains("Only admins may"), answer);
        assertEquals(1, campaign.messages().size(), campaign.messages().toString());
        List<String> changes = mockingDetails(hanse).getInvocations().stream()
                                     .map(call -> call.getMethod().getName())
                                     .filter(name -> name.startsWith("set") || name.startsWith("add")
                                                           || name.startsWith("remove")).toList();
        assertTrue(changes.isEmpty(), changes.toString());
    }

    @Test
    void operatorCanChangeEveryLevel() throws ReflectiveOperationException, IOException, URISyntaxException {
        List<Class<? extends Command>> commands = findCommands();
        assertTrue(commands.size() > 300, "only " + commands.size() + " commands were found");
        List<String> fixed = new ArrayList<>();
        for (Class<? extends Command> type : commands) {
            Command command = create(type);
            assertNotNull(command.getSyntax(), type.getSimpleName());
            command.setExecutionLevel(77);
            if (command.getExecutionLevel() != 77) {
                fixed.add(type.getSimpleName());
            }
        }
        assertEquals(List.of(), fixed.stream().filter(name -> !FIXED_LEVELS.contains(name)).toList());
    }

    private static Command create(Class<? extends Command> type) throws ReflectiveOperationException {
        return type.getDeclaredConstructor().newInstance();
    }

    /** Finds all classes of commands, also those that are not registered in the campaign. */
    private static List<Class<? extends Command>> findCommands() throws IOException, URISyntaxException {
        Path classes = Path.of(Command.class.getProtectionDomain().getCodeSource().getLocation().toURI());
        assertFalse(classes.toString().endsWith(".jar"), "the test needs the folder with the classes: " + classes);
        List<Class<? extends Command>> commands = new ArrayList<>();
        try (Stream<Path> files = Files.walk(classes.resolve(PACKAGE.replace('.', '/')))) {
            for (Path file : files.filter(path -> path.toString().endsWith(".class")).sorted().toList()) {
                String path = classes.relativize(file).toString();
                String name = path.substring(0, path.length() - ".class".length()).replace('\\', '.')
                                    .replace('/', '.');
                Class<?> type = loadClass(name);
                boolean isCommand = Command.class.isAssignableFrom(type) && !type.isInterface()
                                          && !Modifier.isAbstract(type.getModifiers());
                if (isCommand) {
                    commands.add(type.asSubclass(Command.class));
                }
            }
        }
        return commands;
    }

    private static Class<?> loadClass(String name) {
        try {
            return Class.forName(name, false, Command.class.getClassLoader());
        } catch (ClassNotFoundException exception) {
            throw new IllegalStateException(name, exception);
        }
    }
}
