package com.urntt.serverlist.gametest;

import static com.urntt.serverlist.gametest.ClientGameTestContext.LOGGER;
import static com.urntt.serverlist.gametest.ClientGameTestContext.check;
import static com.urntt.serverlist.gametest.ClientGameTestContext.checkEquals;
import static com.urntt.serverlist.gametest.TestSupport.clickButton;
import static com.urntt.serverlist.gametest.TestSupport.clickTranslated;
import static com.urntt.serverlist.gametest.TestSupport.waitForScreen;

import com.urntt.serverlist.ServerListKeyBindings;
import com.urntt.serverlist.ServerListMod;
import com.urntt.serverlist.config.ConfigMode;
import com.urntt.serverlist.config.ServerListConfigScreen;
import com.urntt.serverlist.pause.PauseMenuButton;
import com.urntt.serverlist.ping.PingerThreads;
import java.io.IOException;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.concurrent.ThreadPoolExecutor;
import java.util.stream.Collectors;
import java.util.stream.IntStream;
import java.util.stream.Stream;
import net.minecraft.client.gui.GuiButton;
import net.minecraft.client.gui.GuiDisconnected;
import net.minecraft.client.gui.GuiIngameMenu;
import net.minecraft.client.gui.GuiMainMenu;
import net.minecraft.client.gui.GuiMultiplayer;
import net.minecraft.client.gui.GuiShareToLan;
import net.minecraft.client.gui.ServerListEntryNormal;
import net.minecraft.client.multiplayer.ServerData;
import net.minecraft.client.resources.I18n;
import net.minecraft.client.settings.KeyBinding;
import org.lwjgl.input.Keyboard;

/**
 * Pings, the pause menu button, the keys that open the server list and the settings in game, and joining another server
 * from a list opened in game.
 */
final class MultiplayerGameTest implements ClientGameTest {
	/** As many as vanilla pings at once. */
	private static final int FIRST_PINGS = 5;
	/** One more than vanilla has threads. */
	private static final int SLOW_SERVERS = 6;
	private static final int VANILLA_THREADS = 5;
	private static final String LOCAL = "Local";
	private static final String LAN_KEY = "menu.shareToLan";

	private final ClientGameTestContext context;

	MultiplayerGameTest(final ClientGameTestContext context) {
		this.context = context;
	}

	@Override
	public void run() {
		TestSupport.resetConfig(this.context);
		this.context.setWindow(TestSupport.WINDOW_WIDTH, TestSupport.WINDOW_HEIGHT, TestSupport.ROOMY_GUI_SCALE);
		try (TestServer server = new TestServer(); TestServer other = new TestServer(); OldTestServer old = new OldTestServer()) {
			this.checkFirstPings(server);
			this.checkFasterPings(server);
			this.checkReverseDns(server, old);
			this.checkPauseMenuButton(server);
			this.checkKeys(server);
			this.checkSwitchingServers(server, other);
			this.checkFailedSwitch(other);
			this.checkLeavingSingleplayer(server);
		} catch (IOException e) {
			throw new AssertionError(e);
		}
	}

	/**
	 * The first ping creates the network threads of all pings. In vanilla, servers pinged in the meantime look offline; with
	 * faster pings, they all answer.
	 */
	private void checkFirstPings(final TestServer server) {
		List<ServerData> servers = new ArrayList<>();
		for (int i = 1; i <= FIRST_PINGS; i++) {
			servers.add(server.serverData("First " + i));
		}
		TestSupport.saveServerData(this.context, servers);

		for (boolean faster : new boolean[] {false, true}) {
			this.context.runOnClient(client -> {
				ServerListMod.config().setFasterServerPings(faster);
				SlowNetworkThreads.reset();
			});
			GuiMultiplayer screen = TestSupport.openServerList(this.context);
			this.context.waitFor("the end of the first pings", client -> this.firstPings(screen).allMatch(this::hasResult));
			long failed = this.context.computeOnClient(client -> this.firstPings(screen).filter(data -> data.pingToServer < 0).count());
			LOGGER.info("Failed pings of {} while the first one starts, faster pings {}: {}", FIRST_PINGS, faster, failed);
			if (faster) {
				checkEquals(0L, failed, "failed pings while the first one starts");
			} else {
				check(failed > 0, "without faster pings, vanilla's pings should fail while the first one starts");
			}
			this.context.setScreen(() -> null);
		}
	}

	private Stream<ServerData> firstPings(final GuiMultiplayer screen) {
		return IntStream.rangeClosed(1, FIRST_PINGS).mapToObj(i -> this.shownOnClient(screen, "First " + i));
	}

	private boolean hasResult(final ServerData data) {
		return data.pingToServer >= 0 || String.valueOf(data.serverMOTD).endsWith("Can't connect to server.");
	}

	/**
	 * With vanilla's five threads, six slow servers keep the last server from being pinged. With faster pings, it answers
	 * right away and shows its latency.
	 */
	private void checkFasterPings(final TestServer server) {
		List<ServerData> servers = new ArrayList<>();
		for (int i = 1; i <= SLOW_SERVERS; i++) {
			servers.add(new ServerData("Slow " + i, i + SlowServers.HOST_SUFFIX, false));
		}
		servers.add(server.serverData(LOCAL));
		TestSupport.saveServerData(this.context, servers);

		this.context.runOnClient(client -> {
			ServerListMod.config().setFasterServerPings(false);
			PingerThreads.configure(pinger(), false);
		});
		// Idle threads of earlier pings could still take a ping before they stop.
		this.context.waitFor("the end of the additional threads", client -> pinger().getPoolSize() <= VANILLA_THREADS);
		SlowServers.hold();
		GuiMultiplayer vanilla = TestSupport.openServerList(this.context);
		this.context.waitTicks(TestSupport.NOTHING_HAPPENS_TICKS);
		check(this.shown(vanilla, LOCAL).pingToServer < 0, "with vanilla's threads the last server should wait for the slow ones");
		checkEquals(VANILLA_THREADS, this.pingerThreads(), "pinger threads without faster pings");
		SlowServers.release();
		this.context.waitFor("the last server's ping after the slow ones", client -> this.shownOnClient(vanilla, LOCAL).pingToServer >= 0);

		this.context.runOnClient(client -> ServerListMod.config().setFasterServerPings(true));
		SlowServers.hold();
		GuiMultiplayer faster = TestSupport.openServerList(this.context);
		this.context.waitFor("the last server's ping next to the slow ones", client -> this.shownOnClient(faster, LOCAL).pingToServer >= 0);
		LOGGER.info("The last server's latency next to {} slow servers: {} ms", SLOW_SERVERS, this.shown(faster, LOCAL).pingToServer);
		check(this.shown(faster, "Slow 1").pingToServer < 0, "the slow servers should still wait");
		checkEquals(PingerThreads.FASTER_THREADS, this.pingerThreads(), "pinger threads with faster pings");
		this.context.takeScreenshot("pings");
		SlowServers.release();
	}

	private int pingerThreads() {
		return this.context.computeOnClient(client -> pinger().getCorePoolSize());
	}

	private static ThreadPoolExecutor pinger() {
		return TestSupport.field(ServerListEntryNormal.class, null, "field_148302_b");
	}

	private ServerData shown(final GuiMultiplayer screen, final String name) {
		return this.context.computeOnClient(client -> this.shownOnClient(screen, name));
	}

	private ServerData shownOnClient(final GuiMultiplayer screen, final String name) {
		for (int i = 0; i < screen.getServerList().countServers(); i++) {
			if (screen.getServerList().getServerData(i).serverName.equals(name)) {
				return screen.getServerList().getServerData(i);
			}
		}
		throw new AssertionError("no server " + name);
	}

	/**
	 * A literal IP address has its literal as host name when the connection is opened, for pings and for joining, so
	 * nothing looks the name up. With the setting off, it has none yet, as in vanilla. The ping for old versions, which
	 * vanilla tries after a failed one, is sent either way.
	 */
	private void checkReverseDns(final TestServer server, final OldTestServer old) {
		TestSupport.saveServerData(this.context, Arrays.asList(server.serverData(LOCAL), new ServerData("Old", old.serverIp(), false)));
		for (boolean skip : new boolean[] {true, false}) {
			this.context.runOnClient(client -> ServerListMod.config().setSkipReverseDnsForIpAddresses(skip));
			int oldPings = old.oldPings();
			ConnectionRecorder.ADDRESSES.clear();
			GuiMultiplayer screen = TestSupport.openServerList(this.context);
			this.context.waitFor("the ping of " + LOCAL, client -> this.shownOnClient(screen, LOCAL).pingToServer >= 0);
			this.context.waitFor("the ping for old versions", client -> old.oldPings() == oldPings + 1);
			String address = (skip ? "127.0.0.1" : "") + "/127.0.0.1";
			checkEquals(Arrays.asList(address, address), new ArrayList<>(ConnectionRecorder.ADDRESSES),
					"addresses pinged, skipping reverse DNS: " + skip);

			ConnectionRecorder.ADDRESSES.clear();
			TestSupport.join(this.context, server, server.serverData(LOCAL));
			checkEquals(Arrays.asList(address), new ArrayList<>(ConnectionRecorder.ADDRESSES),
					"address joined, skipping reverse DNS: " + skip);
			this.disconnect();
		}
	}

	/** Leaves a server like the pause menu's Disconnect button, which leads to the server list. */
	private void disconnect() {
		this.openPauseMenu();
		clickTranslated(this.context, "menu.disconnect");
		waitForScreen(this.context, GuiMultiplayer.class);
	}

	private void openPauseMenu() {
		this.context.pressKey(Keyboard.KEY_ESCAPE);
		waitForScreen(this.context, GuiIngameMenu.class);
	}

	private void checkPauseMenuButton(final TestServer server) {
		TestSupport.join(this.context, server, server.serverData(LOCAL));
		this.openPauseMenu();
		GuiButton button = this.pauseMenuButton();
		check(button != null, "the pause menu should have a server list button");
		this.context.runOnClient(client -> TestSupport.checkNoOverlap(
				client.currentScreen, TestSupport.buttons(client.currentScreen), "pause menu"));
		this.context.moveCursor(0, 0);
		this.context.takeScreenshot("pause-menu");
		this.checkPauseMenuRow();
		List<String> others = this.otherPauseMenuButtons();

		clickButton(this.context, button);
		waitForScreen(this.context, GuiMultiplayer.class);
		clickTranslated(this.context, "gui.cancel");
		waitForScreen(this.context, GuiIngameMenu.class);
		check(this.context.computeOnClient(client -> client.theWorld != null) && server.isPlayerConnected(),
				"opening the server list should not leave the server");

		this.context.runOnClient(client -> ServerListMod.config().setPauseMenuButton(false));
		this.reopenPauseMenu();
		this.checkVanillaPauseMenu(others, "with its setting off");
		this.context.runOnClient(client -> {
			ServerListMod.config().setPauseMenuButton(true);
			ServerListMod.config().setMode(ConfigMode.DISABLED);
		});
		this.reopenPauseMenu();
		this.checkVanillaPauseMenu(others, "in disabled mode");
		this.context.runOnClient(client -> ServerListMod.config().setMode(ConfigMode.CUSTOM));
		this.context.pressKey(Keyboard.KEY_ESCAPE);
		this.waitForGame();
	}

	/** The button and "Open to LAN" share a row, like vanilla's other pairs of buttons, and their labels fit. */
	private void checkPauseMenuRow() {
		GuiButton button = this.pauseMenuButton();
		this.context.runOnClient(client -> {
			GuiButton lan = TestSupport.findButton(client, I18n.format(LAN_KEY));
			GuiButton options = TestSupport.findButton(client, I18n.format("menu.options"));
			GuiButton modOptions = TestSupport.findButton(client, I18n.format("fml.menu.modoptions"));
			checkEquals(I18n.format("menu.multiplayer"), button.displayString, "label of the button");
			checkEquals(lan.yPosition, button.yPosition, "row of the button");
			checkEquals(options.xPosition, lan.xPosition, "left edge of the LAN button");
			checkEquals(options.width, lan.width, "width of the LAN button");
			checkEquals(modOptions.xPosition, button.xPosition, "left edge of the button");
			checkEquals(modOptions.width, button.width, "width of the button");
			for (GuiButton half : Arrays.asList(lan, button)) {
				check(client.fontRendererObj.getStringWidth(half.displayString) < half.width, TestSupport.describe(half) + " is too narrow");
			}
		});
	}

	/** Where the pause menu's buttons are, without the two that share a row. */
	private List<String> otherPauseMenuButtons() {
		return this.context.computeOnClient(client -> TestSupport.buttons(client.currentScreen).stream()
				.filter(button -> !(button instanceof PauseMenuButton) && !button.displayString.equals(I18n.format(LAN_KEY)))
				.map(TestSupport::describe).collect(Collectors.toList()));
	}

	private void checkVanillaPauseMenu(final List<String> others, final String when) {
		check(this.pauseMenuButton() == null, "the button should be gone " + when);
		checkEquals(others, this.otherPauseMenuButtons(), "the other buttons " + when);
		checkEquals(200, this.context.computeOnClient(client -> TestSupport.findButton(client, I18n.format(LAN_KEY)).width),
				"width of the LAN button " + when);
	}

	private void reopenPauseMenu() {
		this.context.pressKey(Keyboard.KEY_ESCAPE);
		this.waitForGame();
		this.openPauseMenu();
	}

	private void waitForGame() {
		this.context.waitFor("the game without a screen", client -> client.currentScreen == null);
	}

	private GuiButton pauseMenuButton() {
		return this.context.computeOnClient(client -> TestSupport.buttons(client.currentScreen).stream()
				.filter(PauseMenuButton.class::isInstance).findFirst().orElse(null));
	}

	/** Both keys are unbound by default. The one for the settings also works in disabled mode, to turn the mod on again. */
	private void checkKeys(final TestServer server) {
		check(server.isPlayerConnected(), "the player should still be on the server");
		KeyBinding open = ServerListKeyBindings.open();
		KeyBinding openConfig = ServerListKeyBindings.openConfig();
		checkEquals(Keyboard.KEY_NONE, open.getKeyCodeDefault(), "default key of Open Server List");
		checkEquals(Keyboard.KEY_NONE, openConfig.getKeyCodeDefault(), "default key of Open Server List Settings");
		this.bind(open, Keyboard.KEY_J);
		this.bind(openConfig, Keyboard.KEY_K);

		this.context.pressKey(Keyboard.KEY_J);
		waitForScreen(this.context, GuiMultiplayer.class);
		clickTranslated(this.context, "gui.cancel");
		this.waitForGame();

		this.context.runOnClient(client -> ServerListMod.config().setMode(ConfigMode.DISABLED));
		this.context.pressKey(Keyboard.KEY_J);
		this.context.waitTicks(TestSupport.NOTHING_HAPPENS_TICKS);
		this.waitForGame();
		this.context.pressKey(Keyboard.KEY_K);
		waitForScreen(this.context, ServerListConfigScreen.class);
		clickTranslated(this.context, "gui.done");
		this.waitForGame();
		this.context.runOnClient(client -> ServerListMod.config().setMode(ConfigMode.CUSTOM));
		this.bind(open, Keyboard.KEY_NONE);
		this.bind(openConfig, Keyboard.KEY_NONE);
	}

	private void bind(final KeyBinding binding, final int keyCode) {
		this.context.runOnClient(client -> {
			binding.setKeyCode(keyCode);
			KeyBinding.resetKeyBindingArrayAndHash();
		});
	}

	/** Joining from the list opened in the pause menu leaves the current server first. */
	private void checkSwitchingServers(final TestServer server, final TestServer other) {
		TestSupport.saveServerData(this.context, Arrays.asList(server.serverData(LOCAL), other.serverData("Other")));
		this.openPauseMenu();
		clickButton(this.context, this.pauseMenuButton());
		GuiMultiplayer list = waitForScreen(this.context, GuiMultiplayer.class);
		TestSupport.clickServer(this.context, list, "Other", TestSupport.LEFT);
		clickTranslated(this.context, "selectServer.select");
		TestSupport.waitForWorld(this.context, other, 1);
		check(!server.isPlayerConnected(), "joining another server should leave the current one");
		checkEquals("Other", this.context.computeOnClient(client -> client.getCurrentServerData().serverName), "current server");
	}

	/** If the other server cannot be reached, the player comes back to the list, and from there to the title screen. */
	private void checkFailedSwitch(final TestServer current) {
		TestSupport.saveServerData(this.context, Arrays.asList(new ServerData("Closed", "127.0.0.1:1", false)));
		this.openPauseMenu();
		clickButton(this.context, this.pauseMenuButton());
		GuiMultiplayer list = waitForScreen(this.context, GuiMultiplayer.class);
		TestSupport.clickServer(this.context, list, "Closed", TestSupport.LEFT);
		clickTranslated(this.context, "selectServer.select");
		waitForScreen(this.context, GuiDisconnected.class);
		check(!current.isPlayerConnected(), "joining another server should leave the current one, even if that fails");
		clickTranslated(this.context, "gui.toMenu");
		check(waitForScreen(this.context, GuiMultiplayer.class) == list, "a failed attempt should lead back to the server list");
		clickTranslated(this.context, "gui.cancel");
		waitForScreen(this.context, GuiMainMenu.class);
	}

	private void checkLeavingSingleplayer(final TestServer server) {
		TestSupport.saveServerData(this.context, Arrays.asList(server.serverData(LOCAL)));
		int logins = server.logins();
		this.context.createWorld();
		for (String language : Arrays.asList("zh_CN", "en_US")) {
			this.context.switchLanguage(language);
			this.openPauseMenu();
			this.checkPauseMenuRow();
			this.context.moveCursor(0, 0);
			this.context.takeScreenshot("pause-menu-singleplayer-" + language);
			clickTranslated(this.context, LAN_KEY);
			waitForScreen(this.context, GuiShareToLan.class);
			clickTranslated(this.context, "gui.cancel");
			waitForScreen(this.context, GuiIngameMenu.class);
			this.context.pressKey(Keyboard.KEY_ESCAPE);
			this.waitForGame();
		}
		this.openPauseMenu();
		clickButton(this.context, this.pauseMenuButton());
		GuiMultiplayer list = waitForScreen(this.context, GuiMultiplayer.class);
		TestSupport.clickServer(this.context, list, LOCAL, TestSupport.LEFT);
		clickTranslated(this.context, "selectServer.select");
		TestSupport.waitForWorld(this.context, server, logins + 1);
		check(!this.context.computeOnClient(net.minecraft.client.Minecraft::isIntegratedServerRunning),
				"joining a server should close the singleplayer world");
		this.disconnect();
		this.context.setScreen(() -> null);
	}
}
