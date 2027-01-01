package com.urntt.serverlist.automation;

/**
 * How a join action clicks a slot of a menu. Some servers' menus do something else for each way.
 */
public enum SlotClick {
	LEFT("left", "left", false, 0),
	RIGHT("right", "right", false, 1),
	SHIFT_LEFT("shift_left", "shiftLeft", true, 0),
	SHIFT_RIGHT("shift_right", "shiftRight", true, 1);

	private final String serializedName;
	private final String key;
	private final boolean shift;
	private final int button;

	SlotClick(final String serializedName, final String key, final boolean shift, final int button) {
		this.serializedName = serializedName;
		this.key = key;
		this.shift = shift;
		this.button = button;
	}

	/** The name under which the way to click is saved. */
	public String serializedName() {
		return this.serializedName;
	}

	/** Translation key of the name shown to the player. */
	public String labelKey() {
		return AutomationKeys.CLICK + "." + this.key;
	}

	/** The kind of click as vanilla sends it: 0 picks the item up, 1 is a click with Shift. */
	int mode() {
		return this.shift ? 1 : 0;
	}

	/** The mouse button as vanilla sends it: 0 for left, 1 for right. */
	int button() {
		return this.button;
	}
}
