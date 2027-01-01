package com.urntt.serverlist.serverinfo;

import com.urntt.serverlist.api.ServerInfoScreenContext;
import java.util.List;
import net.minecraft.client.gui.GuiButton;

/**
 * One row of the Add/Edit Server screen's option area: one button, or two next to each other. Buttons keep their width.
 */
final class ServerInfoRow {
	/** Gap between the two buttons of a row that holds two. */
	private static final int PAIR_SPACING = ServerInfoScreenContext.FULL_WIDTH - 2 * ServerInfoScreenContext.HALF_WIDTH;

	private final List<GuiButton> buttons;

	/** @param buttons the buttons from left to right: one or two */
	ServerInfoRow(final List<GuiButton> buttons) {
		this.buttons = buttons;
	}

	List<GuiButton> buttons() {
		return this.buttons;
	}

	int height() {
		return this.buttons.stream().mapToInt(button -> button.height).max().orElse(0);
	}

	/** Moves the buttons to the middle of the screen. */
	void place(final int centerX, final int y) {
		int width = this.buttons.stream().mapToInt(button -> button.width).sum() + PAIR_SPACING * (this.buttons.size() - 1);
		int x = centerX - width / 2;
		for (GuiButton button : this.buttons) {
			button.xPosition = x;
			button.yPosition = y;
			x += button.width + PAIR_SPACING;
		}
	}
}
