package com.urntt.serverlist.mixin;

import com.urntt.serverlist.ServerListMod;
import com.urntt.serverlist.multiplayer.PingDisplay;
import com.urntt.serverlist.multiplayer.ServerFilter;
import com.urntt.serverlist.ping.PingerThreads;
import java.util.concurrent.ThreadPoolExecutor;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiMultiplayer;
import net.minecraft.client.gui.ServerListEntryNormal;
import net.minecraft.client.multiplayer.ServerData;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Changes to saved server entries:
 *
 * <ul>
 *   <li>While the search filter is active, clicks never reach vanilla's move buttons or other mods' drag-and-drop
 *       handlers, because they all treat the visible position as the saved position.</li>
 *   <li>The latency is shown next to the player count.</li>
 *   <li>The pinger thread pool is adjusted before each ping, so the "faster server pings" setting applies
 *       immediately.</li>
 * </ul>
 */
@Mixin(ServerListEntryNormal.class)
abstract class ServerListEntryNormalMixin {
	/** The part of the server icon that joins the server. */
	@Unique
	private static final int JOIN_BUTTON_LEFT = 16;
	@Unique
	private static final int JOIN_BUTTON_RIGHT = 32;
	/** Longest time in milliseconds between the two presses of a double click. */
	@Unique
	private static final long DOUBLE_CLICK_TIME = 250L;

	@Shadow
	@Final
	private static ThreadPoolExecutor field_148302_b;

	@Shadow
	@Final
	private GuiMultiplayer owner;

	@Shadow
	@Final
	private Minecraft mc;

	@Shadow
	@Final
	private ServerData server;

	/** When the entry was last clicked. */
	@Shadow
	private long field_148298_f;

	/**
	 * Handles clicks itself while the filter is active, doing only what vanilla does apart from moving: joining from the
	 * icon or on a double click, and selecting the entry.
	 */
	@Inject(method = "mousePressed", at = @At("HEAD"), cancellable = true)
	private void serverlist$clickWithoutMoving(
			final int row, final int mouseX, final int mouseY, final int mouseButton, final int relativeX, final int relativeY,
			final CallbackInfoReturnable<Boolean> cir) {
		if (!ServerFilter.isActive(((GuiMultiplayerAccessor) this.owner).serverlist$list())) {
			return;
		}

		long now = Minecraft.getSystemTime();
		boolean pressesJoin = relativeX > JOIN_BUTTON_LEFT && relativeX < JOIN_BUTTON_RIGHT;
		boolean joins = pressesJoin || now - this.field_148298_f < DOUBLE_CLICK_TIME;
		this.field_148298_f = now;
		this.owner.selectServer(row);
		if (joins) {
			this.owner.connectToSelected();
		}
		cir.setReturnValue(pressesJoin);
	}

	/** Vanilla starts a server's ping when it first draws the server. */
	@Inject(method = "drawEntry", at = @At("HEAD"))
	private void serverlist$configurePingerThreads(final CallbackInfo ci) {
		if (!this.server.field_78841_f) {
			PingerThreads.configure(field_148302_b, ServerListMod.settings().fasterServerPings());
		}
	}

	@Inject(method = "drawEntry", at = @At("TAIL"))
	private void serverlist$drawLatency(
			final int row, final int x, final int y, final int width, final int height, final int mouseX, final int mouseY,
			final boolean hovered, final CallbackInfo ci) {
		if (ServerListMod.settings().showPingMs()) {
			PingDisplay.draw(this.mc.fontRendererObj, this.server, x, y, width);
		}
	}
}
