package com.urntt.serverlist.mixin;

import net.minecraft.client.Minecraft;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

@Mixin(Minecraft.class)
public interface MinecraftAccessor {
	/** For how many more ticks vanilla ignores attacks. */
	@Accessor("leftClickCounter")
	int serverlist$missTicks();

	@Accessor("leftClickCounter")
	void serverlist$setMissTicks(int ticks);
}
