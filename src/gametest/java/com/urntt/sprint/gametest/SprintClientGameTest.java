package com.urntt.sprint.gametest;

import static com.urntt.sprint.gametest.GameTestSupport.LOGGER;
import static com.urntt.sprint.gametest.GameTestSupport.SETTINGS_TEST_KEY;
import static com.urntt.sprint.gametest.GameTestSupport.bindKey;
import static com.urntt.sprint.gametest.GameTestSupport.check;
import static com.urntt.sprint.gametest.GameTestSupport.configure;
import static com.urntt.sprint.gametest.GameTestSupport.enableOnly;
import static com.urntt.sprint.gametest.GameTestSupport.isEnabled;
import static com.urntt.sprint.gametest.GameTestSupport.loadSavedConfig;
import static com.urntt.sprint.gametest.GameTestSupport.pressToggleKey;
import static com.urntt.sprint.gametest.GameTestSupport.unbindKey;

import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.urntt.sprint.SprintClient;
import com.urntt.sprint.compat.OneConfigBridge;
import com.urntt.sprint.config.ConfigMode;
import com.urntt.sprint.config.MultiplayerMode;
import com.urntt.sprint.config.SprintConfigScreen;
import com.urntt.sprint.config.SprintSpeed;
import com.urntt.sprint.config.Toggle;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.io.Reader;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.function.Predicate;
import javax.imageio.ImageIO;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.fabric.api.client.gametest.v1.world.TestWorldSave;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.gui.screens.DeathScreen;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;
import org.jspecify.annotations.Nullable;

/**
 * Checks every feature, the main toggle, the toggle keys in each configuration mode, the settings key, and the reset
 * on world exit in singleplayer worlds. Each feature is measured against vanilla first, with the feature off, so a
 * check cannot pass without the feature. The features are checked in custom mode, which applies the mod's own
 * settings.
 */
@SuppressWarnings("UnstableApiUsage")
public final class SprintClientGameTest implements FabricClientGameTest {
	/** The highest food level at which vanilla does not allow sprinting. */
	private static final int HUNGRY_FOOD_LEVEL = 6;
	private static final int FULL_FOOD_LEVEL = 20;
	/** How far the teleport check moves the player, well beyond the render distance. */
	private static final int TELEPORT_DISTANCE = 500;
	/** Standing on the Nether's bedrock roof gives flat, safe ground in the Nether. */
	private static final int NETHER_ROOF_Y = 128;
	/** Ticks the player stands still before the sprint state is read again. */
	private static final int STANDING_TICKS = 5;
	/** A sideways or backward sprint jump must cover at least this share of a forward one. */
	private static final double MIN_JUMP_DISTANCE_RATIO = 0.9;
	/** A jump in place must not move the player further than this. */
	private static final double MAX_JUMP_IN_PLACE_DRIFT = 0.1;
	/** Ticks the sprint speed checks run for, from standing still. */
	private static final int SPEED_TICKS = 20;
	/** Sprint speeds checked against vanilla: faster, slower, standing still, and backward. */
	private static final List<Double> CHECKED_SPRINT_SPEEDS = List.of(200.0, 50.0, 0.0, -100.0);
	/** The sprint speed checked in OneConfig mode. */
	private static final double ONECONFIG_SPRINT_SPEED = 200.0;
	/** Sprint speeds OneConfig must keep: outside the slider's range, negative, and with rounding in a float. */
	private static final List<Double> ONECONFIG_KEPT_SPRINT_SPEEDS = List.of(2500.0, -50.5, 12.34);
	/**
	 * Largest difference between a horizontal movement and vanilla's multiplied by the sprint speed, relative to
	 * vanilla's. Every horizontal push of sprinting is multiplied by the same factor, so the movement scales exactly
	 * but for rounding.
	 */
	private static final double MAX_SPEED_RATIO_ERROR = 1.0E-6;
	/** Ticks OneConfig's mod list needs to open and draw its cards. */
	private static final int ONECONFIG_OPEN_TICKS = 20;
	/** Ticks to wait for OneConfig's file to hold a change. */
	private static final int ONECONFIG_SAVE_TICKS = 100;
	/**
	 * OneConfig draws the name bar of an enabled mod's card in blue, about (50, 81, 255) in its default theme. A pixel
	 * counts as that blue when its blue channel is above the first value and exceeds its red channel by the second.
	 */
	private static final int ONECONFIG_BLUE_MIN = 200;
	private static final int ONECONFIG_BLUE_OVER_RED_MIN = 150;
	/**
	 * OneConfig draws the name bar of a disabled mod's card in grey, about (51, 59, 71). A pixel counts as that grey
	 * when its blue and red channels differ by less than the first value and its blue channel is below the second.
	 */
	private static final int GREY_BLUE_RED_DIFFERENCE_MAX = 40;
	private static final int GREY_BLUE_MAX = 120;
	/** Smallest share of OneConfig's mod list that must turn from blue to grey. The name bar covers about 0.65% of it. */
	private static final double NAME_BAR_SHARE_MIN = 0.003;

	@Override
	public void runTest(final ClientGameTestContext context) {
		configure(context, config -> {
			config.setMode(ConfigMode.CUSTOM);
			config.setResetOnWorldExit(false);
			config.setResetOnGameExit(false);
			config.setMultiplayerMode(MultiplayerMode.DISABLED);
		});
		check(!isEnabled(context, Toggle.ENABLED), "the mod should be off by default");
		check(isEnabled(context, Toggle.FORCE_SPRINT), "force sprint should be on by default");
		enableOnly(context, Toggle.FORCE_SPRINT);

		TestWorldSave save;
		try (TestSingleplayerContext singleplayer = context.worldBuilder().create()) {
			save = singleplayer.getWorldSave();
			singleplayer.getConnection().waitForChunksRender();
			Arena arena = Arena.create(context, singleplayer.getServer());

			checkForceSprint(context, arena);
			checkForceSprintAfterRespawn(context, arena);
			checkForceSprintAfterTeleport(context, arena, singleplayer);
			checkForceSprintAfterDimensionChange(context, arena, singleplayer);
			checkIgnoreHunger(context, arena);
			checkKeepOnCollision(context, arena);
			checkSprintInPlace(context, arena);
			checkOmnidirectional(context, arena);
			checkSprintWhileSneaking(context, arena);
			checkSprintSpeed(context, arena);
			checkToggleKeys(context);
			checkKeysInOtherModes(context, arena);
			checkSettingsKey(context);
			enableOnly(context, Toggle.FORCE_SPRINT);
			arena.reset();
		}

		try (TestSingleplayerContext singleplayer = save.open()) {
			singleplayer.getConnection().waitForChunksRender();
			Arena arena = Arena.create(context, singleplayer.getServer());
			arena.checkSprints("after rejoining the world", options -> options.keyUp);

			// Leave this world with the mod off to check the reset on world exit below.
			configure(context, config -> {
				config.setResetOnWorldExit(true);
				config.setSingleplayerDefault(true);
			});
			pressToggleKey(context, Toggle.ENABLED);
			check(!isEnabled(context, Toggle.ENABLED), "the main toggle key should turn the mod off before leaving");
		}

		try (TestSingleplayerContext singleplayer = context.worldBuilder().create()) {
			singleplayer.getConnection().waitForChunksRender();
			check(isEnabled(context, Toggle.ENABLED), "reset on world exit should restore the singleplayer default");

			configure(context, config -> config.setResetOnWorldExit(false));
			pressToggleKey(context, Toggle.ENABLED);
			check(!isEnabled(context, Toggle.ENABLED), "the main toggle key should turn the mod off before leaving");
		}

		try (TestSingleplayerContext singleplayer = context.worldBuilder().create()) {
			singleplayer.getConnection().waitForChunksRender();
			check(!isEnabled(context, Toggle.ENABLED), "without reset on world exit the state should carry over");
		}

		configure(context, config -> {
			config.setSingleplayerDefault(false);
			config.set(Toggle.ENABLED, false);
		});
	}

	private static void checkForceSprint(final ClientGameTestContext context, final Arena arena) {
		arena.checkSprints("walking forward with force sprint", options -> options.keyUp);

		pressToggleKey(context, Toggle.ENABLED);
		check(!isEnabled(context, Toggle.ENABLED), "the main toggle key should turn the mod off");
		check(!loadSavedConfig().get(Toggle.ENABLED), "the main toggle should be saved to the config file");
		context.takeScreenshot("sprint-main-toggle-off");
		arena.checkDoesNotSprint("walking forward with force sprint while the mod is off", options -> options.keyUp);
		pressToggleKey(context, Toggle.ENABLED);
		check(isEnabled(context, Toggle.ENABLED), "the main toggle key should turn the mod on again");

		pressToggleKey(context, Toggle.FORCE_SPRINT);
		check(!isEnabled(context, Toggle.FORCE_SPRINT), "toggle key should disable force sprint");
		check(!loadSavedConfig().get(Toggle.FORCE_SPRINT), "disabled state should be saved to the config file");
		context.takeScreenshot("sprint-force-sprint-toggled-off");
		arena.checkDoesNotSprint("walking forward without force sprint", options -> options.keyUp);
		arena.checkSprints("holding the sprint key without force sprint", options -> options.keyUp,
				options -> options.keySprint);

		pressToggleKey(context, Toggle.FORCE_SPRINT);
		check(isEnabled(context, Toggle.FORCE_SPRINT), "toggle key should enable force sprint again");
		check(loadSavedConfig().get(Toggle.FORCE_SPRINT), "enabled state should be saved to the config file");
	}

	private static void checkForceSprintAfterRespawn(final ClientGameTestContext context, final Arena arena) {
		arena.reset();
		arena.server().runCommand("kill @a");
		context.waitForScreen(DeathScreen.class);
		context.runOnClient(client -> client.player.respawn());
		context.waitFor(client -> client.player != null && client.player.isAlive()
				&& !(client.gui.screen() instanceof DeathScreen));
		context.setScreen(() -> null);
		// Dying clears the saturation effect.
		arena.keepFed();
		arena.checkSprints("after dying and respawning", options -> options.keyUp);
	}

	private static void checkForceSprintAfterTeleport(final ClientGameTestContext context, final Arena arena,
			final TestSingleplayerContext singleplayer) {
		arena.reset();
		arena.server().runCommand("execute as @a at @s run tp @s ~%d ~ ~".formatted(TELEPORT_DISTANCE));
		context.waitFor(client -> client.player.blockPosition().getX() == arena.start().getX() + TELEPORT_DISTANCE);
		singleplayer.getConnection().waitForChunksRender();
		context.waitFor(client -> client.player.onGround());
		check(arena.sprintsWhileHolding("after teleporting", options -> options.keyUp),
				"expected to sprint after teleporting");

		arena.reset();
		singleplayer.getConnection().waitForChunksRender();
	}

	private static void checkForceSprintAfterDimensionChange(final ClientGameTestContext context, final Arena arena,
			final TestSingleplayerContext singleplayer) {
		arena.reset();
		arena.server().runCommand("execute in minecraft:the_nether run tp @a 0 %d 0 0 0".formatted(NETHER_ROOF_Y));
		context.waitFor(client -> client.level != null && client.level.dimension() == Level.NETHER);
		singleplayer.getConnection().waitForChunksRender();
		context.waitFor(client -> client.player.onGround());
		check(arena.sprintsWhileHolding("after changing to the Nether", options -> options.keyUp),
				"expected to sprint after changing dimension");

		BlockPos start = arena.start();
		arena.server().runCommand("execute in minecraft:overworld run tp @a %d %d %d 0 0"
				.formatted(start.getX(), start.getY(), start.getZ()));
		context.waitFor(client -> client.level != null && client.level.dimension() == Level.OVERWORLD);
		singleplayer.getConnection().waitForChunksRender();
		arena.reset();
	}

	private static void checkIgnoreHunger(final ClientGameTestContext context, final Arena arena) {
		enableOnly(context, Toggle.FORCE_SPRINT);
		arena.server().runCommand("effect clear @a minecraft:saturation");
		setFoodLevel(context, arena.server(), HUNGRY_FOOD_LEVEL);
		arena.checkDoesNotSprint("when hungry", options -> options.keyUp);

		pressToggleKey(context, Toggle.IGNORE_HUNGER);
		check(isEnabled(context, Toggle.IGNORE_HUNGER), "toggle key should enable sprint when hungry");
		arena.checkSprints("when hungry with sprint when hungry", options -> options.keyUp);

		pressToggleKey(context, Toggle.IGNORE_HUNGER);
		setFoodLevel(context, arena.server(), FULL_FOOD_LEVEL);
		arena.keepFed();
	}

	private static void checkKeepOnCollision(final ClientGameTestContext context, final Arena arena) {
		enableOnly(context, Toggle.FORCE_SPRINT);
		BlockPos wall = arena.start().south(2);
		arena.server().runCommand("fill %d %d %d %d %d %d minecraft:stone".formatted(
				wall.getX() - 2, wall.getY(), wall.getZ(), wall.getX() + 2, wall.getY() + 2, wall.getZ()));
		context.waitFor(client -> !client.level.getBlockState(wall).isAir());

		arena.checkDoesNotSprint("running into a wall", options -> options.keyUp);
		pressToggleKey(context, Toggle.KEEP_ON_COLLISION);
		check(isEnabled(context, Toggle.KEEP_ON_COLLISION), "toggle key should enable keep sprinting at walls");
		arena.checkSprints("running into a wall with keep sprinting at walls", options -> options.keyUp);
		pressToggleKey(context, Toggle.KEEP_ON_COLLISION);

		arena.server().runCommand("fill %d %d %d %d %d %d minecraft:air".formatted(
				wall.getX() - 2, wall.getY(), wall.getZ(), wall.getX() + 2, wall.getY() + 2, wall.getZ()));
		context.waitFor(client -> client.level.getBlockState(wall).isAir());
	}

	private static void checkSprintInPlace(final ClientGameTestContext context, final Arena arena) {
		enableOnly(context, Toggle.FORCE_SPRINT);
		check(!sprintsAfterStopping(context, arena), "expected to stop sprinting when standing still");
		pressToggleKey(context, Toggle.SPRINT_IN_PLACE);
		check(isEnabled(context, Toggle.SPRINT_IN_PLACE), "toggle key should enable sprint in place");
		check(sprintsAfterStopping(context, arena), "expected to keep sprinting when standing still with sprint in place");

		// Start sprinting without moving: forced, then with the sprint key.
		pressToggleKey(context, Toggle.SPRINT_IN_PLACE);
		arena.reset();
		check(!arena.isSprinting(), "expected not to sprint while standing without sprint in place");
		pressToggleKey(context, Toggle.SPRINT_IN_PLACE);
		context.waitTicks(STANDING_TICKS);
		LOGGER.info("Sprinting while standing with force sprint and sprint in place: {}", arena.isSprinting());
		check(arena.isSprinting(), "force sprint should start sprinting in place");
		// Standing still with every feature off ends the sprint, which sprint in place alone would keep.
		enableOnly(context);
		arena.reset();
		enableOnly(context, Toggle.SPRINT_IN_PLACE);
		check(!arena.sprintsWhileHolding("standing with sprint in place only"),
				"sprint in place alone should not start sprinting");
		check(arena.sprintsWhileHolding("standing with sprint in place and the sprint key", options -> options.keySprint),
				"holding the sprint key should start sprinting in place");

		enableOnly(context, Toggle.FORCE_SPRINT, Toggle.SPRINT_IN_PLACE);
		arena.reset();
		context.waitFor(client -> client.player.isSprinting());
		Vec3 drift = arena.jump();
		LOGGER.info("Jump in place while sprinting: moved {}", drift);
		check(drift.horizontalDistance() < MAX_JUMP_IN_PLACE_DRIFT,
				"a jump in place should not move the player, moved " + drift);
		enableOnly(context, Toggle.FORCE_SPRINT);
	}

	/**
	 * Measures running and sprint jumping at vanilla's speed first, with the feature off, then at each checked sprint
	 * speed, which must multiply the horizontal movement by exactly its factor and leave the vertical movement alone.
	 * Walking without sprinting and the mod turned off by the main toggle keep vanilla's speed.
	 */
	private static void checkSprintSpeed(final ClientGameTestContext context, final Arena arena) {
		enableOnly(context, Toggle.FORCE_SPRINT);
		configure(context, config -> config.setSprintSpeed(new SprintSpeed(CHECKED_SPRINT_SPEEDS.getFirst())));
		Vec3 vanillaRun = arena.move("forward at vanilla's sprint speed", SPEED_TICKS, options -> options.keyUp);
		Vec3 vanillaJump = arena.sprintJump("forward at vanilla's sprint speed", options -> options.keyUp);
		enableOnly(context);
		Vec3 vanillaWalk = arena.move("forward without sprinting", SPEED_TICKS, options -> options.keyUp);
		check(vanillaWalk.z < vanillaRun.z, "sprinting should be faster than walking, walked " + vanillaWalk
				+ ", ran " + vanillaRun);

		enableOnly(context, Toggle.FORCE_SPRINT);
		pressToggleKey(context, Toggle.SPRINT_SPEED);
		check(isEnabled(context, Toggle.SPRINT_SPEED), "toggle key should enable custom sprint speed");
		context.takeScreenshot("sprint-speed-toggled-on");
		for (double percent : CHECKED_SPRINT_SPEEDS) {
			configure(context, config -> config.setSprintSpeed(new SprintSpeed(percent)));
			String situation = "forward at " + percent + "% sprint speed";
			double factor = percent / 100.0;
			checkScaled(arena.move(situation, SPEED_TICKS, options -> options.keyUp), vanillaRun, factor,
					"running " + situation);
			checkScaled(arena.sprintJump(situation, options -> options.keyUp), vanillaJump, factor,
					"sprint jumping " + situation);
		}

		enableOnly(context, Toggle.SPRINT_SPEED);
		checkScaled(arena.move("forward without sprinting with custom sprint speed", SPEED_TICKS, options -> options.keyUp),
				vanillaWalk, 1.0, "walking without sprinting with custom sprint speed");
		enableOnly(context, Toggle.FORCE_SPRINT, Toggle.SPRINT_SPEED);
		configure(context, config -> config.set(Toggle.ENABLED, false));
		checkScaled(arena.move("forward with the sprint key while the mod is off", SPEED_TICKS, options -> options.keyUp,
				options -> options.keySprint), vanillaRun, 1.0, "sprinting with the sprint key while the mod is off");

		configure(context, config -> config.setSprintSpeed(SprintSpeed.DEFAULT));
		enableOnly(context, Toggle.FORCE_SPRINT);
	}

	/**
	 * Checks that {@code actual} moved as far horizontally as {@code vanilla} multiplied by {@code factor}, and as far
	 * vertically as {@code vanilla}.
	 */
	private static void checkScaled(final Vec3 actual, final Vec3 vanilla, final double factor, final String situation) {
		double tolerance = MAX_SPEED_RATIO_ERROR * Math.max(1.0, vanilla.horizontalDistance() * Math.abs(factor));
		boolean scaled = Math.abs(actual.x - vanilla.x * factor) <= tolerance
				&& Math.abs(actual.z - vanilla.z * factor) <= tolerance
				&& Math.abs(actual.y - vanilla.y) <= MAX_SPEED_RATIO_ERROR;
		LOGGER.info("Speed ratio {}: {} (expected {})", situation,
				vanilla.z != 0 ? actual.z / vanilla.z : Double.NaN, factor);
		check(scaled, situation + " should move " + factor + " times as far as vanilla, which moved " + vanilla
				+ ", but moved " + actual);
	}

	/**
	 * Runs forward until sprinting, stops, and returns whether the player is still sprinting after standing still.
	 */
	private static boolean sprintsAfterStopping(final ClientGameTestContext context, final Arena arena) {
		arena.reset();
		check(arena.sprintsWhileHolding("before stopping", options -> options.keyUp), "expected to sprint before stopping");
		context.waitTicks(STANDING_TICKS);
		boolean sprinting = arena.isSprinting();
		LOGGER.info("Sprinting after standing still for {} ticks: {}", STANDING_TICKS, sprinting);
		return sprinting;
	}

	private static void checkOmnidirectional(final ClientGameTestContext context, final Arena arena) {
		enableOnly(context, Toggle.FORCE_SPRINT);
		Vec3 forwardJump = arena.sprintJump("forward", options -> options.keyUp);

		arena.checkDoesNotSprint("walking backward", options -> options.keyDown);
		arena.checkDoesNotSprint("walking left", options -> options.keyLeft);
		pressToggleKey(context, Toggle.OMNIDIRECTIONAL);
		check(isEnabled(context, Toggle.OMNIDIRECTIONAL), "toggle key should enable omnidirectional sprint");
		arena.checkSprints("walking backward with omnidirectional sprint", options -> options.keyDown);
		arena.checkSprints("walking left with omnidirectional sprint", options -> options.keyLeft);
		arena.checkSprints("walking backward and right with omnidirectional sprint", options -> options.keyDown,
				options -> options.keyRight);

		// Sprint jumps follow the movement, so they cover as much ground as a forward sprint jump.
		Vec3 backwardJump = arena.sprintJump("backward", options -> options.keyDown);
		Vec3 leftJump = arena.sprintJump("left", options -> options.keyLeft);
		check(-backwardJump.z >= forwardJump.z * MIN_JUMP_DISTANCE_RATIO,
				"a backward sprint jump should move backward as far as a forward one moves forward, got "
						+ backwardJump + " vs " + forwardJump);
		check(leftJump.x >= forwardJump.z * MIN_JUMP_DISTANCE_RATIO,
				"a sprint jump to the left should move left as far as a forward one moves forward, got "
						+ leftJump + " vs " + forwardJump);

		enableOnly(context, Toggle.OMNIDIRECTIONAL);
		arena.checkDoesNotSprint("walking backward with omnidirectional sprint only", options -> options.keyDown);
		arena.checkSprints("walking backward with omnidirectional sprint and the sprint key",
				options -> options.keyDown, options -> options.keySprint);
		enableOnly(context, Toggle.FORCE_SPRINT);
	}

	private static void checkSprintWhileSneaking(final ClientGameTestContext context, final Arena arena) {
		enableOnly(context, Toggle.FORCE_SPRINT);
		arena.reset();
		check(!arena.sprintsWhileSneakingAndHolding("sneaking forward", options -> options.keyUp),
				"expected not to sprint when starting to run while sneaking");
		pressToggleKey(context, Toggle.SPRINT_WHILE_SNEAKING);
		check(isEnabled(context, Toggle.SPRINT_WHILE_SNEAKING), "toggle key should enable sprint while sneaking");
		arena.reset();
		check(arena.sprintsWhileSneakingAndHolding("sneaking forward with sprint while sneaking",
				options -> options.keyUp), "expected to sprint when starting to run while sneaking");

		// Double-tapping forward, without force sprint.
		enableOnly(context);
		arena.reset();
		check(arena.sprintsAfterDoubleTap("after double-tapping forward"), "double-tapping forward should sprint");
		check(!sprintsAfterDoubleTapWhileSneaking(context, arena), "sneaking should cancel the double-tap in vanilla");
		enableOnly(context, Toggle.SPRINT_WHILE_SNEAKING);
		check(sprintsAfterDoubleTapWhileSneaking(context, arena),
				"double-tapping forward while sneaking should sprint with sprint while sneaking");
		enableOnly(context, Toggle.FORCE_SPRINT);
	}

	private static boolean sprintsAfterDoubleTapWhileSneaking(final ClientGameTestContext context, final Arena arena) {
		arena.reset();
		context.getInput().holdKey(options -> options.keyShift);
		context.waitFor(client -> client.player.isCrouching());
		boolean sprinting = arena.sprintsAfterDoubleTap("after double-tapping forward while sneaking");
		context.getInput().releaseKey(options -> options.keyShift);
		return sprinting;
	}

	/**
	 * Flips every setting with its toggle key and back, checking the saved configuration each time.
	 */
	private static void checkToggleKeys(final ClientGameTestContext context) {
		for (Toggle toggle : Toggle.values()) {
			boolean before = isEnabled(context, toggle);
			pressToggleKey(context, toggle);
			check(isEnabled(context, toggle) != before, "toggle key should flip " + toggle);
			check(loadSavedConfig().get(toggle) != before, "the flipped state of " + toggle + " should be saved");
			pressToggleKey(context, toggle);
			check(isEnabled(context, toggle) == before, "toggle key should flip " + toggle + " back");
		}
	}

	/**
	 * In disabled mode no feature is active, and the toggle keys change nothing and say so. In OneConfig mode, when
	 * OneConfig is installed, OneConfig's settings apply, and the toggle keys change them and leave the custom ones
	 * alone.
	 */
	private static void checkKeysInOtherModes(final ClientGameTestContext context, final Arena arena) {
		enableOnly(context, Toggle.FORCE_SPRINT);
		configure(context, config -> config.setMode(ConfigMode.DISABLED));
		arena.checkDoesNotSprint("walking forward in disabled mode", options -> options.keyUp);
		pressToggleKey(context, Toggle.FORCE_SPRINT);
		check(isEnabled(context, Toggle.FORCE_SPRINT), "a toggle key should change nothing in disabled mode");
		context.takeScreenshot("sprint-toggle-unavailable");
		configure(context, config -> config.setMode(ConfigMode.CUSTOM));

		if (!OneConfigBridge.isAvailable()) {
			LOGGER.info("OneConfig is not installed, so the toggle keys in OneConfig mode are not checked");
			return;
		}
		configure(context, config -> config.setMode(ConfigMode.ONECONFIG));
		check(!oneConfig(context, Toggle.ENABLED), "OneConfig's main toggle should be off by default");
		arena.checkDoesNotSprint("walking forward in OneConfig mode with OneConfig's defaults", options -> options.keyUp);
		checkOneConfigKeys(context);

		pressToggleKey(context, Toggle.ENABLED);
		check(oneConfig(context, Toggle.ENABLED), "in OneConfig mode the main toggle key should change OneConfig's setting");
		checkSavedOneConfig(context, Toggle.ENABLED, true);
		Path listOn = screenshotOneConfigList(context, "on");
		arena.checkSprints("walking forward in OneConfig mode with OneConfig's toggle on", options -> options.keyUp);
		pressToggleKey(context, Toggle.FORCE_SPRINT);
		check(!oneConfig(context, Toggle.FORCE_SPRINT), "in OneConfig mode a feature key should change OneConfig's setting");
		check(isEnabled(context, Toggle.FORCE_SPRINT), "in OneConfig mode a feature key should leave the custom setting alone");
		arena.checkDoesNotSprint("walking forward in OneConfig mode with OneConfig's force sprint off",
				options -> options.keyUp);
		pressToggleKey(context, Toggle.FORCE_SPRINT);
		checkOneConfigSprintSpeed(context, arena);
		pressToggleKey(context, Toggle.ENABLED);
		check(!oneConfig(context, Toggle.ENABLED), "in OneConfig mode the main toggle key should turn OneConfig's toggle off");
		checkSavedOneConfig(context, Toggle.ENABLED, false);
		Path listOff = screenshotOneConfigList(context, "off");
		checkNameBarSwitched(listOn, listOff);
		configure(context, config -> config.setMode(ConfigMode.CUSTOM));
	}

	/**
	 * In OneConfig mode, flips every setting with its toggle key and back. Each change must reach OneConfig's setting,
	 * leave the custom one alone, and be saved to OneConfig's file right away, before anything opens OneConfig's
	 * screen, whose closing would save it anyway. This also checks that every property id names a property.
	 */
	private static void checkOneConfigKeys(final ClientGameTestContext context) {
		for (Toggle toggle : Toggle.values()) {
			boolean before = oneConfig(context, toggle);
			boolean custom = isEnabled(context, toggle);
			pressToggleKey(context, toggle);
			check(oneConfig(context, toggle) != before, "in OneConfig mode the toggle key should flip OneConfig's " + toggle);
			check(isEnabled(context, toggle) == custom, "in OneConfig mode the toggle key should leave the custom " + toggle
					+ " alone");
			checkSavedOneConfig(context, toggle, !before);
			pressToggleKey(context, toggle);
			check(oneConfig(context, toggle) == before, "the toggle key should flip OneConfig's " + toggle + " back");
			checkSavedOneConfig(context, toggle, before);
		}
	}

	/**
	 * In OneConfig mode, OneConfig's sprint speed applies while OneConfig's feature is on, leaves the custom sprint
	 * speed alone, and is saved to OneConfig's file right away.
	 */
	private static void checkOneConfigSprintSpeed(final ClientGameTestContext context, final Arena arena) {
		SprintSpeed custom = context.computeOnClient(client -> SprintClient.config().sprintSpeed());
		Vec3 vanillaRun = arena.move("forward in OneConfig mode at vanilla's sprint speed", SPEED_TICKS,
				options -> options.keyUp);
		// OneConfig keeps speeds outside the slider's range, which its number box allows, and those that need rounding.
		for (double percent : ONECONFIG_KEPT_SPRINT_SPEEDS) {
			setOneConfigSprintSpeed(context, new SprintSpeed(percent));
		}
		setOneConfigSprintSpeed(context, new SprintSpeed(ONECONFIG_SPRINT_SPEED));
		pressToggleKey(context, Toggle.SPRINT_SPEED);
		check(oneConfig(context, Toggle.SPRINT_SPEED), "in OneConfig mode the key should turn on OneConfig's sprint speed");
		checkScaled(arena.move("forward in OneConfig mode at OneConfig's sprint speed", SPEED_TICKS,
				options -> options.keyUp), vanillaRun, ONECONFIG_SPRINT_SPEED / 100.0, "running at OneConfig's sprint speed");
		check(context.computeOnClient(client -> SprintClient.config().sprintSpeed()).equals(custom),
				"OneConfig's sprint speed should leave the custom one alone");
		pressToggleKey(context, Toggle.SPRINT_SPEED);
		context.runOnClient(client -> OneConfigBridge.settings().orElseThrow().setSprintSpeed(SprintSpeed.DEFAULT));
	}

	/** Sets OneConfig's sprint speed and checks that OneConfig holds and saves exactly that speed. */
	private static void setOneConfigSprintSpeed(final ClientGameTestContext context, final SprintSpeed speed) {
		context.runOnClient(client -> OneConfigBridge.settings().orElseThrow().setSprintSpeed(speed));
		SprintSpeed held = context.computeOnClient(client -> OneConfigBridge.settings().orElseThrow().sprintSpeed());
		check(held.equals(speed), "OneConfig should hold the sprint speed " + speed.format() + ", but holds "
				+ held.format());
		checkSavedOneConfig(context, OneConfigBridge.SPRINT_SPEED_PROPERTY + " = " + speed.format(), object ->
				new SprintSpeed(object.get(OneConfigBridge.SPRINT_SPEED_PROPERTY).getAsDouble()).equals(speed));
	}

	/** Opens OneConfig's mod list, takes a screenshot of it, and closes it again. */
	private static Path screenshotOneConfigList(final ClientGameTestContext context, final String state) {
		context.runOnClient(client -> OneConfigScreens.openModList());
		context.waitFor(client -> client.gui.screen() != null);
		// Keep the cursor off the card, so that no hover effect changes its colours.
		context.getInput().setCursorPos(0, 0);
		context.waitTicks(ONECONFIG_OPEN_TICKS);
		Path screenshot = context.takeScreenshot("sprint-oneconfig-card-" + state);
		context.setScreen(() -> null);
		return screenshot;
	}

	/**
	 * Waits until OneConfig's file holds {@code value} for {@code toggle}, and fails if it does not within
	 * {@link #ONECONFIG_SAVE_TICKS}.
	 */
	private static void checkSavedOneConfig(final ClientGameTestContext context, final Toggle toggle,
			final boolean value) {
		String property = OneConfigBridge.property(toggle);
		checkSavedOneConfig(context, property + " = " + value, object -> object.get(property).getAsBoolean() == value);
	}

	/**
	 * Waits until OneConfig's file holds what {@code saved} expects, and fails if it does not within
	 * {@link #ONECONFIG_SAVE_TICKS}.
	 */
	private static void checkSavedOneConfig(final ClientGameTestContext context, final String expected,
			final Predicate<JsonObject> saved) {
		Path file = FabricLoader.getInstance().getConfigDir().resolve(OneConfigBridge.CONFIG_FILE_NAME);
		boolean matches = savedOneConfigMatches(file, saved);
		for (int tick = 0; !matches && tick < ONECONFIG_SAVE_TICKS; tick++) {
			context.waitTick();
			matches = savedOneConfigMatches(file, saved);
		}
		check(matches, "OneConfig should save " + expected + " to " + file.getFileName()
				+ ", but it holds " + savedOneConfig(file));
	}

	private static boolean savedOneConfigMatches(final Path file, final Predicate<JsonObject> saved) {
		JsonObject object = savedOneConfig(file);
		try {
			return object != null && saved.test(object);
		} catch (RuntimeException e) {
			return false;
		}
	}

	/** The contents of OneConfig's file, or {@code null} while it cannot be read. */
	private static @Nullable JsonObject savedOneConfig(final Path file) {
		try (Reader reader = Files.newBufferedReader(file)) {
			return JsonParser.parseReader(reader).getAsJsonObject();
		} catch (IOException | RuntimeException e) {
			return null;
		}
	}

	/**
	 * Checks that the name bar of the mod's card in OneConfig's mod list followed the main toggle key: it is the area
	 * that is OneConfig's blue in the screenshot taken with the toggle on and grey in the one taken with the toggle
	 * off. The rest of the list looks the same in both, including the highlighted "Mods" entry and the blue dot on the
	 * card, which stay blue.
	 *
	 * <p>The check depends on how OneConfig draws its mod list, not on the mod icon. If it fails after a OneConfig
	 * update, look at the screenshots to tell a changed look from a card that no longer follows the toggle.
	 */
	private static void checkNameBarSwitched(final Path on, final Path off) {
		BufferedImage onImage = readImage(on);
		BufferedImage offImage = readImage(off);
		int width = onImage.getWidth();
		int height = onImage.getHeight();
		check(offImage.getWidth() == width && offImage.getHeight() == height,
				"the screenshots of OneConfig's mod list should have the same size");

		int switched = 0;
		int minX = width;
		int minY = height;
		int maxX = -1;
		int maxY = -1;
		for (int y = 0; y < height; y++) {
			for (int x = 0; x < width; x++) {
				if (isOneConfigBlue(onImage.getRGB(x, y)) && isGrey(offImage.getRGB(x, y))) {
					switched++;
					minX = Math.min(minX, x);
					minY = Math.min(minY, y);
					maxX = Math.max(maxX, x);
					maxY = Math.max(maxY, y);
				}
			}
		}

		double share = switched / (double) (width * height);
		String found = switched + " pixels (" + String.format(Locale.ROOT, "%.2f", share * 100) + "% of the screenshot)"
				+ (switched > 0 ? " in (" + minX + ", " + minY + ")-(" + maxX + ", " + maxY + ")" : "");
		LOGGER.info("Area of OneConfig's mod list that is blue with the toggle on and grey with it off: {}", found);
		check(share >= NAME_BAR_SHARE_MIN, "the name bar of the mod's card in OneConfig's mod list should be blue with "
				+ "the toggle on and grey with it off, but only " + found + " changed that way; see " + on.getFileName()
				+ " and " + off.getFileName());
	}

	private static BufferedImage readImage(final Path path) {
		try {
			return Objects.requireNonNull(ImageIO.read(path.toFile()), "not an image: " + path);
		} catch (IOException e) {
			throw new UncheckedIOException(e);
		}
	}

	private static boolean isOneConfigBlue(final int rgb) {
		int red = rgb >> 16 & 0xFF;
		int blue = rgb & 0xFF;
		return blue > ONECONFIG_BLUE_MIN && blue - red > ONECONFIG_BLUE_OVER_RED_MIN;
	}

	private static boolean isGrey(final int rgb) {
		int red = rgb >> 16 & 0xFF;
		int blue = rgb & 0xFF;
		return Math.abs(blue - red) < GREY_BLUE_RED_DIFFERENCE_MAX && blue < GREY_BLUE_MAX;
	}

	/** The value of {@code toggle} in OneConfig's settings, which only exist while OneConfig is installed. */
	private static boolean oneConfig(final ClientGameTestContext context, final Toggle toggle) {
		return context.computeOnClient(client -> OneConfigBridge.settings().map(settings -> settings.get(toggle))
				.orElseThrow());
	}

	/** The settings key opens the configuration screen; the screen itself is checked in its own test. */
	private static void checkSettingsKey(final ClientGameTestContext context) {
		KeyMapping openSettingsKey = bindKey(context, SprintClient.OPEN_SETTINGS_KEY_NAME, SETTINGS_TEST_KEY);
		context.getInput().pressKey(openSettingsKey);
		context.waitForScreen(SprintConfigScreen.class);
		context.setScreen(() -> null);
		unbindKey(context, openSettingsKey);
	}

	private static void setFoodLevel(final ClientGameTestContext context, final TestServerContext server,
			final int foodLevel) {
		server.runOnServer(minecraftServer -> minecraftServer.getPlayerList().getPlayers()
				.forEach(player -> player.getFoodData().setFoodLevel(foodLevel)));
		context.waitFor(client -> client.player.getFoodData().getFoodLevel() == foodLevel);
	}
}
