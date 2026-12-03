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

import com.urntt.sprint.SprintClient;
import com.urntt.sprint.compat.OneConfigBridge;
import com.urntt.sprint.config.ConfigMode;
import com.urntt.sprint.config.MultiplayerMode;
import com.urntt.sprint.config.SprintConfigScreen;
import com.urntt.sprint.config.Toggle;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestServerContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.fabric.api.client.gametest.v1.world.TestWorldSave;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.gui.screens.DeathScreen;
import net.minecraft.core.BlockPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.phys.Vec3;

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
		pressToggleKey(context, Toggle.ENABLED);
		check(oneConfig(context, Toggle.ENABLED), "in OneConfig mode the main toggle key should change OneConfig's setting");
		arena.checkSprints("walking forward in OneConfig mode with OneConfig's toggle on", options -> options.keyUp);
		pressToggleKey(context, Toggle.FORCE_SPRINT);
		check(!oneConfig(context, Toggle.FORCE_SPRINT), "in OneConfig mode a feature key should change OneConfig's setting");
		check(isEnabled(context, Toggle.FORCE_SPRINT), "in OneConfig mode a feature key should leave the custom setting alone");
		arena.checkDoesNotSprint("walking forward in OneConfig mode with OneConfig's force sprint off",
				options -> options.keyUp);
		pressToggleKey(context, Toggle.FORCE_SPRINT);
		pressToggleKey(context, Toggle.ENABLED);
		configure(context, config -> config.setMode(ConfigMode.CUSTOM));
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
