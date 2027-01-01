package com.urntt.serverlist.mixin;

import java.util.List;
import net.minecraft.client.settings.KeyBinding;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(KeyBinding.class)
public interface KeyBindingAccessor {
	/** The key bindings that react to the keys pressed in game. The Controls screen has a list of its own. */
	@Accessor("keybindArray")
	static List<KeyBinding> serverlist$all() {
		throw new AssertionError();
	}
}
