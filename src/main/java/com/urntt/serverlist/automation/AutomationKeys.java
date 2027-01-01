package com.urntt.serverlist.automation;

/**
 * Translation keys of the per-server settings and the join actions.
 */
public final class AutomationKeys {
	private static final String PREFIX = "serverlist.automation.";

	public static final String OPEN = PREFIX + "open";
	public static final String TITLE = PREFIX + "title";
	public static final String RECONNECT = PREFIX + "reconnect";
	/** Following the mod's setting, with its current value as the argument. */
	public static final String RECONNECT_FOLLOW = RECONNECT + ".follow";
	public static final String JOIN_ACTIONS_OFF = PREFIX + "joinActionsOff";
	public static final String TRIGGER = PREFIX + "trigger";
	public static final String ACTION = PREFIX + "action";
	public static final String TEXT_HINT = ACTION + ".textHint";
	public static final String SLOT_HINT = ACTION + ".slotHint";
	public static final String KEY_HINT = ACTION + ".keyHint";
	public static final String RECORDING = ACTION + ".recording";
	public static final String CLICK = ACTION + ".click";
	public static final String HOLD = ACTION + ".hold";
	public static final String DELAY = ACTION + ".delay";
	public static final String MOVE_UP = ACTION + ".moveUp";
	public static final String MOVE_DOWN = ACTION + ".moveDown";
	public static final String REMOVE = ACTION + ".remove";
	public static final String ADD = ACTION + ".add";
	public static final String PLAIN_TEXT = PREFIX + "plainText";
	public static final String TIMED_OUT = PREFIX + "timedOut";
	/** Suffix of the key that describes an option, shown as its tooltip. */
	public static final String TOOLTIP = ".tooltip";

	private AutomationKeys() {
	}
}
