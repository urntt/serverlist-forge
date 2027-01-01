package com.urntt.serverlist.config;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.Collections;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

/**
 * Checks that the settings survive a restart and that a damaged file does no harm.
 */
class ServerListConfigTest {
	@TempDir
	Path directory;

	private Path file;

	@BeforeEach
	void setUp() {
		this.file = ServerListConfig.pathIn(this.directory.toFile());
	}

	private ServerListConfig load(final String json) throws IOException {
		Files.write(this.file, json.getBytes(StandardCharsets.UTF_8));
		return ServerListConfig.load(this.file);
	}

	private String text() throws IOException {
		return new String(Files.readAllBytes(this.file), StandardCharsets.UTF_8);
	}

	@Test
	void missingFileIsCreatedWithTheDefaults() throws IOException {
		ServerListConfig config = ServerListConfig.load(this.file);
		assertEquals(ServerListConfig.DEFAULT_MODE, config.storedMode());
		assertTrue(config.dragToReorder());
		assertFalse(config.autoReconnect());
		assertEquals(ReconnectRules.DEFAULT_KEYWORDS, config.reconnectKeywords());
		assertTrue(this.text().contains("\"mode\": \"oneconfig\""), this.text());
	}

	@Test
	void changesAreSavedAtOnce() {
		ServerListConfig config = ServerListConfig.load(this.file);
		config.setMode(ConfigMode.CUSTOM);
		config.setSearchBox(false);
		config.setAutoReconnect(true);
		config.setReconnectDelaySeconds(0.25);
		config.setReconnectMaxAttempts(-1);
		config.setReconnectKeywords(Arrays.asList(" maintenance ", "", "重启", "maintenance"));

		ServerListConfig reloaded = ServerListConfig.load(this.file);
		assertEquals(ConfigMode.CUSTOM, reloaded.storedMode());
		assertFalse(reloaded.searchBox());
		assertTrue(reloaded.showPingMs());
		assertTrue(reloaded.autoReconnect());
		assertEquals(0.25, reloaded.reconnectDelaySeconds());
		assertEquals(-1, reloaded.reconnectMaxAttempts());
		assertEquals(Arrays.asList("maintenance", "重启"), reloaded.reconnectKeywords());
	}

	@Test
	void missingKeysAreAtTheirDefaults() throws IOException {
		ServerListConfig config = this.load("{\"showPingMs\": false}");
		assertFalse(config.showPingMs());
		assertTrue(config.searchBox());
		assertEquals(ReconnectRules.DEFAULT_DELAY_SECONDS, config.reconnectDelaySeconds());
	}

	/** Versions before 1.1.0 only wrote whole numbers. */
	@Test
	void wholeNumbersAreRead() throws IOException {
		ServerListConfig config = this.load("{\"reconnectDelaySeconds\": 30, \"reconnectMaxAttempts\": 7}");
		assertEquals(30, config.reconnectDelaySeconds());
		assertEquals(7, config.reconnectMaxAttempts());
	}

	@Test
	void impossibleValuesAreRepaired() throws IOException {
		ServerListConfig config = this.load("{\"mode\": \"misspelled\", \"reconnectDelaySeconds\": -3,"
				+ " \"reconnectMaxAttempts\": 100000, \"reconnectKeywords\": [\"\", null, \" reboot \"]}");
		assertEquals(ServerListConfig.DEFAULT_MODE, config.storedMode());
		assertEquals(ReconnectRules.DEFAULT_DELAY_SECONDS, config.reconnectDelaySeconds());
		assertEquals(100000, config.reconnectMaxAttempts(), "there is no upper limit");
		assertEquals(Collections.singletonList("reboot"), config.reconnectKeywords());
		assertEquals(ReconnectRules.DEFAULT_KEYWORDS, this.load("{\"reconnectKeywords\": null}").reconnectKeywords());
	}

	@Test
	void unreadableFileIsKeptUntilTheNextChange() throws IOException {
		String broken = "{\"showPingMs\": fal";
		ServerListConfig config = this.load(broken);
		assertTrue(config.showPingMs());
		assertEquals(broken, this.text(), "loading should not overwrite a file that a player may want to repair");

		config.setShowPingMs(false);
		assertFalse(ServerListConfig.load(this.file).showPingMs());
	}

	@Test
	void withoutOneConfigItsModeIsTheCustomMode() {
		ServerListConfig config = ServerListConfig.load(this.file);
		assertEquals(ConfigMode.ONECONFIG, config.storedMode());
		assertEquals(ConfigMode.CUSTOM, config.effectiveMode());
		config.setShowPingMs(false);
		assertTrue(config.effective().enabled());
		assertFalse(config.effective().showPingMs());
	}

	@Test
	void disabledModeTurnsEverythingOff() {
		ServerListConfig config = ServerListConfig.load(this.file);
		config.setMode(ConfigMode.DISABLED);
		ServerListSettings effective = config.effective();
		assertFalse(effective.enabled() || effective.dragToReorder() || effective.pauseMenuButton() || effective.searchBox()
				|| effective.showPingMs() || effective.fasterServerPings() || effective.skipReverseDnsForIpAddresses()
				|| effective.reconnectButton() || effective.autoReconnect() || effective.joinActions());
		assertTrue(config.dragToReorder(), "the custom settings should stay as they were");
	}
}
