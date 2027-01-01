package com.urntt.serverlist.serverinfo;

import net.minecraft.client.gui.GuiButton;
import net.minecraft.client.gui.GuiTextField;
import net.minecraft.client.multiplayer.ServerData;

/**
 * State that serverlist adds to {@link net.minecraft.client.gui.GuiScreenAddServer}, and what it needs of vanilla's.
 * Implemented by a mixin.
 */
public interface AddServerScreenExt {
	ServerData serverlist$serverData();

	GuiTextField serverlist$nameField();

	GuiTextField serverlist$addressField();

	/** Vanilla's "Server Resource Packs" button. */
	GuiButton serverlist$resourcePackButton();

	ServerInfoScreenState serverlist$state();
}
