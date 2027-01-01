package com.urntt.serverlist.mixin;

import com.urntt.serverlist.reconnect.DisconnectedScreenExt;
import com.urntt.serverlist.reconnect.ReconnectControls;
import com.urntt.serverlist.ui.WidgetListScreen;
import net.minecraft.client.gui.GuiButton;
import net.minecraft.client.gui.GuiDisconnected;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.resources.I18n;
import net.minecraft.util.IChatComponent;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Adds the Reconnect button above vanilla's button that leads back to the server list.
 */
@Mixin(GuiDisconnected.class)
abstract class GuiDisconnectedMixin extends GuiScreen implements DisconnectedScreenExt {
	@Shadow
	private IChatComponent message;

	@Shadow
	@Final
	private GuiScreen parentScreen;

	@Unique
	private ReconnectControls serverlist$reconnectControls;

	@Unique
	private boolean serverlist$shown;

	/** Vanilla creates its button again when the window is resized. The countdown goes on then. */
	@Inject(method = "initGui", at = @At("TAIL"))
	private void serverlist$addReconnectButton(final CallbackInfo ci) {
		if (!this.serverlist$shown) {
			this.serverlist$shown = true;
			this.serverlist$reconnectControls = ReconnectControls.create(this.mc, this.parentScreen, this.message);
		}
		if (this.serverlist$reconnectControls != null) {
			this.serverlist$reconnectControls.addTo(this.buttonList, this.buttonList.get(0), this.height);
		}
	}

	@Inject(method = "actionPerformed", at = @At("HEAD"))
	private void serverlist$pressReconnectButton(final GuiButton button, final CallbackInfo ci) {
		if (this.serverlist$reconnectControls != null) {
			this.serverlist$reconnectControls.buttonPressed(button);
		}
	}

	@Inject(method = "drawScreen", at = @At("TAIL"))
	private void serverlist$drawTooltip(final int mouseX, final int mouseY, final float partialTicks, final CallbackInfo ci) {
		if (this.serverlist$reconnectControls != null && this.serverlist$reconnectControls.hoversStopButton()) {
			this.drawHoveringText(this.fontRendererObj.listFormattedStringToWidth(
					I18n.format(ReconnectControls.STOP_TOOLTIP_KEY), WidgetListScreen.TOOLTIP_WIDTH), mouseX, mouseY);
		}
	}

	@Override
	public ReconnectControls serverlist$reconnectControls() {
		return this.serverlist$reconnectControls;
	}

	@Override
	public void serverlist$tick() {
		if (this.serverlist$reconnectControls != null) {
			this.serverlist$reconnectControls.tick();
		}
	}
}
