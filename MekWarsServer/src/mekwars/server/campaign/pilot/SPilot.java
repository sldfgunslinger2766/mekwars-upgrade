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
 * This program is free software; you can redistribute it and/or modify it
 * under the terms of the GNU General Public License as published by the Free
 * Software Foundation; either version 2 of the License, or (at your option)
 * any later version.
 *
 * This program is distributed in the hope that it will be useful, but
 * WITHOUT ANY WARRANTY; without even the implied warranty of MERCHANTABILITY
 * or FITNESS FOR A PARTICULAR PURPOSE. See the GNU General Public License
 * for more details.
 */

/*
 * Created on 21.04.2004
 *
 */
package mekwars.server.campaign.pilot;

import java.io.BufferedReader;
import java.io.File;
import java.io.FileInputStream;
import java.io.FileNotFoundException;
import java.io.IOException;
import java.io.InputStreamReader;
import java.nio.file.InvalidPathException;
import java.util.Optional;
import java.util.Random;
import java.util.StringTokenizer;

import jakarta.annotation.Nullable;
import megamek.common.units.Infantry;
import megamek.logging.MMLogger;
import mekwars.common.campaign.pilot.Pilot;
import mekwars.common.campaign.pilot.PilotUpgradeCost;
import mekwars.common.campaign.pilot.skills.PilotSkill;
import mekwars.common.chaos.TrainingState;
import mekwars.common.util.TokenReader;
import mekwars.server.campaign.CampaignMain;
import mekwars.server.campaign.SHouse;
import mekwars.server.campaign.SPlayer;
import mekwars.server.campaign.SUnit;
import mekwars.server.campaign.chaos.PilotCare;
import mekwars.server.campaign.pilot.skills.AstechSkill;
import mekwars.server.campaign.pilot.skills.EdgeSkill;
import mekwars.server.campaign.pilot.skills.MegaMekAbilitySkill;
import mekwars.server.campaign.pilot.skills.SPilotSkill;
import mekwars.server.campaign.pilot.skills.TraitSkill;
import mekwars.server.campaign.pilot.skills.WeaponSpecialistSkill;
import mekwars.server.campaign.util.SerializedMessage;

/**
 * @author Helge Richter
 *
 */
public class SPilot extends Pilot {
    private static final String NO_PERIOD = "-";

    /** The month in which the pilot was healed for support points, and how many wounds in it. */
    private String healingPeriod = NO_PERIOD;
    private int healedWounds = 0;
    private final static MMLogger LOGGER = MMLogger.create(SPilot.class);
    /**
     *
     */
    private int originalID;
    private int pickedUpID;
    private boolean death = false;

    public SPilot(String name, int gunnery, int piloting) {
        super(name, gunnery, piloting);
    }

    public SPilot() {
        // TODO: remove when possible
    }

    public static SPilot getMekWarrior(int originalID, int pickedUpId) {
        SPilot sPilot = new SPilot();
        sPilot.setOriginalID(originalID);
        sPilot.setPickedUpID(pickedUpId);
        return sPilot;
    }

    /**
     * Makes a name for a pilot without a faction.
     *
     * @param random picks the name if it comes from the common name file
     *
     * @return the name
     */
    public static String getRandomPilotName(Random random) {
        return getRandomPilotName(random, null);
    }

    /**
     * Makes a name for a pilot. It comes from MegaMek or from the common name file of the server, see {@link PilotNames}.
     *
     * @param random      picks the name if it comes from the common name file
     * @param factionCode MegaMek's code of the faction, which is its abbreviation, or {@code null} for none
     *
     * @return the name
     */
    public static String getRandomPilotName(Random random, @Nullable String factionCode) {
        return PilotNames.generate(factionCode).orElseGet(() -> pickCommonName(random));
    }

    private static String pickCommonName(Random random) {
        try {
            return PilotNames.pickFromFile("", random);
        } catch (IOException exception) {
            LOGGER.error(exception, "Unable to read data/pilotnames/Pilotnames.txt");
            return "John Doe";
        }
    }

    /**
     * Makes a name for a new pilot of a faction. If the names come from files, it is one from the file of the faction,
     * or from the common file if the faction has none or the server uses only the common file.
     *
     * @param random      picks the name if it comes from a file
     * @param factionCode MegaMek's code of the faction, which is its abbreviation
     * @param factionName the name of the faction, which is part of the name of its file
     *
     * @return the name
     */
    public static String getRandomFactionPilotName(Random random, @Nullable String factionCode, String factionName) {
        Optional<String> name = PilotNames.generate(factionCode);
        if (name.isPresent()) {
            return name.get();
        }
        if (!CampaignMain.campaignMain.getBooleanConfig("UseCommonPilotNameFileOnly")) {
            try {
                return PilotNames.pickFromFile(factionName, random);
            } catch (IOException | InvalidPathException exception) {
                LOGGER.debug("No pilot names for {}, so the common ones are used: {}", factionName,
                      exception.getMessage());
            }
        }
        return pickCommonName(random);
    }

    /**
     * Used to check and level up pilot. This should only be called from within ShortResolver.getSalvageStrings()
     *
     * @param unit  unit to check
     * @param owner of unit. used to send updates.
     *
     * @return a string detailing outcome.
     */
    public String checkForPilotSkillImprovement(SUnit unit, SPlayer owner) {
        if (CampaignMain.campaignMain.getBooleanConfig("PlayersCanBuyPilotUpgrades")) {
            return "";
        }

        SHouse house = owner.getMyHouse();
        /*
         * This is a pretty radical departure from the old Tasks-style levelling
         * chart. People will flip their crap when they see they no longer have
         * 1/5 units.
         */
        int bestGunnery = house.getIntegerConfig("BestGunnerySkill");
        int bestPiloting = house.getIntegerConfig("BestPilotingSkill");
        int bestTotal = house.getIntegerConfig("BestTotalPilot");

        int startingSkillAmount = 10;// 4/6 and 5/5 are worst possible green
        // units

        int currentSkillAmount = getGunnery() + getPiloting();
        SPilotSkill skillToAdd = null;

        /*
         * - If the differential is positive, we will always level gunnery. - If
         * the differential is negative, we will always level piloting. - If the
         * differential is 0, we'll level gunnery 70% of the time and piloting
         * 30% of the time.
         */
        int differential = getGunnery() - getPiloting();

        if (unit.getEntity() instanceof Infantry) {
            // Give AntiMek and Non Anti Mek infantry an equal chance of
            // leveling Gunnery and Piloting.
            differential = 0;
        }
        /*
         * Adjust the differential for NaturalAptitudes. Push the differential
         * towards the skill we want to get.
         *
         * Note that this "push" creates 2/4 gunners and 4/3 pilots.
         */
        if (getSkills().has(PilotSkill.NaturalAptitudeGunnerySkillID)) {
            differential++;
        }
        if (getSkills().has(PilotSkill.NaturalAptitudePilotingSkillID)) {
            differential--;
        }

        // save BV for before and after comparison
        int oldBV = unit.getBVForMatch();

        /*
         * Check to see whether the pilot is elite. This is used to
         * determine whether to make a level-up roll, and in the
         * construction of a return string.
         */
        boolean pilotIsElite = getGunnery() <= bestGunnery && getPiloting() <= bestPiloting;

        if (getGunnery() + getPiloting() <= bestTotal) {
            pilotIsElite = true;
        }

        /*
         * Determine how high a player must roll to achieve a level up.
         * This is somewhat configurable, but not exactly the highly granular
         * control some operators would like to see.
         *
         * Should be revisited at a later date.
         */
        int baseRollToLevel = house.getIntegerConfig("BaseRollToLevel");
        int rollMultiplier = house.getIntegerConfig("MultiplierPerPreviousLevel");

        /*
         * Determine the difference between the starting and current skills.
         * Elite pilots should roll for retirement against the same 1dX they
         * rolled their final level up, which means we need to subtract 1 from
         * their multiplier.
         *
         * If the multiplier somehow drops below 0, set it back to 1.
         */
        int multiplier = startingSkillAmount - currentSkillAmount;
        if (pilotIsElite) {
            multiplier--;
        }
        if (multiplier < 1) {
            multiplier = 1;
        }

        // set up the size die to roll
        int dieSize = 0;
        if (rollMultiplier <= 0) {
            dieSize = baseRollToLevel;
        } else {
            dieSize = baseRollToLevel * rollMultiplier * multiplier;
        }

        /*
         * Check the level-up mode. If the pilot isn't elite, we check for level
         * ups. If the pilot is elite, and there's a chance to retire
         * automatically on this server, we check for a level DOWN (back to
         * base).
         *
         * If the levels are fixed, bump the pilot only if the XP is higher than
         * the die size. If the level ups are random, roll the die and change
         * the level if the pilot's XP is greater than the roll.
         */
        boolean shouldLevelUp = false;
        boolean shouldLevelDown = false;
        boolean useRandomLevels = house.getBooleanConfig("UseRandomPilotLevelUps");

        if (!pilotIsElite) {
            if (!useRandomLevels && getExperience() >= dieSize) {
                shouldLevelUp = true;
            } else if (getExperience() >= CampaignMain.campaignMain.getRandomNumber(dieSize)) {
                shouldLevelUp = true;
            }
        } else if (house.getBooleanConfig("RandomRetirementOfElites")) {
            if (!useRandomLevels && getExperience() >= dieSize) {
                shouldLevelDown = true;
            } else if (getExperience() >= CampaignMain.campaignMain.getRandomNumber(dieSize)) {
                shouldLevelDown = true;
            }

        }

        /*
         * Check to see if he gains any kind of PilotSkill. This is a flat %
         * chance for skill gain, and does not vary as piloting and gunnery
         * change. A pilot may not gain a skill at the same time that he changes
         * levels.
         *
         * It may be possible for a null skill tobe returned (eg - a total
         * chance of skill acquisition of 0 for a certain unit type, like BA or
         * vehs). Ignore the null here, but don't add the skill later or clear
         * XP.
         */
        boolean pilotsCanGainSkills = house.getBooleanConfig("PilotSkills");
        if (!shouldLevelUp && !shouldLevelDown && pilotsCanGainSkills) {

            int chanceToGainSkill = house.getIntegerConfig("SkillLevelChance");
            if (unit.getPilot().getSkills().has(PilotSkill.GiftedID)) {
                chanceToGainSkill += (int) Math.round(PilotUpgradeCost.getGiftedPercent(house::getConfig));
            }

            int dieRoll = CampaignMain.campaignMain.getRandomNumber(100) + 1;
            if (dieRoll < chanceToGainSkill) {
                skillToAdd = SPilotSkills.getRandomSkill(this, unit.getType());
                if ((skillToAdd != null) && !skillToAdd.choose(unit.getEntity(), this)) {
                    // the unit has no weapon for this skill
                    skillToAdd = null;
                }
            }
        }

        /*
         * If the pilot gains a skill or levels up, clear his experience.
         */
        if (shouldLevelUp || shouldLevelDown || skillToAdd != null) {
            setExperience(0);
        }

        /*
         * Do the actual levelling up, if necessary.
         */
        if (shouldLevelUp) {

            int random = CampaignMain.campaignMain.getRandomNumber(10);
            boolean levelGunnery = false;
            boolean levelPiloting = false;

            if (CampaignMain.campaignMain.getBooleanConfig("AllowAsymmetricPilotLevels")) {
                // Have the differential modify it.  The further away from x/x+1 they are, the more likely
                // to level up in a manner that pushes it toward x/x+1, but can still get quite varied levelups

                // at 4/5, differential = -1
                // at 3/5, differential = -2
                // at 4/4, differential = 0
                // at 4/3, differential = 1

                if ((random - differential) < 5) {
                    levelGunnery = true;
                } else {
                    levelPiloting = true;
                }

            } else {
                if (differential > 0) {
                    levelGunnery = true;
                } else if (differential < 0) {
                    levelPiloting = true;
                } else if (random < 3 || (unit.getEntity() instanceof Infantry && random < 5)) {
                    levelPiloting = true; // 50/50 for Infantry
                } else {
                    levelGunnery = true;
                }
            }

            /*
             * The natural aptitude skills sometimes make it possible to get an
             * otherwise banned level up. Check to make sure that the
             * piloting/gunnery level rolled isn't going to break the caps.
             *
             * If there is an underage, check the opposite skill and switch the
             * upgrade if possible. If a flip isn't allowed, don't return and
             * send the elite message.
             */
            if (levelGunnery && getGunnery() <= bestGunnery) {
                levelGunnery = false;
                if (getPiloting() > bestPiloting) {
                    levelPiloting = true;
                } else {
                    pilotIsElite = true;
                }
            }
            if (levelPiloting && getPiloting() <= bestPiloting) {
                levelPiloting = false;
                if (getGunnery() > bestGunnery) {
                    levelGunnery = true;
                } else {
                    pilotIsElite = true;
                }
            }

            // do the actual level ups
            if (levelGunnery) {
                setGunnery(getGunnery() - 1);
            } else if (levelPiloting) {

                if (unit.getEntity() instanceof Infantry) {
                    if (((Infantry) unit.getEntity()).canMakeAntiMekAttacks()) {
                        setPiloting(getPiloting() - 1);
                    } else {
                        // do not change piloting for Non-AntiMek Infantry
                        levelPiloting = false;
                    }
                } else {
                    setPiloting(getPiloting() - 1);
                }
            }

            // only send returns if the pilot was actually changed (might have
            // been untouched because of caps)
            if (levelGunnery || levelPiloting) {
                unit.setPilot(this);// refresh pilot! HACKY! CHANGE!
                return String.format(" and advanced a level. %s is now %s/%s [Old BV: %s/New BV: %s]", getName(), getGunnery(), getPiloting(), oldBV, unit.getBVForMatch());
            }
        }

        /*
         * Do actual leveling down, if necessary.
         */
        else if (shouldLevelDown) {

            // return pilot to faction base
            setGunnery(owner.getMyHouse().getBaseGunner(unit.getType()));
            setPiloting(owner.getMyHouse().getBasePilot(unit.getType()));

            // Store the old name for use in return, and change to successor
            // name
            String oldName = getName();

            // Age the pilot. Odds of someone getting beyond a 10th generation
            // elite are so slim that we need not worry.
            if (oldName.endsWith("Jr.")) {
                setName(String.format("%sIII", oldName.substring(0, oldName.lastIndexOf("Jr."))));
            } else if (oldName.endsWith("III")) {
                setName(String.format("%sIV", oldName.substring(0, oldName.lastIndexOf("III"))));
            } else if (oldName.endsWith("IV")) {
                setName(String.format("%sV", oldName.substring(0, oldName.lastIndexOf("IV"))));
            } else if (oldName.endsWith("V")) {
                setName(String.format("%sI", oldName));
            } else if (oldName.endsWith("VI")) {
                setName(String.format("%sI", oldName));
            } else if (oldName.endsWith("VII")) {
                setName(String.format("%sI", oldName));
            } else if (oldName.endsWith("VIII")) {
                setName(String.format("%sIX", oldName.substring(0, oldName.lastIndexOf("VIII"))));
            } else if (oldName.endsWith("IX")) {
                setName(String.format("%sX", oldName.substring(0, oldName.lastIndexOf("IX"))));
            } else {
                setName(String.format("%s Jr.", oldName));
            }

            // New pilots are getting old injuries
            super.setHits(0);

            unit.setPilot(this);// refresh pilot! HACKY! CHANGE!
            return String.format(". %s grew weary of war and retired from active duty. The unit was passed on to %s [%s/%s, Old BV: %s/New BV: %s]", oldName, getName(), getGunnery(), getPiloting(), oldBV, unit.getBVForMatch());
        }

        if (skillToAdd != null) {

            if (skillToAdd instanceof EdgeSkill) {
                if (getSkills().has(PilotSkill.EdgeSkillID)) {
                    skillToAdd = (SPilotSkill) getSkills().getPilotSkill(PilotSkill.EdgeSkillID);
                    ((EdgeSkill) skillToAdd).setLevel(skillToAdd.getLevel() + 1);
                }
            } else if (skillToAdd instanceof AstechSkill) {
                if (getSkills().has(PilotSkill.AsTechSkillID)) {
                    skillToAdd = (SPilotSkill) getSkills().getPilotSkill(PilotSkill.AsTechSkillID);
                    ((AstechSkill) skillToAdd).setLevel(skillToAdd.getLevel() + 1);
                }
            }

            skillToAdd.addToPilot(this);
            skillToAdd.modifyPilot(this);
            unit.setPilot(this);// refresh pilot! HACKY! CHANGE!

            int newBV = unit.getBVForMatch();

            if (skillToAdd instanceof AstechSkill && !CampaignMain.campaignMain.isUsingAdvanceRepair()) {
                CampaignMain.campaignMain.toUser(String.format("PL|SF|%s", owner.getFreeBays()), owner.getName(), false);
            }

            String toSend = String.format(". %s gained the %s skill", getName(), skillToAdd.getName());

            if (newBV != oldBV) {
                toSend += String.format(" [Old BV: %s/New BV: %s]", oldBV, newBV);
            }

            return toSend;
        }

        /*
         * NOTE: ShortResolver looks for "is elite" in SkillImprovement returns
         * to differentiate between those units which level up and those which
         * simply cannot level. If this message is changed at all, make sure to
         * update the ShortResovler as well.
         */
        if (pilotIsElite) {
            return String.format(" but could not level up because %s is elite", getName());
        }
        // else
        return "";
    }// end checkForPilotSkillImprovement

    /**
     * Writes the pilot as a message to the client, with the names of the skills. The fields are read by their order, so it
     * must not change.
     *
     * @param delimiter the text between the fields
     *
     * @return the text
     */
    public String toClientText(String delimiter) {
        SerializedMessage result = new SerializedMessage(delimiter);
        appendExperienceAndSkills(result);
        result.append(getSkills().size());
        for (PilotSkill skill : getSkills().getPilotSkills()) {
            SPilotSkill pilotSkill = (SPilotSkill) skill;
            result.append(pilotSkill.getId());
            result.append(pilotSkill.getName());
            result.append(pilotSkill.getLevel());
            result.append(pilotSkill.getAbbreviation());
            appendDetails(result, pilotSkill);
        }
        result.append(getKills());

        // the client shows the hits by the rules of BattleTech: a pilot with less than one hit has one
        int shownHits = 0;
        if (PilotCare.areWoundsKept() && (getHits() != 0)) {
            shownHits = Math.max(1,
                  getHits() / PilotCare.getDamagePerWound());
        }
        result.append(shownHits);
        result.append(getTrainingState().toNumber());
        return result.toString();
    }

    /**
     * Writes the pilot for a saved file, which {@link #fromFileFormat(String, String)} reads. The fields are read by their
     * order, so it must not change.
     *
     * @param delimiter the text between the fields
     *
     * @return the text
     */
    public String toSaveText(String delimiter) {
        SerializedMessage result = new SerializedMessage(delimiter);
        appendExperienceAndSkills(result);
        result.append(getSkills().size());
        for (PilotSkill skill : getSkills().getPilotSkills()) {
            SPilotSkill pilotSkill = (SPilotSkill) skill;
            result.append(pilotSkill.getId());
            result.append(pilotSkill.getLevel());
            appendDetails(result, pilotSkill);
        }
        result.append(getKills());
        if (getCurrentFaction().isBlank()) {
            result.append(CampaignMain.campaignMain.getConfig("NewbieHouseName"));
        } else {
            result.append(getCurrentFaction());
        }
        result.append(getPilotId());
        result.append(PilotCare.areWoundsKept() ? getHits() : 0);
        result.append(getTrainingState().toNumber());
        result.append(healingPeriod);
        result.append(healedWounds);
        return result.toString();
    }

    private void appendExperienceAndSkills(SerializedMessage result) {
        result.append(getName());
        result.append(getExperience());
        result.append(getGunnery());
        result.append(getPiloting());
    }

    /** Adds the values that only some skills have. */
    private void appendDetails(SerializedMessage result, SPilotSkill skill) {
        if (skill instanceof WeaponSpecialistSkill) {
            result.append(getWeapon());
        }
        if (skill instanceof TraitSkill) {
            result.append(getTraitName());
        }
        if ((skill instanceof MegaMekAbilitySkill abilitySkill) && abilitySkill.getAbility().hasChoice()) {
            result.append(getAbilityChoice(skill.getId()));
        }
        if (skill instanceof EdgeSkill edge) {
            result.append(edge.getTac());
            result.append(edge.getKO());
            result.append(edge.getHeadHit());
            result.append(edge.getExplosion());
        }
    }

    /**
     * @param delimiter the text between the fields
     * @param toPlayer   {@code true} for the message to the client, {@code false} for the saved text
     * @return the text
     *
     * @deprecated use {@link #toClientText(String)} or {@link #toSaveText(String)}
     */
    @Deprecated(since = "0.8.0", forRemoval = true)
    public String toFileFormat(String delimiter, boolean toPlayer) {
        return toPlayer ? toClientText(delimiter) : toSaveText(delimiter);
    }

    /**
     * @param period the present month of the player
     *
     * @return how many wounds were healed in it for support points
     */
    public int getHealedWounds(String period) {
        return healingPeriod.equals(period) ? healedWounds : 0;
    }

    /**
     * Heals a wound and notes it for the limit of the month.
     *
     * @param period the present month of the player
     */
    public void healWound(String period) {
        healedWounds = getHealedWounds(period) + 1;
        healingPeriod = period;
        setHits(Math.max(0, getHits() - 1));
    }

    public void fromFileFormat(String s, String delimiter) {

        TraitSkill traitSkill = null;

        try {
            StringTokenizer stringTokenizer = new StringTokenizer(s, delimiter);

            if (stringTokenizer.countTokens() < 1) {
                setName("NULL");
                return;
            }
            setName(TokenReader.readString(stringTokenizer));
            setExperience(TokenReader.readInt(stringTokenizer));
            setGunnery(TokenReader.readInt(stringTokenizer));
            setPiloting(TokenReader.readInt(stringTokenizer));
            int skills = TokenReader.readInt(stringTokenizer);
            for (int i = 0; i < skills; i++) {
                SPilotSkill skill = SPilotSkills.getPilotSkill(TokenReader.readInt(stringTokenizer));
                int level = TokenReader.readInt(stringTokenizer);
                if (skill instanceof AstechSkill) {
                    skill = new AstechSkill(PilotSkill.AsTechSkillID);
                }

                if (skill instanceof WeaponSpecialistSkill) {
                    setWeapon(TokenReader.readString(stringTokenizer));
                }
                if (skill instanceof TraitSkill) {
                    String traitName = TokenReader.readString(stringTokenizer);

                    if (traitName.equalsIgnoreCase("none")) {
                        traitSkill = (TraitSkill) skill;
                    } else {
                        setTraitName(traitName);
                    }
                }

                if ((skill instanceof MegaMekAbilitySkill abilitySkill) && abilitySkill.getAbility().hasChoice()) {
                    setAbilityChoice(skill.getId(), TokenReader.readString(stringTokenizer));
                }

                if (skill instanceof EdgeSkill) {
                    skill = new EdgeSkill(PilotSkill.EdgeSkillID);
                    ((EdgeSkill) skill).setTac(TokenReader.readBoolean(stringTokenizer));
                    ((EdgeSkill) skill).setKO(TokenReader.readBoolean(stringTokenizer));
                    ((EdgeSkill) skill).setHeadHit(TokenReader.readBoolean(stringTokenizer));
                    ((EdgeSkill) skill).setExplosion(TokenReader.readBoolean(stringTokenizer));
                }

                skill.setLevel(level);
                skill.addToPilot(this);
                skill.modifyPilot(this);
            }

            setKills(TokenReader.readInt(stringTokenizer));

            setCurrentFaction(TokenReader.readString(stringTokenizer));

            setPilotId(TokenReader.readInt(stringTokenizer));

            setHits(TokenReader.readInt(stringTokenizer));

            setTrainingState(TrainingState.fromNumber(TokenReader.readInt(stringTokenizer)));

            // pilots who were saved before they could be healed have no such values
            if (stringTokenizer.countTokens() > 1) {
                healingPeriod = TokenReader.readString(stringTokenizer);
                healedWounds = Math.max(0, TokenReader.readInt(stringTokenizer));
            }

            /*
             * sometimes a pilot doesn't get assigned a skill this code fixes
             * that however, the Trait skill needs a house name other wise they
             * default to common.
             */
            if (traitSkill != null) {
                traitSkill.assignTrait(this);
            }

            if (getPilotId() == -1) {
                setPilotId(CampaignMain.campaignMain.getAndUpdateCurrentPilotID());
            }
        } catch (Exception ex) {
            LOGGER.error(ex, String.format("Error loading Pilot %s", getName()));
        }
    }

    /**
     * @return Returns the originalID.
     */
    public int getOriginalID() {
        return originalID;
    }

    /**
     * @param originalID The originalID to set.
     */
    public void setOriginalID(int originalID) {
        this.originalID = originalID;
    }

    /**
     * @return Returns the pickedUpID.
     */
    public int getPickedUpID() {
        return pickedUpID;
    }

    /**
     * @param pickedUpID The pickedUpID to set.
     */
    public void setPickedUpID(int pickedUpID) {
        this.pickedUpID = pickedUpID;
    }

    /**
     * sets Pilots living status
     *
     * @param death - whether the pilot is alive or dead
     */
    public void setDeath(boolean death) {
        this.death = death;
    }

    /**
     * @return Returns living status.
     */
    public boolean isDead() {
        return death;
    }

    /**
     * @return String
     *
     * @author Torren (Jason Tighe)
     */
    public String getPilotCaptureMessageToOwner(SUnit unit) {
        BufferedReader dis = null;
        try {

            File folder = new File("./data/pilotmessages");

            if (!folder.exists()) {
                folder.mkdir();
            }

            String scrapFile = "/pilotcapturemessagestoowner.txt";
            // MWLogger.errLog(folder.getPath()+scrapFile);
            FileInputStream fileInputStream = new FileInputStream(folder.getPath() + scrapFile);
            dis = new BufferedReader(new InputStreamReader(fileInputStream));
            int messages = Integer.parseInt(dis.readLine());
            Random rand = new Random();
            int id = rand.nextInt(messages);
            String scrapMessage = "";
            while (dis.ready()) {
                scrapMessage = dis.readLine();
                if (id <= 0) {
                    break;
                }
                id--;
            }
            String scrapMessageWithPilot = scrapMessage.replaceAll("PILOT", getName());
            return scrapMessageWithPilot.replaceAll("UNIT", unit.getModelName());

        } catch (FileNotFoundException fnfn) {
            return String.format("%s was captured by enemy forces after fleeing the %s.", getName(), unit.getModelName());
        } catch (Exception e) {
            LOGGER.error(e, "A problem occurred with your pilot capture messages to owner File!");
            return String.format("%s was captured by enemy forces after fleeing the %s.", getName(), unit.getModelName());
        } finally {
            if (dis != null) {
                try {
                    dis.close();
                } catch (IOException e) {
                    LOGGER.error(e, "Unable to close reader in GetPilotCaptureMessageToOwner - {}",
                          e.getLocalizedMessage());
                }
            }
        }

    }

    /**
     * @return String
     *
     * @author Torren (Jason Tighe)
     */
    public String getPilotCaptureAndDefectedMessage(SUnit unit, SHouse house) {
        BufferedReader dis = null;
        try {

            File folder = new File("./data/pilotmessages");

            if (!folder.exists()) {
                folder.mkdir();
            }

            String scrapFile = "/pilotcaptureanddefectedmessages.txt";
            // MWLogger.errLog(folder.getPath()+scrapFile);
            FileInputStream fis = new FileInputStream(folder.getPath() + scrapFile);
            dis = new BufferedReader(new InputStreamReader(fis));
            int messages = Integer.parseInt(dis.readLine());
            Random rand = new Random();
            int id = rand.nextInt(messages);
            String scrapMessage = "";
            while (dis.ready()) {
                scrapMessage = dis.readLine();
                if (id <= 0) {
                    break;
                }
                id--;
            }
            String scrapMessageWithPilot = scrapMessage.replaceAll("PILOT", getName());
            String scrapMessageWithHouse = scrapMessageWithPilot.replaceAll("HOUSE", house.getNameAsLink());
            return scrapMessageWithHouse.replaceAll("UNIT", unit.getModelName());

        } catch (FileNotFoundException fnfn) {
            return String.format("%s was rescued from his unit by our infantry and has decided to join %s.", getName(), house.getColoredNameAsLink());
        } catch (Exception e) {
            LOGGER.error(e, "A problem occurred with your pilot capture messages defect File!");
            return String.format("%s was rescued from his unit by our infantry and has decided to join %s.", getName(), house.getColoredNameAsLink());
        } finally {
            if (dis != null) {
                try {
                    dis.close();
                } catch (IOException e) {
                    LOGGER.error(e,
                          "Unable to close reader in GetPilotCaptureAndDefectedMessage - {}",
                          e.getLocalizedMessage());
                }
            }
        }
    }

    /**
     * @param unit
     *
     * @return String
     *
     * @author Torren (Jason Tighe)
     */
    public String getPilotCaptureAndRemovedMessage(SUnit unit) {
        BufferedReader dis = null;

        try {
            File folder = new File("./data/pilotmessages");

            if (!folder.exists()) {
                folder.mkdir();
            }

            String scrapFile = "/pilotcaptureandremovedmessages.txt";
            // MWLogger.errLog(folder.getPath()+scrapFile);
            FileInputStream fis = new FileInputStream(folder.getPath() + scrapFile);
            dis = new BufferedReader(new InputStreamReader(fis));
            int messages = Integer.parseInt(dis.readLine());
            Random rand = new Random();
            int id = rand.nextInt(messages);
            String scrapMessage = "";
            while (dis.ready()) {
                scrapMessage = dis.readLine();
                if (id <= 0) {
                    break;
                }
                id--;
            }
            String scrapMessageWithPilot = scrapMessage.replaceAll("PILOT", getName());
            return scrapMessageWithPilot.replaceAll("UNIT", unit.getModelName());

        } catch (FileNotFoundException fnfn) {
            return String.format("%s captured by our infantry transferred to HQ for interrogation.", getName());
        } catch (Exception e) {
            LOGGER.error(e, "A problem occurred with your pilot capture messages defect File!");
            return String.format("%s captured by our infantry transferred to HQ for interrogation.", getName());
        } finally {
            if (dis != null) {
                try {
                    dis.close();
                } catch (IOException e) {
                    LOGGER.error(e,
                          "Unable to close reader in GetPilotCaptureAndRemoveMessage - {}",
                          e.getLocalizedMessage());
                }
            }
        }

    }

    // STATIC METHODS

    /**
     * @return String
     *
     * @author Torren (Jason Tighe)
     */
    public String getPilotRescueMessage(SUnit unit) {
        BufferedReader dis = null;
        try {

            File folder = new File("./data/pilotmessages");

            if (!folder.exists()) {
                folder.mkdir();
            }

            String scrapFile = "/pilotrescuemessages.txt";
            // MWLogger.errLog(folder.getPath()+scrapFile);
            FileInputStream fis = new FileInputStream(folder.getPath() + scrapFile);
            dis = new BufferedReader(new InputStreamReader(fis));
            int messages = Integer.parseInt(dis.readLine());
            Random rand = new Random();
            int id = rand.nextInt(messages);
            String scrapMessage = "";
            while (dis.ready()) {
                scrapMessage = dis.readLine();
                if (id <= 0) {
                    break;
                }
                id--;
            }
            String scrapMessageWithPilot = scrapMessage.replaceAll("PILOT", getName());
            return scrapMessageWithPilot.replaceAll("UNIT", unit.getModelName());

        } catch (FileNotFoundException fnfn) {
            return String.format("%s hiked back to base.", getName());
        } catch (Exception e) {
            LOGGER.error(e, "A problem occurred with your pilot capture messages File!");
            return String.format("%s hiked back to base.", getName());
        } finally {
            if (dis != null) {
                try {
                    dis.close();
                } catch (IOException e) {
                    LOGGER.error(e, "Unable to close reader in GetPilotRescueMessage - {}", e.getLocalizedMessage());
                }
            }
        }

    }

}
