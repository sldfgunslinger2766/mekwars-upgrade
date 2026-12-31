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

package mekwars.common.commands;

import java.util.HashMap;
import java.util.Map;
import java.util.Set;
import java.util.function.Function;

import jakarta.annotation.Nullable;
import megamek.logging.MMLogger;
import mekwars.common.campaign.clientutils.protocol.IClient;
import mekwars.common.campaign.operations.BattleRole;
import mekwars.common.campaign.operations.BattleTicket;
import mekwars.common.campaign.operations.BotSurrenderRule;
import mekwars.common.campaign.operations.GameMasterPermission;
import mekwars.common.campaign.operations.HiddenUnitsLimit;
import mekwars.common.campaign.operations.MapAllowance;

/**
 * Creates the handler for each kind of message that the server sends over the chat connection.
 * <p>
 * A message starts with a short token, such as {@code PL} in {@code PL|...}. The tokens are part of the network
 * protocol, so they must not change when a handler class is renamed. To add a message, register its token here.
 */
public final class ClientCommandFactory {
    private static final MMLogger LOGGER = MMLogger.create(ClientCommandFactory.class);

    /**
     * Messages that need no handler. TL describes an operation that starts; players get the same text in the chat.
     */
    private static final Set<String> IGNORED = Set.of("TL");

    private static final Map<String, Function<IClient, Command>> HANDLERS = new HashMap<>();

    static {
        HANDLERS.put("APE", AdvancedPlanetEnvironmentsCommand::new);
        HANDLERS.put("ARD", AdvancedRepairDialogCommand::new);
        HANDLERS.put("BM", BM::new);
        HANDLERS.put("BT", BuildTableCommand::new);
        HANDLERS.put("CC", CampaignCommand::new);
        HANDLERS.put("CH", CH::new);
        HANDLERS.put("CS", ChangeStatusCommand::new);
        HANDLERS.put("DMML", DedicatedHostLogCommand::new);
        HANDLERS.put("FSM", FSM::new);
        HANDLERS.put("GMEP", GameMapEdgePlacementCommand::new);
        HANDLERS.put(GameMasterPermission.TOKEN, GameMasterPermissionCommand::new);
        HANDLERS.put(BattleRole.TOKEN, BattleRoleCommand::new);
        HANDLERS.put(BattleTicket.TOKEN, BattleTicketCommand::new);
        HANDLERS.put("GO", GameOptionsCommand::new);
        HANDLERS.put("HS", FactionStatusScreenUpdateCommand::new);
        HANDLERS.put(BotSurrenderRule.TOKEN, BotSurrenderCommand::new);
        HANDLERS.put(HiddenUnitsLimit.TOKEN, HiddenUnitsLimitCommand::new);
        HANDLERS.put(MapAllowance.TOKEN, MapAllowanceCommand::new);
        HANDLERS.put("KI", KickIdelersCommand::new);
        HANDLERS.put("LPU", ListPlayerUnitsCommand::new);
        HANDLERS.put("NU", NewUserCommand::new);
        HANDLERS.put("OP", OperationCommand::new);
        HANDLERS.put("PE", PlanetEnvironmentCommand::new);
        HANDLERS.put("PF", PlayerFlagsCommand::new);
        HANDLERS.put("PI", PI::new);
        HANDLERS.put("PL", PlayerCommand::new);
        HANDLERS.put("PM", PrivateMessageCommand::new);
        HANDLERS.put("PS", PS::new);
        HANDLERS.put("RBP", RandomBuildingPlacementCommand::new);
        HANDLERS.put("RG", RefreshGUICommand::new);
        HANDLERS.put("RUD", UnitRePodDialogCommand::new);
        HANDLERS.put("SAS", SAS::new);
        HANDLERS.put("SBT", SetBannedTargetingSystemsCommand::new);
        HANDLERS.put("SL", ServerListCommand::new);
        HANDLERS.put("SM", SM::new);
        HANDLERS.put("SP", SP::new);
        HANDLERS.put("SSC", SetServerConfigCommand::new);
        HANDLERS.put("UC", UserColorCommand::new);
        HANDLERS.put("UG", UserGoneCommand::new);
        HANDLERS.put("US", UsersCommand::new);
    }

    private ClientCommandFactory() {}

    /**
     * Creates the handler for a message.
     *
     * @param token  the token at the start of the message
     * @param client the client that received the message
     *
     * @return the handler, or {@code null} if this client does not support or need the message
     */
    @Nullable
    public static Command create(String token, IClient client) {
        Function<IClient, Command> constructor = HANDLERS.get(token);
        if (constructor == null) {
            if (!IGNORED.contains(token)) {
                LOGGER.warn("Ignored a message of unknown type {} from the server.", token);
            }
            return null;
        }
        return constructor.apply(client);
    }
}
