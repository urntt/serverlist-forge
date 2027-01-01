package com.urntt.serverlist.config;

import java.util.List;

/**
 * The constant sets of settings: the defaults, and vanilla behavior. In both, every feature is on or off together,
 * apart from automatic reconnecting.
 */
public final class SettingValues implements ServerListSettings {
	/**
	 * The defaults of the mod's own settings and of its OneConfig settings: every feature is on, except automatic
	 * reconnecting, which acts without the player and is therefore opt-in.
	 */
	public static final SettingValues DEFAULTS = new SettingValues(true);
	/** Vanilla behavior, applied while the mod is disabled. */
	public static final SettingValues DISABLED = new SettingValues(false);

	private final boolean features;

	private SettingValues(final boolean features) {
		this.features = features;
	}

	@Override
	public boolean enabled() {
		return this.features;
	}

	@Override
	public boolean dragToReorder() {
		return this.features;
	}

	@Override
	public boolean pauseMenuButton() {
		return this.features;
	}

	@Override
	public boolean searchBox() {
		return this.features;
	}

	@Override
	public boolean showPingMs() {
		return this.features;
	}

	@Override
	public boolean fasterServerPings() {
		return this.features;
	}

	@Override
	public boolean skipReverseDnsForIpAddresses() {
		return this.features;
	}

	@Override
	public boolean reconnectButton() {
		return this.features;
	}

	@Override
	public boolean autoReconnect() {
		return false;
	}

	@Override
	public double reconnectDelaySeconds() {
		return ReconnectRules.DEFAULT_DELAY_SECONDS;
	}

	@Override
	public int reconnectMaxAttempts() {
		return ReconnectRules.DEFAULT_MAX_ATTEMPTS;
	}

	@Override
	public List<String> reconnectKeywords() {
		return ReconnectRules.DEFAULT_KEYWORDS;
	}

	@Override
	public boolean joinActions() {
		return this.features;
	}
}
