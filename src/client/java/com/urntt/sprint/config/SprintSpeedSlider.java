package com.urntt.sprint.config;

import java.util.Optional;
import java.util.function.Consumer;
import net.minecraft.client.Options;
import net.minecraft.client.gui.components.AbstractSliderButton;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;

/**
 * The sprint speed slider. Dragging it picks a whole percentage within the slider's range, and the arrow keys move it
 * by one step, as vanilla's option sliders do. Its label shows the stored value, which may lie outside the slider's
 * range when it was typed: a vanilla option slider labels its position instead, so 2500% would read 1000%.
 */
final class SprintSpeedSlider extends AbstractSliderButton {
	private final Consumer<SprintSpeed> onChange;
	private SprintSpeed speed;

	/**
	 * @param speed    the value to show
	 * @param onChange called with each value the player picks with the slider
	 */
	SprintSpeedSlider(final SprintSpeed speed, final Consumer<SprintSpeed> onChange) {
		super(0, 0, Button.DEFAULT_WIDTH, Button.DEFAULT_HEIGHT, CommonComponents.EMPTY, speed.toSlider());
		this.speed = speed;
		this.onChange = onChange;
		this.updateMessage();
	}

	/** The label of the slider for {@code speed}, for example "Sprint Speed: 150%". */
	static Component label(final SprintSpeed speed) {
		return Options.genericValueLabel(Component.translatable(SettingKeys.SPRINT_SPEED_VALUE),
				Component.translatable(SettingKeys.SPRINT_SPEED_PERCENT, speed.format()));
	}

	/** Shows a value set elsewhere, typed into the box next to the slider, without reporting it back. */
	void show(final SprintSpeed speed) {
		this.speed = speed;
		this.value = speed.toSlider();
		this.updateMessage();
	}

	@Override
	protected void updateMessage() {
		this.setMessage(label(this.speed));
	}

	@Override
	protected void applyValue() {
		// Several positions round to the same step, so only a new step is reported (and saved).
		SprintSpeed picked = SprintSpeed.fromSlider(this.value);
		if (!picked.equals(this.speed)) {
			this.speed = picked;
			this.onChange.accept(picked);
		}
	}

	@Override
	public boolean keyPressed(final KeyEvent event) {
		boolean left = event.isLeft();
		if (this.canChangeValue && (left || event.isRight())) {
			Optional<SprintSpeed> step = left ? this.speed.previous() : this.speed.next();
			step.ifPresent(value -> {
				this.show(value);
				this.onChange.accept(value);
			});
			return true;
		}
		return super.keyPressed(event);
	}
}
