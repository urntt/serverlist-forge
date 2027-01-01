package com.urntt.serverlist.ui;

import net.minecraft.client.gui.FontRenderer;
import net.minecraft.client.gui.GuiTextField;

/**
 * Draws the grey hint of an empty text field, which 1.8.9's text fields do not have.
 */
public final class FieldHint {
	private static final int COLOR = 0x808080;
	/** Horizontal distance from the edge of a text field to its text. */
	private static final int TEXT_OFFSET = 4;

	private FieldHint() {
	}

	/** Draws {@code hint} in {@code field} if the field is empty and not focused. */
	public static void draw(final GuiTextField field, final FontRenderer font, final String hint) {
		if (field.getText().isEmpty() && !field.isFocused()) {
			font.drawStringWithShadow(font.trimStringToWidth(hint, field.getWidth()), field.xPosition + TEXT_OFFSET,
					field.yPosition + (field.height - 8) / 2, COLOR);
		}
	}
}
