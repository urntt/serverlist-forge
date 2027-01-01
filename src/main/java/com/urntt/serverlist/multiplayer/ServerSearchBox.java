package com.urntt.serverlist.multiplayer;

import com.urntt.serverlist.ui.FieldHint;
import net.minecraft.client.gui.FontRenderer;
import net.minecraft.client.gui.GuiMultiplayer;
import net.minecraft.client.gui.GuiTextField;
import net.minecraft.client.resources.I18n;

/**
 * The search box shown above the server list's buttons.
 */
public final class ServerSearchBox {
	public static final String HINT_KEY = "serverlist.search.hint";
	/** Width of the top row of buttons: three 100-pixel buttons with 4 pixels between them. */
	private static final int WIDTH = 308;
	private static final int HEIGHT = 20;
	/** Distance between the bottom of the screen and the top row of buttons. */
	private static final int BUTTONS_HEIGHT = 52;
	private static final int ROW_SPACING = 4;
	/** Height that the search box takes from the server list. */
	public static final int ROW_HEIGHT = HEIGHT + ROW_SPACING;

	private ServerSearchBox() {
	}

	public static GuiTextField create(final FontRenderer font) {
		// GuiTextField draws its border one pixel outside of its bounds.
		return new GuiTextField(0, font, 0, 0, WIDTH - 2, HEIGHT - 2);
	}

	/** Moves the search box to its place on a screen that was shown or resized. */
	public static void place(final GuiTextField box, final GuiMultiplayer screen) {
		box.xPosition = screen.width / 2 - WIDTH / 2 + 1;
		box.yPosition = screen.height - BUTTONS_HEIGHT - ROW_HEIGHT + 1;
	}

	public static void draw(final GuiTextField box, final FontRenderer font) {
		box.drawTextBox();
		FieldHint.draw(box, font, I18n.format(HINT_KEY));
	}
}
