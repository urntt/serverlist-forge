package com.urntt.serverlist.ui;

import com.urntt.serverlist.config.NumberRules;
import java.util.OptionalDouble;
import java.util.function.Consumer;
import java.util.function.DoubleFunction;

/**
 * A number setting: a slider for the usual numbers, and a text field to its right for any number its {@link NumberRules}
 * accept. While the number is outside of the slider's range, the slider's knob stays at the end and its label shows the
 * number. Text that is not accepted turns red, and the number from before the player started typing applies again.
 */
public final class NumberInput {
	/** Width of the text field where a row holds only one number; fits every whole number a setting accepts. */
	public static final int WIDE_FIELD = 70;
	/** Width of the text field where a row holds two numbers. */
	public static final int NARROW_FIELD = 44;
	/** Enough for every number in plain notation, so that none is cut off. */
	private static final int MAX_LENGTH = 400;
	private static final int GAP = 4;

	private final NumberRules rules;
	private final Consumer<NumberInput> responder;
	private final ListSlider slider;
	private final ListTextField field;
	/** The number that applies; empty if there has not been a valid one yet. */
	private OptionalDouble number;
	private OptionalDouble numberBeforeTyping;

	/**
	 * @param key        translation key of the caption
	 * @param tooltipKey translation key of the tooltip
	 * @param label      how the slider shows a number, after the caption
	 * @param text       the number as typed, which need not be valid
	 * @param responder  called whenever the text changes, by typing or with the slider
	 */
	public NumberInput(
			final int width, final int fieldWidth, final String key, final String tooltipKey, final NumberRules rules,
			final DoubleFunction<String> label, final String text, final Consumer<NumberInput> responder) {
		this.rules = rules;
		this.responder = responder;
		this.number = rules.parse(text);
		this.numberBeforeTyping = this.number;
		this.slider = new ListSlider(
				width - fieldWidth - GAP, key, tooltipKey, rules.sliderMin(), rules.sliderMax(), label, this::pick);
		this.field = new ListTextField(fieldWidth, MAX_LENGTH, "", text, typed -> rules.parse(typed).isPresent(),
				typed -> this.textChanged()) {
			/** The list takes the focus away on every click, also before it gives the focus to this field. */
			@Override
			public void unfocus() {
				super.unfocus();
				NumberInput.this.numberBeforeTyping = NumberInput.this.number;
			}
		}.tooltip(tooltipKey);
		this.slider.show(this.number);
	}

	/** Adds the slider and the text field to {@code row}. */
	public WidgetRowList.Row addTo(final WidgetRowList.Row row, final int x, final int y) {
		return row.add(this.slider, x, y).add(this.field, x + this.slider.width + GAP, y);
	}

	/** Greys both widgets out, or makes them usable again. */
	public NumberInput active(final boolean active) {
		this.slider.active(active);
		this.field.active(active);
		return this;
	}

	public ListSlider slider() {
		return this.slider;
	}

	/** The text as typed. */
	public String text() {
		return this.field.field().getText();
	}

	/** The number that applies: the typed one, or the one from before typing while the text is not accepted. */
	public OptionalDouble number() {
		return this.number;
	}

	/** The player moved the slider. Typing the number has the same effect. */
	private void pick(final int picked) {
		String text = NumberRules.format(picked);
		if (!this.text().equals(text)) {
			this.field.field().setText(text);
			this.textChanged();
		}
	}

	private void textChanged() {
		OptionalDouble typed = this.rules.parse(this.text());
		this.number = typed.isPresent() ? typed : this.numberBeforeTyping;
		this.slider.show(this.number);
		this.responder.accept(this);
	}
}
