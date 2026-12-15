package com.urntt.sprint.config;

/**
 * Translation keys of the settings, shared by the configuration screen, the key bindings, and the OneConfig
 * integration. They are compile-time constants so that OneConfig's option annotations can use them.
 */
public final class SettingKeys {
	private static final String PREFIX = "options.sprint.";
	private static final String FEATURE = PREFIX + "feature.";

	public static final String TITLE = PREFIX + "title";
	public static final String MODE = PREFIX + "mode";
	public static final String ONECONFIG_MISSING = PREFIX + "mode.oneconfig.missing";
	public static final String OPEN_ONECONFIG = PREFIX + "open_oneconfig";

	public static final String SECTION_CURRENT = PREFIX + "section.current";
	public static final String SECTION_FEATURES = PREFIX + "section.features";
	public static final String SECTION_SPRINT_SPEED = PREFIX + "section.sprint_speed";
	public static final String SECTION_DEFAULTS = PREFIX + "section.defaults";
	public static final String SECTION_RESET = PREFIX + "section.reset";
	public static final String SECTION_MULTIPLAYER = PREFIX + "section.multiplayer";

	public static final String ENABLED = PREFIX + "enabled";
	public static final String FORCE_SPRINT = FEATURE + "force_sprint";
	public static final String IGNORE_HUNGER = FEATURE + "ignore_hunger";
	public static final String KEEP_ON_COLLISION = FEATURE + "keep_on_collision";
	public static final String SPRINT_IN_PLACE = FEATURE + "sprint_in_place";
	public static final String OMNIDIRECTIONAL = FEATURE + "omnidirectional";
	public static final String SPRINT_WHILE_SNEAKING = FEATURE + "sprint_while_sneaking";
	public static final String SPRINT_SPEED = FEATURE + "sprint_speed";

	/** The sprint speed slider, whose caption is followed by the value. */
	public static final String SPRINT_SPEED_VALUE = PREFIX + "sprint_speed";
	/** How to use the sprint speed slider, with its range and step as arguments. */
	public static final String SPRINT_SPEED_SLIDER = PREFIX + "sprint_speed.slider";
	/** The box for typing the sprint speed. */
	public static final String SPRINT_SPEED_INPUT = PREFIX + "sprint_speed.input";
	/** The sprint speed with its unit, for example "150%". */
	public static final String SPRINT_SPEED_PERCENT = PREFIX + "sprint_speed.percent";
	/** The unit of the sprint speed on OneConfig's page. */
	public static final String SPRINT_SPEED_UNIT = PREFIX + "sprint_speed.unit";

	public static final String SINGLEPLAYER_DEFAULT = PREFIX + "singleplayer_default";
	public static final String MULTIPLAYER_DEFAULT = PREFIX + "multiplayer_default";
	public static final String RESET_ON_WORLD_EXIT = PREFIX + "reset_on_world_exit";
	public static final String RESET_ON_GAME_EXIT = PREFIX + "reset_on_game_exit";

	public static final String MULTIPLAYER_MODE = PREFIX + "multiplayer_mode";
	public static final String MULTIPLAYER_WARNING = MULTIPLAYER_MODE + ".warning";
	public static final String EDIT_SERVERS = PREFIX + "edit_servers";

	/** Suffix of the key that describes a setting, shown as its tooltip. */
	public static final String DESCRIPTION = ".description";

	private SettingKeys() {
	}
}
