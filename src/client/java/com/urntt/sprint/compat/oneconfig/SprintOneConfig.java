package com.urntt.sprint.compat.oneconfig;

import com.urntt.sprint.SprintClient;
import com.urntt.sprint.config.EditableSettings;
import com.urntt.sprint.config.SceneRules;
import com.urntt.sprint.config.SettingKeys;
import com.urntt.sprint.config.SprintValues;
import com.urntt.sprint.config.Toggle;
import org.jspecify.annotations.Nullable;
import org.polyfrost.oneconfig.api.config.v1.Config;
import org.polyfrost.oneconfig.api.config.v1.annotations.MasterToggle;
import org.polyfrost.oneconfig.api.config.v1.annotations.Switch;

/**
 * The settings OneConfig manages in OneConfig mode: the main toggle on the mod's card, off by default, and the
 * features, with the same defaults as the mod's own. There are no defaults, reset rules, or multiplayer rules;
 * OneConfig's profiles take their place, so once the toggle is on, the mod applies in singleplayer and on every
 * server. Titles, descriptions, and subcategories are the mod's translation keys, which OneConfig translates.
 */
public final class SprintOneConfig extends Config implements EditableSettings {
	/**
	 * OneConfig keeps its files in the same config directory as the mod's own {@code sprint.json} and watches them
	 * for changes, so its file needs a name of its own.
	 */
	private static final String FILE_NAME = SprintClient.MOD_ID + "-oneconfig.json";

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

	public SprintOneConfig() {
		super(FILE_NAME, ICON_PATH, SprintClient.MOD_ID, Category.UTILITY);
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
		};
	}

	@Override
	public void set(final Toggle toggle, final boolean value) {
		switch (toggle) {
			case ENABLED -> this.enabled = value;
			case FORCE_SPRINT -> this.forceSprint = value;
			case IGNORE_HUNGER -> this.ignoreHunger = value;
			case KEEP_ON_COLLISION -> this.keepOnCollision = value;
			case SPRINT_IN_PLACE -> this.sprintInPlace = value;
			case OMNIDIRECTIONAL -> this.omnidirectional = value;
			case SPRINT_WHILE_SNEAKING -> this.sprintWhileSneaking = value;
		}
		this.save();
	}

	/** OneConfig has no scene rules; its profiles take their place. */
	@Override
	public @Nullable SceneRules sceneRules() {
		return SprintValues.ONECONFIG_DEFAULTS.sceneRules();
	}
}
