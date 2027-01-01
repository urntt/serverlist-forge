package com.urntt.serverlist.mixin;

import com.urntt.serverlist.automation.ServerSession;
import net.minecraft.client.multiplayer.GuiConnecting;
import net.minecraft.client.multiplayer.ServerData;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyArg;

/**
 * Remembers which server the player connects to. The handlers change nothing: they run before vanilla connects on another
 * thread, which can fail before the constructor is done, and mixins can only inject at the end of a constructor.
 */
@Mixin(GuiConnecting.class)
abstract class GuiConnectingMixin {
	@ModifyArg(
			method = "<init>(Lnet/minecraft/client/gui/GuiScreen;Lnet/minecraft/client/Minecraft;Lnet/minecraft/client/multiplayer/ServerData;)V",
			at = @At(value = "INVOKE", target = "Lnet/minecraft/client/Minecraft;setServerData(Lnet/minecraft/client/multiplayer/ServerData;)V"))
	private ServerData serverlist$startSession(final ServerData server) {
		ServerSession.start(server);
		return server;
	}

	/** Forge connects this way for the {@code --server} launch argument if the server does not answer at first. */
	@ModifyArg(
			method = "<init>(Lnet/minecraft/client/gui/GuiScreen;Lnet/minecraft/client/Minecraft;Ljava/lang/String;I)V",
			at = @At(value = "INVOKE", target = "Lnet/minecraft/client/multiplayer/GuiConnecting;connect(Ljava/lang/String;I)V"),
			index = 0)
	private String serverlist$startSessionWithoutServer(final String host, final int port) {
		ServerSession.start(host, port);
		return host;
	}
}
