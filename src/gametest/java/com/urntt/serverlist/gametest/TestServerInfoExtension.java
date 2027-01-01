package com.urntt.serverlist.gametest;

import com.urntt.serverlist.api.ServerInfoScreenContext;
import com.urntt.serverlist.api.ServerInfoScreenExtension;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import net.minecraft.client.gui.GuiButton;

/**
 * A mod that uses serverlist's API: rows with one and with two buttons. Enabled only by the test that needs it, and
 * announced by {@link ServerListGameTestMod} like another mod would do it.
 */
public final class TestServerInfoExtension implements ServerInfoScreenExtension {
	static final String FULL_ROW = "API full row";
	static final String LEFT = "API left";
	static final String RIGHT = "API right";

	static volatile boolean enabled;
	/** How many rows with a button of the full width there are; the first is followed by the row with two buttons. */
	static volatile int fullRows = 1;
	/** What the player pressed and saved. */
	static final List<String> EVENTS = Collections.synchronizedList(new ArrayList<>());

	@Override
	public void init(final ServerInfoScreenContext context) {
		if (!enabled) {
			return;
		}
		addFullRow(context, FULL_ROW);
		context.addRow(new GuiButton(0, 0, 0, LEFT), () -> EVENTS.add(LEFT), new GuiButton(1, 0, 0, RIGHT), () -> EVENTS.add(RIGHT));
		for (int i = 2; i <= fullRows; i++) {
			addFullRow(context, FULL_ROW + " " + i);
		}
		context.onSave(() -> EVENTS.add("saved " + context.serverData().serverName));
	}

	private static void addFullRow(final ServerInfoScreenContext context, final String label) {
		context.addRow(new GuiButton(0, 0, 0, label), () -> EVENTS.add(label));
	}
}
