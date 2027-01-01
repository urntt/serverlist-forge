package com.urntt.serverlist;

import net.minecraft.client.resources.I18n;

/**
 * Builds option labels the way vanilla's options screens do, so they match the game's own buttons, and helps with
 * text that players enter.
 */
public final class Texts {
	private Texts() {
	}

	/** Vanilla's translated "ON" or "OFF". */
	public static String onOff(final boolean value) {
		return I18n.format(value ? "options.on" : "options.off");
	}

	/** Returns the translated caption followed by {@code value}, for example "Mode: Custom". */
	public static String labelled(final String captionKey, final String value) {
		return caption(I18n.format(captionKey), value);
	}

	/** Like {@link #labelled(String, String)}, for a caption that is translated already. */
	public static String caption(final String caption, final String value) {
		return caption + ": " + value;
	}

	/**
	 * Removes white space from both ends, including the wide spaces of Chinese input methods, which
	 * {@link String#trim()} keeps.
	 */
	public static String strip(final String text) {
		int start = 0;
		int end = text.length();
		while (start < end && Character.isWhitespace(text.charAt(start))) {
			start++;
		}
		while (end > start && Character.isWhitespace(text.charAt(end - 1))) {
			end--;
		}
		return text.substring(start, end);
	}
}
