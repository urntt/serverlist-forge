package com.urntt.serverlist.gametest;

import static com.urntt.serverlist.gametest.ClientGameTestContext.check;
import static com.urntt.serverlist.gametest.ClientGameTestContext.checkEquals;
import static com.urntt.serverlist.gametest.TestSupport.LEFT;
import static com.urntt.serverlist.gametest.TestSupport.NAMES;
import static com.urntt.serverlist.gametest.TestSupport.RIGHT;
import static com.urntt.serverlist.gametest.TestSupport.clickServer;
import static com.urntt.serverlist.gametest.TestSupport.clickServerPoint;
import static com.urntt.serverlist.gametest.TestSupport.clickTranslated;
import static com.urntt.serverlist.gametest.TestSupport.dragServer;
import static com.urntt.serverlist.gametest.TestSupport.savedNames;
import static com.urntt.serverlist.gametest.TestSupport.serverPoint;
import static com.urntt.serverlist.gametest.TestSupport.shownNames;
import static com.urntt.serverlist.gametest.TestSupport.waitForScreen;

import com.urntt.serverlist.ServerListMod;
import com.urntt.serverlist.multiplayer.ServerListScreenExt;
import com.urntt.serverlist.multiplayer.ServerSearchBox;
import com.urntt.serverlist.serverinfo.AddServerScreenExt;
import java.util.Arrays;
import java.util.List;
import net.minecraft.client.gui.GuiDisconnected;
import net.minecraft.client.gui.GuiMultiplayer;
import net.minecraft.client.gui.GuiScreenAddServer;
import net.minecraft.client.gui.GuiTextField;
import net.minecraft.client.gui.GuiYesNo;
import org.lwjgl.input.Keyboard;

/**
 * The server list's search box: filtering, what works while the list is filtered, and what must not.
 */
final class ServerSearchGameTest implements ClientGameTest {
	/** Height of the area with vanilla's buttons below the list. */
	private static final int VANILLA_FOOTER_HEIGHT = 64;
	/** Not in alphabetical order, so that a position in the filtered list differs from the one in the saved list. */
	private static final List<String> MATCHING_E = Arrays.asList("Charlie", "Delta", "Echo");

	private final ClientGameTestContext context;

	ServerSearchGameTest(final ClientGameTestContext context) {
		this.context = context;
	}

	@Override
	public void run() {
		TestSupport.resetConfig(this.context);
		this.context.setWindow(TestSupport.WINDOW_WIDTH, TestSupport.WINDOW_HEIGHT, TestSupport.ROOMY_GUI_SCALE);
		TestSupport.saveServers(this.context, NAMES);
		GuiMultiplayer screen = TestSupport.openServerList(this.context);
		this.checkFooterHeight(screen, VANILLA_FOOTER_HEIGHT + ServerSearchBox.ROW_HEIGHT);

		this.context.holdKey(Keyboard.KEY_LCONTROL);
		this.context.pressKey(Keyboard.KEY_F);
		this.context.releaseKey(Keyboard.KEY_LCONTROL);
		check(this.context.computeOnClient(client -> this.searchBox(screen).isFocused()), "Ctrl+F should focus the search box");
		clickServer(this.context, screen, "Charlie", LEFT);
		check(!this.context.computeOnClient(client -> this.searchBox(screen).isFocused()), "a click should leave the search box");
		this.search(screen, "e");
		checkEquals(MATCHING_E, shownNames(this.context, screen), "servers that match 'e'");
		checkEquals(0, this.context.computeOnClient(client -> TestSupport.list(screen).func_148193_k()),
				"row of the selected server after filtering");
		this.context.takeScreenshot("server-search");

		this.checkNoReordering(screen);
		this.checkActions(screen);
		this.checkClearing(screen);
		this.checkAddress(screen);
		this.checkSetting();
	}

	private GuiTextField searchBox(final GuiMultiplayer screen) {
		return ((ServerListScreenExt) screen).serverlist$searchBox();
	}

	/** Clicks the search box and types. */
	private void search(final GuiMultiplayer screen, final String text) {
		int[] point = this.context.computeOnClient(client -> {
			GuiTextField box = this.searchBox(screen);
			return new int[] {box.xPosition + box.width / 2, box.yPosition + box.height / 2};
		});
		this.context.click(point[0], point[1], LEFT);
		this.context.typeText(text);
	}

	private void checkFooterHeight(final GuiMultiplayer screen, final int expected) {
		checkEquals(expected, this.context.computeOnClient(client -> screen.height - TestSupport.list(screen).bottom), "height below the list");
	}

	/** Positions in the filtered list are not positions in the saved list, so nothing may move a server. */
	private void checkNoReordering(final GuiMultiplayer screen) {
		dragServer(this.context, screen, "Charlie", "Echo");
		checkEquals(NAMES, savedNames(this.context), "saved order after dragging while filtered");
		// Vanilla's arrows, on the left half of the icon.
		clickServerPoint(this.context, serverPoint(this.context, screen, "Delta", 8, 8), LEFT);
		clickServerPoint(this.context, serverPoint(this.context, screen, "Delta", 8, 24), LEFT);
		checkEquals(NAMES, savedNames(this.context), "saved order after clicking the arrows while filtered");
		clickServer(this.context, screen, "Delta", LEFT);
		this.context.holdKey(Keyboard.KEY_LSHIFT);
		this.context.pressKey(Keyboard.KEY_DOWN);
		this.context.pressKey(Keyboard.KEY_UP);
		this.context.pressKey(Keyboard.KEY_UP);
		this.context.releaseKey(Keyboard.KEY_LSHIFT);
		checkEquals(NAMES, savedNames(this.context), "saved order after Shift with the arrow keys while filtered");
		checkEquals(MATCHING_E, shownNames(this.context, screen), "servers shown while filtered");
	}

	/** Edit, Delete and Join act on the server the player sees. */
	private void checkActions(final GuiMultiplayer screen) {
		clickServer(this.context, screen, "Echo", RIGHT);
		GuiScreenAddServer edit = waitForScreen(this.context, GuiScreenAddServer.class);
		checkEquals("Echo", this.context.computeOnClient(client -> ((AddServerScreenExt) edit).serverlist$nameField().getText()),
				"server opened by a right-click while filtered");
		this.context.runOnClient(client -> ((AddServerScreenExt) edit).serverlist$nameField().setText("Echo II"));
		clickTranslated(this.context, "gui.done");
		waitForScreen(this.context, GuiMultiplayer.class);
		checkEquals(Arrays.asList("Alpha", "Bravo", "Charlie", "Delta", "Echo II"), savedNames(this.context),
				"servers after renaming one while filtered");
		checkEquals(Arrays.asList("Charlie", "Delta", "Echo II"), shownNames(this.context, screen), "filter after returning from Edit");

		clickServer(this.context, screen, "Delta", LEFT);
		this.context.pressKey(Keyboard.KEY_DELETE);
		waitForScreen(this.context, GuiYesNo.class);
		clickTranslated(this.context, "selectServer.deleteButton");
		waitForScreen(this.context, GuiMultiplayer.class);
		checkEquals(Arrays.asList("Alpha", "Bravo", "Charlie", "Echo II"), savedNames(this.context),
				"servers after deleting one while filtered");

		// The join button on the right half of the icon. Nothing listens there, so the attempt fails.
		clickServerPoint(this.context, serverPoint(this.context, screen, "Echo II", 24, 16), LEFT);
		waitForScreen(this.context, GuiDisconnected.class);
		checkEquals("Echo II", this.context.computeOnClient(client -> client.getCurrentServerData().serverName),
				"server joined from its icon while filtered");
		clickTranslated(this.context, "gui.toMenu");
		waitForScreen(this.context, GuiMultiplayer.class);
	}

	private void checkClearing(final GuiMultiplayer screen) {
		checkEquals(Arrays.asList("Charlie", "Echo II"), shownNames(this.context, screen), "filter after a failed attempt to join");
		this.search(screen, "");
		this.context.pressKey(Keyboard.KEY_BACK);
		checkEquals(Arrays.asList("Alpha", "Bravo", "Charlie", "Echo II"), shownNames(this.context, screen),
				"servers shown after clearing the search");
		dragServer(this.context, screen, "Alpha", "Charlie");
		checkEquals(Arrays.asList("Bravo", "Charlie", "Alpha", "Echo II"), savedNames(this.context),
				"saved order after dragging once the search is cleared");
	}

	/** The search covers addresses, unless the player hides them. The Delete key edits the text instead of the list. */
	private void checkAddress(final GuiMultiplayer screen) {
		clickServer(this.context, screen, "Bravo", LEFT);
		this.search(screen, "0.1:2");
		checkEquals(Arrays.asList("Bravo"), shownNames(this.context, screen), "servers that match an address");
		this.context.pressKey(Keyboard.KEY_DELETE);
		check(TestSupport.screen(this.context) == screen, "the Delete key should not delete a server while typing");

		this.context.runOnClient(client -> client.gameSettings.hideServerAddress = true);
		GuiMultiplayer hidden = TestSupport.openServerList(this.context);
		this.search(hidden, "0.1:2");
		checkEquals(Arrays.asList(), shownNames(this.context, hidden), "servers that match an address while addresses are hidden");
		this.context.runOnClient(client -> client.gameSettings.hideServerAddress = false);
	}

	private void checkSetting() {
		this.context.runOnClient(client -> ServerListMod.config().setSearchBox(false));
		GuiMultiplayer screen = TestSupport.openServerList(this.context);
		check(this.context.computeOnClient(client -> this.searchBox(screen) == null), "the search box should be off");
		this.checkFooterHeight(screen, VANILLA_FOOTER_HEIGHT);
		this.context.runOnClient(client -> ServerListMod.config().setSearchBox(true));
		this.context.setScreen(() -> null);
	}
}
