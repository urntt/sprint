package com.urntt.sprint.gametest;

import static com.urntt.sprint.gametest.GameTestSupport.LOGGER;
import static com.urntt.sprint.gametest.GameTestSupport.check;

import com.mojang.blaze3d.platform.InputConstants;
import com.mojang.blaze3d.platform.Window;
import com.urntt.sprint.SprintClient;
import com.urntt.sprint.compat.OneConfigBridge;
import com.urntt.sprint.config.ConfigMode;
import com.urntt.sprint.config.MultiplayerMode;
import com.urntt.sprint.config.SceneRules;
import com.urntt.sprint.config.ServerListScreen;
import com.urntt.sprint.config.SettingKeys;
import com.urntt.sprint.config.SprintConfig;
import com.urntt.sprint.config.SprintConfigScreen;
import com.urntt.sprint.config.SprintSpeed;
import com.urntt.sprint.config.SprintValues;
import com.urntt.sprint.config.Toggle;
import com.urntt.sprint.gametest.mixin.AbstractWidgetAccessor;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.concurrent.CompletableFuture;
import java.util.function.Predicate;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.loader.api.FabricLoader;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.AbstractSliderButton;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.ContainerObjectSelectionList;
import net.minecraft.client.gui.components.CycleButton;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.components.events.ContainerEventHandler;
import net.minecraft.client.gui.components.events.GuiEventListener;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.network.chat.contents.TranslatableContents;
import org.jspecify.annotations.Nullable;

/**
 * Checks the configuration modes and the settings screen. The test client runs without OneConfig by default and with
 * it when Gradle is given {@code -PoneConfigRuntime=true}; the checks follow whichever modes are offered. It runs
 * before the tests that join a world, because the run directory starts empty, so no mode has been chosen yet. It
 * leaves custom mode selected.
 */
@SuppressWarnings("UnstableApiUsage")
public final class SprintConfigScreenGameTest implements FabricClientGameTest {
	/** Mouse wheel steps between the screenshots that show the screen from top to bottom. */
	private static final int PAGE_SCROLL = 6;
	/** Screenshots between the top and the bottom of the screen. */
	private static final int MIDDLE_PAGES = 2;
	/** Mouse wheel steps that certainly reach the bottom of a screen. */
	private static final int SCROLL_TO_BOTTOM = 100;
	/** Four toggles for the defaults and reset rules, the multiplayer mode, and the server list button. */
	private static final int SCENE_RULE_WIDGETS = 4 + 2;
	/** Ticks to wait for a hovered widget's tooltip to be drawn. */
	private static final int TOOLTIP_TICKS = 20;
	/** The sprint speed slider and the box for typing the sprint speed. */
	private static final int SPRINT_SPEED_WIDGETS = 2;

	@Override
	public void runTest(final ClientGameTestContext context) {
		SprintConfig config = SprintClient.config();
		boolean oneConfigInstalled = FabricLoader.getInstance().isModLoaded(OneConfigBridge.MOD_ID);
		check(OneConfigBridge.isAvailable() == oneConfigInstalled,
				"OneConfig mode should be available exactly when OneConfig is installed (installed: " + oneConfigInstalled + ")");

		ConfigMode unchosen = oneConfigInstalled ? ConfigMode.ONECONFIG : ConfigMode.CUSTOM;
		check(config.storedMode() == null, "no mode should be chosen yet, was " + config.storedMode());
		check(config.effectiveMode() == unchosen, "without a choice, the mode should be " + unchosen + ", was "
				+ config.effectiveMode());
		SprintValues applied = context.computeOnClient(client -> SprintValues.copyOf(config.effective()));
		SprintValues expectedDefaults = oneConfigInstalled ? SprintValues.ONECONFIG_DEFAULTS : SprintValues.DEFAULTS;
		check(applied.equals(expectedDefaults), "without a choice, " + unchosen + " mode's defaults should apply, was "
				+ applied);

		context.setScreen(() -> new SprintConfigScreen(null));
		parkCursor(context);
		context.takeScreenshot("sprint-config-default");
		checkSettingWidgets(context, unchosen);

		checkModeCycle(context, config, oneConfigInstalled ? List.of(ConfigMode.values())
				: List.of(ConfigMode.DISABLED, ConfigMode.CUSTOM), unchosen);
		context.runOnClient(client -> config.setMode(ConfigMode.CUSTOM));
		checkSprintSpeedWidgets(context, config);

		context.runOnClient(client -> {
			config.setMultiplayerMode(MultiplayerMode.WHITELIST);
			config.setServers(List.of("mc.example.com", "192.168.1.5"));
		});
		for (String language : List.of("en_us", "zh_cn")) {
			setLanguage(context, language);
			checkTooltips(context, config, language);
			screenshotAllOptions(context, language);
		}
		setLanguage(context, "en_us");
		context.runOnClient(client -> {
			config.setMultiplayerMode(SceneRules.DEFAULTS.multiplayerMode());
			config.setServers(SceneRules.DEFAULTS.servers());
		});
		context.setScreen(() -> null);
	}

	/**
	 * Clicks the mode button through every offered mode, in the button's order, and back to {@code start}. OneConfig
	 * mode is only offered while OneConfig is installed.
	 */
	private static void checkModeCycle(final ClientGameTestContext context, final SprintConfig config,
			final List<ConfigMode> modes, final ConfigMode start) {
		// A custom value that differs from OneConfig's default shows which settings apply in OneConfig mode.
		Toggle marker = Toggle.SPRINT_IN_PLACE;
		boolean markerDefault = SprintValues.DEFAULTS.get(marker);
		context.runOnClient(client -> config.set(marker, !markerDefault));

		int first = modes.indexOf(start);
		for (int i = 1; i <= modes.size(); i++) {
			ConfigMode expected = modes.get((first + i) % modes.size());
			clickWidget(context, widget -> widget instanceof CycleButton<?> cycle && cycle.getValue() instanceof ConfigMode);
			context.waitForScreen(SprintConfigScreen.class);
			check(config.storedMode() == expected, "the mode button should switch to " + expected + ", was " + config.storedMode());
			check(SprintConfig.load(SprintConfig.defaultPath()).storedMode() == expected, "the " + expected + " mode should be saved");
			checkSettingWidgets(context, expected);
			parkCursor(context);
			context.takeScreenshot("sprint-config-" + expected.name().toLowerCase(Locale.ROOT));

			SprintValues applied = context.computeOnClient(client -> SprintValues.copyOf(config.effective()));
			switch (expected) {
				case DISABLED -> check(applied.equals(SprintValues.DISABLED), "disabled mode should apply the disabled values");
				case ONECONFIG -> {
					check(applied.get(marker) == markerDefault && applied.sceneRules() == null,
							"OneConfig mode should apply OneConfig's settings, which have no scene rules, was " + applied);
					checkOneConfigPage(context);
				}
				case CUSTOM -> check(applied.get(marker) != markerDefault, "custom mode should apply the custom settings");
			}
		}

		context.runOnClient(client -> config.set(marker, markerDefault));
	}

	/**
	 * In custom mode, types sprint speeds into the box: values outside the slider's range, below zero, and zero are
	 * saved and shown on the slider, and text that is no number leaves the setting alone. Then steps the slider with the
	 * arrow keys, which move it by one percent, and drags it to its end; the box shows each value. Restores the
	 * default.
	 */
	private static void checkSprintSpeedWidgets(final ClientGameTestContext context, final SprintConfig config) {
		context.setScreen(() -> new SprintConfigScreen(null));
		// The option list positions its widgets while rendering, so let it render first.
		context.waitTicks(2);
		context.runOnClient(client -> scrollIntoView(client, sprintSpeedInput(client)));
		context.waitTicks(2);

		for (double percent : List.of(2500.0, -50.0, 0.0, 12.25)) {
			String typed = new SprintSpeed(percent).format();
			typeSprintSpeed(context, typed);
			checkSprintSpeed(context, config, percent, "typing " + typed);
		}
		typeSprintSpeed(context, "-");
		checkSprintSpeed(context, config, 12.25, "typing a lone minus sign");
		parkCursor(context);
		context.takeScreenshot("sprint-speed-invalid-input");

		typeSprintSpeed(context, "150");
		pressSliderKey(context, InputConstants.KEY_RETURN);
		pressSliderKey(context, InputConstants.KEY_RIGHT);
		checkSprintSpeed(context, config, 151, "the right arrow key on the slider");
		pressSliderKey(context, InputConstants.KEY_LEFT);
		pressSliderKey(context, InputConstants.KEY_LEFT);
		checkSprintSpeed(context, config, 149, "the left arrow key on the slider");
		pressSliderKey(context, InputConstants.KEY_RETURN);

		// Clicking the right end of the slider picks its highest value.
		double[] end = context.computeOnClient(client -> {
			AbstractWidget slider = sprintSpeedSlider(client);
			Window window = client.getWindow();
			double scale = window.getScreenWidth() / (double) window.getGuiScaledWidth();
			return new double[] {(slider.getX() + slider.getWidth() - 1) * scale,
					(slider.getY() + slider.getHeight() / 2.0) * scale};
		});
		context.getInput().setCursorPos(end[0], end[1]);
		context.getInput().pressMouse(InputConstants.MOUSE_BUTTON_LEFT);
		context.waitTick();
		checkSprintSpeed(context, config, SprintSpeed.SLIDER_MAX, "clicking the slider's end");
		parkCursor(context);
		context.takeScreenshot("sprint-speed-section");

		typeSprintSpeed(context, SprintSpeed.DEFAULT.format());
		checkSprintSpeed(context, config, SprintSpeed.DEFAULT_PERCENT, "typing the default");
		context.setScreen(() -> null);
	}

	/** Clicks the sprint speed box, clears it, and types {@code text}. */
	private static void typeSprintSpeed(final ClientGameTestContext context, final String text) {
		moveCursorTo(context, widget -> widget instanceof EditBox);
		context.getInput().pressMouse(InputConstants.MOUSE_BUTTON_LEFT);
		context.waitTick();
		context.runOnClient(client -> sprintSpeedInput(client).setValue(""));
		context.getInput().typeChars(text);
		context.waitTick();
	}

	/** Sends a key to the sprint speed slider; the return key lets the arrow keys change it, or stops them again. */
	private static void pressSliderKey(final ClientGameTestContext context, final int key) {
		context.runOnClient(client -> sprintSpeedSlider(client).keyPressed(new KeyEvent(key, 0, 0, false)));
		context.waitTick();
	}

	/** Checks that the setting, the slider's label, and the box all show {@code percent}. */
	private static void checkSprintSpeed(final ClientGameTestContext context, final SprintConfig config,
			final double percent, final String situation) {
		SprintSpeed expected = new SprintSpeed(percent);
		String[] shown = context.computeOnClient(client -> new String[] {
				config.sprintSpeed().format(),
				sprintSpeedSlider(client).getMessage().getString(),
				sprintSpeedInput(client).getValue()});
		LOGGER.info("Sprint speed after {}: setting {}, slider \"{}\", box \"{}\"", situation, shown[0], shown[1],
				shown[2]);
		check(config.sprintSpeed().equals(expected), situation + " should set the sprint speed to " + expected.format()
				+ "%, was " + shown[0]);
		check(shown[1].contains(expected.format() + "%"), situation + " should show " + expected.format()
				+ "% on the slider, which shows \"" + shown[1] + "\"");
		check(SprintConfig.load(SprintConfig.defaultPath()).sprintSpeed().equals(expected),
				situation + " should save the sprint speed");
	}

	private static AbstractWidget sprintSpeedSlider(final Minecraft client) {
		return widgets(client).stream().filter(widget -> widget instanceof AbstractSliderButton).findFirst()
				.orElseThrow(() -> new AssertionError("the sprint speed slider is missing"));
	}

	private static EditBox sprintSpeedInput(final Minecraft client) {
		return widgets(client).stream().filter(widget -> widget instanceof EditBox).map(EditBox.class::cast).findFirst()
				.orElseThrow(() -> new AssertionError("the sprint speed box is missing"));
	}

	/**
	 * Hovers every widget that has a tooltip, in every mode the screen can show, and checks that vanilla draws the
	 * whole tooltip inside the window. The tests run in an 854 x 480 window, the smallest the game allows, where the
	 * tall tooltip of a widget near the top, which vanilla then places above the widget, could run off the screen.
	 * Without OneConfig, a stored OneConfig mode shows the note that OneConfig is missing instead. Leaves custom mode
	 * selected.
	 */
	private static void checkTooltips(final ClientGameTestContext context, final SprintConfig config,
			final String language) {
		for (ConfigMode mode : ConfigMode.values()) {
			context.runOnClient(client -> config.setMode(mode));
			String shown = mode == ConfigMode.ONECONFIG && !OneConfigBridge.isAvailable()
					? "oneconfig-missing"
					: mode.name().toLowerCase(Locale.ROOT);
			context.setScreen(() -> new SprintConfigScreen(null));
			// The option list positions its widgets while rendering, so let it render first.
			context.waitTicks(2);
			int count = context.computeOnClient(client -> tooltipWidgets(client).size());
			check(count > 0, "the settings screen should have widgets with tooltips in " + shown + " mode");
			for (int index = 0; index < count; index++) {
				checkTooltip(context, index, language + "-" + shown);
			}
		}
		context.runOnClient(client -> config.setMode(ConfigMode.CUSTOM));
		parkCursor(context);
	}

	/**
	 * Hovers the widget with the real mouse and checks the tooltip that {@code GuiGraphicsExtractorMixin} records: it
	 * must have as many lines as the widget's own tooltip, so that it is not another widget's, and lie inside the
	 * screen. Keeps a screenshot of the mode's tooltip, the longest one.
	 */
	private static void checkTooltip(final ClientGameTestContext context, final int index, final String label) {
		// A list only positions the widgets of the rows it shows, so scroll the widget's row into view first.
		context.runOnClient(client -> scrollIntoView(client, tooltipWidgets(client).get(index)));
		context.waitTicks(2);
		double[] center = context.computeOnClient(client -> windowCenter(client, tooltipWidgets(client).get(index)));
		context.getInput().setCursorPos(center[0], center[1]);
		context.waitTick();
		TooltipRecorder.clear();
		TooltipRecorder.Frame frame = null;
		for (int tick = 0; frame == null && tick < TOOLTIP_TICKS; tick++) {
			context.waitTick();
			frame = TooltipRecorder.last();
		}
		String widget = context.computeOnClient(client -> tooltipWidgets(client).get(index).getMessage().getString());
		check(frame != null, "hovering \"" + widget + "\" (" + label + ") should show its tooltip");
		int lines = context.computeOnClient(client -> tooltip(tooltipWidgets(client).get(index)).toCharSequence(client).size());
		check(frame.lines() == lines, "the tooltip drawn while hovering \"" + widget + "\" (" + label + ") has "
				+ frame.lines() + " lines, but the widget's own tooltip has " + lines);
		LOGGER.info("Tooltip of \"{}\" ({}): {} lines at ({}, {})-({}, {}) on a {} x {} screen", widget, label,
				frame.lines(), frame.left(), frame.top(), frame.right(), frame.bottom(), frame.screenWidth(),
				frame.screenHeight());
		check(frame.fitsOnScreen(), "the tooltip of \"" + widget + "\" (" + label + ") runs off the screen: " + frame);

		boolean modeTooltip = context.computeOnClient(client -> tooltipWidgets(client).get(index) instanceof CycleButton<?> cycle
				&& cycle.getValue() instanceof ConfigMode);
		if (modeTooltip) {
			context.takeScreenshot("sprint-tooltip-" + label + "-mode");
		}
	}

	/** The widgets of the open screen that have a tooltip, in a stable order. */
	private static List<AbstractWidget> tooltipWidgets(final Minecraft client) {
		return widgets(client).stream().filter(widget -> tooltip(widget) != null).toList();
	}

	private static @Nullable Tooltip tooltip(final AbstractWidget widget) {
		return ((AbstractWidgetAccessor) widget).sprint$tooltip().get();
	}

	/** Scrolls the option list so that the row holding the widget is fully in view. */
	private static void scrollIntoView(final Minecraft client, final AbstractWidget widget) {
		for (AbstractWidget candidate : widgets(client)) {
			if (!(candidate instanceof ContainerObjectSelectionList<?> list)) {
				continue;
			}
			for (Object child : list.children()) {
				if (child instanceof ContainerObjectSelectionList.Entry<?> row && row.children().contains(widget)) {
					int top = row.getY();
					int bottom = top + row.getHeight();
					if (top < list.getY()) {
						list.setScrollAmount(list.scrollAmount() - (list.getY() - top));
					} else if (bottom > list.getBottom()) {
						list.setScrollAmount(list.scrollAmount() + (bottom - list.getBottom()));
					}
				}
			}
		}
	}

	/** The center of the widget, in the window coordinates the test input uses. */
	private static double[] windowCenter(final Minecraft client, final AbstractWidget widget) {
		Window window = client.getWindow();
		double scale = window.getScreenWidth() / (double) window.getGuiScaledWidth();
		return new double[] {(widget.getX() + widget.getWidth() / 2.0) * scale, (widget.getY() + widget.getHeight() / 2.0) * scale};
	}

	/** In OneConfig mode, the screen links to the mod's OneConfig page. */
	private static void checkOneConfigPage(final ClientGameTestContext context) {
		clickWidget(context, widget -> widget instanceof Button && hasKey(widget, SettingKeys.OPEN_ONECONFIG));
		context.waitFor(client -> client.gui.screen() != null && !(client.gui.screen() instanceof SprintConfigScreen));
		context.waitTicks(20);
		context.takeScreenshot("sprint-oneconfig-page");
		// The options are at the bottom of the page.
		double[] center = screenCenter(context);
		context.getInput().setCursorPos(center[0], center[1]);
		context.getInput().scroll(-SCROLL_TO_BOTTOM);
		context.waitTicks(20);
		context.takeScreenshot("sprint-oneconfig-page-bottom");
		String screen = context.computeOnClient(client -> client.gui.screen().getClass().getName());
		LOGGER.info("Open in OneConfig shows {}", screen);
		context.setScreen(() -> new SprintConfigScreen(null));
		// The option list positions its widgets while rendering, so let it render before clicking.
		context.waitTicks(2);
	}

	/**
	 * Shows the whole screen from top to bottom, with the multiplayer mode's tooltip and its warning at the bottom,
	 * then the server list screen.
	 */
	private static void screenshotAllOptions(final ClientGameTestContext context, final String language) {
		context.setScreen(() -> new SprintConfigScreen(null));
		parkCursor(context);
		context.takeScreenshot("sprint-config-" + language + "-top");
		double[] center = screenCenter(context);
		for (int page = 1; page <= MIDDLE_PAGES; page++) {
			context.getInput().setCursorPos(center[0], center[1]);
			context.getInput().scroll(-PAGE_SCROLL);
			parkCursor(context);
			context.takeScreenshot("sprint-config-" + language + "-middle-" + page);
		}
		context.getInput().setCursorPos(center[0], center[1]);
		context.getInput().scroll(-SCROLL_TO_BOTTOM);
		parkCursor(context);
		context.takeScreenshot("sprint-config-" + language + "-bottom");
		moveCursorTo(context, widget -> widget instanceof CycleButton<?> cycle && cycle.getValue() instanceof MultiplayerMode);
		context.waitTicks(2);
		context.takeScreenshot("sprint-config-" + language + "-multiplayer-warning");

		context.setScreen(() -> new ServerListScreen(new SprintConfigScreen(null), SprintClient.config()));
		parkCursor(context);
		context.takeScreenshot("sprint-server-list-" + language);
	}

	/** The center of the window, in the cursor coordinates the test input uses. */
	private static double[] screenCenter(final ClientGameTestContext context) {
		return context.computeOnClient(client -> {
			Window window = client.getWindow();
			return new double[] {window.getScreenWidth() / 2.0, window.getScreenHeight() / 2.0};
		});
	}

	private static void setLanguage(final ClientGameTestContext context, final String code) {
		CompletableFuture<Void> reload = context.computeOnClient(client -> {
			client.getLanguageManager().setSelected(code);
			client.options.languageCode = code;
			return client.reloadResourcePacks();
		});
		context.waitFor(client -> reload.isDone() && client.gui.overlay() == null);
	}

	/** Clicks the first widget of the open screen that matches, with the real mouse. */
	private static void clickWidget(final ClientGameTestContext context, final Predicate<AbstractWidget> matches) {
		moveCursorTo(context, matches);
		context.getInput().pressMouse(InputConstants.MOUSE_BUTTON_LEFT);
		context.waitTick();
	}

	/** Moves the cursor to the center of the first widget of the open screen that matches. */
	private static void moveCursorTo(final ClientGameTestContext context, final Predicate<AbstractWidget> matches) {
		double[] position = context.computeOnClient(client -> {
			AbstractWidget widget = widgets(client).stream()
					.filter(matches)
					.findFirst()
					.orElseThrow(() -> new AssertionError("widget not found"));
			Window window = client.getWindow();
			double scale = window.getScreenWidth() / (double) window.getGuiScaledWidth();
			return new double[] {(widget.getX() + widget.getWidth() / 2.0) * scale, (widget.getY() + widget.getHeight() / 2.0) * scale};
		});
		context.getInput().setCursorPos(position[0], position[1]);
	}

	/** Moves the cursor into a corner, so that no tooltip covers the screenshot. */
	private static void parkCursor(final ClientGameTestContext context) {
		context.getInput().setCursorPos(0, 0);
		context.waitTicks(2);
	}

	/**
	 * Checks that every widget that edits a setting is there, and that they can only be edited in custom mode.
	 * OneConfig mode has no defaults, reset rules, or multiplayer rules, so their widgets are left out there.
	 */
	private static void checkSettingWidgets(final ClientGameTestContext context, final ConfigMode mode) {
		int expected = Toggle.values().length + SPRINT_SPEED_WIDGETS
				+ (mode == ConfigMode.ONECONFIG ? 0 : SCENE_RULE_WIDGETS);
		boolean editable = mode == ConfigMode.CUSTOM;
		context.runOnClient(client -> {
			List<AbstractWidget> settings = widgets(client).stream()
					.filter(widget -> widget instanceof CycleButton<?> cycle
							&& (cycle.getValue() instanceof Boolean || cycle.getValue() instanceof MultiplayerMode)
							|| widget instanceof Button && hasKey(widget, SettingKeys.EDIT_SERVERS)
							|| widget instanceof AbstractSliderButton
							|| widget instanceof EditBox)
					.toList();
			check(settings.size() == expected, "expected " + expected + " setting widgets in " + mode + " mode, found "
					+ settings.size() + ": " + widgets(client).stream()
							.map(widget -> widget.getClass().getSimpleName() + "[" + widget.getMessage().getString() + "]")
							.toList());
			check(settings.stream().allMatch(widget -> widget.active == editable), "settings should "
					+ (editable ? "be editable" : "be greyed out") + " in " + mode + " mode");
		});
	}

	/** Whether the widget's message is the translation of {@code key}. */
	private static boolean hasKey(final AbstractWidget widget, final String key) {
		return widget.getMessage().getContents() instanceof TranslatableContents contents && contents.getKey().equals(key);
	}

	private static List<AbstractWidget> widgets(final Minecraft client) {
		Screen screen = Objects.requireNonNull(client.gui.screen(), "no screen is open");
		List<AbstractWidget> widgets = new ArrayList<>();
		collect(screen.children(), widgets);
		return widgets;
	}

	private static void collect(final List<? extends GuiEventListener> listeners, final List<AbstractWidget> widgets) {
		for (GuiEventListener listener : listeners) {
			if (listener instanceof AbstractWidget widget) {
				widgets.add(widget);
			}
			if (listener instanceof ContainerEventHandler container) {
				collect(container.children(), widgets);
			}
		}
	}
}
