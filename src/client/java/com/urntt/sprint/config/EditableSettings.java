package com.urntt.sprint.config;

/**
 * Settings that the toggle key bindings and the reset rules can change: the mod's own settings and the ones
 * registered with OneConfig.
 */
public interface EditableSettings extends SprintSettings {
	/** Changes and saves a toggleable behavior setting, including the main toggle. */
	void set(Toggle toggle, boolean value);

	/** Changes and saves the sprint speed. */
	void setSprintSpeed(SprintSpeed sprintSpeed);
}
