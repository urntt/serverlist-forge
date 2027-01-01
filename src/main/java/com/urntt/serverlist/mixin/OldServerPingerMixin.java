package com.urntt.serverlist.mixin;

import com.urntt.serverlist.ServerListMod;
import com.urntt.serverlist.ping.LiteralAddresses;
import com.urntt.serverlist.ping.PingerThreads;
import io.netty.bootstrap.Bootstrap;
import io.netty.channel.ChannelFuture;
import java.net.InetAddress;
import net.minecraft.client.network.OldServerPinger;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.Redirect;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Keeps server list pings of literal IP addresses from performing a reverse DNS lookup, and the pings that start during
 * the first one from failing.
 */
@Mixin(OldServerPinger.class)
abstract class OldServerPingerMixin {
	@Inject(method = "ping", at = @At("HEAD"))
	private void serverlist$awaitNetworkThreads(final CallbackInfo ci) {
		if (ServerListMod.settings().fasterServerPings()) {
			PingerThreads.awaitNetworkThreads();
		}
	}

	@ModifyArg(
			method = "ping",
			at = @At(
					value = "INVOKE",
					target = "Lnet/minecraft/network/NetworkManager;createNetworkManagerAndConnect(Ljava/net/InetAddress;IZ)Lnet/minecraft/network/NetworkManager;"))
	private InetAddress serverlist$skipReverseDns(final InetAddress address) {
		return ServerListMod.settings().skipReverseDnsForIpAddresses() ? LiteralAddresses.withLiteralHostName(address) : address;
	}

	/**
	 * If a server does not answer the ping, vanilla tries the ping of old versions on the game's main thread, where the
	 * lookup freezes the game. The address is only resolved inside of this call, so the call itself has to change.
	 */
	@Redirect(
			method = "tryCompatibilityPing",
			at = @At(value = "INVOKE", target = "Lio/netty/bootstrap/Bootstrap;connect(Ljava/lang/String;I)Lio/netty/channel/ChannelFuture;", remap = false))
	private ChannelFuture serverlist$skipReverseDnsOfOldPing(final Bootstrap bootstrap, final String host, final int port) {
		return ServerListMod.settings().skipReverseDnsForIpAddresses()
				? bootstrap.connect(LiteralAddresses.resolve(host, port)) : bootstrap.connect(host, port);
	}
}
