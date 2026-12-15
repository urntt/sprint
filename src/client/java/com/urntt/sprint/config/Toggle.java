package com.urntt.sprint.config;

import java.util.List;
import net.minecraft.network.chat.Component;

/**
 * Every boolean behavior setting that has its own toggle key binding: the main toggle and the sprint features. This
 * is the single source for the settings' ids, key binding names, captions, and descriptions;
 * {@link SprintSettings#get(Toggle)} and {@link EditableSettings#set(Toggle, boolean)} read and write them.
 */
public enum Toggle {
	/** The main toggle. A feature is only active while it is on. */
	ENABLED(SettingKeys.ENABLED),
	/** Sprint whenever vanilla would let the player sprint, as if the sprint key were always held. */
	FORCE_SPRINT(SettingKeys.FORCE_SPRINT),
	/** Sprint with 6 or fewer food points (3 or fewer hunger shanks), which vanilla forbids. */
	IGNORE_HUNGER(SettingKeys.IGNORE_HUNGER),
	/** Keep sprinting when running into a wall instead of stopping. */
	KEEP_ON_COLLISION(SettingKeys.KEEP_ON_COLLISION),
	/** Keep sprinting, and allow starting to sprint, while not moving. */
	SPRINT_IN_PLACE(SettingKeys.SPRINT_IN_PLACE),
	/** Sprint in every direction, not only forward. */
	OMNIDIRECTIONAL(SettingKeys.OMNIDIRECTIONAL),
	/** Allow starting to sprint while sneaking. */
	SPRINT_WHILE_SNEAKING(SettingKeys.SPRINT_WHILE_SNEAKING),
	/** Sprint at the speed set by {@link SprintSettings#sprintSpeed()} instead of vanilla's. */
	SPRINT_SPEED(SettingKeys.SPRINT_SPEED);

	/** The sprint features: every toggle except the main toggle. */
	public static final List<Toggle> FEATURES = List.of(FORCE_SPRINT, IGNORE_HUNGER, KEEP_ON_COLLISION,
			SPRINT_IN_PLACE, OMNIDIRECTIONAL, SPRINT_WHILE_SNEAKING, SPRINT_SPEED);

	private final String captionKey;

	Toggle(final String captionKey) {
		this.captionKey = captionKey;
	}

	/**
	 * The last part of the caption key, for example {@code force_sprint}. It names a feature in the configuration file
	 * and the toggle key binding, so it must not change.
	 */
	public String id() {
		return this.captionKey.substring(this.captionKey.lastIndexOf('.') + 1);
	}

	/** Translation key of the setting's caption, used on the configuration screen, the action bar, and OneConfig. */
	public String captionKey() {
		return this.captionKey;
	}

	public Component caption() {
		return Component.translatable(this.captionKey);
	}

	public Component description() {
		return Component.translatable(this.captionKey + SettingKeys.DESCRIPTION);
	}

	/** Translation key and registered name of the setting's toggle key binding. */
	public String keyMappingName() {
		return "key.sprint.toggle." + this.id();
	}
}
