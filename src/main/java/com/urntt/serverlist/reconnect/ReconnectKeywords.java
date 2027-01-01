package com.urntt.serverlist.reconnect;

import java.util.IllegalFormatException;
import java.util.List;
import java.util.Locale;
import net.minecraft.util.ChatComponentTranslation;
import net.minecraft.util.EnumChatFormatting;
import net.minecraft.util.IChatComponent;
import net.minecraft.util.StatCollector;

/**
 * Decides whether a disconnect reason contains one of the player's keywords.
 */
public final class ReconnectKeywords {
	private ReconnectKeywords() {
	}

	/**
	 * Whether {@code reason} contains one of {@code keywords}, ignoring case, colors and line breaks. Vanilla's own
	 * messages are searched both as the player sees them and in English, so an English keyword such as "timed out" works
	 * in every game language.
	 */
	public static boolean matches(final IChatComponent reason, final List<String> keywords) {
		String shown = normalize(reason.getUnformattedText());
		String english = normalize(english(reason));
		return keywords.stream()
				.map(ReconnectKeywords::normalize)
				.filter(keyword -> !keyword.trim().isEmpty())
				.anyMatch(keyword -> shown.contains(keyword) || english.contains(keyword));
	}

	private static String normalize(final String text) {
		return EnumChatFormatting.getTextWithoutFormattingCodes(text).replaceAll("\\s+", " ").toLowerCase(Locale.ROOT);
	}

	/** The text of {@code component} in English, as far as vanilla's language file has it. */
	private static String english(final IChatComponent component) {
		StringBuilder text = new StringBuilder();
		if (component instanceof ChatComponentTranslation) {
			ChatComponentTranslation translation = (ChatComponentTranslation) component;
			String pattern = StatCollector.translateToFallback(translation.getKey());
			Object[] arguments = translation.getFormatArgs().clone();
			for (int i = 0; i < arguments.length; i++) {
				if (arguments[i] instanceof IChatComponent) {
					arguments[i] = english((IChatComponent) arguments[i]);
				}
			}
			try {
				text.append(String.format(Locale.ROOT, pattern, arguments));
			} catch (IllegalFormatException e) {
				// A server can send a key with too few arguments; the pattern alone is still searchable.
				text.append(pattern);
			}
		} else {
			text.append(component.getUnformattedTextForChat());
		}
		component.getSiblings().forEach(sibling -> text.append(english(sibling)));
		return text.toString();
	}
}
