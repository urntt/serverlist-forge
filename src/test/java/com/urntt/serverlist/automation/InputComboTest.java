package com.urntt.serverlist.automation;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Arrays;
import java.util.Collections;
import java.util.HashSet;
import java.util.Set;
import org.junit.jupiter.api.Test;
import org.lwjgl.input.Keyboard;

/**
 * Checks which keys can be chosen, and that they are saved with the names of current Minecraft versions.
 */
class InputComboTest {
	private static final Set<Integer> NONE = Collections.emptySet();

	private static String saved(final int key, final Set<Integer> held) {
		return InputCombo.pressed(key, held).orElseThrow(AssertionError::new).serialize();
	}

	@Test
	void keysAndButtonsHaveTheirModernNames() {
		assertEquals("key.keyboard.w", saved(Keyboard.KEY_W, NONE));
		assertEquals("key.keyboard.0", saved(Keyboard.KEY_0, NONE));
		assertEquals("key.keyboard.keypad.7", saved(Keyboard.KEY_NUMPAD7, NONE));
		assertEquals("key.keyboard.f13", saved(Keyboard.KEY_F13, NONE));
		assertEquals("key.keyboard.page.down", saved(Keyboard.KEY_NEXT, NONE));
		assertEquals("key.mouse.left", saved(-100, NONE));
		assertEquals("key.mouse.right", saved(-99, NONE));
		assertEquals("key.mouse.middle", saved(-98, NONE));
		assertEquals("key.mouse.4", saved(-97, NONE));
	}

	@Test
	void everyKeyIsReadBack() {
		int named = 0;
		for (int key = -100; key < Keyboard.KEYBOARD_SIZE; key++) {
			String name = KeyNames.name(key);
			if (name != null) {
				named++;
				assertEquals(key, InputCombo.parse(name).orElseThrow(AssertionError::new).key(), name);
			}
		}
		assertTrue(named > 100, "only " + named + " keys and buttons have names");
	}

	@Test
	void modifiersComeFirstInAFixedOrder() {
		Set<Integer> held = new HashSet<>(Arrays.asList(Keyboard.KEY_LMENU, Keyboard.KEY_LCONTROL, Keyboard.KEY_LSHIFT, Keyboard.KEY_W));
		String combo = "key.keyboard.left.shift+key.keyboard.left.control+key.keyboard.left.alt+key.keyboard.q";
		assertEquals(combo, saved(Keyboard.KEY_Q, held));
		assertEquals(combo, InputCombo.parse(combo).orElseThrow(AssertionError::new).serialize());
		assertEquals("key.keyboard.left.shift", saved(Keyboard.KEY_LSHIFT, Collections.singleton(Keyboard.KEY_LSHIFT)),
				"a modifier is not its own modifier");
	}

	@Test
	void otherKeysAreNotAccepted() {
		assertFalse(InputCombo.pressed(Keyboard.KEY_NONE, NONE).isPresent(), "a character without a key");
		for (String value : new String[] {"", "w", "key.keyboard.nonsense", "+key.keyboard.w", "key.keyboard.w+",
				"key.keyboard.w+key.keyboard.q"}) {
			assertFalse(InputCombo.parse(value).isPresent(), "'" + value + "' should not name keys");
		}
	}
}
