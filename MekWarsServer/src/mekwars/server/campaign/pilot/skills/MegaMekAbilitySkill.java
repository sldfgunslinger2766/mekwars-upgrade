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
package mekwars.server.campaign.pilot.skills;

import java.util.ArrayList;
import java.util.List;

import jakarta.annotation.Nullable;
import megamek.common.units.Entity;
import megamek.common.units.PilotSPAHelper;
import mekwars.common.MegaMekPilotOption;
import mekwars.common.campaign.pilot.Pilot;
import mekwars.common.campaign.pilot.skills.PilotAbility;
import mekwars.server.campaign.CampaignMain;
import mekwars.server.campaign.SHouse;
import mekwars.server.campaign.pilot.SPilot;

/**
 * A skill whose whole effect is a special pilot ability of MegaMek. MekWars only knows from {@link PilotAbility} who can
 * have it, and from the settings how likely or expensive it is and what it adds to the battle value.
 */
public class MegaMekAbilitySkill extends SPilotSkill {
    private final PilotAbility ability;

    /** @param ability the ability, which must have a flat battle value */
    public MegaMekAbilitySkill(PilotAbility ability) {
        super(ability.getId(), ability.getDisplayName(), ability.getAbbreviation());
        this.ability = ability;
        setDescription(ability.getDescription());
    }

    /** @return the ability that this skill gives to the pilot */
    public PilotAbility getAbility() {
        return ability;
    }

    @Override
    public void modifyPilot(Pilot pilot) {
        pilot.addMegaMekOption(new MegaMekPilotOption(ability.getOptionName(), true));
    }

    @Override
    public void removeFromPilot(Pilot pilot) {
        super.removeFromPilot(pilot);
        if (ability.hasChoice()) {
            pilot.setAbilityChoice(getId(), PilotAbility.NO_CHOICE);
        }
    }

    @Override
    public boolean choose(@Nullable Entity entity, Pilot pilot) {
        if (!ability.hasChoice()) {
            return true;
        }

        boolean needsWeapon = ability.getChoice() == PilotAbility.Choice.WEAPON;
        if (needsWeapon && (entity == null)) {
            // the pilot chooses as soon as there is a unit
            return true;
        }

        List<String> values = needsWeapon
                                    ? new ArrayList<>(PilotSPAHelper.sandblasterValidWeaponNames(entity, null))
                                    : ability.getChoice().getValues();
        if (values.isEmpty()) {
            return false;
        }
        pilot.setAbilityChoice(getId(), values.get(CampaignMain.campaignMain.getRandomNumber(values.size())));
        return true;
    }

    /** @return {@code true} if the pilot still has to choose something before the ability has an effect */
    public boolean needsChoice(Pilot pilot) {
        return ability.hasChoice() && !pilot.hasAbilityChoice(getId());
    }

    @Override
    public boolean isMeantFor(int unitType) {
        return ability.getUnitTypes().contains(unitType);
    }

    @Override
    public int getChance(int unitType, Pilot pilot) {
        if (pilot.getSkills().has(this) || !isMeantFor(unitType)) {
            return 0;
        }
        return getSetting(ability.getChanceSetting(unitType), pilot);
    }

    @Override
    public int getBVMod(Entity unit) {
        return CampaignMain.campaignMain.getIntegerConfig(ability.getBattleValueSetting());
    }

    @Override
    public int getBVMod(Entity unit, SPilot pilot) {
        return needsChoice(pilot) ? 0 : getSetting(ability.getBattleValueSetting(), pilot);
    }

    /** @return the setting of the faction of the pilot, or the one of the campaign if the pilot has no faction */
    private static int getSetting(String name, Pilot pilot) {
        SHouse house = CampaignMain.campaignMain.getHouseFromPartialString(pilot.getCurrentFaction());
        return (house == null) ? CampaignMain.campaignMain.getIntegerConfig(name) : house.getIntegerConfig(name);
    }
}
