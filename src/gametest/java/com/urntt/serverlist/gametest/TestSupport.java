package com.urntt.serverlist.gametest;

import static com.urntt.serverlist.gametest.ClientGameTestContext.check;
import static com.urntt.serverlist.gametest.ClientGameTestContext.checkEquals;

import com.urntt.serverlist.ServerListMod;
import com.urntt.serverlist.config.ConfigMode;
import com.urntt.serverlist.config.ServerListConfig;
import com.urntt.serverlist.config.SettingValues;
import com.urntt.serverlist.mixin.GuiMultiplayerAccessor;
import com.urntt.serverlist.multiplayer.ServerSelectionListExt;
import com.urntt.serverlist.serverinfo.ScrollArea;
import com.urntt.serverlist.ui.ListSlider;
import com.urntt.serverlist.ui.ListTextField;
import com.urntt.serverlist.ui.RowWidget;
import com.urntt.serverlist.ui.WidgetListScreen;
import com.urntt.serverlist.ui.WidgetRowList;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.stream.Collectors;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiButton;
import net.minecraft.client.gui.GuiMainMenu;
import net.minecraft.client.gui.GuiMultiplayer;
import net.minecraft.client.gui.GuiScreen;
import net.minecraft.client.gui.GuiTextField;
import net.minecraft.client.gui.ServerSelectionList;
import net.minecraft.client.multiplayer.GuiConnecting;
import net.minecraft.client.multiplayer.ServerData;
import net.minecraft.client.multiplayer.ServerList;
import net.minecraft.client.resources.I18n;
import net.minecraftforge.fml.relauncher.ReflectionHelper;
import org.lwjgl.input.Keyboard;

/**
 * What several tests need: settings, saved servers, and finding and pressing what is on the screen.
 */
final class TestSupport {
	static final int LEFT = 0;
	static final int RIGHT = 1;
	static final int MIDDLE = 2;
	/** The size of the window that build.gradle.kts starts the game with. */
	static final int WINDOW_WIDTH = 1280;
	static final int WINDOW_HEIGHT = 800;
	/** The size of the game's window when a player starts it, which is the smallest that vanilla's screens are made for. */
	static final int SMALL_WINDOW_WIDTH = 854;
	static final int SMALL_WINDOW_HEIGHT = 480;
	static final int AUTO_GUI_SCALE = 0;
	/** At this scale, the usual test window shows all of the servers. */
	static final int ROOMY_GUI_SCALE = 2;
	/** The names of the servers that {@link #saveServers} saves in most tests. */
	static final List<String> NAMES = Collections.unmodifiableList(Arrays.asList("Alpha", "Bravo", "Charlie", "Delta", "Echo"));
	/** Time to wait for something that must not happen. */
	static final int NOTHING_HAPPENS_TICKS = 30;
	/** Delay of automatic reconnecting in the tests: short, but long enough to press a button before it ends. */
	static final int RECONNECT_DELAY_SECONDS = 5;
	/** Vanilla joins a server when it is clicked twice within a quarter of a second, so clicks have to be further apart. */
	private static final long DOUBLE_CLICK_MILLIS = 300;
	private static final int SERVER_ICON_WIDTH = 32;

	private TestSupport() {
	}

	/** Goes back to the defaults of the mod's own settings, and to the custom mode, in which they apply. */
	static void resetConfig(final ClientGameTestContext context) {
		context.runOnClient(client -> {
			ServerListConfig config = ServerListMod.config();
			SettingValues defaults = SettingValues.DEFAULTS;
			config.setMode(ConfigMode.CUSTOM);
			config.setDragToReorder(defaults.dragToReorder());
			config.setPauseMenuButton(defaults.pauseMenuButton());
			config.setSearchBox(defaults.searchBox());
			config.setShowPingMs(defaults.showPingMs());
			config.setFasterServerPings(defaults.fasterServerPings());
			config.setSkipReverseDnsForIpAddresses(defaults.skipReverseDnsForIpAddresses());
			config.setReconnectButton(defaults.reconnectButton());
			config.setAutoReconnect(defaults.autoReconnect());
			config.setReconnectDelaySeconds(defaults.reconnectDelaySeconds());
			config.setReconnectMaxAttempts(defaults.reconnectMaxAttempts());
			config.setReconnectKeywords(defaults.reconnectKeywords());
			config.setJoinActions(defaults.joinActions());
		});
	}

	/** Replaces the saved servers with ones of these names; each points to a closed local port. */
	static void saveServers(final ClientGameTestContext context, final List<String> names) {
		List<ServerData> servers = new ArrayList<>();
		for (int i = 0; i < names.size(); i++) {
			servers.add(new ServerData(names.get(i), "127.0.0.1:" + (i + 1), false));
		}
		saveServerData(context, servers);
	}

	static void saveServerData(final ClientGameTestContext context, final List<ServerData> servers) {
		context.runOnClient(client -> {
			ServerList list = new ServerList(client);
			while (list.countServers() > 0) {
				list.removeServerData(0);
			}
			servers.forEach(list::addServerData);
			list.saveServerList();
		});
	}

	/** The saved servers, read back from disk. */
	static List<ServerData> savedServers(final ClientGameTestContext context) {
		return context.computeOnClient(client -> {
			ServerList list = new ServerList(client);
			List<ServerData> servers = new ArrayList<>();
			for (int i = 0; i < list.countServers(); i++) {
				servers.add(list.getServerData(i));
			}
			return servers;
		});
	}

	static List<String> savedNames(final ClientGameTestContext context) {
		return savedServers(context).stream().map(server -> server.serverName).collect(Collectors.toList());
	}

	static GuiMultiplayer openServerList(final ClientGameTestContext context) {
		context.setScreen(() -> new GuiMultiplayer(new GuiMainMenu()));
		return (GuiMultiplayer) screen(context);
	}

	static ServerSelectionList list(final GuiMultiplayer screen) {
		return ((GuiMultiplayerAccessor) screen).serverlist$list();
	}

	/** The names in the server list, from top to bottom. */
	static List<String> shownNames(final ClientGameTestContext context, final GuiMultiplayer screen) {
		return context.computeOnClient(client -> namesOnClient(screen));
	}

	private static List<String> namesOnClient(final GuiMultiplayer screen) {
		return ((ServerSelectionListExt) list(screen)).serverlist$savedEntries().stream()
				.map(entry -> entry.getServerData().serverName).collect(Collectors.toList());
	}

	/** The point {@code offsetX} from the left edge and {@code offsetY} from the top edge of the server's entry. */
	static int[] serverPoint(
			final ClientGameTestContext context, final GuiMultiplayer screen, final String name, final int offsetX, final int offsetY) {
		return context.computeOnClient(client -> {
			int row = namesOnClient(screen).indexOf(name);
			check(row >= 0, "the server " + name + " is not shown");
			ServerSelectionList list = list(screen);
			return new int[] {
					list.left + list.width / 2 - list.getListWidth() / 2 + 2 + offsetX,
					list.top + 4 - list.getAmountScrolled() + row * list.getSlotHeight() + offsetY};
		});
	}

	/** A point on the server's text, right of its icon. */
	static int[] serverPoint(final ClientGameTestContext context, final GuiMultiplayer screen, final String name) {
		return serverPoint(context, screen, name, SERVER_ICON_WIDTH + 60, SERVER_ICON_WIDTH / 2);
	}

	/** Clicks a server so that vanilla does not take it for a double click with an earlier or later one. */
	static void clickServer(final ClientGameTestContext context, final GuiMultiplayer screen, final String name, final int button) {
		clickServerPoint(context, serverPoint(context, screen, name), button);
	}

	static void clickServerPoint(final ClientGameTestContext context, final int[] point, final int button) {
		sleep(DOUBLE_CLICK_MILLIS);
		context.click(point[0], point[1], button);
		sleep(DOUBLE_CLICK_MILLIS);
	}

	/** Drags a server to the row of another one, in several steps like a real mouse. */
	static void dragServer(final ClientGameTestContext context, final GuiMultiplayer screen, final String name, final String onto) {
		drag(context, serverPoint(context, screen, name), serverPoint(context, screen, onto));
	}

	static void drag(final ClientGameTestContext context, final int[] from, final int[] to) {
		int steps = 4;
		sleep(DOUBLE_CLICK_MILLIS);
		context.moveCursor(from[0], from[1]);
		context.pressMouse(LEFT);
		for (int step = 1; step <= steps; step++) {
			context.moveCursor(from[0] + (to[0] - from[0]) * step / steps, from[1] + (to[1] - from[1]) * step / steps);
		}
		context.releaseMouse(LEFT);
		sleep(DOUBLE_CLICK_MILLIS);
	}

	static GuiScreen screen(final ClientGameTestContext context) {
		return context.computeOnClient(client -> client.currentScreen);
	}

	/** Waits until a screen of this type is open and has been drawn, and returns it. */
	static <T extends GuiScreen> T waitForScreen(final ClientGameTestContext context, final Class<T> type) {
		context.waitFor(type.getSimpleName(), client -> type.isInstance(client.currentScreen));
		context.waitForFrame();
		return type.cast(screen(context));
	}

	/** Every button on the open screen, including those in the mod's scrolling areas and lists. */
	static List<GuiButton> buttons(final GuiScreen screen) {
		List<GuiButton> buttons = new ArrayList<>();
		for (GuiButton button : TestSupport.<List<GuiButton>>field(GuiScreen.class, screen, "buttonList")) {
			if (button instanceof ScrollArea) {
				buttons.addAll(((ScrollArea) button).buttons());
			} else {
				buttons.add(button);
			}
		}
		if (screen instanceof WidgetListScreen) {
			for (WidgetRowList.Row row : ((WidgetListScreen) screen).list().rows()) {
				for (RowWidget widget : row.widgets()) {
					if (widget instanceof GuiButton) {
						buttons.add((GuiButton) widget);
					}
				}
			}
		}
		return buttons;
	}

	/** The button with this label on the open screen, or {@code null}. */
	static GuiButton findButton(final Minecraft client, final String label) {
		return buttons(client.currentScreen).stream().filter(button -> button.displayString.equals(label)).findFirst().orElse(null);
	}

	static boolean hasButton(final ClientGameTestContext context, final String label) {
		return context.computeOnClient(client -> findButton(client, label) != null);
	}

	/** Clicks the button whose label is the translation of {@code key}. */
	static void clickTranslated(final ClientGameTestContext context, final String key, final Object... arguments) {
		String label = context.computeOnClient(client -> I18n.format(key, arguments));
		clickButton(context, label);
	}

	static void clickButton(final ClientGameTestContext context, final String label) {
		GuiButton button = context.computeOnClient(client -> {
			GuiButton found = findButton(client, label);
			check(found != null, "no button '" + label + "' on " + describe(client.currentScreen));
			return found;
		});
		clickButton(context, button);
	}

	/** Clicks a button of the open screen with the mouse, after scrolling it into view if it is in a list. */
	static void clickButton(final ClientGameTestContext context, final GuiButton button) {
		int[] center = showButton(context, button);
		context.click(center[0], center[1], LEFT);
	}

	/** Moves the mouse over a button of the open screen, after scrolling it into view if it is in a list. */
	static void hoverButton(final ClientGameTestContext context, final GuiButton button) {
		int[] center = showButton(context, button);
		context.moveCursor(center[0], center[1]);
	}

	static int[] showButton(final ClientGameTestContext context, final GuiButton button) {
		context.runOnClient(client -> {
			if (client.currentScreen instanceof WidgetListScreen) {
				WidgetRowList list = ((WidgetListScreen) client.currentScreen).list();
				list.rows().stream().filter(row -> row.widgets().contains(button)).findFirst().ifPresent(list::showRow);
			}
		});
		context.waitForFrame();
		return context.computeOnClient(
				client -> new int[] {button.xPosition + button.width / 2, button.yPosition + button.height / 2});
	}

	/** The sliders in the open screen's list, from top to bottom. Each belongs to a number setting. */
	static List<ListSlider> sliders(final ClientGameTestContext context) {
		return context.computeOnClient(client -> buttons(client.currentScreen).stream()
				.filter(ListSlider.class::isInstance).map(ListSlider.class::cast).collect(Collectors.toList()));
	}

	/** The text field of a number setting, which is the next widget in its slider's row. */
	static GuiTextField numberField(final ClientGameTestContext context, final ListSlider slider) {
		return context.computeOnClient(client -> {
			List<RowWidget> widgets = ((WidgetListScreen) client.currentScreen).list().rows().stream()
					.map(WidgetRowList.Row::widgets).filter(row -> row.contains(slider)).findFirst().orElseThrow(AssertionError::new);
			return ((ListTextField) widgets.get(widgets.indexOf(slider) + 1)).field();
		});
	}

	/** Replaces the text of a number setting like a player, and returns what its slider then shows. */
	static String typeNumber(final ClientGameTestContext context, final int index, final String text) {
		ListSlider slider = sliders(context).get(index);
		showButton(context, slider);
		GuiTextField field = numberField(context, slider);
		clickField(context, field);
		context.pressKey(Keyboard.KEY_END);
		for (int i = context.computeOnClient(client -> field.getText().length()); i > 0; i--) {
			context.pressKey(Keyboard.KEY_BACK);
		}
		context.typeText(text);
		checkEquals(text, context.computeOnClient(client -> field.getText()), "text of the number setting");
		return context.computeOnClient(client -> slider.displayString);
	}

	static void clickField(final ClientGameTestContext context, final GuiTextField field) {
		int[] center = context.computeOnClient(
				client -> new int[] {field.xPosition + field.width / 2, field.yPosition + field.height / 2});
		context.click(center[0], center[1], LEFT);
	}

	/** Checks that the visible buttons of a screen are inside of it and do not overlap each other. */
	static void checkNoOverlap(final GuiScreen screen, final List<GuiButton> buttons, final String where) {
		List<GuiButton> visible = buttons.stream().filter(button -> button.visible).collect(Collectors.toList());
		for (int i = 0; i < visible.size(); i++) {
			GuiButton first = visible.get(i);
			check(first.xPosition >= 0 && first.yPosition >= 0 && first.xPosition + first.width <= screen.width
					&& first.yPosition + first.height <= screen.height, where + ": outside of the screen: " + describe(first));
			for (GuiButton second : visible.subList(i + 1, visible.size())) {
				boolean apart = first.xPosition + first.width <= second.xPosition || second.xPosition + second.width <= first.xPosition
						|| first.yPosition + first.height <= second.yPosition || second.yPosition + second.height <= first.yPosition;
				check(apart, where + ": " + describe(first) + " overlaps " + describe(second));
			}
		}
	}

	static String describe(final GuiButton button) {
		return "'" + button.displayString + "' at " + button.xPosition + ", " + button.yPosition + ", " + button.width + " x "
				+ button.height;
	}

	private static String describe(final GuiScreen screen) {
		return screen.getClass().getSimpleName() + " with "
				+ buttons(screen).stream().map(TestSupport::describe).collect(Collectors.joining("; "));
	}

	/** Starts to connect to a server like the server list does. */
	static void connect(final ClientGameTestContext context, final ServerData server) {
		context.setScreen(() -> new GuiConnecting(new GuiMultiplayer(new GuiMainMenu()), Minecraft.getMinecraft(), server));
	}

	static void join(final ClientGameTestContext context, final TestServer server, final ServerData data) {
		int logins = server.logins();
		connect(context, data);
		waitForWorld(context, server, logins + 1);
	}

	/** Waits until the client has logged in to the server this many times and plays in its world. */
	static void waitForWorld(final ClientGameTestContext context, final TestServer server, final int logins) {
		context.waitFor("login " + logins, client -> server.logins() >= logins);
		context.waitFor("the server's world", client -> client.theWorld != null && client.thePlayer != null && client.currentScreen == null);
		checkEquals(logins, server.logins(), "logins");
	}

	/** The value of a private field of a vanilla class. */
	static <T> T field(final Class<?> type, final Object instance, final String name) {
		@SuppressWarnings("unchecked")
		T value = (T) ReflectionHelper.getPrivateValue((Class<Object>) type, instance, name);
		return value;
	}

	/** Changes a private field of a vanilla class. */
	static void setField(final Class<?> type, final Object instance, final String name, final Object value) {
		@SuppressWarnings("unchecked")
		Class<Object> untyped = (Class<Object>) type;
		ReflectionHelper.setPrivateValue(untyped, instance, value, name);
	}

	static void sleep(final long millis) {
		try {
			Thread.sleep(millis);
		} catch (InterruptedException e) {
			throw new AssertionError(e);
		}
	}
}
