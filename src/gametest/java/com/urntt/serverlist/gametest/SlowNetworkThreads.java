package com.urntt.serverlist.gametest;

import io.netty.channel.nio.NioEventLoopGroup;
import net.minecraft.network.NetworkManager;
import net.minecraft.util.LazyLoadBase;

/**
 * Makes the next ping create the network threads of the pings again and slowly, like the first ping after the game
 * started on a slow computer (see the test's {@code NetworkThreadsMixin}).
 */
public final class SlowNetworkThreads {
	private static final long CREATION_MILLIS = 500;

	private static volatile boolean slow;

	private SlowNetworkThreads() {
	}

	/** Call this only while nothing is being pinged. */
	static void reset() {
		LazyLoadBase<NioEventLoopGroup> threads = NetworkManager.CLIENT_NIO_EVENTLOOP;
		NioEventLoopGroup old = threads.getValue();
		TestSupport.setField(LazyLoadBase.class, threads, "value", null);
		TestSupport.setField(LazyLoadBase.class, threads, "isLoaded", false);
		old.shutdownGracefully();
		slow = true;
	}

	public static void create() {
		if (slow) {
			try {
				Thread.sleep(CREATION_MILLIS);
			} catch (InterruptedException e) {
				Thread.currentThread().interrupt();
			}
			slow = false;
		}
	}
}
