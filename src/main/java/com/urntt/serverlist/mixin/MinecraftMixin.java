package com.urntt.serverlist.mixin;

import com.urntt.serverlist.automation.SimulatedInput;
import com.urntt.serverlist.reconnect.FailedAttempts;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiDisconnected;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.settings.GameSettings;
import org.lwjgl.opengl.Display;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Shows failed connection attempts reliably, which automatic reconnecting depends on, and lets the keys and mouse
 * buttons that the join actions press work while the game's window is in the background.
 *
 * <p>Vanilla starts to connect while it still creates the connecting screen, and shows the reason of a failure from the
 * thread that connects. If the attempt fails at once, the main thread can open the connecting screen after that, which
 * then stays open forever. Showing the reason from the main thread keeps the order.
 */
@Mixin(Minecraft.class)
abstract class MinecraftMixin {
	@Shadow
	public GameSettings gameSettings;
	@Shadow
	public GuiScreen currentScreen;

	@Inject(method = "displayGuiScreen", at = @At("HEAD"), cancellable = true)
	private void serverlist$showFailureInOrder(final GuiScreen screen, final CallbackInfo ci) {
		if (screen instanceof GuiDisconnected && FailedAttempts.showLater((Minecraft) (Object) this, (GuiDisconnected) screen)) {
			ci.cancel();
		}
	}

	/** Vanilla opens the pause menu by itself while the window is in the background, which would release the keys. */
	@Inject(method = "displayInGameMenu", at = @At("HEAD"), cancellable = true)
	private void serverlist$holdBackPause(final CallbackInfo ci) {
		if (!Display.isActive() && SimulatedInput.isActive()) {
			ci.cancel();
		}
	}

	@Inject(
			method = "displayInGameMenu",
			at = @At(
					value = "INVOKE",
					target = "Lnet/minecraft/client/Minecraft;displayGuiScreen(Lnet/minecraft/client/gui/GuiScreen;)V",
					shift = At.Shift.AFTER))
	private void serverlist$rememberPause(final CallbackInfo ci) {
		if (!Display.isActive()) {
			SimulatedInput.pausedInBackground(this.currentScreen);
		}
	}

	/** Vanilla only mines on while the cursor is grabbed, which it cannot be in the background. */
	@ModifyArg(
			method = "runTick",
			at = @At(value = "INVOKE", target = "Lnet/minecraft/client/Minecraft;sendClickBlockToController(Z)V"))
	private boolean serverlist$mineInBackground(final boolean mining) {
		return mining
				|| SimulatedInput.isActive() && this.currentScreen == null && this.gameSettings.keyBindAttack.isKeyDown();
	}
}
