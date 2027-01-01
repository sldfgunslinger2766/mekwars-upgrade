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

package mekwars.common.chaos;

import java.util.EnumMap;
import java.util.List;
import java.util.Map;

/**
 * The terms of contracts in Chaos Campaign: Mercenaries and how players negotiate them. Each term is on a step; the higher
 * the step, the better for the player. The operator can change all values.
 *
 * @param reputationPerScale how many points of Reputation can be used, for each point of Scale
 * @param stepsPerScale      how many steps one term can rise, for each point of Scale
 * @param sacrificedSteps    how many steps of one term must be given up to raise another one by one step
 * @param mostSacrifices     how often that is possible in a negotiation
 * @param exchangePercent    what a player gets for salvage with the right "Exchange", in percent of its value
 * @param steps              the value of each step for each term, as in the settings
 */
public record ContractRules(int reputationPerScale, int stepsPerScale, int sacrificedSteps, int mostSacrifices,
                            int exchangePercent, Map<ContractRules.Term, List<String>> steps) {
    private static final String EXCHANGE = "Exchange";
    private static final String BATTLE = "Battle:";

    /** What a contract is about. */
    public enum Term {
        /** The pay for each month. */
        BASE_PAY,
        /** Who decides about the options of a battle. */
        COMMAND,
        /** The share of the salvage. */
        SALVAGE,
        /** The share of repairs, rearming, healing and lost units that the employer pays. */
        SUPPORT,
        /** The share of the travel that the employer pays. */
        TRANSPORT
    }

    /** Who decides about the options of a battle. */
    public enum CommandRights {
        /** Both sides choose. */
        INTEGRATED,
        /** The opponent chooses. */
        HOUSE,
        /** The player chooses. */
        LIAISON,
        /** The player is free. */
        INDEPENDENT
    }

    /** Why a negotiation is not possible. */
    public enum Problem {
        /** The step does not exist or cannot be chosen. */
        NO_SUCH_STEP,
        /** One term rises too much for the Scale. */
        TOO_MANY_STEPS,
        /** The player has not enough Reputation, or cannot use more of it, and gives up too little. */
        NOT_ENOUGH_REPUTATION
    }

    /**
     * The result of a negotiation.
     *
     * @param reputationUsed how many points of Reputation count for it; the player keeps them
     * @param sacrifices     how often steps were exchanged
     * @param problem        why it is not possible, or {@code null} if it is
     */
    public record Result(int reputationUsed, int sacrifices, Problem problem) {
        /** @return {@code true} if the player can have these terms */
        public boolean isPossible() {
            return problem == null;
        }
    }

    /**
     * The terms of a contract, all numbers in percent.
     *
     * @param basePay   the base pay, see {@link MercenaryRules#getBasePay}
     * @param command   who decides about options
     * @param salvage   the share of the value of salvage
     * @param canBuySalvage {@code false} with the right "Exchange", with which the player gets no units
     * @param support   the share of repairs, rearming and healing that the employer pays
     * @param losses    the share of the price of lost units that the employer pays
     * @param transport the share of the travel that the employer pays
     */
    public record Terms(int basePay, CommandRights command, int salvage, boolean canBuySalvage, int support, int losses,
                        int transport) {}

    /** Refuses missing terms, and copies the steps. */
    public ContractRules {
        Map<Term, List<String>> copy = new EnumMap<>(Term.class);
        steps.forEach((term, values) -> copy.put(term, List.copyOf(values)));
        steps = Map.copyOf(copy);
        boolean isNegative = (reputationPerScale < 0) || (stepsPerScale < 0) || (mostSacrifices < 0)
                                   || (exchangePercent < 0);
        if (isNegative || (sacrificedSteps < 1) || (steps.size() != Term.values().length)) {
            throw new IllegalArgumentException("Impossible rules for contracts");
        }
    }

    /**
     * @param term the term
     * @param step the step, from 1 on
     *
     * @return {@code true} if a contract can have this step
     */
    public boolean isPossible(Term term, int step) {
        List<String> values = steps.get(term);
        return (step >= 1) && (step <= values.size()) && !ChaosValue.NOT_POSSIBLE.equals(values.get(step - 1));
    }

    /**
     * Checks what a player wants. Steps that cannot be chosen count as well if a term passes them.
     *
     * @param scale      the Scale of the contract
     * @param reputation the Reputation of the player, see {@link ReputationRules#getEffectiveReputation}
     * @param offered    the step of each term that the employer offers
     * @param wanted     the step of each term that the player wants
     *
     * @return what it takes, or why it is not possible
     */
    public Result negotiate(int scale, int reputation, Map<Term, Integer> offered, Map<Term, Integer> wanted) {
        int raised = 0;
        int possibleSacrifices = 0;
        for (Term term : Term.values()) {
            int change = wanted.get(term) - offered.get(term);
            if (!isPossible(term, wanted.get(term))) {
                return new Result(0, 0, Problem.NO_SUCH_STEP);
            } else if (change > ((long) stepsPerScale * scale)) {
                return new Result(0, 0, Problem.TOO_MANY_STEPS);
            } else if (change > 0) {
                raised += change;
            } else {
                // steps of different terms cannot be put together
                possibleSacrifices += -change / sacrificedSteps;
            }
        }
        int sacrifices = Math.min(raised, Math.min(possibleSacrifices, mostSacrifices));
        int reputationUsed = raised - sacrifices;
        long available = Math.min(Math.max(0, reputation), (long) reputationPerScale * scale);
        Problem problem = (reputationUsed > available) ? Problem.NOT_ENOUGH_REPUTATION : null;
        return new Result(reputationUsed, sacrifices, problem);
    }

    /**
     * @param chosen the step of each term
     *
     * @return what these steps mean
     */
    public Terms getTerms(Map<Term, Integer> chosen) {
        String salvage = getValue(Term.SALVAGE, chosen);
        boolean isExchange = EXCHANGE.equals(salvage);
        String support = getValue(Term.SUPPORT, chosen);
        int supportPercent = Integer.parseInt(support.substring(support.indexOf(':') + 1));
        boolean isBattle = support.startsWith(BATTLE);
        CommandRights command = null;
        for (CommandRights rights : CommandRights.values()) {
            if (rights.name().equalsIgnoreCase(getValue(Term.COMMAND, chosen))) {
                command = rights;
            }
        }
        return new Terms(Integer.parseInt(getValue(Term.BASE_PAY, chosen)), command,
              isExchange ? exchangePercent : Integer.parseInt(salvage), !isExchange, isBattle ? 100 : supportPercent,
              isBattle ? supportPercent : 0, Integer.parseInt(getValue(Term.TRANSPORT, chosen)));
    }

    private String getValue(Term term, Map<Term, Integer> chosen) {
        int step = chosen.get(term);
        if (!isPossible(term, step)) {
            throw new IllegalArgumentException("No step " + step + " for " + term);
        }
        return steps.get(term).get(step - 1);
    }
}
