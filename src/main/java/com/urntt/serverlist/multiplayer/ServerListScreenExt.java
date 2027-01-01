package com.urntt.serverlist.multiplayer;

import net.minecraft.client.gui.GuiTextField;

/**
 * State that serverlist adds to {@link net.minecraft.client.gui.GuiMultiplayer}. Implemented by a mixin.
 */
public interface ServerListScreenExt {
	/** The search box, or {@code null} when the search box is disabled. */
	GuiTextField serverlist$searchBox();

	/** The drag-and-drop state of this screen instance. */
	ServerDragHandler serverlist$dragHandler();
}
