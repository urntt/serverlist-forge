package com.urntt.serverlist.reconnect;

/**
 * State that serverlist adds to {@link net.minecraft.client.gui.GuiDisconnected}. Implemented by a mixin.
 */
public interface DisconnectedScreenExt {
	/** The Reconnect button and countdown, or {@code null} if the screen has none. */
	ReconnectControls serverlist$reconnectControls();

	/** Called every client tick while the screen is open. */
	void serverlist$tick();
}
