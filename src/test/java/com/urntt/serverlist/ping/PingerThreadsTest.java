package com.urntt.serverlist.ping;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.concurrent.LinkedBlockingQueue;
import java.util.concurrent.ScheduledThreadPoolExecutor;
import java.util.concurrent.ThreadPoolExecutor;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.Test;

/**
 * Checks that vanilla's configuration of the pinger threads comes back when the setting is turned off.
 */
class PingerThreadsTest {
	private static final int VANILLA_THREADS = 5;

	@Test
	void turningTheSettingOffRestoresVanilla() {
		ThreadPoolExecutor pool = new ScheduledThreadPoolExecutor(VANILLA_THREADS);
		long keepAlive = pool.getKeepAliveTime(TimeUnit.NANOSECONDS);

		PingerThreads.configure(pool, true);
		assertEquals(PingerThreads.FASTER_THREADS, pool.getCorePoolSize());
		assertTrue(pool.allowsCoreThreadTimeOut());

		PingerThreads.configure(pool, false);
		assertEquals(VANILLA_THREADS, pool.getCorePoolSize());
		assertEquals(keepAlive, pool.getKeepAliveTime(TimeUnit.NANOSECONDS));
		assertFalse(pool.allowsCoreThreadTimeOut());
	}

	@Test
	void anotherModsPoolIsLeftAlone() {
		ThreadPoolExecutor pool = new ThreadPoolExecutor(1, 1, 0, TimeUnit.SECONDS, new LinkedBlockingQueue<>());
		PingerThreads.configure(pool, true);
		assertEquals(1, pool.getCorePoolSize());
	}
}
