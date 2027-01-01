package com.urntt.serverlist.compat;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertSame;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.urntt.serverlist.config.ConfigMode;
import com.urntt.serverlist.config.ServerListConfig;
import com.urntt.serverlist.config.ServerListSettings;
import com.urntt.serverlist.config.SettingValues;
import java.nio.file.Path;
import java.util.concurrent.atomic.AtomicInteger;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/**
 * Checks the configuration modes while OneConfig is installed, with a stand-in for the OneConfig integration.
 */
class OneConfigModeTest {
	/** Stands for the settings that OneConfig applies; only their identity matters. */
	private static final ServerListSettings ONECONFIG = SettingValues.DEFAULTS;

	@TempDir
	Path directory;

	private final AtomicInteger opened = new AtomicInteger();
	private ServerListConfig config;

	@BeforeEach
	void setUp() {
		OneConfigBridge.register(() -> ONECONFIG, this.opened::incrementAndGet);
		this.config = ServerListConfig.load(ServerListConfig.pathIn(this.directory.toFile()));
	}

	@AfterEach
	void tearDown() {
		OneConfigBridge.clear();
	}

	@Test
	void oneConfigAppliesByDefault() {
		assertTrue(OneConfigBridge.isAvailable());
		assertEquals(ConfigMode.ONECONFIG, this.config.effectiveMode());
		assertSame(ONECONFIG, this.config.effective());
	}

	@Test
	void chosenModesApplyWhileOneConfigIsInstalled() {
		this.config.setMode(ConfigMode.CUSTOM);
		assertSame(this.config, this.config.effective());
		this.config.setMode(ConfigMode.DISABLED);
		assertSame(SettingValues.DISABLED, this.config.effective());
		this.config.setMode(ConfigMode.ONECONFIG);
		assertSame(ONECONFIG, this.config.effective());
	}

	@Test
	void openOneConfigRunsTheIntegration() {
		OneConfigBridge.openOneConfig();
		assertEquals(1, this.opened.get());
	}
}
