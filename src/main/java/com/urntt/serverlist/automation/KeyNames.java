package com.urntt.serverlist.automation;

import com.google.common.collect.ImmutableBiMap;
import org.lwjgl.input.Keyboard;

/**
 * The names current Minecraft versions give to keys and mouse buttons. Join actions are saved with them, so that
 * urntt/serverlist reads the same {@code servers.dat}.
 *
 * <p>The codes are those of vanilla's key bindings: LWJGL's code of a key, or the number of a mouse button minus 100.
 */
final class KeyNames {
	/** What vanilla subtracts from the number of a mouse button, counted from 0. */
	private static final int MOUSE_OFFSET = 100;
	private static final String KEYBOARD_PREFIX = "key.keyboard.";
	private static final String MOUSE_PREFIX = "key.mouse.";
	/** Mouse buttons without a name of their own are numbered, and the first of them is the fourth. */
	private static final int FIRST_NUMBERED_BUTTON = 3;
	private static final int MOUSE_BUTTONS = 16;
	private static final ImmutableBiMap<String, Integer> CODES = codes();

	private KeyNames() {
	}

	/** The code of the key with this name, or {@code null} if 1.8.9 does not know the key. */
	static Integer code(final String name) {
		return CODES.get(name);
	}

	/** The name of the key with this code, or {@code null} if there is none. */
	static String name(final int code) {
		return CODES.inverse().get(code);
	}

	/** The code of a mouse button, counted from 0. */
	static int mouseButton(final int button) {
		return button - MOUSE_OFFSET;
	}

	private static ImmutableBiMap<String, Integer> codes() {
		ImmutableBiMap.Builder<String, Integer> codes = ImmutableBiMap.builder();
		codes.put(MOUSE_PREFIX + "left", mouseButton(0));
		codes.put(MOUSE_PREFIX + "right", mouseButton(1));
		codes.put(MOUSE_PREFIX + "middle", mouseButton(2));
		for (int button = FIRST_NUMBERED_BUTTON; button < MOUSE_BUTTONS; button++) {
			codes.put(MOUSE_PREFIX + (button + 1), mouseButton(button));
		}

		for (char letter = 'a'; letter <= 'z'; letter++) {
			key(codes, String.valueOf(letter), Keyboard.getKeyIndex(String.valueOf(Character.toUpperCase(letter))));
		}
		for (char digit = '0'; digit <= '9'; digit++) {
			key(codes, String.valueOf(digit), Keyboard.getKeyIndex(String.valueOf(digit)));
			key(codes, "keypad." + digit, Keyboard.getKeyIndex("NUMPAD" + digit));
		}
		for (int number = 1; number <= 19; number++) {
			key(codes, "f" + number, Keyboard.getKeyIndex("F" + number));
		}
		key(codes, "left.shift", Keyboard.KEY_LSHIFT);
		key(codes, "right.shift", Keyboard.KEY_RSHIFT);
		key(codes, "left.control", Keyboard.KEY_LCONTROL);
		key(codes, "right.control", Keyboard.KEY_RCONTROL);
		key(codes, "left.alt", Keyboard.KEY_LMENU);
		key(codes, "right.alt", Keyboard.KEY_RMENU);
		key(codes, "left.win", Keyboard.KEY_LMETA);
		key(codes, "right.win", Keyboard.KEY_RMETA);
		key(codes, "application", Keyboard.KEY_APPS);
		key(codes, "escape", Keyboard.KEY_ESCAPE);
		key(codes, "enter", Keyboard.KEY_RETURN);
		key(codes, "backspace", Keyboard.KEY_BACK);
		key(codes, "tab", Keyboard.KEY_TAB);
		key(codes, "space", Keyboard.KEY_SPACE);
		key(codes, "caps.lock", Keyboard.KEY_CAPITAL);
		key(codes, "minus", Keyboard.KEY_MINUS);
		key(codes, "equal", Keyboard.KEY_EQUALS);
		key(codes, "left.bracket", Keyboard.KEY_LBRACKET);
		key(codes, "right.bracket", Keyboard.KEY_RBRACKET);
		key(codes, "semicolon", Keyboard.KEY_SEMICOLON);
		key(codes, "apostrophe", Keyboard.KEY_APOSTROPHE);
		key(codes, "grave.accent", Keyboard.KEY_GRAVE);
		key(codes, "backslash", Keyboard.KEY_BACKSLASH);
		key(codes, "comma", Keyboard.KEY_COMMA);
		key(codes, "period", Keyboard.KEY_PERIOD);
		key(codes, "slash", Keyboard.KEY_SLASH);
		key(codes, "print.screen", Keyboard.KEY_SYSRQ);
		key(codes, "scroll.lock", Keyboard.KEY_SCROLL);
		key(codes, "pause", Keyboard.KEY_PAUSE);
		key(codes, "insert", Keyboard.KEY_INSERT);
		key(codes, "delete", Keyboard.KEY_DELETE);
		key(codes, "home", Keyboard.KEY_HOME);
		key(codes, "end", Keyboard.KEY_END);
		key(codes, "page.up", Keyboard.KEY_PRIOR);
		key(codes, "page.down", Keyboard.KEY_NEXT);
		key(codes, "up", Keyboard.KEY_UP);
		key(codes, "down", Keyboard.KEY_DOWN);
		key(codes, "left", Keyboard.KEY_LEFT);
		key(codes, "right", Keyboard.KEY_RIGHT);
		key(codes, "num.lock", Keyboard.KEY_NUMLOCK);
		key(codes, "keypad.divide", Keyboard.KEY_DIVIDE);
		key(codes, "keypad.multiply", Keyboard.KEY_MULTIPLY);
		key(codes, "keypad.subtract", Keyboard.KEY_SUBTRACT);
		key(codes, "keypad.add", Keyboard.KEY_ADD);
		key(codes, "keypad.enter", Keyboard.KEY_NUMPADENTER);
		key(codes, "keypad.period", Keyboard.KEY_DECIMAL);
		key(codes, "keypad.equal", Keyboard.KEY_NUMPADEQUALS);
		key(codes, "keypad.comma", Keyboard.KEY_NUMPADCOMMA);
		return codes.build();
	}

	private static void key(final ImmutableBiMap.Builder<String, Integer> codes, final String name, final int code) {
		codes.put(KEYBOARD_PREFIX + name, code);
	}
}
