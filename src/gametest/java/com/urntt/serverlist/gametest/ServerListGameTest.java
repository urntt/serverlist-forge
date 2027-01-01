package com.urntt.serverlist.gametest;

import static com.urntt.serverlist.gametest.ClientGameTestContext.check;
import static com.urntt.serverlist.gametest.ClientGameTestContext.checkEquals;
import static com.urntt.serverlist.gametest.TestSupport.LEFT;
import static com.urntt.serverlist.gametest.TestSupport.MIDDLE;
import static com.urntt.serverlist.gametest.TestSupport.NAMES;
import static com.urntt.serverlist.gametest.TestSupport.RIGHT;
import static com.urntt.serverlist.gametest.TestSupport.clickServer;
import static com.urntt.serverlist.gametest.TestSupport.clickTranslated;
import static com.urntt.serverlist.gametest.TestSupport.drag;
import static com.urntt.serverlist.gametest.TestSupport.dragServer;
import static com.urntt.serverlist.gametest.TestSupport.savedNames;
import static com.urntt.serverlist.gametest.TestSupport.serverPoint;
import static com.urntt.serverlist.gametest.TestSupport.shownNames;
import static com.urntt.serverlist.gametest.TestSupport.waitForScreen;

import com.urntt.serverlist.ServerListKeyBindings;
import com.urntt.serverlist.ServerListMod;
import com.urntt.serverlist.config.ConfigMode;
import com.urntt.serverlist.serverinfo.AddServerScreenExt;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import net.minecraft.client.gui.GuiButton;
import net.minecraft.client.gui.GuiControls;
import net.minecraft.client.gui.GuiKeyBindingList;
import net.minecraft.client.gui.GuiListExtended;
import net.minecraft.client.gui.GuiMultiplayer;
import net.minecraft.client.gui.GuiScreenAddServer;
import net.minecraft.client.gui.GuiYesNo;
import net.minecraft.client.gui.ServerSelectionList;
import net.minecraft.client.settings.KeyBinding;
import net.minecraft.util.EnumChatFormatting;
import org.lwjgl.input.Keyboard;

/**
 * Drag-and-drop in the server list and the edit and delete bindings, driven by mouse and keyboard events.
 */
final class ServerListGameTest implements ClientGameTest {
	private static final int MANY_SERVERS = 30;
	private static final int MOUSE_KEY_CODE_OFFSET = -100;

	private final ClientGameTestContext context;

	ServerListGameTest(final ClientGameTestContext context) {
		this.context = context;
	}

	@Override
	public void run() {
		TestSupport.resetConfig(this.context);
		this.context.setWindow(TestSupport.WINDOW_WIDTH, TestSupport.WINDOW_HEIGHT, TestSupport.ROOMY_GUI_SCALE);
		TestSupport.saveServers(this.context, NAMES);
		GuiMultiplayer screen = TestSupport.openServerList(this.context);
		checkEquals(NAMES, shownNames(this.context, screen), "servers shown");

		this.checkDrag(screen);
		this.checkEditBinding(screen);
		this.checkDeleteBinding(screen);
		this.checkEssential(screen);
		this.checkDragSetting(screen);
		this.checkRebinding(screen);
		this.checkDisabledMode();
		this.checkScrollingWhileDragging();
		this.checkControlsScreen();
	}

	/** Vanilla scrolls the list when the player drags inside of it, which must neither happen nor stop working for good. */
	private void checkDrag(final GuiMultiplayer screen) {
		clickServer(this.context, screen, "Alpha", LEFT);
		dragServer(this.context, screen, "Alpha", "Delta");
		List<String> expected = Arrays.asList("Bravo", "Charlie", "Delta", "Alpha", "Echo");
		checkEquals(expected, savedNames(this.context), "saved order after dragging Alpha to Delta");
		checkEquals(expected, shownNames(this.context, screen), "shown order after dragging Alpha to Delta");
		checkEquals(3, this.selectedRow(screen), "selected row after dragging the selected server");
		this.context.takeScreenshot("server-list");

		// The icon holds vanilla's buttons, so dragging does not start there.
		drag(this.context, serverPoint(this.context, screen, "Bravo", 16, 16), serverPoint(this.context, screen, "Echo", 16, 16));
		checkEquals(expected, savedNames(this.context), "saved order after dragging an icon");

		int[] point = serverPoint(this.context, screen, "Bravo");
		drag(this.context, point, new int[] {point[0] + 3, point[1] + 2});
		checkEquals(expected, savedNames(this.context), "saved order after a click with a small movement");
		check(TestSupport.<Boolean>field(net.minecraft.client.gui.GuiSlot.class, TestSupport.list(screen), "enabled"),
				"vanilla's scrolling by dragging stays off after a click");
	}

	private int selectedRow(final GuiMultiplayer screen) {
		return this.context.computeOnClient(client -> TestSupport.list(screen).func_148193_k());
	}

	/** Dragging still works after coming back from the screens that the bindings open. */
	private void checkEditBinding(final GuiMultiplayer screen) {
		clickServer(this.context, screen, "Charlie", RIGHT);
		GuiScreenAddServer edit = waitForScreen(this.context, GuiScreenAddServer.class);
		checkEquals("Charlie", this.editedName(edit), "server opened by a right-click");
		clickTranslated(this.context, "gui.cancel");
		check(waitForScreen(this.context, GuiMultiplayer.class) == screen, "Cancel should lead back to the same server list");
		dragServer(this.context, screen, "Echo", "Bravo");
		checkEquals(Arrays.asList("Echo", "Bravo", "Charlie", "Delta", "Alpha"), savedNames(this.context),
				"saved order after dragging Echo to the top following Edit");
	}

	private String editedName(final GuiScreenAddServer edit) {
		return this.context.computeOnClient(client -> ((AddServerScreenExt) edit).serverlist$nameField().getText());
	}

	private void checkDeleteBinding(final GuiMultiplayer screen) {
		clickServer(this.context, screen, "Alpha", LEFT);
		this.context.pressKey(Keyboard.KEY_DELETE);
		waitForScreen(this.context, GuiYesNo.class);
		clickTranslated(this.context, "gui.cancel");
		waitForScreen(this.context, GuiMultiplayer.class);
		checkEquals(NAMES.size(), savedNames(this.context).size(), "servers after cancelling the deletion");
		dragServer(this.context, screen, "Alpha", "Bravo");
		checkEquals(Arrays.asList("Echo", "Alpha", "Bravo", "Charlie", "Delta"), savedNames(this.context),
				"saved order after dragging Alpha up following Delete");

		// Adding a server and cancelling leaves another screen in between, too.
		clickTranslated(this.context, "selectServer.add");
		waitForScreen(this.context, GuiScreenAddServer.class);
		clickTranslated(this.context, "gui.cancel");
		waitForScreen(this.context, GuiMultiplayer.class);
		dragServer(this.context, screen, "Echo", "Delta");
		checkEquals(NAMES, savedNames(this.context), "saved order after dragging Echo down following Add");
	}

	/** Essential's own drag handler goes first as long as it exists. */
	private void checkEssential(final GuiMultiplayer screen) {
		FakeEssential.dragHandler = new Object();
		dragServer(this.context, screen, "Alpha", "Charlie");
		checkEquals(NAMES, savedNames(this.context), "saved order while Essential's drag handler exists");
		FakeEssential.dragHandler = null;
		dragServer(this.context, screen, "Alpha", "Charlie");
		checkEquals(Arrays.asList("Bravo", "Charlie", "Alpha", "Delta", "Echo"), savedNames(this.context),
				"saved order once Essential's drag handler is gone");
	}

	private void checkDragSetting(final GuiMultiplayer screen) {
		this.context.runOnClient(client -> ServerListMod.config().setDragToReorder(false));
		dragServer(this.context, screen, "Bravo", "Echo");
		checkEquals(Arrays.asList("Bravo", "Charlie", "Alpha", "Delta", "Echo"), savedNames(this.context),
				"saved order with dragging turned off");
		this.context.runOnClient(client -> ServerListMod.config().setDragToReorder(true));
	}

	private void checkRebinding(final GuiMultiplayer screen) {
		KeyBinding edit = ServerListKeyBindings.edit();
		KeyBinding delete = ServerListKeyBindings.delete();
		this.bind(edit, Keyboard.KEY_E);
		this.bind(delete, MOUSE_KEY_CODE_OFFSET + MIDDLE);

		clickServer(this.context, screen, "Bravo", RIGHT);
		check(TestSupport.screen(this.context) == screen, "a right-click should do nothing once Edit is bound to E");
		clickServer(this.context, screen, "Delta", LEFT);
		this.context.pressKey(Keyboard.KEY_E);
		checkEquals("Delta", this.editedName(waitForScreen(this.context, GuiScreenAddServer.class)), "server opened by E");
		clickTranslated(this.context, "gui.cancel");
		waitForScreen(this.context, GuiMultiplayer.class);

		clickServer(this.context, screen, "Charlie", MIDDLE);
		waitForScreen(this.context, GuiYesNo.class);
		clickTranslated(this.context, "selectServer.deleteButton");
		waitForScreen(this.context, GuiMultiplayer.class);
		checkEquals(Arrays.asList("Bravo", "Alpha", "Delta", "Echo"), savedNames(this.context),
				"servers after deleting Charlie with the middle mouse button");
		this.bind(edit, edit.getKeyCodeDefault());
		this.bind(delete, delete.getKeyCodeDefault());
	}

	private void bind(final KeyBinding binding, final int keyCode) {
		this.context.runOnClient(client -> client.gameSettings.setOptionKeyBinding(binding, keyCode));
		this.context.runOnClient(client -> KeyBinding.resetKeyBindingArrayAndHash());
	}

	/** Everything works like vanilla then. */
	private void checkDisabledMode() {
		this.context.runOnClient(client -> ServerListMod.config().setMode(ConfigMode.DISABLED));
		TestSupport.saveServers(this.context, NAMES);
		GuiMultiplayer screen = TestSupport.openServerList(this.context);
		clickServer(this.context, screen, "Bravo", RIGHT);
		this.context.pressKey(Keyboard.KEY_DELETE);
		check(TestSupport.screen(this.context) == screen, "the bindings should do nothing in disabled mode");
		dragServer(this.context, screen, "Alpha", "Charlie");
		checkEquals(NAMES, savedNames(this.context), "saved order after dragging in disabled mode");
		this.context.takeScreenshot("server-list-disabled");
		this.context.runOnClient(client -> ServerListMod.config().setMode(ConfigMode.CUSTOM));
	}

	/** The list scrolls while the cursor rests near its lower edge during a drag, and takes the server along. */
	private void checkScrollingWhileDragging() {
		List<String> names = new ArrayList<>();
		for (int i = 1; i <= MANY_SERVERS; i++) {
			names.add("Server " + i);
		}
		TestSupport.saveServers(this.context, names);
		GuiMultiplayer screen = TestSupport.openServerList(this.context);
		int[] start = serverPoint(this.context, screen, "Server 1");
		int bottom = this.context.computeOnClient(client -> TestSupport.list(screen).bottom);
		this.context.moveCursor(start[0], start[1]);
		this.context.pressMouse(LEFT);
		this.context.moveCursor(start[0], bottom - 8);
		this.context.waitFor("the dragged server at the end", client -> ((com.urntt.serverlist.multiplayer.ServerSelectionListExt)
				TestSupport.list(screen)).serverlist$savedEntries().get(MANY_SERVERS - 1).getServerData().serverName.equals("Server 1"));
		this.context.releaseMouse(LEFT);
		int scrolled = this.context.computeOnClient(client -> TestSupport.list(screen).getAmountScrolled());
		check(scrolled > 0, "the list should scroll while a server is dragged to its lower edge");
		names.add(names.remove(0));
		checkEquals(names, savedNames(this.context), "saved order after dragging the first server to the end");

		// Afterwards vanilla scrolls the list by dragging again, for example next to the servers.
		ServerSelectionList list = TestSupport.list(screen);
		int beside = this.context.computeOnClient(client -> list.left + list.width / 2 - list.getListWidth() / 2 - 20);
		drag(this.context, new int[] {beside, bottom - 100}, new int[] {beside, bottom - 60});
		int after = this.context.computeOnClient(client -> TestSupport.list(screen).getAmountScrolled());
		check(after < scrolled, "vanilla should scroll the list by dragging next to the servers");
	}

	/**
	 * The Controls screen does not show the server list bindings in conflict with bindings that act in game, but still
	 * shows conflicts among them. In game, the keys keep working for vanilla's bindings.
	 */
	private void checkControlsScreen() {
		KeyBinding edit = ServerListKeyBindings.edit();
		KeyBinding delete = ServerListKeyBindings.delete();
		KeyBinding inventory = this.context.computeOnClient(client -> client.gameSettings.keyBindInventory);
		KeyBinding use = this.context.computeOnClient(client -> client.gameSettings.keyBindUseItem);
		this.context.setScreen(() -> new GuiControls(null, net.minecraft.client.Minecraft.getMinecraft().gameSettings));
		check(!this.conflicts(edit) && !this.conflicts(use), "Edit Server and Use Item on the right mouse button should not conflict");
		this.context.runOnClient(client -> KeyBinding.onTick(use.getKeyCode()));
		check(this.context.computeOnClient(client -> use.isPressed()), "the right mouse button should still use items in game");

		this.bind(edit, inventory.getKeyCode());
		check(!this.conflicts(edit), "Edit Server should not conflict with the inventory key");
		check(!this.conflicts(inventory), "the inventory key should not conflict with Edit Server");
		this.bind(delete, inventory.getKeyCode());
		check(this.conflicts(edit) && this.conflicts(delete), "Edit Server and Delete Server on the same key should conflict");
		check(!this.conflicts(inventory), "the inventory key should not conflict with two server list bindings");
		this.showLast();
		this.context.takeScreenshot("controls");
		this.bind(edit, edit.getKeyCodeDefault());
		this.bind(delete, delete.getKeyCodeDefault());
		this.bind(ServerListKeyBindings.open(), inventory.getKeyCode());
		check(this.conflicts(inventory), "Open Server List acts in game, so it should conflict with the inventory key");
		this.bind(ServerListKeyBindings.open(), Keyboard.KEY_NONE);
		this.context.setScreen(() -> null);
	}

	private void showLast() {
		this.context.runOnClient(client -> this.controls().scrollBy(Integer.MAX_VALUE / 2));
	}

	private GuiKeyBindingList controls() {
		return TestSupport.field(GuiControls.class, net.minecraft.client.Minecraft.getMinecraft().currentScreen, "keyBindingList");
	}

	/** Whether the Controls screen shows the binding in red. Vanilla decides that when it draws the binding's entry. */
	private boolean conflicts(final KeyBinding binding) {
		return this.context.computeOnClient(client -> {
			GuiKeyBindingList list = this.controls();
			for (GuiListExtended.IGuiListEntry entry : TestSupport.<GuiListExtended.IGuiListEntry[]>field(
					GuiKeyBindingList.class, list, "listEntries")) {
				if (entry instanceof GuiKeyBindingList.KeyEntry
						&& TestSupport.field(GuiKeyBindingList.KeyEntry.class, entry, "keybinding") == binding) {
					entry.drawEntry(0, 0, 0, list.getListWidth(), 20, 0, 0, false);
					GuiButton button = TestSupport.field(GuiKeyBindingList.KeyEntry.class, entry, "btnChangeKeyBinding");
					return button.displayString.contains(EnumChatFormatting.RED.toString());
				}
			}
			throw new AssertionError("no entry for " + binding.getKeyDescription() + " on the Controls screen");
		});
	}
}
