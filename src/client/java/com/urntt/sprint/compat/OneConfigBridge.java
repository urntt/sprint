package com.urntt.sprint.compat;

import com.urntt.sprint.SprintClient;
import com.urntt.sprint.config.EditableSettings;
import com.urntt.sprint.config.Toggle;
import java.util.Optional;
import java.util.function.Supplier;
import org.jspecify.annotations.Nullable;

/**
 * Connects the mod to its optional OneConfig integration without referencing OneConfig classes. The integration in
 * {@code compat.oneconfig} registers itself here when OneConfig calls its entrypoint, so while OneConfig is not
 * installed nothing is registered and OneConfig mode is unavailable.
 */
public final class OneConfigBridge {
	/** OneConfig's mod id. */
	public static final String MOD_ID = "oneconfig";

	/**
	 * Name of the file OneConfig keeps this mod's settings in. OneConfig keeps its files in the same config directory
	 * as the mod's own {@code sprint.json} and watches them for changes, so its file needs a name of its own.
	 */
	public static final String CONFIG_FILE_NAME = SprintClient.MOD_ID + "-oneconfig.json";

	/*
	 * Ids of the settings' properties in OneConfig's config tree, also their keys in OneConfig's file. OneConfig names a
	 * property after its field, so these match the names of the fields in the OneConfig integration.
	 */

	/** The main toggle, shown as the name bar of the mod's card in OneConfig's mod list. */
	public static final String ENABLED_PROPERTY = "enabled";
	public static final String FORCE_SPRINT_PROPERTY = "forceSprint";
	public static final String IGNORE_HUNGER_PROPERTY = "ignoreHunger";
	public static final String KEEP_ON_COLLISION_PROPERTY = "keepOnCollision";
	public static final String SPRINT_IN_PLACE_PROPERTY = "sprintInPlace";
	public static final String OMNIDIRECTIONAL_PROPERTY = "omnidirectional";
	public static final String SPRINT_WHILE_SNEAKING_PROPERTY = "sprintWhileSneaking";
	public static final String CUSTOM_SPRINT_SPEED_PROPERTY = "customSprintSpeed";
	/** The sprint speed in percent, a float. */
	public static final String SPRINT_SPEED_PROPERTY = "sprintSpeed";

	private static @Nullable Supplier<EditableSettings> settings;
	private static @Nullable Runnable openOneConfig;

	private OneConfigBridge() {
	}

	/**
	 * Called by the OneConfig integration once its settings are registered with OneConfig.
	 *
	 * @param settings the settings OneConfig holds
	 * @param openOneConfig opens OneConfig's screen on this mod's page
	 */
	public static void register(final Supplier<EditableSettings> settings, final Runnable openOneConfig) {
		OneConfigBridge.settings = settings;
		OneConfigBridge.openOneConfig = openOneConfig;
	}

	/** The id of the property that holds {@code toggle} in OneConfig's config tree and file. */
	public static String property(final Toggle toggle) {
		return switch (toggle) {
			case ENABLED -> ENABLED_PROPERTY;
			case FORCE_SPRINT -> FORCE_SPRINT_PROPERTY;
			case IGNORE_HUNGER -> IGNORE_HUNGER_PROPERTY;
			case KEEP_ON_COLLISION -> KEEP_ON_COLLISION_PROPERTY;
			case SPRINT_IN_PLACE -> SPRINT_IN_PLACE_PROPERTY;
			case OMNIDIRECTIONAL -> OMNIDIRECTIONAL_PROPERTY;
			case SPRINT_WHILE_SNEAKING -> SPRINT_WHILE_SNEAKING_PROPERTY;
			case SPRINT_SPEED -> CUSTOM_SPRINT_SPEED_PROPERTY;
		};
	}

	/** Whether OneConfig is installed and holds this mod's settings. */
	public static boolean isAvailable() {
		return settings != null;
	}

	/** The settings OneConfig holds, if it is available. */
	public static Optional<EditableSettings> settings() {
		return settings != null ? Optional.of(settings.get()) : Optional.empty();
	}

	/** Opens OneConfig's screen on this mod's page, if OneConfig is available. */
	public static void openOneConfig() {
		if (openOneConfig != null) {
			openOneConfig.run();
		}
	}
}
