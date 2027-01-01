package com.urntt.serverlist.automation;

/**
 * When a server's join actions run.
 */
public enum JoinTrigger {
	EVERY_JOIN("every_join", "everyJoin"),
	/** Only after the mod reconnected automatically, for actions that bring the player back to where they were. */
	AFTER_RECONNECT("after_reconnect", "afterReconnect");

	private final String serializedName;
	private final String key;

	JoinTrigger(final String serializedName, final String key) {
		this.serializedName = serializedName;
		this.key = key;
	}

	/** The name under which the choice is saved. */
	public String serializedName() {
		return this.serializedName;
	}

	/** Translation key of the choice's name. */
	public String labelKey() {
		return AutomationKeys.TRIGGER + "." + this.key;
	}

	/** Translation key of the text that explains the choice. */
	public String tooltipKey() {
		return this.labelKey() + AutomationKeys.TOOLTIP;
	}
}
