package com.urntt.serverlist.multiplayer;

import com.urntt.serverlist.ServerListMod;
import com.urntt.serverlist.mixin.GuiMultiplayerAccessor;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiMainMenu;
import net.minecraft.client.gui.GuiMultiplayer;
import net.minecraft.client.multiplayer.ServerData;
import net.minecraft.network.NetworkManager;
import net.minecraft.util.ChatComponentText;
import net.minecraftforge.fml.client.FMLClientHandler;

/**
 * Opening the server list while playing, and joining a server from it.
 */
public final class WorldSwitch {
	private WorldSwitch() {
	}

	/** Opens the server list when the open key was pressed in game. "Cancel" returns to the game. */
	public static void openServerList(final Minecraft minecraft) {
		if (ServerListMod.settings().enabled() && minecraft.currentScreen == null && minecraft.theWorld != null) {
			minecraft.displayGuiScreen(new GuiMultiplayer(null));
		}
	}

	/**
	 * Joins {@code server} from a server list that was opened while playing: leaves the current world like the pause
	 * menu's Disconnect button (saving a singleplayer world), then connects. If the connection fails, the player comes
	 * back to the server list, whose "Cancel" now leads to the title screen, as after a normal disconnect.
	 *
	 * @return whether the join was handled; {@code false} when no world is open and vanilla should join as usual
	 */
	public static boolean leaveWorldAndJoin(final Minecraft minecraft, final GuiMultiplayer serverList, final ServerData server) {
		if (minecraft.theWorld == null) {
			return false;
		}

		leaveWorld(minecraft);
		((GuiMultiplayerAccessor) serverList).serverlist$setParentScreen(new GuiMainMenu());
		FMLClientHandler.instance().connectToServer(serverList, server);
		return true;
	}

	/**
	 * Leaves the current world. For a singleplayer world, vanilla first closes the connection, upon which the integrated
	 * server starts to stop, and then asks that server to log the player out and waits for it. It waits forever if the
	 * server has stopped in between, so this closes the connection only after the server is done. Until then, nothing more
	 * is read from it, because the game logs an error for every packet of a world that it has left.
	 */
	private static void leaveWorld(final Minecraft minecraft) {
		if (minecraft.isIntegratedServerRunning()) {
			NetworkManager connection = minecraft.getNetHandler().getNetworkManager();
			connection.disableAutoRead();
			minecraft.loadWorld(null);
			connection.closeChannel(new ChatComponentText("Quitting"));
		} else {
			minecraft.theWorld.sendQuittingDisconnectingPacket();
			minecraft.loadWorld(null);
		}
	}
}
