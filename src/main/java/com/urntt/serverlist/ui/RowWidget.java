package com.urntt.serverlist.ui;

import net.minecraft.client.Minecraft;

/**
 * Something a {@link WidgetRowList.Row} shows at a fixed offset. Mouse positions are screen coordinates.
 */
public interface RowWidget {
	/** Moves the widget. Called before the widget is drawn or receives input. */
	void moveTo(int x, int y);

	/** Draws the widget. The mouse position is far off the screen while the mouse is outside the list. */
	void draw(Minecraft minecraft, int mouseX, int mouseY);

	/**
	 * Handles a mouse press anywhere on the row.
	 *
	 * @return whether the widget reacted
	 */
	default boolean mousePressed(final Minecraft minecraft, final int mouseX, final int mouseY, final int mouseButton) {
		return false;
	}

	default void mouseReleased(final int mouseX, final int mouseY) {
	}

	default void keyTyped(final char typedChar, final int keyCode) {
	}

	default void tick() {
	}

	/** Takes the keyboard focus away from the widget. */
	default void unfocus() {
	}

	/** Translation key of the tooltip for the mouse position last drawn, or {@code null} for none. */
	default String hoveredTooltipKey() {
		return null;
	}
}
