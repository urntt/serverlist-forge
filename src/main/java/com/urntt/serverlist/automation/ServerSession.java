package com.urntt.serverlist.automation;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.multiplayer.GuiConnecting;
import net.minecraft.client.multiplayer.ServerData;

/**
 * One connection to a server that the player (or automatic reconnecting) asked for, from the moment the client starts
 * connecting until the player is back in the menus.
 *
 * <p>Vanilla forgets the server as soon as the connection is lost, so this is what remembers which server to reconnect
 * to. A session outlives the connection: it is still current on the screen that shows why the connection was lost.
 * Being sent to another server by a proxy stays in the same session.
 */
public final class ServerSession {
	/** A session this long, one minute, counts as stable: automatic attempts before it no longer count. */
	public static final int STABLE_TICKS = 60 * 20;

	/** Written on the client thread; vanilla shows a failed connection attempt on the thread that made it. */
	private static volatile ServerSession current;
	/** The attempt number of the session that {@link #reconnect} is about to start. */
	private static int startingAttempt;

	private final ServerData server;
	private final int attempt;
	private int onlineTicks;
	private boolean automaticStopped;

	private ServerSession(final ServerData server, final int attempt) {
		this.server = server;
		this.attempt = attempt;
	}

	/** Called when the client starts connecting to {@code server}. */
	public static void start(final ServerData server) {
		current = new ServerSession(SavedServers.resolve(Minecraft.getMinecraft(), server), startingAttempt);
	}

	/** Called when the client starts connecting to an address without a server entry. */
	public static void start(final String host, final int port) {
		// The address of a server entry has brackets around an IPv6 address.
		String address = (host.indexOf(':') >= 0 ? "[" + host + "]" : host) + ":" + port;
		start(new ServerData(address, address, false));
	}

	/** Called when the player is back in the menus. */
	public static void clear() {
		current = null;
	}

	/** Counts the time on the server. Called every client tick. */
	public static void tick(final Minecraft minecraft) {
		if (current == null || minecraft.theWorld == null) {
			return;
		}
		if (minecraft.isIntegratedServerRunning() || minecraft.isConnectedToRealms()) {
			// Singleplayer worlds and Realms do not connect through the connect screen, so they start no session.
			clear();
			return;
		}
		current.onlineTicks++;
	}

	/** The current session, or {@code null} in the menus, in singleplayer worlds and in Realms. */
	public static ServerSession current() {
		return current;
	}

	/**
	 * Connects to this session's server again, at its saved address.
	 *
	 * @param parent    the screen to return to if the player cancels
	 * @param automatic whether this is an automatic attempt rather than the player's own decision
	 */
	public void reconnect(final Minecraft minecraft, final GuiScreen parent, final boolean automatic) {
		startingAttempt = automatic ? this.nextAttempt() : 0;
		try {
			minecraft.displayGuiScreen(new GuiConnecting(parent, minecraft, this.server));
		} finally {
			startingAttempt = 0;
		}
	}

	/**
	 * Applies per-server settings that were changed while this session is running, because the server list edits its own
	 * copy of the server.
	 *
	 * @param name the server's name before the change
	 * @param ip   the server's address before the change
	 */
	static void serverChanged(final String name, final String ip, final ServerAutomation automation) {
		ServerSession session = current;
		if (session != null && session.server.serverName.equals(name) && session.server.serverIP.equals(ip)) {
			automation.applyTo(session.server);
		}
	}

	public ServerData server() {
		return this.server;
	}

	/** Whether automatic reconnecting started this session. */
	public boolean automatic() {
		return this.attempt > 0;
	}

	/** The player does not want another automatic attempt to follow the one that is connecting. */
	public void stopAutomatic() {
		this.automaticStopped = true;
	}

	/** Whether the player stopped the current row of automatic attempts, which a stable session ends as well. */
	public boolean automaticStopped() {
		return this.automaticStopped && !this.stable();
	}

	/** The number, counted from 1, of the next automatic attempt in a row without a stable session in between. */
	public int nextAttempt() {
		return (this.stable() ? 0 : this.attempt) + 1;
	}

	private boolean stable() {
		return this.onlineTicks >= STABLE_TICKS;
	}
}
