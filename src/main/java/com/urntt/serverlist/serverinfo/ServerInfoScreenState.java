package com.urntt.serverlist.serverinfo;

import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.client.gui.GuiButton;
import net.minecraft.client.gui.GuiTextField;

/**
 * The option area of one Add/Edit Server screen instance.
 *
 * <p>Vanilla recreates the screen's buttons and fields every time the screen is shown or resized, so the state belongs
 * to one generation of them, identified by the address field. When that field changes, the extensions run again.
 */
public final class ServerInfoScreenState {
	/** The first id of the extensions' buttons. Vanilla uses 0 to 2, and must not react to them. */
	private static final int FIRST_BUTTON_ID = 0x5E10;

	private Object generation;
	private final List<ServerInfoRow> extensionRows = new ArrayList<>();
	private final Map<GuiButton, Runnable> pressActions = new IdentityHashMap<>();
	private final List<Runnable> saveActions = new ArrayList<>();
	/** {@code null} if the option area fits on the screen. */
	private ScrollArea scrollArea;
	/** What the name and address fields held before vanilla filled them again; {@code null} once they are restored. */
	private String unsavedName;
	private String unsavedAddress;

	/**
	 * Starts a new generation if {@code generation} differs from the current one.
	 *
	 * @return whether a new generation started
	 */
	boolean startGeneration(final Object generation) {
		if (this.generation == generation) {
			return false;
		}
		this.generation = generation;
		this.extensionRows.clear();
		this.pressActions.clear();
		this.saveActions.clear();
		this.scrollArea = null;
		return true;
	}

	/** The rows that the extensions added. */
	List<ServerInfoRow> extensionRows() {
		return this.extensionRows;
	}

	void addRow(final ServerInfoRow row) {
		this.extensionRows.add(row);
	}

	void addPressAction(final GuiButton button, final Runnable action) {
		button.id = FIRST_BUTTON_ID + this.pressActions.size();
		this.pressActions.put(button, action);
	}

	void addSaveAction(final Runnable action) {
		this.saveActions.add(action);
	}

	void setScrollArea(final ScrollArea scrollArea) {
		this.scrollArea = scrollArea;
	}

	/** The scrolling part of the screen, or {@code null} if the option area fits on the screen. */
	public ScrollArea scrollArea() {
		return this.scrollArea;
	}

	/** Runs what an extension registered for {@code button}. Called for every button of the screen. */
	public void buttonPressed(final GuiButton button) {
		Runnable action = this.pressActions.get(button);
		if (action != null) {
			action.run();
		}
	}

	/** Handles a movement of the mouse wheel. */
	public void scroll(final int wheel) {
		if (wheel != 0 && this.scrollArea != null) {
			this.scrollArea.scrollByWheel(wheel);
		}
	}

	/** Runs the save actions registered by extensions. Called when the player presses Done. */
	public void runSaveActions() {
		this.saveActions.forEach(Runnable::run);
	}

	/**
	 * Remembers the name and address before vanilla fills the fields from the saved server again, which it does when the
	 * window is resized and when the player comes back from a screen that a button in the option area opened.
	 */
	public void rememberFields(final GuiTextField name, final GuiTextField address) {
		this.unsavedName = name.getText();
		this.unsavedAddress = address.getText();
	}

	/**
	 * Puts back what {@link #rememberFields} remembered.
	 *
	 * @return whether there was anything to put back
	 */
	public boolean restoreFields(final GuiTextField name, final GuiTextField address) {
		if (this.unsavedName == null) {
			return false;
		}
		name.setText(this.unsavedName);
		address.setText(this.unsavedAddress);
		this.unsavedName = null;
		this.unsavedAddress = null;
		return true;
	}
}
