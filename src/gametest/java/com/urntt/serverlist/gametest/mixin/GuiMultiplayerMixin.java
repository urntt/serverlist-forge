package com.urntt.serverlist.gametest.mixin;

import com.urntt.serverlist.gametest.FakeEssential;
import net.minecraft.client.gui.GuiMultiplayer;
import org.spongepowered.asm.mixin.Mixin;

/**
 * Adds the public method by which the mod recognizes Essential's drag-and-drop handler.
 */
@Mixin(GuiMultiplayer.class)
abstract class GuiMultiplayerMixin {
	@SuppressWarnings("unused")
	public Object essential$getDragHandlerOrNull() {
		return FakeEssential.dragHandler;
	}
}
