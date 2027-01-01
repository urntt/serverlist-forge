package com.urntt.serverlist.compat.oneconfig;

import com.urntt.serverlist.config.SettingKeys;
import java.util.Collections;
import java.util.LinkedHashMap;
import java.util.Map;

/**
 * The texts of the mod's page in OneConfig. OneConfig 0.2.2 shows the names and descriptions in its option
 * annotations as they are, without translating them, so they are English. Where the configuration screen has the same
 * text, the label repeats its English translation, and {@link #TRANSLATED} records which key it repeats, so a unit
 * test keeps both in step. This class references no OneConfig classes.
 */
public final class OneConfigLabels {
	public static final String SECTION_SERVER_LIST = "Server List";
	public static final String SECTION_PINGS = "Server Pings";
	public static final String SECTION_RECONNECT = "Reconnecting";
	public static final String SECTION_JOIN_ACTIONS = "Join Actions";

	public static final String DRAG_TO_REORDER = "Drag to Reorder";
	public static final String DRAG_TO_REORDER_TOOLTIP = "Reorder saved servers by dragging them in the server list.";
	public static final String SEARCH_BOX = "Search Box";
	public static final String SEARCH_BOX_TOOLTIP = "Show a search box above the server list's buttons. Takes effect the "
			+ "next time the server list is opened.";
	public static final String SHOW_PING_MS = "Show Latency";
	public static final String SHOW_PING_MS_TOOLTIP = "Show each server's latency in milliseconds next to its player count.";
	public static final String PAUSE_MENU_BUTTON = "Pause Menu Button";
	public static final String PAUSE_MENU_BUTTON_TOOLTIP = "Show a button in the pause menu that opens the server list.";

	public static final String FASTER_SERVER_PINGS = "Faster Pings";
	public static final String FASTER_SERVER_PINGS_TOOLTIP = "Ping more servers at once, so slow or unreachable servers do "
			+ "not hold up the others. Vanilla pings at most five at a time.";
	public static final String SKIP_REVERSE_DNS = "Skip Reverse DNS for IPs";
	public static final String SKIP_REVERSE_DNS_TOOLTIP = "Do not look up host names for servers entered as IP addresses. "
			+ "This can make pinging and joining them several seconds faster.";

	public static final String RECONNECT_BUTTON = "Reconnect Button";
	public static final String RECONNECT_BUTTON_TOOLTIP = "Show a button that reconnects to the server after the "
			+ "connection is lost.";
	public static final String AUTO_RECONNECT = "Auto-Reconnect";
	public static final String AUTO_RECONNECT_TOOLTIP = "Reconnect automatically when the disconnect reason contains one of "
			+ "the keywords below. Each server can override this on its Edit Server Info screen. Some servers do not allow "
			+ "automatic reconnecting.";
	/** Only on OneConfig's page; the configuration screen shows the unit next to the value instead. */
	public static final String RECONNECT_DELAY = "Delay in Seconds";
	public static final String RECONNECT_DELAY_TOOLTIP = "How long to wait before each automatic attempt. Decimals "
			+ "are possible, and 0 reconnects at once. Servers may throttle or ban players who reconnect too quickly. Escape "
			+ "stops automatic reconnecting, also while an attempt is connecting.";
	public static final String RECONNECT_MAX_ATTEMPTS = "Attempts";
	/** Only on OneConfig's page: its number fields ignore the minus key, but their arrows go below zero. */
	public static final String RECONNECT_MAX_ATTEMPTS_TOOLTIP = "How many automatic attempts in a row to make before giving "
			+ "up. 0 makes none, and -1, one step down from 0 with the arrow, never gives up. The count starts again after one "
			+ "minute on the server.";
	public static final String RECONNECT_KEYWORDS = "Reconnect Keywords";
	/** Only on OneConfig's page, which edits the list as one text. */
	public static final String RECONNECT_KEYWORDS_TOOLTIP = "The words a disconnect reason must contain for automatic "
			+ "reconnecting, separated by commas. The defaults cover timeouts, broken connections and server restarts, but "
			+ "not kicks or bans.";
	/** Only on OneConfig's page. */
	public static final String RECONNECT_KEYWORDS_PLACEHOLDER = "timed out, restart";

	public static final String JOIN_ACTIONS = "Join Actions";
	public static final String JOIN_ACTIONS_TOOLTIP = "Run the actions set on a server's Edit Server Info screen after "
			+ "joining it.";

	/** The labels that repeat a translation, by the translation key they repeat. */
	public static final Map<String, String> TRANSLATED;

	static {
		Map<String, String> translated = new LinkedHashMap<>();
		translated.put(SettingKeys.SECTION_SERVER_LIST, SECTION_SERVER_LIST);
		translated.put(SettingKeys.SECTION_PINGS, SECTION_PINGS);
		translated.put(SettingKeys.SECTION_RECONNECT, SECTION_RECONNECT);
		translated.put(SettingKeys.SECTION_JOIN_ACTIONS, SECTION_JOIN_ACTIONS);
		translated.put(SettingKeys.DRAG_TO_REORDER, DRAG_TO_REORDER);
		translated.put(SettingKeys.DRAG_TO_REORDER + SettingKeys.TOOLTIP, DRAG_TO_REORDER_TOOLTIP);
		translated.put(SettingKeys.SEARCH_BOX, SEARCH_BOX);
		translated.put(SettingKeys.SEARCH_BOX + SettingKeys.TOOLTIP, SEARCH_BOX_TOOLTIP);
		translated.put(SettingKeys.SHOW_PING_MS, SHOW_PING_MS);
		translated.put(SettingKeys.SHOW_PING_MS + SettingKeys.TOOLTIP, SHOW_PING_MS_TOOLTIP);
		translated.put(SettingKeys.PAUSE_MENU_BUTTON, PAUSE_MENU_BUTTON);
		translated.put(SettingKeys.PAUSE_MENU_BUTTON + SettingKeys.TOOLTIP, PAUSE_MENU_BUTTON_TOOLTIP);
		translated.put(SettingKeys.FASTER_SERVER_PINGS, FASTER_SERVER_PINGS);
		translated.put(SettingKeys.FASTER_SERVER_PINGS + SettingKeys.TOOLTIP, FASTER_SERVER_PINGS_TOOLTIP);
		translated.put(SettingKeys.SKIP_REVERSE_DNS, SKIP_REVERSE_DNS);
		translated.put(SettingKeys.SKIP_REVERSE_DNS + SettingKeys.TOOLTIP, SKIP_REVERSE_DNS_TOOLTIP);
		translated.put(SettingKeys.RECONNECT_BUTTON, RECONNECT_BUTTON);
		translated.put(SettingKeys.RECONNECT_BUTTON + SettingKeys.TOOLTIP, RECONNECT_BUTTON_TOOLTIP);
		translated.put(SettingKeys.AUTO_RECONNECT, AUTO_RECONNECT);
		translated.put(SettingKeys.AUTO_RECONNECT + SettingKeys.TOOLTIP, AUTO_RECONNECT_TOOLTIP);
		translated.put(SettingKeys.RECONNECT_DELAY + SettingKeys.TOOLTIP, RECONNECT_DELAY_TOOLTIP);
		translated.put(SettingKeys.RECONNECT_MAX_ATTEMPTS, RECONNECT_MAX_ATTEMPTS);
		translated.put(SettingKeys.RECONNECT_KEYWORDS, RECONNECT_KEYWORDS);
		translated.put(SettingKeys.JOIN_ACTIONS, JOIN_ACTIONS);
		translated.put(SettingKeys.JOIN_ACTIONS + SettingKeys.TOOLTIP, JOIN_ACTIONS_TOOLTIP);
		TRANSLATED = Collections.unmodifiableMap(translated);
	}

	private OneConfigLabels() {
	}
}
