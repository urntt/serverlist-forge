package com.urntt.serverlist.ui;

import java.util.function.Consumer;
import java.util.function.Predicate;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiTextField;

/**
 * A vanilla text field in a {@link WidgetRowList}, with a grey hint while it is empty and red text while its value is
 * invalid.
 */
public class ListTextField implements RowWidget {
	private static final int HEIGHT = 20;
	/** {@link GuiTextField}'s default text color. */
	private static final int TEXT_COLOR = 0xE0E0E0;
	private static final int INVALID_TEXT_COLOR = 0xFF5555;

	private final GuiTextField field;
	private final String hint;
	private final Predicate<String> isValid;
	private final Consumer<String> setter;
	private String tooltipKey;
	private boolean active = true;
	private boolean hovered;

	/**
	 * @param hint    the text shown while the field is empty
	 * @param isValid whether a text can be saved
	 * @param setter  receives the text after every change
	 */
	public ListTextField(
			final int width, final int maxLength, final String hint, final String text, final Predicate<String> isValid,
			final Consumer<String> setter) {
		this.hint = hint;
		this.isValid = isValid;
		this.setter = setter;
		// GuiTextField draws its border one pixel outside of its bounds.
		this.field = new GuiTextField(0, Minecraft.getMinecraft().fontRendererObj, 0, 0, width - 2, HEIGHT - 2);
		this.field.setMaxStringLength(maxLength);
		this.field.setText(text);
	}

	/** Shows the translation of {@code key} while the mouse is over the field, and returns the field. */
	public ListTextField tooltip(final String key) {
		this.tooltipKey = key;
		return this;
	}

	/** Greys the field out, or makes it usable again, and returns it. */
	public ListTextField active(final boolean active) {
		this.active = active;
		this.field.setEnabled(active);
		return this;
	}

	/** Vanilla's text field, so that screens and tests can focus it and read its text. */
	public GuiTextField field() {
		return this.field;
	}

	@Override
	public void moveTo(final int x, final int y) {
		this.field.xPosition = x + 1;
		this.field.yPosition = y + 1;
	}

	@Override
	public void draw(final Minecraft minecraft, final int mouseX, final int mouseY) {
		this.field.setTextColor(this.isValid.test(this.field.getText()) ? TEXT_COLOR : INVALID_TEXT_COLOR);
		this.field.drawTextBox();
		FieldHint.draw(this.field, minecraft.fontRendererObj, this.hint);
		this.hovered = mouseX >= this.field.xPosition && mouseX < this.field.xPosition + this.field.width
				&& mouseY >= this.field.yPosition && mouseY < this.field.yPosition + this.field.height;
	}

	@Override
	public boolean mousePressed(final Minecraft minecraft, final int mouseX, final int mouseY, final int mouseButton) {
		if (this.active) {
			this.field.mouseClicked(mouseX, mouseY, mouseButton);
		}
		return this.field.isFocused();
	}

	@Override
	public void keyTyped(final char typedChar, final int keyCode) {
		if (this.field.isFocused()) {
			this.field.textboxKeyTyped(typedChar, keyCode);
			this.setter.accept(this.field.getText());
		}
	}

	@Override
	public void tick() {
		this.field.updateCursorCounter();
	}

	@Override
	public void unfocus() {
		this.field.setFocused(false);
	}

	@Override
	public String hoveredTooltipKey() {
		return this.hovered ? this.tooltipKey : null;
	}
}
