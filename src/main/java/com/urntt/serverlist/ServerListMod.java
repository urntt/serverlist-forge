package com.urntt.serverlist;

import com.urntt.serverlist.automation.AutomationServerInfoExtension;
import com.urntt.serverlist.compat.OneConfigBridge;
import com.urntt.serverlist.compat.oneconfig.OneConfigIntegration;
import com.urntt.serverlist.config.ServerListConfig;
import com.urntt.serverlist.config.ServerListSettings;
import com.urntt.serverlist.serverinfo.ServerInfoExtensions;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.fml.common.Loader;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.common.event.FMLInitializationEvent;
import net.minecraftforge.fml.common.event.FMLInterModComms;
import net.minecraftforge.fml.common.event.FMLPreInitializationEvent;

/**
 * The mod's entry point. Name and description come from {@code mcmod.info} and the version from
 * {@code version.properties}, both filled in by the build. The mixins in {@code mixins.serverlist.json} are loaded
 * by Mixin's tweaker, which the jar's manifest names.
 */
@Mod(
		modid = ServerListMod.MOD_ID,
		useMetadata = true,
		clientSideOnly = true,
		acceptedMinecraftVersions = "[1.8.9]",
		// Client-only: joining servers must not depend on whether they have this mod.
		acceptableRemoteVersions = "*",
		guiFactory = "com.urntt.serverlist.config.ServerListGuiFactory")
public final class ServerListMod {
	public static final String MOD_ID = "serverlist";

	private static ServerListConfig config;

	@Mod.EventHandler
	public void preInit(final FMLPreInitializationEvent event) {
		config = ServerListConfig.load(ServerListConfig.pathIn(event.getModConfigurationDirectory()));
	}

	@Mod.EventHandler
	public void init(final FMLInitializationEvent event) {
		if (Loader.isModLoaded(OneConfigBridge.MOD_ID)) {
			OneConfigIntegration.register();
		}
		ServerListKeyBindings.register();
		ServerInfoExtensions.register(MOD_ID, new AutomationServerInfoExtension());
		MinecraftForge.EVENT_BUS.register(new ClientEventHandler());
	}

	/** Receives the extensions of the server info screen that other mods announced during their initialization. */
	@Mod.EventHandler
	public void receiveMessages(final FMLInterModComms.IMCEvent event) {
		ServerInfoExtensions.receive(event.getMessages());
	}

	/** The mod's own settings and the configuration mode. */
	public static ServerListConfig config() {
		return config;
	}

	/** The settings that currently apply, according to the configuration mode. */
	public static ServerListSettings settings() {
		return config.effective();
	}
}
