package com.urntt.serverlist.automation;

import com.urntt.serverlist.Texts;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ServerData;
import net.minecraft.client.multiplayer.ServerList;

/**
 * Finds the saved server behind a connection that did not start from the server list.
 *
 * <p>Direct Connect and the {@code --server} launch argument connect with an entry that vanilla 1.8.9 makes up. Current
 * Minecraft versions use the saved server with the same address instead, so its settings apply there.
 */
final class SavedServers {
	private static final String DEFAULT_PORT = ":25565";

	private SavedServers() {
	}

	/** Returns the saved server that {@code server} stands for, or {@code server} itself if there is none. */
	static ServerData resolve(final Minecraft minecraft, final ServerData server) {
		ServerList list = new ServerList(minecraft);
		List<ServerData> saved = new ArrayList<>();
		for (int i = 0; i < list.countServers(); i++) {
			saved.add(list.getServerData(i));
		}
		return resolve(server, saved);
	}

	/** A server from the list itself stays the same, also when the list has several servers with its address. */
	static ServerData resolve(final ServerData server, final List<ServerData> saved) {
		ServerData sameAddress = null;
		for (ServerData candidate : saved) {
			if (!normalize(candidate.serverIP).equals(normalize(server.serverIP))) {
				continue;
			}
			if (candidate.serverName.equals(server.serverName)) {
				return server;
			}
			if (sameAddress == null) {
				sameAddress = candidate;
			}
		}
		return sameAddress != null ? sameAddress : server;
	}

	/** The launch argument always comes with a port, which players rarely write if it is the default. */
	private static String normalize(final String address) {
		String normalized = Texts.strip(address).toLowerCase(Locale.ROOT);
		return normalized.endsWith(DEFAULT_PORT) ? normalized.substring(0, normalized.length() - DEFAULT_PORT.length()) : normalized;
	}
}
