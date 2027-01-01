package com.urntt.serverlist.gametest;

import static com.urntt.serverlist.gametest.ClientGameTestContext.LOGGER;
import static com.urntt.serverlist.gametest.ClientGameTestContext.check;
import static com.urntt.serverlist.gametest.ClientGameTestContext.checkEquals;
import static com.urntt.serverlist.gametest.TestSupport.clickTranslated;
import static com.urntt.serverlist.gametest.TestSupport.waitForScreen;

import com.urntt.serverlist.ServerListMod;
import com.urntt.serverlist.automation.JoinAction;
import com.urntt.serverlist.automation.JoinTrigger;
import com.urntt.serverlist.automation.ReconnectOverride;
import com.urntt.serverlist.automation.ServerAutomation;
import com.urntt.serverlist.automation.ServerSession;
import com.urntt.serverlist.config.ReconnectRules;
import com.urntt.serverlist.pause.PauseMenuButton;
import com.urntt.serverlist.reconnect.ReconnectControls;
import java.util.Arrays;
import java.util.Collections;
import net.minecraft.client.gui.GuiDisconnected;
import net.minecraft.client.gui.GuiIngameMenu;
import net.minecraft.client.gui.GuiMultiplayer;
import net.minecraft.client.multiplayer.ServerData;
import net.minecraft.client.resources.I18n;
import net.minecraft.network.NetworkManager;
import net.minecraft.util.IChatComponent;
import org.lwjgl.input.Keyboard;

/**
 * Pinging, joining, leaving and reconnecting with Mojang's own server instead of the tests' stand-in, including what it
 * really sends when it kicks the player or stops.
 */
final class VanillaServerGameTest implements ClientGameTest {
	private static final String NAME = "Vanilla";
	private static final String CHAT = "hello from a join action";
	private static final String RESTART = "Server is restarting";
	private static final String BAN = "You are banned from this server";
	/** What the server logs for every player who joins. */
	private static final String JOINED = "joined the game";
	private static final float FAST = 5;
	private static final long CLOSE_TIMEOUT_MILLIS = 20_000;

	private final ClientGameTestContext context;

	VanillaServerGameTest(final ClientGameTestContext context) {
		this.context = context;
	}

	@Override
	public void run() {
		TestSupport.resetConfig(this.context);
		this.context.setWindow(TestSupport.WINDOW_WIDTH, TestSupport.WINDOW_HEIGHT, TestSupport.ROOMY_GUI_SCALE);
		this.context.runOnClient(client -> ServerListMod.config().setReconnectDelaySeconds(ReconnectRules.MIN_DELAY_SECONDS));
		try (VanillaServer server = new VanillaServer()) {
			this.start(server);
			this.checkPingAndJoin(server);
			this.checkKicks(server);
			this.checkRestart(server);
			this.checkLeaving(server);
		}
	}

	private void start(final VanillaServer server) {
		server.start();
		this.context.waitFor("the vanilla server", client -> server.isReady());
	}

	/** Joins from the server list, once the ping has answered. The server receives the join action as chat. */
	private void checkPingAndJoin(final VanillaServer server) {
		ServerData data = server.serverData(NAME);
		new ServerAutomation(ReconnectOverride.ON, JoinTrigger.EVERY_JOIN,
				Collections.singletonList(new JoinAction(JoinAction.Type.SEND_TEXT, CHAT, 0))).applyTo(data);
		TestSupport.saveServerData(this.context, Arrays.asList(data));
		GuiMultiplayer list = TestSupport.openServerList(this.context);
		ServerData shown = this.context.computeOnClient(client -> list.getServerList().getServerData(0));
		this.context.waitFor("the answer to the ping", client -> shown.pingToServer >= 0 && shown.populationInfo != null
				&& !shown.populationInfo.isEmpty());
		LOGGER.info("The vanilla server answered the ping after {} ms: {}", shown.pingToServer, shown.serverMOTD);
		check(shown.serverMOTD.contains(VanillaServer.MESSAGE_OF_THE_DAY), "message of the day: " + shown.serverMOTD);
		this.context.takeScreenshot("vanilla-server-ping");

		TestSupport.clickServer(this.context, list, NAME, TestSupport.LEFT);
		clickTranslated(this.context, "selectServer.select");
		this.waitForJoins(server, 1);
		this.context.waitFor("the join action", client -> server.hasLogged("> " + CHAT));
	}

	/** The reason decides whether the client joins again, and the join action runs again after it did. */
	private void checkKicks(final VanillaServer server) {
		this.kick(server, BAN);
		check(!TestSupport.hasButton(this.context, this.stopLabel()), "a ban should not start automatic reconnecting");
		clickTranslated(this.context, ReconnectControls.RECONNECT_KEY);
		this.waitForJoins(server, 2);
		check(!this.automatic(), "a reconnect by the player should not count as automatic");

		this.kick(server, RESTART);
		check(TestSupport.hasButton(this.context, this.stopLabel()), "a restart should start automatic reconnecting");
		this.context.atSpeed(FAST, () -> this.waitForJoins(server, 3));
		check(this.automatic(), "the automatic reconnect should count as automatic");
		this.context.waitFor("the join action after reconnecting", client -> server.countLogged("> " + CHAT) == 3);
	}

	/** Attempts fail while the server is down, and succeed once it is back. */
	private void checkRestart(final VanillaServer server) {
		GuiDisconnected stopped = this.endConnection(server::stop);
		LOGGER.info("The vanilla server stopped with the reason: {}", this.reason(stopped));
		check(TestSupport.hasButton(this.context, this.stopLabel()), "a stopped server should start automatic reconnecting");
		this.context.atSpeed(FAST, () -> {
			this.context.waitFor("a failed attempt", client -> client.currentScreen instanceof GuiDisconnected && client.currentScreen != stopped);
			LOGGER.info("An attempt failed with the reason: {}", this.reason((GuiDisconnected) TestSupport.screen(this.context)));
			check(TestSupport.hasButton(this.context, this.stopLabel()), "a failed attempt should be followed by another one");
		});
		server.start();
		this.context.atSpeed(FAST, () -> this.waitForJoins(server, 1));
		check(this.automatic(), "the automatic reconnect should count as automatic");
	}

	/** Opening the server list from the pause menu keeps the connection; the button below it leaves the server. */
	private void checkLeaving(final VanillaServer server) {
		this.context.pressKey(Keyboard.KEY_ESCAPE);
		waitForScreen(this.context, GuiIngameMenu.class);
		clickTranslated(this.context, PauseMenuButton.LABEL_KEY);
		waitForScreen(this.context, GuiMultiplayer.class);
		clickTranslated(this.context, "gui.cancel");
		waitForScreen(this.context, GuiIngameMenu.class);
		check(!server.hasLogged("left the game"), "opening the server list should not leave the server");
		clickTranslated(this.context, "menu.disconnect");
		waitForScreen(this.context, GuiMultiplayer.class);
		this.context.waitFor("the player to leave", client -> server.hasLogged("left the game"));
		server.stop();
	}

	private void waitForJoins(final VanillaServer server, final int count) {
		this.context.waitFor("join " + count + " on the vanilla server", client -> server.countLogged(JOINED) == count
				&& client.theWorld != null && client.currentScreen == null);
	}

	private void kick(final VanillaServer server, final String reason) {
		String player = this.context.computeOnClient(client -> client.getSession().getUsername());
		GuiDisconnected screen = this.endConnection(() -> server.command("kick " + player + " " + reason));
		checkEquals(reason, this.reason(screen), "reason of the kick");
	}

	/**
	 * Lets the server end the connection, and returns the screen that says why.
	 *
	 * <p>The client is paused until its connection is closed. A vanilla server closes the connection right after it sent
	 * the reason. If the client sent something at that moment, the connection would be reset, and the reason could get lost.
	 */
	private GuiDisconnected endConnection(final Runnable action) {
		this.context.runOnClient(client -> {
			NetworkManager connection = client.getNetHandler().getNetworkManager();
			action.run();
			long end = System.currentTimeMillis() + CLOSE_TIMEOUT_MILLIS;
			while (connection.isChannelOpen()) {
				check(System.currentTimeMillis() < end, "the server should have closed the connection");
				TestSupport.sleep(1);
			}
		});
		return waitForScreen(this.context, GuiDisconnected.class);
	}

	private String reason(final GuiDisconnected screen) {
		return TestSupport.<IChatComponent>field(GuiDisconnected.class, screen, "message").getUnformattedText();
	}

	private String stopLabel() {
		return this.context.computeOnClient(client -> I18n.format(ReconnectControls.STOP_KEY));
	}

	private boolean automatic() {
		return this.context.computeOnClient(client -> ServerSession.current().automatic());
	}
}
