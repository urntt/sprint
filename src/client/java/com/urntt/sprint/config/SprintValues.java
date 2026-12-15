package com.urntt.sprint.config;

import java.util.EnumSet;
import java.util.Set;
import org.jspecify.annotations.Nullable;

/**
 * An immutable set of settings.
 *
 * @param enabled     the toggles that are on
 * @param sprintSpeed the sprint speed that applies while {@link Toggle#SPRINT_SPEED} is active
 * @param sceneRules  where the mod may be active and what a reset restores, or {@code null} for everywhere and nothing
 */
public record SprintValues(Set<Toggle> enabled, SprintSpeed sprintSpeed, @Nullable SceneRules sceneRules)
		implements SprintSettings {
	/** The toggles that are on by default: only force sprint. The main toggle is off. */
	private static final Set<Toggle> DEFAULT_TOGGLES = EnumSet.of(Toggle.FORCE_SPRINT);

	/**
	 * The defaults of the mod's own settings: the mod is off, sprinting keeps vanilla's speed, and every server is
	 * ruled out.
	 */
	public static final SprintValues DEFAULTS = new SprintValues(DEFAULT_TOGGLES, SprintSpeed.DEFAULT,
			SceneRules.DEFAULTS);

	/**
	 * The defaults of the OneConfig settings: the mod is off until the player turns it on with the toggle on the mod's
	 * OneConfig card, and then applies in singleplayer and on every server.
	 */
	public static final SprintValues ONECONFIG_DEFAULTS = new SprintValues(DEFAULT_TOGGLES, SprintSpeed.DEFAULT, null);

	/** Applied in disabled mode: the mod is off, and nothing would turn it on. */
	public static final SprintValues DISABLED = new SprintValues(EnumSet.noneOf(Toggle.class), SprintSpeed.DEFAULT,
			SceneRules.DEFAULTS);

	public SprintValues {
		enabled = Set.copyOf(enabled);
	}

	@Override
	public boolean get(final Toggle toggle) {
		return this.enabled.contains(toggle);
	}

	/** Copies the current values of {@code settings}. */
	public static SprintValues copyOf(final SprintSettings settings) {
		Set<Toggle> enabled = EnumSet.noneOf(Toggle.class);
		for (Toggle toggle : Toggle.values()) {
			if (settings.get(toggle)) {
				enabled.add(toggle);
			}
		}
		return new SprintValues(enabled, settings.sprintSpeed(), settings.sceneRules());
	}
}
