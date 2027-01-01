package com.urntt.serverlist;

import com.urntt.serverlist.mixin.KeyBindingAccessor;
import java.util.Arrays;
import java.util.List;
import net.minecraft.client.settings.KeyBinding;
import net.minecraftforge.fml.client.registry.ClientRegistry;
import org.lwjgl.input.Keyboard;

/**
 * The mod's key bindings. They are listed in vanilla's Controls screen under the "Server List" category.
 *
 * <p>In 1.8.9, the game only lets one key binding react to a key. The bindings that act inside the server list are
 * therefore taken out of the game's own handling: vanilla still lists, changes and saves them, but the right mouse
 * button and the Delete key keep working for the binding the player uses them for while playing.
 */
public final class ServerListKeyBindings {
	public static final String CATEGORY = "key.category.serverlist.general";
	public static final String EDIT_NAME = "key.serverlist.edit";
	public static final String DELETE_NAME = "key.serverlist.delete";
	public static final String OPEN_NAME = "key.serverlist.open";
	public static final String OPEN_CONFIG_NAME = "key.serverlist.openConfig";
	/** What vanilla adds to the number of a mouse button to store it as a key code. */
	private static final int MOUSE_KEY_CODE_OFFSET = -100;
	private static final int RIGHT_MOUSE_BUTTON = 1;

	private static final KeyBinding EDIT = new KeyBinding(EDIT_NAME, MOUSE_KEY_CODE_OFFSET + RIGHT_MOUSE_BUTTON, CATEGORY);
	private static final KeyBinding DELETE = new KeyBinding(DELETE_NAME, Keyboard.KEY_DELETE, CATEGORY);
	private static final KeyBinding OPEN = new KeyBinding(OPEN_NAME, Keyboard.KEY_NONE, CATEGORY);
	private static final KeyBinding OPEN_CONFIG = new KeyBinding(OPEN_CONFIG_NAME, Keyboard.KEY_NONE, CATEGORY);
	private static final List<KeyBinding> SCREEN_ONLY = Arrays.asList(EDIT, DELETE);

	private ServerListKeyBindings() {
	}

	static void register() {
		for (KeyBinding binding : Arrays.asList(EDIT, DELETE, OPEN, OPEN_CONFIG)) {
			ClientRegistry.registerKeyBinding(binding);
		}
		KeyBindingAccessor.serverlist$all().removeAll(SCREEN_ONLY);
		KeyBinding.resetKeyBindingArrayAndHash();
	}

	/** Opens the Edit Server Info screen for the hovered (mouse) or selected (keyboard) server. */
	public static KeyBinding edit() {
		return EDIT;
	}

	/** Asks to delete the hovered (mouse) or selected (keyboard) server. */
	public static KeyBinding delete() {
		return DELETE;
	}

	/** Opens the server list while playing. */
	public static KeyBinding open() {
		return OPEN;
	}

	/** Opens the configuration screen while playing. */
	public static KeyBinding openConfig() {
		return OPEN_CONFIG;
	}

	/**
	 * Whether {@code binding} only acts inside the server list. Such bindings never fire in game, so they do not
	 * conflict with in-game bindings on the same key.
	 */
	public static boolean isScreenOnly(final KeyBinding binding) {
		return SCREEN_ONLY.contains(binding);
	}

	/** Whether {@code binding} is bound to the key a screen received. */
	public static boolean matchesKey(final KeyBinding binding, final int keyCode) {
		return keyCode != Keyboard.KEY_NONE && binding.getKeyCode() == keyCode;
	}

	/** Whether {@code binding} is bound to the mouse button a screen received. */
	public static boolean matchesMouse(final KeyBinding binding, final int mouseButton) {
		return binding.getKeyCode() == MOUSE_KEY_CODE_OFFSET + mouseButton;
	}
}
