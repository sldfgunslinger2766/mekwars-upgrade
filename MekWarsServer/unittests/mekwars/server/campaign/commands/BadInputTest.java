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
import static org.mockito.Mockito.mockingDetails;

import java.io.IOException;
import java.net.URISyntaxException;
import java.util.Collection;
import java.util.List;
import java.util.StringTokenizer;
import java.util.stream.Stream;

import mekwars.server.campaign.SPlayer;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.MethodSource;

/**
 * Sends wrong texts to all commands of players. An exception is allowed, because {@code CampaignMain.fromUser} catches
 * it, but nothing that a player owns may change.
 */
class BadInputTest extends CommandTestBase {
    private static final List<String> INPUTS = List.of("", "x", "-1", "99999999999", "x#x#x#x#x#x#x",
          "-1#-1#-1#-1#-1#-1", "Nobody#-1#x", "Melissa", "Melissa#x#x#x", "Melissa#-5#-5#-5#-5",
          "Theodore#1#1#1#1#1#CONFIRM", "CONFIRM", "%#$#|#~#*#&");
    private static final List<String> CHANGES = List.of("addMoney", "setMoney", "addInfluence", "setInfluence",
          "addReward", "setReward", "addUnit", "removeUnit", "addExperience", "setExperience", "stripOfAllUnits",
          "setMyHouse", "updatePartsCache");

    @BeforeEach
    void ownUnits() {
        giveUnit(hanse);
    }

    static List<Class<? extends Command>> playerCommands() throws IOException, URISyntaxException {
        String packageName = Command.class.getPackageName();
        return CommandAccessTest.findCommands().stream()
                     .filter(type -> type.getPackageName().equals(packageName))
                     // it accepts negative numbers, see SupportCommandsTest
                     .filter(type -> !type.equals(HireTechsCommand.class)).toList();
    }

    @ParameterizedTest
    @MethodSource("playerCommands")
    void wrongTextChangesNothing(Class<? extends Command> type) throws ReflectiveOperationException {
        for (String input : INPUTS) {
            Command command = CommandAccessTest.create(type);
            try {
                command.process(new StringTokenizer(input, "#"), hanse.getName());
            } catch (RuntimeException exception) {
                // the campaign logs it and goes on
            } finally {
                assertEquals(List.of(), changes().toList(), input);
            }
        }
    }

    private Stream<String> changes() {
        return Stream.of(hanse, melissa, theodore).map(this::changesOf).flatMap(Collection::stream);
    }

    private List<String> changesOf(SPlayer player) {
        return mockingDetails(player).getInvocations().stream()
                     .filter(call -> CHANGES.contains(call.getMethod().getName()))
                     .map(call -> player.getName() + "." + call.getMethod().getName() + List.of(call.getArguments()))
                     .toList();
    }
}
