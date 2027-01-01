package com.urntt.serverlist.mixin;

import com.urntt.serverlist.multiplayer.ServerFilter;
import com.urntt.serverlist.multiplayer.ServerSelectionListExt;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiListExtended;
import net.minecraft.client.gui.GuiMultiplayer;
import net.minecraft.client.gui.ServerListEntryNormal;
import net.minecraft.client.gui.ServerSelectionList;
import net.minecraft.client.multiplayer.ServerList;
import org.spongepowered.asm.mixin.Final;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;

/**
 * Hides saved servers that do not match the search query. The LAN section is never filtered.
 */
@Mixin(ServerSelectionList.class)
abstract class ServerSelectionListMixin implements ServerSelectionListExt {
	@Shadow
	@Final
	private GuiMultiplayer owner;

	@Shadow
	@Final
	private List<ServerListEntryNormal> serverListInternet;

	@Shadow
	private int selectedSlotIndex;

	@Unique
	private String serverlist$query = "";

	/** The selected server or LAN world while the entries are created again, because its row can change. */
	@Unique
	private Object serverlist$selected;

	@Shadow
	public abstract GuiListExtended.IGuiListEntry getListEntry(int index);

	@Shadow
	protected abstract int getSize();

	@Shadow
	public abstract void func_148195_a(ServerList serverList);

	/** Vanilla changes the selected row before this method when it moves a server, but it never does so while filtered. */
	@Inject(method = "func_148195_a", at = @At("HEAD"))
	private void serverlist$rememberSelection(final ServerList servers, final CallbackInfo ci) {
		if (ServerFilter.isActive(this.serverlist$query)) {
			this.serverlist$selected = this.serverlist$selected();
		}
	}

	@Inject(method = "func_148195_a", at = @At("TAIL"))
	private void serverlist$filterSavedServers(final ServerList servers, final CallbackInfo ci) {
		if (ServerFilter.isActive(this.serverlist$query)) {
			boolean searchAddress = !Minecraft.getMinecraft().gameSettings.hideServerAddress;
			this.serverListInternet.removeIf(
					entry -> !ServerFilter.matches(entry.getServerData(), this.serverlist$query, searchAddress));
			this.selectedSlotIndex = this.serverlist$rowOf(this.serverlist$selected);
			this.serverlist$selected = null;
		}
	}

	@Override
	public String serverlist$query() {
		return this.serverlist$query;
	}

	@Override
	public void serverlist$setQuery(final String query) {
		if (!query.equals(this.serverlist$query)) {
			Object selected = this.serverlist$selected();
			this.serverlist$query = query;
			this.func_148195_a(this.owner.getServerList());
			// Also updates which buttons can be pressed.
			this.owner.selectServer(this.serverlist$rowOf(selected));
		}
	}

	@Override
	public List<ServerListEntryNormal> serverlist$savedEntries() {
		return this.serverListInternet;
	}

	@Unique
	private Object serverlist$selected() {
		return this.selectedSlotIndex >= 0 && this.selectedSlotIndex < this.getSize()
				? serverlist$content(this.getListEntry(this.selectedSlotIndex)) : null;
	}

	/** The row that shows {@code content}, or -1 if none does. */
	@Unique
	private int serverlist$rowOf(final Object content) {
		for (int row = 0; content != null && row < this.getSize(); row++) {
			if (serverlist$content(this.getListEntry(row)) == content) {
				return row;
			}
		}
		return -1;
	}

	/** What stays the same when the entries are created again: a saved server's data. Vanilla keeps the other entries. */
	@Unique
	private static Object serverlist$content(final GuiListExtended.IGuiListEntry entry) {
		return entry instanceof ServerListEntryNormal ? ((ServerListEntryNormal) entry).getServerData() : entry;
	}
}
