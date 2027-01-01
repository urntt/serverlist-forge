package com.urntt.serverlist.gametest;

import static com.urntt.serverlist.gametest.ClientGameTestContext.LOGGER;
import static com.urntt.serverlist.gametest.ClientGameTestContext.check;
import static com.urntt.serverlist.gametest.ClientGameTestContext.checkEquals;
import static com.urntt.serverlist.gametest.TestSupport.clickButton;
import static com.urntt.serverlist.gametest.TestSupport.clickTranslated;
import static com.urntt.serverlist.gametest.TestSupport.waitForScreen;

import com.urntt.serverlist.ServerListMod;
import com.urntt.serverlist.automation.JoinAction;
import com.urntt.serverlist.automation.JoinTrigger;
import com.urntt.serverlist.automation.ReconnectOverride;
import com.urntt.serverlist.automation.ServerAutomation;
import com.urntt.serverlist.automation.ServerAutomationScreen;
import com.urntt.serverlist.automation.SlotClick;
import com.urntt.serverlist.ui.WidgetRowList;
import java.util.Arrays;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiButton;
import net.minecraft.client.gui.GuiChat;
import net.minecraft.client.gui.GuiDisconnected;
import net.minecraft.client.gui.GuiIngameMenu;
import net.minecraft.client.gui.GuiMainMenu;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.gui.inventory.GuiChest;
import net.minecraft.client.gui.inventory.GuiContainerCreative;
import net.minecraft.client.multiplayer.ServerData;
import net.minecraft.client.settings.KeyBinding;
import net.minecraft.init.Items;
import net.minecraft.world.WorldSettings;
import net.minecraftforge.common.MinecraftForge;
import net.minecraftforge.fml.common.eventhandler.SubscribeEvent;
import net.minecraftforge.fml.common.gameevent.InputEvent;
import org.lwjgl.input.Keyboard;

/**
 * Join actions that press keys and mouse buttons: choosing the keys, and what the server gets to see from them.
 */
final class JoinInputsGameTest implements ClientGameTest {
	private static final String MENU_COMMAND = "/clicks";
	private static final int MENU_SLOT = 5;
	private static final int STACK = 16;
	private static final String DONE = "done";
	private static final String FORWARD = "key.keyboard.w";
	private static final String SNEAK = "key.keyboard.left.shift";
	private static final String LEFT_BUTTON = "key.mouse.left";
	private static final String RIGHT_BUTTON = "key.mouse.right";
	/** The row of the first action in the list of the screen that edits them. */
	private static final int FIRST_ACTION_ROW = 2;
	private static final int TICKS_PER_SECOND = 20;
	private static final int SETTLING_TICKS = 10;
	/** Less than this is standing still. */
	private static final double STANDING = 0.05;

	private final ClientGameTestContext context;
	private final ServerData data = new ServerData("Inputs", "127.0.0.1", false);
	private TestServer server;

	JoinInputsGameTest(final ClientGameTestContext context) {
		this.context = context;
	}

	@Override
	public void run() {
		TestSupport.resetConfig(this.context);
		this.context.setWindow(TestSupport.WINDOW_WIDTH, TestSupport.WINDOW_HEIGHT, TestSupport.ROOMY_GUI_SCALE);
		this.checkRecording();
		try (TestServer testServer = new TestServer()) {
			this.server = testServer;
			testServer.useGround();
			testServer.openMenuOn(MENU_COMMAND, MENU_SLOT);
			this.data.serverIP = testServer.serverIp();
			this.checkInBackground();
			this.checkInMenus();
			this.checkInPlayersScreen();
			this.checkKeyBindings();
			this.checkHolding();
			this.context.setScreen(() -> null);
		}
	}

	private static JoinAction input(final String keys, final double delay, final double hold) {
		return new JoinAction(JoinAction.Type.PRESS_INPUT, keys, delay, hold, SlotClick.LEFT);
	}

	private static JoinAction click(final SlotClick click) {
		return new JoinAction(JoinAction.Type.CLICK_MENU_SLOT, Integer.toString(MENU_SLOT), 0, 0, click);
	}

	private static JoinAction text(final String text) {
		return new JoinAction(JoinAction.Type.SEND_TEXT, text, 0);
	}

	private void setActions(final JoinAction... actions) {
		this.context.runOnClient(client ->
				new ServerAutomation(ReconnectOverride.FOLLOW, JoinTrigger.EVERY_JOIN, Arrays.asList(actions)).applyTo(this.data));
	}

	/** Every key can be chosen, also those that vanilla handles itself while a screen is open. */
	private void checkRecording() {
		this.setActions(input(FORWARD, 0, 0), click(SlotClick.SHIFT_LEFT));
		this.context.setScreen(() -> new ServerAutomationScreen(new GuiMainMenu(), this.data));
		checkEquals("W", this.recorded(), "name of the saved key");

		this.startRecording();
		this.context.takeScreenshot("join-inputs-recording");
		this.context.pressKey(Keyboard.KEY_ESCAPE);
		checkEquals("ESCAPE", this.recorded(), "recorded Escape");

		boolean fullscreen = this.context.computeOnClient(client -> client.gameSettings.fullScreen);
		this.startRecording();
		this.context.pressKey(Keyboard.KEY_F11);
		checkEquals("F11", this.recorded(), "recorded fullscreen key");
		checkEquals(fullscreen, this.context.computeOnClient(client -> client.gameSettings.fullScreen),
				"fullscreen after recording its key");

		this.startRecording();
		this.context.pressKey(Keyboard.KEY_LSHIFT);
		checkEquals("LSHIFT", this.recorded(), "recorded Shift alone");

		this.startRecording();
		this.context.holdKey(Keyboard.KEY_LCONTROL);
		this.context.pressKey(Keyboard.KEY_Q);
		this.context.releaseKey(Keyboard.KEY_LCONTROL);
		checkEquals("LCONTROL + Q", this.recorded(), "recorded combination");

		this.startRecording();
		this.context.repeatKey(Keyboard.KEY_RETURN);
		this.context.typeText("水");
		check(this.isRecording(), "a repeated key and a character without a key should not count");
		this.context.holdKey(Keyboard.KEY_LSHIFT);
		this.context.pressMouse(TestSupport.RIGHT);
		this.context.releaseMouse(TestSupport.RIGHT);
		this.context.releaseKey(Keyboard.KEY_LSHIFT);
		checkEquals("LSHIFT + Button 2", this.recorded(), "recorded mouse button");

		checkEquals("Hold: Unlimited", TestSupport.typeNumber(this.context, 0, "-1"), "label of holding without a limit");
		checkEquals("Wait: 2.5 s", TestSupport.typeNumber(this.context, 1, "2.5"), "label of the wait");
		clickTranslated(this.context, SlotClick.SHIFT_LEFT.labelKey());
		this.context.moveCursor(0, 0);
		this.context.takeScreenshot("join-inputs");
		clickTranslated(this.context, "gui.done");
		waitForScreen(this.context, GuiMainMenu.class);
		checkEquals(Arrays.asList(input(SNEAK + "+" + RIGHT_BUTTON, 2.5, -1), click(SlotClick.SHIFT_RIGHT)),
				this.context.computeOnClient(client -> ServerAutomation.of(this.data).actions()), "saved actions");
	}

	private void startRecording() {
		clickButton(this.context, this.recordButton());
		check(this.isRecording(), "not recording after clicking the button");
	}

	private boolean isRecording() {
		return this.context.computeOnClient(client -> ((ServerAutomationScreen) client.currentScreen).isRecording());
	}

	private String recorded() {
		this.context.waitForFrame();
		return this.context.computeOnClient(client -> this.recordButton(client.currentScreen).displayString);
	}

	private GuiButton recordButton() {
		return this.context.computeOnClient(client -> this.recordButton(client.currentScreen));
	}

	/** The button that shows the keys of the first action, which fills its whole line. */
	private GuiButton recordButton(final GuiScreen screen) {
		return ((ServerAutomationScreen) screen).list().rows().get(FIRST_ACTION_ROW).widgets().stream()
				.filter(GuiButton.class::isInstance).map(GuiButton.class::cast)
				.filter(button -> button.width == WidgetRowList.CONTENT_WIDTH).findFirst().orElseThrow(AssertionError::new);
	}

	/** Joins with compasses in the hand. */
	private void join(final JoinAction... actions) {
		this.setActions(actions);
		this.server.clearReceived();
		TestSupport.join(this.context, this.server, this.data);
		this.server.giveHotbarItem(1, Items.compass, STACK);
	}

	private void kick() {
		this.server.kick("Kicked");
		waitForScreen(this.context, GuiDisconnected.class);
	}

	private boolean isDone() {
		return this.server.received().contains("chat " + DONE);
	}

	private void waitUntilDone() {
		this.context.waitFor("the last action", client -> this.isDone());
	}

	/** While the window is in the background, vanilla opens the pause menu, which would swallow all input. */
	private void checkInBackground() {
		boolean focused = this.context.setFocused(false);
		this.context.runOnClient(client -> client.gameSettings.pauseOnLostFocus = true);
		this.setActions(
				input(FORWARD, 3, 1),
				input(RIGHT_BUTTON, 0, 0),
				input("key.keyboard.left.control+key.keyboard.q", 0, 0),
				input(LEFT_BUTTON, 0, 1.5),
				text(DONE));
		this.server.clearReceived();
		int logins = this.server.logins();
		TestSupport.connect(this.context, this.data);
		this.context.waitFor("the player", client -> this.server.logins() > logins && client.thePlayer != null);
		this.server.giveHotbarItem(1, Items.compass, STACK);
		waitForScreen(this.context, GuiIngameMenu.class);
		double start = this.server.playerZ();
		this.context.waitFor("the click", client -> !this.server.received().isEmpty());
		double walked = this.server.playerZ() - start;
		this.waitUntilDone();
		List<String> received = this.server.received();
		LOGGER.info("Received from the window in the background: {}, walked {} blocks in 1 s", received, walked);
		checkEquals(Arrays.asList("use minecraft:compass on block", "use minecraft:compass", "drop stack", "attack block", "break block"),
				received.subList(0, 5), "received from the window in the background");
		check(walked > 3 && walked < 5.5, "holding W for a second moved the player " + walked + " blocks");
		check(this.server.playerZ() - start - walked < 0.5, "the player kept walking after W was released");

		// Nothing is held any more, so vanilla may pause again.
		waitForScreen(this.context, GuiIngameMenu.class);
		this.context.runOnClient(client -> client.gameSettings.pauseOnLostFocus = false);
		this.context.setFocused(focused);
		this.kick();
	}

	/** Keys go to a menu the server opened, mouse buttons wait until it is closed, and each way to click a slot is different. */
	private void checkInMenus() {
		this.join(
				text(MENU_COMMAND),
				input("key.keyboard.escape", 1, 0),
				text(MENU_COMMAND),
				click(SlotClick.LEFT),
				click(SlotClick.RIGHT),
				click(SlotClick.SHIFT_LEFT),
				click(SlotClick.SHIFT_RIGHT),
				input(RIGHT_BUTTON, 0, 0),
				text(DONE));
		String open = "chat " + MENU_COMMAND;
		String clicked = "click " + MENU_SLOT + " in menu 1, ";
		List<String> expected = Arrays.asList(open, "close menu", open, clicked + "button 0, mode 0",
				clicked + "button 1, mode 0", clicked + "button 0, mode 1", clicked + "button 1, mode 1");
		this.context.waitFor("the clicks in the menu", client -> this.server.received().size() >= expected.size());
		this.context.waitTicks(TestSupport.NOTHING_HAPPENS_TICKS);
		checkEquals(expected, this.server.received(), "received while the menu is open");
		check(TestSupport.screen(this.context) instanceof GuiChest, "the menu should stay open");

		this.server.closeMenu();
		this.waitUntilDone();
		List<String> received = this.server.received();
		LOGGER.info("Received from the actions in menus: {}", received);
		checkEquals(Arrays.asList("use minecraft:compass on block", "use minecraft:compass", "chat " + DONE),
				received.subList(expected.size(), received.size()), "received after the menu was closed");
		this.kick();
	}

	/** The creative inventory looks like a menu from the server, but it is the player's own screen. */
	private void checkInPlayersScreen() {
		this.join(input("key.keyboard.escape", 1, 0), text(DONE));
		this.context.runOnClient(client -> client.playerController.setGameType(WorldSettings.GameType.CREATIVE));
		this.context.setScreen(() -> new GuiContainerCreative(Minecraft.getMinecraft().thePlayer));
		this.context.waitTicks(2 * TICKS_PER_SECOND);
		check(TestSupport.screen(this.context) instanceof GuiContainerCreative, "the keys closed the player's own screen");
		check(!this.isDone(), "the actions did not wait for the player's own screen");
		this.context.setScreen(() -> null);
		this.waitUntilDone();
		this.kick();
	}

	/** Other mods see the keys, and a key that vanilla only looks at while the player presses one is not left behind. */
	private void checkKeyBindings() {
		ModBinding mod = new ModBinding();
		this.join(
				input("key.keyboard.left.alt+key.keyboard.g", 0, 0),
				input("key.keyboard.f5", 0, 0),
				text(DONE));
		this.waitUntilDone();
		this.context.pressKey(Keyboard.KEY_H);
		checkEquals(1, mod.presses, "presses of a mod's key binding with Alt");
		checkEquals(0, this.context.computeOnClient(client -> client.gameSettings.thirdPersonView),
				"camera after the player pressed a key that has nothing to do with it");
		mod.remove();
		this.kick();
	}

	/** A key binding as other mods use it: Forge's event tells them to look at it. */
	public static final class ModBinding {
		private final KeyBinding binding = new KeyBinding("serverlist-gametest", Keyboard.KEY_G, "serverlist-gametest");
		private int presses;

		private ModBinding() {
			MinecraftForge.EVENT_BUS.register(this);
		}

		@SubscribeEvent
		public void onKeyInput(final InputEvent.KeyInputEvent event) {
			while (this.binding.isPressed()) {
				if (GuiScreen.isAltKeyDown()) {
					this.presses++;
				}
			}
		}

		private void remove() {
			MinecraftForge.EVENT_BUS.unregister(this);
			this.binding.setKeyCode(Keyboard.KEY_NONE);
			KeyBinding.resetKeyBindingArrayAndHash();
		}
	}

	/** Keys held without a limit: what releases them, and what only interrupts them. */
	private void checkHolding() {
		this.join(input(SNEAK, 0, -1), input(FORWARD, 0, -1), text(DONE));
		this.waitUntilDone();
		this.context.waitTicks(SETTLING_TICKS);
		check(this.server.isSneaking(), "Shift is not held");
		this.checkMoving(true, "while W is held");

		// The player's own screen interrupts it.
		this.context.pressKey(Keyboard.KEY_T);
		waitForScreen(this.context, GuiChat.class);
		this.context.waitTicks(SETTLING_TICKS);
		this.checkMoving(false, "while the chat is open");
		check(!this.context.computeOnClient(client -> GuiScreen.isShiftKeyDown()), "Shift counts as held in the player's screen");
		this.context.setScreen(() -> null);
		this.context.waitTicks(SETTLING_TICKS);
		check(this.server.isSneaking(), "Shift is not held again after closing the chat");
		this.checkMoving(true, "after closing the chat");

		this.server.moveToAnotherServer();
		this.context.waitFor("the other world", client -> client.theWorld != null
				&& client.theWorld.provider.getDimensionId() == TestServer.OTHER_DIMENSION && client.currentScreen == null);
		this.context.waitTicks(SETTLING_TICKS);
		check(this.server.isSneaking(), "Shift is not held after a proxy moved the player");
		checkEquals(Arrays.asList("chat " + DONE), this.server.received(), "received after a proxy moved the player");

		// Pressing the same key takes it over.
		this.context.pressKey(Keyboard.KEY_W);
		this.context.waitTicks(SETTLING_TICKS);
		this.checkMoving(false, "after the player pressed and released W");
		check(this.server.isSneaking(), "pressing W released Shift");

		this.context.runOnClient(client -> ServerListMod.config().setJoinActions(false));
		this.context.waitTicks(SETTLING_TICKS);
		check(!this.server.isSneaking(), "Shift is held although join actions are turned off");
		this.context.runOnClient(client -> ServerListMod.config().setJoinActions(true));
		this.kick();

		// Losing the connection releases the keys, so they are not pressed on the next join.
		this.join(input(SNEAK, 0, -1), text(DONE));
		this.waitUntilDone();
		this.kick();
		check(!this.context.computeOnClient(client -> com.urntt.serverlist.automation.SimulatedInput.isActive()),
				"keys are still held after the connection was lost");
		this.join();
		this.context.waitTicks(SETTLING_TICKS);
		check(!this.server.isSneaking(), "Shift is held after joining again");
		this.kick();
	}

	private void checkMoving(final boolean moving, final String when) {
		double before = this.server.playerZ();
		this.context.waitTicks(TICKS_PER_SECOND);
		double distance = this.server.playerZ() - before;
		LOGGER.info("Moved {} blocks in 1 s {}", distance, when);
		check(distance > STANDING == moving, "moved " + distance + " blocks " + when);
	}
}
