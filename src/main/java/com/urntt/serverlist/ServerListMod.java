package com.urntt.serverlist;

import net.minecraftforge.fml.common.Mod;

/**
 * The mod's entry point. The version is not declared here: Forge reads it from version.properties.
 */
@Mod(
		modid = ServerListMod.MOD_ID,
		name = ServerListMod.MOD_ID,
		clientSideOnly = true,
		acceptableRemoteVersions = "*",
		acceptedMinecraftVersions = "[1.8.9]")
public final class ServerListMod {
	public static final String MOD_ID = "serverlist";
}
