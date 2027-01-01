package com.urntt.serverlist.mixin;

import com.urntt.serverlist.reconnect.FailedAttempts;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiDisconnected;
import net.minecraft.client.gui.GuiScreen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Shows failed connection attempts reliably, which automatic reconnecting depends on.
 *
 * <p>Vanilla starts to connect while it still creates the connecting screen, and shows the reason of a failure from the
 * thread that connects. If the attempt fails at once, the main thread can open the connecting screen after that, which
 * then stays open forever. Showing the reason from the main thread keeps the order.
 */
@Mixin(Minecraft.class)
abstract class MinecraftMixin {
	@Inject(method = "displayGuiScreen", at = @At("HEAD"), cancellable = true)
	private void serverlist$showFailureInOrder(final GuiScreen screen, final CallbackInfo ci) {
		if (screen instanceof GuiDisconnected && FailedAttempts.showLater((Minecraft) (Object) this, (GuiDisconnected) screen)) {
			ci.cancel();
		}
	}
}
