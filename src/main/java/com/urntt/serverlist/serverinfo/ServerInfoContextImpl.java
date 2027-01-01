package com.urntt.serverlist.serverinfo;

import com.urntt.serverlist.api.ServerInfoScreenContext;
import java.util.Arrays;
import java.util.Collections;
import net.minecraft.client.gui.GuiButton;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.multiplayer.ServerData;

/**
 * The context handed to the extensions; records their rows and save actions in the screen's state.
 */
final class ServerInfoContextImpl implements ServerInfoScreenContext {
	private final GuiScreen screen;
	private final ServerData serverData;
	private final ServerInfoScreenState state;

	ServerInfoContextImpl(final GuiScreen screen, final ServerData serverData, final ServerInfoScreenState state) {
		this.screen = screen;
		this.serverData = serverData;
		this.state = state;
	}

	@Override
	public GuiScreen screen() {
		return this.screen;
	}

	@Override
	public ServerData serverData() {
		return this.serverData;
	}

	@Override
	public <T extends GuiButton> T addRow(final T button, final Runnable onPress) {
		this.prepare(button, FULL_WIDTH, onPress);
		this.state.addRow(new ServerInfoRow(Collections.singletonList(button)));
		return button;
	}

	@Override
	public void addRow(final GuiButton left, final Runnable onLeftPress, final GuiButton right, final Runnable onRightPress) {
		this.prepare(left, HALF_WIDTH, onLeftPress);
		this.prepare(right, HALF_WIDTH, onRightPress);
		this.state.addRow(new ServerInfoRow(Arrays.asList(left, right)));
	}

	@Override
	public void onSave(final Runnable action) {
		this.state.addSaveAction(action);
	}

	private void prepare(final GuiButton button, final int width, final Runnable onPress) {
		button.width = width;
		this.state.addPressAction(button, onPress);
	}
}
