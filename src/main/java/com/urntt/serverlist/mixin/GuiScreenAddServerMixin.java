package com.urntt.serverlist.mixin;

import com.urntt.serverlist.serverinfo.AddServerScreenExt;
import com.urntt.serverlist.serverinfo.ServerInfoScreenState;
import net.minecraft.client.gui.GuiButton;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.gui.GuiScreenAddServer;
import net.minecraft.client.gui.GuiTextField;
import net.minecraft.client.multiplayer.ServerData;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Keeps an unsaved name and address when vanilla fills the fields again, and runs the extensions' save actions when the
 * player presses Done. The layout itself happens in
 * {@link com.urntt.serverlist.serverinfo.ServerInfoScreenController}.
 */
@Mixin(GuiScreenAddServer.class)
abstract class GuiScreenAddServerMixin extends GuiScreen implements AddServerScreenExt {
	@Shadow
	@Final
	private ServerData serverData;

	@Shadow
	private GuiTextField serverIPField;

	@Shadow
	private GuiTextField serverNameField;

	@Shadow
	private GuiButton serverResourcePacks;

	@Unique
	private final ServerInfoScreenState serverlist$state = new ServerInfoScreenState();

	@Inject(method = "initGui", at = @At("HEAD"))
	private void serverlist$rememberFields(final CallbackInfo ci) {
		if (this.serverNameField != null) {
			this.serverlist$state.rememberFields(this.serverNameField, this.serverIPField);
		}
	}

	@Inject(method = "initGui", at = @At("TAIL"))
	private void serverlist$restoreFields(final CallbackInfo ci) {
		if (this.serverlist$state.restoreFields(this.serverNameField, this.serverIPField)) {
			// Vanilla's rule for when the player can press Done.
			this.buttonList.get(0).enabled = !this.serverNameField.getText().isEmpty() && !this.serverIPField.getText().isEmpty()
					&& this.serverIPField.getText().split(":").length > 0;
		}
	}

	/** The second call is the one for Done, right after vanilla has copied the fields into the server. */
	@Inject(
			method = "actionPerformed",
			at = @At(value = "INVOKE", target = "Lnet/minecraft/client/gui/GuiScreen;confirmClicked(ZI)V", ordinal = 1))
	private void serverlist$runSaveActions(final CallbackInfo ci) {
		this.serverlist$state.runSaveActions();
	}

	@Override
	public ServerData serverlist$serverData() {
		return this.serverData;
	}

	@Override
	public GuiTextField serverlist$nameField() {
		return this.serverNameField;
	}

	@Override
	public GuiTextField serverlist$addressField() {
		return this.serverIPField;
	}

	@Override
	public GuiButton serverlist$resourcePackButton() {
		return this.serverResourcePacks;
	}

	@Override
	public ServerInfoScreenState serverlist$state() {
		return this.serverlist$state;
	}
}
