package com.urntt.serverlist.automation;

import com.urntt.serverlist.Texts;
import net.minecraft.client.resources.I18n;

/**
 * A server's own choice whether to reconnect to it automatically. The disconnect reason has to match either way.
 */
public enum ReconnectOverride {
	/** Follow the mod's setting. */
	FOLLOW("follow"),
	ON("on"),
	OFF("off");

	private final String serializedName;

	ReconnectOverride(final String serializedName) {
		this.serializedName = serializedName;
	}

	/** The name under which the choice is saved. */
	public String serializedName() {
		return this.serializedName;
	}

	/** Whether to reconnect automatically, given the mod's setting. */
	public boolean resolve(final boolean global) {
		return this == FOLLOW ? global : this == ON;
	}

	/** The label of this choice; following the mod's setting names its current value. */
	String label(final boolean global) {
		return this == FOLLOW
				? I18n.format(AutomationKeys.RECONNECT_FOLLOW, Texts.onOff(global))
				: Texts.onOff(this == ON);
	}
}
