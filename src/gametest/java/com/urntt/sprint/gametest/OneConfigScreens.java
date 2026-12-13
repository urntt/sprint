package com.urntt.sprint.gametest;

import org.polyfrost.oneconfig.api.ui.v1.OneConfigUI;

/**
 * Opens OneConfig's screens for the client game tests. It references OneConfig classes, so call it only while
 * {@link com.urntt.sprint.compat.OneConfigBridge#isAvailable()} reports OneConfig installed.
 */
final class OneConfigScreens {
	private OneConfigScreens() {
	}

	/** Opens OneConfig's mod list, which shows the mod's card. Call it on the client thread. */
	static void openModList() {
		OneConfigUI.open();
	}
}
