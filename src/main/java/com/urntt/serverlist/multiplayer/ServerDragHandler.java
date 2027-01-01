package com.urntt.serverlist.multiplayer;

import com.urntt.serverlist.ServerListMod;
import com.urntt.serverlist.mixin.GuiMultiplayerAccessor;
import java.util.Collections;
import java.util.List;
import net.minecraft.client.gui.GuiMultiplayer;
import net.minecraft.client.gui.ServerListEntryNormal;
import net.minecraft.client.gui.ServerSelectionList;
import net.minecraft.client.multiplayer.ServerData;
import net.minecraft.util.MathHelper;

/**
 * Drag-and-drop reordering of saved servers on one server list screen.
 *
 * <p>Pressing the left mouse button on a saved server (outside its icon, which holds vanilla's join and move buttons)
 * and moving the cursor up or down starts a drag. While dragging, the server moves to the row under the cursor one row
 * at a time, like with vanilla's move buttons, and the new order is saved right away. Near the top or bottom edge of
 * the list, the list scrolls. Vanilla scrolls the list itself when the player drags a server; that is off for as long
 * as the button is held.
 *
 * <p>Dragging is off while the search filter is active, and while Essential's own drag-and-drop handler is active on
 * the screen, so two handlers never move the same server.
 */
public final class ServerDragHandler {
	private static final int LEFT_MOUSE_BUTTON = 0;
	/** Vertical distance the cursor must move before a press becomes a drag. */
	private static final int START_DISTANCE = 4;
	/** Width of the server icon, which holds vanilla's join and move buttons. */
	private static final int ICON_SIZE = 32;
	/** Height of the zone at the top and bottom of the list that scrolls it while dragging. */
	private static final int SCROLL_ZONE = 16;
	/** Distance the list scrolls per tick while the cursor is in a scroll zone. */
	private static final int SCROLL_STEP = 8;

	private final GuiMultiplayer screen;
	private ServerData pressed;
	private int pressY;
	private int cursorY;
	private boolean dragging;

	public ServerDragHandler(final GuiMultiplayer screen) {
		this.screen = screen;
	}

	/** Forgets any press or drag, for example when the screen is shown again. */
	public void reset() {
		if (this.pressed != null) {
			this.list().setEnabled(true);
		}
		this.pressed = null;
		this.dragging = false;
	}

	public void mousePressed(final int mouseX, final int mouseY, final int mouseButton) {
		this.reset();
		if (mouseButton != LEFT_MOUSE_BUTTON || !this.enabled()) {
			return;
		}

		ServerSelectionList list = this.list();
		int row = ServerListActions.savedServerRowAt(this.screen, mouseX, mouseY);
		if (row >= 0 && mouseX - ServerListActions.rowX(list) >= ICON_SIZE) {
			this.pressed = ((ServerListEntryNormal) list.getListEntry(row)).getServerData();
			this.pressY = mouseY;
			// Vanilla's name for turning off scrolling by dragging.
			list.setEnabled(false);
		}
	}

	/** Handles a movement of the mouse, whether or not a button is held. */
	public void mouseMoved(final int mouseY) {
		if (this.pressed == null || !this.dragging && Math.abs(mouseY - this.pressY) < START_DISTANCE) {
			return;
		}
		this.dragging = true;
		this.cursorY = mouseY;
		this.moveToCursor();
	}

	public void mouseReleased() {
		this.reset();
	}

	/** Scrolls the list while the cursor rests near its top or bottom edge during a drag. */
	public void tick() {
		if (!this.dragging) {
			return;
		}

		ServerSelectionList list = this.list();
		if (this.cursorY < list.top + SCROLL_ZONE) {
			list.scrollBy(-SCROLL_STEP);
		} else if (this.cursorY > list.bottom - SCROLL_ZONE) {
			list.scrollBy(SCROLL_STEP);
		}
		this.moveToCursor();
	}

	private boolean enabled() {
		return ServerListMod.settings().dragToReorder()
				&& !ServerFilter.isActive(this.list())
				&& !EssentialCompat.handlesDrag(this.screen);
	}

	private ServerSelectionList list() {
		return ((GuiMultiplayerAccessor) this.screen).serverlist$list();
	}

	/** Moves the dragged server to the saved server's row under the cursor, one row at a time. */
	private void moveToCursor() {
		ServerSelectionList list = this.list();
		int from = ServerListActions.savedIndex(this.screen, this.pressed);
		List<ServerListEntryNormal> entries = ((ServerSelectionListExt) list).serverlist$savedEntries();
		int count = this.screen.getServerList().countServers();
		if (from < 0 || entries.size() != count) {
			this.reset();
			return;
		}

		int row = MathHelper.floor_double((this.cursorY - ServerListActions.rowY(list, 0)) / (double) list.getSlotHeight());
		int target = MathHelper.clamp_int(row, 0, count - 1);
		while (from != target) {
			int next = from + Integer.signum(target - from);
			this.swap(list, entries, from, next);
			from = next;
		}
	}

	/** Does what vanilla's move buttons do, but keeps the entries instead of loading all server icons again. */
	private void swap(final ServerSelectionList list, final List<ServerListEntryNormal> entries, final int from, final int to) {
		this.screen.getServerList().swapServers(from, to);
		Collections.swap(entries, from, to);
		int selected = list.func_148193_k();
		if (selected == from) {
			this.screen.selectServer(to);
		} else if (selected == to) {
			this.screen.selectServer(from);
		}
	}
}
