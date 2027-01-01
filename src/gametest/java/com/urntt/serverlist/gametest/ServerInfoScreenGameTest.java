package com.urntt.serverlist.gametest;

import static com.urntt.serverlist.gametest.ClientGameTestContext.check;
import static com.urntt.serverlist.gametest.ClientGameTestContext.checkEquals;
import static com.urntt.serverlist.gametest.TestSupport.clickButton;
import static com.urntt.serverlist.gametest.TestSupport.clickTranslated;
import static com.urntt.serverlist.gametest.TestSupport.waitForScreen;

import com.urntt.serverlist.ServerListMod;
import com.urntt.serverlist.api.ServerInfoScreenContext;
import com.urntt.serverlist.automation.AutomationKeys;
import com.urntt.serverlist.automation.ServerAutomationScreen;
import com.urntt.serverlist.config.ConfigMode;
import com.urntt.serverlist.serverinfo.AddServerScreenExt;
import com.urntt.serverlist.serverinfo.ScrollArea;
import com.urntt.serverlist.serverinfo.ServerInfoLayout;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.stream.Collectors;
import net.minecraft.client.gui.GuiButton;
import net.minecraft.client.gui.GuiMultiplayer;
import net.minecraft.client.gui.GuiScreenAddServer;
import net.minecraft.client.gui.GuiTextField;
import net.minecraft.client.resources.I18n;

/**
 * The option area of the Add/Edit Server screen: its layout with and without buttons of other mods, on large and small
 * screens, and what its buttons do.
 */
final class ServerInfoScreenGameTest implements ClientGameTest {
	/** More rows than fit on a small screen. */
	private static final int MANY_ROWS = 5;

	private final ClientGameTestContext context;

	ServerInfoScreenGameTest(final ClientGameTestContext context) {
		this.context = context;
	}

	@Override
	public void run() {
		TestSupport.resetConfig(this.context);
		this.context.setWindow(TestSupport.WINDOW_WIDTH, TestSupport.WINDOW_HEIGHT, TestSupport.ROOMY_GUI_SCALE);
		TestSupport.saveServers(this.context, Arrays.asList("Alpha"));

		this.checkVanillaButtons();
		this.checkAutomationRow();
		this.checkExtendedLayout();
		this.checkSmallScreen();
		this.checkDisabledMode();
	}

	private GuiScreenAddServer openEdit() {
		GuiMultiplayer list = TestSupport.openServerList(this.context);
		TestSupport.clickServer(this.context, list, "Alpha", TestSupport.RIGHT);
		return waitForScreen(this.context, GuiScreenAddServer.class);
	}

	/** Without other mods' buttons, the resource pack button stays where vanilla has it. It still works. */
	private void checkVanillaButtons() {
		GuiScreenAddServer screen = this.openEdit();
		GuiButton resourcePacks = this.resourcePacks(screen);
		checkEquals(screen.height / 4 + 72, resourcePacks.yPosition, "y of the resource pack button");
		this.checkLayout(screen, "without other mods");
		String before = resourcePacks.displayString;
		clickButton(this.context, resourcePacks);
		check(!resourcePacks.displayString.equals(before), "the resource pack button should still work");
		clickTranslated(this.context, "gui.cancel");
		waitForScreen(this.context, GuiMultiplayer.class);
	}

	private GuiButton resourcePacks(final GuiScreenAddServer screen) {
		return this.context.computeOnClient(client -> ((AddServerScreenExt) screen).serverlist$resourcePackButton());
	}

	/** No buttons overlap, and Done and Cancel share the last row, Done on the left. */
	private void checkLayout(final GuiScreenAddServer screen, final String situation) {
		this.context.runOnClient(client -> {
			GuiButton done = TestSupport.findButton(client, I18n.format("addServer.add"));
			GuiButton cancel = TestSupport.findButton(client, I18n.format("gui.cancel"));
			checkEquals(done.yPosition, cancel.yPosition, "y of Done and Cancel " + situation);
			checkEquals(ServerInfoLayout.FOOTER_BUTTON_WIDTH, done.width, "width of Done " + situation);
			checkEquals(ServerInfoLayout.FOOTER_BUTTON_WIDTH, cancel.width, "width of Cancel " + situation);
			checkEquals(done.xPosition + done.width + ServerInfoLayout.FOOTER_BUTTON_SPACING, cancel.xPosition, "x of Cancel " + situation);
			checkEquals(screen.width / 2 - ServerInfoLayout.FOOTER_BUTTON_SPACING / 2, done.xPosition + done.width,
					"right edge of Done " + situation);

			// What the scrolling area does not show may reach further than the area itself.
			List<GuiButton> onScreen = TestSupport.field(net.minecraft.client.gui.GuiScreen.class, screen, "buttonList");
			TestSupport.checkNoOverlap(screen, onScreen, situation);
			GuiTextField address = ((AddServerScreenExt) screen).serverlist$addressField();
			for (GuiButton button : onScreen) {
				check(button.displayString.equals(ForeignButtons.CORNER) || button.yPosition >= address.yPosition + address.height,
						situation + ": " + TestSupport.describe(button) + " overlaps the address field");
				check(button == done || button == cancel || button.yPosition + button.height <= done.yPosition,
						situation + ": " + TestSupport.describe(button) + " reaches the footer");
			}
		});
	}

	/** Coming back from the per-server settings keeps a name and an address that were typed but not saved yet. */
	private void checkAutomationRow() {
		GuiScreenAddServer screen = this.openEdit();
		this.type(screen, "Typed name", "typed.example");
		clickTranslated(this.context, AutomationKeys.OPEN);
		waitForScreen(this.context, ServerAutomationScreen.class);
		clickTranslated(this.context, "gui.cancel");
		check(waitForScreen(this.context, GuiScreenAddServer.class) == screen, "Cancel should lead back to the same screen");
		this.checkFields(screen, "Typed name", "typed.example", "after returning");
		check(this.context.computeOnClient(client -> TestSupport.findButton(client, I18n.format("addServer.add")).enabled),
				"Done should be active after returning with a valid address");
		clickTranslated(this.context, "addServer.add");
		waitForScreen(this.context, GuiMultiplayer.class);
		checkEquals(Arrays.asList("Typed name"), TestSupport.savedNames(this.context), "saved name");
		TestSupport.saveServers(this.context, Arrays.asList("Alpha"));
	}

	private void type(final GuiScreenAddServer screen, final String name, final String address) {
		this.context.runOnClient(client -> {
			((AddServerScreenExt) screen).serverlist$nameField().setText(name);
			((AddServerScreenExt) screen).serverlist$addressField().setText(address);
		});
	}

	private void checkFields(final GuiScreenAddServer screen, final String name, final String address, final String when) {
		List<String> texts = this.context.computeOnClient(client -> Arrays.asList(
				((AddServerScreenExt) screen).serverlist$nameField().getText(), ((AddServerScreenExt) screen).serverlist$addressField().getText()));
		checkEquals(Arrays.asList(name, address), texts, "name and address " + when);
	}

	private void checkExtendedLayout() {
		ForeignButtons.enabled = true;
		TestServerInfoExtension.enabled = true;
		TestServerInfoExtension.EVENTS.clear();
		GuiScreenAddServer screen = this.openEdit();
		this.checkLayout(screen, "with other mods");
		this.checkOrder();
		this.context.runOnClient(client -> {
			GuiButton fullRow = TestSupport.findButton(client, TestServerInfoExtension.FULL_ROW);
			GuiButton left = TestSupport.findButton(client, TestServerInfoExtension.LEFT);
			GuiButton right = TestSupport.findButton(client, TestServerInfoExtension.RIGHT);
			GuiButton corner = TestSupport.findButton(client, ForeignButtons.CORNER);
			checkEquals(ServerInfoScreenContext.FULL_WIDTH, fullRow.width, "width of a row with one button");
			checkEquals(ServerInfoScreenContext.HALF_WIDTH, left.width, "width of a row's left button");
			checkEquals(ServerInfoScreenContext.HALF_WIDTH, right.width, "width of a row's right button");
			checkEquals(left.yPosition, right.yPosition, "y of a row's two buttons");
			check(left.xPosition < right.xPosition, "the left button should be left of the right one");
			checkEquals(0, corner.xPosition + corner.yPosition, "position of a button outside of the option area");
		});
		this.context.takeScreenshot("server-info-extended");

		// Buttons and their actions exist once, also after the screen was laid out again.
		this.type(screen, "Resized", "resized.example");
		this.context.setWindow(TestSupport.WINDOW_WIDTH - 200, TestSupport.WINDOW_HEIGHT, TestSupport.ROOMY_GUI_SCALE);
		this.checkFields(screen, "Resized", "resized.example", "after resizing the window");
		this.checkOrder();
		this.checkLayout(screen, "after resizing the window");
		this.context.setWindow(TestSupport.WINDOW_WIDTH, TestSupport.WINDOW_HEIGHT, TestSupport.ROOMY_GUI_SCALE);
		clickButton(this.context, TestServerInfoExtension.FULL_ROW);
		clickButton(this.context, TestServerInfoExtension.RIGHT);
		clickButton(this.context, TestServerInfoExtension.LEFT);
		clickTranslated(this.context, "gui.cancel");
		waitForScreen(this.context, GuiMultiplayer.class);
		checkEquals(Arrays.asList(TestServerInfoExtension.FULL_ROW, TestServerInfoExtension.RIGHT, TestServerInfoExtension.LEFT),
				this.events(), "actions after pressing the buttons and Cancel");

		this.openEdit();
		clickTranslated(this.context, "addServer.add");
		waitForScreen(this.context, GuiMultiplayer.class);
		checkEquals(Arrays.asList("saved Alpha"), this.events(), "actions after Done");
	}

	private List<String> events() {
		List<String> events = new ArrayList<>(TestServerInfoExtension.EVENTS);
		TestServerInfoExtension.EVENTS.clear();
		return events;
	}

	/** The option area's buttons, from top to bottom: vanilla's, those of the extensions by mod id, and adopted ones. */
	private void checkOrder() {
		List<String> expected = Arrays.asList(this.context.computeOnClient(client -> I18n.format(AutomationKeys.OPEN)),
				TestServerInfoExtension.FULL_ROW, TestServerInfoExtension.LEFT, TestServerInfoExtension.RIGHT, ForeignButtons.CENTER);
		List<String> actual = this.context.computeOnClient(client -> TestSupport.buttons(client.currentScreen).stream()
				.filter(button -> expected.contains(button.displayString))
				.sorted((first, second) -> first.yPosition != second.yPosition
						? Integer.compare(first.yPosition, second.yPosition) : Integer.compare(first.xPosition, second.xPosition))
				.map(button -> button.displayString).collect(Collectors.toList()));
		checkEquals(expected, actual, "buttons from top to bottom");
	}

	/** On a small screen the rows scroll, Done and Cancel stay in place, and every button can be reached and pressed. */
	private void checkSmallScreen() {
		TestServerInfoExtension.fullRows = MANY_ROWS;
		this.context.setWindow(TestSupport.SMALL_WINDOW_WIDTH, TestSupport.SMALL_WINDOW_HEIGHT, TestSupport.AUTO_GUI_SCALE);
		GuiScreenAddServer screen = this.openEdit();
		this.checkLayout(screen, "on a small screen");
		ScrollArea area = this.context.computeOnClient(client -> ((AddServerScreenExt) screen).serverlist$state().scrollArea());
		check(area != null, "the rows should scroll on a small screen");
		this.context.takeScreenshot("server-info-small");

		// The last button is out of sight, where a press must not reach it.
		GuiButton last = this.button(ForeignButtons.CENTER);
		check(last.yPosition >= area.yPosition + area.height, "the last button should be out of sight");
		clickButton(this.context, last);
		waitForScreen(this.context, GuiScreenAddServer.class);
		checkEquals(Collections.emptyList(), this.events(), "actions after a click below the scrolling area");

		GuiButton lastRow = this.button(TestServerInfoExtension.FULL_ROW + " " + MANY_ROWS);
		this.context.moveCursor(area.xPosition + area.width / 2, area.yPosition + 10);
		for (int step = 0; step < 20; step++) {
			this.context.scrollMouse(false);
		}
		check(lastRow.yPosition + lastRow.height <= area.yPosition + area.height, "the mouse wheel should scroll to the last rows");
		check(last.yPosition + last.height <= area.yPosition + area.height, "the mouse wheel should scroll to the last row");
		this.context.takeScreenshot("server-info-small-scrolled");
		clickButton(this.context, lastRow);
		checkEquals(Arrays.asList(lastRow.displayString), this.events(), "actions after pressing a button in the scrolling area");

		// Dragging the scroll bar back up shows the first button again, which is vanilla's and still works.
		int barX = area.xPosition + area.width - 2;
		this.context.moveCursor(barX, area.yPosition + area.height - 4);
		this.context.pressMouse(TestSupport.LEFT);
		this.context.moveCursor(barX, area.yPosition - 10);
		this.context.releaseMouse(TestSupport.LEFT);
		GuiButton resourcePacks = this.resourcePacks(screen);
		checkEquals(area.yPosition, resourcePacks.yPosition, "y of the first row after dragging the scroll bar to the top");
		String before = resourcePacks.displayString;
		clickButton(this.context, resourcePacks);
		check(!resourcePacks.displayString.equals(before), "vanilla's button should work in the scrolling area");
		clickTranslated(this.context, AutomationKeys.OPEN);
		waitForScreen(this.context, ServerAutomationScreen.class);
		clickTranslated(this.context, "gui.cancel");
		waitForScreen(this.context, GuiScreenAddServer.class);

		// Vanilla enables Done by its place in the list of buttons.
		this.context.runOnClient(client -> ((AddServerScreenExt) screen).serverlist$nameField().setText(""));
		this.context.typeText("x");
		check(this.button(this.context.computeOnClient(client -> I18n.format("addServer.add"))).enabled, "Done should be active");

		this.context.setWindow(TestSupport.WINDOW_WIDTH, TestSupport.WINDOW_HEIGHT, TestSupport.ROOMY_GUI_SCALE);
		check(this.context.computeOnClient(client -> ((AddServerScreenExt) screen).serverlist$state().scrollArea()) == null,
				"the rows should not scroll once the window is large enough");
		this.checkLayout(screen, "after enlarging the window");
		TestServerInfoExtension.fullRows = 1;
		TestServerInfoExtension.enabled = false;
		clickTranslated(this.context, "gui.cancel");
		waitForScreen(this.context, GuiMultiplayer.class);
	}

	private GuiButton button(final String label) {
		return this.context.computeOnClient(client -> TestSupport.findButton(client, label));
	}

	/** Other mods' buttons are still arranged, but the mod's own row is gone. */
	private void checkDisabledMode() {
		this.context.runOnClient(client -> ServerListMod.config().setMode(ConfigMode.DISABLED));
		GuiMultiplayer list = TestSupport.openServerList(this.context);
		TestSupport.clickServer(this.context, list, "Alpha", TestSupport.LEFT);
		clickTranslated(this.context, "selectServer.edit");
		GuiScreenAddServer screen = waitForScreen(this.context, GuiScreenAddServer.class);
		check(!TestSupport.hasButton(this.context, this.context.computeOnClient(client -> I18n.format(AutomationKeys.OPEN))),
				"the mod's own row should be gone in disabled mode");
		this.checkLayout(screen, "in disabled mode");
		ForeignButtons.enabled = false;
		this.context.runOnClient(client -> ServerListMod.config().setMode(ConfigMode.CUSTOM));
		this.context.setScreen(() -> null);
	}
}
