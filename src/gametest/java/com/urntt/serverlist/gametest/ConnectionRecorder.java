package com.urntt.serverlist.gametest;

import java.util.List;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * The addresses the client opened connections to, as text, which starts with the host name if the address has one (see
 * the test's {@code NetworkManagerMixin}).
 */
public final class ConnectionRecorder {
	public static final List<String> ADDRESSES = new CopyOnWriteArrayList<>();

	private ConnectionRecorder() {
	}
}
