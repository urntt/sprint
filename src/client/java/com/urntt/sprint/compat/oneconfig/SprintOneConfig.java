package com.urntt.sprint.compat.oneconfig;

import com.urntt.sprint.SprintClient;
import com.urntt.sprint.compat.OneConfigBridge;
import com.urntt.sprint.config.EditableSettings;
import com.urntt.sprint.config.SceneRules;
import com.urntt.sprint.config.SettingKeys;
import com.urntt.sprint.config.SprintSpeed;
import com.urntt.sprint.config.SprintValues;
import com.urntt.sprint.config.Toggle;
import org.jspecify.annotations.Nullable;
import org.polyfrost.oneconfig.api.config.v1.Config;
import org.polyfrost.oneconfig.api.config.v1.annotations.MasterToggle;
import org.polyfrost.oneconfig.api.config.v1.annotations.Number;
import org.polyfrost.oneconfig.api.config.v1.annotations.Switch;

/**
 * The settings OneConfig manages in OneConfig mode: the main toggle on the mod's card, off by default, the features,
 * and the sprint speed, with the same defaults as the mod's own. There are no defaults, reset rules, or multiplayer rules;
 * OneConfig's profiles take their place, so once the toggle is on, the mod applies in singleplayer and on every
 * server. Titles, descriptions, and subcategories are the mod's translation keys, which OneConfig translates.
 */
public final class SprintOneConfig extends Config implements EditableSettings {
	/** The mod icon, as named in {@code fabric.mod.json}, as a resource path for OneConfig's mod card. */
	private static final String ICON_PATH = "/assets/" + SprintClient.MOD_ID + "/icon.png";

	/** The toggle on the mod's OneConfig card, which is the main toggle. */
	@MasterToggle
	public boolean enabled = SprintValues.ONECONFIG_DEFAULTS.get(Toggle.ENABLED);

	@Switch(
			title = SettingKeys.FORCE_SPRINT,
			description = SettingKeys.FORCE_SPRINT + SettingKeys.DESCRIPTION,
			subcategory = SettingKeys.SECTION_FEATURES)
	public boolean forceSprint = SprintValues.ONECONFIG_DEFAULTS.get(Toggle.FORCE_SPRINT);

	@Switch(
			title = SettingKeys.IGNORE_HUNGER,
			description = SettingKeys.IGNORE_HUNGER + SettingKeys.DESCRIPTION,
			subcategory = SettingKeys.SECTION_FEATURES)
	public boolean ignoreHunger = SprintValues.ONECONFIG_DEFAULTS.get(Toggle.IGNORE_HUNGER);

	@Switch(
			title = SettingKeys.KEEP_ON_COLLISION,
			description = SettingKeys.KEEP_ON_COLLISION + SettingKeys.DESCRIPTION,
			subcategory = SettingKeys.SECTION_FEATURES)
	public boolean keepOnCollision = SprintValues.ONECONFIG_DEFAULTS.get(Toggle.KEEP_ON_COLLISION);

	@Switch(
			title = SettingKeys.SPRINT_IN_PLACE,
			description = SettingKeys.SPRINT_IN_PLACE + SettingKeys.DESCRIPTION,
			subcategory = SettingKeys.SECTION_FEATURES)
	public boolean sprintInPlace = SprintValues.ONECONFIG_DEFAULTS.get(Toggle.SPRINT_IN_PLACE);

	@Switch(
			title = SettingKeys.OMNIDIRECTIONAL,
			description = SettingKeys.OMNIDIRECTIONAL + SettingKeys.DESCRIPTION,
			subcategory = SettingKeys.SECTION_FEATURES)
	public boolean omnidirectional = SprintValues.ONECONFIG_DEFAULTS.get(Toggle.OMNIDIRECTIONAL);

	@Switch(
			title = SettingKeys.SPRINT_WHILE_SNEAKING,
			description = SettingKeys.SPRINT_WHILE_SNEAKING + SettingKeys.DESCRIPTION,
			subcategory = SettingKeys.SECTION_FEATURES)
	public boolean sprintWhileSneaking = SprintValues.ONECONFIG_DEFAULTS.get(Toggle.SPRINT_WHILE_SNEAKING);

	@Switch(
			title = SettingKeys.SPRINT_SPEED,
			description = SettingKeys.SPRINT_SPEED + SettingKeys.DESCRIPTION,
			subcategory = SettingKeys.SECTION_FEATURES)
	public boolean customSprintSpeed = SprintValues.ONECONFIG_DEFAULTS.get(Toggle.SPRINT_SPEED);

	/**
	 * The sprint speed in percent, as a number box without a slider: the box next to a OneConfig slider limits typed
	 * values to the slider's range (verified with 1.11.2), while the speed may lie outside it. {@link SprintSpeed} rounds
	 * what it reads.
	 */
	@Number(
			title = SettingKeys.SPRINT_SPEED_VALUE,
			description = SettingKeys.SPRINT_SPEED_VALUE + SettingKeys.DESCRIPTION,
			subcategory = SettingKeys.SECTION_SPRINT_SPEED,
			unit = SettingKeys.SPRINT_SPEED_UNIT,
			min = -SprintSpeed.LIMIT,
			max = SprintSpeed.LIMIT)
	public float sprintSpeed = (float) SprintValues.ONECONFIG_DEFAULTS.sprintSpeed().percent();

	public SprintOneConfig() {
		super(OneConfigBridge.CONFIG_FILE_NAME, ICON_PATH, SprintClient.MOD_ID, Category.UTILITY);
	}

	@Override
	public boolean get(final Toggle toggle) {
		return switch (toggle) {
			case ENABLED -> this.enabled;
			case FORCE_SPRINT -> this.forceSprint;
			case IGNORE_HUNGER -> this.ignoreHunger;
			case KEEP_ON_COLLISION -> this.keepOnCollision;
			case SPRINT_IN_PLACE -> this.sprintInPlace;
			case OMNIDIRECTIONAL -> this.omnidirectional;
			case SPRINT_WHILE_SNEAKING -> this.sprintWhileSneaking;
			case SPRINT_SPEED -> this.customSprintSpeed;
		};
	}

	/**
	 * Writes through the property, never the field: OneConfig's card and menus only follow the property, so a changed
	 * field would leave the card showing the old state. The property does not write OneConfig's file until OneConfig
	 * next saves for another reason, so save right away, as every setter of the mod's own configuration does.
	 */
	@Override
	public void set(final Toggle toggle, final boolean value) {
		this.getTree().getProp(OneConfigBridge.property(toggle)).setAs(value);
		this.save();
	}

	@Override
	public SprintSpeed sprintSpeed() {
		return new SprintSpeed(this.sprintSpeed);
	}

	/** Writes through the property and saves, like {@link #set(Toggle, boolean)}. */
	@Override
	public void setSprintSpeed(final SprintSpeed sprintSpeed) {
		this.getTree().getProp(OneConfigBridge.SPRINT_SPEED_PROPERTY).setAs((float) sprintSpeed.percent());
		this.save();
	}

	/** OneConfig has no scene rules; its profiles take their place. */
	@Override
	public @Nullable SceneRules sceneRules() {
		return SprintValues.ONECONFIG_DEFAULTS.sceneRules();
	}
}
