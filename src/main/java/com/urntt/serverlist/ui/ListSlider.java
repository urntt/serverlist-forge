package com.urntt.serverlist.ui;

import com.urntt.serverlist.Texts;
import java.util.OptionalDouble;
import java.util.function.DoubleFunction;
import java.util.function.IntConsumer;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.GlStateManager;
import net.minecraft.client.resources.I18n;

/**
 * A slider for whole numbers that looks and works like the ones in vanilla's options, which are tied to vanilla's own
 * settings. It can also show a number between or outside of those it offers.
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
	private final DoubleFunction<String> valueLabel;
	private final IntConsumer setter;
	private OptionalDouble value = OptionalDouble.empty();
	private boolean dragging;

	/**
	 * @param key        translation key of the caption
	 * @param tooltipKey translation key of the tooltip
	 * @param valueLabel the text shown after the caption for a value
	 * @param setter     receives the value under the mouse while the player drags the slider, and has to {@link #show} it
	 */
	public ListSlider(
			final int width, final String key, final String tooltipKey, final int min, final int max,
			final DoubleFunction<String> valueLabel, final IntConsumer setter) {
		super(width);
		this.key = key;
		this.tooltipKey = tooltipKey;
		this.min = min;
		this.max = max;
		this.valueLabel = valueLabel;
		this.setter = setter;
	}

	/** Shows a number, with the knob at the closest place. Without a number, the caption stands alone. */
	public void show(final OptionalDouble number) {
		this.value = number;
	}

	@Override
	protected String label() {
		String caption = I18n.format(this.key);
		return this.value.isPresent() ? Texts.caption(caption, this.valueLabel.apply(this.value.getAsDouble())) : caption;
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
		double position = clampPosition((this.value.orElse(this.min) - this.min) / (this.max - this.min));
		int knobX = this.xPosition + (int) ((this.width - KNOB_WIDTH) * position);
		this.drawTexturedModalRect(knobX, this.yPosition, 0, KNOB_TEXTURE_Y, half, this.height);
		this.drawTexturedModalRect(knobX + half, this.yPosition, KNOB_RIGHT_TEXTURE_X, KNOB_TEXTURE_Y, half, this.height);
	}

	private void setFromMouse(final int mouseX) {
		double position = clampPosition((double) (mouseX - this.xPosition - KNOB_WIDTH / 2) / (this.width - KNOB_WIDTH));
		this.setter.accept(this.min + (int) Math.round(position * (this.max - this.min)));
	}

	/** Positions of the knob go from 0 at the left end to 1 at the right end. */
	private static double clampPosition(final double position) {
		return Math.max(0.0, Math.min(1.0, position));
	}
}
