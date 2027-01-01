package com.urntt.serverlist.gametest.mixin;

import com.urntt.serverlist.gametest.SlowServers;
import java.net.UnknownHostException;
import net.minecraft.client.multiplayer.ServerData;
import net.minecraft.client.network.OldServerPinger;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Holds the pings of {@link SlowServers}, which then fail like those of a server whose address does not exist.
 */
@Mixin(OldServerPinger.class)
abstract class OldServerPingerMixin {
	@Inject(method = "ping", at = @At("HEAD"))
	private void serverlistGametest$holdSlowPing(final ServerData server, final CallbackInfo ci) throws UnknownHostException {
		if (server.serverIP.endsWith(SlowServers.HOST_SUFFIX)) {
			try {
				SlowServers.gate().await();
			} catch (InterruptedException e) {
				Thread.currentThread().interrupt();
			}
			throw new UnknownHostException(server.serverIP);
		}
	}
}
