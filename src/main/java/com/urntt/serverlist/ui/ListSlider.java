package com.urntt.serverlist.ui;

import com.urntt.serverlist.Texts;
import java.util.function.IntConsumer;
import java.util.function.IntFunction;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.resources.I18n;

/**
 * A slider for whole numbers that looks and works like the ones in vanilla's options, which are tied to vanilla's own
 * settings.
 */
public final class ListSlider extends ListButton {
	private static final int KNOB_WIDTH = 8;
	/** Position of vanilla's button texture in {@code widgets.png}, whose left and right edges make up the knob. */
	private static final int KNOB_TEXTURE_Y = 66;
	private static final int KNOB_RIGHT_TEXTURE_X = 196;

	private final String key;
	private final String tooltipKey;
	private final int min;
	private final int max;
	private final IntFunction<String> valueLabel;
	private final IntConsumer setter;
	private int value;
	private boolean dragging;

	/**
	 * @param key        translation key of the caption
	 * @param tooltipKey translation key of the tooltip
	 * @param valueLabel the text shown after the caption for a value
	 * @param setter     receives every new value while the player drags the slider
	 */
	public ListSlider(
			final int width, final String key, final String tooltipKey, final int min, final int max, final int value,
			final IntFunction<String> valueLabel, final IntConsumer setter) {
		super(width);
		this.key = key;
		this.tooltipKey = tooltipKey;
		this.min = min;
		this.max = max;
		this.value = value;
		this.valueLabel = valueLabel;
		this.setter = setter;
	}

	/** The value the slider shows. */
	public int value() {
		return this.value;
	}

	@Override
	protected String label() {
		return Texts.caption(I18n.format(this.key), this.valueLabel.apply(this.value));
	}

	@Override
	protected String tooltipKey() {
		return this.tooltipKey;
	}

	/** Moves the knob under the mouse; {@link #draw} has the mouse position while the player drags it further. */
	@Override
	protected void press() {
		this.dragging = true;
	}

	@Override
	public boolean mousePressed(final Minecraft minecraft, final int mouseX, final int mouseY, final int mouseButton) {
		if (!super.mousePressed(minecraft, mouseX, mouseY, mouseButton)) {
			return false;
		}
		this.setFromMouse(mouseX);
		return true;
	}

	@Override
	public void mouseReleased(final int mouseX, final int mouseY) {
		this.dragging = false;
	}

	/** Always the texture of a disabled button, which vanilla's sliders use as their track. */
	@Override
	protected int getHoverState(final boolean mouseOver) {
		return 0;
	}

	/** Called by vanilla while it draws the button, between its background and its text. */
	@Override
	protected void mouseDragged(final Minecraft minecraft, final int mouseX, final int mouseY) {
		if (this.dragging) {
			this.setFromMouse(mouseX);
			this.displayString = this.label();
		}
		minecraft.getTextureManager().bindTexture(buttonTextures);
		GlStateManager.color(1.0F, 1.0F, 1.0F, 1.0F);
		int half = KNOB_WIDTH / 2;
		int knobX = this.xPosition + (this.width - KNOB_WIDTH) * (this.value - this.min) / (this.max - this.min);
		this.drawTexturedModalRect(knobX, this.yPosition, 0, KNOB_TEXTURE_Y, half, this.height);
		this.drawTexturedModalRect(knobX + half, this.yPosition, KNOB_RIGHT_TEXTURE_X, KNOB_TEXTURE_Y, half, this.height);
	}

	private void setFromMouse(final int mouseX) {
		float position = (float) (mouseX - this.xPosition - KNOB_WIDTH / 2) / (this.width - KNOB_WIDTH);
		int newValue = this.min + Math.round(Math.max(0.0F, Math.min(1.0F, position)) * (this.max - this.min));
		if (newValue != this.value) {
			this.value = newValue;
			this.setter.accept(newValue);
		}
	}
}
