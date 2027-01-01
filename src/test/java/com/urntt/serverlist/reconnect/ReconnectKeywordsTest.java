package com.urntt.serverlist.reconnect;

import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import com.urntt.serverlist.config.ReconnectRules;
import java.util.Arrays;
import java.util.Collections;
import net.minecraft.util.ChatComponentText;
import net.minecraft.util.IChatComponent;
import org.junit.jupiter.api.Test;

/**
 * Checks which disconnect reasons the default keywords match. The game test checks the messages
 * that the client translates, because only the running game can translate them.
 */
class ReconnectKeywordsTest {
	private static boolean matches(final IChatComponent reason) {
		return ReconnectKeywords.matches(reason, ReconnectRules.DEFAULT_KEYWORDS);
	}

	private static boolean matches(final String reason) {
		return matches(new ChatComponentText(reason));
	}

	@Test
	void restartsAndBrokenConnectionsMatch() {
		assertTrue(matches("Timed out"));
		assertTrue(matches("Internal Exception: java.io.IOException: Connection reset by peer"));
		assertTrue(matches("Connection refused: no further information"));
		assertTrue(matches("Server closed"));
		assertTrue(matches("服务器正在重启，请稍后"));
	}

	@Test
	void kicksAndBansDoNotMatch() {
		assertFalse(matches("Kicked by an operator."));
		assertFalse(matches("You are banned from this server"));
		assertFalse(matches("You logged in from another location"));
		assertFalse(matches(""));
	}

	@Test
	void colorsLineBreaksAndCaseDoNotMatter() {
		assertTrue(matches("§cServer is RE§lSTARTING"));
		assertTrue(matches("Connection\nreset"));
		IChatComponent parts = new ChatComponentText("Server ");
		parts.appendSibling(new ChatComponentText("closed"));
		assertTrue(matches(parts));
	}

	@Test
	void blankKeywordsMatchNothing() {
		ChatComponentText reason = new ChatComponentText("You are banned from this server");
		assertFalse(ReconnectKeywords.matches(reason, Arrays.asList("", " ")));
		assertFalse(ReconnectKeywords.matches(reason, Collections.<String>emptyList()));
	}
}
