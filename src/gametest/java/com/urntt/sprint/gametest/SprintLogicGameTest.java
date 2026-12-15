package com.urntt.sprint.gametest;

import static com.urntt.sprint.gametest.GameTestSupport.check;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.urntt.sprint.Scene;
import com.urntt.sprint.ServerAddresses;
import com.urntt.sprint.SprintController;
import com.urntt.sprint.compat.OneConfigBridge;
import com.urntt.sprint.config.ConfigMode;
import com.urntt.sprint.config.EditableSettings;
import com.urntt.sprint.config.MultiplayerMode;
import com.urntt.sprint.config.SceneRules;
import com.urntt.sprint.config.SprintConfig;
import com.urntt.sprint.config.SprintSpeed;
import com.urntt.sprint.config.SprintValues;
import com.urntt.sprint.config.Toggle;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.math.BigDecimal;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.EnumSet;
import java.util.List;
import java.util.Optional;
import java.util.Set;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import org.jspecify.annotations.Nullable;

/**
 * Checks the address matching, the configuration defaults, modes and upgrades, and the controller's rules without a
 * world. Each check uses its own configuration file, so the game's configuration is left alone. Restarting the game
 * is not possible in a game test, so this is also where "reset on game exit" is covered.
 */
@SuppressWarnings("UnstableApiUsage")
public final class SprintLogicGameTest implements FabricClientGameTest {
	private static final Scene SERVER_A = Scene.multiplayer("a.example.com");
	private static final Scene SERVER_B = Scene.multiplayer("b.example.com:25570");
	private static final Scene UNKNOWN_SERVER = Scene.multiplayer(null);

	@Override
	public void runTest(final ClientGameTestContext context) {
		Path directory = createTempDirectory();
		checkAddressMatching();
		checkSprintSpeedRules();
		checkDefaults(directory);
		checkTogglesPersist(directory);
		checkSprintSpeedPersists(directory);
		checkUpgradeFrom100(directory);
		checkMainToggle(directory);
		checkSprintSpeedFactor(directory);
		checkMultiplayerRules(directory);
		checkModes(directory);
		checkWithoutSceneRules();
		checkResetRules(directory);
		GameTestSupport.LOGGER.info("Logic checks passed");
	}

	private static void checkAddressMatching() {
		checkMatch("mc.example.com", "mc.example.com", true);
		checkMatch("MC.Example.com", "mc.example.COM:25565", true);
		checkMatch("mc.example.com", "mc.example.com:25566", true);
		checkMatch("mc.example.com:25565", "mc.example.com", true);
		checkMatch("mc.example.com:25566", "mc.example.com", false);
		checkMatch("mc.example.com", "play.example.com", false);
		checkMatch("  mc.example.com  ", "mc.example.com", true);
		checkMatch("192.168.1.5", "192.168.1.5:51234", true);
		checkMatch("[::1]:25565", "[::1]", true);
		checkMatch("::1", "[::1]:25570", true);
		checkMatch("bücher.example", "xn--bcher-kva.example", true);
		checkMatch("localhost", "localhost:41234", true);

		for (String valid : List.of("mc.example.com:25566", "localhost", "192.168.1.5", "[::1]:25565", "bücher.example")) {
			check(ServerAddresses.isValid(valid), "'" + valid + "' should be valid");
		}
		for (String invalid : List.of("", "   ", "mc.example.com:abc", "mc.example.com:99999", "[::1", "mc example.com",
				"not a host:port:x")) {
			check(!ServerAddresses.isValid(invalid), "'" + invalid + "' should be invalid");
		}
	}

	/**
	 * Checks the rules of the sprint speed: rounding, the values it accepts, how typed values are parsed and shown,
	 * and how the slider maps and steps through them, also from values outside its range.
	 */
	private static void checkSprintSpeedRules() {
		checkPercent(new SprintSpeed(12.345), 12.35, "a value should be rounded to two decimal places");
		checkPercent(new SprintSpeed(-0.004), 0.0, "a value that rounds to zero should be zero");
		checkPercent(new SprintSpeed(Float.MAX_VALUE), Float.MAX_VALUE, "the largest float should be allowed");
		checkPercent(new SprintSpeed(-Float.MAX_VALUE), -Float.MAX_VALUE, "the most negative float should be allowed");
		for (double invalid : List.of(Double.NaN, Double.POSITIVE_INFINITY, Double.NEGATIVE_INFINITY, 1.0E39, -1.0E39)) {
			checkPercent(new SprintSpeed(invalid), SprintSpeed.DEFAULT_PERCENT, invalid + " should fall back to the default");
		}
		check(new SprintSpeed(250).factor() == 2.5, "250% should be a factor of 2.5");

		checkFormat(100, "100");
		checkFormat(12.5, "12.5");
		checkFormat(-20, "-20");
		checkFormat(0, "0");
		checkFormat(-0.0, "0");
		checkFormat(1.0E30, "1000000000000000000000000000000");

		checkParse("150", 150);
		checkParse(" -50 ", -50);
		checkParse("0", 0);
		checkParse("-0", 0);
		checkParse("12.345", 12.35);
		checkParse(".5", 0.5);
		checkParse("1.", 1);
		checkParse("2500", 2500);
		checkParse(new BigDecimal(Float.MAX_VALUE).toPlainString(), Float.MAX_VALUE);
		for (String invalid : List.of("", " ", "-", ".", "abc", "1e5", "+5", "1,5", "1.2.3", "--1", "NaN", "Infinity",
				"1" + "0".repeat(39))) {
			check(SprintSpeed.parse(invalid).isEmpty(), "'" + invalid + "' should not parse as a sprint speed");
		}

		check(new SprintSpeed(SprintSpeed.SLIDER_MIN).toSlider() == 0.0, "the slider's lowest value should sit at 0");
		check(new SprintSpeed(SprintSpeed.SLIDER_MAX).toSlider() == 1.0, "the slider's highest value should sit at 1");
		check(new SprintSpeed(2500).toSlider() == 1.0, "a value above the slider's range should sit at its end");
		check(new SprintSpeed(-50).toSlider() == 0.0, "a value below the slider's range should sit at its start");
		checkPercent(SprintSpeed.fromSlider(0.0), SprintSpeed.SLIDER_MIN, "the slider's start should be its lowest value");
		checkPercent(SprintSpeed.fromSlider(1.0), SprintSpeed.SLIDER_MAX, "the slider's end should be its highest value");
		checkPercent(SprintSpeed.fromSlider(new SprintSpeed(150).toSlider()), 150, "a slider position should map back");

		checkSteps(150, Optional.of(151.0), Optional.of(149.0));
		checkSteps(150.5, Optional.of(151.0), Optional.of(150.0));
		checkSteps(SprintSpeed.SLIDER_MIN, Optional.of(2.0), Optional.empty());
		checkSteps(SprintSpeed.SLIDER_MAX, Optional.empty(), Optional.of(999.0));
		checkSteps(2500, Optional.empty(), Optional.of((double) SprintSpeed.SLIDER_MAX));
		checkSteps(-50, Optional.of((double) SprintSpeed.SLIDER_MIN), Optional.empty());
		checkSteps(0.5, Optional.of((double) SprintSpeed.SLIDER_MIN), Optional.empty());
	}

	private static void checkPercent(final SprintSpeed speed, final double expected, final String message) {
		check(speed.percent() == expected, message + ", expected " + expected + ", was " + speed.percent());
	}

	private static void checkFormat(final double percent, final String expected) {
		String formatted = new SprintSpeed(percent).format();
		check(formatted.equals(expected), percent + " should be shown as " + expected + ", was " + formatted);
	}

	private static void checkParse(final String text, final double expected) {
		Optional<SprintSpeed> parsed = SprintSpeed.parse(text);
		check(parsed.isPresent() && parsed.get().percent() == expected,
				"'" + text + "' should parse as " + expected + ", was " + parsed);
	}

	private static void checkSteps(final double percent, final Optional<Double> next, final Optional<Double> previous) {
		SprintSpeed speed = new SprintSpeed(percent);
		check(speed.next().map(SprintSpeed::percent).equals(next),
				"the step above " + percent + " should be " + next + ", was " + speed.next());
		check(speed.previous().map(SprintSpeed::percent).equals(previous),
				"the step below " + percent + " should be " + previous + ", was " + speed.previous());
	}

	private static void checkMatch(final String entry, final String address, final boolean expected) {
		check(ServerAddresses.matches(entry, address) == expected,
				"'" + entry + "' should " + (expected ? "" : "not ") + "match '" + address + "'");
	}

	private static void checkDefaults(final Path directory) {
		SprintConfig config = SprintConfig.load(directory.resolve("defaults.json"));
		check(!config.get(Toggle.ENABLED), "the mod should be off by default");
		check(config.get(Toggle.FORCE_SPRINT), "force sprint should be on by default");
		for (Toggle feature : Toggle.FEATURES) {
			if (feature != Toggle.FORCE_SPRINT) {
				check(!config.get(feature), feature + " should be off by default");
			}
		}
		SceneRules scene = config.sceneRules();
		check(!scene.singleplayerDefault(), "the singleplayer default should be off");
		check(!scene.multiplayerDefault(), "the server default should be off");
		check(!scene.resetOnWorldExit(), "reset on world exit should be off by default");
		check(!scene.resetOnGameExit(), "reset on game exit should be off by default");
		check(scene.multiplayerMode() == MultiplayerMode.DISABLED, "multiplayer should be disabled by default");
		check(scene.servers().isEmpty(), "the server list should be empty by default");
		check(SprintValues.copyOf(config).equals(SprintValues.DEFAULTS),
				"a new configuration should hold the defaults, was " + SprintValues.copyOf(config));
		check(config.sprintSpeed().equals(SprintSpeed.DEFAULT), "the sprint speed should be vanilla's by default");
		check(SprintSpeed.DEFAULT.percent() == 100, "the default sprint speed should be 100%");
		check(config.storedMode() == null, "no mode should be chosen by default");
		check(Files.exists(directory.resolve("defaults.json")), "a missing config file should be created");
	}

	/**
	 * Flips every toggle on its own and checks that exactly that setting changed and was saved.
	 */
	private static void checkTogglesPersist(final Path directory) {
		Path path = directory.resolve("toggles.json");
		SprintConfig config = SprintConfig.load(path);
		for (Toggle toggle : Toggle.values()) {
			boolean before = config.get(toggle);
			config.set(toggle, !before);
			SprintConfig reloaded = SprintConfig.load(path);
			for (Toggle other : Toggle.values()) {
				boolean expected = other == toggle ? !before : config.get(other);
				check(reloaded.get(other) == expected, "after flipping " + toggle + ", " + other + " should be saved as "
						+ expected);
			}
			check(config.get(toggle) == !before, toggle + " should be flipped");
			config.set(toggle, before);
		}
	}

	/**
	 * The sprint speed is saved as typed, also outside the slider's range, at zero, and below zero. A file without it,
	 * from before 1.2.0, gets the default, and so does a value outside the {@code float} range.
	 */
	private static void checkSprintSpeedPersists(final Path directory) {
		Path path = directory.resolve("speed.json");
		SprintConfig config = SprintConfig.load(path);
		for (double percent : List.of(2500.0, 0.0, -12.5, 37.25)) {
			config.setSprintSpeed(new SprintSpeed(percent));
			check(SprintConfig.load(path).sprintSpeed().percent() == percent, percent + "% should be saved");
			check(JsonParser.parseString(read(path)).getAsJsonObject().get("sprintSpeed").getAsDouble() == percent,
					"the file should hold the sprint speed " + percent);
		}

		write(path, "{\"enabled\": true, \"features\": {\"force_sprint\": {\"enabled\": true}}}");
		SprintConfig before = SprintConfig.load(path);
		check(before.sprintSpeed().equals(SprintSpeed.DEFAULT), "a file without a sprint speed should get the default");
		check(!before.get(Toggle.SPRINT_SPEED), "a file without the sprint speed feature should have it off");
		check(read(path).contains("\"sprintSpeed\": 100.0"), "the default sprint speed should be written to the file");

		write(path, "{\"sprintSpeed\": 1.0E39}");
		check(SprintConfig.load(path).sprintSpeed().equals(SprintSpeed.DEFAULT),
				"a sprint speed outside the float range should fall back to the default");
	}

	/**
	 * The sprint speed only changes sprinting while its feature is active: the feature and the main toggle are on and
	 * the scene is allowed. Otherwise the factor is vanilla's.
	 */
	private static void checkSprintSpeedFactor(final Path directory) {
		SprintConfig config = SprintConfig.load(directory.resolve("factor.json"));
		config.setSprintSpeed(new SprintSpeed(250));
		SprintController controller = new SprintController(config::effective, config::editable);
		config.setMode(ConfigMode.CUSTOM);
		check(controller.sprintSpeedFactor() == 1.0, "the factor should be vanilla's outside a world");
		controller.onJoin(Scene.SINGLEPLAYER);
		config.set(Toggle.SPRINT_SPEED, true);
		check(controller.sprintSpeedFactor() == 1.0, "the factor should be vanilla's while the main toggle is off");
		config.set(Toggle.ENABLED, true);
		check(controller.sprintSpeedFactor() == 2.5, "the factor should follow the sprint speed while active");
		config.set(Toggle.SPRINT_SPEED, false);
		check(controller.sprintSpeedFactor() == 1.0, "the factor should be vanilla's while the feature is off");
		config.set(Toggle.SPRINT_SPEED, true);
		config.setSprintSpeed(new SprintSpeed(-40));
		check(controller.sprintSpeedFactor() == -0.4, "a negative sprint speed should give a negative factor");

		controller.onJoin(SERVER_A);
		check(controller.sprintSpeedFactor() == 1.0, "the factor should be vanilla's on a ruled-out server");
		config.setMultiplayerMode(MultiplayerMode.BLACKLIST);
		check(controller.sprintSpeedFactor() == -0.4, "the factor should follow the sprint speed on an allowed server");
		config.setMode(ConfigMode.DISABLED);
		check(controller.sprintSpeedFactor() == 1.0, "the factor should be vanilla's in disabled mode");
		check(SprintValues.DISABLED.sprintSpeed().equals(SprintSpeed.DEFAULT), "disabled mode should apply vanilla's speed");
		controller.onDisconnect();
	}

	/**
	 * A file from 1.0.0 has no main toggle and per-feature defaults. The features keep their states, the per-feature
	 * defaults are dropped, and the main toggle starts on, because 1.0.0 had none and its features were active.
	 */
	private static void checkUpgradeFrom100(final Path directory) {
		Path path = directory.resolve("upgrade.json");
		write(path, """
				{
					"features": {
						"force_sprint": {"enabled": false, "singleplayerDefault": true, "multiplayerDefault": true},
						"omnidirectional": {"enabled": true, "singleplayerDefault": false, "multiplayerDefault": true},
						"removed_feature": {"enabled": true}
					},
					"resetOnWorldExit": true,
					"multiplayerMode": "bogus",
					"servers": [" a.example.com ", ""]
				}
				""");

		SprintConfig config = SprintConfig.load(path);
		check(config.storedMode() == null, "a file without a mode should count as no choice");
		check(config.get(Toggle.ENABLED), "a 1.0.0 file should keep its features active with the main toggle on");
		check(!config.get(Toggle.FORCE_SPRINT) && config.get(Toggle.OMNIDIRECTIONAL), "feature states should be kept");
		check(!config.get(Toggle.SPRINT_IN_PLACE), "a missing feature should get its default");
		check(config.sprintSpeed().equals(SprintSpeed.DEFAULT), "a 1.0.0 file should get the default sprint speed");
		SceneRules scene = config.sceneRules();
		check(scene.resetOnWorldExit(), "existing scene rules should be kept");
		check(!scene.singleplayerDefault() && !scene.multiplayerDefault(),
				"the main toggle's defaults should start from their own defaults");
		check(scene.multiplayerMode() == MultiplayerMode.DISABLED, "an unknown multiplayer mode should fall back to disabled");
		check(scene.servers().equals(List.of("a.example.com")), "entries should be trimmed and blanks dropped");

		JsonObject saved = JsonParser.parseString(read(path)).getAsJsonObject();
		JsonObject features = saved.getAsJsonObject("features");
		check(saved.get("enabled").getAsBoolean(), "the main toggle should be written to the file");
		check(features.keySet().equals(Set.of(Toggle.FEATURES.stream().map(Toggle::id).toArray(String[]::new))),
				"the file should list exactly the known features, was " + features.keySet());
		check(features.getAsJsonObject("force_sprint").keySet().equals(Set.of("enabled")),
				"the per-feature defaults of 1.0.0 should be dropped, was " + features.getAsJsonObject("force_sprint"));
		check(!saved.has("mode"), "a mode that was not chosen should be left out of the file");

		Path current = directory.resolve("current.json");
		write(current, "{\"enabled\": false, \"features\": {\"force_sprint\": {\"enabled\": true}}}");
		check(!SprintConfig.load(current).get(Toggle.ENABLED), "a file with a main toggle should keep it");

		write(path, "not json {");
		SprintConfig broken = SprintConfig.load(path);
		check(SprintValues.copyOf(broken).equals(SprintValues.DEFAULTS), "an unreadable file should fall back to the defaults");
		check(read(path).equals("not json {"), "an unreadable file should be left untouched");
	}

	/**
	 * A feature is only active while it and the main toggle are on.
	 */
	private static void checkMainToggle(final Path directory) {
		SprintConfig config = SprintConfig.load(directory.resolve("main.json"));
		SprintController controller = customController(config);
		controller.onJoin(Scene.SINGLEPLAYER);
		check(config.get(Toggle.FORCE_SPRINT) && !controller.isActive(Toggle.FORCE_SPRINT),
				"a feature should be inactive while the main toggle is off");
		check(controller.toggle(Toggle.ENABLED) == SprintController.ToggleResult.ON, "the main toggle should turn on");
		check(controller.isActive(Toggle.FORCE_SPRINT), "a feature should be active while the main toggle is on");
		check(!controller.isActive(Toggle.OMNIDIRECTIONAL), "a feature that is off should stay inactive");
		check(controller.toggle(Toggle.OMNIDIRECTIONAL) == SprintController.ToggleResult.ON, "a feature should turn on");
		check(controller.isActive(Toggle.OMNIDIRECTIONAL), "a feature that is on should be active");
		controller.onDisconnect();
	}

	private static void checkMultiplayerRules(final Path directory) {
		SprintConfig config = SprintConfig.load(directory.resolve("rules.json"));
		config.set(Toggle.ENABLED, true);
		SprintController controller = customController(config);

		check(!controller.isActive(Toggle.FORCE_SPRINT), "nothing should be active outside a world");
		controller.onJoin(Scene.SINGLEPLAYER);
		check(controller.isActive(Toggle.FORCE_SPRINT), "singleplayer should always be allowed");

		controller.onJoin(SERVER_A);
		check(!controller.isAllowed(), "the disabled mode should rule out every server");
		check(!controller.isActive(Toggle.FORCE_SPRINT), "no feature should be active on a ruled-out server");
		check(controller.toggle(Toggle.ENABLED) == SprintController.ToggleResult.BLOCKED,
				"the main toggle should be blocked on a ruled-out server");
		check(config.get(Toggle.ENABLED), "a blocked toggle should leave the state unchanged");
		check(controller.toggle(Toggle.OMNIDIRECTIONAL) == SprintController.ToggleResult.ON,
				"a feature toggle should still work on a ruled-out server");
		check(!controller.isActive(Toggle.OMNIDIRECTIONAL), "a feature should stay inactive on a ruled-out server");
		config.set(Toggle.OMNIDIRECTIONAL, false);

		config.setServers(List.of("a.example.com"));
		config.setMultiplayerMode(MultiplayerMode.WHITELIST);
		check(controller.isActive(Toggle.FORCE_SPRINT), "a whitelisted server should be allowed");
		check(controller.toggle(Toggle.ENABLED) == SprintController.ToggleResult.OFF, "toggling should work when allowed");
		check(controller.toggle(Toggle.ENABLED) == SprintController.ToggleResult.ON, "toggling should work when allowed");
		controller.onJoin(SERVER_B);
		check(!controller.isAllowed(), "a server missing from the whitelist should be ruled out");
		controller.onJoin(UNKNOWN_SERVER);
		check(!controller.isAllowed(), "an unknown address should not count as whitelisted");

		config.setMultiplayerMode(MultiplayerMode.BLACKLIST);
		check(controller.isAllowed(), "an unknown address should not count as blacklisted");
		controller.onJoin(SERVER_B);
		check(controller.isAllowed(), "a server missing from the blacklist should be allowed");
		controller.onJoin(SERVER_A);
		check(!controller.isAllowed(), "a blacklisted server should be ruled out");

		controller.onDisconnect();
		check(!controller.isActive(Toggle.FORCE_SPRINT), "nothing should be active after disconnecting");
	}

	/**
	 * Checks the configuration modes: until the player chooses one, OneConfig mode while OneConfig is installed and
	 * custom mode otherwise; OneConfig mode only while OneConfig is installed; and disabled mode turning every feature
	 * off and ignoring the toggle keys and reset rules.
	 */
	private static void checkModes(final Path directory) {
		ConfigMode unchosen = OneConfigBridge.isAvailable() ? ConfigMode.ONECONFIG : ConfigMode.CUSTOM;
		Path path = directory.resolve("modes.json");
		SprintConfig config = SprintConfig.load(path);
		check(config.storedMode() == null, "no mode should be chosen by default");
		check(!read(path).contains("\"mode\""), "a mode that was not chosen should be left out of the file");
		check(config.effectiveMode() == unchosen, "without a choice, the mode should be " + unchosen + ", was "
				+ config.effectiveMode());

		config.setMode(ConfigMode.CUSTOM);
		check(read(path).contains("\"mode\": \"custom\""), "a chosen mode should be saved");
		check(config.effectiveMode() == ConfigMode.CUSTOM, "a chosen custom mode should apply");

		config.setMode(ConfigMode.ONECONFIG);
		SprintConfig reloaded = SprintConfig.load(path);
		check(reloaded.storedMode() == ConfigMode.ONECONFIG, "OneConfig mode should be saved");
		check(reloaded.effectiveMode() == unchosen, "OneConfig mode should apply only while OneConfig is installed, "
				+ "expected " + unchosen + ", was " + reloaded.effectiveMode());

		config.set(Toggle.ENABLED, true);
		config.setResetOnWorldExit(true);
		config.setMode(ConfigMode.DISABLED);
		SprintController controller = new SprintController(config::effective, config::editable);
		controller.onJoin(Scene.SINGLEPLAYER);
		check(config.get(Toggle.ENABLED), "disabled mode should not apply the reset rules");
		check(!controller.isActive(Toggle.FORCE_SPRINT), "disabled mode should keep every feature off");
		check(SprintValues.copyOf(config.effective()).equals(SprintValues.DISABLED),
				"disabled mode should apply the disabled values");
		check(config.editable().isEmpty(), "disabled mode should offer nothing to edit");
		for (Toggle toggle : Toggle.values()) {
			boolean before = config.get(toggle);
			check(controller.toggle(toggle) == SprintController.ToggleResult.UNAVAILABLE,
					"toggling " + toggle + " should be unavailable in disabled mode");
			check(config.get(toggle) == before, "toggling " + toggle + " in disabled mode should change nothing");
		}

		config.setMode(ConfigMode.CUSTOM);
		check(controller.isActive(Toggle.FORCE_SPRINT), "custom mode should apply the custom settings again");
	}

	/**
	 * Settings without scene rules, as OneConfig's are, start with the mod off. Once it is on, every scene allows it,
	 * and joining a world resets nothing.
	 */
	private static void checkWithoutSceneRules() {
		check(SprintValues.ONECONFIG_DEFAULTS.sceneRules() == null, "OneConfig's settings should have no scene rules");
		SettingsWithoutSceneRules settings = new SettingsWithoutSceneRules();
		check(!settings.get(Toggle.ENABLED), "OneConfig's toggle should be off by default");
		check(settings.get(Toggle.FORCE_SPRINT), "OneConfig's force sprint should have the custom default");
		SprintController controller = new SprintController(() -> settings, () -> Optional.of(settings));
		controller.onJoin(SERVER_A);
		check(controller.isAllowed() && !controller.isActive(Toggle.FORCE_SPRINT),
				"without scene rules, a server should be allowed while the mod stays off");
		check(controller.toggle(Toggle.ENABLED) == SprintController.ToggleResult.ON,
				"the main toggle should work on any server without scene rules");
		controller.onDisconnect();

		for (Scene scene : List.of(Scene.SINGLEPLAYER, SERVER_A, SERVER_B, UNKNOWN_SERVER)) {
			controller.onJoin(scene);
			check(controller.isActive(Toggle.FORCE_SPRINT), "without scene rules, the mod should be active in " + scene);
			check(settings.get(Toggle.ENABLED), "without scene rules, joining " + scene + " should reset nothing");
			controller.onDisconnect();
		}
	}

	/**
	 * Reset rules restore only the main toggle; the features keep their states.
	 */
	private static void checkResetRules(final Path directory) {
		SprintConfig config = SprintConfig.load(directory.resolve("reset.json"));
		config.setResetOnGameExit(true);
		config.setSingleplayerDefault(true);
		config.set(Toggle.ENABLED, false);
		config.set(Toggle.OMNIDIRECTIONAL, true);

		// A fresh controller stands for a game that has just started.
		SprintController controller = customController(config);
		controller.onJoin(SERVER_A);
		check(!config.get(Toggle.ENABLED), "a ruled-out server should not apply the game exit reset");
		controller.onDisconnect();
		controller.onJoin(Scene.SINGLEPLAYER);
		check(config.get(Toggle.ENABLED), "the first allowed world after starting should restore the default");
		check(config.get(Toggle.OMNIDIRECTIONAL), "a reset should leave the features alone");
		controller.onDisconnect();
		config.set(Toggle.ENABLED, false);
		controller.onJoin(Scene.SINGLEPLAYER);
		check(!config.get(Toggle.ENABLED), "later worlds should keep the state without reset on world exit");
		controller.onDisconnect();

		config.setResetOnWorldExit(true);
		controller.onJoin(Scene.SINGLEPLAYER);
		check(config.get(Toggle.ENABLED), "reset on world exit should restore the singleplayer default");
		controller.onDisconnect();

		config.setMultiplayerMode(MultiplayerMode.WHITELIST);
		config.setServers(List.of("a.example.com"));
		config.setMultiplayerDefault(false);
		controller.onJoin(SERVER_A);
		check(!config.get(Toggle.ENABLED), "an allowed server should restore the server default");
		controller.onDisconnect();
	}

	/** A controller that reads the custom settings of {@code config}, whatever its mode. */
	private static SprintController customController(final SprintConfig config) {
		return new SprintController(() -> config, () -> Optional.of(config));
	}

	/** Editable settings without scene rules, standing in for OneConfig's, which only exist while it is installed. */
	private static final class SettingsWithoutSceneRules implements EditableSettings {
		private final Set<Toggle> enabled = EnumSet.noneOf(Toggle.class);
		private SprintSpeed sprintSpeed = SprintValues.ONECONFIG_DEFAULTS.sprintSpeed();

		SettingsWithoutSceneRules() {
			this.enabled.addAll(SprintValues.ONECONFIG_DEFAULTS.enabled());
		}

		@Override
		public boolean get(final Toggle toggle) {
			return this.enabled.contains(toggle);
		}

		@Override
		public void set(final Toggle toggle, final boolean value) {
			if (value) {
				this.enabled.add(toggle);
			} else {
				this.enabled.remove(toggle);
			}
		}

		@Override
		public SprintSpeed sprintSpeed() {
			return this.sprintSpeed;
		}

		@Override
		public void setSprintSpeed(final SprintSpeed sprintSpeed) {
			this.sprintSpeed = sprintSpeed;
		}

		@Override
		public @Nullable SceneRules sceneRules() {
			return null;
		}
	}

	private static Path createTempDirectory() {
		try {
			return Files.createTempDirectory("sprint-gametest");
		} catch (IOException e) {
			throw new UncheckedIOException(e);
		}
	}

	private static void write(final Path path, final String content) {
		try {
			Files.writeString(path, content);
		} catch (IOException e) {
			throw new UncheckedIOException(e);
		}
	}

	private static String read(final Path path) {
		try {
			return Files.readString(path);
		} catch (IOException e) {
			throw new UncheckedIOException(e);
		}
	}
}
