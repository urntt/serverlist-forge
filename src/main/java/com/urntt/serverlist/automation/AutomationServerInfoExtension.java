package com.urntt.serverlist.automation;

import com.urntt.serverlist.ServerListMod;
import com.urntt.serverlist.api.ServerInfoScreenContext;
import com.urntt.serverlist.api.ServerInfoScreenExtension;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiButton;
import net.minecraft.client.multiplayer.ServerData;
import net.minecraft.client.resources.I18n;

/**
 * Adds the button that opens the per-server settings to the Add/Edit Server screen, through the mod's own API.
 */
public final class AutomationServerInfoExtension implements ServerInfoScreenExtension {
	@Override
	public void init(final ServerInfoScreenContext context) {
		if (!ServerListMod.settings().enabled()) {
			return;
		}
		ServerData server = context.serverData();
		context.addRow(new GuiButton(0, 0, 0, I18n.format(AutomationKeys.OPEN)),
				() -> Minecraft.getMinecraft().displayGuiScreen(new ServerAutomationScreen(context.screen(), server)));
		// Vanilla overwrites the name and address when the player presses Done, before the save action runs.
		String name = server.serverName;
		String ip = server.serverIP;
		context.onSave(() -> ServerSession.serverChanged(name, ip, ServerAutomation.of(server)));
	}
}
