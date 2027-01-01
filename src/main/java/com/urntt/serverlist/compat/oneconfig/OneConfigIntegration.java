package com.urntt.serverlist.compat.oneconfig;

import com.urntt.serverlist.compat.OneConfigBridge;

/**
 * Registers the mod's settings with OneConfig. The mod only calls this when OneConfig is installed, so this package
 * is the only place that may reference OneConfig classes.
 */
public final class OneConfigIntegration {
	private OneConfigIntegration() {
	}

	public static void register() {
		final ServerListOneConfig config = new ServerListOneConfig();
		OneConfigBridge.register(config::applied, config::openGui);
	}
}
