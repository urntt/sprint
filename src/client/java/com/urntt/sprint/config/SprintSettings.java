package com.urntt.sprint.config;

import org.jspecify.annotations.Nullable;

/**
 * The values the mod reads. Implemented by the mod's own configuration, by the OneConfig integration, and by the
 * constant {@link SprintValues} sets.
 */
public interface SprintSettings {
	/** The current value of a toggleable behavior setting, including the main toggle. */
	boolean get(Toggle toggle);

	/** The sprint speed that applies while {@link Toggle#SPRINT_SPEED} is active. */
	SprintSpeed sprintSpeed();

	/**
	 * Where the mod may be active and what a reset restores, or {@code null} if it may be active everywhere and nothing
	 * is reset: OneConfig has no such rules, because its profiles take their place.
	 */
	@Nullable SceneRules sceneRules();
}
