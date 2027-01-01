package com.urntt.serverlist.gametest.mixin;

import com.urntt.serverlist.gametest.ConnectionRecorder;
import java.net.InetAddress;
import net.minecraft.network.NetworkManager;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Records the address of every connection before the network library looks at it.
 */
@Mixin(NetworkManager.class)
abstract class NetworkManagerMixin {
	@Inject(method = "createNetworkManagerAndConnect", at = @At("HEAD"))
	private static void serverlistGametest$recordAddress(
			final InetAddress address, final int port, final boolean nativeTransport, final CallbackInfoReturnable<NetworkManager> cir) {
		ConnectionRecorder.ADDRESSES.add(address.toString());
	}
}
