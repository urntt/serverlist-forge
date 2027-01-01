package com.urntt.serverlist.pause;

import java.util.List;
import net.minecraft.client.gui.GuiButton;
import net.minecraft.client.resources.I18n;

/**
 * The pause menu button that opens the server list. It shares the row of vanilla's "Open to LAN" button, which becomes
 * half as wide, so the pause menu looks like vanilla's with its other pairs of buttons and nothing else moves. It uses
 * vanilla's "Multiplayer" text.
 */
public final class PauseMenuButton extends GuiButton {
	public static final String LABEL_KEY = "menu.multiplayer";
	/** An id that no other button of the pause menu should have. */
	private static final int BUTTON_ID = 0x5E00;
	/** Vanilla's id of the "Open to LAN" button, and its width. */
	static final int LAN_BUTTON_ID = 7;
	static final int FULL_WIDTH = 200;
	/** Vanilla's width of two buttons in one row. */
	private static final int HALF_WIDTH = 98;

	private PauseMenuButton(final GuiButton lan) {
		super(BUTTON_ID, lan.xPosition + FULL_WIDTH - HALF_WIDTH, lan.yPosition, HALF_WIDTH, lan.height, I18n.format(LABEL_KEY));
	}

	/**
	 * Puts the button into the right half of the "Open to LAN" button.
	 *
	 * @param buttons the pause menu's buttons, including those of other mods
	 * @return the button, or {@code null} if another mod has removed the "Open to LAN" button or uses its space already
	 */
	public static PauseMenuButton addTo(final List<GuiButton> buttons) {
		GuiButton lan = buttons.stream().filter(button -> button.id == LAN_BUTTON_ID).findFirst().orElse(null);
		if (lan == null || lan.width != FULL_WIDTH) {
			return null;
		}
		PauseMenuButton added = new PauseMenuButton(lan);
		lan.width = HALF_WIDTH;
		buttons.add(added);
		return added;
	}
}
