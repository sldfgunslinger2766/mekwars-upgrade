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

package mekwars.common.util;

import io.sentry.ISpan;
import io.sentry.ITransaction;
import io.sentry.Sentry;
import io.sentry.SpanStatus;

/**
 * Measures how long the steps of a task take, and reports this to Sentry. It does nothing unless
 * {@link ErrorReporting#start(String, String)} has switched the reports on and the settings ask for measurements.
 * <p>
 * The names of tasks and steps are sent. They must be fixed texts, without the names of players, servers or files.
 */
public final class PerformanceTrace {
    private final ITransaction task;
    private ISpan step;

    private PerformanceTrace(ITransaction task) {
        this.task = task;
    }

    /**
     * Begins to measure a task.
     *
     * @param name the name of the task, for example {@code "Start the client"}
     *
     * @return the measurement, which only counts when {@link #end()} is called
     */
    public static PerformanceTrace start(String name) {
        return new PerformanceTrace(Sentry.startTransaction(name, "task"));
    }

    /**
     * Ends the current step, if there is one, and begins the next one.
     *
     * @param name what the program does now, for example {@code "Read the units"}
     */
    public void nextStep(String name) {
        endStep();
        step = task.startChild("step", name);
    }

    /** Ends the last step and the task, and reports them. */
    public void end() {
        endStep();
        task.finish(SpanStatus.OK);
    }

    private void endStep() {
        if (step != null) {
            step.finish(SpanStatus.OK);
            step = null;
        }
    }
}
