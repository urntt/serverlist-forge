package com.urntt.serverlist.gametest;

import net.minecraft.client.gui.GuiButton;
import net.minecraft.client.gui.GuiScreenAddServer;
import net.minecraftforge.client.event.GuiScreenEvent;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;

/**
 * Buttons of other mods on the Add/Edit Server screen that do not use serverlist's API: one in the middle of the screen,
 * where vanilla's buttons are, like Essential's "Show to Friends" button, and one in a corner, which must stay there.
 */
public final class ForeignButtons {
	static final String CENTER = "Foreign button";
	static final String CORNER = "Corner";
	private static final int BUTTON_ID = -1;

	static volatile boolean enabled;

	@SubscribeEvent
	public void onScreenInit(final GuiScreenEvent.InitGuiEvent.Post event) {
		if (enabled && event.gui instanceof GuiScreenAddServer) {
			event.buttonList.add(new GuiButton(BUTTON_ID, event.gui.width / 2 - 50, event.gui.height / 4 + 96, 100, 20, CENTER));
			event.buttonList.add(new GuiButton(BUTTON_ID, 0, 0, 40, 20, CORNER));
		}
	}
}
