package com.urntt.serverlist.config;

import net.minecraft.client.resources.I18n;

/**
 * Durations in the settings. They are in seconds and can have decimals, but the game only acts once per tick.
 */
public final class Seconds {
	public static final int TICKS_PER_SECOND = 20;

	private Seconds() {
	}

	/** The nearest number of ticks. A negative duration, which has no end, stays negative. */
	public static long toTicks(final double seconds) {
		return seconds < 0 ? -1 : Math.round(seconds * TICKS_PER_SECOND);
	}

	public static String label(final double seconds) {
		return I18n.format(SettingKeys.SECONDS, NumberRules.format(seconds));
	}
}
