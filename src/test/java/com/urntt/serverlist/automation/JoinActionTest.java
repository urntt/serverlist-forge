package com.urntt.serverlist.automation;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Collections;
import org.junit.jupiter.api.Test;

/**
 * Checks which actions are complete, and that a space cannot turn a command into a chat message.
 */
class JoinActionTest {
	private static JoinAction text(final String text) {
		return new JoinAction(JoinAction.Type.SEND_TEXT, text, 0);
	}

	private static boolean isSlot(final JoinAction.Type type, final String value) {
		return new JoinAction(type, value, 0).isValid();
	}

	@Test
	void textHasToFitTheChat() {
		assertTrue(text("hello").isValid());
		assertTrue(text("/spawn").isValid());
		assertTrue(text(String.join("", Collections.nCopies(JoinAction.MAX_TEXT_LENGTH, "a"))).isValid());
		assertFalse(text(String.join("", Collections.nCopies(JoinAction.MAX_TEXT_LENGTH + 1, "a"))).isValid());
		assertFalse(text(" ").isValid());
		assertFalse(text("/").isValid());
		assertFalse(text("red §ctext").isValid(), "the server would kick the player for a section sign");
		assertFalse(text("two\nlines").isValid());
	}

	@Test
	void spacesBeforeACommandAreRemoved() {
		for (String command : new String[] {" /login secret", "\u3000/login secret "}) {
			assertEquals("/login secret", text(command).value());
			assertTrue(text(command).isCommand());
		}
		assertFalse(text("login").isCommand());
	}

	@Test
	void slotsHaveToExist() {
		for (JoinAction.Type type : new JoinAction.Type[] {JoinAction.Type.USE_HOTBAR_ITEM, JoinAction.Type.CLICK_MENU_SLOT}) {
			assertTrue(isSlot(type, "1"));
			assertTrue(isSlot(type, String.valueOf(type.slots())));
			assertFalse(isSlot(type, String.valueOf(type.slots() + 1)));
			assertFalse(isSlot(type, "0"));
			assertFalse(isSlot(type, ""));
			assertFalse(isSlot(type, "one"));
		}
		assertEquals(0, new JoinAction(JoinAction.Type.USE_HOTBAR_ITEM, "1", 0).slotIndex());
	}

	@Test
	void delaysAreNotNegative() {
		for (double delay : new double[] {0, 0.05, 1_000_000}) {
			assertTrue(new JoinAction(JoinAction.Type.SEND_TEXT, "hello", delay).isValid(), "a delay of " + delay);
		}
		for (double delay : new double[] {-1, Double.NaN, Double.POSITIVE_INFINITY}) {
			assertFalse(new JoinAction(JoinAction.Type.SEND_TEXT, "hello", delay).isValid(), "a delay of " + delay);
		}
	}

	@Test
	void holdingCanBeUnlimitedAndOnlyBelongsToKeys() {
		for (double hold : new double[] {0, 0.05, 1_000_000, -1}) {
			assertTrue(new JoinAction(JoinAction.Type.PRESS_INPUT, "key.keyboard.w", 0, hold, SlotClick.LEFT).isValid(), "a hold of " + hold);
		}
		assertFalse(new JoinAction(JoinAction.Type.PRESS_INPUT, "key.keyboard.w", 0, Double.NaN, SlotClick.LEFT).isValid());
		JoinAction text = new JoinAction(JoinAction.Type.SEND_TEXT, "hello", 0, Double.NaN, SlotClick.RIGHT);
		assertEquals(text("hello"), text, "a text has neither a hold nor a way to click");
	}
}
