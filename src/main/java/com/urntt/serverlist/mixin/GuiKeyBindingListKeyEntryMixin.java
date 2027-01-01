package com.urntt.serverlist.mixin;

import com.urntt.serverlist.ServerListKeyBindings;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiKeyBindingList;
import net.minecraft.client.settings.KeyBinding;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/**
 * Keeps the Controls screen from marking serverlist's server list bindings as conflicting with in-game bindings on the
 * same key. They never act in the same place: the server list bindings only work inside the server list. Conflicts
 * among the server list bindings themselves are still shown.
 */
@Mixin(GuiKeyBindingList.KeyEntry.class)
abstract class GuiKeyBindingListKeyEntryMixin {
	@Shadow
	@Final
	private KeyBinding keybinding;

	/** Changes the value vanilla stores when it has found another binding with the same key. */
	@ModifyVariable(method = "drawEntry", at = @At(value = "STORE", ordinal = 1), ordinal = 2)
	private boolean serverlist$ignoreScreenOnlyConflicts(final boolean conflicts) {
		boolean screenOnly = ServerListKeyBindings.isScreenOnly(this.keybinding);
		for (KeyBinding other : Minecraft.getMinecraft().gameSettings.keyBindings) {
			if (other != this.keybinding && other.getKeyCode() == this.keybinding.getKeyCode()
					&& ServerListKeyBindings.isScreenOnly(other) == screenOnly) {
				return conflicts;
			}
		}
		return false;
	}
}
