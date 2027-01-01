package com.urntt.serverlist.gametest;

import java.io.IOException;
import java.net.InetAddress;
import java.net.ServerSocket;
import java.net.Socket;
import java.util.concurrent.atomic.AtomicInteger;

/**
 * A server that closes the connection of a 1.8.9 ping, like one of an old Minecraft version, and counts the pings that
 * 1.8.9 tries next, which are meant for such servers. It does not answer them: vanilla 1.8.9 releases the request twice
 * and closes the connection because of that before it can read an answer.
 */
final class OldTestServer implements AutoCloseable {
	/** The first byte of a ping for old versions. A 1.8.9 ping starts with the length of its first packet. */
	private static final int OLD_PING = 0xFE;

	private final ServerSocket socket;
	private final AtomicInteger oldPings = new AtomicInteger();

	OldTestServer() throws IOException {
		this.socket = new ServerSocket(0, 50, InetAddress.getLoopbackAddress());
		Thread thread = new Thread(this::serve, "old test server");
		thread.setDaemon(true);
		thread.start();
	}

	String serverIp() {
		return this.socket.getInetAddress().getHostAddress() + ":" + this.socket.getLocalPort();
	}

	/** How many pings for old versions arrived. */
	int oldPings() {
		return this.oldPings.get();
	}

	private void serve() {
		while (!this.socket.isClosed()) {
			try (Socket client = this.socket.accept()) {
				if (client.getInputStream().read() == OLD_PING) {
					this.oldPings.incrementAndGet();
				}
			} catch (IOException e) {
				ClientGameTestContext.LOGGER.info("The old test server lost a connection: {}", e.toString());
			}
		}
	}

	@Override
	public void close() throws IOException {
		this.socket.close();
	}
}
