package com.urntt.serverlist.gametest;

import static com.urntt.serverlist.gametest.ClientGameTestContext.LOGGER;
import static com.urntt.serverlist.gametest.ClientGameTestContext.check;
import static com.urntt.serverlist.gametest.ClientGameTestContext.checkEquals;
import static com.urntt.serverlist.gametest.TestSupport.clickButton;
import static com.urntt.serverlist.gametest.TestSupport.waitForScreen;

import com.urntt.serverlist.ServerListMod;
import com.urntt.serverlist.automation.JoinAction;
import com.urntt.serverlist.automation.JoinTrigger;
import com.urntt.serverlist.automation.ReconnectOverride;
import com.urntt.serverlist.automation.ServerAutomation;
import com.urntt.serverlist.automation.ServerSession;
import com.urntt.serverlist.config.ConfigMode;
import com.urntt.serverlist.config.ReconnectRules;
import com.urntt.serverlist.config.Seconds;
import com.urntt.serverlist.config.SettingKeys;
import com.urntt.serverlist.reconnect.DisconnectedScreenExt;
import com.urntt.serverlist.reconnect.ReconnectControls;
import com.urntt.serverlist.reconnect.ReconnectKeywords;
import java.io.IOException;
import java.net.InetAddress;
import java.net.ServerSocket;
import java.net.Socket;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiButton;
import net.minecraft.client.gui.GuiDisconnected;
import net.minecraft.client.gui.GuiMainMenu;
import net.minecraft.client.gui.GuiMultiplayer;
import net.minecraft.client.multiplayer.GuiConnecting;
import net.minecraft.client.multiplayer.ServerAddress;
import net.minecraft.client.multiplayer.ServerData;
import net.minecraft.client.resources.I18n;
import net.minecraft.network.NetworkManager;
import net.minecraft.util.ChatComponentText;
import net.minecraft.util.ChatComponentTranslation;
import net.minecraft.util.IChatComponent;
import net.minecraftforge.fml.client.FMLClientHandler;
import net.minecraftforge.fml.relauncher.ReflectionHelper;
import org.lwjgl.input.Keyboard;

/**
 * The Reconnect button and automatic reconnecting, with a server that kicks the player, refuses logins or stops.
 */
final class ReconnectGameTest implements ClientGameTest {
	private static final String RESTART = "Server is restarting, please come back soon";
	private static final String BAN = "You are banned from this server";
	private static final int DELAY_TICKS = Seconds.TICKS_PER_SECOND * TestSupport.RECONNECT_DELAY_SECONDS;
	/** Makes the client run this many times as many ticks, to shorten the countdowns. */
	private static final float FAST = 5;
	private static final int ACCEPT_TIMEOUT_MILLIS = 10_000;
	/** Nothing listens on this port, so attempts fail at once. */
	private static final String CLOSED_ADDRESS = "127.0.0.1:1";
	/** Longer than an attempt to connect to it takes. */
	private static final long FAILURE_MILLIS = 1000;

	private final ClientGameTestContext context;
	private TestServer server;
	private ServerData data;

	ReconnectGameTest(final ClientGameTestContext context) {
		this.context = context;
	}

	@Override
	public void run() {
		TestSupport.resetConfig(this.context);
		this.context.setWindow(TestSupport.WINDOW_WIDTH, TestSupport.WINDOW_HEIGHT, TestSupport.ROOMY_GUI_SCALE);
		this.context.runOnClient(client -> ServerListMod.config().setReconnectDelaySeconds(TestSupport.RECONNECT_DELAY_SECONDS));
		this.checkReasonStoredBeforeClosing();
		this.checkChineseReason();
		this.checkClosedByServer();
		this.checkFailureAtOnce();
		this.checkStopWhileConnecting();
		this.checkUnlimited();
		try (TestServer testServer = new TestServer()) {
			this.server = testServer;
			this.data = testServer.serverData("Local");
			this.checkAutomaticReconnect();
			this.checkOtherReason();
			this.checkStop();
			this.checkOverride();
			this.checkAtOnce();
			this.checkSwitches();
			this.checkGivingUp();
			this.checkSmallScreen();
			this.checkLaunchArgument();
		}
	}

	/**
	 * The reason is known when the connection closes. Otherwise the main thread can notice the closed connection first
	 * and show "Disconnected", which matches no keyword.
	 */
	private void checkReasonStoredBeforeClosing() {
		NetworkManager connection = new NetworkManager(net.minecraft.network.EnumPacketDirection.CLIENTBOUND);
		String[] atClose = new String[1];
		io.netty.channel.embedded.EmbeddedChannel channel = new io.netty.channel.embedded.EmbeddedChannel(
				new io.netty.channel.ChannelOutboundHandlerAdapter() {
					@Override
					public void close(final io.netty.channel.ChannelHandlerContext handler, final io.netty.channel.ChannelPromise promise)
							throws Exception {
						IChatComponent reason = connection.getExitMessage();
						atClose[0] = reason == null ? null : reason.getUnformattedText();
						super.close(handler, promise);
					}
				}, connection);
		check(channel.isOpen(), "the test connection should be open");
		connection.closeChannel(new ChatComponentText(RESTART));
		check(!channel.isOpen(), "the test connection should be closed");
		checkEquals(RESTART, atClose[0], "reason known when the connection closes");
	}

	/** The default keywords also match vanilla's messages while the game is not in English. */
	private void checkChineseReason() {
		this.context.switchLanguage("zh_CN");
		this.context.runOnClient(client -> {
			IChatComponent timeout = new ChatComponentTranslation("disconnect.genericReason",
					new ChatComponentTranslation("disconnect.timeout"));
			String shown = timeout.getUnformattedText();
			check(!shown.toLowerCase(Locale.ROOT).contains("timed out"), "vanilla's timeout message should be translated: " + shown);
			check(ReconnectKeywords.matches(timeout, Collections.singletonList("timed out")), "the English keyword should match " + shown);
			check(ReconnectKeywords.matches(timeout, Collections.singletonList(shown)), "the shown text should match: " + shown);
			check(ReconnectKeywords.matches(new ChatComponentTranslation("disconnect.genericReason",
					"Internal Exception: java.io.IOException: Connection reset by peer"), ReconnectRules.DEFAULT_KEYWORDS),
					"a broken connection should match the default keywords");
			check(!ReconnectKeywords.matches(new ChatComponentTranslation("disconnect.kicked"), ReconnectRules.DEFAULT_KEYWORDS),
					"a kick should not match the default keywords");
		});
		this.context.switchLanguage("en_US");
	}

	/** A server that crashes closes the connection without a reason, which vanilla shows as "Disconnected". */
	private void checkClosedByServer() {
		this.context.runOnClient(client -> ServerListMod.config().setAutoReconnect(true));
		try (ServerSocket silent = new ServerSocket(0, 1, InetAddress.getLoopbackAddress())) {
			silent.setSoTimeout(ACCEPT_TIMEOUT_MILLIS);
			TestSupport.connect(this.context, new ServerData(
					"Silent", silent.getInetAddress().getHostAddress() + ":" + silent.getLocalPort(), false));
			this.closeWithoutReason(silent);
			GuiDisconnected screen = waitForScreen(this.context, GuiDisconnected.class);
			IChatComponent shown = TestSupport.field(GuiDisconnected.class, screen, "message");
			checkEquals(this.context.computeOnClient(client -> I18n.format("disconnect.endOfStream")), shown.getUnformattedText(),
					"reason after the server closed the connection");
			this.checkCountdown(1, ReconnectRules.DEFAULT_MAX_ATTEMPTS);
		} catch (IOException e) {
			throw new AssertionError(e);
		}
		this.context.runOnClient(client -> ServerListMod.config().setAutoReconnect(false));
		this.context.setScreen(GuiMainMenu::new);
	}

	/**
	 * An attempt can fail before its connecting screen is shown, which must not stay open then. Waiting between creating
	 * and showing that screen makes this certain.
	 */
	private void checkFailureAtOnce() {
		ServerData offline = new ServerData("Offline", CLOSED_ADDRESS, false);
		this.context.setScreen(() -> {
			GuiConnecting connecting = new GuiConnecting(new GuiMultiplayer(new GuiMainMenu()), Minecraft.getMinecraft(), offline);
			TestSupport.sleep(FAILURE_MILLIS);
			return connecting;
		});
		waitForScreen(this.context, GuiDisconnected.class);
	}

	private void closeWithoutReason(final ServerSocket server) throws IOException {
		try (Socket connection = server.accept()) {
			this.context.waitTicks(10);
			// With unread data left, closing would reset the connection instead of ending it.
			int unread = connection.getInputStream().available();
			checkEquals((long) unread, connection.getInputStream().skip(unread), "bytes read before closing the connection");
		}
	}

	/** Escape also works while an attempt is connecting, here to a server that answers nothing. */
	private void checkStopWhileConnecting() {
		this.context.runOnClient(client -> {
			ServerListMod.config().setAutoReconnect(true);
			ServerListMod.config().setReconnectDelaySeconds(0);
		});
		try (ServerSocket silent = new ServerSocket(0, 1, InetAddress.getLoopbackAddress())) {
			silent.setSoTimeout(ACCEPT_TIMEOUT_MILLIS);
			TestSupport.connect(this.context, new ServerData(
					"Silent", silent.getInetAddress().getHostAddress() + ":" + silent.getLocalPort(), false));
			this.closeWithoutReason(silent);
			this.context.waitFor("an automatic attempt", client -> client.currentScreen instanceof GuiConnecting && isAutomatic());
			try (Socket attempt = silent.accept()) {
				this.context.waitTicks(10);
				check(attempt.isConnected() && TestSupport.screen(this.context) instanceof GuiConnecting, "the attempt ended by itself");
				this.context.pressKey(Keyboard.KEY_ESCAPE);
				this.context.waitTicks(10);
				check(TestSupport.screen(this.context) instanceof GuiConnecting, "Escape ended the attempt instead of the ones after it");
			}
			this.checkStopped("while connecting");
		} catch (IOException e) {
			throw new AssertionError(e);
		}
		this.resetReconnecting();
	}

	/** The screen stays, and says that automatic reconnecting was stopped. */
	private GuiDisconnected checkStopped(final String when) {
		GuiDisconnected last = waitForScreen(this.context, GuiDisconnected.class);
		this.context.atSpeed(FAST, () -> this.context.waitTicks(DELAY_TICKS + TestSupport.NOTHING_HAPPENS_TICKS));
		checkEquals(last, TestSupport.screen(this.context), "screen some time after pressing Escape " + when);
		this.checkNoCountdown("after pressing Escape " + when);
		this.checkEnded(ReconnectControls.STOPPED_KEY);
		return last;
	}

	private void resetReconnecting() {
		this.context.runOnClient(client -> {
			ServerListMod.config().setAutoReconnect(false);
			ServerListMod.config().setReconnectDelaySeconds(TestSupport.RECONNECT_DELAY_SECONDS);
			ServerListMod.config().setReconnectMaxAttempts(ReconnectRules.DEFAULT_MAX_ATTEMPTS);
		});
		this.context.setScreen(GuiMainMenu::new);
	}

	/**
	 * Without a limit and a delay, attempts go on for longer than the slider allows, until the player presses Escape.
	 * The player's own attempt starts again.
	 */
	private void checkUnlimited() {
		this.context.runOnClient(client -> {
			ServerListMod.config().setAutoReconnect(true);
			ServerListMod.config().setReconnectMaxAttempts(-1);
		});
		String unlimited = this.context.computeOnClient(client -> I18n.format(SettingKeys.UNLIMITED));
		TestSupport.connect(this.context, new ServerData("Offline", CLOSED_ADDRESS, false));
		waitForScreen(this.context, GuiDisconnected.class);
		this.checkCountdown(1, unlimited);
		TestSupport.hoverButton(this.context, this.controls().stopButton());
		this.context.takeScreenshot("reconnect-unlimited");
		this.context.pressKey(Keyboard.KEY_ESCAPE);
		this.context.waitForFrame();
		this.checkNoCountdown("after pressing Escape");
		this.checkEnded(ReconnectControls.STOPPED_KEY);

		this.context.runOnClient(client -> ServerListMod.config().setReconnectDelaySeconds(0));
		int beyond = ReconnectRules.MAX_ATTEMPTS.sliderMax() + 5;
		long start = System.currentTimeMillis();
		clickButton(this.context, this.controls().reconnectButton());
		this.context.atSpeed(FAST, () -> this.context.waitFor(beyond + " attempts",
				client -> ServerSession.current() != null && ServerSession.current().nextAttempt() > beyond));
		LOGGER.info("Made {} attempts without a delay in {} ms", beyond, System.currentTimeMillis() - start);
		this.context.pressKey(Keyboard.KEY_ESCAPE);
		GuiDisconnected last = this.checkStopped("between attempts without a delay");
		this.context.runOnClient(client -> ServerListMod.config().setReconnectDelaySeconds(TestSupport.RECONNECT_DELAY_SECONDS));
		clickButton(this.context, this.controls().reconnectButton());
		this.waitForNewScreen(last);
		this.checkCountdown(1, unlimited);
		this.resetReconnecting();
	}

	/**
	 * After a restart the client waits for the countdown and joins again. Attempts add up until the player stayed on the
	 * server for a minute.
	 */
	private void checkAutomaticReconnect() {
		this.context.runOnClient(client -> ServerListMod.config().setAutoReconnect(true));
		TestSupport.join(this.context, this.server, this.data);
		check(!this.automatic(), "a join by the player should not count as automatic");

		int logins = this.server.logins();
		this.kick(RESTART);
		this.checkCountdown(1, ReconnectRules.DEFAULT_MAX_ATTEMPTS);
		this.context.takeScreenshot("reconnect-countdown");
		this.context.waitTicks(DELAY_TICKS / 2);
		checkEquals(logins, this.server.logins(), "logins before the countdown ended");
		// Resizing the window must neither stop the countdown nor add the buttons twice.
		this.context.setWindow(TestSupport.SMALL_WINDOW_WIDTH, TestSupport.SMALL_WINDOW_HEIGHT, TestSupport.AUTO_GUI_SCALE);
		checkEquals(3, this.context.computeOnClient(client -> TestSupport.buttons(client.currentScreen).size()), "buttons after resizing");
		this.context.setWindow(TestSupport.WINDOW_WIDTH, TestSupport.WINDOW_HEIGHT, TestSupport.ROOMY_GUI_SCALE);
		TestSupport.waitForWorld(this.context, this.server, logins + 1);
		check(this.automatic(), "the automatic reconnect should count as automatic");

		this.kick(RESTART);
		this.checkCountdown(2, ReconnectRules.DEFAULT_MAX_ATTEMPTS);
		long start = System.currentTimeMillis();
		this.reconnectByButton();
		long millis = System.currentTimeMillis() - start;
		LOGGER.info("Reconnected {} ms after pressing the button during a countdown of {} ticks", millis, DELAY_TICKS);
		check(this.automatic(), "pressing the button during the countdown should make the planned attempt");

		// Skip most of the minute; the rest has to count by itself.
		this.context.runOnClient(client -> ReflectionHelper.setPrivateValue(ServerSession.class, ServerSession.current(),
				ServerSession.STABLE_TICKS - 5, "onlineTicks"));
		this.context.waitTicks(10);
		this.kick(RESTART);
		this.checkCountdown(1, ReconnectRules.DEFAULT_MAX_ATTEMPTS);
		this.reconnectByButton();
	}

	/** A reason without a keyword only offers the button. */
	private void checkOtherReason() {
		this.kick(BAN);
		this.checkNoCountdown("after a ban");
		check(this.controls().stopButton() == null, "there should be nothing to stop after a ban");
		this.context.takeScreenshot("reconnect-button");
		this.reconnectByButton();
		check(!this.automatic(), "a reconnect by the player should not count as automatic");
	}

	private void checkStop() {
		this.kick(RESTART);
		this.checkCountdown(1, ReconnectRules.DEFAULT_MAX_ATTEMPTS);
		int logins = this.server.logins();
		clickButton(this.context, this.controls().stopButton());
		this.checkNoCountdown("after stopping");
		this.checkEnded(ReconnectControls.STOPPED_KEY);
		this.context.atSpeed(FAST, () -> this.context.waitTicks(DELAY_TICKS + TestSupport.NOTHING_HAPPENS_TICKS));
		checkEquals(logins, this.server.logins(), "logins after stopping");
		this.reconnectByButton();
		check(!this.automatic(), "a reconnect after stopping should not count as automatic");
	}

	/** A server's own choice wins over the setting, in both directions. */
	private void checkOverride() {
		this.override(ReconnectOverride.OFF);
		this.kick(RESTART);
		this.checkNoCountdown("for a server with automatic reconnecting off");
		this.reconnectByButton();

		this.context.runOnClient(client -> ServerListMod.config().setAutoReconnect(false));
		this.override(ReconnectOverride.FOLLOW);
		this.kick(RESTART);
		this.checkNoCountdown("with automatic reconnecting off");
		this.reconnectByButton();

		this.override(ReconnectOverride.ON);
		this.kick(BAN);
		this.checkNoCountdown("for a ban from a server with automatic reconnecting on");
		this.reconnectByButton();
		this.kick(RESTART);
		this.checkCountdown(1, ReconnectRules.DEFAULT_MAX_ATTEMPTS);
		this.override(ReconnectOverride.FOLLOW);
	}

	/**
	 * Without a delay, the client reconnects as soon as it shows the disconnected screen. With no attempts allowed, it
	 * never does.
	 */
	private void checkAtOnce() {
		this.reconnectByButton();
		this.context.runOnClient(client -> {
			ServerListMod.config().setAutoReconnect(true);
			ServerListMod.config().setReconnectDelaySeconds(0);
		});
		int logins = this.server.logins();
		long start = System.currentTimeMillis();
		this.server.kick(RESTART);
		TestSupport.waitForWorld(this.context, this.server, logins + 1);
		long millis = System.currentTimeMillis() - start;
		LOGGER.info("Back on the server {} ms after the kick, with a delay of 0 s", millis);
		check(millis < 1000 * TestSupport.RECONNECT_DELAY_SECONDS / 2, "a delay of 0 s took " + millis + " ms");
		check(this.automatic(), "the reconnect without a delay should count as automatic");

		this.context.runOnClient(client -> {
			ServerListMod.config().setReconnectDelaySeconds(TestSupport.RECONNECT_DELAY_SECONDS);
			ServerListMod.config().setReconnectMaxAttempts(0);
		});
		this.kick(RESTART);
		this.checkNoCountdown("with no attempts allowed");
		check(this.controls().stopButton() == null, "there should be nothing to stop with no attempts allowed");
		this.context.runOnClient(client -> {
			ServerListMod.config().setReconnectMaxAttempts(ReconnectRules.DEFAULT_MAX_ATTEMPTS);
			ServerListMod.config().setAutoReconnect(false);
		});
	}

	private void override(final ReconnectOverride override) {
		this.context.runOnClient(client -> new ServerAutomation(
				override, JoinTrigger.EVERY_JOIN, Collections.<JoinAction>emptyList()).applyTo(this.data));
	}

	/** Without the setting, in disabled mode, and without a server to go back to, the screen is vanilla's. */
	private void checkSwitches() {
		check(this.openDisconnected() != null, "the screen should have a Reconnect button");
		this.context.runOnClient(client -> ServerListMod.config().setReconnectButton(false));
		check(this.openDisconnected() == null, "the Reconnect button should be gone with its setting off");
		this.context.runOnClient(client -> ServerListMod.config().setAutoReconnect(true));
		check(this.openDisconnected() != null, "automatic reconnecting should show its countdown while the button is turned off");
		this.context.runOnClient(client -> {
			ServerListMod.config().setReconnectButton(true);
			ServerListMod.config().setMode(ConfigMode.DISABLED);
		});
		check(this.openDisconnected() == null, "the Reconnect button should be gone in disabled mode");
		this.context.runOnClient(client -> ServerListMod.config().setMode(ConfigMode.CUSTOM));

		// Back in the menus there is no server left to reconnect to, for example after leaving a singleplayer world.
		this.context.setScreen(GuiMainMenu::new);
		check(this.openDisconnected() == null, "there should be no Reconnect button without a server");
	}

	private ReconnectControls openDisconnected() {
		this.context.setScreen(() -> new GuiDisconnected(new GuiMultiplayer(new GuiMainMenu()), "disconnect.lost",
				new ChatComponentText(RESTART)));
		return this.controls();
	}

	/** A server that is down answers no attempt, and a ban ends the attempts early. */
	private void checkGivingUp() {
		this.context.runOnClient(client -> ServerListMod.config().setReconnectMaxAttempts(2));
		TestSupport.join(this.context, this.server, this.data);
		this.server.stopListening();
		this.kick(RESTART);
		this.checkCountdown(1, 2);
		this.context.atSpeed(FAST, () -> {
			this.waitForNextFailure();
			this.checkCountdown(2, 2);
			this.waitForNextFailure();
		});
		this.checkNoCountdown("after the last attempt");
		this.checkEnded(ReconnectControls.GAVE_UP_KEY, 2);
		this.context.takeScreenshot("reconnect-gave-up");

		// An attempt by the player starts the count again.
		GuiDisconnected previous = (GuiDisconnected) TestSupport.screen(this.context);
		clickButton(this.context, this.controls().reconnectButton());
		this.waitForNewScreen(previous);
		this.checkCountdown(1, 2);

		this.server.start();
		this.server.refuseLogins(BAN);
		this.context.atSpeed(FAST, this::waitForNextFailure);
		this.checkNoCountdown("after a ban during automatic reconnecting");
		this.server.refuseLogins(null);
		this.reconnectByButton();
		this.context.runOnClient(client -> ServerListMod.config().setReconnectMaxAttempts(ReconnectRules.DEFAULT_MAX_ATTEMPTS));
	}

	/** A long reason leaves little space below it. */
	private void checkSmallScreen() {
		this.context.setWindow(TestSupport.SMALL_WINDOW_WIDTH, TestSupport.SMALL_WINDOW_HEIGHT, TestSupport.AUTO_GUI_SCALE);
		StringBuilder reason = new StringBuilder("Server is restarting");
		for (int line = 1; line <= 15; line++) {
			reason.append("\nLine ").append(line);
		}
		this.kick(reason.toString());
		this.checkCountdown(1, ReconnectRules.DEFAULT_MAX_ATTEMPTS);
		this.context.runOnClient(client -> TestSupport.checkNoOverlap(
				client.currentScreen, TestSupport.buttons(client.currentScreen), "long disconnect reason"));
		this.context.takeScreenshot("reconnect-long-reason");
		this.context.setWindow(TestSupport.WINDOW_WIDTH, TestSupport.WINDOW_HEIGHT, TestSupport.ROOMY_GUI_SCALE);
		TestSupport.clickTranslated(this.context, "gui.toMenu");
		waitForScreen(this.context, GuiMultiplayer.class);
		check(this.context.computeOnClient(client -> ServerSession.current() == null), "the server list should end the session");
		this.context.runOnClient(client -> ServerListMod.config().setAutoReconnect(false));
	}

	/**
	 * Joins like the game does when it starts with {@code --server}. Forge only passes a server on if it answers, so the
	 * mod has to remember the address otherwise.
	 */
	private void checkLaunchArgument() {
		this.context.runOnClient(client -> ServerListMod.config().setAutoReconnect(true));
		int logins = this.server.logins();
		this.joinAtStartup();
		TestSupport.waitForWorld(this.context, this.server, logins + 1);
		this.kick(BAN);
		this.checkNoCountdown("after a ban from the server of the launch argument");
		this.reconnectByButton();
		this.kick(BAN);

		this.server.stopListening();
		this.context.setScreen(GuiMainMenu::new);
		this.joinAtStartup();
		waitForScreen(this.context, GuiDisconnected.class);
		check(this.context.computeOnClient(client -> client.getCurrentServerData() == null), "Forge should not know the server");
		this.checkCountdown(1, ReconnectRules.DEFAULT_MAX_ATTEMPTS);
		this.server.start();
		this.context.atSpeed(FAST, () -> TestSupport.waitForWorld(this.context, this.server, logins + 3));
		check(this.automatic(), "the automatic reconnect should count as automatic");
		this.kick(BAN);
		this.checkNoCountdown("after a ban from a server that was down at first");
		this.context.runOnClient(client -> ServerListMod.config().setAutoReconnect(false));

		// Without a reconnect in between, the server is still unknown while the player is on it.
		ServerData unknown = this.data;
		this.context.runOnClient(client -> client.displayGuiScreen(new GuiConnecting(new GuiMainMenu(), client,
				ServerAddress.fromString(unknown.serverIP).getIP(), ServerAddress.fromString(unknown.serverIP).getPort())));
		TestSupport.waitForWorld(this.context, this.server, logins + 4);
		this.context.waitTicks(TestSupport.NOTHING_HAPPENS_TICKS);
		this.kick(BAN);
		this.reconnectByButton();
		this.kick(BAN);
		this.context.setScreen(GuiMainMenu::new);
	}

	private void joinAtStartup() {
		ServerAddress address = ServerAddress.fromString(this.data.serverIP);
		this.context.runOnClient(client -> FMLClientHandler.instance().connectToServerAtStartup(address.getIP(), address.getPort()));
	}

	private void waitForNextFailure() {
		this.waitForNewScreen((GuiDisconnected) TestSupport.screen(this.context));
	}

	private void waitForNewScreen(final GuiDisconnected previous) {
		this.context.waitFor("another failed attempt", client -> client.currentScreen instanceof GuiDisconnected
				&& client.currentScreen != previous);
		this.context.waitForFrame();
	}

	private void kick(final String reason) {
		this.server.kick(reason);
		GuiDisconnected screen = waitForScreen(this.context, GuiDisconnected.class);
		IChatComponent shown = TestSupport.field(GuiDisconnected.class, screen, "message");
		checkEquals(reason, shown.getUnformattedText(), "disconnect reason");
	}

	private void reconnectByButton() {
		int logins = this.server.logins();
		clickButton(this.context, this.controls().reconnectButton());
		TestSupport.waitForWorld(this.context, this.server, logins + 1);
	}

	private boolean automatic() {
		return this.context.computeOnClient(client -> isAutomatic());
	}

	private static boolean isAutomatic() {
		return ServerSession.current() != null && ServerSession.current().automatic();
	}

	private ReconnectControls controls() {
		return this.context.computeOnClient(
				client -> ((DisconnectedScreenExt) client.currentScreen).serverlist$reconnectControls());
	}

	/** The button counts down to the attempt with this number, and another button can stop that. */
	private void checkCountdown(final int attempt, final Object maxAttempts) {
		ReconnectControls controls = this.controls();
		check(controls != null && controls.stopButton() != null, "automatic reconnecting should apply");
		String label = this.context.computeOnClient(client -> controls.reconnectButton().displayString);
		List<String> possible = this.context.computeOnClient(client -> {
			List<String> labels = new java.util.ArrayList<>();
			for (int seconds = 1; seconds <= TestSupport.RECONNECT_DELAY_SECONDS; seconds++) {
				labels.add(I18n.format(ReconnectControls.COUNTDOWN_KEY, seconds, attempt, maxAttempts));
			}
			return labels;
		});
		check(possible.contains(label), "expected a countdown for attempt " + attempt + " of " + maxAttempts + ", but the button shows: " + label);
		check(controls.stopButton().enabled, "it should be possible to stop the countdown");
	}

	private void checkNoCountdown(final String when) {
		check(TestSupport.screen(this.context) instanceof GuiDisconnected, "the disconnected screen should be shown " + when);
		check(this.controls() != null, "there should be a Reconnect button " + when);
		GuiButton button = this.controls().reconnectButton();
		checkEquals(this.context.computeOnClient(client -> I18n.format(ReconnectControls.RECONNECT_KEY)), button.displayString,
				"label of the Reconnect button " + when);
	}

	/** The button that stopped the countdown says why no further attempt follows. */
	private void checkEnded(final String key, final Object... arguments) {
		GuiButton button = this.controls().stopButton();
		checkEquals(this.context.computeOnClient(client -> I18n.format(key, arguments)), button.displayString, "note about the end");
		check(!button.enabled, "the note about the end should not be a working button");
	}
}
