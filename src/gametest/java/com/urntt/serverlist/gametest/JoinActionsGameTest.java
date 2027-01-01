package com.urntt.serverlist.gametest;

import static com.urntt.serverlist.gametest.ClientGameTestContext.LOGGER;
import static com.urntt.serverlist.gametest.ClientGameTestContext.check;
import static com.urntt.serverlist.gametest.ClientGameTestContext.checkEquals;
import static com.urntt.serverlist.gametest.TestSupport.clickButton;
import static com.urntt.serverlist.gametest.TestSupport.clickTranslated;
import static com.urntt.serverlist.gametest.TestSupport.waitForScreen;

import com.urntt.serverlist.ServerListMod;
import com.urntt.serverlist.automation.AutomationKeys;
import com.urntt.serverlist.automation.JoinAction;
import com.urntt.serverlist.automation.JoinActionRunner;
import com.urntt.serverlist.automation.JoinTrigger;
import com.urntt.serverlist.automation.ReconnectOverride;
import com.urntt.serverlist.automation.ServerAutomation;
import com.urntt.serverlist.automation.ServerAutomationScreen;
import com.urntt.serverlist.reconnect.DisconnectedScreenExt;
import com.urntt.serverlist.reconnect.ReconnectControls;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.stream.Collectors;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.ChatLine;
import net.minecraft.client.gui.GuiButton;
import net.minecraft.client.gui.GuiDisconnected;
import net.minecraft.client.gui.GuiMultiplayer;
import net.minecraft.client.gui.GuiNewChat;
import net.minecraft.client.gui.GuiScreenAddServer;
import net.minecraft.client.gui.GuiScreenServerList;
import net.minecraft.client.multiplayer.ServerData;
import net.minecraft.client.resources.I18n;
import net.minecraft.command.CommandBase;
import net.minecraft.command.ICommandSender;
import net.minecraft.init.Items;
import net.minecraftforge.client.ClientCommandHandler;

/**
 * The per-server settings: editing and saving them, and the actions after joining, as the server receives them.
 */
final class JoinActionsGameTest implements ClientGameTest {
	private static final String CHAT = "hello there";
	private static final String MENU_COMMAND = "/menu";
	private static final int MENU_SLOT = 12;
	private static final int HOTBAR_SLOT = 3;
	private static final String CLIENT_COMMAND = "serverlistgametest";
	private static final int TICKS_PER_SECOND = 20;

	private final ClientGameTestContext context;
	private TestServer server;
	private ServerData data;

	JoinActionsGameTest(final ClientGameTestContext context) {
		this.context = context;
	}

	@Override
	public void run() {
		TestSupport.resetConfig(this.context);
		this.context.setWindow(TestSupport.WINDOW_WIDTH, TestSupport.WINDOW_HEIGHT, TestSupport.ROOMY_GUI_SCALE);
		try (TestServer testServer = new TestServer()) {
			this.server = testServer;
			this.data = testServer.serverData("Local");
			this.checkStorage();
			this.checkEditing();
			this.checkActions();
			this.checkClientCommand();
			this.checkTrigger();
			this.checkTimeout();
			this.checkSetting();
			this.checkEditingWhilePlaying();
			this.checkDirectConnect();
			this.context.setScreen(() -> null);
		}
	}

	private static ServerAutomation automation(final ReconnectOverride reconnect, final JoinTrigger trigger, final JoinAction... actions) {
		return new ServerAutomation(reconnect, trigger, Arrays.asList(actions));
	}

	private static JoinAction action(final JoinAction.Type type, final Object value, final double delaySeconds) {
		return new JoinAction(type, value.toString(), delaySeconds);
	}

	/** The settings stay with the server through vanilla's own ways of saving and copying it. */
	private void checkStorage() {
		ServerAutomation automation = automation(ReconnectOverride.ON, JoinTrigger.AFTER_RECONNECT,
				action(JoinAction.Type.SEND_TEXT, " /login secret ", 0), action(JoinAction.Type.CLICK_MENU_SLOT, 5, 1234.05));
		this.context.runOnClient(client -> {
			ServerData server = new ServerData("Stored", "stored.example", false);
			automation.applyTo(server);
			checkEquals(automation, ServerAutomation.of(ServerData.getServerDataFromNBTCompound(server.getNBTCompound())),
					"settings read back");
			ServerData copy = new ServerData("Copy", "copy.example", false);
			copy.copyFrom(server);
			checkEquals(automation, ServerAutomation.of(copy), "settings after vanilla copied the server");
			ServerData vanilla = new ServerData("Vanilla", "vanilla.example", false);
			check(!vanilla.getNBTCompound().hasKey(ServerListMod.MOD_ID), "the defaults should not be written to servers.dat");
			checkEquals(ServerAutomation.DEFAULT, ServerAutomation.of(vanilla), "settings of a new server");
		});
	}

	/** Creates two actions with mouse and keyboard, and checks what is saved, and when. */
	private void checkEditing() {
		TestSupport.saveServers(this.context, Arrays.asList("Edited", "Other"));
		this.openAutomation("Edited");
		String follow = this.translate(AutomationKeys.RECONNECT_FOLLOW, this.translate("options.off"));
		clickButton(this.context, this.caption(AutomationKeys.RECONNECT, follow));
		clickButton(this.context, this.caption(AutomationKeys.TRIGGER, this.translate(JoinTrigger.EVERY_JOIN.labelKey())));

		clickTranslated(this.context, AutomationKeys.ADD);
		check(!this.canSave(), "it should not be possible to save an action without text");
		this.context.typeText("/login secret");
		check(this.canSave(), "it should be possible to save a complete action");
		clickTranslated(this.context, AutomationKeys.ADD);
		this.nextType(2, JoinAction.Type.SEND_TEXT);
		this.nextType(2, JoinAction.Type.USE_HOTBAR_ITEM);
		this.clickValueField(1);
		this.context.typeText("99");
		check(!this.canSave(), "it should not be possible to save a slot outside of every menu");
		this.context.takeScreenshot("join-actions-invalid");
		this.context.pressKey(org.lwjgl.input.Keyboard.KEY_BACK);
		check(this.canSave(), "it should be possible to save slot 9");
		checkEquals("Wait: 0.5 s", TestSupport.typeNumber(this.context, 0, "0.5"), "label for a delay with decimals");
		TestSupport.typeNumber(this.context, 1, "-1");
		check(!this.canSave(), "it should not be possible to save a negative delay");
		this.context.takeScreenshot("join-actions-invalid-delay");
		checkEquals("Wait: 90 s", TestSupport.typeNumber(this.context, 1, "90"), "label for a delay above the slider's range");
		check(this.canSave(), "it should be possible to save a delay above the slider's range");
		// Swaps the two actions, and back again.
		clickButton(this.context, this.button("▼", 0));
		clickButton(this.context, this.button("▲", 1));
		clickTranslated(this.context, AutomationKeys.ADD);
		clickButton(this.context, this.button("✕", 2));
		this.context.moveCursor(0, 0);
		this.context.takeScreenshot("join-actions");
		clickTranslated(this.context, "gui.done");

		waitForScreen(this.context, GuiScreenAddServer.class);
		checkEquals(ServerAutomation.DEFAULT, this.saved("Edited"), "settings saved before pressing Done on the server's screen");
		clickTranslated(this.context, "gui.cancel");
		waitForScreen(this.context, GuiMultiplayer.class);
		checkEquals(ServerAutomation.DEFAULT, this.saved("Edited"), "settings after cancelling the server's screen");

		// Cancel discarded everything, so this starts at the defaults again.
		this.openAutomation("Edited");
		clickButton(this.context, this.caption(AutomationKeys.RECONNECT, follow));
		clickTranslated(this.context, AutomationKeys.ADD);
		this.context.typeText(CHAT);
		TestSupport.typeNumber(this.context, 0, "0.25");
		clickTranslated(this.context, "gui.done");
		waitForScreen(this.context, GuiScreenAddServer.class);
		clickTranslated(this.context, "addServer.add");
		GuiMultiplayer list = waitForScreen(this.context, GuiMultiplayer.class);
		ServerAutomation expected = automation(ReconnectOverride.ON, JoinTrigger.EVERY_JOIN, action(JoinAction.Type.SEND_TEXT, CHAT, 0.25));
		checkEquals(expected, this.saved("Edited"), "settings after saving the server");
		TestSupport.dragServer(this.context, list, "Edited", "Other");
		checkEquals(Arrays.asList("Other", "Edited"), TestSupport.savedNames(this.context), "saved order after dragging");
		checkEquals(expected, this.saved("Edited"), "settings after dragging the server");
		checkEquals(ServerAutomation.DEFAULT, this.saved("Other"), "settings of the other server");
	}

	/** Selects the server, presses Edit, and opens the per-server settings from there. */
	private void openAutomation(final String name) {
		GuiMultiplayer list = TestSupport.openServerList(this.context);
		TestSupport.clickServer(this.context, list, name, TestSupport.LEFT);
		clickTranslated(this.context, "selectServer.edit");
		waitForScreen(this.context, GuiScreenAddServer.class);
		clickTranslated(this.context, AutomationKeys.OPEN);
		waitForScreen(this.context, ServerAutomationScreen.class);
	}

	private String translate(final String key, final Object... arguments) {
		return this.context.computeOnClient(client -> I18n.format(key, arguments));
	}

	private String caption(final String key, final String value) {
		return this.translate(key) + ": " + value;
	}

	/** Clicks the type button of an action, counted from 1, which shows {@code current}, to choose the next type. */
	private void nextType(final int number, final JoinAction.Type current) {
		clickButton(this.context, this.translate(AutomationKeys.ACTION, number) + ": " + this.translate(current.labelKey()));
	}

	/** The button with this symbol that belongs to the action with this index. */
	private GuiButton button(final String symbol, final int index) {
		return this.context.computeOnClient(client -> TestSupport.buttons(client.currentScreen).stream()
				.filter(button -> button.displayString.equals(symbol)).collect(Collectors.toList()).get(index));
	}

	private void clickValueField(final int index) {
		TestSupport.clickField(this.context, this.context.computeOnClient(
				client -> ((ServerAutomationScreen) client.currentScreen).valueField(index).field()));
	}

	private boolean canSave() {
		return this.context.computeOnClient(client -> TestSupport.findButton(client, I18n.format("gui.done")).enabled);
	}

	/** The settings of the named server, read back from disk. */
	private ServerAutomation saved(final String name) {
		return TestSupport.savedServers(this.context).stream().filter(server -> server.serverName.equals(name))
				.map(ServerAutomation::of).findFirst().orElseThrow(() -> new AssertionError("no saved server " + name));
	}

	private void joinWith(final ServerAutomation automation) {
		this.context.runOnClient(client -> automation.applyTo(this.data));
		this.server.clearReceived();
		TestSupport.join(this.context, this.server, this.data);
	}

	private void kick(final String reason) {
		this.server.kick(reason);
		waitForScreen(this.context, GuiDisconnected.class);
	}

	private void waitForReceived(final int count) {
		this.context.waitFor(count + " things from the player", client -> this.server.received().size() >= count);
	}

	/**
	 * A lobby: a command opens a menu, a click in it moves the player to another server, and an item and a chat message
	 * follow there. Each action waits until it can run. Joining the second world within the same connection does not
	 * start the actions again.
	 */
	private void checkActions() {
		this.joinWith(automation(ReconnectOverride.FOLLOW, JoinTrigger.EVERY_JOIN,
				action(JoinAction.Type.SEND_TEXT, MENU_COMMAND, 0),
				action(JoinAction.Type.CLICK_MENU_SLOT, MENU_SLOT, 1),
				action(JoinAction.Type.USE_HOTBAR_ITEM, HOTBAR_SLOT, 0),
				action(JoinAction.Type.SEND_TEXT, CHAT, 1)));
		this.waitForReceived(1);
		this.context.waitTicks(TestSupport.NOTHING_HAPPENS_TICKS);
		this.server.openEmptyMenu();
		this.context.waitTicks(TestSupport.NOTHING_HAPPENS_TICKS);
		List<String> expected = new ArrayList<>(Arrays.asList("chat " + MENU_COMMAND));
		checkEquals(expected, this.server.received(), "received while the menu is empty");

		this.server.fillMenuSlot(MENU_SLOT);
		this.context.waitTicks(TICKS_PER_SECOND / 2);
		checkEquals(expected, this.server.received(), "received before the delay of the click ended");
		this.waitForReceived(2);
		expected.add("click " + MENU_SLOT + " in menu 1, button 0, mode 0");
		checkEquals(expected, this.server.received(), "received after the menu was filled");

		this.server.closeMenu();
		this.server.moveToAnotherServer();
		this.context.waitFor("the other world", client -> client.theWorld != null
				&& client.theWorld.provider.getDimensionId() == TestServer.OTHER_DIMENSION && client.currentScreen == null);
		this.context.waitTicks(TestSupport.NOTHING_HAPPENS_TICKS);
		checkEquals(expected, this.server.received(), "received while the hotbar slot is empty");

		this.server.giveHotbarItem(HOTBAR_SLOT, Items.compass);
		this.waitForReceived(5);
		this.context.waitTicks(TestSupport.NOTHING_HAPPENS_TICKS);
		expected.addAll(Arrays.asList("hold " + HOTBAR_SLOT, "use minecraft:compass", "chat " + CHAT));
		LOGGER.info("Join actions received by the server: {}", this.server.received());
		checkEquals(expected, this.server.received(), "received by the server");
		this.kick("Kicked");
	}

	/** Commands that a mod adds on the client run there, as if they were typed in the chat. */
	private void checkClientCommand() {
		AtomicInteger runs = new AtomicInteger();
		this.context.runOnClient(client -> ClientCommandHandler.instance.registerCommand(new CommandBase() {
			@Override
			public String getCommandName() {
				return CLIENT_COMMAND;
			}

			@Override
			public String getCommandUsage(final ICommandSender sender) {
				return "/" + CLIENT_COMMAND;
			}

			@Override
			public int getRequiredPermissionLevel() {
				return 0;
			}

			@Override
			public void processCommand(final ICommandSender sender, final String[] arguments) {
				runs.incrementAndGet();
			}
		}));
		this.joinWith(automation(ReconnectOverride.FOLLOW, JoinTrigger.EVERY_JOIN,
				action(JoinAction.Type.SEND_TEXT, "/" + CLIENT_COMMAND, 0), action(JoinAction.Type.SEND_TEXT, CHAT, 0)));
		this.waitForReceived(1);
		this.context.waitTicks(TestSupport.NOTHING_HAPPENS_TICKS);
		checkEquals(1, runs.get(), "runs of the client's command");
		checkEquals(Arrays.asList("chat " + CHAT), this.server.received(), "received besides the client's command");
		this.kick("Kicked");
	}

	/** Actions meant for automatic reconnects do not run when the player joins. */
	private void checkTrigger() {
		this.context.runOnClient(client -> ServerListMod.config().setReconnectDelaySeconds(TestSupport.RECONNECT_DELAY_SECONDS));
		this.joinWith(automation(ReconnectOverride.ON, JoinTrigger.AFTER_RECONNECT, action(JoinAction.Type.SEND_TEXT, CHAT, 0)));
		this.context.waitTicks(TestSupport.NOTHING_HAPPENS_TICKS);
		checkEquals(Collections.emptyList(), this.server.received(), "received after joining by hand");

		int logins = this.server.logins();
		this.kick("Server restarting");
		this.context.atSpeed(5, () -> TestSupport.waitForWorld(this.context, this.server, logins + 1));
		this.context.waitTicks(TestSupport.NOTHING_HAPPENS_TICKS);
		checkEquals(Arrays.asList("chat " + CHAT), this.server.received(), "received after an automatic reconnect");
		this.kick("Kicked");
	}

	/** If no menu opens, the remaining actions are skipped and the player is told, without the text of the actions. */
	private void checkTimeout() {
		this.joinWith(automation(ReconnectOverride.FOLLOW, JoinTrigger.EVERY_JOIN,
				action(JoinAction.Type.CLICK_MENU_SLOT, 1, 0), action(JoinAction.Type.SEND_TEXT, CHAT, 0)));
		String expected = this.translate(AutomationKeys.TIMED_OUT, 1, this.translate(JoinAction.Type.CLICK_MENU_SLOT.labelKey()), 10);
		this.context.waitTicks(JoinActionRunner.WAIT_LIMIT_TICKS / 2);
		check(!this.chatMessages().contains(expected), "the actions should not give up early");
		this.context.waitFor("the message about the skipped actions", client -> chatMessages(client).contains(expected));
		this.context.waitTicks(TestSupport.NOTHING_HAPPENS_TICKS);
		checkEquals(Collections.emptyList(), this.server.received(), "received after giving up");
		this.context.takeScreenshot("join-actions-timed-out");
		this.kick("Kicked");
	}

	private List<String> chatMessages() {
		return this.context.computeOnClient(JoinActionsGameTest::chatMessages);
	}

	private static List<String> chatMessages(final Minecraft client) {
		return TestSupport.<List<ChatLine>>field(GuiNewChat.class, client.ingameGUI.getChatGUI(), "chatLines").stream()
				.map(line -> line.getChatComponent().getUnformattedText()).collect(Collectors.toList());
	}

	private void checkSetting() {
		this.context.runOnClient(client -> ServerListMod.config().setJoinActions(false));
		this.joinWith(automation(ReconnectOverride.FOLLOW, JoinTrigger.EVERY_JOIN, action(JoinAction.Type.SEND_TEXT, CHAT, 0)));
		this.context.waitTicks(TestSupport.NOTHING_HAPPENS_TICKS);
		checkEquals(Collections.emptyList(), this.server.received(), "received although join actions are turned off");
		this.context.runOnClient(client -> ServerListMod.config().setJoinActions(true));
		this.kick("Kicked");
	}

	/** Settings changed in the server list opened in game apply to the current connection. */
	private void checkEditingWhilePlaying() {
		this.context.runOnClient(client -> ServerAutomation.DEFAULT.applyTo(this.data));
		TestSupport.saveServerData(this.context, Arrays.asList(this.data));
		TestSupport.join(this.context, this.server, this.data);
		this.openAutomation(this.data.serverName);
		clickButton(this.context, this.caption(
				AutomationKeys.RECONNECT, this.translate(AutomationKeys.RECONNECT_FOLLOW, this.translate("options.off"))));
		clickTranslated(this.context, "gui.done");
		waitForScreen(this.context, GuiScreenAddServer.class);
		clickTranslated(this.context, "addServer.add");
		waitForScreen(this.context, GuiMultiplayer.class);
		checkEquals(ReconnectOverride.ON, this.saved(this.data.serverName).reconnect(), "saved choice");

		this.kick("Server restarting");
		ReconnectControls controls = this.context.computeOnClient(
				client -> ((DisconnectedScreenExt) client.currentScreen).serverlist$reconnectControls());
		check(controls.stopButton() != null, "the choice made while playing should apply to the current connection");
	}

	/** Direct Connect to the address of a saved server uses the settings of that server. */
	private void checkDirectConnect() {
		ServerData saved = this.server.serverData("Saved");
		automation(ReconnectOverride.ON, JoinTrigger.EVERY_JOIN, action(JoinAction.Type.SEND_TEXT, CHAT, 0)).applyTo(saved);
		TestSupport.saveServerData(this.context, Arrays.asList(saved));
		this.context.runOnClient(client -> client.gameSettings.lastServer = "");
		this.server.clearReceived();
		int logins = this.server.logins();
		TestSupport.openServerList(this.context);
		clickTranslated(this.context, "selectServer.direct");
		waitForScreen(this.context, GuiScreenServerList.class);
		this.context.typeText(saved.serverIP);
		clickTranslated(this.context, "selectServer.select");
		TestSupport.waitForWorld(this.context, this.server, logins + 1);
		this.waitForReceived(1);
		checkEquals(Arrays.asList("chat " + CHAT), this.server.received(), "received after Direct Connect");
		this.kick("Server restarting");
		check(TestSupport.hasButton(this.context, this.translate(ReconnectControls.STOP_KEY)),
				"the saved server's choice should apply after Direct Connect");
	}
}
