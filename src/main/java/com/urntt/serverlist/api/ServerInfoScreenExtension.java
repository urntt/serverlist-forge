package com.urntt.serverlist.api;

/**
 * Adds buttons to the Add Server and Edit Server screens.
 *
 * <p>Announce implementations, which need a public constructor without parameters, to serverlist while your mod
 * initializes:
 *
 * <pre>{@code
 * @Mod.EventHandler
 * public void init(FMLInitializationEvent event) {
 *     FMLInterModComms.sendMessage("serverlist", "serverInfoScreenExtension", "com.example.MyServerInfoExtension");
 * }
 * }</pre>
 *
 * <p>{@link #init(ServerInfoScreenContext)} runs every time the screen is shown or resized, after vanilla and other mods
 * have set up the screen. Create new buttons on every call and read their initial state from
 * {@link ServerInfoScreenContext#serverData()}. Extensions run in the order of their mod ids.
 */
@FunctionalInterface
public interface ServerInfoScreenExtension {
	/** The key of the message that announces an implementation; the message is the name of its class. */
	String MESSAGE_KEY = "serverInfoScreenExtension";

	/**
	 * Adds this extension's buttons to the screen through {@code context}.
	 */
	void init(ServerInfoScreenContext context);
}
