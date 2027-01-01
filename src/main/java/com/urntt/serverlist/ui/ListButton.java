package com.urntt.serverlist.ui;

import com.urntt.serverlist.Texts;
import java.util.Arrays;
import java.util.List;
import java.util.function.Consumer;
import java.util.function.Function;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiButton;
import net.minecraft.client.resources.I18n;

/**
 * A vanilla button in a {@link WidgetRowList} that knows its label, its tooltip and what it does.
 */
public abstract class ListButton extends GuiButton implements RowWidget {
	private static final int HEIGHT = 20;

	protected ListButton(final int width) {
		super(0, 0, 0, width, HEIGHT, "");
	}

	/** The text to show now. */
	protected abstract String label();

	/** Translation key of the tooltip to show now, or {@code null} for none. */
	protected abstract String tooltipKey();

	protected abstract void press();

	/** A button that runs {@code action}, labelled with the translation of {@code key}. */
	public static ListButton action(final int width, final String key, final String tooltipKey, final Runnable action) {
		return labelled(width, I18n.format(key), tooltipKey, action);
	}

	/** Like {@link #action}, with a label that is no translation key, such as a symbol. */
	public static ListButton labelled(final int width, final String label, final String tooltipKey, final Runnable action) {
		return new ListButton(width) {
			@Override
			protected String label() {
				return label;
			}

			@Override
			protected String tooltipKey() {
				return tooltipKey;
			}

			@Override
			protected void press() {
				action.run();
			}
		};
	}

	/** An on/off button. */
	public static ListButton toggle(
			final int width, final String key, final String tooltipKey, final boolean value, final Consumer<Boolean> setter) {
		return cycle(width, I18n.format(key), Arrays.asList(true, false), value, Texts::onOff, ignored -> tooltipKey, setter);
	}

	/** A button that cycles through {@code values} and passes the new value to {@code setter}. */
	public static <T> ListButton cycle(
			final int width, final String caption, final List<T> values, final T initialValue, final Function<T, String> label,
			final Function<T, String> tooltipKey, final Consumer<T> setter) {
		return cycle(width, values, initialValue, value -> Texts.caption(caption, label.apply(value)), tooltipKey, setter);
	}

	/** Like {@link #cycle(int, String, List, Object, Function, Function, Consumer)}, but shows only the value. */
	public static <T> ListButton cycle(
			final int width, final List<T> values, final T initialValue, final Function<T, String> label,
			final Function<T, String> tooltipKey, final Consumer<T> setter) {
		return new ListButton(width) {
			private T value = initialValue;

			@Override
			protected String label() {
				return label.apply(this.value);
			}

			@Override
			protected String tooltipKey() {
				return tooltipKey.apply(this.value);
			}

			@Override
			protected void press() {
				this.value = values.get((values.indexOf(this.value) + 1) % values.size());
				setter.accept(this.value);
			}
		};
	}

	/** Enables or disables the button and returns it. */
	public ListButton active(final boolean active) {
		this.enabled = active;
		return this;
	}

	@Override
	public void moveTo(final int x, final int y) {
		this.xPosition = x;
		this.yPosition = y;
	}

	@Override
	public void draw(final Minecraft minecraft, final int mouseX, final int mouseY) {
		this.displayString = this.label();
		this.drawButton(minecraft, mouseX, mouseY);
	}

	@Override
	public boolean mousePressed(final Minecraft minecraft, final int mouseX, final int mouseY, final int mouseButton) {
		// Vanilla's buttons only react to the left mouse button, and a disabled one never reports a press.
		if (mouseButton != 0 || !this.mousePressed(minecraft, mouseX, mouseY)) {
			return false;
		}
		this.playPressSound(minecraft.getSoundHandler());
		this.press();
		return true;
	}

	@Override
	public String hoveredTooltipKey() {
		return this.isMouseOver() ? this.tooltipKey() : null;
	}
}
