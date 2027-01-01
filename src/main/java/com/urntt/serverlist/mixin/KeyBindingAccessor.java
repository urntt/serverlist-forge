package com.urntt.serverlist.mixin;

import java.util.List;
import net.minecraft.client.settings.KeyBinding;
import net.minecraft.util.IntHashMap;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(KeyBinding.class)
public interface KeyBindingAccessor {
	/** The key bindings that react to the keys pressed in game. The Controls screen has a list of its own. */
	@Accessor("keybindArray")
	static List<KeyBinding> serverlist$all() {
		throw new AssertionError();
	}

	/** The one key binding that reacts to each key. */
	@Accessor("hash")
	static IntHashMap<KeyBinding> serverlist$byKey() {
		throw new AssertionError();
	}

	/** Changes how often the key was pressed since the game last looked. */
	@Accessor("pressTime")
	void serverlist$setPresses(int presses);
}
