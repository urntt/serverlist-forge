package com.urntt.serverlist.mixin;

import com.urntt.serverlist.ServerListMod;
import com.urntt.serverlist.multiplayer.ServerDragHandler;
import com.urntt.serverlist.multiplayer.ServerFilter;
import com.urntt.serverlist.multiplayer.ServerListActions;
import com.urntt.serverlist.multiplayer.ServerListScreenExt;
import com.urntt.serverlist.multiplayer.ServerSearchBox;
import com.urntt.serverlist.multiplayer.ServerSelectionListExt;
import com.urntt.serverlist.multiplayer.WorldSwitch;
import net.minecraft.client.gui.GuiMultiplayer;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.gui.GuiTextField;
import net.minecraft.client.gui.ServerSelectionList;
import net.minecraft.client.multiplayer.ServerData;
import org.lwjgl.input.Mouse;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.ModifyArg;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/**
 * Adds the search box, the edit and delete bindings and drag-and-drop to the server list, and leaves the current world
 * before joining a server from a list that was opened in game.
 *
 * <p>Vanilla uses a server's place in the visible list as its place in the saved list. While the search box hides
 * servers, that is wrong, so moving servers is off then, and deleting looks the server up.
 */
@Mixin(GuiMultiplayer.class)
abstract class GuiMultiplayerMixin extends GuiScreen implements ServerListScreenExt {
	@Shadow
	private ServerSelectionList serverListSelector;

	@Unique
	private GuiTextField serverlist$searchBox;

	@Unique
	private final ServerDragHandler serverlist$dragHandler = new ServerDragHandler((GuiMultiplayer) (Object) this);

	/** Vanilla runs {@code initGui} when the screen is opened, when the player comes back to it, and on every resize. */
	@Inject(method = "initGui", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/GuiMultiplayer;createButtons()V"))
	private void serverlist$addSearchBox(final CallbackInfo ci) {
		this.serverlist$dragHandler.reset();
		if (!ServerListMod.settings().searchBox()) {
			this.serverlist$searchBox = null;
			((ServerSelectionListExt) this.serverListSelector).serverlist$setQuery("");
			return;
		}
		if (this.serverlist$searchBox == null) {
			this.serverlist$searchBox = ServerSearchBox.create(this.fontRendererObj);
		}
		ServerSearchBox.place(this.serverlist$searchBox, (GuiMultiplayer) (Object) this);
		this.serverListSelector.setDimensions(
				this.width, this.height, this.serverListSelector.top, this.serverListSelector.bottom - ServerSearchBox.ROW_HEIGHT);
	}

	/** Draws the search box after the list and before vanilla's buttons and tooltips. */
	@Inject(method = "drawScreen", at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/GuiScreen;drawScreen(IIF)V"))
	private void serverlist$drawSearchBox(final int mouseX, final int mouseY, final float partialTicks, final CallbackInfo ci) {
		if (this.serverlist$searchBox != null) {
			ServerSearchBox.draw(this.serverlist$searchBox, this.fontRendererObj);
		}
	}

	@Inject(method = "updateScreen", at = @At("HEAD"))
	private void serverlist$tick(final CallbackInfo ci) {
		if (this.serverlist$searchBox != null) {
			this.serverlist$searchBox.updateCursorCounter();
		}
		this.serverlist$dragHandler.tick();
	}

	@Inject(method = "keyTyped", at = @At("HEAD"), cancellable = true)
	private void serverlist$keyPressed(final char typedChar, final int keyCode, final CallbackInfo ci) {
		if (ServerListActions.keyPressed((GuiMultiplayer) (Object) this, typedChar, keyCode)) {
			ci.cancel();
		}
	}

	@Inject(method = "mouseClicked", at = @At("HEAD"), cancellable = true)
	private void serverlist$mousePressed(final int mouseX, final int mouseY, final int mouseButton, final CallbackInfo ci) {
		if (ServerListActions.mousePressed((GuiMultiplayer) (Object) this, mouseX, mouseY, mouseButton)) {
			ci.cancel();
			return;
		}
		if (this.serverlist$searchBox != null) {
			this.serverlist$searchBox.mouseClicked(mouseX, mouseY, mouseButton);
		}
		this.serverlist$dragHandler.mousePressed(mouseX, mouseY, mouseButton);
	}

	@Inject(method = "handleMouseInput", at = @At("HEAD"))
	private void serverlist$mouseMoved(final CallbackInfo ci) {
		if (Mouse.getEventButton() == -1) {
			this.serverlist$dragHandler.mouseMoved(this.height - Mouse.getEventY() * this.height / this.mc.displayHeight - 1);
		}
	}

	@Inject(method = "mouseReleased", at = @At("HEAD"))
	private void serverlist$mouseReleased(final int mouseX, final int mouseY, final int mouseButton, final CallbackInfo ci) {
		this.serverlist$dragHandler.mouseReleased();
	}

	/** Whether a server's up arrow is shown and reacts to clicks. */
	@Inject(method = "func_175392_a", at = @At("HEAD"), cancellable = true)
	private void serverlist$noMovingUpWhileFiltered(final CallbackInfoReturnable<Boolean> cir) {
		if (ServerFilter.isActive(this.serverListSelector)) {
			cir.setReturnValue(false);
		}
	}

	/** Whether a server's down arrow is shown and reacts to clicks. */
	@Inject(method = "func_175394_b", at = @At("HEAD"), cancellable = true)
	private void serverlist$noMovingDownWhileFiltered(final CallbackInfoReturnable<Boolean> cir) {
		if (ServerFilter.isActive(this.serverListSelector)) {
			cir.setReturnValue(false);
		}
	}

	@ModifyArg(
			method = "confirmClicked",
			at = @At(value = "INVOKE", target = "Lnet/minecraft/client/multiplayer/ServerList;removeServerData(I)V"))
	private int serverlist$deleteShownServer(final int row) {
		int index = ServerListActions.savedIndexOfRow((GuiMultiplayer) (Object) this, row);
		return index >= 0 ? index : row;
	}

	@Inject(method = "connectToServer", at = @At("HEAD"), cancellable = true)
	private void serverlist$leaveWorldBeforeJoining(final ServerData server, final CallbackInfo ci) {
		if (WorldSwitch.leaveWorldAndJoin(this.mc, (GuiMultiplayer) (Object) this, server)) {
			ci.cancel();
		}
	}

	@Override
	public GuiTextField serverlist$searchBox() {
		return this.serverlist$searchBox;
	}

	@Override
	public ServerDragHandler serverlist$dragHandler() {
		return this.serverlist$dragHandler;
	}
}
