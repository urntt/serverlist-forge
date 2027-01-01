package com.urntt.serverlist.api;

import net.minecraft.client.gui.GuiButton;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.multiplayer.ServerData;

/**
 * What a {@link ServerInfoScreenExtension} can do on the Add Server or Edit Server screen.
 *
 * <p>Rows are placed below the vanilla "Server Resource Packs" button, in the order they are added, and above the Done
 * and Cancel buttons, which sit side by side at the bottom of the screen. serverlist sets the position, the width and
 * the id of the buttons; they should be 20 pixels high like vanilla's. When the rows do not fit on the screen, the area
 * scrolls.
 */
public interface ServerInfoScreenContext {
	/** Width of a button that fills a row on its own. */
	int FULL_WIDTH = 200;

	/** Width of each of two buttons that share a row. */
	int HALF_WIDTH = 98;

	/**
	 * The screen being set up.
	 */
	GuiScreen screen();

	/**
	 * The server being edited. When the player edits a server, this is vanilla's working copy, whose name, address,
	 * resource pack choice and icon are copied into the saved server list when the player presses Done; it is discarded
	 * on Cancel.
	 */
	ServerData serverData();

	/**
	 * Adds a row holding one button, resized to {@link #FULL_WIDTH}.
	 *
	 * @param onPress runs when the player presses the button
	 * @return {@code button}
	 */
	<T extends GuiButton> T addRow(T button, Runnable onPress);

	/**
	 * Adds a row holding two buttons side by side, each resized to {@link #HALF_WIDTH}.
	 *
	 * @param onLeftPress  runs when the player presses {@code left}
	 * @param onRightPress runs when the player presses {@code right}
	 */
	void addRow(GuiButton left, Runnable onLeftPress, GuiButton right, Runnable onRightPress);

	/**
	 * Registers an action that runs when the player presses Done, after vanilla has copied the name and address fields
	 * into {@link #serverData()} and before the server list saves it. Use it to commit state kept outside
	 * {@link ServerData}. Nothing runs when the player cancels.
	 */
	void onSave(Runnable action);
}
