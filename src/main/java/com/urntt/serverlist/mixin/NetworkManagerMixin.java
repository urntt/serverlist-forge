package com.urntt.serverlist.mixin;

import net.minecraft.network.NetworkManager;
import net.minecraft.util.IChatComponent;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Keeps the reason the server gave for a disconnect, which automatic reconnecting depends on.
 *
 * <p>Vanilla closes the connection on the network thread and stores the reason only afterwards. If the game's main
 * thread notices the closed connection in between, it shows the generic "Disconnected" and the reason is lost. Storing
 * it before closing leaves no such gap; vanilla then stores the same reason again.
 */
@Mixin(NetworkManager.class)
abstract class NetworkManagerMixin {
	@Shadow
	private IChatComponent terminationReason;

	@Inject(
			method = "closeChannel",
			at = @At(value = "INVOKE", target = "Lio/netty/channel/Channel;close()Lio/netty/channel/ChannelFuture;", remap = false))
	private void serverlist$storeReasonBeforeClosing(final IChatComponent reason, final CallbackInfo ci) {
		this.terminationReason = reason;
	}
}
