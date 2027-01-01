package com.urntt.serverlist.reconnect;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiDisconnected;

/**
 * Hands the screens that other threads want to show after a failed connection attempt to the main thread.
 */
public final class FailedAttempts {
	private FailedAttempts() {
	}

	/** Shows {@code screen} from the main thread later, unless that is the current thread, and returns whether it does. */
	public static boolean showLater(final Minecraft minecraft, final GuiDisconnected screen) {
		if (minecraft.isCallingFromMinecraftThread()) {
			return false;
		}
		minecraft.addScheduledTask(() -> minecraft.displayGuiScreen(screen));
		return true;
	}
}
