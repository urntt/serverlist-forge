package com.urntt.serverlist.automation;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collection;
import java.util.Collections;
import java.util.List;
import java.util.Optional;
import java.util.regex.Pattern;
import java.util.stream.Collectors;
import net.minecraft.client.settings.GameSettings;
import org.lwjgl.input.Keyboard;

/**
 * A key or mouse button, and the Shift, Ctrl and Alt keys to hold while pressing it. Immutable.
 *
 * <p>Keys and mouse buttons are numbered like in vanilla's key bindings. A combo is saved as the {@link KeyNames} of the
 * keys, for example {@code key.keyboard.left.shift+key.mouse.right}.
 */
public final class InputCombo {
	private static final String SEPARATOR = "+";
	/** The keys that count as modifiers, in the order they are pressed. */
	static final List<Integer> MODIFIERS = Collections.unmodifiableList(Arrays.asList(Keyboard.KEY_LSHIFT, Keyboard.KEY_RSHIFT,
			Keyboard.KEY_LCONTROL, Keyboard.KEY_RCONTROL, Keyboard.KEY_LMENU, Keyboard.KEY_RMENU));

	private final List<Integer> modifiers;
	private final int key;

	private InputCombo(final List<Integer> modifiers, final int key) {
		this.modifiers = Collections.unmodifiableList(new ArrayList<>(modifiers));
		this.key = key;
	}

	/**
	 * What the player pressed, or nothing if the key has no name.
	 *
	 * @param held the modifiers that are down, which can include {@code key}
	 */
	static Optional<InputCombo> pressed(final int key, final Collection<Integer> held) {
		if (KeyNames.name(key) == null) {
			return Optional.empty();
		}
		List<Integer> modifiers = MODIFIERS.stream().filter(modifier -> modifier != key && held.contains(modifier))
				.collect(Collectors.toList());
		return Optional.of(new InputCombo(modifiers, key));
	}

	/** Reads a saved value, or returns nothing if it does not name keys. */
	static Optional<InputCombo> parse(final String value) {
		List<Integer> codes = new ArrayList<>();
		for (String name : value.split(Pattern.quote(SEPARATOR), -1)) {
			Integer code = KeyNames.code(name);
			if (code == null) {
				return Optional.empty();
			}
			codes.add(code);
		}
		int key = codes.remove(codes.size() - 1);
		return MODIFIERS.containsAll(codes) ? Optional.of(new InputCombo(codes, key)) : Optional.empty();
	}

	/** The value to save. */
	String serialize() {
		return this.keys().stream().map(KeyNames::name).collect(Collectors.joining(SEPARATOR));
	}

	/** The names of the keys as vanilla's Controls screen shows them. */
	String label() {
		return this.keys().stream().map(GameSettings::getKeyDisplayString).collect(Collectors.joining(" + "));
	}

	boolean isMouseButton() {
		return this.key < 0;
	}

	int key() {
		return this.key;
	}

	/** The keys to hold while the other one is pressed, in the order they are pressed. */
	List<Integer> modifiers() {
		return this.modifiers;
	}

	/** All keys in the order they are pressed. */
	List<Integer> keys() {
		List<Integer> keys = new ArrayList<>(this.modifiers);
		keys.add(this.key);
		return keys;
	}
}
