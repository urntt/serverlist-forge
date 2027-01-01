package com.urntt.serverlist.config;

import com.urntt.serverlist.Texts;
import java.math.BigDecimal;
import java.util.OptionalDouble;
import java.util.regex.Pattern;

/**
 * Which numbers a setting accepts. Its slider only offers the whole numbers players usually want; every other accepted
 * number can be typed in. Immutable.
 */
public final class NumberRules {
	/** Plain decimal notation. {@link Double#parseDouble} also reads exponents, hexadecimal numbers and "NaN". */
	private static final Pattern NUMBER = Pattern.compile("[+-]?(\\d+\\.?\\d*|\\.\\d+)");

	private final int sliderMin;
	private final int sliderMax;
	private final boolean wholeOnly;
	private final boolean negative;

	/**
	 * @param sliderMin lowest number of the slider
	 * @param sliderMax highest number of the slider
	 * @param wholeOnly whether the setting is a count, which has no decimals and is stored as an {@code int}
	 * @param negative  whether negative numbers, which mean "without a limit", are accepted
	 */
	public NumberRules(final int sliderMin, final int sliderMax, final boolean wholeOnly, final boolean negative) {
		this.sliderMin = sliderMin;
		this.sliderMax = sliderMax;
		this.wholeOnly = wholeOnly;
		this.negative = negative;
	}

	public int sliderMin() {
		return this.sliderMin;
	}

	public int sliderMax() {
		return this.sliderMax;
	}

	public boolean accepts(final double number) {
		return !Double.isNaN(number) && !Double.isInfinite(number)
				&& (this.negative || number >= 0)
				&& (!this.wholeOnly || number == Math.rint(number) && Math.abs(number) <= Integer.MAX_VALUE);
	}

	/** Reads a typed number; empty if the text is not a number or the setting does not accept it. */
	public OptionalDouble parse(final String text) {
		String stripped = Texts.strip(text);
		if (!NUMBER.matcher(stripped).matches()) {
			return OptionalDouble.empty();
		}
		// Adding zero turns the negative zero of "-0" into zero.
		double number = Double.parseDouble(stripped) + 0.0;
		return this.accepts(number) ? OptionalDouble.of(number) : OptionalDouble.empty();
	}

	/** Writes a number the way players type it: without an exponent and without needless zeros. */
	public static String format(final double number) {
		return new BigDecimal(Double.toString(number)).stripTrailingZeros().toPlainString();
	}
}
