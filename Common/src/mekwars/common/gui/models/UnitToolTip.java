/*
 * Copyright (C) 2027 The MegaMek Team. All Rights Reserved.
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

package mekwars.common.gui.models;

import java.awt.Color;
import java.text.MessageFormat;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.ResourceBundle;
import javax.swing.UIManager;

import jakarta.annotation.Nullable;
import megamek.codeUtilities.MathUtility;
import megamek.common.equipment.AmmoMounted;
import megamek.common.equipment.WeaponMounted;
import megamek.common.units.Entity;
import megamek.common.units.Infantry;
import mekwars.common.House;
import mekwars.common.Unit;
import mekwars.common.campaign.CArmy;
import mekwars.common.campaign.CUnit;
import mekwars.common.campaign.clientutils.protocol.IClient;
import mekwars.common.campaign.pilot.Pilot;
import mekwars.common.gui.ClientTheme;
import mekwars.common.gui.StatusColors;
import mekwars.common.gui.StatusColors.Meaning;
import mekwars.common.gui.WindowParts;
import mekwars.common.gui.panels.CHQPanel;
import mekwars.common.util.StringUtils;
import mekwars.common.util.UnitUtils;
import mekwars.common.util.unitdamage.UnitRestorer;

/**
 * The tooltip of a unit in the headquarters, with one part each for the pilot, the unit, its weapons, its quirks and the
 * campaign. The player chooses whether it has the technical parts and the portrait of the pilot.
 */
class UnitToolTip {
    /** The setting for the portrait of the pilot. */
    static final String PORTRAIT_SETTING = "SHOW_PILOT_PORTRAIT";
    private static final ResourceBundle MESSAGES = ResourceBundle.getBundle("mekwars.common.gui.models.UnitToolTip");
    private static final int WIDTH = 300;

    private final CHQPanel headquarters;
    private final IClient client;
    private final CUnit unit;
    private final Entity entity;
    private final CArmy army;
    private final StringBuilder html = new StringBuilder();

    /**
     * @param headquarters the panel that shows the unit
     * @param unit         the unit
     * @param army         the army in which the unit is shown, or {@code null} for the hangar
     */
    UnitToolTip(CHQPanel headquarters, CUnit unit, @Nullable CArmy army) {
        this.headquarters = headquarters;
        this.client = headquarters.getClient();
        this.unit = unit;
        this.entity = unit.getEntity();
        this.army = army;
    }

    /** @return the whole text in HTML */
    String build() {
        html.append("<html><body><table width=").append(WIDTH).append(" cellspacing=0 cellpadding=1>");
        addTitle();
        addPilot();
        boolean isExpanded = client.getConfig().isParam("EXPANDEDUNITTOOLTIP");
        addSection("unit", getUnitLines(isExpanded));
        if (isExpanded) {
            addWeapons();
        }
        // losses of ammunition are important enough for the short tooltip
        if (isExpanded || isAmmoMissing()) {
            addAmmo();
        }
        if (isExpanded) {
            if (isServerSetting("EnableQuirks")) {
                addQuirks();
            }
        }
        addSection("campaign", getCampaignLines());
        html.append("</table></body></html>");
        return html.toString();
    }

    private void addTitle() {
        boolean hasChassis = (unit.getType() == Unit.MEK) && !entity.isOmni();
        String name = hasChassis ? (entity.getChassis() + ' ' + unit.getModelName()) : unit.getModelName();
        addWideRow("<b><font size=+1>" + escape(name) + "</font></b>&nbsp; " + muted("#" + unit.getId()));

        int battleValue = isServerSetting("UseBaseBVForMatching") ? unit.getBaseBV() : unit.getBV();
        String value = format("battleValue", battleValue);
        if (MathUtility.parseBoolean(client.getConfigParam("ShowUnitBaseBV"), false)
                  && (unit.getBV() != unit.getBaseBV())) {
            value += ' ' + format("baseBattleValue", unit.getBaseBV());
        }
        addWideRow(format("summary", entity.getWeightClassName(), entity.getWeight(), value));

        UnitState state = UnitState.find(unit, headquarters, army == null);
        if ((state != UnitState.READY) && (state != UnitState.IN_ARMY)) {
            addWideRow(colored(state.getText("", false), state.getMeaning()));
        }
        if (isAmmoMissing()) {
            addWideRow(colored(MESSAGES.getString("ammoMissing"), Meaning.WARNING));
        }
        if (unit.isWaiting()) {
            addWideRow(colored(MESSAGES.getString("waiting"), Meaning.WARNING));
        }
    }

    private boolean isAmmoMissing() {
        return headquarters.isKeepingDamage() && !UnitUtils.hasAllAmmo(entity);
    }

    private void addPilot() {
        addHeading("pilot");
        if (unit.hasVacantPilot()) {
            addWideRow(muted(MESSAGES.getString("noPilot")));
            return;
        }
        Pilot pilot = unit.getPilot();
        StringBuilder text = new StringBuilder();
        text.append("<b>").append(escape(pilot.getName())).append("</b>&nbsp; ").append(getSkills(pilot)).append("<br>");
        text.append(muted(format("experience", pilot.getExperience(), pilot.getKills())));
        if (pilot.getHits() > 0) {
            text.append("<br>").append(colored(format("hits", pilot.getHits()), Meaning.WARNING));
        }
        House house = client.getData().getHouseByName(client.getPlayer().getHouse());
        if ((pilot.getSkills().size() > 0) && (house != null)) {
            text.append("<br>").append(escape(pilot.getSkillString(false, house.getBasePilotSkill(unit.getType()))));
        }

        String portrait = client.getConfig().isParam(PORTRAIT_SETTING) ? PilotPortrait.find(unit) : null;
        if (portrait == null) {
            addWideRow(text.toString());
        } else {
            html.append("<tr><td valign=top width=").append(PilotPortrait.WIDTH + 8).append("><img src=\"").append(portrait)
                  .append("\" width=").append(PilotPortrait.WIDTH).append(" height=").append(PilotPortrait.HEIGHT)
                  .append("></td><td valign=top>").append(text).append("</td></tr>");
        }
    }

    private String getSkills(Pilot pilot) {
        boolean hasPiloting = switch (unit.getType()) {
            case Unit.MEK, Unit.VEHICLE, Unit.AERO -> true;
            case Unit.INFANTRY, Unit.BATTLEARMOR -> (entity instanceof Infantry infantry) && infantry.canMakeAntiMekAttacks();
            default -> false;
        };
        return hasPiloting ? (pilot.getGunnery() + "/" + pilot.getPiloting()) : String.valueOf(pilot.getGunnery());
    }

    private Map<String, String> getUnitLines(boolean isExpanded) {
        Map<String, String> lines = new LinkedHashMap<>();
        if (headquarters.isKeepingDamage()) {
            DamageLevel damage = DamageLevel.find(entity);
            lines.put("damage", getDamageText(damage));
            if (damage != DamageLevel.NONE) {
                lines.put("remaining", format("remainingValue", getPercent(entity.getArmorRemainingPercent()),
                      getPercent(entity.getInternalRemainingPercent())));
            }
        }
        if (isExpanded) {
            lines.put("movement", getMovement());
            lines.put("armor", format("armorValue", entity.getTotalArmor(), entity.getTotalOArmor(),
                  entity.getArmorWeight()));
            lines.put("heat", String.valueOf(entity.getHeatCapacity()));
            lines.put("flipArms", MESSAGES.getString(entity.canFlipArms() ? "yes" : "no"));
        } else if (unit.getType() == Unit.VEHICLE) {
            lines.put("movement", escape(entity.getMovementModeAsString()));
        }
        lines.put("targeting", escape(unit.getTargetSystemTypeDesc()));
        if (MathUtility.parseBoolean(client.getConfigParam("ShowUnitTechBase"), false)) {
            lines.put("techBase", MESSAGES.getString(entity.isClan() ? "clan" : "innerSphere"));
        }
        String cargo = getCargo();
        if (!cargo.isEmpty()) {
            lines.put("cargo", cargo);
        }
        return lines;
    }

    private String getDamageText(DamageLevel damage) {
        return colored(MESSAGES.getString("damage." + damage.name()), damage.getMeaning());
    }

    /** Units without armor have a number below zero, and no armor to lose. */
    private static int getPercent(double share) {
        return (share < 0) ? 100 : (int) Math.round(share * 100);
    }

    private String getMovement() {
        StringBuilder movement = new StringBuilder();
        movement.append(entity.getWalkMP()).append('/').append(entity.getRunMPWithoutMASC());
        if (entity.getMASC() != null) {
            movement.append(" (").append(entity.getRunMP()).append(')');
        }
        if (entity.getJumpMP() != 0) {
            movement.append('/').append(entity.getJumpMP());
        }
        if (unit.getType() == Unit.VEHICLE) {
            movement.append(", ").append(escape(entity.getMovementModeAsString()));
        }
        return movement.toString();
    }

    /** MegaMek separates the lines of this text in HTML. */
    private String getCargo() {
        String cargo = entity.getUnusedString();
        if ((cargo == null) || cargo.isBlank()) {
            return "";
        }
        if (isServerSetting("UseFullCapacityDescription")) {
            return cargo.endsWith("<br>") ? cargo.substring(0, cargo.length() - "<br>".length()) : cargo;
        }
        return cargo.startsWith("Troops") ? cargo.substring("Troops - ".length()) : "";
    }

    /** Equal weapons at the same place share one line. */
    private void addWeapons() {
        Map<String, Integer> weapons = new LinkedHashMap<>();
        for (WeaponMounted weapon : entity.getWeaponList()) {
            String place = entity.getLocationAbbr(weapon.getLocation());
            if (weapon.isRearMounted()) {
                place = format("rear", place);
            }
            weapons.merge(escape(weapon.getName()) + "</td><td align=right>" + muted(escape(place)), 1, Integer::sum);
        }
        if (weapons.isEmpty()) {
            return;
        }
        addHeading("weapons");
        html.append("<tr><td colspan=2><table width=100% cellspacing=0 cellpadding=0>");
        weapons.forEach((weapon, count) -> html.append("<tr><td>").append((count > 1) ? (count + "x ") : "").append(weapon)
                                                 .append("</td></tr>"));
        html.append("</table></td></tr>");
    }

    /** Shows for each bin how many shots are left, and how many it has room for. */
    private void addAmmo() {
        List<AmmoMounted> bins = entity.getAmmo();
        if (bins.isEmpty()) {
            return;
        }
        addHeading("ammo");
        html.append("<tr><td colspan=2><table width=100% cellspacing=0 cellpadding=0>");
        for (AmmoMounted bin : bins) {
            int shots = bin.getUsableShotsLeft();
            int fullShots = UnitRestorer.getFullShots(bin);
            String count = format("ammoCount", shots, fullShots);
            if (shots < fullShots) {
                count = "<b>" + colored(count, (shots <= 0) ? Meaning.DANGER : Meaning.WARNING) + "</b>";
            }
            String place = (bin.getLocation() == Entity.LOC_NONE) ? "" : entity.getLocationAbbr(bin.getLocation());
            html.append("<tr><td>").append(escape(bin.getType().getShortName())).append("</td><td align=right>").append(count)
                  .append("</td><td align=right width=40>").append(muted(escape(place))).append("</td></tr>");
        }
        html.append("</table></td></tr>");
    }

    /** The server sends the quirks in HTML, with a star before each but the first. */
    private void addQuirks() {
        String quirks = unit.getHtmlQuirksList().replace("*", "").strip();
        if (!quirks.isEmpty()) {
            addHeading("quirks");
            addWideRow(quirks);
        }
    }

    private Map<String, String> getCampaignLines() {
        Map<String, String> lines = new LinkedHashMap<>();
        if (unit.getC3Level() > 0) {
            lines.put("c3", getC3Text());
        }
        if (client.getPlayer().getMyHouse().getNonFactionUnitsCostMore()) {
            lines.put("techs", String.valueOf(getTechs()));
        }
        if (unit.isSupportUnit()) {
            lines.put("role", MESSAGES.getString("support"));
        }
        if (headquarters.getPlayer().getAmountOfTimesUnitExistsInArmies(unit.getId()) > 0) {
            lines.put("armies", headquarters.getPlayer().getArmiesUnitIsIn(unit.getId()).strip().replace(" ", ", "));
        }
        if (unit.getLifeTimeRepairCost() > 0) {
            lines.put("repairCosts", format("repairCostsValue", unit.getCurrentRepairCost(), unit.getLifeTimeRepairCost()));
        }
        lines.put("origin", escape(unit.getProducer()));
        if ((unit.getScrappableFor() > 0) && !isServerSetting("UseAdvanceRepair") && !isServerSetting("UseSimpleRepair")) {
            lines.put("scrapValue", client.moneyOrFluMessage(true, false, unit.getScrappableFor()));
        }
        return lines;
    }

    private int getTechs() {
        String setting = "TechsFor" + Unit.getWeightClassDesc(unit.getWeightClass()) + Unit.getTypeClassDesc(unit.getType());
        int techs = MathUtility.parseInt(client.getServerConfigs(setting), 0);
        if (client.getPlayer().getMyHouse().houseSupportsUnit(unit.getUnitFilename())) {
            return techs;
        }
        return (int) (techs * MathUtility.parseFloat(client.getServerConfigs("NonFactionUnitsIncreasedTechs"), 0.0f));
    }

    private String getC3Text() {
        String text = MESSAGES.getString(switch (unit.getC3Level()) {
            case Unit.C3_SLAVE -> "c3.slave";
            case Unit.C3_MASTER -> "c3.master";
            case Unit.C3M_MASTER -> "c3.dualMaster";
            default -> "c3.improved";
        });
        if (army == null) {
            return text;
        }
        Integer master = army.getC3Network().get(unit.getId());
        if (master != null) {
            text += format("c3.linkedTo", master);
        }
        if (unit.hasBeenC3LinkedTo(army)) {
            List<String> linked = new ArrayList<>();
            army.getC3Network().forEach((slave, itsMaster) -> {
                if (itsMaster == unit.getId()) {
                    linked.add("#" + slave);
                }
            });
            text += format("c3.masterFor", String.join(", ", linked));
        }
        return text;
    }

    private boolean isServerSetting(String setting) {
        return MathUtility.parseBoolean(client.getServerConfigs(setting), false);
    }

    private void addSection(String heading, Map<String, String> lines) {
        addHeading(heading);
        lines.forEach((key, value) -> html.append("<tr><td valign=top width=90>").append(muted(MESSAGES.getString(key)))
                                            .append("</td><td width=210>").append(value).append("</td></tr>"));
    }

    private void addHeading(String key) {
        String heading = MESSAGES.getString(key + ".heading");
        if (WindowParts.isConsole()) {
            heading = heading.toUpperCase(Locale.getDefault());
        }
        String line = StringUtils.color2html(UIManager.getColor("Component.borderColor"));
        html.append("<tr><td colspan=2 style=\"padding-top: 7px; border-bottom: 1px solid ").append(line).append("\"><b>")
              .append(colored(heading, WindowParts.getAccentColor())).append("</b></td></tr>");
    }

    private void addWideRow(String text) {
        html.append("<tr><td colspan=2>").append(text).append("</td></tr>");
    }

    private String colored(String text, Meaning meaning) {
        Color background = UIManager.getColor("ToolTip.background");
        return colored(text, StatusColors.parse(client.getConfigParam(StatusColors.SETTING)).getColor(meaning, background));
    }

    private static String muted(String text) {
        return colored(text, WindowParts.getMutedColor());
    }

    private static String colored(String text, Color color) {
        String readable = ClientTheme.readableHtml(StringUtils.color2html(color), "ToolTip.background");
        return "<font color=\"" + readable + "\">" + text + "</font>";
    }

    private static String format(String key, Object... values) {
        return MessageFormat.format(MESSAGES.getString(key), values);
    }

    /** Players choose some of the names, and they must not add pictures or links to the tooltip. */
    static String escape(String text) {
        return text.replace("&", "&amp;").replace("<", "&lt;").replace(">", "&gt;");
    }
}
