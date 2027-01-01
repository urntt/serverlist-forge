package com.urntt.serverlist.mixin;

import java.io.IOException;
import net.minecraft.client.gui.GuiScreen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Invoker;

@Mixin(GuiScreen.class)
public interface GuiScreenAccessor {
	/** What a screen does when the player presses a key. */
	@Invoker("keyTyped")
	void serverlist$keyTyped(char character, int key) throws IOException;
}
