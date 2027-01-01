package com.urntt.serverlist.mixin;

import com.urntt.serverlist.automation.SimulatedInput;
import net.minecraft.client.gui.GuiScreen;
import org.lwjgl.input.Keyboard;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Vanilla and mods ask here whether Shift, Ctrl or Alt is down, for example when dropping an item. This makes the keys
 * that the join actions press count.
 */
@Mixin(GuiScreen.class)
abstract class GuiScreenMixin {
	@Inject(method = "isShiftKeyDown", at = @At("HEAD"), cancellable = true)
	private static void serverlist$isShiftKeyDown(final CallbackInfoReturnable<Boolean> cir) {
		if (SimulatedInput.isAnyPressed(Keyboard.KEY_LSHIFT, Keyboard.KEY_RSHIFT)) {
			cir.setReturnValue(true);
		}
	}

	/** Also on macOS, where vanilla looks at the Command keys, which no join action can hold. */
	@Inject(method = "isCtrlKeyDown", at = @At("HEAD"), cancellable = true)
	private static void serverlist$isCtrlKeyDown(final CallbackInfoReturnable<Boolean> cir) {
		if (SimulatedInput.isAnyPressed(Keyboard.KEY_LCONTROL, Keyboard.KEY_RCONTROL)) {
			cir.setReturnValue(true);
		}
	}

	@Inject(method = "isAltKeyDown", at = @At("HEAD"), cancellable = true)
	private static void serverlist$isAltKeyDown(final CallbackInfoReturnable<Boolean> cir) {
		if (SimulatedInput.isAnyPressed(Keyboard.KEY_LMENU, Keyboard.KEY_RMENU)) {
			cir.setReturnValue(true);
		}
	}
}
