package com.urntt.serverlist.mixin;

import com.urntt.serverlist.automation.ServerAutomation;
import com.urntt.serverlist.automation.ServerDataExt;
import net.minecraft.client.multiplayer.ServerData;
import net.minecraft.nbt.NBTTagCompound;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Attaches the per-server settings to a server and saves them with it in {@code servers.dat}.
 */
@Mixin(ServerData.class)
abstract class ServerDataMixin implements ServerDataExt {
	@Unique
	private ServerAutomation serverlist$automation = ServerAutomation.DEFAULT;

	@Inject(method = "getNBTCompound", at = @At("RETURN"))
	private void serverlist$writeAutomation(final CallbackInfoReturnable<NBTTagCompound> cir) {
		this.serverlist$automation.write(cir.getReturnValue());
	}

	@Inject(method = "getServerDataFromNBTCompound", at = @At("RETURN"))
	private static void serverlist$readAutomation(final NBTTagCompound tag, final CallbackInfoReturnable<ServerData> cir) {
		ServerData server = cir.getReturnValue();
		ServerAutomation.read(tag, server.serverName).applyTo(server);
	}

	/** Vanilla uses this to hand a server to the Edit Server screen, and to take the edited server back. */
	@Inject(method = "copyFrom", at = @At("TAIL"))
	private void serverlist$copyAutomation(final ServerData other, final CallbackInfo ci) {
		this.serverlist$automation = ServerAutomation.of(other);
	}

	@Override
	public ServerAutomation serverlist$automation() {
		return this.serverlist$automation;
	}

	@Override
	public void serverlist$setAutomation(final ServerAutomation automation) {
		this.serverlist$automation = automation;
	}
}
