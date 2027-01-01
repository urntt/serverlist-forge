package com.urntt.serverlist.mixin;

import net.minecraft.client.gui.GuiButton;
import net.minecraft.client.gui.GuiMultiplayer;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.gui.ServerSelectionList;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;
import org.spongepowered.asm.mixin.gen.Invoker;

@Mixin(GuiMultiplayer.class)
public interface GuiMultiplayerAccessor {
	@Accessor("serverListSelector")
	ServerSelectionList serverlist$list();

	@Accessor("btnEditServer")
	GuiButton serverlist$editButton();

	@Accessor("btnDeleteServer")
	GuiButton serverlist$deleteButton();

	/** Changes the screen that "Cancel" leads to. */
	@Accessor("parentScreen")
	void serverlist$setParentScreen(GuiScreen parentScreen);

	/** What vanilla does when the player presses {@code button}. */
	@Invoker("actionPerformed")
	void serverlist$actionPerformed(GuiButton button);
}
