package com.urntt.serverlist.multiplayer;

import com.urntt.serverlist.Texts;
import java.util.Locale;
import net.minecraft.client.gui.ServerSelectionList;
import net.minecraft.client.multiplayer.ServerData;

/**
 * Matching rules of the server list's search box.
 */
public final class ServerFilter {
	private ServerFilter() {
	}

	/**
	 * Whether {@code server} matches {@code query}: its name or address contains the query, ignoring case.
	 *
	 * @param searchAddress whether the address is searched, too
	 */
	public static boolean matches(final ServerData server, final String query, final boolean searchAddress) {
		String needle = normalize(query);
		return needle.isEmpty() || contains(server.serverName, needle) || searchAddress && contains(server.serverIP, needle);
	}

	/** Whether a filter is active on {@code list}, which disables every way of reordering servers. */
	public static boolean isActive(final ServerSelectionList list) {
		return isActive(((ServerSelectionListExt) list).serverlist$query());
	}

	/** Whether {@code query} filters the list at all. */
	public static boolean isActive(final String query) {
		return !normalize(query).isEmpty();
	}

	private static boolean contains(final String text, final String needle) {
		return text != null && normalize(text).contains(needle);
	}

	private static String normalize(final String text) {
		return Texts.strip(text).toLowerCase(Locale.ROOT);
	}
}
