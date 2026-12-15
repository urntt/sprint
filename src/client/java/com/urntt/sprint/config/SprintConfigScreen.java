package com.urntt.sprint.config;

import com.urntt.sprint.SprintClient;
import com.urntt.sprint.compat.OneConfigBridge;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.function.Consumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.components.AbstractWidget;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.CycleButton;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.gui.screens.options.OptionsSubScreen;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import org.jspecify.annotations.Nullable;

/**
 * The configuration screen, built from vanilla widgets. The mode button comes first. The settings below it can only
 * be edited in custom mode; otherwise they are greyed out and show the values that currently apply. OneConfig mode
 * has no defaults, reset rules, or multiplayer rules, so their sections are left out there.
 */
public final class SprintConfigScreen extends OptionsSubScreen {
	private static final Component MULTIPLAYER_WARNING = Component.translatable(SettingKeys.MULTIPLAYER_WARNING);
	/** Room for every value a {@code float} holds, written out with its sign and two decimal places. */
	private static final int MAX_SPRINT_SPEED_INPUT_LENGTH = 64;
	/** The colour of a typed sprint speed that is not a valid value, which leaves the setting unchanged. */
	private static final int INVALID_TEXT_COLOR = 0xFFFF5555;

	private final SprintConfig config = SprintClient.config();

	public SprintConfigScreen(final @Nullable Screen parent) {
		super(parent, Minecraft.getInstance().options, Component.translatable(SettingKeys.TITLE));
	}

	@Override
	protected void addOptions() {
		if (this.list == null) {
			return;
		}
		ConfigMode mode = this.config.effectiveMode();
		boolean editable = mode == ConfigMode.CUSTOM;
		SprintSettings shown = this.config.effective();

		this.list.addBig(this.createModeButton(mode));
		if (mode == ConfigMode.ONECONFIG) {
			this.list.addBig(Button.builder(Component.translatable(SettingKeys.OPEN_ONECONFIG),
					button -> OneConfigBridge.openOneConfig()).build());
		}

		this.addToggles(SettingKeys.SECTION_CURRENT, shown, editable, List.of(Toggle.ENABLED));
		this.addToggles(SettingKeys.SECTION_FEATURES, shown, editable, Toggle.FEATURES);
		this.addSprintSpeed(shown.sprintSpeed(), editable);

		SceneRules rules = shown.sceneRules();
		if (rules != null) {
			this.addSceneRules(rules, editable);
		}
	}

	/** Adds the defaults, the reset rules, and the multiplayer rules, which OneConfig mode does not have. */
	private void addSceneRules(final SceneRules rules, final boolean editable) {
		this.addGroup(SettingKeys.SECTION_DEFAULTS, List.of(
				toggle(SettingKeys.SINGLEPLAYER_DEFAULT, rules.singleplayerDefault(), editable,
						this.config::setSingleplayerDefault),
				toggle(SettingKeys.MULTIPLAYER_DEFAULT, rules.multiplayerDefault(), editable,
						this.config::setMultiplayerDefault)));
		this.addGroup(SettingKeys.SECTION_RESET, List.of(
				toggle(SettingKeys.RESET_ON_WORLD_EXIT, rules.resetOnWorldExit(), editable,
						this.config::setResetOnWorldExit),
				toggle(SettingKeys.RESET_ON_GAME_EXIT, rules.resetOnGameExit(), editable,
						this.config::setResetOnGameExit)));

		CycleButton<MultiplayerMode> multiplayerMode = CycleButton.builder(MultiplayerMode::label, rules.multiplayerMode())
				.withValues(List.of(MultiplayerMode.values()))
				.withTooltip(value -> Tooltip.create(
						CommonComponents.joinLines(value.description(), CommonComponents.EMPTY, MULTIPLAYER_WARNING)))
				.create(Component.translatable(SettingKeys.MULTIPLAYER_MODE),
						(button, value) -> this.config.setMultiplayerMode(value));
		multiplayerMode.active = editable;
		Button servers = Button.builder(Component.translatable(SettingKeys.EDIT_SERVERS),
						button -> this.minecraft.gui.setScreen(new ServerListScreen(this, this.config)))
				.tooltip(Tooltip.create(Component.translatable(SettingKeys.EDIT_SERVERS + SettingKeys.DESCRIPTION)))
				.build();
		servers.active = editable;
		this.addGroup(SettingKeys.SECTION_MULTIPLAYER, List.of(multiplayerMode, servers));
	}

	/**
	 * Adds the sprint speed: a slider for whole percentages within its range, and a box for typing any value, which
	 * may lie outside that range, be zero, or be negative. Each shows what the other sets.
	 */
	private void addSprintSpeed(final SprintSpeed speed, final boolean editable) {
		Component inputName = Component.translatable(SettingKeys.SPRINT_SPEED_INPUT);
		EditBox input = new EditBox(this.font, Button.DEFAULT_WIDTH, Button.DEFAULT_HEIGHT, inputName);
		SprintSpeedSlider slider = new SprintSpeedSlider(speed, value -> {
			this.config.setSprintSpeed(value);
			input.setValue(value.format());
		});
		slider.setTooltip(Tooltip.create(CommonComponents.joinLines(
				Component.translatable(SettingKeys.SPRINT_SPEED_VALUE + SettingKeys.DESCRIPTION),
				Component.translatable(SettingKeys.SPRINT_SPEED_SLIDER, SprintSpeed.SLIDER_MIN, SprintSpeed.SLIDER_MAX,
						SprintSpeed.SLIDER_STEP))));
		slider.active = editable;

		input.setMaxLength(MAX_SPRINT_SPEED_INPUT_LENGTH);
		input.setValue(speed.format());
		input.setHint(inputName);
		input.setTooltip(Tooltip.create(Component.translatable(SettingKeys.SPRINT_SPEED_INPUT + SettingKeys.DESCRIPTION)));
		input.setResponder(text -> {
			Optional<SprintSpeed> typed = SprintSpeed.parse(text);
			input.setTextColor(typed.isPresent() ? EditBox.DEFAULT_TEXT_COLOR : INVALID_TEXT_COLOR);
			// The slider writes its value into the box, which must not save that value a second time.
			typed.filter(value -> !value.equals(this.config.sprintSpeed())).ifPresent(value -> {
				this.config.setSprintSpeed(value);
				slider.show(value);
			});
		});
		input.active = editable;
		input.setEditable(editable);

		this.addGroup(SettingKeys.SECTION_SPRINT_SPEED, List.of(slider, input));
	}

	private CycleButton<ConfigMode> createModeButton(final ConfigMode mode) {
		List<ConfigMode> modes = OneConfigBridge.isAvailable()
				? List.of(ConfigMode.values())
				: List.of(ConfigMode.DISABLED, ConfigMode.CUSTOM);
		boolean oneConfigMissing = this.config.storedMode() == ConfigMode.ONECONFIG && !OneConfigBridge.isAvailable();
		return CycleButton.builder(ConfigMode::label, mode)
				.withValues(modes)
				.withTooltip(value -> Tooltip.create(oneConfigMissing && value == mode
						? Component.translatable(SettingKeys.ONECONFIG_MISSING)
						// OneConfig mode has no multiplayer rules, so it warns like the multiplayer mode does.
						: value == ConfigMode.ONECONFIG
								? CommonComponents.joinLines(value.description(), CommonComponents.EMPTY, MULTIPLAYER_WARNING)
								: value.description()))
				.create(Component.translatable(SettingKeys.MODE), (button, value) -> {
					this.config.setMode(value);
					// The settings below change their values and whether they can be edited, so start over.
					this.minecraft.gui.setScreen(new SprintConfigScreen(this.lastScreen));
				});
	}

	private void addToggles(final String headerKey, final SprintSettings shown, final boolean editable,
			final List<Toggle> toggles) {
		List<AbstractWidget> widgets = new ArrayList<>();
		for (Toggle toggle : toggles) {
			widgets.add(toggle(toggle.captionKey(), shown.get(toggle), editable, value -> this.config.set(toggle, value)));
		}
		this.addGroup(headerKey, widgets);
	}

	/** Adds a header and the widgets below it: one full-width widget, or two per row. */
	private void addGroup(final String headerKey, final List<AbstractWidget> widgets) {
		if (this.list == null) {
			return;
		}
		this.list.addHeader(Component.translatable(headerKey));
		if (widgets.size() == 1) {
			this.list.addBig(widgets.getFirst());
		} else {
			this.list.addSmall(widgets);
		}
	}

	private static CycleButton<Boolean> toggle(final String key, final boolean value, final boolean editable,
			final Consumer<Boolean> setter) {
		Tooltip tooltip = Tooltip.create(Component.translatable(key + SettingKeys.DESCRIPTION));
		CycleButton<Boolean> button = CycleButton.onOffBuilder(value)
				.withTooltip(ignored -> tooltip)
				.create(Component.translatable(key), (cycleButton, newValue) -> setter.accept(newValue));
		button.active = editable;
		return button;
	}

	/** Shows the screen on top of whatever screen is open. */
	public static void open(final Minecraft minecraft) {
		minecraft.gui.setScreen(new SprintConfigScreen(minecraft.gui.screen()));
	}
}
