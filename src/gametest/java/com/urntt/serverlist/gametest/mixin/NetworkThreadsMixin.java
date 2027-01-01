package com.urntt.serverlist.gametest.mixin;

import com.urntt.serverlist.gametest.SlowNetworkThreads;
import io.netty.channel.nio.NioEventLoopGroup;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Delays the creation of the network threads of the pings for {@link SlowNetworkThreads}. */
@Mixin(targets = "net.minecraft.network.NetworkManager$1")
abstract class NetworkThreadsMixin {
	@Inject(method = "load()Lio/netty/channel/nio/NioEventLoopGroup;", at = @At("HEAD"))
	private void serverlistGametest$createSlowly(final CallbackInfoReturnable<NioEventLoopGroup> cir) {
		SlowNetworkThreads.create();
	}
}
