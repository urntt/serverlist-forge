package com.urntt.serverlist.config;

import com.google.gson.annotations.SerializedName;

/**
 * Where the settings come from.
 */
public enum ConfigMode {
	/** Every feature is off: the server list, the pause menu and server pings work like vanilla. */
	@SerializedName("disabled")
	DISABLED("disabled"),
	/** The mod's own settings apply. Also applies in OneConfig mode while OneConfig is not installed. */
	@SerializedName("custom")
	CUSTOM("custom"),
	/**
	 * The settings registered with OneConfig apply. The default mode; it is only offered while OneConfig is installed
	 * and behaves like {@link #CUSTOM} otherwise.
	 */
	@SerializedName("oneconfig")
	ONECONFIG("oneconfig");

	private final String id;

	ConfigMode(final String id) {
		this.id = id;
	}

	/** Translation key of the mode's name. */
	public String labelKey() {
		return SettingKeys.MODE + "." + this.id;
	}

	/** Translation key of the text that explains the mode. */
	public String tooltipKey() {
		return this.labelKey() + SettingKeys.TOOLTIP;
	}
}
