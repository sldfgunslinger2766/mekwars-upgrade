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
 * MekWars - Copyright (C) 2004
 *
 * Derived from MegaMekNET (http://www.sourceforge.net/projects/megameknet)
 *
 * This program is free software; you can redistribute it and/or modify it under the terms of the GNU General Public License as published by the Free Software
 * Foundation; either version 2 of the License, or (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful, but WITHOUT ANY WARRANTY; without even the implied warranty of MERCHANTABILITY or FITNESS FOR
 * A PARTICULAR PURPOSE. See the GNU General Public License for more details.
 */

/*
 * Created on 18.04.2004
 */
package mekwars.server.campaign.pilot.skills;


import jakarta.annotation.Nullable;
import megamek.common.units.Entity;
import mekwars.common.MegaMekPilotOption;
import mekwars.common.campaign.pilot.Pilot;
import mekwars.common.campaign.pilot.skills.PilotSkill;
import mekwars.server.campaign.pilot.SPilot;

/**
 * Base class for all skill implementations. Overide this if you want to create a cool new skill. You may want to use
 * SLevelPilotSkill if you want a skill with different Levels.
 * <p>
 * Also note, that the skill should not hold any internal state depending on any parameter passed to any function to it,
 * since the instance created only once and then shared among all pilots.
 *
 * @author Helge Richter and Immanuel Scholz
 */
public abstract class SPilotSkill extends PilotSkill {

    /**
     * Creates a skill with the given skill description.
     */
    public SPilotSkill(int id, String name, String abbreviation) {
        super(id, name, -1, abbreviation);
    }

    public SPilotSkill() {
        // TODO: replace with ReflectionProvider
    }

    /**
     * Override this, if you have changes to be done to the pilot's stats.
     * <p>
     * Do not touch the skill list of a pilot here, but change the other stats. The skill will be automatically add to
     * the pilot's list.
     */
    public void modifyPilot(Pilot pilot) {
    }

    /**
     * Override this, if you want a special handling of how the skill is added to the pilot's skill list. As example it
     * could remove other skills on its list (look at SLevelPilotSkill), or auto-add another skill (you have to call
     * modifyPilot for that auto-added by yourself!).
     */
    public void addToPilot(Pilot pilot) {

        // AstechSkills follow their own Rules.
        if (this instanceof AstechSkill) {
            this.addToPilot(pilot);
        } else if (this instanceof EdgeSkill) {
            this.addToPilot(pilot);
        } else {
            setLevel(-1);
            pilot.getSkills().add(this);
        }
    }

    /**
     * Remove a skill from a pilot, and what {@link #modifyPilot(Pilot)} has changed.
     */
    public void removeFromPilot(Pilot pilot) {
        pilot.getSkills().remove(this);

        Pilot changes = new Pilot("", 0, 0);
        double bvMod = changes.getBVMod();
        int bayModifier = changes.getBayModifier();
        modifyPilot(changes);
        pilot.setBVMod(pilot.getBVMod() - (changes.getBVMod() - bvMod));
        pilot.setBayModifier(pilot.getBayModifier() - (changes.getBayModifier() - bayModifier));
        for (MegaMekPilotOption added : changes.getMegaMekOptions()) {
            pilot.getMegaMekOptions().removeIf(option -> added.getMegaMekName().equals(option.getMegaMekName()));
        }
    }

    /**
     * Lets the pilot choose what the skill needs, such as the weapon of a specialist. The choice is random.
     *
     * @param entity the unit of the pilot, or {@code null} if there is none yet
     * @param pilot  gets the choice, but not the skill itself
     *
     * @return {@code false} if the skill has no use because the unit has nothing to choose from
     */
    public boolean choose(@Nullable Entity entity, Pilot pilot) {
        return true;
    }

    /**
     * This is called by the pilot's level-up to determinate whether the class can be used for this pilot. getChance
     * should return 0 if this skill cannot be used (as example because the pilot has already that skill).
     */
    public abstract int getChance(int unitType, Pilot pilot);

    /**
     * Says whether pilots of a type of unit can gain this skill, whatever the settings and their traits are.
     *
     * @param unitType the type, such as {@code Unit.MEK}
     *
     * @return {@code false} if the skill is not meant for this type
     */
    public boolean isMeantFor(int unitType) {
        return true;
    }

    public abstract int getBVMod(Entity unit);

    public int getBVMod(Entity unit, SPilot pilot) {
        return 0;
    }
}
