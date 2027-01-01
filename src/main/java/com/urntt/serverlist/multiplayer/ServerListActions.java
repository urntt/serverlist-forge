package com.urntt.serverlist.multiplayer;

import com.urntt.serverlist.ServerListKeyBindings;
import com.urntt.serverlist.ServerListMod;
import com.urntt.serverlist.mixin.GuiMultiplayerAccessor;
import java.util.function.Function;
import java.util.function.Supplier;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiButton;
import net.minecraft.client.gui.GuiListExtended;
import net.minecraft.client.gui.GuiMultiplayer;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.gui.GuiTextField;
import net.minecraft.client.gui.ServerListEntryNormal;
import net.minecraft.client.gui.ServerSelectionList;
import net.minecraft.client.multiplayer.ServerData;
import net.minecraft.client.multiplayer.ServerList;
import net.minecraft.client.settings.KeyBinding;
import org.lwjgl.input.Keyboard;

/**
 * The server list's edit and delete bindings, and the search shortcut.
 *
 * <p>Each binding does exactly what pressing the vanilla button would do, including its confirmation screen. A mouse
 * binding acts on the server under the cursor, which it selects first; a keyboard binding acts on the selected server.
 */
public final class ServerListActions {
	private enum Action {
		EDIT(ServerListKeyBindings::edit, GuiMultiplayerAccessor::serverlist$editButton),
		DELETE(ServerListKeyBindings::delete, GuiMultiplayerAccessor::serverlist$deleteButton);

		private final Supplier<KeyBinding> binding;
		private final Function<GuiMultiplayerAccessor, GuiButton> button;

		Action(final Supplier<KeyBinding> binding, final Function<GuiMultiplayerAccessor, GuiButton> button) {
			this.binding = binding;
			this.button = button;
		}
	}

	private ServerListActions() {
	}

	/**
	 * Handles a mouse press on the server list.
	 *
	 * @return whether the press was consumed
	 */
	public static boolean mousePressed(final GuiMultiplayer screen, final int mouseX, final int mouseY, final int mouseButton) {
		if (!ServerListMod.settings().enabled()) {
			return false;
		}
		for (Action action : Action.values()) {
			if (ServerListKeyBindings.matchesMouse(action.binding.get(), mouseButton)) {
				int row = savedServerRowAt(screen, mouseX, mouseY);
				if (row >= 0) {
					screen.selectServer(row);
					return press(screen, action);
				}
			}
		}
		return false;
	}

	/**
	 * Handles a key press on the server list.
	 *
	 * @return whether the press was consumed
	 */
	public static boolean keyPressed(final GuiMultiplayer screen, final char typedChar, final int keyCode) {
		GuiTextField searchBox = ((ServerListScreenExt) screen).serverlist$searchBox();
		ServerSelectionList list = list(screen);
		if (searchBox != null) {
			if (keyCode == Keyboard.KEY_F && GuiScreen.isCtrlKeyDown()) {
				searchBox.setFocused(true);
				return true;
			}
			// The search box ignores the keys that select, join or refresh servers, so these keep working.
			if (searchBox.textboxKeyTyped(typedChar, keyCode)) {
				((ServerSelectionListExt) list).serverlist$setQuery(searchBox.getText());
				return true;
			}
		}

		// Vanilla's shortcuts for moving the selected server.
		boolean movesServer = (keyCode == Keyboard.KEY_UP || keyCode == Keyboard.KEY_DOWN) && GuiScreen.isShiftKeyDown();
		if (movesServer && ServerFilter.isActive(list)) {
			return true;
		}

		if (!ServerListMod.settings().enabled() || searchBox != null && searchBox.isFocused()) {
			return false;
		}
		for (Action action : Action.values()) {
			if (ServerListKeyBindings.matchesKey(action.binding.get(), keyCode) && savedIndexOfRow(screen, list.func_148193_k()) >= 0) {
				return press(screen, action);
			}
		}
		return false;
	}

	/** The row of the saved server under the given point of the list, or -1 if there is none. */
	static int savedServerRowAt(final GuiMultiplayer screen, final int mouseX, final int mouseY) {
		ServerSelectionList list = list(screen);
		if (mouseY < list.top || mouseY > list.bottom) {
			return -1;
		}
		int row = list.getSlotIndexFromScreenCoords(mouseX, mouseY);
		return savedIndexOfRow(screen, row) >= 0 ? row : -1;
	}

	/**
	 * The position, in the saved list, of the server that {@code row} shows, or -1 if the row shows something else. It
	 * differs from the row while the search filter hides servers.
	 */
	public static int savedIndexOfRow(final GuiMultiplayer screen, final int row) {
		if (row < 0) {
			return -1;
		}
		GuiListExtended.IGuiListEntry entry = list(screen).getListEntry(row);
		return entry instanceof ServerListEntryNormal ? savedIndex(screen, ((ServerListEntryNormal) entry).getServerData()) : -1;
	}

	/** The position of exactly this {@code server} in the saved list, or -1 if it is not in there. */
	static int savedIndex(final GuiMultiplayer screen, final ServerData server) {
		ServerList servers = screen.getServerList();
		for (int i = 0; i < servers.countServers(); i++) {
			if (servers.getServerData(i) == server) {
				return i;
			}
		}
		return -1;
	}

	/** Left edge of the content of the list's rows, as vanilla computes it. */
	static int rowX(final ServerSelectionList list) {
		return list.left + list.width / 2 - list.getListWidth() / 2 + 2;
	}

	/** Top edge of a row of the list, as vanilla computes it. */
	static int rowY(final ServerSelectionList list, final int row) {
		return list.top + 4 - list.getAmountScrolled() + row * list.getSlotHeight();
	}

	private static ServerSelectionList list(final GuiMultiplayer screen) {
		return ((GuiMultiplayerAccessor) screen).serverlist$list();
	}

	private static boolean press(final GuiMultiplayer screen, final Action action) {
		GuiButton button = action.button.apply((GuiMultiplayerAccessor) screen);
		if (!button.enabled || !button.visible) {
			return false;
		}
		button.playPressSound(Minecraft.getMinecraft().getSoundHandler());
		((GuiMultiplayerAccessor) screen).serverlist$actionPerformed(button);
		return true;
	}
}
