package com.urntt.sprint.config;

import java.math.BigDecimal;
import java.math.RoundingMode;
import java.util.Optional;
import java.util.regex.Pattern;

/**
 * The sprint speed and its rules, shared by the mod's own settings and the OneConfig settings. The speed is a
 * percentage of vanilla sprinting: 100 is vanilla, 200 sprints twice as fast, 0 stands still, and a negative value
 * moves against the movement input. The slider covers {@link #SLIDER_MIN} to {@link #SLIDER_MAX}; typed values may lie
 * outside it. Every value is rounded to {@link #DECIMALS} decimal places, and its magnitude may be at most
 * {@link #LIMIT}.
 *
 * @param percent the sprint speed in percent of vanilla sprinting
 */
public record SprintSpeed(double percent) {
	public static final double DEFAULT_PERCENT = 100.0;
	/** The lowest value of the slider, in percent. */
	public static final int SLIDER_MIN = 1;
	/** The highest value of the slider, in percent. */
	public static final int SLIDER_MAX = 1000;
	/** The step of the slider and its arrow keys, in percent. */
	public static final int SLIDER_STEP = 1;
	/** Decimal places kept of a value, so that 12.345 is stored as 12.35. */
	public static final int DECIMALS = 2;
	/**
	 * The largest magnitude of a value, the largest {@code float}, because the game computes movement in floats and
	 * OneConfig stores floats.
	 */
	public static final float LIMIT = Float.MAX_VALUE;

	public static final SprintSpeed DEFAULT = new SprintSpeed(DEFAULT_PERCENT);

	/** Plain decimal numbers: an optional minus sign, digits, and an optional decimal point. No exponent. */
	private static final Pattern NUMBER = Pattern.compile("-?(\\d+\\.?\\d*|\\.\\d+)");
	private static final BigDecimal DECIMAL_LIMIT = new BigDecimal(LIMIT);
	private static final double PERCENT = 100.0;

	/** Rounds {@code percent}; a value that is not a finite number within the {@code float} range becomes the default. */
	public SprintSpeed {
		percent = isAllowed(percent) ? round(percent) : DEFAULT_PERCENT;
	}

	/** The factor that vanilla sprinting's horizontal movement is multiplied by. */
	public double factor() {
		return this.percent / PERCENT;
	}

	/** The value without trailing zeros or an exponent, for example {@code 150}, {@code 12.5} or {@code -20}. */
	public String format() {
		return BigDecimal.valueOf(this.percent).stripTrailingZeros().toPlainString();
	}

	/**
	 * Parses a typed value in percent. It must be a plain decimal number, without an exponent, within the {@code float}
	 * range; it may be negative, zero, or outside the slider's range.
	 */
	public static Optional<SprintSpeed> parse(final String text) {
		String trimmed = text.trim();
		if (!NUMBER.matcher(trimmed).matches()) {
			return Optional.empty();
		}
		BigDecimal value = new BigDecimal(trimmed);
		if (value.abs().compareTo(DECIMAL_LIMIT) > 0) {
			return Optional.empty();
		}
		return Optional.of(new SprintSpeed(value.doubleValue()));
	}

	/** The position of the value on the slider, from 0 to 1. Values outside the slider's range sit at its ends. */
	public double toSlider() {
		double position = (this.percent - SLIDER_MIN) / (SLIDER_MAX - SLIDER_MIN);
		return Math.clamp(position, 0.0, 1.0);
	}

	/** The value at a slider position from 0 to 1, a whole step within the slider's range. */
	public static SprintSpeed fromSlider(final double position) {
		double steps = Math.round(Math.clamp(position, 0.0, 1.0) * (SLIDER_MAX - SLIDER_MIN) / SLIDER_STEP);
		return new SprintSpeed(SLIDER_MIN + steps * SLIDER_STEP);
	}

	/**
	 * The value one step higher on the slider: the next whole step, or the slider's lowest value from below its range.
	 * Empty at or above the slider's highest value.
	 */
	public Optional<SprintSpeed> next() {
		if (this.percent >= SLIDER_MAX) {
			return Optional.empty();
		}
		if (this.percent < SLIDER_MIN) {
			return Optional.of(new SprintSpeed(SLIDER_MIN));
		}
		double step = Math.floor((this.percent - SLIDER_MIN) / SLIDER_STEP) + 1;
		return Optional.of(new SprintSpeed(Math.min(SLIDER_MAX, SLIDER_MIN + step * SLIDER_STEP)));
	}

	/**
	 * The value one step lower on the slider: the previous whole step, or the slider's highest value from above its
	 * range. Empty at or below the slider's lowest value.
	 */
	public Optional<SprintSpeed> previous() {
		if (this.percent <= SLIDER_MIN) {
			return Optional.empty();
		}
		if (this.percent > SLIDER_MAX) {
			return Optional.of(new SprintSpeed(SLIDER_MAX));
		}
		double step = Math.ceil((this.percent - SLIDER_MIN) / SLIDER_STEP) - 1;
		return Optional.of(new SprintSpeed(Math.max(SLIDER_MIN, SLIDER_MIN + step * SLIDER_STEP)));
	}

	private static boolean isAllowed(final double percent) {
		return Double.isFinite(percent) && Math.abs(percent) <= LIMIT;
	}

	private static double round(final double percent) {
		// BigDecimal, because scaling by 10^DECIMALS would overflow a long for large values.
		return BigDecimal.valueOf(percent).setScale(DECIMALS, RoundingMode.HALF_UP).doubleValue();
	}
}
