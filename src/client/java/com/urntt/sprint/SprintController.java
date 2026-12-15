package com.urntt.sprint;

import com.urntt.sprint.config.EditableSettings;
import com.urntt.sprint.config.SceneRules;
import com.urntt.sprint.config.SprintSettings;
import com.urntt.sprint.config.Toggle;
import java.util.List;
import java.util.Optional;
import java.util.function.Supplier;
import org.jspecify.annotations.Nullable;

/**
 * Decides which features are active right now, from the settings of the configuration mode and the current
 * {@link Scene}. It is the only place that combines the main toggle, the feature toggles, and the scene rules
 * (defaults, reset rules, and multiplayer rules). Settings without scene rules, which OneConfig's are, allow every
 * scene and reset nothing.
 */
public final class SprintController {
	/** Outcome of {@link #toggle(Toggle)}. */
	public enum ToggleResult {
		/** The setting is now on. */
		ON,
		/** The setting is now off. */
		OFF,
		/** The current server is not allowed, so the main toggle was left unchanged. */
		BLOCKED,
		/** Disabled mode is selected, so nothing was changed. */
		UNAVAILABLE
	}

	/** The sprint speed factor of vanilla sprinting. */
	public static final double VANILLA_SPEED_FACTOR = 1.0;

	private final Supplier<SprintSettings> settings;
	private final Supplier<Optional<EditableSettings>> editable;
	private Scene scene = Scene.NONE;
	private boolean allowedWorldJoinedSinceStart = false;

	/**
	 * @param settings the settings that apply right now
	 * @param editable the settings the toggle keys and the reset rules change right now, or none if nothing may
	 *                 change them
	 */
	public SprintController(final Supplier<SprintSettings> settings, final Supplier<Optional<EditableSettings>> editable) {
		this.settings = settings;
		this.editable = editable;
	}

	public Scene scene() {
		return this.scene;
	}

	/**
	 * Called when the player joins a world. On an allowed scene, restores the scene's default state of the main toggle
	 * if a reset rule applies: always with "reset on world exit", and for the first allowed world since the game
	 * started with "reset on game exit". Applying the reset on join instead of on exit lets it pick the next scene's
	 * default and also works after a crash. Disabled mode and settings without scene rules change nothing.
	 */
	public void onJoin(final Scene scene) {
		this.scene = scene;
		if (!this.isAllowed()) {
			return;
		}

		boolean firstWorld = !this.allowedWorldJoinedSinceStart;
		this.allowedWorldJoinedSinceStart = true;
		this.editable.get().ifPresent(settings -> {
			SceneRules rules = settings.sceneRules();
			if (rules != null && (rules.resetOnWorldExit() || (rules.resetOnGameExit() && firstWorld))) {
				settings.set(Toggle.ENABLED, scene instanceof Scene.Singleplayer
						? rules.singleplayerDefault()
						: rules.multiplayerDefault());
			}
		});
	}

	public void onDisconnect() {
		this.scene = Scene.NONE;
	}

	/**
	 * Returns whether {@code feature} should change the local player's sprinting now: the main toggle and the feature
	 * are on, and the current scene is allowed.
	 */
	public boolean isActive(final Toggle feature) {
		SprintSettings settings = this.settings.get();
		return settings.get(Toggle.ENABLED) && settings.get(feature) && this.isAllowed(settings);
	}

	/**
	 * Returns the factor that the local player's sprinting movement is multiplied by: the sprint speed while
	 * {@link Toggle#SPRINT_SPEED} is {@linkplain #isActive(Toggle) active}, and 1, vanilla's speed, otherwise.
	 */
	public double sprintSpeedFactor() {
		return this.isActive(Toggle.SPRINT_SPEED) ? this.settings.get().sprintSpeed().factor() : VANILLA_SPEED_FACTOR;
	}

	/**
	 * Returns whether the multiplayer rules allow the mod in the current scene.
	 */
	public boolean isAllowed() {
		return this.isAllowed(this.settings.get());
	}

	private boolean isAllowed(final SprintSettings settings) {
		SceneRules rules = settings.sceneRules();
		return switch (this.scene) {
			case Scene.None none -> false;
			case Scene.Singleplayer singleplayer -> true;
			case Scene.Multiplayer multiplayer -> rules == null || switch (rules.multiplayerMode()) {
				case DISABLED -> false;
				case WHITELIST -> isListed(rules.servers(), multiplayer.address());
				case BLACKLIST -> !isListed(rules.servers(), multiplayer.address());
			};
		};
	}

	/**
	 * Flips and saves {@code toggle} in the settings of the configuration mode. Disabled mode changes nothing, and
	 * the main toggle stays unchanged on a server the multiplayer rules rule out.
	 */
	public ToggleResult toggle(final Toggle toggle) {
		Optional<EditableSettings> editable = this.editable.get();
		if (editable.isEmpty()) {
			return ToggleResult.UNAVAILABLE;
		}
		if (toggle == Toggle.ENABLED && this.scene instanceof Scene.Multiplayer && !this.isAllowed()) {
			return ToggleResult.BLOCKED;
		}
		EditableSettings settings = editable.get();
		boolean value = !settings.get(toggle);
		settings.set(toggle, value);
		return value ? ToggleResult.ON : ToggleResult.OFF;
	}

	private static boolean isListed(final List<String> servers, final @Nullable String address) {
		return address != null && servers.stream().anyMatch(entry -> ServerAddresses.matches(entry, address));
	}
}
