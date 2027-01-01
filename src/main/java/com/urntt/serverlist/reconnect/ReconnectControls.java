package com.urntt.serverlist.reconnect;

import com.urntt.serverlist.ServerListMod;
import com.urntt.serverlist.automation.ServerAutomation;
import com.urntt.serverlist.automation.ServerSession;
import com.urntt.serverlist.config.ServerListSettings;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiButton;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.resources.I18n;
import net.minecraft.util.IChatComponent;

/**
 * The Reconnect button on the screen that shows why the connection to a server was lost, and the countdown of
 * automatic reconnecting.
 *
 * <p>Automatic reconnecting starts when it is on, for the server or for all servers, and the disconnect reason contains
 * one of the keywords. The same applies when an attempt fails, so it also ends when the server answers with another
 * reason, such as a ban, and in any case after the set number of attempts in a row.
 */
public final class ReconnectControls {
	public static final String RECONNECT_KEY = "serverlist.reconnect";
	public static final String COUNTDOWN_KEY = RECONNECT_KEY + ".countdown";
	public static final String STOP_KEY = RECONNECT_KEY + ".stop";
	public static final String STOPPED_KEY = RECONNECT_KEY + ".stopped";
	public static final String GAVE_UP_KEY = RECONNECT_KEY + ".gaveUp";

	/** Ids that no other mod's buttons should have; vanilla's only button on the screen has the id 0. */
	private static final int RECONNECT_BUTTON_ID = 0x5E01;
	private static final int STOP_BUTTON_ID = 0x5E02;
	/** Distance between the tops of two rows of buttons, as in vanilla's menus. */
	private static final int ROW_HEIGHT = 24;
	private static final int TICKS_PER_SECOND = 20;

	private final Minecraft minecraft;
	private final ServerSession session;
	private final GuiScreen parent;
	private final int maxAttempts;
	private final GuiButton reconnectButton;
	/** {@code null} if automatic reconnecting does not apply. */
	private final GuiButton stopButton;
	/** Ticks until the next automatic attempt; 0 when none is planned. */
	private int countdownTicks;

	private ReconnectControls(
			final Minecraft minecraft, final ServerSession session, final GuiScreen parent, final ServerListSettings settings,
			final boolean automatic) {
		this.minecraft = minecraft;
		this.session = session;
		this.parent = parent;
		this.maxAttempts = settings.reconnectMaxAttempts();
		boolean attemptsLeft = session.nextAttempt() <= this.maxAttempts;
		this.countdownTicks = automatic && attemptsLeft ? settings.reconnectDelaySeconds() * TICKS_PER_SECOND : 0;
		this.reconnectButton = new GuiButton(RECONNECT_BUTTON_ID, 0, 0, "");
		this.stopButton = automatic ? new GuiButton(STOP_BUTTON_ID, 0, 0, I18n.format(STOP_KEY)) : null;
		if (automatic && !attemptsLeft) {
			this.endAutomatic(I18n.format(GAVE_UP_KEY, this.maxAttempts));
		}
		this.updateLabel();
	}

	/**
	 * Creates the controls if the lost connection was one the player can reconnect to.
	 *
	 * @param parent the screen the player returns to
	 * @param reason why the connection was lost
	 * @return the controls, or {@code null} if the screen stays like vanilla's
	 */
	public static ReconnectControls create(final Minecraft minecraft, final GuiScreen parent, final IChatComponent reason) {
		ServerSession session = ServerSession.current();
		ServerListSettings settings = ServerListMod.settings();
		if (session == null || !settings.enabled()) {
			return null;
		}
		boolean automatic = ServerAutomation.of(session.server()).reconnect().resolve(settings.autoReconnect())
				&& ReconnectKeywords.matches(reason, settings.reconnectKeywords());
		if (!automatic && !settings.reconnectButton()) {
			return null;
		}
		return new ReconnectControls(minecraft, session, parent, settings, automatic);
	}

	/**
	 * Puts the controls where vanilla's button {@code back} is, and moves that button below them. If that needs more space
	 * than there is below a long disconnect reason, all of them move up.
	 */
	public void addTo(final List<GuiButton> buttons, final GuiButton back, final int screenHeight) {
		int rowsBelow = this.stopButton != null ? 2 : 1;
		back.yPosition = Math.min(back.yPosition, screenHeight - (rowsBelow + 1) * ROW_HEIGHT);
		this.insertAbove(back, this.reconnectButton, buttons);
		if (this.stopButton != null) {
			this.insertAbove(back, this.stopButton, buttons);
		}
	}

	private void insertAbove(final GuiButton back, final GuiButton button, final List<GuiButton> buttons) {
		button.xPosition = back.xPosition;
		button.yPosition = back.yPosition;
		back.yPosition += ROW_HEIGHT;
		buttons.add(button);
	}

	public void tick() {
		if (this.countdownTicks > 0) {
			if (--this.countdownTicks == 0) {
				this.session.reconnect(this.minecraft, this.parent, true);
			} else {
				this.updateLabel();
			}
		}
	}

	/** Handles a press of any button on the screen. */
	public void buttonPressed(final GuiButton button) {
		if (button == this.reconnectButton) {
			this.reconnect();
		} else if (button == this.stopButton) {
			this.stop();
		}
	}

	/** The Reconnect button, which also shows the countdown. */
	public GuiButton reconnectButton() {
		return this.reconnectButton;
	}

	/** The button that stops automatic reconnecting, or {@code null} if automatic reconnecting does not apply. */
	public GuiButton stopButton() {
		return this.stopButton;
	}

	/** Pressing the button during the countdown makes the planned attempt right away. */
	private void reconnect() {
		boolean automatic = this.countdownTicks > 0;
		this.countdownTicks = 0;
		this.session.reconnect(this.minecraft, this.parent, automatic);
	}

	private void stop() {
		this.countdownTicks = 0;
		this.endAutomatic(I18n.format(STOPPED_KEY));
		this.updateLabel();
	}

	/** Turns the stop button into a note that says why no further attempt follows. */
	private void endAutomatic(final String note) {
		this.stopButton.enabled = false;
		this.stopButton.displayString = note;
	}

	private void updateLabel() {
		int seconds = (this.countdownTicks + TICKS_PER_SECOND - 1) / TICKS_PER_SECOND;
		this.reconnectButton.displayString = this.countdownTicks > 0
				? I18n.format(COUNTDOWN_KEY, seconds, this.session.nextAttempt(), this.maxAttempts)
				: I18n.format(RECONNECT_KEY);
	}
}
