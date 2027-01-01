package com.urntt.serverlist.multiplayer;

import java.util.List;
import net.minecraft.client.gui.ServerListEntryNormal;

/**
 * State that serverlist adds to {@link net.minecraft.client.gui.ServerSelectionList}. Implemented by a mixin.
 */
public interface ServerSelectionListExt {
	/** The current search query; empty when no filter is active. */
	String serverlist$query();

	/** Sets the search query and rebuilds the visible entries. */
	void serverlist$setQuery(String query);

	/** The visible entries of the saved servers. While no filter is active, they are in the saved order. */
	List<ServerListEntryNormal> serverlist$savedEntries();
}
