package com.urntt.serverlist.mixin;

import com.urntt.serverlist.ServerListMod;
import com.urntt.serverlist.ping.LiteralAddresses;
import java.net.InetAddress;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

/**
 * Keeps connecting to a literal IP address from performing a reverse DNS lookup. This is the thread that vanilla's
 * connect screen starts. It changes the variable instead of the call's argument, because vanilla removes this address
 * from the message it shows when the connection fails.
 */
@Mixin(targets = "net.minecraft.client.multiplayer.GuiConnecting$1")
abstract class GuiConnectingThreadMixin {
	/** Vanilla first sets the variable to {@code null} and then to the resolved address. */
	@ModifyVariable(method = "run", at = @At(value = "STORE", ordinal = 1), ordinal = 0, remap = false)
	private InetAddress serverlist$skipReverseDns(final InetAddress address) {
		return ServerListMod.settings().skipReverseDnsForIpAddresses() ? LiteralAddresses.withLiteralHostName(address) : address;
	}
}
